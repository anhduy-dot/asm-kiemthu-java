package whm.servlet.adm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import whm.entity.Receipt;
import whm.entity.ReceiptDetail;
import whm.entity.User;
import whm.support.DaoMocks;
import whm.support.Data;
import whm.support.FakeHttp;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Y3 – ReceiptServlet.doGet / doPost(create, addDetail, removeDetail, approve, delete). Test case: TC-RCP-01…15, TC-PRD-17 */
@DisplayName("ReceiptServlet – phiếu nhập kho")
class ReceiptServletTest {
    private final DaoMocks dao = new DaoMocks();
    private final ReceiptServlet servlet = dao.wire(new ReceiptServlet());
    private Receipt pending;

    @BeforeEach
    void data() {
        when(dao.user.findById(1)).thenReturn(Data.admin());
        when(dao.user.findById(4)).thenReturn(Data.staff());
        when(dao.product.findById(2)).thenReturn(Data.giay());
        when(dao.product.findById(3)).thenReturn(Data.noiCom());
        pending = Data.receipt(1002, Receipt.PENDING, Data.staff());
        when(dao.receipt.findById(1002)).thenReturn(pending);
        Receipt approved = Data.receipt(1, Receipt.APPROVED, Data.admin());
        approved.getDetails().add(new ReceiptDetail(approved, Data.giay(), 50));
        when(dao.receipt.findById(1)).thenReturn(approved);
    }

    private FakeHttp post(User who, Object... kv) throws Exception {
        FakeHttp h = FakeHttp.post("/admin/receipts").loggedIn(who);
        for (int i = 0; i < kv.length; i += 2)
            h.param((String) kv[i], kv[i + 1]);
        servlet.doPost(h.req, h.resp);
        return h;
    }

