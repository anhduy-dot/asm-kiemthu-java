package whm.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Cấu hình riêng của từng máy (mật khẩu DB, tài khoản gửi mail...).
 *
 * Đọc từ file {@code src/main/resources/app.properties} — file này KHÔNG được
 * commit (đã có trong .gitignore). Máy mới: copy {@code app.example.properties}
 * thành {@code app.properties} rồi điền giá trị của máy mình.
 */
public final class XConfig {
    public static final String FILE = "app.properties";
    private static final Properties PROPS = load();

    private XConfig() {
    }

    private static Properties load() {
        Properties p = new Properties();
        try (InputStream in = XConfig.class.getClassLoader().getResourceAsStream(FILE)) {
            if (in != null) {
                try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    p.load(r);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được " + FILE, e);
        }
        return p;
    }

    /**
     * Thứ tự ưu tiên: System property ({@code -Ddb.password=...}) → biến môi trường
     * ({@code WHM_DB_PASSWORD}) → app.properties. Nhờ vậy CI (GitHub Actions) và bộ test
     * trỏ được sang CSDL test mà không phải sửa / commit app.properties.
     *
     * @return giá trị đã trim, hoặc {@code null} nếu không có / để trống
     */
    public static String get(String key) {
        String v = System.getProperty(key);
        if (XStr.isBlank(v))
            v = System.getenv(envName(key));
        if (XStr.isBlank(v))
            v = PROPS.getProperty(key);
        return XStr.isBlank(v) ? null : v.trim();
    }

    /** {@code db.password} → {@code WHM_DB_PASSWORD}, {@code app.base-url} → {@code WHM_APP_BASE_URL} */
    static String envName(String key) {
        return "WHM_" + key.toUpperCase().replace('.', '_').replace('-', '_');
    }

    public static String get(String key, String def) {
        String v = get(key);
        return v == null ? def : v;
    }

    /** Lấy giá trị bắt buộc; thiếu thì báo lỗi rõ ràng thay vì lỗi kết nối khó hiểu. */
    public static String require(String key) {
        String v = get(key);
        if (v == null)
            throw new IllegalStateException("Thiếu cấu hình '" + key + "' trong " + FILE
                    + ". Hãy copy src/main/resources/app.example.properties thành app.properties và điền giá trị.");
        return v;
    }
}
