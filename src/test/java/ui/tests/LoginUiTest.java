package ui.tests;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import ui.pages.LayoutPage;
import ui.pages.LoginPage;
import ui.support.BaseUiTest;
import ui.support.UiConfig;

import static org.testng.Assert.*;

/** Y4 – Kiểm thử tự động ĐĂNG NHẬP / ĐĂNG XUẤT qua giao diện (Selenium + TestNG, Page Object). */
public class LoginUiTest extends BaseUiTest {

    @Test(groups = { "smoke", "regression" }, description = "TC-AUTH-01 Đăng nhập Quản lý thành công → trang Tổng quan")
    public void loginAdminSuccess() {
        LoginPage login = loginPage();
        shot("Mở trang đăng nhập " + UiConfig.url("/login"));
        login.fill(UiConfig.ADMIN, UiConfig.ADMIN_PASSWORD, false);
        shot("Nhập admin / ****** rồi bấm ĐĂNG NHẬP");
        login.submit();

        LayoutPage home = new LayoutPage(driver());
        assertEquals(home.path(), "/dashboard");
        assertEquals(home.displayName(), "Quản lý kho");
        assertEquals(home.roleName(), "Quản lý");
        assertTrue(home.hasMenu("/admin/users"), "Quản lý thấy menu Nhân viên");
        shot("Đăng nhập thành công → /dashboard, hiển thị \"Quản lý kho\"");
    }

    @DataProvider(name = "saiThongTin")
    public Object[][] invalidLogins() {
        return new Object[][] {
                { "TC-AUTH-02", "admin", "sai123" },
                { "TC-AUTH-03", "khongtontai", "123456" },
        };
    }

    @Test(groups = "regression", dataProvider = "saiThongTin",
            description = "TC-AUTH-02/03 Đăng nhập sai → ở lại /login, báo lỗi, giữ tên đăng nhập")
    public void loginRejected(String tc, String username, String password) {
        LoginPage login = loginPage().loginExpectingError(username, password);
        assertTrue(login.isOpen(), "vẫn ở trang đăng nhập");
        assertEquals(login.error(), "Sai tên đăng nhập hoặc mật khẩu");
        assertEquals(login.usernameValue(), username);
        shot(tc + ": " + username + " / " + password + " → \"" + login.error() + "\"");
    }

    @Test(groups = "regression", description = "TC-AUTH-05 Bỏ trống tên đăng nhập và mật khẩu → trình duyệt chặn gửi (required)")
    public void emptyFieldsBlockedByBrowser() {
        LoginPage login = loginPage();
        login.clickSubmitOnly();
        assertTrue(login.isOpen());
        assertFalse(login.validationMessage("username").isEmpty(), "ô tên đăng nhập báo bắt buộc");
        step("validationMessage = \"" + login.validationMessage("username") + "\"");
        shot("Bấm ĐĂNG NHẬP khi để trống → trình duyệt hiện cảnh báo, không gửi form");
    }

    @Test(groups = "regression", description = "TC-AUTH-06 Ghi nhớ đăng nhập → lần sau ô tên đăng nhập điền sẵn")
    public void rememberUsername() {
        LoginPage login = loginPage();
        login.fill(UiConfig.ADMIN, UiConfig.ADMIN_PASSWORD, true).submit();
        LoginPage again = new LayoutPage(driver()).logout();
        assertEquals(again.usernameValue(), UiConfig.ADMIN);
        assertTrue(again.rememberChecked());
        assertNull(driver().manage().getCookieNamed("password"), "không có cookie chứa mật khẩu");
        assertEquals(driver().manage().getCookieNamed("username").getValue(), UiConfig.ADMIN);
        shot("Đăng xuất rồi mở lại /login: ô tên đăng nhập điền sẵn \"admin\", ô Ghi nhớ được tick");
    }

    @Test(groups = { "smoke", "regression" }, description = "TC-AUTH-11 Đăng xuất → về /login; mở lại /dashboard bị chuyển về /login")
    public void logout() {
        LayoutPage home = loginAsAdmin();
        LoginPage login = home.logout();
        assertTrue(login.isOpen());
        shot("Bấm Đăng xuất → về trang đăng nhập");
        driver().get(UiConfig.url("/dashboard"));
        assertTrue(new LoginPage(driver()).isOpen(), "phiên đã hủy → bị chuyển về /login");
        shot("Mở lại /dashboard sau khi đăng xuất → bị chuyển về /login");
    }

    @Test(groups = "regression", description = "TC-AUTH-08 Chưa đăng nhập vào thẳng /admin/products → chuyển về /login")
    public void protectedPageRequiresLogin() {
        driver().get(UiConfig.url("/admin/products"));
        assertTrue(new LoginPage(driver()).isOpen());
        shot("Gõ thẳng /admin/products khi chưa đăng nhập → /login");
    }
}
