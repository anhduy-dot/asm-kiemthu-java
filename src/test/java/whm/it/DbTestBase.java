package whm.it;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import whm.dao.XJpa;
import whm.support.DbSetup;
import whm.util.XConfig;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Lớp cha cho test tích hợp CSDL (tag "db"): mỗi lớp test chạy trên CSDL
 * {@value DbSetup#TEST_DB} được tạo lại từ seed → kết quả lặp lại được, không đụng CSDL làm việc của nhóm.
 * Chạy: mvn test -Djunit.groups=db -Djunit.excludedGroups=   (cần SQL Server: Docker trên máy / service container trên CI)
 */
@Tag("db")
public abstract class DbTestBase {

    @BeforeAll
    static void freshDatabase() throws Exception {
        String url = XConfig.get("db.url",
                "jdbc:sqlserver://localhost:1433;databaseName=master;encrypt=true;trustServerCertificate=true");
        url = url.contains("databaseName=") ? url.replaceAll("databaseName=[^;]*", "databaseName=" + DbSetup.TEST_DB)
                : url + ";databaseName=" + DbSetup.TEST_DB;
        System.setProperty("db.url", url); // XConfig ưu tiên System property → XJpa kết nối vào CSDL test
        XJpa.shutdown();
        DbSetup.init(DbSetup.TEST_DB);
    }

    @AfterAll
    static void closeFactory() {
        XJpa.shutdown();
    }

    /** Chạy một câu SQL trực tiếp (ví dụ chỉnh ngày duyệt để kiểm biên của báo cáo theo kỳ). */
    protected static void sql(String statement) throws SQLException {
        try (Connection c = DbSetup.open(DbSetup.TEST_DB); Statement st = c.createStatement()) {
            st.execute(statement);
        }
    }

    protected static long scalar(String query) throws SQLException {
        try (Connection c = DbSetup.open(DbSetup.TEST_DB); Statement st = c.createStatement(); var rs = st.executeQuery(query)) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
