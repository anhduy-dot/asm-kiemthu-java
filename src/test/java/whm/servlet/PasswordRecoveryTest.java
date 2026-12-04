package whm.servlet;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import whm.entity.User;
import whm.support.DaoMocks;
import whm.support.Data;
import whm.support.FakeHttp;
import whm.util.XAuth;
import whm.util.XMail;
import whm.util.XToken;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Y3 – ForgotPasswordServlet + ResetPasswordServlet. Test case: TC-ACC-07…12, 14…17.
 * XMail được mock tĩnh (mockStatic) → không bao giờ gửi email thật khi chạy test.
 */
@DisplayName("Quên mật khẩu / đặt lại mật khẩu")
class PasswordRecoveryTest {
    static final String SENT = "Nếu email này đã đăng ký, link đặt lại mật khẩu đã được gửi tới hộp thư (hiệu lực 30 phút).";
    static final String INVALID = "Link đặt lại mật khẩu không hợp lệ hoặc đã hết hạn. Vui lòng gửi yêu cầu mới.";

    final DaoMocks dao = new DaoMocks();
    MockedStatic<XMail> mail;

    @BeforeEach
    void mockMail() {
        mail = mockStatic(XMail.class);
        mail.when(XMail::isConfigured).thenReturn(false); // máy test: chưa cấu hình mail → link in ra log
    }

    @AfterEach
    void closeMail() {
        mail.close();
    }

    @Nested
    @DisplayName("ForgotPasswordServlet")
    class Forgot {
        final ForgotPasswordServlet servlet = dao.wire(new ForgotPasswordServlet());

        FakeHttp submit(String email) throws Exception {
            FakeHttp h = FakeHttp.post("/forgot-password").param("email", email);
            servlet.init(h.servletConfig());
            servlet.doPost(h.req, h.resp);
            return h;
        }

        @Test
        @Tag("smoke")
        @DisplayName("TC-ACC-07 Email đã đăng ký → thông báo chung, log có link đặt lại mật khẩu")
        void tcAcc07_registeredEmail() throws Exception {
            when(dao.user.findByEmail("admin@whm.local")).thenReturn(Data.admin());

            FakeHttp h = submit("admin@whm.local");

            assertEquals("/login", h.redirect());
            assertEquals(SENT, h.flashSuccess());
            assertEquals(1, h.servletLog.size());
            assertTrue(h.servletLog.get(0).contains("Link đặt lại mật khẩu cho admin: "), h.servletLog.get(0));
            assertTrue(h.servletLog.get(0).contains("/reset-password?token="), h.servletLog.get(0));
        }

        @Test
        @DisplayName("TC-ACC-08 Email chưa đăng ký → vẫn đúng thông báo chung, không sinh link")
        void tcAcc08_unknownEmail() throws Exception {
            FakeHttp h = submit("khong-ton-tai@example.com");
            assertEquals(SENT, h.flashSuccess());
            assertTrue(h.servletLog.isEmpty());
            mail.verify(() -> XMail.send(anyString(), anyString(), anyString()), never());
        }

        @Test
        @DisplayName("TC-ACC-09 Email của tài khoản bị khóa → thông báo chung, không sinh link")
        void tcAcc09_inactiveAccount() throws Exception {
            User khoa = Data.khoa();
            khoa.setIsActive(false);
            when(dao.user.findByEmail("ndangkhoa@whm.local")).thenReturn(khoa);

            FakeHttp h = submit("ndangkhoa@whm.local");

            assertEquals(SENT, h.flashSuccess());
            assertTrue(h.servletLog.isEmpty());
        }

        @Test
        @DisplayName("TC-ACC-10 Gửi email thất bại → báo lỗi, mật khẩu không đổi")
        void tcAcc10_mailFails() throws Exception {
            when(dao.user.findByEmail("admin@whm.local")).thenReturn(Data.admin());
            mail.when(XMail::isConfigured).thenReturn(true);
            mail.when(() -> XMail.send(anyString(), anyString(), anyString()))
                    .thenThrow(new IllegalStateException("Gửi mail thất bại"));

            FakeHttp h = submit("admin@whm.local");

            assertEquals("/forgot-password", h.redirect());
            assertEquals("Không gửi được email lúc này, vui lòng thử lại sau", h.flashError());
            verify(dao.user, never()).update(any());
        }

