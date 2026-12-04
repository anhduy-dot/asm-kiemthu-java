package ui.support;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import org.testng.*;
import org.testng.xml.XmlSuite;

import java.nio.file.Path;
import java.util.*;

/**
 * Tạo Extent Report (target/extent-report/ExtentReport.html) sau khi chạy xong suite — ảnh từng bước được nhúng
 * base64 nên file HTML mở được độc lập (tải từ Artifacts của GitHub Actions vẫn xem đủ ảnh).
 */
public class ExtentReportListener implements IReporter {

    @Override
    @SuppressWarnings("unchecked")
    public void generateReport(List<XmlSuite> xmlSuites, List<ISuite> suites, String outputDirectory) {
        Path out = Path.of(System.getProperty("extent.dir", "target/extent-report"), "ExtentReport.html");
        ExtentSparkReporter spark = new ExtentSparkReporter(out.toString());
        spark.config().setTheme(Theme.STANDARD);
        spark.config().setEncoding("utf-8");
        spark.config().setDocumentTitle("ASM SOF3091 – Selenium – Quản lý kho");
        spark.config().setReportName("ASM SOF3091 – Y4 Selenium: đăng ký, đăng nhập, CRUD – " + names(suites));
        spark.config().setTimeStampFormat("dd/MM/yyyy HH:mm:ss");

        ExtentReports extent = new ExtentReports();
        extent.setReportUsesManualConfiguration(true);
        extent.attachReporter(spark);
        extent.setSystemInfo("Sinh viên", "Nguyễn Anh Duy – PS48450");
        extent.setSystemInfo("Ứng dụng", UiConfig.baseUrl());
        extent.setSystemInfo("Trình duyệt", UiConfig.browser() + (UiConfig.headless() ? " (headless)" : ""));
        extent.setSystemInfo("Hệ điều hành", System.getProperty("os.name") + " " + System.getProperty("os.arch"));
        extent.setSystemInfo("Java", System.getProperty("java.version"));
        if (System.getenv("GITHUB_RUN_NUMBER") != null)
            extent.setSystemInfo("GitHub Actions", "run #" + System.getenv("GITHUB_RUN_NUMBER") + " – " + System.getenv("GITHUB_SHA"));

        List<ITestResult> results = new ArrayList<>();
        for (ISuite suite : suites)
            for (ISuiteResult sr : suite.getResults().values()) {
                ITestContext ctx = sr.getTestContext();
                results.addAll(ctx.getPassedTests().getAllResults());
                results.addAll(ctx.getFailedTests().getAllResults());
                results.addAll(ctx.getSkippedTests().getAllResults());
            }
        results.sort(Comparator.comparingLong(ITestResult::getStartMillis));

        for (ITestResult r : results) {
            String desc = r.getMethod().getDescription();
            ExtentTest test = extent.createTest(desc == null ? r.getName() : desc,
                    r.getTestClass().getRealClass().getSimpleName() + "." + r.getMethod().getMethodName());
            test.assignCategory(r.getMethod().getGroups());
            test.assignAuthor("Nguyễn Anh Duy");
            test.getModel().setStartTime(new Date(r.getStartMillis()));
            test.getModel().setEndTime(new Date(r.getEndMillis()));
            Set<String> shotTitles = new HashSet<>();
            List<Evidence.Shot> shots = (List<Evidence.Shot>) r.getAttribute(Evidence.ATTR);
            if (shots != null)
                shots.forEach(s -> shotTitles.add(s.title()));
            for (String line : Reporter.getOutput(r))
                if (!shotTitles.contains(line))
                    test.info(line);
            if (shots != null)
                for (Evidence.Shot s : shots)
                    test.info(s.title(), MediaEntityBuilder.createScreenCaptureFromBase64String(s.base64(), s.title()).build());
            switch (r.getStatus()) {
                case ITestResult.SUCCESS -> test.pass("PASS sau " + (r.getEndMillis() - r.getStartMillis()) + " ms");
                case ITestResult.FAILURE -> test.fail(r.getThrowable());
                default -> test.skip(r.getThrowable() == null ? "Bị bỏ qua" : r.getThrowable().toString());
            }
        }
        extent.flush();
        System.out.println("Extent Report: " + out.toAbsolutePath());
    }

    private static String names(List<ISuite> suites) {
        StringJoiner j = new StringJoiner(", ");
        suites.forEach(s -> j.add(s.getName()));
        return j.toString();
    }
}
