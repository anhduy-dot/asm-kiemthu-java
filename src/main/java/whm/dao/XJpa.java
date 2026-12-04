package whm.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import whm.util.XConfig;

import java.util.HashMap;
import java.util.Map;

public final class XJpa {
    private static final String UNIT = "WarehouseManagementBV";
    private static EntityManagerFactory emf;

    private XJpa() {}

    public static synchronized EntityManagerFactory getFactory() {
        if (emf == null || !emf.isOpen()) {
            emf = Persistence.createEntityManagerFactory(UNIT, connectionOverrides());
        }
        return emf;
    }

    /**
     * Thông tin kết nối lấy từ app.properties (mỗi máy một mật khẩu SQL Server khác nhau).
     * url / user không khai báo thì dùng giá trị mặc định trong persistence.xml.
     */
    private static Map<String, Object> connectionOverrides() {
        Map<String, Object> props = new HashMap<>();
        String url = XConfig.get("db.url");
        String user = XConfig.get("db.user");
        if (url != null)
            props.put("jakarta.persistence.jdbc.url", url);
        if (user != null)
            props.put("jakarta.persistence.jdbc.user", user);
        props.put("jakarta.persistence.jdbc.password", XConfig.require("db.password"));
        return props;
    }

    public static EntityManager em() {
        return getFactory().createEntityManager();
    }

    public static synchronized void shutdown() {
        if (emf != null && emf.isOpen()) emf.close();
    }
}
