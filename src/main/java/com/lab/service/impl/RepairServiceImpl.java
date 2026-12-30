package com.lab.service.impl;

import com.lab.dao.EquipmentDAO;
import com.lab.dao.RepairRecordDAO;
import com.lab.dao.impl.EquipmentDAOImpl;
import com.lab.dao.impl.RepairRecordDAOImpl;
import com.lab.entity.Equipment;
import com.lab.entity.RepairRecord;
import com.lab.exception.BusinessException;
import com.lab.exception.DataAccessException;
import com.lab.service.RepairService;
import com.lab.util.DBUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 报修业务实现。
 *
 * <p>状态机与设备状态联动规则：
 * <ul>
 *   <li>提交报修 → 工单 0（待处理），设备 status=1（维修中）</li>
 *   <li>流转规则：0 → 1 / 2 / 3；1 → 2 / 3；2（已完成）、3（已报废）为终态，不允许再次流转</li>
 *   <li>处理中(1) → 设备 status=1（维修中），可用量不变</li>
 *   <li>已完成(2) → 设备 status=0（正常），写完成时间</li>
 *   <li>已报废(3) → 设备 status=2（报废）且 available=0，写完成时间</li>
 * </ul>
 * 处理工单时先用 {@code SELECT ... FOR UPDATE} 锁定工单行，再校验流转是否合法；
 * 报修记录更新与设备状态更新在同一事务内完成，任一步失败整体回滚。
 */
public class RepairServiceImpl implements RepairService {

    private static final Logger LOGGER = Logger.getLogger(RepairServiceImpl.class.getName());

    private final RepairRecordDAO repairRecordDAO = new RepairRecordDAOImpl();
    private final EquipmentDAO equipmentDAO = new EquipmentDAOImpl();

    @Override
    public void add(RepairRecord record) {
        if (record == null) {
            throw new BusinessException("报修信息不能为空");
        }
        Connection conn = null;
        try {
            conn = DBUtil.beginTransaction();
            Equipment equipment = equipmentDAO.findById(conn, record.getEquipmentId());
            if (equipment == null) {
                throw new BusinessException("报修设备不存在");
            }
            equipment.setStatus(Equipment.STATUS_REPAIRING);
            equipmentDAO.update(conn, equipment);
            repairRecordDAO.add(conn, record);
            DBUtil.commit(conn);
        } catch (BusinessException e) {
            DBUtil.rollback(conn);
            throw e;
        } catch (DataAccessException e) {
            DBUtil.rollback(conn);
            throw new BusinessException("提交报修失败，请稍后重试", e);
        } catch (SQLException e) {
            DBUtil.rollback(conn);
            LOGGER.log(Level.SEVERE, "提交报修失败", e);
            throw new BusinessException("提交报修失败，请稍后重试", e);
        } finally {
            DBUtil.closeQuietly(conn);
        }
    }

