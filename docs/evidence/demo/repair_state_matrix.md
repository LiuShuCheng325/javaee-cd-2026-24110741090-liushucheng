# 报修工单状态机实测记录（TC-RP-01 ~ TC-RP-13）

- 执行时间：2026-12-30 10:53 ~ 10:55（GMT+8）
- 环境：Tomcat 11.0.20（`http://localhost:8081/lab_equipment`）+ MySQL 8.0.46 演示库（由 `sql/lab_equipment.sql` 初始化）
- 账号：`admin`（系统管理员，role=1）、`student`（普通学生，role=0），演示口令见 README 5.5
- 方法：
  1. 通过 `curl` 保持登录会话，按 `docs/部署验证材料.md` 6.3 逐条构造请求（POST `/repair`，`action=handle&id=..&status=..`）；
  2. 每条用例后立即用 JDBC 查询 `repair_record` 与 `equipment` 表核对；
  3. 页面提示从服务端 302 后渲染的最终页面（flash toast）中提取原文；
  4. 为构造前置状态，个别用例直接执行了 SQL 准备数据（见「前置构造」列）；所有用例执行完后已用 `sql/lab_equipment.sql` 重置为干净演示库。
- 结果：**13 / 13 通过**。

## 一、用例结果总览

| 用例 | 前置构造（实测时） | 请求 | 页面提示（原文） | 数据库实测结果 | 判定 |
|---|---|---|---|---|---|
| TC-RP-01 | 工单 3 为 0；设备 11 `status` 由 0 改为 1（`UPDATE equipment SET status=1 WHERE id=11`），`available=3` | `id=3, status=1, remark=开始检修` | 报修工单已更新 | `repair_record#3`：`status=1`、`handler=系统管理员`、`remark=开始检修`、`complete_time=NULL`；`equipment#11`：`status=1`、`available=3`（不变） | 通过 |
| TC-RP-02 | 学生先通过 POST `/repair`（`action=apply&equipmentId=4`）提交报修生成工单 4（0），设备 4 自动变为 `status=1`、`available=2` | `id=4, status=2, remark=更换温控模块` | 报修工单已更新 | `repair_record#4`：`status=2`、`complete_time=2026-12-30 10:54:27`；`equipment#4`：`status=0`、`available=2` | 通过 |
| TC-RP-03 | 学生提交报修生成工单 5（0），设备 5 `status=1`、`available=4` | `id=5, status=3, remark=光路老化无维修价值` | 报修工单已更新 | `repair_record#5`：`status=3`、`complete_time=2026-12-30 10:54:30`；`equipment#5`：`status=2`、`available=0` | 通过 |
| TC-RP-04 | 接 TC-RP-01，工单 3 `status=1`；设备 11 `status=1` | `id=3, status=2, remark=更换温控器后正常` | 报修工单已更新 | `repair_record#3`：`status=2`、`complete_time=2026-12-30 10:54:15`；`equipment#11`：`status=0`、`available=3` | 通过 |
| TC-RP-05 | 学生提交报修生成工单 6（0），设备 3 `status=1`、`available=3` | 先 `id=6, status=1, remark=拆机检查电机`，再 `id=6, status=3, remark=电机烧毁，报废` | 报修工单已更新 | `repair_record#6`：`status=3`、`complete_time=2026-12-30 10:54:38`；`equipment#3`：`status=2`、`available=0` | 通过 |
| TC-RP-06 | 接 TC-RP-04，工单 3 `status=2`；设备 11 `status=0`、`available=3` | 分别提交 `status=1`、`status=3` | 工单当前为「已完成」，不允许变更为「处理中」；工单当前为「已完成」，不允许变更为「已报废」 | 两次请求后 `repair_record#3` 仍为 `status=2`、`complete_time=2026-12-30 10:54:15`；`equipment#11` 仍为 `status=0`、`available=3` | 通过 |
| TC-RP-07 | 接 TC-RP-03，工单 5 `status=3`；设备 5 `status=2`、`available=0` | 分别提交 `status=1`、`status=2` | 工单当前为「已报废」，不允许变更为「处理中」；工单当前为「已报废」，不允许变更为「已完成」 | `repair_record#5` 仍为 `status=3`；`equipment#5` 仍为 `status=2`、`available=0`（报废设备未复活） | 通过 |
| TC-RP-08 | 接 TC-RP-01，工单 3 `status=1`；设备 11 `status=1`、`available=3` | `id=3, status=1` | 该工单已处于「处理中」状态，无需重复处理 | `repair_record#3` 仍为 `status=1`；`equipment#11` 仍为 `status=1`、`available=3` | 通过 |
| TC-RP-09 | 工单 4 `status=2`；使用 `student` 会话（role=0） | `POST /repair`，`action=handle&id=4&status=1` | 302 跳转 `/error/403.jsp`，页面标题「403 权限不足 - 实验室设备借用管理系统」 | `repair_record#4` 仍为 `status=2` | 通过 |
| TC-RP-10 | 工单 4 `status=2`；使用 `admin` 会话 | `GET /repair?action=handle&id=4&status=1` | 302 跳转 `/repair?action=allRepairs`，提示「报修处理已改为 POST 提交，请使用列表页中的按钮操作」 | `repair_record#4` 仍为 `status=2`（GET 不写库） | 通过 |
| TC-RP-11 | SQL 造一条 `borrow_record#13`：`user_id=2, equipment_id=5(已报废 status=2, available=0), quantity=1, status=1` | `student` 归还：`POST /borrow`，`action=return&id=13&returnCondition=0` | 归还成功，感谢配合 | `borrow_record#13`：`status=3`、`return_time=2026-12-30 10:55:16`、`return_condition=0`；`equipment#5`：`status=2`、`available=0`（`restoreAvailable` 带 `AND status <> 2`，未回补库存） | 通过 |
| TC-RP-12 | 工单 7 为 0（学生报修设备 9，设备 9 `status=1`、`available=15`，且无活跃借用） | 管理员 `POST /equipment`，`action=delete&id=9` | 该设备仍有未结束的报修工单（待处理/处理中），无法删除 | `equipment#9` 仍存在：`status=1`、`available=15` | 通过 |
| TC-RP-13 | 设备 5 已报废（`status=2`、`available=0`）；借用记录总数 13 | `student` `POST /borrow?action=add`，`equipmentId=5&borrowNum=1&borrowDate=2026-12-30&expectReturnDate=2027-01-06` | 该设备当前处于维修/报废状态，无法借用 | `borrow_record` 总数仍为 13（未新增记录） | 通过 |

