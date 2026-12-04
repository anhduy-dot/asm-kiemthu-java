package ui.support;

import org.testng.ITestListener;
import org.testng.ITestResult;

/** In kết quả từng test ra console (dễ đọc trong log GitHub Actions và ảnh minh chứng Terminal). */
public class ConsoleLogListener implements ITestListener {
    @Override
    public void onTestStart(ITestResult r) {
        System.out.println("▶ " + label(r));
    }

    @Override
    public void onTestSuccess(ITestResult r) {
        System.out.printf("✔ PASS  %s (%d ms)%n", label(r), r.getEndMillis() - r.getStartMillis());
    }

    @Override
    public void onTestFailure(ITestResult r) {
        System.out.printf("✘ FAIL  %s → %s%n", label(r), r.getThrowable());
    }

    @Override
    public void onTestSkipped(ITestResult r) {
        System.out.printf("○ SKIP  %s%n", label(r));
    }

    private static String label(ITestResult r) {
        String d = r.getMethod().getDescription();
        return (d == null ? r.getName() : d) + "  [" + String.join(",", r.getMethod().getGroups()) + "]";
    }
}
