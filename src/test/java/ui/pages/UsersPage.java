package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;
import java.util.Optional;

/** Trang /admin/users (chỉ Quản lý). "Đăng ký" tài khoản mới = Quản lý thêm nhân viên ở đây. */
public class UsersPage extends LayoutPage {
    private static final By FORM = By.cssSelector("form[action$='/admin/users']:not(.inline-form)");
    private static final By ROWS = By.cssSelector("tbody tr");

    public UsersPage(WebDriver driver) {
        super(driver);
    }

    public UsersPage open() {
        go("/admin/users");
        visible(FORM);
        return this;
    }

    public UsersPage register(String username, String fullName, String email, String role, String password) {
        WebElement form = visible(FORM);
        type(form.findElement(By.name("username")), username);
        type(form.findElement(By.name("fullName")), fullName);
        type(form.findElement(By.name("email")), email);
        selectByText(By.cssSelector("form[action$='/admin/users']:not(.inline-form) select[name=roleId]"), role);
        type(form.findElement(By.name("password")), password);
        submitAndWait(form.findElement(By.cssSelector("button[type=submit]")));
        return this;
    }

    public Optional<WebElement> row(String username) {
        List<WebElement> rows = driver.findElements(ROWS);
        return rows.stream().filter(r -> {
            List<WebElement> tds = r.findElements(By.tagName("td"));
            return tds.size() > 1 && tds.get(1).getText().trim().equals(username);
        }).findFirst();
    }

    /** Cột Trạng thái: "Hoạt động" / "Khóa" */
    public String status(String username) {
        return row(username).orElseThrow().findElements(By.tagName("td")).get(5).getText().trim();
    }

    public String deleteUser(String username) {
        WebElement btn = row(username).orElseThrow()
                .findElement(By.cssSelector("form.inline-form input[name=action][value=delete]"))
                .findElement(By.xpath("./ancestor::form")).findElement(By.cssSelector("button[type=submit]"));
        return submitWithConfirm(btn);
    }
}
