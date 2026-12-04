package whm.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import whm.entity.User;
import whm.service.AuthService;
import whm.service.AuthServiceImpl;
import whm.util.*;
import java.io.IOException;

/**
 * Quên mật khẩu: nhập email → gửi link đặt lại mật khẩu (hiệu lực {@link XToken#TTL_MINUTES} phút).
 * Mật khẩu chỉ thay đổi khi chủ email bấm link và tự đặt mật khẩu mới (xem ResetPasswordServlet),
 * nên người khác biết email cũng không đổi được mật khẩu của tài khoản đó.
 */
@SuppressWarnings("serial")
@WebServlet("/forgot-password")
public class ForgotPasswordServlet extends HttpServlet {
    /** Luôn trả cùng một câu, để không ai dò được email nào đã đăng ký. */
    private static final String SENT_MESSAGE = "Nếu email này đã đăng ký, link đặt lại mật khẩu đã được gửi tới hộp thư (hiệu lực "
            + XToken.TTL_MINUTES + " phút).";

    private final AuthService authService = new AuthServiceImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (XAuth.currentUser(req) != null) {
            XPath.redirect(req, resp, "/dashboard");
            return;
        }
        XPath.view(req, resp, "forgot-password");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String email = XParam.getString(req, "email", "");
        User u = authService.findByEmail(email);
        if (u != null && !Boolean.FALSE.equals(u.getIsActive())) {
            String link = baseUrl(req) + "/reset-password?token=" + XToken.create(u);
            if (XMail.isConfigured()) {
                try {
                    XMail.send(u.getEmail(), "Đặt lại mật khẩu - Quản lý kho", mailBody(u, link));
                } catch (IllegalStateException e) {
                    log("Gửi mail đặt lại mật khẩu thất bại", e);
                    XAttr.flashError(req, "Không gửi được email lúc này, vui lòng thử lại sau");
                    XPath.redirect(req, resp, "/forgot-password");
                    return;
                }
            } else {
                // Máy chưa cấu hình mail (chạy thử): in link ra console Tomcat để vẫn test được.
                log("[CHƯA CẤU HÌNH MAIL] Link đặt lại mật khẩu cho " + u.getUsername() + ": " + link);
            }
        }
        XAttr.flashSuccess(req, SENT_MESSAGE);
        XPath.redirect(req, resp, "/login");
    }

    private String baseUrl(HttpServletRequest req) {
        String configured = XConfig.get("app.base-url");
        if (configured != null)
            return configured.replaceAll("/+$", "");
        int port = req.getServerPort();
        boolean defaultPort = ("http".equals(req.getScheme()) && port == 80)
                || ("https".equals(req.getScheme()) && port == 443);
        return req.getScheme() + "://" + req.getServerName() + (defaultPort ? "" : ":" + port)
                + req.getContextPath();
    }

    private String mailBody(User u, String link) {
        String name = XStr.isBlank(u.getFullName()) ? u.getUsername() : u.getFullName();
        return "<p>Xin chào " + escape(name) + ",</p>"
                + "<p>Bạn (hoặc ai đó) vừa yêu cầu đặt lại mật khẩu cho tài khoản <b>" + escape(u.getUsername())
                + "</b>.</p>"
                + "<p><a href=\"" + link + "\">Bấm vào đây để đặt mật khẩu mới</a> (hiệu lực "
                + XToken.TTL_MINUTES + " phút, chỉ dùng được 1 lần).</p>"
                + "<p>Nếu bạn không yêu cầu, hãy bỏ qua email này — mật khẩu hiện tại vẫn giữ nguyên.</p>";
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
