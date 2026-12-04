package whm.it;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import whm.dao.CategoryDAOImpl;
import whm.servlet.adm.CategoryServlet;
import whm.support.Data;
import whm.support.FakeHttp;

import static org.junit.jupiter.api.Assertions.*;

/** Y3 – Tích hợp CategoryServlet → service → DAO → SQL Server. Test case: TC-CAT-02, 06, 09, 10, 11 */
@DisplayName("[CSDL] Danh mục – trùng tên, xóa, độ dài tên")
class CategoryDbTest extends DbTestBase {
    private final CategoryServlet servlet = new CategoryServlet();
    private final CategoryDAOImpl dao = new CategoryDAOImpl();

    private FakeHttp post(Object... kv) throws Exception {
        FakeHttp h = FakeHttp.post("/admin/categories").loggedIn(Data.admin());
        for (int i = 0; i < kv.length; i += 2)
            h.param((String) kv[i], kv[i + 1]);
        servlet.service(h.req, h.resp);
        return h;
    }

    @Test
    @DisplayName("TC-CAT-06 Trùng tên khác hoa thường \"THỜI TRANG NAM NỮ\" → báo trùng")
    void tcCat06_duplicateIgnoreCase() throws Exception {
        int before = dao.findAll().size();
        assertEquals("Tên danh mục đã tồn tại", post("categoryName", "THỜI TRANG NAM NỮ").flashError());
        assertEquals(before, dao.findAll().size(), "không thêm bản ghi trùng");
    }

    @Test
    @DisplayName("TC-CAT-02/09 Thêm \"Đồ chơi trẻ em\" rồi xóa (danh mục trống) → lưu / xóa thật trong CSDL")
    void tcCat02_09_createThenDelete() throws Exception {
        assertEquals("Đã lưu danh mục", post("categoryName", "Đồ chơi trẻ em").flashSuccess());
        var c = dao.findByName("Đồ chơi trẻ em");
        assertNotNull(c);

        assertEquals("Đã xóa danh mục", post("action", "delete", "id", c.getCategoryId()).flashSuccess());
        assertNull(dao.findByName("Đồ chơi trẻ em"));
    }

    @Test
    @DisplayName("TC-CAT-10 Xóa danh mục đang có sản phẩm → bị khóa ngoại chặn, báo lỗi")
    void tcCat10_deleteInUse() throws Exception {
        assertEquals("Không thể xóa: danh mục đang được sử dụng bởi sản phẩm", post("action", "delete", "id", 1).flashError());
        assertNotNull(dao.findById(1));
    }

    @Test
    @DisplayName("TC-CAT-11 (CSDL) Tên 150 ký tự lưu được; 151 ký tự bị CSDL từ chối (NVARCHAR(150)), không lưu")
    void tcCat11_lengthBoundaryInDatabase() throws Exception {
        assertEquals("Đã lưu danh mục", post("categoryName", "C".repeat(150)).flashSuccess());
        FakeHttp h = post("categoryName", "D".repeat(151));
        assertNotNull(h.flashError());
        assertNull(dao.findByName("D".repeat(151)));
        System.out.println("[TC-CAT-11] Thông báo thực tế khi nhập 151 ký tự: " + h.flashError() + "  → DEF-01");
    }
}
