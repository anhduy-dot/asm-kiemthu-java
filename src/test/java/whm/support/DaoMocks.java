package whm.support;

import whm.dao.*;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;

import static org.mockito.Mockito.mock;

/**
 * Một mock cho mỗi DAO. {@link #wire(Object)} thay các DAO thật bên trong servlet / service
 * bằng các mock này → servlet + service chạy code THẬT, chỉ tầng truy cập CSDL là giả lập.
 *
 * Lý do dùng reflection: mã nguồn khởi tạo phụ thuộc bằng {@code new XxxImpl()} trong field final,
 * không có constructor nhận tham số (xem quyết định ở Y6 – Review: chưa sửa kiến trúc để không ảnh hưởng nhóm).
 */
public final class DaoMocks {
    public final UserDAO user = mock(UserDAO.class);
    public final CategoryDAO category = mock(CategoryDAO.class);
    public final ProductDAO product = mock(ProductDAO.class);
    public final ReceiptDAO receipt = mock(ReceiptDAO.class);
    public final IssueDAO issue = mock(IssueDAO.class);
    public final ReportDAO report = mock(ReportDAO.class);

    private final Map<Class<?>, Object> byType = Map.of(
            UserDAO.class, user, CategoryDAO.class, category, ProductDAO.class, product,
            ReceiptDAO.class, receipt, IssueDAO.class, issue, ReportDAO.class, report);

    /** Gắn mock vào servlet (đi sâu 1 cấp vào các service) hoặc trực tiếp vào service. */
    public <T> T wire(T target) {
        for (Field f : fields(target.getClass())) {
            Object value = read(f, target);
            if (byType.containsKey(f.getType()))
                write(f, target, byType.get(f.getType()));
            else if (value != null && value.getClass().getName().startsWith("whm.service."))
                wire(value);
        }
        return target;
    }

    private static Iterable<Field> fields(Class<?> c) {
        java.util.List<Field> out = new java.util.ArrayList<>();
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass())
            for (Field f : k.getDeclaredFields())
                if (!Modifier.isStatic(f.getModifiers()))
                    out.add(f);
        return out;
    }

    private static Object read(Field f, Object target) {
        try {
            f.setAccessible(true);
            return f.get(target);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void write(Field f, Object target, Object value) {
        try {
            f.setAccessible(true);
            f.set(target, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Không gắn được mock vào " + f, e);
        }
    }
}
