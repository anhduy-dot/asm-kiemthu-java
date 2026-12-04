package whm.support;

import whm.entity.*;
import whm.report.StockReport;
import whm.util.XAuth;

/** Dữ liệu mẫu cho test — bám theo dữ liệu thật của nhóm (xem db/data.sql). */
public final class Data {
    public static final String PW_123456 = XAuth.hash("123456");

    private Data() {
    }

    public static Role role(int id) {
        Role r = new Role();
        r.setRoleId(id);
        r.setRoleName(id == 1 ? "Quản lý" : "Nhân viên kho");
        return r;
    }

    public static User user(int id, String username, int roleId, String rawPassword) {
        User u = new User();
        u.setUserId(id);
        u.setUsername(username);
        u.setPassword(XAuth.hash(rawPassword));
        u.setFullName(username);
        u.setEmail(username + "@whm.local");
        u.setRole(role(roleId));
        u.setIsActive(true);
        return u;
    }

    /** admin / 123456 – Quản lý (UserID 1) */
    public static User admin() {
        User u = user(1, "admin", 1, "123456");
        u.setFullName("Quản lý kho");
        u.setEmail("admin@whm.local");
        return u;
    }

    /** anhduy / 123456 – Nhân viên kho (UserID 4) */
    public static User staff() {
        User u = user(4, "anhduy", 2, "123456");
        u.setFullName("nguyễn anh duy");
        return u;
    }

    /** ndangkhoa / 1234567 – Nhân viên kho (UserID 3) */
    public static User khoa() {
        User u = user(3, "ndangkhoa", 2, "1234567");
        u.setFullName("Nguyễn Đăng Khoa");
        u.setEmail("ndangkhoa@whm.local");
        return u;
    }

    public static User copy(User s) {
        User u = new User();
        u.setUserId(s.getUserId());
        u.setUsername(s.getUsername());
        u.setPassword(s.getPassword());
        u.setFullName(s.getFullName());
        u.setEmail(s.getEmail());
        u.setRole(s.getRole());
        u.setIsActive(s.getIsActive());
        return u;
    }

    public static Category category(int id, String name) {
        Category c = new Category();
        c.setCategoryId(id);
        c.setCategoryName(name);
        return c;
    }

    public static Product product(int id, String name) {
        Product p = new Product();
        p.setProductId(id);
        p.setProductName(name);
        p.setUnitOfMeasurement("Cái");
        p.setCategory(category(1, "Điện thoại và phụ kiện"));
        p.setMinStock(0);
        p.setMaxStock(0);
        p.setIsActive(true);
        return p;
    }

    public static Product giay() {
        Product p = product(2, "Giày đá banh Nike Mercurial");
        p.setUnitOfMeasurement("Đôi");
        p.setMinStock(50);
        p.setMaxStock(1000);
        return p;
    }

    public static Product noiCom() {
        return product(3, "Nồi cơm điện cao tần Philips HD4539/62 1.5L");
    }

    public static Receipt receipt(int id, String status, User createdBy) {
        Receipt r = new Receipt();
        r.setReceiptId(id);
        r.setStatus(status);
        r.setSupplierName("Công ty ABC");
        r.setCreatedBy(createdBy);
        return r;
    }

    public static Issue issue(int id, String status, User createdBy) {
        Issue i = new Issue();
        i.setIssueId(id);
        i.setStatus(status);
        i.setRecipient("Cửa hàng Q1");
        i.setCreatedBy(createdBy);
        return i;
    }

    public static StockReport stock(Product p, long received, long issued) {
        StockReport s = new StockReport(p.getProductId(), p.getProductName(), p.getUnitOfMeasurement(),
                p.getMinStock(), p.getMaxStock());
        s.setReceived(received);
        s.setIssued(issued);
        return s;
    }
}
