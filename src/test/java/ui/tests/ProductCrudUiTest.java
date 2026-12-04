package ui.tests;

import org.testng.annotations.Test;
import ui.pages.ProductsPage;
import ui.support.BaseUiTest;
import ui.support.UiConfig;

import static org.testng.Assert.*;

/**
 * Y4 – CRUD trang Sản phẩm qua giao diện: Create → Read (tìm kiếm) → Update → Delete (ngừng kinh doanh) → kích hoạt lại.
 * Sản phẩm không xóa cứng (giữ lịch sử phiếu) – "xóa" trong nghiệp vụ là Ngừng kinh doanh (BR-PRD).
 */
public class ProductCrudUiTest extends BaseUiTest {
    private final String name = "Bàn phím Selenium " + UiConfig.uniqueSuffix();

    private ProductsPage productsAsAdmin() {
        return loginAsAdmin().products();
    }

    @Test(groups = { "smoke", "regression" }, description = "TC-PRD-01 [C] Thêm sản phẩm hợp lệ → \"Đã lưu sản phẩm\", trạng thái Đang bán")
    public void create() {
        ProductsPage page = productsAsAdmin();
        shot("Mở trang Sản phẩm (Quản lý)");
        page.save(name, "Điện thoại và phụ kiện", "Cái", 5, 100);
        assertEquals(page.toast(), "Đã lưu sản phẩm");
        page.search(name);
        assertEquals(page.names(), java.util.List.of(name));
        assertEquals(page.status(name), "Đang bán");
        assertEquals(page.category(name), "Điện thoại và phụ kiện");
        shot("Thêm \"" + name + "\" → xuất hiện trong bảng, Đang bán");
    }

    @Test(groups = "regression", dependsOnMethods = "create",
            description = "TC-PRD-11 [R] Tìm kiếm không phân biệt hoa thường → thấy đúng sản phẩm")
    public void readBySearch() {
        ProductsPage page = productsAsAdmin().search(name.toUpperCase());
        assertEquals(page.names(), java.util.List.of(name));
        assertEquals(page.unit(name), "Cái");
        assertEquals(page.minStock(name), "5");
        assertEquals(page.maxStock(name), "100");
        shot("Tìm \"" + name.toUpperCase() + "\" → 1 kết quả, đúng dữ liệu đã thêm");
    }

    @Test(groups = "regression", dependsOnMethods = "create",
            description = "TC-PRD-16 [U] Sửa sản phẩm (giữ nguyên tên, tối đa 100 → 500) → \"Đã lưu sản phẩm\"")
    public void update() {
        ProductsPage page = productsAsAdmin().search(name).edit(name);
        assertEquals(page.formName(), name, "form nạp đúng sản phẩm cần sửa");
        assertTrue(page.formHeading().contains("Cập nhật"));
        shot("Bấm Sửa → form chuyển sang \"Cập nhật sản phẩm\"");
        page.save(null, null, null, null, 500);
        assertEquals(page.toast(), "Đã lưu sản phẩm");
        page.search(name);
        assertEquals(page.maxStock(name), "500");
        shot("Cập nhật tồn tối đa 500 → bảng hiển thị 500");
    }

    @Test(groups = "regression", dependsOnMethods = "update",
            description = "TC-PRD-09 [D] Ngừng kinh doanh (có hộp xác nhận) → trạng thái Ngừng bán")
    public void deleteMeansDeactivate() {
        ProductsPage page = productsAsAdmin().search(name);
        String question = page.deactivate(name);
        assertEquals(question, "Ngừng kinh doanh sản phẩm này?");
        assertEquals(page.toast(), "Đã ngừng kinh doanh sản phẩm");
        page.search(name);
        assertEquals(page.status(name), "Ngừng bán");
        shot("Ngừng kinh doanh → trạng thái \"Ngừng bán\" (không xóa để giữ lịch sử)");
    }

    @Test(groups = "regression", dependsOnMethods = "deleteMeansDeactivate",
            description = "TC-PRD-10 Kích hoạt lại sản phẩm → trạng thái Đang bán")
    public void reactivate() {
        ProductsPage page = productsAsAdmin().search(name);
        page.activate(name);
        assertEquals(page.toast(), "Đã mở kinh doanh sản phẩm");
        page.search(name);
        assertEquals(page.status(name), "Đang bán");
        shot("Kích hoạt lại → \"Đang bán\"");
    }

    @Test(groups = "regression", dependsOnMethods = "create",
            description = "TC-PRD-15 Thêm trùng tên (khác hoa thường) → \"Tên sản phẩm đã tồn tại\"")
    public void duplicateName() {
        ProductsPage page = productsAsAdmin();
        page.save(name.toLowerCase(), "Điện thoại và phụ kiện", "Cái", 1, 10);
        assertEquals(page.toast(), "Tên sản phẩm đã tồn tại");
        assertTrue(page.toastIsError());
        shot("Thêm trùng tên → báo lỗi, không lưu");
    }

    @Test(groups = "regression", description = "TC-AUTH-15 Nhân viên kho chỉ xem sản phẩm: không có form thêm / sửa, không có nút ngừng bán")
    public void staffReadOnly() {
        ProductsPage page = loginAsStaff().products();
        assertFalse(page.hasEditForm());
        assertFalse(page.names().isEmpty(), "vẫn xem được danh sách");
        shot("Đăng nhập nhân viên kho (anhduy) → trang Sản phẩm chỉ đọc");
    }
}
