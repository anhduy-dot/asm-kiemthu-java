package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;
import java.util.Optional;

/** Trang /admin/categories – CRUD danh mục (xóa thật, có hộp xác nhận). */
public class CategoriesPage extends LayoutPage {
    private static final By FORM = By.cssSelector("form[action$='/admin/categories']:not(.inline-form)");
    private static final By ROWS = By.cssSelector("tbody tr");

    public CategoriesPage(WebDriver driver) {
        super(driver);
    }

    public CategoriesPage open() {
        go("/admin/categories");
        visible(By.cssSelector("tbody"));
        return this;
    }

    public CategoriesPage save(String name) {
        WebElement form = visible(FORM);
        type(form.findElement(By.name("categoryName")), name);
        submitAndWait(form.findElement(By.cssSelector("button[type=submit]")));
        return this;
    }

    public List<String> names() {
        return driver.findElements(ROWS).stream().map(r -> r.findElements(By.tagName("td")))
                .filter(td -> td.size() > 1).map(td -> td.get(1).getText().trim()).toList();
    }

    public Optional<WebElement> row(String name) {
        return driver.findElements(ROWS).stream().filter(r -> {
            List<WebElement> td = r.findElements(By.tagName("td"));
            return td.size() > 1 && td.get(1).getText().trim().equals(name);
        }).findFirst();
    }

    public CategoriesPage edit(String name) {
        submitAndWait(row(name).orElseThrow().findElement(By.cssSelector("a[href*='edit=']")));
        return this;
    }

    public String formValue() {
        return visible(FORM).findElement(By.name("categoryName")).getDomProperty("value");
    }

    public String formButton() {
        return visible(FORM).findElement(By.cssSelector("button[type=submit]")).getText().trim();
    }

    public String delete(String name) {
        return submitWithConfirm(row(name).orElseThrow().findElement(By.cssSelector("form.inline-form button[type=submit]")));
    }

    public boolean hasForm() {
        return exists(FORM);
    }
}
