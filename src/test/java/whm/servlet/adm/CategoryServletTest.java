package whm.servlet.adm;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import whm.entity.Category;
import whm.support.DaoMocks;
import whm.support.Data;
import whm.support.FakeHttp;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Y3 – CategoryServlet.doGet / doPost(save, delete). Test case: TC-CAT-01…05, 07…12 (TC-CAT-06 ở CategoryDbTest) */
@DisplayName("CategoryServlet – CRUD danh mục")
class CategoryServletTest {
    private final DaoMocks dao = new DaoMocks();
    private final CategoryServlet servlet = dao.wire(new CategoryServlet());

    private FakeHttp save(Integer id, String name) throws Exception {
        FakeHttp h = FakeHttp.post("/admin/categories").loggedIn(Data.admin()).param("categoryName", name);
        if (id != null)
            h.param("id", id);
        servlet.doPost(h.req, h.resp);
        assertEquals("/admin/categories", h.redirect());
        return h;
    }

    private FakeHttp delete(int id) throws Exception {
        FakeHttp h = FakeHttp.post("/admin/categories").loggedIn(Data.admin()).param("action", "delete").param("id", id);
        servlet.doPost(h.req, h.resp);
        return h;
    }

    @Test
    @DisplayName("TC-CAT-01 Xem danh sách danh mục (Quản lý: được sửa)")
    void tcCat01_list() throws Exception {
        List<Category> five = List.of(Data.category(1, "Điện thoại và phụ kiện"), Data.category(2, "Thời trang nam nữ"),
                Data.category(3, "Thiết bị gia dụng"), Data.category(4, "Sách và văn phòng phẩm"), Data.category(5, "Mỹ phẩm và làm đẹp"));
        when(dao.category.findAll()).thenReturn(five);
        FakeHttp h = FakeHttp.get("/admin/categories").loggedIn(Data.admin());

        servlet.doGet(h.req, h.resp);

        assertEquals("/WEB-INF/views/danhmuc.jsp", h.forwardedTo);
        assertEquals(5, ((List<?>) h.attr("categories")).size());
        assertEquals(false, h.attr("readOnly"));
    }

    @Test
    @DisplayName("TC-AUTH-15 (controller) Nhân viên kho xem danh mục ở chế độ chỉ đọc")
    void tcAuth15_staffReadOnly() throws Exception {
        FakeHttp h = FakeHttp.get("/admin/categories").loggedIn(Data.staff());
        servlet.doGet(h.req, h.resp);
        assertEquals(true, h.attr("readOnly"));
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-CAT-02 Thêm danh mục hợp lệ")
    void tcCat02_create() throws Exception {
        FakeHttp h = save(null, "Đồ chơi trẻ em");

        assertEquals("Đã lưu danh mục", h.flashSuccess());
        ArgumentCaptor<Category> saved = ArgumentCaptor.forClass(Category.class);
        verify(dao.category).create(saved.capture());
        assertEquals("Đồ chơi trẻ em", saved.getValue().getCategoryName());
        assertNull(saved.getValue().getCategoryId());
    }

    @Test
    @DisplayName("TC-CAT-03 Tên danh mục trống")
    void tcCat03_empty() throws Exception {
        assertEquals("Tên danh mục không được để trống", save(null, "").flashError());
        verify(dao.category, never()).create(any());
    }

    @Test
    @DisplayName("TC-CAT-04 Tên chỉ gồm khoảng trắng")
    void tcCat04_blank() throws Exception {
        assertEquals("Tên danh mục không được để trống", save(null, "   ").flashError());
        verify(dao.category, never()).create(any());
    }

    @Test
    @DisplayName("TC-CAT-05 Trùng tên danh mục")
    void tcCat05_duplicate() throws Exception {
        when(dao.category.findByName("Thời trang nam nữ")).thenReturn(Data.category(2, "Thời trang nam nữ"));
        assertEquals("Tên danh mục đã tồn tại", save(null, "Thời trang nam nữ").flashError());
        verify(dao.category, never()).create(any());
    }

    @Test
    @DisplayName("TC-CAT-07 Sửa danh mục giữ nguyên tên → không báo trùng")
    void tcCat07_editSameName() throws Exception {
        when(dao.category.findByName("Thời trang nam nữ")).thenReturn(Data.category(2, "Thời trang nam nữ"));
        assertEquals("Đã lưu danh mục", save(2, "Thời trang nam nữ").flashSuccess());
        verify(dao.category).update(any());
    }

    @Test
    @DisplayName("TC-CAT-08 Sửa thành tên của danh mục khác → báo trùng")
    void tcCat08_editToOtherName() throws Exception {
        when(dao.category.findByName("Thời trang nam nữ")).thenReturn(Data.category(2, "Thời trang nam nữ"));
        assertEquals("Tên danh mục đã tồn tại", save(3, "Thời trang nam nữ").flashError());
        verify(dao.category, never()).update(any());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-CAT-09 Xóa danh mục trống")
    void tcCat09_delete() throws Exception {
        FakeHttp h = delete(6);
        assertEquals("Đã xóa danh mục", h.flashSuccess());
        verify(dao.category).deleteById(6);
    }

    @Test
    @DisplayName("TC-CAT-10 Xóa danh mục đang có sản phẩm → báo lỗi ràng buộc")
    void tcCat10_deleteInUse() throws Exception {
        doThrow(new PersistenceException("FK_Product_Category")).when(dao.category).deleteById(1);
        assertEquals("Không thể xóa: danh mục đang được sử dụng bởi sản phẩm", delete(1).flashError());
    }

    @Test
    @DisplayName("TC-CAT-11a Tên danh mục đúng 150 ký tự (biên) được lưu")
    void tcCat11a_150chars() throws Exception {
        assertEquals("Đã lưu danh mục", save(null, "D".repeat(150)).flashSuccess());
    }

    @Test
    @Tag("defect")
    @DisplayName("TC-CAT-11b [DEF-01] Tên 151 ký tự phải báo lỗi độ dài rõ ràng")
    void tcCat11b_151chars() throws Exception {
        // CSDL: CategoryName NVARCHAR(150) → INSERT 151 ký tự ném lỗi "String or binary data would be truncated"
        doThrow(new PersistenceException("String or binary data would be truncated")).when(dao.category).create(any());

        String error = save(null, "D".repeat(151)).flashError();

        assertNotEquals("Không thể xóa: danh mục đang được sử dụng bởi sản phẩm", error,
                "DEF-01: thêm danh mục mà lại báo lỗi XÓA");
        assertEquals("Tên danh mục tối đa 150 ký tự", error);
    }

    @Test
    @DisplayName("TC-CAT-12 Mở form sửa (?edit=3) → nạp danh mục lên form")
    void tcCat12_openEditForm() throws Exception {
        when(dao.category.findById(3)).thenReturn(Data.category(3, "Thiết bị gia dụng"));
        FakeHttp h = FakeHttp.get("/admin/categories").loggedIn(Data.admin()).param("edit", 3);

        servlet.doGet(h.req, h.resp);

        assertEquals("Thiết bị gia dụng", ((Category) h.attr("editing")).getCategoryName());
    }
}
