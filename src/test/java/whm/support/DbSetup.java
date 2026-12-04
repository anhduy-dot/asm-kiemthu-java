package whm.support;

import whm.util.XConfig;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * Công cụ CSDL cho kiểm thử (Y3/Y4/Y5) — dùng chung cho máy cá nhân và GitHub Actions.
 *
 * <pre>
 *   mvn -q test-compile exec:java -Dexec.args="init"          tạo lại CSDL test (mặc định WarehouseManagementBV_Test)
 *   mvn -q test-compile exec:java -Dexec.args="counts"        đếm số dòng + checksum từng bảng
 *   mvn -q test-compile exec:java -Dexec.args="export-seed WarehouseManagementBV"
 *                                                             xuất dữ liệu thật của nhóm thành db/data.sql
 * </pre>
 *
 * Thông tin kết nối đọc qua {@link XConfig}: -Ddb.url / WHM_DB_URL / app.properties.
 * Không bao giờ in mật khẩu ra màn hình.
 */
public final class DbSetup {
    public static final String TEST_DB = "WarehouseManagementBV_Test";
    static final String[] TABLES = { "Role", "[User]", "Category", "Product", "Receipt", "ReceiptDetail", "Issue", "IssueDetail" };
    static final String[] IDENTITY = { "Role", "[User]", "Category", "Product", "Receipt", "Issue" };

    private DbSetup() {
    }

    public static void main(String[] args) throws Exception {
        String cmd = args.length > 0 ? args[0] : "init";
        String db = args.length > 1 ? args[1] : dbNameFromUrl();
        switch (cmd) {
            case "init" -> init(db);
            case "counts" -> counts(db).forEach(System.out::println);
            case "export-seed" -> exportSeed(db, Path.of(args.length > 2 ? args[2] : "src/test/resources/db/data.sql"));
            default -> throw new IllegalArgumentException("Lệnh không hợp lệ: " + cmd + " (init | counts | export-seed)");
        }
    }

    /** Tên CSDL đang cấu hình trong db.url; nếu chưa có thì dùng CSDL test. */
    static String dbNameFromUrl() {
        String url = XConfig.get("db.url");
        if (url != null) {
            var m = java.util.regex.Pattern.compile("databaseName=([^;]+)").matcher(url);
            if (m.find())
                return m.group(1);
        }
        return TEST_DB;
    }

    public static Connection open(String database) throws SQLException {
        return connect(database);
    }

    static Connection connect(String database) throws SQLException {
        String url = XConfig.get("db.url",
                "jdbc:sqlserver://localhost:1433;databaseName=master;encrypt=true;trustServerCertificate=true");
        url = url.contains("databaseName=") ? url.replaceAll("databaseName=[^;]*", "databaseName=" + database)
                : url + ";databaseName=" + database;
        return DriverManager.getConnection(url, XConfig.get("db.user", "sa"), XConfig.require("db.password"));
    }

    /** Xóa (nếu có) rồi tạo lại CSDL test từ schema.sql + data.sql. */
    public static void init(String db) throws Exception {
        if (!db.endsWith("_Test") && !Boolean.getBoolean("allowNonTestDb"))
            throw new IllegalStateException("Chỉ cho phép tạo lại CSDL có hậu tố _Test (đang là " + db + ")");
        long t0 = System.currentTimeMillis();
        try (Connection c = waitForServer(); Statement st = c.createStatement()) {
            st.execute("IF DB_ID(N'" + db + "') IS NOT NULL BEGIN "
                    + "ALTER DATABASE [" + db + "] SET SINGLE_USER WITH ROLLBACK IMMEDIATE; "
                    + "DROP DATABASE [" + db + "]; END");
            st.execute("CREATE DATABASE [" + db + "]");
        }
        try (Connection c = connect(db)) {
            runScript(c, resource("db/schema.sql"));
            runScript(c, resource("db/data.sql"));
        }
        System.out.println("Đã tạo CSDL " + db + " trong " + (System.currentTimeMillis() - t0) + " ms");
        counts(db).forEach(System.out::println);
    }

