package whm.servlet.adm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import whm.entity.Product;
import whm.support.DaoMocks;
import whm.support.Data;
import whm.support.FakeHttp;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Y3 – ProductServlet.doGet / doPost(save, delete, activate). Test case: TC-PRD-01…10, 13, 15, 16 (+ 11, 12, 14 ở ProductDbTest) */
@DisplayName("ProductServlet – CRUD sản phẩm")
class ProductServletTest {
    private final DaoMocks dao = new DaoMocks();
    private final ProductServlet servlet = dao.wire(new ProductServlet());

    @BeforeEach
    void categories() {
        when(dao.category.findById(1)).thenReturn(Data.category(1, "Điện thoại và phụ kiện"));
    }

    private FakeHttp post(Object... kv) throws Exception {
        FakeHttp h = FakeHttp.post("/admin/products").loggedIn(Data.admin());
        for (int i = 0; i < kv.length; i += 2)
            h.param((String) kv[i], kv[i + 1]);
        servlet.doPost(h.req, h.resp);
        return h;
    }

    /** form thêm sản phẩm hợp lệ, có thể ghi đè từng trường */
    private FakeHttp saveProduct(String name, Object categoryId, String unit, Object min, Object max) throws Exception {
        return post("productName", name, "categoryId", categoryId, "unit", unit, "minStock", min, "maxStock", max);
    }

