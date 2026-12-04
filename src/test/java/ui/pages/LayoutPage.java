package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Khung chung sau khi đăng nhập: thanh menu bên trái, tên người dùng ở đầu trang, nút đăng xuất. */
public class LayoutPage extends BasePage {
    private static final By DISPLAY_NAME = By.cssSelector("header a[href$='/account'] b");
    private static final By ROLE_NAME = By.cssSelector("header a[href$='/account'] span");
    private static final By LOGOUT = By.cssSelector("aside a[href$='/logout']");
    private static final By PAGE_HEADING = By.cssSelector("header h2");

    public LayoutPage(WebDriver driver) {
        super(driver);
    }

    public String displayName() {
        return visible(DISPLAY_NAME).getText().trim();
    }

    public String roleName() {
        return visible(ROLE_NAME).getText().trim();
    }

    public String heading() {
        return visible(PAGE_HEADING).getText().trim();
    }

    public boolean hasMenu(String path) {
        return exists(By.cssSelector("aside a[href$='" + path + "']"));
    }

    public LoginPage logout() {
        submitAndWaitLink(LOGOUT);
        return new LoginPage(driver);
    }

    private void submitAndWaitLink(By link) {
        submitAndWait(visible(link));
    }

    public UsersPage users() {
        return new UsersPage(driver).open();
    }

    public ProductsPage products() {
        return new ProductsPage(driver).open();
    }

    public CategoriesPage categories() {
        return new CategoriesPage(driver).open();
    }

    /** Mở thẳng một địa chỉ trong ứng dụng (dùng để thử truy cập trái phép). */
    public LayoutPage openPath(String path) {
        go(path);
        return this;
    }
}
