package com.lab.filter;

import com.lab.entity.BorrowStat;
import com.lab.entity.User;
import com.lab.service.BorrowService;
import com.lab.service.NoticeService;
import com.lab.service.impl.BorrowServiceImpl;
import com.lab.service.impl.NoticeServiceImpl;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 登录与页面级权限拦截过滤器。
 *
 * <p>职责分三层：
 * <ol>
 *   <li>未登录请求一律拦截并跳转登录页（登录/注册页与静态资源白名单除外）；</li>
 *   <li>管理员专属 JSP 页面（/admin/*.jsp、待审批/全部记录/逾期台账/报修处理/设备新增编辑页）
 *       禁止普通学生直接输入 URL 访问，非管理员返回 403；</li>
 *   <li>业务接口内部的管理员鉴权仍由各 Servlet 的 requireAdmin() 负责，形成
 *       「过滤器页面级粗粒度 + Servlet 接口级细粒度」双层控制。</li>
 * </ol>
 * 另外会顺带刷新顶栏铃铛与侧栏红点所需的统计数字。
 */
@WebFilter("/*")
public class LoginFilter implements Filter {

    private static final Logger LOGGER = Logger.getLogger(LoginFilter.class.getName());

    /** 精确匹配单文件、接口，用 equals。上传接口必须登录后才能调用，不再匿名放行。 */
    private static final String[] ALLOW_FILES = {
            "/login.jsp", "/register.jsp", "/login", "/register"
    };

    /** 静态资源目录，前缀匹配。 */
    private static final String[] ALLOW_DIRS = {
            "/css/", "/js/", "/images/", "/common/", "/error/", "/upload/"
    };

    /** 仅管理员可访问的 JSP（精确路径），防止学生直接输入 .jsp 地址绕过 Servlet 鉴权。 */
    private static final String[] ADMIN_ONLY_JSP = {
            "/borrow/allRecords.jsp",
            "/borrow/pending.jsp",
            "/borrow/overdue.jsp",
            "/repair/allRepairs.jsp",
            "/equipment/add.jsp",
            "/equipment/edit.jsp"
    };

    /** 仅管理员可访问的 JSP 目录前缀。 */
    private static final String[] ADMIN_ONLY_JSP_PREFIXES = {
            "/admin/"
    };

    private final NoticeService noticeService = new NoticeServiceImpl();
    private final BorrowService borrowService = new BorrowServiceImpl();

    @Override
    public void init(FilterConfig filterConfig) {
        // 无需初始化资源
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getServletPath();

        // 1. 精确放行登录/注册页面与登录/注册接口
        for (String file : ALLOW_FILES) {
            if (path.equals(file)) {
                chain.doFilter(request, response);
                return;
            }
        }

        // 2. 放行静态资源文件夹、上传图片访问目录
        for (String dir : ALLOW_DIRS) {
            if (path.startsWith(dir)) {
                chain.doFilter(request, response);
                return;
            }
        }

        // 3. 校验登录状态
        HttpSession session = req.getSession();
        User loginUser = (User) session.getAttribute("user");
        if (loginUser == null) {
            resp.sendRedirect(req.getContextPath() + "/login.jsp");
            return;
        }

        // 4. 页面级管理员校验：管理端 JSP 不允许普通学生直接访问
        if (isAdminOnlyJsp(path) && !isAdmin(loginUser)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        // 5. 刷新徽标统计（失败不影响页面正常访问）
        injectBadges(session, loginUser);

        // 已登录放行其他页面、业务接口
        chain.doFilter(request, response);
    }

    /**
     * 判断是否为仅管理员可访问的 JSP 页面。
     *
     * @param path 当前请求的 servletPath
     * @return true 表示需要管理员角色
     */
    private boolean isAdminOnlyJsp(String path) {
        if (path == null || !path.endsWith(".jsp")) {
            return false;
        }
        for (String file : ADMIN_ONLY_JSP) {
            if (path.equals(file)) {
                return true;
            }
        }
        for (String prefix : ADMIN_ONLY_JSP_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断是否为管理员。
     *
     * @param user 当前登录用户
     * @return true 表示角色为管理员
     */
    private boolean isAdmin(User user) {
        return user != null && user.getRole() != null && user.getRole() == 1;
    }

    /**
     * 刷新顶栏铃铛未读数与侧栏待办红点。
     *
     * @param session   会话
     * @param loginUser 当前登录用户
     */
    private void injectBadges(HttpSession session, User loginUser) {
        try {
            Integer userId = loginUser.getId();
            if (userId != null) {
                session.setAttribute("unreadNoticeCount", noticeService.unreadCount(userId));
            }
            if (isAdmin(loginUser)) {
                BorrowStat stat = borrowService.statistics();
                session.setAttribute("pendingCount", stat.getPending());
                session.setAttribute("overdueCount", stat.getOverdue());
            }
        } catch (Exception e) {
            LOGGER.log(Level.FINE, "[徽标统计] 刷新失败，不影响页面访问", e);
        }
    }

    @Override
    public void destroy() {
        // 无需释放资源
    }
}
