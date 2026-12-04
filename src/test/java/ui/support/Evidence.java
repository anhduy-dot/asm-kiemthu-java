package ui.support;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ITestResult;
import org.testng.Reporter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Minh chứng cho từng bước test: chụp ảnh trang → lưu target/ui-evidence/*.png
 * và gắn vào kết quả TestNG để ExtentReportListener nhúng vào Extent Report.
 */
public final class Evidence {
    public static final String ATTR = "evidence";
    private static final Path DIR = Path.of(System.getProperty("evidence.dir", "target/ui-evidence"));

    private Evidence() {
    }

    public record Shot(String title, String file, String base64) {
    }

    /** Ghi 1 dòng log bước (hiện trong console + Extent). */
    public static void step(String message) {
        Reporter.log(message, true);
    }

    /** Ghi bước + chụp ảnh màn hình trình duyệt. */
    public static void shot(WebDriver driver, String title) {
        shot(driver, title, Reporter.getCurrentTestResult());
    }

    /** Dùng trong @AfterMethod: truyền đúng kết quả của test vừa chạy (không phải của hàm cấu hình). */
    @SuppressWarnings("unchecked")
    public static void shot(WebDriver driver, String title, ITestResult r) {
        if (r != null)
            Reporter.setCurrentTestResult(r);
        Reporter.log(title, true);
        try {
            byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Files.createDirectories(DIR);
            List<Shot> shots = r == null ? new ArrayList<>() : (List<Shot>) r.getAttribute(ATTR);
            if (shots == null) {
                shots = new ArrayList<>();
                if (r != null)
                    r.setAttribute(ATTR, shots);
            }
            String name = (r == null ? "test" : r.getTestClass().getRealClass().getSimpleName() + "_" + r.getMethod().getMethodName())
                    + "_" + String.format("%02d", shots.size() + 1) + ".png";
            Files.write(DIR.resolve(name), png);
            shots.add(new Shot(title, name, Base64.getEncoder().encodeToString(png)));
        } catch (IOException | RuntimeException e) {
            Reporter.log("[Không chụp được ảnh: " + e.getMessage() + "]", true);
        }
    }
}
