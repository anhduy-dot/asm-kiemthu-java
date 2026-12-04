package whm.it;

import org.junit.jupiter.api.*;
import whm.dao.ProductDAOImpl;
import whm.entity.Product;
import whm.servlet.adm.ProductServlet;
import whm.service.ProductServiceImpl;
import whm.support.Data;
import whm.support.FakeHttp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Y3 – Tích hợp ProductServlet → ProductServiceImpl → ProductDAOImpl → SQL Server (không mock).
 * Test case: TC-PRD-01, 09, 10, 11, 12, 13, 14, 15, 17
 */
@DisplayName("[CSDL] Sản phẩm – tìm kiếm, lọc, phân trang, sắp xếp")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ProductDbTest extends DbTestBase {
    private final ProductServlet servlet = new ProductServlet(); // servlet THẬT, gọi qua service() công khai
    private final ProductDAOImpl dao = new ProductDAOImpl();

    @SuppressWarnings("unchecked")
    private List<String> listNames(Object... kv) throws Exception {
        FakeHttp h = FakeHttp.get("/admin/products").loggedIn(Data.admin());
        for (int i = 0; i < kv.length; i += 2)
            h.param((String) kv[i], kv[i + 1]);
        servlet.service(h.req, h.resp);
        List<String> names = new ArrayList<>();
        ((List<Product>) h.attr("products")).forEach(p -> names.add(p.getProductName()));
        return names;
    }

    @Test
    @Order(1)
    @DisplayName("TC-PRD-11 Tìm kiếm không phân biệt hoa thường: \"iphone\" → iPhone 17 Pro 256GB")
    void tcPrd11_searchCaseInsensitive() throws Exception {
        assertEquals(List.of("iPhone 17 Pro 256GB"), listNames("keyword", "iphone"));
        assertEquals(List.of("iPhone 17 Pro 256GB"), listNames("keyword", "IPHONE 17"));
    }

    @Test
    @Order(2)
    @DisplayName("TC-PRD-12 Lọc \"Hết hàng\" → chỉ SP có tồn ≤ 0")
    void tcPrd12_outOfStock() throws Exception {
        List<String> out = listNames("stock", "out");
        assertEquals(3, out.size(), out.toString());
        assertTrue(out.stream().anyMatch(n -> n.startsWith("Nồi cơm điện")));
        assertTrue(out.contains("Nước Hoa Afternoon Swim"));
        assertTrue(out.contains("Sách Tư Duy Ngược"));
        assertEquals(List.of("Giày đá banh Nike Mercurial", "iPhone 17 Pro 256GB"), listNames("stock", "in"));
    }

    @Test
    @Order(3)
    @DisplayName("TC-PRD-14 Sắp xếp tên Z→A = đảo ngược thứ tự A→Z")
    void tcPrd14_sortDesc() throws Exception {
        List<String> asc = listNames();
        List<String> desc = listNames("sort", "nameDesc");
        List<String> reversed = new ArrayList<>(asc);
        Collections.reverse(reversed);
        assertEquals(reversed, desc);
        assertEquals("Sách Tư Duy Ngược", desc.get(0));
    }

    @Test
    @Order(4)
    @DisplayName("TC-PRD-15 Trùng tên khác hoa thường (CSDL so sánh lower()) → báo trùng")
    void tcPrd15_duplicateIgnoreCase() throws Exception {
        assertNotNull(dao.findByName("IPHONE 17 PRO 256GB"));
        FakeHttp h = FakeHttp.post("/admin/products").loggedIn(Data.admin()).param("productName", "IPHONE 17 PRO 256GB")
                .param("categoryId", 1).param("unit", "Cái");
        servlet.service(h.req, h.resp);
        assertEquals("Tên sản phẩm đã tồn tại", h.flashError());
    }

    @Test
    @Order(5)
    @DisplayName("TC-PRD-01/09/10 Thêm → ngừng kinh doanh → kích hoạt lại (lưu thật vào CSDL)")
    void tcPrd01_09_10_lifecycle() throws Exception {
        FakeHttp add = FakeHttp.post("/admin/products").loggedIn(Data.admin()).param("productName", "Bàn phím cơ Demo")
                .param("categoryId", 1).param("unit", "Cái").param("minStock", 5).param("maxStock", 100);
        servlet.service(add.req, add.resp);
        assertEquals("Đã lưu sản phẩm", add.flashSuccess());
        Product p = dao.findByName("Bàn phím cơ Demo");
        assertTrue(p.getIsActive());

        FakeHttp off = FakeHttp.post("/admin/products").loggedIn(Data.admin()).param("action", "delete").param("id", p.getProductId());
        servlet.service(off.req, off.resp);
        assertFalse(dao.findById(p.getProductId()).getIsActive());
        assertTrue(dao.findActive().stream().noneMatch(x -> x.getProductName().equals("Bàn phím cơ Demo")),
                "TC-PRD-17: SP ngừng bán không có trong danh sách chọn khi lập phiếu");

        FakeHttp on = FakeHttp.post("/admin/products").loggedIn(Data.admin()).param("action", "activate").param("id", p.getProductId());
        servlet.service(on.req, on.resp);
        assertTrue(dao.findById(p.getProductId()).getIsActive());
    }

    @Test
    @Order(6)
    @DisplayName("TC-PRD-13 Phân trang 11 SP: trang 1 có 10, trang 2 có 1; page=0 → trang 1; page=99 → trang cuối")
    void tcPrd13_paging() throws Exception {
        ProductServiceImpl service = new ProductServiceImpl();
        long now = dao.countFiltered("", null, "", null);
        for (long i = now; i < 11; i++) {
            Product p = Data.product(0, "Demo phân trang " + i);
            p.setProductId(null);
            p.setCategory(new whm.dao.CategoryDAOImpl().findById(1));
            service.save(p);
        }
        assertEquals(10, listNames("page", 1).size());
        assertEquals(1, listNames("page", 2).size());
        assertEquals(listNames("page", 1), listNames("page", 0));
        assertEquals(listNames("page", 2), listNames("page", 99));
    }
}
