package ui.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import ui.support.UiConfig;

import java.time.Duration;

/** Hàm dùng chung cho mọi Page Object: chờ phần tử, nhập liệu, submit form, đọc toast, hộp xác nhận. */
public abstract class BasePage {
    protected static final By TOAST = By.cssSelector("#ui-toasts .ui-toast .ui-toast__msg");
    protected static final By CONFIRM_OK = By.cssSelector(".ui-modal.open .ui-modal__btn--ok");
    protected static final By CONFIRM_MSG = By.cssSelector(".ui-modal.open .ui-modal__msg");

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    protected void go(String path) {
        driver.get(UiConfig.url(path));
    }

    protected WebElement visible(By by) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    protected boolean exists(By by) {
        return !driver.findElements(by).isEmpty();
    }

    protected void type(WebElement input, Object value) {
        input.clear();
        input.sendKeys(String.valueOf(value));
    }

    protected void type(By by, Object value) {
        type(visible(by), value);
    }

    protected void selectByText(By by, String text) {
        new Select(visible(by)).selectByVisibleText(text);
    }

    /**
     * Trang cũ đã bị thay thế chưa. Giống ExpectedConditions.stalenessOf nhưng coi cả lỗi
     * "Node with given id does not belong to the document" của chromedriver (gặp khi đang chuyển trang) là đã stale.
     */
    protected static ExpectedCondition<Boolean> replaced(WebElement oldPage) {
        return d -> {
            try {
                oldPage.isEnabled();
                return false;
            } catch (StaleElementReferenceException e) {
                return true;
            } catch (WebDriverException e) {
                if (String.valueOf(e.getMessage()).contains("does not belong to the document"))
                    return true;
                throw e;
            }
        };
    }

    /** Bấm nút gửi form rồi chờ trang mới tải xong (trang cũ "stale"). */
    protected void submitAndWait(WebElement button) {
        WebElement html = driver.findElement(By.tagName("html"));
        button.click();
        wait.until(replaced(html));
        wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
    }

    /** Bấm nút có hộp xác nhận [data-confirm] → chờ hộp hiện → bấm Đồng ý → chờ trang mới. */
    protected String submitWithConfirm(WebElement button) {
        WebElement html = driver.findElement(By.tagName("html"));
        button.click();
        String message = visible(CONFIRM_MSG).getText();
        visible(CONFIRM_OK).click();
        wait.until(replaced(html));
        wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
        return message;
    }

    /** Nội dung thông báo dạng toast (flash message được ui-effects.js đổi thành toast). */
    public String toast() {
        return visible(TOAST).getText().trim();
    }

    public boolean toastIsError() {
        return visible(By.cssSelector("#ui-toasts .ui-toast")).getAttribute("class").contains("ui-toast--error");
    }

    public String path() {
        String url = driver.getCurrentUrl();
        String base = UiConfig.baseUrl();
        return url.startsWith(base) ? url.substring(base.length()) : url;
    }

    public String title() {
        return driver.getTitle();
    }
}
