package com.lab.servlet.repair;

import com.lab.entity.RepairRecord;
import com.lab.entity.User;
import com.lab.exception.BusinessException;
import com.lab.service.RepairService;
import com.lab.service.impl.RepairServiceImpl;
import com.lab.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 报修记录控制器。
 *
 * <p>访问路径：/repair
 * <ul>
 *   <li>GET：只读页面（myRepairs / allRepairs / apply）；handle 等写操作不再允许 GET；</li>
 *   <li>POST：提交报修（默认 action）、管理员处理工单（action=handle，仅管理员）。</li>
 * </ul>
 */
@WebServlet("/repair")
public class RepairServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(RepairServlet.class.getName());

    private final RepairService repairService = new RepairServiceImpl();

    /** 管理员角色值。 */
    private static final int ADMIN_ROLE = 1;

    /** 待处理状态。 */
    private static final int STATUS_PENDING = 0;

    private static final String PAGE_LOGIN = "/login.jsp";
    private static final String PAGE_403 = "/error/403.jsp";
    private static final String PAGE_400 = "/error/400.jsp";
    private static final String PAGE_MY_REPAIRS = "/repair/myRepairs.jsp";
    private static final String PAGE_ALL_REPAIRS = "/repair/allRepairs.jsp";
    private static final String PAGE_REPAIR_APPLY = "/repair/apply.jsp";
    private static final String REDIRECT_MY_REPAIRS = "/repair?action=myRepairs";
    private static final String REDIRECT_ALL_REPAIRS = "/repair?action=allRepairs";

    /**
     * 查询页面、跳转页面（只读 GET 请求）。
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        User loginUser = (User) request.getSession().getAttribute("user");
        if (loginUser == null) {
            response.sendRedirect(request.getContextPath() + PAGE_LOGIN);
            return;
        }

        // 取出上一次写操作留下的一次性提示，供 JSP 顶部 toast 展示
        WebUtil.consumeFlash(request);

        String action = WebUtil.str(request, "action", "myRepairs");
        try {
            switch (action) {
                case "myRepairs":
                    List<RepairRecord> myRepairList = repairService.findByUserId(loginUser.getId());
                    request.setAttribute("recordList", myRepairList);
                    request.getRequestDispatcher(PAGE_MY_REPAIRS).forward(request, response);
                    break;

                case "allRepairs":
                    if (!isAdmin(loginUser)) {
                        response.sendRedirect(request.getContextPath() + PAGE_403);
                        return;
                    }
                    List<RepairRecord> allRepairList = repairService.findAll();
                    request.setAttribute("recordList", allRepairList);
                    request.getRequestDispatcher(PAGE_ALL_REPAIRS).forward(request, response);
                    break;

                case "apply":
                    String eqIdParam = request.getParameter("id");
                    if (eqIdParam == null || eqIdParam.trim().isEmpty()) {
                        response.sendRedirect(request.getContextPath() + PAGE_400);
                        return;
                    }
                    int equipmentId = Integer.parseInt(eqIdParam.trim());
                    request.setAttribute("equipmentId", equipmentId);
                    request.getRequestDispatcher(PAGE_REPAIR_APPLY).forward(request, response);
                    break;

                case "handle":
                    // 写操作仅接受 POST，GET 链接不再执行状态变更
                    WebUtil.flashErr(request.getSession(), "报修处理已改为 POST 提交，请使用列表页中的按钮操作");
                    response.sendRedirect(request.getContextPath() + REDIRECT_ALL_REPAIRS);
                    break;

                default:
                    response.sendRedirect(request.getContextPath() + REDIRECT_MY_REPAIRS);
                    break;
            }
        } catch (NumberFormatException e) {
            LOGGER.log(Level.WARNING, "报修模块参数格式错误，action=" + action, e);
            response.sendRedirect(request.getContextPath() + PAGE_400);
        } catch (BusinessException e) {
            WebUtil.flashErr(request.getSession(), e.getMessage());
            response.sendRedirect(request.getContextPath() + REDIRECT_MY_REPAIRS);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "报修模块请求处理失败，action=" + action, e);
            WebUtil.flashErr(request.getSession(), "操作失败，请稍后重试");
            response.sendRedirect(request.getContextPath() + REDIRECT_MY_REPAIRS);
        }
    }

    /**
     * 提交报修申请 / 管理员处理报修工单（POST）。
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");

        User loginUser = (User) request.getSession().getAttribute("user");
        if (loginUser == null) {
            response.sendRedirect(request.getContextPath() + PAGE_LOGIN);
            return;
        }

        String action = WebUtil.str(request, "action", "apply");
        String ctx = request.getContextPath();
        try {
            if ("handle".equals(action)) {
                handleRepair(request, response, loginUser);
                return;
            }
            if (!"apply".equals(action)) {
                WebUtil.flashErr(request.getSession(), "未知的操作类型：" + action);
                response.sendRedirect(ctx + REDIRECT_MY_REPAIRS);
                return;
            }

            String eqIdParam = request.getParameter("equipmentId");
            String description = request.getParameter("description");
            if (eqIdParam == null || eqIdParam.trim().isEmpty()
                    || description == null || description.trim().isEmpty()) {
                response.sendRedirect(ctx + PAGE_400);
                return;
            }

            int equipmentId = Integer.parseInt(eqIdParam.trim());
            RepairRecord record = new RepairRecord();
            record.setEquipmentId(equipmentId);
            record.setUserId(loginUser.getId());
            record.setDescription(description.trim());
            record.setStatus(STATUS_PENDING);

            repairService.add(record);
            WebUtil.flashMsg(request.getSession(), "报修申请已提交，请等待管理员处理");
            response.sendRedirect(ctx + REDIRECT_MY_REPAIRS);
        } catch (NumberFormatException e) {
            LOGGER.log(Level.WARNING, "报修模块参数格式错误，action=" + action, e);
            response.sendRedirect(ctx + PAGE_400);
        } catch (BusinessException e) {
            WebUtil.flashErr(request.getSession(), e.getMessage());
            response.sendRedirect(ctx + ("handle".equals(action) ? REDIRECT_ALL_REPAIRS : REDIRECT_MY_REPAIRS));
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "报修模块写操作失败，action=" + action, e);
            WebUtil.flashErr(request.getSession(), "操作失败，请稍后重试");
            response.sendRedirect(ctx + ("handle".equals(action) ? REDIRECT_ALL_REPAIRS : REDIRECT_MY_REPAIRS));
        }
    }

    /**
     * 管理员处理报修工单：仅管理员可调用，状态与设备状态联动在 Service 事务内完成。
     *
     * @param request  请求
     * @param response 响应
     * @param loginUser 当前登录用户
     * @throws IOException 重定向失败
     */
    private void handleRepair(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws IOException {
        String ctx = request.getContextPath();
        if (!isAdmin(loginUser)) {
            response.sendRedirect(ctx + PAGE_403);
            return;
        }
        String idParam = request.getParameter("id");
        String statusParam = request.getParameter("status");
        if (idParam == null || statusParam == null
                || idParam.trim().isEmpty() || statusParam.trim().isEmpty()) {
            response.sendRedirect(ctx + PAGE_400);
            return;
        }
        int repairId = Integer.parseInt(idParam.trim());
        int newStatus = Integer.parseInt(statusParam.trim());
        String remark = WebUtil.limit(request.getParameter("remark"), 255);
        repairService.updateStatus(repairId, newStatus, loginUser.getName(), remark);
        WebUtil.flashMsg(request.getSession(), "报修工单已更新");
        response.sendRedirect(ctx + REDIRECT_ALL_REPAIRS);
    }

    /**
     * 判断当前登录用户是否为管理员。
     */
    private boolean isAdmin(User user) {
        return user != null && user.getRole() != null && user.getRole() == ADMIN_ROLE;
    }
}
