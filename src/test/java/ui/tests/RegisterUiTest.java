package ui.tests;

import org.testng.annotations.Test;
import ui.pages.LayoutPage;
import ui.pages.LoginPage;
import ui.pages.UsersPage;
import ui.support.BaseUiTest;
import ui.support.UiConfig;

import static org.testng.Assert.*;

/**
 * Y4 – Kiểm thử tự động ĐĂNG KÝ tài khoản.
 * Ứng dụng không có trang tự đăng ký: tài khoản mới do Quản lý tạo ở trang Nhân viên (đã ghi trong Test Plan Y2),
 * nên kịch bản "đăng ký" = Quản lý tạo tài khoản → tài khoản mới đăng nhập được, đúng quyền Nhân viên kho.
 */
public class RegisterUiTest extends BaseUiTest {
    private final String username = "nv_sel_" + UiConfig.uniqueSuffix();
    private final String fullName = "Nhân viên Selenium " + username.substring(7);

    @Test(groups = { "smoke", "regression" }, description = "TC-USR-01 Đăng ký tài khoản mới (Quản lý thêm nhân viên) → trạng thái Hoạt động")
    public void registerAccount() {
        UsersPage users = loginAsAdmin().users();
        shot("Quản lý mở trang Nhân viên");
        users.register(username, fullName, username + "@whm.local", "Nhân viên kho", "123456");
        assertEquals(users.toast(), "Đã lưu nhân viên");
        assertTrue(users.row(username).isPresent(), "tài khoản mới xuất hiện trong bảng");
        assertEquals(users.status(username), "Hoạt động");
        shot("Đăng ký " + username + " → \"Đã lưu nhân viên\", trạng thái Hoạt động");
    }

    @Test(groups = { "smoke", "regression" }, dependsOnMethods = "registerAccount",
            description = "TC-USR-01b Tài khoản vừa đăng ký đăng nhập được, đúng quyền Nhân viên kho (không có menu Nhân viên)")
    public void loginWithNewAccount() {
        LayoutPage home = loginPage().loginSuccess(username, "123456");
        assertEquals(home.displayName(), fullName);
        assertEquals(home.roleName(), "Nhân viên kho");
        assertFalse(home.hasMenu("/admin/users"), "TC-AUTH-17: nhân viên kho không thấy menu Nhân viên");
        shot("Tài khoản mới " + username + " đăng nhập thành công – vai trò Nhân viên kho");
    }

    @Test(groups = "regression", dependsOnMethods = "registerAccount",
            description = "TC-AUTH-14 Tài khoản mới (Nhân viên kho) gõ thẳng /admin/users → bị chặn, báo không có quyền")
    public void newAccountCannotOpenUsers() {
        LayoutPage home = loginPage().loginSuccess(username, "123456");
        home.openPath("/admin/users");
        assertEquals(home.path(), "/dashboard");
        assertEquals(home.toast(), "Bạn không có quyền truy cập chức năng này");
        shot("Nhân viên kho vào /admin/users → về Tổng quan + thông báo không có quyền");
    }

    @Test(groups = "regression", description = "TC-USR-03/04 Đăng ký không hợp lệ: trùng tên đăng nhập, mật khẩu 5 ký tự")
    public void registerValidation() {
        UsersPage users = loginAsAdmin().users();
        users.register("admin", "Trùng tên", "trung@whm.local", "Nhân viên kho", "123456");
        assertEquals(users.toast(), "Tên đăng nhập đã tồn tại");
        shot("TC-USR-03: đăng ký trùng \"admin\" → \"Tên đăng nhập đã tồn tại\"");
        users.open().register("nv_ngan_" + UiConfig.uniqueSuffix(), "Mật khẩu ngắn", "ngan@whm.local", "Nhân viên kho", "12345");
        assertEquals(users.toast(), "Mật khẩu phải từ 6 ký tự");
        shot("TC-USR-04: mật khẩu 5 ký tự → \"Mật khẩu phải từ 6 ký tự\"");
    }

    @Test(groups = { "smoke", "regression" }, dependsOnMethods = { "loginWithNewAccount", "newAccountCannotOpenUsers" },
            ignoreMissingDependencies = true, alwaysRun = true,
            description = "TC-USR-11 Dọn dữ liệu: xóa tài khoản vừa đăng ký (chưa có phiếu) → không còn trong bảng")
    public void deleteRegisteredAccount() {
        UsersPage users = loginAsAdmin().users();
        if (users.row(username).isEmpty())
            return;
        String question = users.deleteUser(username);
        assertTrue(question.contains(username));
        assertEquals(users.toast(), "Đã xóa nhân viên \"" + username + "\"");
        assertTrue(users.row(username).isEmpty());
        shot("Xóa " + username + " (hộp xác nhận → Xóa vĩnh viễn) → \"Đã xóa nhân viên\"");
        LoginPage login = users.logout();
        login.loginExpectingError(username, "123456");
        assertEquals(login.error(), "Sai tên đăng nhập hoặc mật khẩu");
    }
}
