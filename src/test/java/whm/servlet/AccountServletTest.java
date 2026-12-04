package whm.servlet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import whm.entity.User;
import whm.support.DaoMocks;
import whm.support.Data;
import whm.support.FakeHttp;
import whm.util.XAuth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Y3 – AccountServlet.doPost(/account): đổi mật khẩu. Test case: TC-ACC-01…06 */
@DisplayName("AccountServlet – đổi mật khẩu")
class AccountServletTest {
    private final DaoMocks dao = new DaoMocks();
    private final AccountServlet servlet = dao.wire(new AccountServlet());
    /** bản ghi admin "trong CSDL" — service đọc ra, sửa mật khẩu rồi update */
    private final User adminInDb = Data.admin();

    @BeforeEach
    void setUp() {
        when(dao.user.findById(1)).thenReturn(adminInDb);
    }

    private FakeHttp change(String oldPw, String newPw, String confirm) throws Exception {
        FakeHttp h = FakeHttp.post("/account").loggedIn(Data.admin())
                .param("oldPassword", oldPw).param("newPassword", newPw).param("confirmPassword", confirm);
        servlet.doPost(h.req, h.resp);
        assertEquals("/account", h.redirect());
        return h;
    }

    private void assertNotChanged(FakeHttp h, String error) {
        assertEquals(error, h.flashError());
        assertNull(h.flashSuccess());
        verify(dao.user, never()).update(any());
        assertTrue(XAuth.matches("123456", adminInDb.getPassword()), "mật khẩu trong CSDL giữ nguyên");
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-ACC-01 Đổi mật khẩu thành công, vẫn ở /account, đăng nhập lại bằng mật khẩu mới được")
    void tcAcc01_success() throws Exception {
        FakeHttp h = change("123456", "abc123", "abc123");

        assertEquals("Đổi mật khẩu thành công", h.flashSuccess());
        verify(dao.user).update(adminInDb);
        assertTrue(XAuth.matches("abc123", adminInDb.getPassword()), "CSDL lưu hash của mật khẩu mới");
        assertFalse(h.sessionInvalidated, "không bị đăng xuất");
        assertEquals(adminInDb.getPassword(), h.sessionUser().getPassword(),
                "user trong phiên cập nhật mật khẩu mới → AuthFilter không tưởng tài khoản bị người khác sửa");
    }

    @Test
    @DisplayName("TC-ACC-02 Mật khẩu mới 5 ký tự (biên dưới - 1) bị từ chối")
    void tcAcc02_fiveChars() throws Exception {
        assertNotChanged(change("123456", "abc12", "abc12"), "Mật khẩu mới phải từ 6 ký tự");
    }

    @Test
    @DisplayName("TC-ACC-03 Mật khẩu mới đúng 6 ký tự (biên) được chấp nhận")
    void tcAcc03_sixChars() throws Exception {
        assertEquals("Đổi mật khẩu thành công", change("123456", "abc123", "abc123").flashSuccess());
    }

    @Test
    @DisplayName("TC-ACC-04 Xác nhận mật khẩu không khớp")
    void tcAcc04_confirmMismatch() throws Exception {
        assertNotChanged(change("123456", "abc123", "abc124"), "Xác nhận mật khẩu không khớp");
    }

    @Test
    @DisplayName("TC-ACC-05 Sai mật khẩu hiện tại")
    void tcAcc05_wrongOldPassword() throws Exception {
        assertNotChanged(change("sai-mk", "abc123", "abc123"), "Mật khẩu hiện tại không đúng");
    }

    @Test
    @DisplayName("TC-ACC-06 Nhiều lỗi cùng lúc → chỉ báo lỗi đầu tiên (độ dài)")
    void tcAcc06_multipleErrors() throws Exception {
        assertNotChanged(change("sai-mk", "abc", "xyz"), "Mật khẩu mới phải từ 6 ký tự");
    }
}
