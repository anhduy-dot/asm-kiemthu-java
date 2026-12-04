package ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;
import java.util.Optional;

/** Trang /admin/products – CRUD sản phẩm (xóa = ngừng kinh doanh để giữ lịch sử phiếu). */
public class ProductsPage extends LayoutPage {
    private static final By FILTER_FORM = By.cssSelector("form[method=get][action$='/admin/products']");
    private static final By EDIT_FORM = By.cssSelector("form[method=post][action$='/admin/products']:not(.inline-form)");
    private static final By ROWS = By.cssSelector("tbody tr");

    public ProductsPage(WebDriver driver) {
        super(driver);
    }

    public ProductsPage open() {
        go("/admin/products");
        visible(FILTER_FORM);
        return this;
    }

    public boolean hasEditForm() {
        return exists(EDIT_FORM);
    }

    public ProductsPage search(String keyword) {
        WebElement form = visible(FILTER_FORM);
        type(form.findElement(By.name("keyword")), keyword);
        submitAndWait(form.findElement(By.cssSelector("button[type=submit]")));
        return this;
    }

    /** Điền form Thêm / Cập nhật sản phẩm rồi lưu. Tham số null = giữ nguyên giá trị đang có. */
    public ProductsPage save(String name, String category, String unit, Integer min, Integer max) {
        WebElement form = visible(EDIT_FORM);
        if (name != null) type(form.findElement(By.name("productName")), name);
        if (category != null) selectByText(By.cssSelector("form[method=post][action$='/admin/products']:not(.inline-form) select[name=categoryId]"), category);
        if (unit != null) type(form.findElement(By.name("unit")), unit);
        if (min != null) type(form.findElement(By.name("minStock")), min);
        if (max != null) type(form.findElement(By.name("maxStock")), max);
        submitAndWait(form.findElement(By.cssSelector("button[type=submit]")));
        return this;
    }

    /** Ô tên có cả ảnh/biểu tượng (chữ "inventory_2" của Material Symbols) → chỉ đọc thẻ span tên. */
    private static String nameIn(WebElement nameCell) {
        return nameCell.findElement(By.cssSelector("span.font-medium")).getText().trim();
    }

    public List<String> names() {
        return driver.findElements(ROWS).stream().map(r -> r.findElements(By.tagName("td")))
                .filter(td -> td.size() > 6).map(td -> nameIn(td.get(1))).toList();
    }

    public Optional<WebElement> row(String name) {
        return driver.findElements(ROWS).stream().filter(r -> {
            List<WebElement> td = r.findElements(By.tagName("td"));
            return td.size() > 6 && nameIn(td.get(1)).equals(name);
        }).findFirst();
    }

    private String cell(String name, int index) {
        return row(name).orElseThrow().findElements(By.tagName("td")).get(index).getText().trim();
    }

    public String category(String name) { return cell(name, 2); }
    public String unit(String name) { return cell(name, 3); }
    public String minStock(String name) { return cell(name, 4); }
    public String maxStock(String name) { return cell(name, 5); }
    /** "Đang bán" / "Ngừng bán" */
    public String status(String name) { return cell(name, 6); }

    public ProductsPage edit(String name) {
        submitAndWait(row(name).orElseThrow().findElement(By.cssSelector("a[title='Sửa']")));
        return this;
    }

    public String formName() {
        return visible(EDIT_FORM).findElement(By.name("productName")).getDomProperty("value");
    }

    public String formHeading() {
        return visible(By.cssSelector("h3")).getText().trim();
    }

    /** Nút "Ngừng bán" → hộp xác nhận → đồng ý. Trả về nội dung hộp xác nhận. */
    public String deactivate(String name) {
        return submitWithConfirm(row(name).orElseThrow().findElement(By.cssSelector("button[title='Ngừng bán']")));
    }

    public String activate(String name) {
        return submitWithConfirm(row(name).orElseThrow().findElement(By.cssSelector("button[title='Kích hoạt']")));
    }
}
