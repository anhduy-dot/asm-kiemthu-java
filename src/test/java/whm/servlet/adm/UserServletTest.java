package whm.servlet.adm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import whm.entity.User;
import whm.support.DaoMocks;
import whm.support.Data;
import whm.support.FakeHttp;
import whm.util.XAuth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Y3 – UserServlet.doPost(save, deactivate, activate, delete). Test case: TC-USR-01…13, 15 */
@DisplayName("UserServlet – quản lý nhân viên")
class UserServletTest {
    private final DaoMocks dao = new DaoMocks();
    private final UserServlet servlet = dao.wire(new UserServlet());
    private User nvTest;

    @BeforeEach
    void data() {
        when(dao.user.findByUsername("admin")).thenReturn(Data.admin());
        when(dao.user.findByUsername("anhduy")).thenReturn(Data.staff());
        when(dao.user.findById(1)).thenReturn(Data.admin());
        when(dao.user.findById(4)).thenReturn(Data.staff());
        nvTest = Data.user(5, "nv_test", 2, "123456");
        when(dao.user.findById(5)).thenReturn(nvTest);
        when(dao.user.countActiveAdmins()).thenReturn(1L);
    }

    private FakeHttp post(Object... kv) throws Exception {
        FakeHttp h = FakeHttp.post("/admin/users").loggedIn(Data.admin());
        for (int i = 0; i < kv.length; i += 2)
            h.param((String) kv[i], kv[i + 1]);
        servlet.doPost(h.req, h.resp);
        assertEquals("/admin/users", h.redirect());
        return h;
    }

    private FakeHttp create(String username, String password, String email) throws Exception {
        return post("username", username, "fullName", "Nhân viên Test", "email", email, "roleId", 2, "password", password);
    }

