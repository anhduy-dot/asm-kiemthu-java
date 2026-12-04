package ui.tests;

import org.testng.annotations.Test;
import ui.pages.CategoriesPage;
import ui.support.BaseUiTest;
import ui.support.UiConfig;

import static org.testng.Assert.*;

/** Y4 – CRUD đầy đủ trang Danh mục (có xóa thật): Create → Read → Update → Delete. */
public class CategoryCrudUiTest extends BaseUiTest {
    private final String suffix = UiConfig.uniqueSuffix();
    private final String name = "Đồ chơi Selenium " + suffix;
    private final String renamed = "Đồ chơi trẻ em Selenium " + suffix;

    private CategoriesPage categories() {
        return loginAsAdmin().categories();
    }

    @Test(groups = { "smoke", "regression" }, description = "TC-CAT-02 [C] Thêm danh mục → \"Đã lưu danh mục\", hiện trong bảng")
    public void create() {
        CategoriesPage page = categories();
        int before = page.names().size();
        shot("Mở trang Danh mục: " + before + " danh mục");
        page.save(name);
        assertEquals(page.toast(), "Đã lưu danh mục");
        assertTrue(page.names().contains(name));
        assertEquals(page.names().size(), before + 1);
        shot("Thêm \"" + name + "\" thành công");
    }

    @Test(groups = "regression", dependsOnMethods = "create", description = "TC-CAT-12/07 [R][U] Mở form sửa → đổi tên → \"Đã lưu danh mục\"")
    public void update() {
        CategoriesPage page = categories().edit(name);
        assertEquals(page.formValue(), name);
        assertEquals(page.formButton(), "Cập nhật");
        shot("Bấm Sửa → form nạp tên danh mục, nút đổi thành \"Cập nhật\"");
        page.save(renamed);
        assertEquals(page.toast(), "Đã lưu danh mục");
        assertTrue(page.names().contains(renamed));
        assertFalse(page.names().contains(name));
        shot("Đổi tên thành \"" + renamed + "\"");
    }

    @Test(groups = "regression", dependsOnMethods = "create", description = "TC-CAT-05 Thêm trùng tên → \"Tên danh mục đã tồn tại\"")
    public void duplicate() {
        CategoriesPage page = categories();
        page.save("Thời trang nam nữ");
        assertEquals(page.toast(), "Tên danh mục đã tồn tại");
        shot("Thêm trùng \"Thời trang nam nữ\" → báo lỗi");
    }

    /** Smoke không chạy update → ignoreMissingDependencies; xóa theo tên đang có (đã đổi hoặc chưa). */
    @Test(groups = { "smoke", "regression" }, dependsOnMethods = { "create", "update" }, ignoreMissingDependencies = true,
            description = "TC-CAT-09 [D] Xóa danh mục trống (hộp xác nhận) → biến mất khỏi bảng")
    public void delete() {
        CategoriesPage page = categories();
        String target = page.names().contains(renamed) ? renamed : name;
        assertEquals(page.delete(target), "Xóa danh mục này?");
        assertEquals(page.toast(), "Đã xóa danh mục");
        assertFalse(page.names().contains(target));
        shot("Xóa \"" + target + "\" → \"Đã xóa danh mục\"");
    }

    @Test(groups = "regression", description = "TC-CAT-10 Xóa danh mục đang có sản phẩm → báo lỗi, danh mục vẫn còn")
    public void deleteInUse() {
        CategoriesPage page = categories();
        page.delete("Điện thoại và phụ kiện");
        assertEquals(page.toast(), "Không thể xóa: danh mục đang được sử dụng bởi sản phẩm");
        assertTrue(page.names().contains("Điện thoại và phụ kiện"));
        shot("Xóa \"Điện thoại và phụ kiện\" (đang có iPhone) → bị chặn");
    }
}
