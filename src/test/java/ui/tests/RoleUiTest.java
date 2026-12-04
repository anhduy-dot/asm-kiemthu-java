package ui.tests;

import org.openqa.selenium.By;
import org.testng.annotations.Test;
import ui.pages.LayoutPage;
import ui.pages.ReceiptsPage;
import ui.support.BaseUiTest;

import static org.testng.Assert.*;

/** Y4 – Giao diện theo vai trò (phân quyền hiển thị ở phía giao diện). */
public class RoleUiTest extends BaseUiTest {
    private static final By USERS_CARD = By.cssSelector("main a[href$='/admin/users']");

    @Test(groups = "regression", description = "TC-AUTH-17 / TC-RPT-12 Giao diện theo vai trò: nhân viên kho không có menu và thẻ số Nhân viên")
    public void dashboardByRole() {
        LayoutPage admin = loginAsAdmin();
        assertTrue(admin.hasMenu("/admin/users"));
        assertFalse(driver().findElements(USERS_CARD).isEmpty(), "Quản lý thấy thẻ số nhân viên");
        shot("Quản lý: có menu Nhân viên và thẻ số Nhân viên trên Tổng quan");
        admin.logout();

        LayoutPage staff = loginAsStaff();
        assertFalse(staff.hasMenu("/admin/users"));
        assertTrue(driver().findElements(USERS_CARD).isEmpty(), "Nhân viên kho không thấy thẻ số nhân viên");
        shot("Nhân viên kho (anhduy): không có menu Nhân viên, không có thẻ số Nhân viên");
    }

    @Test(groups = "regression", description = "TC-RCP-12 / TC-AUTH-17 Nút \"Duyệt\" phiếu nhập chỉ hiện với Quản lý")
    public void approveButtonOnlyForAdmin() {
        loginAsStaff();
        ReceiptsPage staff = new ReceiptsPage(driver()).open();
        int id = staff.create("NCC Selenium");
        assertFalse(staff.canApprove(), "nhân viên kho không thấy nút Duyệt");
        shot("Nhân viên kho tạo phiếu nhập #" + id + " → không có nút Duyệt");
        staff.logout();

        ReceiptsPage admin = new ReceiptsPage(driver());
        loginAsAdmin();
        admin.openReceipt(id);
        assertTrue(admin.canApprove(), "Quản lý thấy nút Duyệt");
        shot("Quản lý mở phiếu #" + id + " → có nút Duyệt");
        admin.delete();
        assertEquals(admin.toast(), "Đã xóa phiếu nhập");
    }
}
