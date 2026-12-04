package whm.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import whm.service.AuthService;
import whm.service.AuthServiceImpl;
import whm.util.*;
import java.io.IOException;

/** Trang mở từ link trong email "quên mật khẩu": nhập mật khẩu mới. */
@SuppressWarnings("serial")
@WebServlet("/reset-password")
public class ResetPasswordServlet extends HttpServlet {
    private static final String INVALID = "Link đặt lại mật khẩu không hợp lệ hoặc đã hết hạn. Vui lòng gửi yêu cầu mới.";

    private final AuthService authService = new AuthServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String token = XParam.getString(req, "token", "");
        if (authService.findByResetToken(token) == null) {
            XAttr.flashError(req, INVALID);
            XPath.redirect(req, resp, "/forgot-password");
            return;
        }
        req.setAttribute("token", token);
        XPath.view(req, resp, "reset-password");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String token = XParam.getString(req, "token", "");
        String newPw = XParam.getString(req, "newPassword", "");
        String confirm = XParam.getString(req, "confirmPassword", "");

        if (authService.findByResetToken(token) == null) {
            XAttr.flashError(req, INVALID);
            XPath.redirect(req, resp, "/forgot-password");
            return;
        }
        try {
            if (!newPw.equals(confirm))
                throw new IllegalStateException("Xác nhận mật khẩu không khớp");
            authService.resetPassword(token, newPw);
        } catch (IllegalStateException e) {
            XAttr.flashError(req, e.getMessage());
            XPath.redirect(req, resp, "/reset-password?token=" + token); // token chỉ gồm ký tự base64url
            return;
        }
        XAttr.flashSuccess(req, "Đặt lại mật khẩu thành công. Hãy đăng nhập bằng mật khẩu mới.");
        XPath.redirect(req, resp, "/login");
    }
}
