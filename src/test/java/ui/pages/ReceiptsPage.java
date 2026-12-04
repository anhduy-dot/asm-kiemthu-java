package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** Trang /admin/receipts – phiếu nhập kho (dùng để kiểm giao diện theo vai trò: nút Duyệt chỉ Quản lý thấy). */
public class ReceiptsPage extends LayoutPage {
    private static final By CREATE_FORM = By.cssSelector("form[action$='/admin/receipts']:has(input[name=action][value=create])");
    private static final By APPROVE_BTN = By.cssSelector("form.inline-form:has(input[name=action][value=approve]) button[type=submit]");
    private static final By DELETE_BTN = By.cssSelector("form.inline-form:has(input[name=action][value=delete]) button[type=submit]");

    public ReceiptsPage(WebDriver driver) {
        super(driver);
    }

    public ReceiptsPage open() {
        go("/admin/receipts");
        visible(CREATE_FORM);
        return this;
    }

    public ReceiptsPage openReceipt(int id) {
        go("/admin/receipts?view=" + id);
        return this;
    }

    /** Tạo phiếu nhập; trả về số phiếu đọc từ thông báo "Đã tạo phiếu nhập #N". */
    public int create(String supplier) {
        WebElement form = visible(CREATE_FORM);
        type(form.findElement(By.name("supplierName")), supplier);
        submitAndWait(form.findElement(By.cssSelector("button[type=submit]")));
        String msg = toast();
        return Integer.parseInt(msg.replaceAll(".*#(\\d+).*", "$1"));
    }

    public boolean canApprove() {
        return exists(APPROVE_BTN);
    }

    public String delete() {
        return submitWithConfirm(visible(DELETE_BTN));
    }
}