    @Override
    public boolean updateStatus(Integer id, Integer status, String handler, String remark) {
        if (id == null || status == null) {
            throw new BusinessException("缺少报修记录ID或状态参数");
        }
        if (!isHandlableStatus(status)) {
            throw new BusinessException("报修状态参数不合法");
        }
        Connection conn = null;
        try {
            conn = DBUtil.beginTransaction();
            // 行锁：同一工单的并发处理在此串行，后到请求读到最新状态后再做流转校验
            RepairRecord record = repairRecordDAO.findByIdForUpdate(conn, id);
            if (record == null) {
                throw new BusinessException("报修记录不存在");
            }
            int current = record.getStatus() == null ? RepairRecord.STATUS_PENDING : record.getStatus();
            if (current == status) {
                throw new BusinessException("该工单已处于「" + statusLabel(status) + "」状态，无需重复处理");
            }
            if (!canTransit(current, status)) {
                throw new BusinessException("工单当前为「" + statusLabel(current)
                        + "」，不允许变更为「" + statusLabel(status) + "」");
            }

            Equipment equipment = equipmentDAO.findById(conn, record.getEquipmentId());
            if (equipment == null) {
                throw new BusinessException("报修关联的设备不存在，无法联动设备状态");
            }

            record.setStatus(status);
            record.setHandler(handler);
            record.setRemark(remark);
            if (status == RepairRecord.STATUS_PROCESSING) {
                equipment.setStatus(Equipment.STATUS_REPAIRING);
            } else if (status == RepairRecord.STATUS_COMPLETED) {
                equipment.setStatus(Equipment.STATUS_NORMAL);
                record.setCompleteTime(new Date());
            } else {
                // 已报废：设备置为报废且可用量清零；归还 SQL 也不会再向报废设备回补库存
                equipment.setStatus(Equipment.STATUS_SCRAPPED);
                equipment.setAvailable(0);
                record.setCompleteTime(new Date());
            }

            boolean recordUpdated = repairRecordDAO.update(conn, record);
            if (!recordUpdated) {
                throw new BusinessException("更新报修状态失败，请重试");
            }
            if (!equipmentDAO.update(conn, equipment)) {
                throw new BusinessException("联动更新设备状态失败，请重试");
            }
            DBUtil.commit(conn);
            return true;
        } catch (BusinessException e) {
            DBUtil.rollback(conn);
            throw e;
        } catch (DataAccessException e) {
            DBUtil.rollback(conn);
            throw new BusinessException("更新报修状态失败，请稍后重试", e);
        } catch (SQLException e) {
            DBUtil.rollback(conn);
            LOGGER.log(Level.SEVERE, "更新报修状态失败", e);
            throw new BusinessException("更新报修状态失败，请稍后重试", e);
        } finally {
            DBUtil.closeQuietly(conn);
        }
    }

    /**
     * 管理员处理工单时允许提交的目标状态（1 处理中、2 已完成、3 已报废）。
     *
     * @param status 目标状态
     * @return 是否合法
     */
    private boolean isHandlableStatus(int status) {
        return status == RepairRecord.STATUS_PROCESSING
                || status == RepairRecord.STATUS_COMPLETED
                || status == RepairRecord.STATUS_SCRAPPED;
    }

    /**
     * 报修状态机流转规则。
     *
     * <p>待处理(0) → 处理中(1) / 已完成(2) / 已报废(3)；处理中(1) → 已完成(2) / 已报废(3)；
     * 已完成(2) 与 已报废(3) 为终态，不再允许任何流转。
     *
     * @param from 当前状态
     * @param to   目标状态
     * @return 是否允许流转
     */
    private boolean canTransit(int from, int to) {
        if (from == RepairRecord.STATUS_PENDING) {
            return to == RepairRecord.STATUS_PROCESSING
                    || to == RepairRecord.STATUS_COMPLETED
                    || to == RepairRecord.STATUS_SCRAPPED;
        }
        if (from == RepairRecord.STATUS_PROCESSING) {
            return to == RepairRecord.STATUS_COMPLETED || to == RepairRecord.STATUS_SCRAPPED;
        }
        return false;
    }

    /**
     * 状态中文名称，用于业务异常提示。
     *
     * @param status 状态码
     * @return 中文名称
     */
    private String statusLabel(int status) {
        switch (status) {
            case RepairRecord.STATUS_PENDING:
                return "待处理";
            case RepairRecord.STATUS_PROCESSING:
                return "处理中";
            case RepairRecord.STATUS_COMPLETED:
                return "已完成";
            case RepairRecord.STATUS_SCRAPPED:
                return "已报废";
            default:
                return "未知状态";
        }
    }

    @Override
    public List<RepairRecord> findByUserId(Integer userId) {
        return repairRecordDAO.findByUserId(userId);
    }

    @Override
    public List<RepairRecord> findAll() {
        return repairRecordDAO.findAll();
    }

    @Override
    public RepairRecord findById(Integer id) {
        return repairRecordDAO.findById(id);
    }
}