        @Test
        @DisplayName("TC-ACC-17 Đã đăng nhập mở trang quên mật khẩu → /dashboard")
        void tcAcc17_signedIn() throws Exception {
            FakeHttp h = FakeHttp.get("/forgot-password").loggedIn(Data.admin());
            servlet.doGet(h.req, h.resp);
            assertEquals("/dashboard", h.redirect());
        }
    }

    @Nested
    @DisplayName("ResetPasswordServlet")
    class Reset {
        final ResetPasswordServlet servlet = dao.wire(new ResetPasswordServlet());
        final User adminInDb = Data.admin();
        String token;

        @BeforeEach
        void link() {
            when(dao.user.findById(1)).thenReturn(adminInDb);
            token = XToken.create(adminInDb);
        }

        FakeHttp open(String t) throws Exception {
            FakeHttp h = FakeHttp.get("/reset-password").param("token", t);
            servlet.doGet(h.req, h.resp);
            return h;
        }

        FakeHttp submit(String t, String pw, String confirm) throws Exception {
            FakeHttp h = FakeHttp.post("/reset-password").param("token", t)
                    .param("newPassword", pw).param("confirmPassword", confirm);
            servlet.doPost(h.req, h.resp);
            return h;
        }

        void assertInvalid(FakeHttp h) {
            assertEquals("/forgot-password", h.redirect());
            assertEquals(INVALID, h.flashError());
        }

        @Test
        @Tag("smoke")
        @DisplayName("TC-ACC-11 Đặt lại mật khẩu bằng link hợp lệ")
        void tcAcc11_validLink() throws Exception {
            FakeHttp page = open(token);
            assertEquals("/WEB-INF/views/reset-password.jsp", page.forwardedTo);
            assertEquals(token, page.attr("token"));

            FakeHttp h = submit(token, "xyz789", "xyz789");

            assertEquals("/login", h.redirect());
            assertEquals("Đặt lại mật khẩu thành công. Hãy đăng nhập bằng mật khẩu mới.", h.flashSuccess());
            verify(dao.user).update(adminInDb);
            assertTrue(XAuth.matches("xyz789", adminInDb.getPassword()));
        }

        @Test
        @DisplayName("TC-ACC-12 Link bị sửa / giả mạo bị từ chối")
        void tcAcc12_tamperedLink() throws Exception {
            String forged = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA");
            assertInvalid(open(forged));
            assertInvalid(open("abc.def"));
            assertInvalid(open(""));
        }

        @Test
        @DisplayName("TC-ACC-14 Dùng lại link đã dùng → không hợp lệ (link chỉ dùng 1 lần)")
        void tcAcc14_reuseLink() throws Exception {
            submit(token, "xyz789", "xyz789");
            assertInvalid(open(token));
        }

        @Test
        @DisplayName("TC-ACC-15 Mật khẩu mới trùng mật khẩu cũ")
        void tcAcc15_sameAsOld() throws Exception {
            FakeHttp h = submit(token, "123456", "123456");
            assertEquals("Mật khẩu mới phải khác mật khẩu cũ", h.flashError());
            assertEquals("/reset-password?token=" + token, h.redirect());
            verify(dao.user, never()).update(any());
        }

        @Test
        @DisplayName("TC-ACC-15b Xác nhận không khớp / mật khẩu mới dưới 6 ký tự")
        void tcAcc15b_otherValidation() throws Exception {
            assertEquals("Xác nhận mật khẩu không khớp", submit(token, "xyz789", "xyz780").flashError());
            assertEquals("Mật khẩu mới phải từ 6 ký tự", submit(token, "xyz78", "xyz78").flashError());
            verify(dao.user, never()).update(any());
        }

        @Test
        @DisplayName("TC-ACC-16 Tài khoản bị khóa sau khi nhận link → link không hợp lệ")
        void tcAcc16_lockedAfterLink() throws Exception {
            adminInDb.setIsActive(false);
            assertInvalid(open(token));
            assertInvalid(submit(token, "xyz789", "xyz789"));
        }
    }
}
