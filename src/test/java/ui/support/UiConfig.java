package ui.support;

/**
 * Cấu hình chạy Selenium. Đổi bằng -D… hoặc biến môi trường (GitHub Actions).
 * <ul>
 *   <li>base.url / BASE_URL: địa chỉ ứng dụng (mặc định Tomcat cục bộ cổng 8081 như minh chứng Y1)</li>
 *   <li>browser: chrome (mặc định) | firefox | edge</li>
 *   <li>headless=true hoặc CI=true: chạy không giao diện</li>
 * </ul>
 */
public final class UiConfig {
    public static final String ADMIN = "admin";
    public static final String ADMIN_PASSWORD = "123456";
    public static final String STAFF = "anhduy";
    public static final String STAFF_PASSWORD = "123456";

    private UiConfig() {
    }

    public static String baseUrl() {
        String v = System.getProperty("base.url");
        if (v == null || v.isBlank())
            v = System.getenv("BASE_URL");
        if (v == null || v.isBlank())
            v = "http://localhost:8081/QuanLy_Kho";
        return v.replaceAll("/+$", "");
    }

    public static String url(String path) {
        return baseUrl() + path;
    }

    public static String browser() {
        return System.getProperty("browser", "chrome").trim().toLowerCase();
    }

    public static boolean headless() {
        String prop = System.getProperty("headless");
        if (prop != null && !prop.isBlank())
            return Boolean.parseBoolean(prop);
        return "true".equalsIgnoreCase(System.getenv("CI"));
    }

    /** Hậu tố duy nhất cho dữ liệu test (tên SP, tài khoản…) để chạy lại nhiều lần không trùng. */
    public static String uniqueSuffix() {
        return Long.toString(System.currentTimeMillis() % 100_000_000L, 36);
    }
}