    /** SQL Server trong Docker / service container cần vài giây để sẵn sàng → thử lại tối đa 60 giây. */
    private static Connection waitForServer() throws Exception {
        SQLException last = null;
        for (int i = 0; i < 30; i++) {
            try {
                return connect("master");
            } catch (SQLException e) {
                last = e;
                System.out.println("Chờ SQL Server sẵn sàng... (" + e.getMessage() + ")");
                Thread.sleep(2000);
            }
        }
        throw last;
    }

    public static List<String> counts(String db) throws SQLException {
        List<String> out = new ArrayList<>();
        try (Connection c = connect(db); Statement st = c.createStatement()) {
            for (String t : TABLES) {
                try (ResultSet rs = st.executeQuery("SELECT COUNT(*), CHECKSUM_AGG(BINARY_CHECKSUM(*)) FROM " + t)) {
                    rs.next();
                    out.add(String.format("%-14s %4d dòng  checksum=%s", t.replaceAll("[\\[\\]]", ""), rs.getInt(1), rs.getString(2)));
                }
            }
        }
        return out;
    }

    /** Xuất toàn bộ dữ liệu của CSDL nguồn thành các lệnh INSERT (giữ nguyên ID). */
    public static void exportSeed(String db, Path out) throws Exception {
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS");
        StringBuilder sb = new StringBuilder();
        sb.append("-- Dữ liệu mẫu xuất từ CSDL ").append(db).append(" của nhóm (DbSetup export-seed)\n");
        sb.append("-- Giữ nguyên ID để test case Y2 (admin, anhduy, ndangkhoa, Giày đá banh, iPhone...) khớp dữ liệu.\n\n");
        try (Connection c = connect(db); Statement st = c.createStatement()) {
            for (String t : TABLES) {
                boolean identity = List.of(IDENTITY).contains(t);
                try (ResultSet rs = st.executeQuery("SELECT * FROM " + t + " ORDER BY 1, 2")) {
                    ResultSetMetaData md = rs.getMetaData();
                    List<String> cols = new ArrayList<>();
                    for (int i = 1; i <= md.getColumnCount(); i++)
                        cols.add(md.getColumnName(i));
                    List<String> rows = new ArrayList<>();
                    while (rs.next()) {
                        List<String> vals = new ArrayList<>();
                        for (int i = 1; i <= md.getColumnCount(); i++) {
                            Object v = rs.getObject(i);
                            if (v == null) vals.add("NULL");
                            else if (v instanceof Boolean b) vals.add(b ? "1" : "0");
                            else if (v instanceof Number n) vals.add(n.toString());
                            else if (v instanceof java.util.Date d) vals.add("'" + iso.format(d) + "'");
                            else vals.add("N'" + v.toString().replace("'", "''") + "'");
                        }
                        rows.add("(" + String.join(", ", vals) + ")");
                    }
                    sb.append("-- ").append(t).append(": ").append(rows.size()).append(" dòng\n");
                    if (rows.isEmpty()) { sb.append('\n'); continue; }
                    if (identity) sb.append("SET IDENTITY_INSERT ").append(t).append(" ON;\n");
                    sb.append("INSERT INTO ").append(t).append(" (").append(String.join(", ", cols)).append(") VALUES\n  ")
                      .append(String.join(",\n  ", rows)).append(";\n");
                    if (identity) sb.append("SET IDENTITY_INSERT ").append(t).append(" OFF;\n");
                    sb.append('\n');
                }
            }
        }
        Files.createDirectories(out.getParent());
        Files.writeString(out, sb.toString(), StandardCharsets.UTF_8);
        System.out.println("Đã xuất dữ liệu " + db + " → " + out);
    }

    /** Chạy script, tách lệnh theo dòng "GO" (giống sqlcmd). */
    static void runScript(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement()) {
            for (String batch : sql.split("(?im)^\\s*GO\\s*$")) {
                if (!batch.isBlank())
                    st.execute(batch);
            }
        }
    }

    static String resource(String name) throws IOException {
        try (InputStream in = DbSetup.class.getClassLoader().getResourceAsStream(name)) {
            if (in == null)
                throw new IOException("Không thấy " + name + " trên classpath test");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
