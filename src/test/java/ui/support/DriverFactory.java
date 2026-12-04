package ui.support;

import org.openqa.selenium.Dimension;
import org.openqa.selenium.Point;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/** Tạo WebDriver (Selenium Manager tự tải driver). Kế thừa từ Lab 05–08, rút gọn cho ASM. */
public final class DriverFactory {
    private DriverFactory() {
    }

    public static WebDriver create() {
        WebDriver driver = switch (UiConfig.browser()) {
            case "firefox" -> new FirefoxDriver(firefox());
            case "edge" -> new EdgeDriver(edge());
            default -> new ChromeDriver(chrome());
        };
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        if (!UiConfig.headless()) {
            // nửa phải màn hình: ảnh minh chứng thấy cả Terminal (trái) và trình duyệt (phải)
            driver.manage().window().setPosition(new Point(Integer.getInteger("win.x", 760), 25));
            driver.manage().window().setSize(new Dimension(Integer.getInteger("win.w", 1040), Integer.getInteger("win.h", 1120)));
        }
        return driver;
    }

    static ChromeOptions chrome() {
        ChromeOptions o = new ChromeOptions();
        Map<String, Object> prefs = new HashMap<>();
        prefs.put("credentials_enable_service", false);          // tắt popup "Lưu mật khẩu"
        prefs.put("profile.password_manager_enabled", false);
        prefs.put("profile.password_manager_leak_detection", false);
        o.setExperimentalOption("prefs", prefs);
        o.addArguments("--disable-features=PasswordLeakDetection", "--no-first-run", "--no-default-browser-check",
                "--disable-search-engine-choice-screen", "--lang=vi",
                // Ứng dụng có hiệu ứng mờ/nổi khi tải trang (ui-effects.css) → bật "giảm chuyển động" để chữ hiện ngay,
                // tránh getText() trả "" khi phần tử đang opacity 0 (lỗi đã gặp ở TC-PRD-16)
                "--force-prefers-reduced-motion");
        if (UiConfig.headless()) {
            o.addArguments("--headless=new", "--window-size=1366,900");
            if (System.getProperty("os.name", "").toLowerCase().contains("linux")) // runner GitHub Actions / Docker
                o.addArguments("--no-sandbox", "--disable-dev-shm-usage");
        }
        return o;
    }

    static FirefoxOptions firefox() {
        FirefoxOptions o = new FirefoxOptions();
        o.addPreference("signon.rememberSignons", false);
        o.addPreference("ui.prefersReducedMotion", 1);
        if (UiConfig.headless())
            o.addArguments("-headless", "-width=1366", "-height=900");
        return o;
    }

    static EdgeOptions edge() {
        EdgeOptions o = new EdgeOptions();
        o.addArguments("--force-prefers-reduced-motion");
        if (UiConfig.headless())
            o.addArguments("--headless=new", "--window-size=1366,900");
        return o;
    }
}
