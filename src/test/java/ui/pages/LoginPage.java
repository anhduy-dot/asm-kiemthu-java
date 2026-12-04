package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** Trang /login */
public class LoginPage extends BasePage {
    private static final By USERNAME = By.name("username");
    private static final By PASSWORD = By.name("password");
    private static final By REMEMBER = By.name("remember");
    private static final By SUBMIT = By.cssSelector("form[action$='/login'] button[type=submit]");
    private static final By ERROR = By.cssSelector("[data-flash-inline=error]");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public LoginPage open() {
        go("/login");
        visible(USERNAME);
        return this;
    }

    public LoginPage fill(String username, String password, boolean remember) {
        type(USERNAME, username);
        type(PASSWORD, password);
        WebElement box = visible(REMEMBER);
        if (box.isSelected() != remember)
            box.click();
        return this;
    }

    /** Bấm Đăng nhập (có chờ chuyển trang). */
    public void submit() {
        submitAndWait(visible(SUBMIT));
    }

    /** Bấm Đăng nhập khi biết trình duyệt sẽ chặn (ô bắt buộc để trống) – không chờ chuyển trang. */
    public void clickSubmitOnly() {
        visible(SUBMIT).click();
    }

    public LayoutPage loginSuccess(String username, String password) {
        fill(username, password, false).submit();
        wait.until(ExpectedConditions.urlContains("/dashboard"));
        return new LayoutPage(driver);
    }

    public LoginPage loginExpectingError(String username, String password) {
        fill(username, password, false).submit();
        return this;
    }

    public String error() {
        return visible(ERROR).getText().trim();
    }

    public String usernameValue() {
        return visible(USERNAME).getDomProperty("value");
    }

    public boolean rememberChecked() {
        return visible(REMEMBER).isSelected();
    }

    /** Thông báo kiểm tra hợp lệ HTML5 của trình duyệt (ô required). */
    public String validationMessage(String field) {
        return (String) ((JavascriptExecutor) driver).executeScript("return arguments[0].validationMessage", visible(By.name(field)));
    }

    public boolean isOpen() {
        return path().startsWith("/login") && exists(USERNAME);
    }
}
