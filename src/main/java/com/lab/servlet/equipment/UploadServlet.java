package com.lab.servlet.equipment;

import com.lab.entity.User;
import com.lab.util.UploadUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 设备图片上传接口（/upload）。
 *
 * <p>仅管理员可调用：设备新增/编辑页的图片上传属于后台维护能力，
 * 登录拦截由 LoginFilter 负责，这里再做一次角色校验，防止普通学生直接 POST 上传文件。
 */
@WebServlet("/upload")
@MultipartConfig(maxFileSize = 2 * 1024 * 1024, maxRequestSize = 2 * 1024 * 1024 + 64 * 1024)
public class UploadServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(UploadServlet.class.getName());

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/plain;charset=utf-8");

        User loginUser = (User) request.getSession().getAttribute("user");
        if (loginUser == null || loginUser.getRole() == null || loginUser.getRole() != 1) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write("");
            return;
        }

        // 默认返回空字符串，无图片/上传失败则 img 为空，数据库存空串
        String imgPath = "";
        try {
            // 前端 FormData 键名是 uploadImg
            Part part = request.getPart("uploadImg");
            if (part != null && part.getSize() > 0) {
                imgPath = UploadUtil.uploadImage(part, request);
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "设备图片上传失败", e);
        }
        // 输出图片相对路径给前端隐藏域赋值
        response.getWriter().write(imgPath);
    }
}
