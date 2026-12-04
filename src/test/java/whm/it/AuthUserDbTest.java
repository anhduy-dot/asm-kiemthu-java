package whm.it;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.*;
import whm.entity.User;
import whm.filter.AuthFilter;
import whm.service.UserServiceImpl;
import whm.servlet.AuthServlet;
import whm.servlet.adm.UserServlet;
import whm.support.Data;
import whm.support.FakeHttp;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Y3 – Tích hợp đăng nhập + quản lý nhân viên trên CSDL thật (mật khẩu SHA-256 trong seed).
 * Test case: TC-AUTH-01, 04, 12, TC-USR-01, 06, 11, 12 – và luồng "đăng ký" (Quản lý tạo tài khoản → đăng nhập) của Y4.
 */
@DisplayName("[CSDL] Đăng nhập & nhân viên – luồng đăng ký tài khoản → đăng nhập")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuthUserDbTest extends DbTestBase {
    private final AuthServlet auth = new AuthServlet();
    private final UserServlet users = new UserServlet();
    private final UserServiceImpl userService = new UserServiceImpl();

    private FakeHttp login(String u, String p) throws Exception {
        FakeHttp h = FakeHttp.post("/login").param("username", u).param("password", p);
        auth.service(h.req, h.resp);
        return h;
    }

    private FakeHttp usersPost(Object... kv) throws Exception {
        FakeHttp h = FakeHttp.post("/admin/users").loggedIn(Data.admin());
        for (int i = 0; i < kv.length; i += 2)
            h.param((String) kv[i], kv[i + 1]);
        users.service(h.req, h.resp);
        return h;
    }

    @Test
    @Order(1)
    @DisplayName("TC-AUTH-01 (CSDL) admin / 123456 đăng nhập được → /dashboard")
    void tcAuth01_realLogin() throws Exception {
        assertEquals("/dashboard", login("admin", "123456").redirect());
        assertEquals("Sai tên đăng nhập hoặc mật khẩu", login("admin", "sai123").attr("flashError"));
    }

    @Test
    @Order(2)
    @DisplayName("TC-AUTH-04 (CSDL) ndangkhoa bị vô hiệu hóa → không đăng nhập được")
    void tcAuth04_inactive() throws Exception {
        assertEquals("/dashboard", login("ndangkhoa", "1234567").redirect(), "trước khi khóa đăng nhập được");
        userService.deactivate(3);
        assertNull(login("ndangkhoa", "1234567").redirect());
        userService.activate(3);
    }

    @Test
    @Order(3)
    @DisplayName("TC-USR-01 (CSDL) \"Đăng ký\": Quản lý tạo nv_test → nv_test đăng nhập được")
    void tcUsr01_registerThenLogin() throws Exception {
        FakeHttp h = usersPost("username", "nv_test", "fullName", "Nhân viên Test", "email", "nv.test@whm.local",
                "roleId", 2, "password", "123456");
        assertEquals("Đã lưu nhân viên", h.flashSuccess());
        FakeHttp in = login("nv_test", "123456");
        assertEquals("/dashboard", in.redirect());
        assertFalse(in.sessionUser().isAdmin());
    }

    @Test
    @Order(4)
    @DisplayName("Trang Nhân viên (doGet) đọc danh sách, vai trò, ID xóa được từ CSDL")
    void usersPage() throws Exception {
        FakeHttp h = FakeHttp.get("/admin/users").loggedIn(Data.admin());
        users.service(h.req, h.resp);
        assertEquals(4, ((List<?>) h.attr("users")).size());
        assertEquals(2, ((List<?>) h.attr("roles")).size());
        assertTrue(((java.util.Set<?>) h.attr("deletableIds")).contains(userService.findByUsername("nv_test").getUserId()));
    }

    @Test
    @Order(5)
    @DisplayName("TC-USR-06 (CSDL) Sửa nv_test, để trống mật khẩu → vẫn đăng nhập bằng 123456")
    void tcUsr06_editKeepsPassword() throws Exception {
        User nv = userService.findByUsername("nv_test");
        usersPost("id", nv.getUserId(), "username", "nv_test", "fullName", "Nhân viên Test (sửa)", "roleId", 2,
                "isActive", "on", "password", "");
        assertEquals("Nhân viên Test (sửa)", userService.findById(nv.getUserId()).getFullName());
        assertEquals("/dashboard", login("nv_test", "123456").redirect());
    }

    @Test
    @Order(6)
    @DisplayName("TC-AUTH-12 (CSDL) Vô hiệu hóa nv_test khi đang đăng nhập → bị đăng xuất ở request kế tiếp")
    void tcAuth12_deactivatedWhileSignedIn() throws Exception {
        FakeHttp session = login("nv_test", "123456");
        User signedIn = session.sessionUser();
        usersPost("action", "deactivate", "id", signedIn.getUserId());

        FakeHttp next = FakeHttp.get("/admin/receipts").loggedIn(signedIn);
        FilterChain chain = mock(FilterChain.class);
        new AuthFilter().doFilter(next.req, next.resp, chain);

        assertEquals("/login", next.redirect());
        verifyNoInteractions(chain);
        usersPost("action", "activate", "id", signedIn.getUserId());
    }

    @Test
    @Order(7)
    @DisplayName("TC-USR-12 (CSDL) Xóa anhduy (đã tạo 1 phiếu) → bị chặn")
    void tcUsr12_deleteWithDocuments() throws Exception {
        assertEquals("Không thể xóa \"anhduy\" vì đã tạo hoặc duyệt 1 phiếu (cần giữ lịch sử). "
                + "Hãy vô hiệu hóa tài khoản này thay vì xóa.", usersPost("action", "delete", "id", 4).flashError());
        assertNotNull(userService.findById(4));
    }

    @Test
    @Order(8)
    @DisplayName("TC-USR-11 (CSDL) Xóa nv_test (chưa có phiếu) → xóa khỏi CSDL")
    void tcUsr11_deleteWithoutDocuments() throws Exception {
        int id = userService.findByUsername("nv_test").getUserId();
        assertEquals("Đã xóa nhân viên \"nv_test\"", usersPost("action", "delete", "id", id).flashSuccess());
        assertNull(userService.findById(id));
    }
}