    private FakeHttp addDetail(int receiptId, int productId, Object qty) throws Exception {
        return post(Data.staff(), "action", "addDetail", "id", receiptId, "productId", productId, "quantity", qty);
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-RCP-01 Tạo phiếu nhập → Chờ duyệt, người tạo là nhân viên đang đăng nhập")
    void tcRcp01_create() throws Exception {
        when(dao.receipt.create(any())).thenAnswer(i -> {
            Receipt r = i.getArgument(0);
            r.setReceiptId(1003);
            return r;
        });

        FakeHttp h = post(Data.staff(), "action", "create", "supplierName", "Công ty ABC", "remarks", "Nhập thử");

        assertEquals("Đã tạo phiếu nhập #1003", h.flashSuccess());
        assertEquals("/admin/receipts?view=1003", h.redirect());
        verify(dao.receipt).create(argThat(r -> r.isPending() && "Công ty ABC".equals(r.getSupplierName())
                && "nguyễn anh duy".equals(r.getCreatedBy().getFullName())));
    }

    @Test
    @DisplayName("TC-RCP-02 Tên nhà cung cấp trống")
    void tcRcp02_noSupplier() throws Exception {
        FakeHttp h = post(Data.staff(), "action", "create", "supplierName", "");
        assertEquals("Tên nhà cung cấp không được để trống", h.flashError());
        assertEquals("/admin/receipts", h.redirect());
        verify(dao.receipt, never()).create(any());
    }

    @Test
    @DisplayName("TC-RCP-03 Thêm dòng số lượng = 1 (biên dưới hợp lệ)")
    void tcRcp03_quantityOne() throws Exception {
        FakeHttp h = addDetail(1002, 3, 1);

        assertEquals("Đã thêm sản phẩm vào phiếu", h.flashSuccess());
        assertEquals("/admin/receipts?view=1002", h.redirect());
        assertEquals(1, pending.getDetails().size());
        assertEquals(1, pending.getDetails().get(0).getQuantity());
        verify(dao.receipt).update(pending);
    }

    @ParameterizedTest(name = "TC-RCP-04/05/06 Số lượng không hợp lệ [{0}] → \"Số lượng phải lớn hơn 0\"")
    @ValueSource(strings = { "0", "-5", "abc" })
    void tcRcp04_05_06_invalidQuantity(String qty) throws Exception {
        assertEquals("Số lượng phải lớn hơn 0", addDetail(1002, 3, qty).flashError());
        assertTrue(pending.getDetails().isEmpty());
        verify(dao.receipt, never()).update(any());
    }

    @Test
    @DisplayName("TC-RCP-07 Thêm trùng sản phẩm → cộng dồn vào 1 dòng (10 + 5 = 15)")
    void tcRcp07_mergeSameProduct() throws Exception {
        addDetail(1002, 3, 10);
        addDetail(1002, 3, 5);

        assertEquals(1, pending.getDetails().size());
        assertEquals(15, pending.getDetails().get(0).getQuantity());
        assertEquals(15, pending.getTotalQuantity());
    }

    @Test
    @DisplayName("TC-RCP-08 Sản phẩm không tồn tại")
    void tcRcp08_unknownProduct() throws Exception {
        assertEquals("Sản phẩm không tồn tại", addDetail(1002, 99999, 5).flashError());
    }

    @Test
    @DisplayName("TC-RCP-09 Bớt dòng sản phẩm → tổng số lượng cập nhật")
    void tcRcp09_removeDetail() throws Exception {
        addDetail(1002, 3, 10);
        addDetail(1002, 2, 20);

        FakeHttp h = post(Data.staff(), "action", "removeDetail", "id", 1002, "productId", 3);

        assertEquals("/admin/receipts?view=1002", h.redirect());
        assertEquals(1, pending.getDetails().size());
        assertEquals(20, pending.getTotalQuantity());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-RCP-10 Quản lý duyệt phiếu → Đã duyệt, có người duyệt + ngày duyệt")
    void tcRcp10_approve() throws Exception {
        addDetail(1002, 3, 30);

        FakeHttp h = post(Data.admin(), "action", "approve", "id", 1002);

        assertEquals("Đã duyệt phiếu nhập — hàng đã vào kho", h.flashSuccess());
        assertEquals(Receipt.APPROVED, pending.getStatus());
        assertEquals("admin", pending.getApprovedBy().getUsername());
        assertNotNull(pending.getApprovalDate());
    }

    @Test
    @DisplayName("TC-RCP-11 Duyệt phiếu chưa có sản phẩm")
    void tcRcp11_approveEmpty() throws Exception {
        assertEquals("Phiếu nhập chưa có sản phẩm nào", post(Data.admin(), "action", "approve", "id", 1002).flashError());
        assertTrue(pending.isPending());
    }

    @Test
    @DisplayName("TC-RCP-12 Nhân viên kho duyệt phiếu → bị chặn")
    void tcRcp12_staffApprove() throws Exception {
        addDetail(1002, 3, 30);
        FakeHttp h = post(Data.staff(), "action", "approve", "id", 1002);
        assertEquals("Chỉ Quản lý mới được duyệt phiếu nhập", h.flashError());
        assertTrue(pending.isPending());
    }

    @ParameterizedTest(name = "TC-RCP-13 Thao tác [{0}] trên phiếu đã duyệt → bị chặn")
    @ValueSource(strings = { "addDetail", "removeDetail", "delete", "approve" })
    void tcRcp13_approvedIsLocked(String action) throws Exception {
        FakeHttp h = post(Data.admin(), "action", action, "id", 1, "productId", 2, "quantity", 5);
        assertEquals("Phiếu đã duyệt, không thể thay đổi", h.flashError());
        verify(dao.receipt, never()).update(any());
        verify(dao.receipt, never()).deleteById(any());
    }

    @Test
    @DisplayName("TC-RCP-14 Xóa phiếu chờ duyệt")
    void tcRcp14_deletePending() throws Exception {
        FakeHttp h = post(Data.staff(), "action", "delete", "id", 1002);
        assertEquals("Đã xóa phiếu nhập", h.flashSuccess());
        assertEquals("/admin/receipts", h.redirect());
        verify(dao.receipt).deleteById(1002);
    }

    @Test
    @DisplayName("TC-RCP-15 Phiếu không tồn tại")
    void tcRcp15_unknownReceipt() throws Exception {
        assertEquals("Phiếu nhập không tồn tại", addDetail(99999, 3, 5).flashError());
    }

    @Test
    @DisplayName("Hành động không hợp lệ")
    void unknownAction() throws Exception {
        assertEquals("Hành động không hợp lệ", post(Data.admin(), "action", "hack").flashError());
    }

    @Test
    @DisplayName("TC-PRD-17 (controller) Danh sách chọn sản phẩm khi lập phiếu chỉ lấy SP đang bán")
    void tcPrd17_onlyActiveProducts() throws Exception {
        when(dao.product.findActive()).thenReturn(List.of(Data.giay()));
        FakeHttp h = FakeHttp.get("/admin/receipts").loggedIn(Data.staff()).param("view", 1002);

        servlet.doGet(h.req, h.resp);

        assertEquals("/WEB-INF/views/nhapkho.jsp", h.forwardedTo);
        assertEquals(List.of(Data.giay()).size(), ((List<?>) h.attr("products")).size());
        assertSame(pending, h.attr("current"));
        verify(dao.product).findActive();
        verify(dao.product, never()).findAll();
    }
}
