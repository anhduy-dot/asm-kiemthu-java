package ui.support;

import org.openqa.selenium.WebDriver;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import ui.pages.LayoutPage;
import ui.pages.LoginPage;

/** Lớp cha cho test Selenium: mỗi test 1 trình duyệt riêng (ThreadLocal, an toàn khi chạy song song). */
public abstract class BaseUiTest {
    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    protected WebDriver driver() {
        return DRIVER.get();
    }

    @BeforeMethod(alwaysRun = true)
    public void openBrowser() {
        DRIVER.set(DriverFactory.create());
    }

    @AfterMethod(alwaysRun = true)
    public void closeBrowser(ITestResult result) {
        WebDriver d = DRIVER.get();
        if (d == null)
            return;
        try {
            if (result.getStatus() == ITestResult.FAILURE)
                Evidence.shot(d, "Màn hình lúc test FAIL: " + d.getCurrentUrl(), result);
        } finally {
            d.quit();
            DRIVER.remove();
        }
    }

    protected LoginPage loginPage() {
        return new LoginPage(driver()).open();
    }

    protected LayoutPage loginAsAdmin() {
        return loginPage().loginSuccess(UiConfig.ADMIN, UiConfig.ADMIN_PASSWORD);
    }

    protected LayoutPage loginAsStaff() {
        return loginPage().loginSuccess(UiConfig.STAFF, UiConfig.STAFF_PASSWORD);
    }

    protected void shot(String title) {
        Evidence.shot(driver(), title);
    }

    protected void step(String message) {
        Evidence.step(message);
    }
}