## 二、关键 SQL 输出摘录（实测）

```text
-- TC-RP-01 / TC-RP-08 之后
repair_record: 3 | status=1 | handler=系统管理员 | remark=开始检修 | complete_time=NULL
equipment:     11 | status=1 | available=3

-- TC-RP-04 / TC-RP-06 之后
repair_record: 3 | status=2 | remark=更换温控器后正常 | complete_time=2026-12-30 10:54:15
equipment:     11 | status=0 | available=3

-- TC-RP-02 之后
repair_record: 4 | status=2 | complete_time=2026-12-30 10:54:27
equipment:     4 | status=0 | available=2

-- TC-RP-03 / TC-RP-07 之后
repair_record: 5 | status=3 | complete_time=2026-12-30 10:54:30
equipment:     5 | status=2 | available=0

-- TC-RP-05 之后
repair_record: 6 | status=3 | complete_time=2026-12-30 10:54:38
equipment:     3 | status=2 | available=0

-- TC-RP-11 之后
borrow_record: 13 | status=3 | return_time=2026-12-30 10:55:16 | return_condition=0
equipment:     5  | status=2 | available=0
```

## 三、附加事务与边界验证

| 场景 | 操作 | 结果 | 判定 |
|---|---|---|---|
| 库存不足时审批整体回滚 | SQL 预置 `borrow_record#14`（设备 14，`quantity=999`，`status=0`，设备可用 19）；管理员审批 `result=1` | 提示「库存不足，无法通过审批」；`borrow_record#14` 仍 `status=0`、`approver=NULL`；`equipment#14.available=19`；`notice` 中无 `borrow_id=14` 的记录 | 通过 |
| 重复审批兜底 | 对已通过的 `borrow_record#12` 再次 `POST /borrow`（`action=audit&result=1`） | 提示「该申请已被审批，无法重复操作」；`status` 仍为 1，`equipment#9.available` 保持 14，通知未重复写入 | 通过 |
| 逾期自动扫描 | `UPDATE borrow_record SET expect_return_time=DATE_SUB(NOW(),INTERVAL 1 DAY) WHERE id=10`，再访问 `GET /borrow?action=overdue` | `borrow_record#10` 由 `status=1` 变 4，`remind_count` 0→1，新增 1 条 `notice(type=2)`；再次访问逾期页通知数量不变（2 条，其中 1 条为原有的 `type=1` 即将到期提醒） | 通过 |
| 催还每日限一次 | 对逾期记录 5：首次 `POST /borrow?action=remind`；随后再次提交 | 首次提示「催还提醒已发送给借用人」，`remind_count` 0→1、`last_remind_time=2026-12-30 10:53:02`，新增 `notice(type=2)`；第二次提示「今日已对该记录发送过催还提醒，请于明日再试」，`remind_count` 仍为 1、通知仍为 1 条 | 通过 |
| 非法状态催还 | 对 `status=3` 的记录 12 提交 `action=remind` | 提示「只有借用中或已逾期的记录才能催还」 | 通过 |

## 四、备注

- 页面提示经页面渲染后的 flash toast 校验；`TC-RP-09` 越权请求 `handleRepair` 内 `isAdmin` 校验失败后重定向到静态错误页，故访问日志该跳转记录为 302 + 200，真实拦截动作发生在服务端（数据库未变更）。
- 测试库数据均已重置：`sql/lab_equipment.sql` 重建后 `borrow_record=11`、`repair_record=3`、`notice=2`、逾期记录 5/6/9 且 `remind_count=0`。