    private User created() {
        ArgumentCaptor<User> c = ArgumentCaptor.forClass(User.class);
        verify(dao.user).create(c.capture());
        return c.getValue();
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-USR-01 Thêm nhân viên (\"đăng ký\" tài khoản) → Hoạt động, mật khẩu được băm")
    void tcUsr01_create() throws Exception {
        FakeHttp h = create("nv_test", "123456", "nv.test@whm.local");

        assertEquals("Đã lưu nhân viên", h.flashSuccess());
        User u = created();
        assertAll(() -> assertEquals("nv_test", u.getUsername()),
                () -> assertEquals(2, u.getRole().getRoleId()),
                () -> assertTrue(u.getIsActive()),
                () -> assertEquals(XAuth.hash("123456"), u.getPassword(), "không lưu mật khẩu dạng chữ thường"));
    }

    @Test
    @DisplayName("TC-USR-02 Tên đăng nhập trống")
    void tcUsr02_noUsername() throws Exception {
        assertEquals("Tên đăng nhập là bắt buộc", create("", "123456", null).flashError());
        verify(dao.user, never()).create(any());
    }

    @Test
    @DisplayName("TC-USR-03 Trùng tên đăng nhập")
    void tcUsr03_duplicateUsername() throws Exception {
        assertEquals("Tên đăng nhập đã tồn tại", create("admin", "123456", null).flashError());
        verify(dao.user, never()).create(any());
    }

    @Test
    @DisplayName("TC-USR-04 Mật khẩu 5 ký tự (biên dưới - 1)")
    void tcUsr04_fiveChars() throws Exception {
        assertEquals("Mật khẩu phải từ 6 ký tự", create("nv_test", "12345", null).flashError());
        verify(dao.user, never()).create(any());
    }

    @Test
    @DisplayName("TC-USR-05 Mật khẩu 6 ký tự (biên)")
    void tcUsr05_sixChars() throws Exception {
        assertEquals("Đã lưu nhân viên", create("nv_test", "123456", null).flashSuccess());
    }

    @Test
    @DisplayName("TC-USR-06 Sửa nhân viên, để trống mật khẩu → giữ mật khẩu cũ")
    void tcUsr06_editKeepsPassword() throws Exception {
        when(dao.user.findByUsername("nv_test")).thenReturn(nvTest);

        FakeHttp h = post("id", 5, "username", "nv_test", "fullName", "Tên mới", "roleId", 2, "isActive", "on", "password", "");

        assertEquals("Đã lưu nhân viên", h.flashSuccess());
        ArgumentCaptor<User> c = ArgumentCaptor.forClass(User.class);
        verify(dao.user).update(c.capture());
        assertTrue(XAuth.matches("123456", c.getValue().getPassword()));
        assertEquals("Tên mới", c.getValue().getFullName());
    }

    @Test
    @DisplayName("TC-USR-07 Sửa tên đăng nhập trùng người khác")
    void tcUsr07_editDuplicate() throws Exception {
        assertEquals("Tên đăng nhập đã tồn tại", post("id", 5, "username", "anhduy", "roleId", 2).flashError());
        verify(dao.user, never()).update(any());
    }

    @Test
    @DisplayName("TC-USR-08 Vô hiệu hóa nhân viên → trạng thái Khóa (đăng xuất kiểm ở TC-AUTH-12)")
    void tcUsr08_deactivate() throws Exception {
        FakeHttp h = post("action", "deactivate", "id", 5);
        assertEquals("Đã vô hiệu hóa nhân viên", h.flashSuccess());
        assertFalse(nvTest.getIsActive());
        verify(dao.user).update(nvTest);
    }

    @Test
    @DisplayName("TC-USR-09 Vô hiệu hóa chính mình")
    void tcUsr09_deactivateSelf() throws Exception {
        assertEquals("Không thể vô hiệu hóa chính mình", post("action", "deactivate", "id", 1).flashError());
        verify(dao.user, never()).update(any());
    }

    @Test
    @DisplayName("TC-USR-10 Kích hoạt lại nhân viên")
    void tcUsr10_activate() throws Exception {
        nvTest.setIsActive(false);
        assertEquals("Đã mở khóa nhân viên", post("action", "activate", "id", 5).flashSuccess());
        assertTrue(nvTest.getIsActive());
    }

    @Test
    @DisplayName("TC-USR-11 Xóa nhân viên chưa có phiếu")
    void tcUsr11_deleteWithoutDocuments() throws Exception {
        when(dao.user.countDocuments(5)).thenReturn(0L);
        assertEquals("Đã xóa nhân viên \"nv_test\"", post("action", "delete", "id", 5).flashSuccess());
        verify(dao.user).deleteById(5);
    }

    @Test
    @DisplayName("TC-USR-12 Xóa nhân viên đã có phiếu → chặn, gợi ý vô hiệu hóa")
    void tcUsr12_deleteWithDocuments() throws Exception {
        when(dao.user.countDocuments(4)).thenReturn(1L);
        assertEquals("Không thể xóa \"anhduy\" vì đã tạo hoặc duyệt 1 phiếu (cần giữ lịch sử). "
                + "Hãy vô hiệu hóa tài khoản này thay vì xóa.", post("action", "delete", "id", 4).flashError());
        verify(dao.user, never()).deleteById(any());
    }

    @Test
    @DisplayName("TC-USR-13 Xóa chính mình")
    void tcUsr13_deleteSelf() throws Exception {
        assertEquals("Không thể xóa tài khoản đang đăng nhập", post("action", "delete", "id", 1).flashError());
        verify(dao.user, never()).deleteById(any());
    }

    @Test
    @Tag("defect")
    @DisplayName("TC-USR-15a [DEF-05] Email sai định dạng phải bị từ chối")
    void tcUsr15a_invalidEmail() throws Exception {
        FakeHttp h = create("nv_test", "123456", "abc");
        assertEquals("Email không hợp lệ", h.flashError(), "DEF-05: email 'abc' vẫn được lưu");
        verify(dao.user, never()).create(any());
    }

    @Test
    @Tag("defect")
    @DisplayName("TC-USR-15b [DEF-05] Email trùng người khác phải bị từ chối")
    void tcUsr15b_duplicateEmail() throws Exception {
        when(dao.user.findByEmail("admin@whm.local")).thenReturn(Data.admin());
        FakeHttp h = create("nv_test", "123456", "admin@whm.local");
        assertEquals("Email đã được sử dụng", h.flashError(), "DEF-05: 2 tài khoản cùng email → quên mật khẩu chỉ gửi cho 1 người");
        verify(dao.user, never()).create(any());
    }
}
