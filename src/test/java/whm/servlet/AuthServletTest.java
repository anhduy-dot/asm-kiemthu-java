package whm.servlet;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import whm.entity.User;
import whm.support.DaoMocks;
import whm.support.Data;
import whm.support.FakeHttp;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Y3 – AuthServlet: doGet(/login, /logout), doPost(/login). Test case: TC-AUTH-01…07, 10, 11, 18 */
@DisplayName("AuthServlet – đăng nhập, đăng xuất")
class AuthServletTest {
    private static final String LOGIN_FAILED = "Sai tên đăng nhập hoặc mật khẩu";

    private final DaoMocks dao = new DaoMocks();
    private final AuthServlet servlet = dao.wire(new AuthServlet());

    private FakeHttp login(String username, String password) throws Exception {
        FakeHttp h = FakeHttp.post("/login").param("username", username).param("password", password);
        servlet.doPost(h.req, h.resp);
        return h;
    }

    private static void assertLoginRejected(FakeHttp h) {
        assertEquals("/WEB-INF/views/login.jsp", h.forwardedTo, "phải ở lại trang đăng nhập");
        assertEquals(LOGIN_FAILED, h.attr("flashError"));
        assertNull(h.sessionUser(), "không được tạo phiên đăng nhập");
        assertNull(h.redirectedTo);
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-AUTH-01 Đăng nhập Quản lý thành công → /dashboard, cấp session id mới")
    void tcAuth01_loginAdmin() throws Exception {
        when(dao.user.findByUsername("admin")).thenReturn(Data.admin());

        FakeHttp h = login("admin", "123456");

        assertEquals("/dashboard", h.redirect());
        assertEquals("Quản lý kho", h.sessionUser().getFullName());
        assertTrue(h.sessionUser().isAdmin());
        assertEquals(1, h.sessionIdChanges, "phải đổi session id sau khi đăng nhập (chống session fixation)");
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-AUTH-02 Sai mật khẩu → ở lại /login, giữ tên đăng nhập")
    void tcAuth02_wrongPassword() throws Exception {
        when(dao.user.findByUsername("admin")).thenReturn(Data.admin());

        FakeHttp h = login("admin", "sai123");

        assertLoginRejected(h);
        assertEquals("admin", h.attr("rememberedUsername"));
    }

    @Test
    @DisplayName("TC-AUTH-03 Tên đăng nhập không tồn tại")
    void tcAuth03_unknownUser() throws Exception {
        when(dao.user.findByUsername("khongtontai")).thenReturn(null);
        assertLoginRejected(login("khongtontai", "123456"));
    }

    @Test
    @DisplayName("TC-AUTH-04 Tài khoản bị khóa không đăng nhập được")
    void tcAuth04_inactiveAccount() throws Exception {
        User khoa = Data.khoa();
        khoa.setIsActive(false);
        when(dao.user.findByUsername("ndangkhoa")).thenReturn(khoa);

        assertLoginRejected(login("ndangkhoa", "1234567"));
    }

    @Test
    @DisplayName("TC-AUTH-05 Bỏ trống tên đăng nhập và mật khẩu (phía server)")
    void tcAuth05_emptyFields() throws Exception {
        assertLoginRejected(login("", ""));
    }

    @Test
    @DisplayName("TC-AUTH-06 Ghi nhớ đăng nhập: cookie username 30 ngày, không lưu mật khẩu")
    void tcAuth06_rememberMe() throws Exception {
        when(dao.user.findByUsername("admin")).thenReturn(Data.admin());
        FakeHttp h = FakeHttp.post("/login").param("username", "admin").param("password", "123456").param("remember", "on");

        servlet.doPost(h.req, h.resp);

        Cookie c = h.addedCookie("username").orElseThrow();
        assertEquals("admin", c.getValue());
        assertEquals(30 * 24 * 60 * 60, c.getMaxAge());
        assertTrue(c.isHttpOnly());
        h.addedCookies.stream().filter(x -> x.getName().equals("password"))
                .forEach(x -> assertTrue(x.getValue().isEmpty() && x.getMaxAge() == 0, "cookie password chỉ được phép là lệnh xóa"));
        assertTrue(h.addedCookies.stream().noneMatch(x -> x.getValue().contains("123456")), "không cookie nào chứa mật khẩu");
    }

    @Test
    @DisplayName("TC-AUTH-07 Không tick ghi nhớ → xóa cookie username")
    void tcAuth07_noRemember() throws Exception {
        when(dao.user.findByUsername("admin")).thenReturn(Data.admin());

        FakeHttp h = login("admin", "123456");

        Cookie c = h.addedCookie("username").orElseThrow();
        assertEquals(0, c.getMaxAge());
        assertEquals("", c.getValue());
    }

    @Test
    @DisplayName("TC-AUTH-10 Đã đăng nhập mở lại /login → chuyển về /dashboard")
    void tcAuth10_loginPageWhenSignedIn() throws Exception {
        FakeHttp h = FakeHttp.get("/login").loggedIn(Data.admin());
        servlet.doGet(h.req, h.resp);
        assertEquals("/dashboard", h.redirect());
        assertNull(h.forwardedTo);
    }

    @Test
    @DisplayName("TC-AUTH-10b Chưa đăng nhập mở /login: hiện form, điền sẵn tên đã ghi nhớ, xóa cookie password cũ")
    void tcAuth10b_loginPageShowsRememberedName() throws Exception {
        FakeHttp h = FakeHttp.get("/login").cookie("username", "admin").cookie("password", "123456");
        servlet.doGet(h.req, h.resp);
        assertEquals("/WEB-INF/views/login.jsp", h.forwardedTo);
        assertEquals("admin", h.attr("rememberedUsername"));
        assertEquals(0, h.addedCookie("password").orElseThrow().getMaxAge());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-AUTH-11 Đăng xuất → hủy phiên, về /login")
    void tcAuth11_logout() throws Exception {
        FakeHttp h = FakeHttp.get("/logout").loggedIn(Data.admin());
        servlet.doGet(h.req, h.resp);
        assertTrue(h.sessionInvalidated);
        assertNull(h.sessionUser());
        assertEquals("/login", h.redirect());
    }

    @Test
    @DisplayName("TC-AUTH-18 Mật khẩu có khoảng trắng cuối vẫn đăng nhập được (XParam cắt khoảng trắng)")
    void tcAuth18_passwordTrailingSpace() throws Exception {
        when(dao.user.findByUsername("admin")).thenReturn(Data.admin());
        FakeHttp h = login("admin", "123456 ");
        assertEquals("/dashboard", h.redirect());
    }
}