    private Product savedProduct() {
        ArgumentCaptor<Product> c = ArgumentCaptor.forClass(Product.class);
        verify(dao.product).create(c.capture());
        return c.getValue();
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-PRD-01 Thêm sản phẩm hợp lệ → trạng thái Đang bán")
    void tcPrd01_create() throws Exception {
        FakeHttp h = saveProduct("Bàn phím cơ Demo", 1, "Cái", 5, 100);

        assertEquals("Đã lưu sản phẩm", h.flashSuccess());
        assertEquals("/admin/products", h.redirect());
        Product p = savedProduct();
        assertAll(() -> assertEquals("Bàn phím cơ Demo", p.getProductName()),
                () -> assertEquals("Điện thoại và phụ kiện", p.getCategory().getCategoryName()),
                () -> assertEquals("Cái", p.getUnitOfMeasurement()),
                () -> assertEquals(5, p.getMinStock()),
                () -> assertEquals(100, p.getMaxStock()),
                () -> assertTrue(p.getIsActive()));
    }

    @Test
    @DisplayName("TC-PRD-02 Thiếu tên sản phẩm")
    void tcPrd02_noName() throws Exception {
        assertEquals("Tên sản phẩm và danh mục là bắt buộc", saveProduct("", 1, "Cái", 5, 100).flashError());
        verify(dao.product, never()).create(any());
    }

    @Test
    @DisplayName("TC-PRD-03 Không chọn danh mục")
    void tcPrd03_noCategory() throws Exception {
        assertEquals("Tên sản phẩm và danh mục là bắt buộc", saveProduct("Bàn phím cơ Demo", "", "Cái", 5, 100).flashError());
        verify(dao.product, never()).create(any());
    }

    @Test
    @DisplayName("TC-PRD-04 Thiếu đơn vị tính")
    void tcPrd04_noUnit() throws Exception {
        assertEquals("Đơn vị tính không được để trống", saveProduct("Bàn phím cơ Demo", 1, "", 5, 100).flashError());
        verify(dao.product, never()).create(any());
    }

    @Test
    @Tag("defect")
    @DisplayName("TC-PRD-05 [DEF-02] Tồn tối thiểu = -1 phải bị từ chối")
    void tcPrd05_negativeMin() throws Exception {
        FakeHttp h = saveProduct("Bàn phím cơ Demo", 1, "Cái", -1, 100);
        assertEquals("Tồn tối thiểu/tối đa phải ≥ 0", h.flashError(), "DEF-02: ứng dụng vẫn lưu min = -1");
        verify(dao.product, never()).create(any());
    }

    @Test
    @DisplayName("TC-PRD-06 Tồn tối thiểu = 0 (biên) lưu được")
    void tcPrd06_zeroMin() throws Exception {
        assertEquals("Đã lưu sản phẩm", saveProduct("Bàn phím cơ Demo", 1, "Cái", 0, 100).flashSuccess());
        assertEquals(0, savedProduct().getMinStock());
    }

    @Test
    @Tag("defect")
    @DisplayName("TC-PRD-07 [DEF-03] Tồn tối thiểu > tối đa phải bị từ chối")
    void tcPrd07_minGreaterThanMax() throws Exception {
        FakeHttp h = saveProduct("Bàn phím cơ Demo", 1, "Cái", 10, 5);
        assertEquals("Tồn tối thiểu không được lớn hơn tồn tối đa", h.flashError(), "DEF-03: ứng dụng vẫn lưu min 10 > max 5");
        verify(dao.product, never()).create(any());
    }

    @Test
    @DisplayName("TC-PRD-08 Min/max nhập chữ → lưu với giá trị 0")
    void tcPrd08_textNumbers() throws Exception {
        assertEquals("Đã lưu sản phẩm", saveProduct("Bàn phím cơ Demo", 1, "Cái", "abc", "xyz").flashSuccess());
        Product p = savedProduct();
        assertEquals(0, p.getMinStock());
        assertEquals(0, p.getMaxStock());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-PRD-09 Ngừng kinh doanh sản phẩm (không xóa để giữ lịch sử)")
    void tcPrd09_deactivate() throws Exception {
        Product p = Data.product(6, "Bàn phím cơ Demo");
        when(dao.product.findById(6)).thenReturn(p);

        FakeHttp h = post("action", "delete", "id", 6);

        assertEquals("Đã ngừng kinh doanh sản phẩm", h.flashSuccess());
        assertFalse(p.getIsActive());
        verify(dao.product).update(p);
        verify(dao.product, never()).deleteById(any());
    }

    @Test
    @DisplayName("TC-PRD-10 Kích hoạt lại sản phẩm")
    void tcPrd10_activate() throws Exception {
        Product p = Data.product(6, "Bàn phím cơ Demo");
        p.setIsActive(false);
        when(dao.product.findById(6)).thenReturn(p);

        FakeHttp h = post("action", "activate", "id", 6);

        assertEquals("Đã mở kinh doanh sản phẩm", h.flashSuccess());
        assertTrue(p.getIsActive());
    }

    @ParameterizedTest(name = "TC-PRD-13 Phân trang 11 SP: page={0} → trang {1}, offset {2}")
    @CsvSource({ "1, 1, 0", "2, 2, 10", "0, 1, 0", "-5, 1, 0", "99, 2, 10", "abc, 1, 0" })
    void tcPrd13_paging(String page, int expectedPage, int expectedOffset) throws Exception {
        when(dao.product.countFiltered(any(), any(), any(), any())).thenReturn(11L);
        FakeHttp h = FakeHttp.get("/admin/products").loggedIn(Data.admin()).param("page", page);

        servlet.doGet(h.req, h.resp);

        assertEquals(expectedPage, h.attr("page"));
        assertEquals(2, h.attr("totalPages"));
        assertEquals(11L, h.attr("totalCount"));
        verify(dao.product).findFiltered("", null, "", null, "", expectedOffset, 10);
    }

    @Test
    @DisplayName("TC-PRD-11/12/14 (controller) Từ khóa, lọc tồn kho, sắp xếp được chuyển đúng xuống DAO và giữ trên URL")
    void tcPrd11_12_14_filtersForwarded() throws Exception {
        FakeHttp h = FakeHttp.get("/admin/products").loggedIn(Data.admin())
                .param("keyword", "iphone").param("stock", "out").param("status", "active").param("sort", "nameDesc");

        servlet.doGet(h.req, h.resp);

        verify(dao.product).countFiltered("iphone", null, "out", true);
        verify(dao.product).findFiltered("iphone", null, "out", true, "nameDesc", 0, 10);
        assertEquals("&keyword=iphone&stock=out&status=active&sort=nameDesc", h.attr("baseQuery"));
        assertEquals("/WEB-INF/views/sanpham.jsp", h.forwardedTo);
    }

    @Test
    @DisplayName("TC-PRD-15 Trùng tên sản phẩm (khác hoa thường)")
    void tcPrd15_duplicate() throws Exception {
        when(dao.product.findByName("IPHONE 17 PRO 256GB")).thenReturn(Data.product(1, "iPhone 17 Pro 256GB"));
        assertEquals("Tên sản phẩm đã tồn tại", saveProduct("IPHONE 17 PRO 256GB", 1, "Cái", 10, 100).flashError());
        verify(dao.product, never()).create(any());
    }

    @Test
    @DisplayName("TC-PRD-16 Sửa sản phẩm giữ nguyên tên → không báo trùng")
    void tcPrd16_editSameName() throws Exception {
        when(dao.product.findByName("iPhone 17 Pro 256GB")).thenReturn(Data.product(1, "iPhone 17 Pro 256GB"));

        FakeHttp h = post("id", 1, "productName", "iPhone 17 Pro 256GB", "categoryId", 1, "unit", "Cái",
                "minStock", 10, "maxStock", 500, "isActive", "on");

        assertEquals("Đã lưu sản phẩm", h.flashSuccess());
        ArgumentCaptor<Product> c = ArgumentCaptor.forClass(Product.class);
        verify(dao.product).update(c.capture());
        assertEquals(500, c.getValue().getMaxStock());
    }

    @Test
    @DisplayName("Giữ bộ lọc sau khi lưu: redirect về đúng trang danh sách đang lọc")
    void keepFilterAfterSave() throws Exception {
        Product p = Data.product(6, "Bàn phím cơ Demo");
        when(dao.product.findById(6)).thenReturn(p);
        FakeHttp h = post("action", "delete", "id", 6, "keyword", "bàn phím", "sort", "newest");
        assertEquals("/admin/products?keyword=b%C3%A0n+ph%C3%ADm&sort=newest", h.redirect());
    }

    @Test
    @DisplayName("TC-AUTH-15 (controller) Nhân viên kho xem sản phẩm ở chế độ chỉ đọc")
    void tcAuth15_staffReadOnly() throws Exception {
        when(dao.product.findFiltered(any(), any(), any(), any(), any(), anyInt(), anyInt())).thenReturn(List.of());
        FakeHttp h = FakeHttp.get("/admin/products").loggedIn(Data.staff());
        servlet.doGet(h.req, h.resp);
        assertEquals(true, h.attr("readOnly"));
    }
}
