package whm.servlet.adm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import whm.entity.Issue;
import whm.entity.IssueDetail;
import whm.entity.User;
import whm.support.DaoMocks;
import whm.support.Data;
import whm.support.FakeHttp;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Y3 – IssueServlet + IssueServiceImpl.approve (kiểm tra đủ tồn). Test case: TC-ISS-01…13 (TC-ISS-14 ở IssueConcurrencyDbTest).
 * Tồn kho đọc từ ReportDAO.stock(): Giày đá banh = 50, Nồi cơm điện = 0 (giống dữ liệu thật).
 */
@DisplayName("IssueServlet – phiếu xuất kho")
class IssueServletTest {
    private final DaoMocks dao = new DaoMocks();
    private final IssueServlet servlet = dao.wire(new IssueServlet());
    private Issue pending;

    @BeforeEach
    void data() {
        when(dao.user.findById(1)).thenReturn(Data.admin());
        when(dao.user.findById(4)).thenReturn(Data.staff());
        when(dao.product.findById(2)).thenReturn(Data.giay());
        when(dao.product.findById(3)).thenReturn(Data.noiCom());
        when(dao.report.stock()).thenReturn(List.of(Data.stock(Data.giay(), 50, 0), Data.stock(Data.noiCom(), 0, 0)));
        pending = Data.issue(2, Issue.PENDING, Data.staff());
        when(dao.issue.findById(2)).thenReturn(pending);
        Issue approved = Data.issue(1, Issue.APPROVED, Data.staff());
        approved.getDetails().add(new IssueDetail(approved, Data.giay(), 5));
        when(dao.issue.findById(1)).thenReturn(approved);
    }

    private FakeHttp post(User who, Object... kv) throws Exception {
        FakeHttp h = FakeHttp.post("/admin/issues").loggedIn(who);
        for (int i = 0; i < kv.length; i += 2)
            h.param((String) kv[i], kv[i + 1]);
        servlet.doPost(h.req, h.resp);
        return h;
    }

    private FakeHttp addDetail(int productId, Object qty) throws Exception {
        return post(Data.staff(), "action", "addDetail", "id", 2, "productId", productId, "quantity", qty);
    }

    private FakeHttp approve() throws Exception {
        return post(Data.admin(), "action", "approve", "id", 2);
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-ISS-01 Tạo phiếu xuất → Chờ duyệt")
    void tcIss01_create() throws Exception {
        when(dao.issue.create(any())).thenAnswer(i -> {
            Issue x = i.getArgument(0);
            x.setIssueId(3);
            return x;
        });
        FakeHttp h = post(Data.staff(), "action", "create", "recipient", "Cửa hàng Q1");
        assertEquals("Đã tạo phiếu xuất #3", h.flashSuccess());
        assertEquals("/admin/issues?view=3", h.redirect());
        verify(dao.issue).create(argThat(Issue::isPending));
    }

    @Test
    @DisplayName("TC-ISS-02 Người nhận trống")
    void tcIss02_noRecipient() throws Exception {
        assertEquals("Tên người nhận không được để trống", post(Data.staff(), "action", "create", "recipient", "").flashError());
        verify(dao.issue, never()).create(any());
    }

    @Test
    @DisplayName("TC-ISS-03 Số lượng = 0")
    void tcIss03_zeroQuantity() throws Exception {
        assertEquals("Số lượng phải lớn hơn 0", addDetail(2, 0).flashError());
    }

    @ParameterizedTest(name = "TC-ISS-04/06 Xuất {0} khi tồn 50 → duyệt được, tồn còn {1}")
    @CsvSource({ "50, 0", "49, 1" })
    void tcIss04_06_withinStock(int qty, int remaining) throws Exception {
        addDetail(2, qty);

        FakeHttp h = approve();

        assertEquals("Đã duyệt phiếu xuất — hàng đã ra kho", h.flashSuccess());
        assertEquals(Issue.APPROVED, pending.getStatus());
        assertEquals(remaining, 50 - pending.getTotalQuantity());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-ISS-05 Xuất vượt tồn 1 (51 > 50) → không duyệt, báo rõ tồn và số cần xuất")
    void tcIss05_exceedByOne() throws Exception {
        addDetail(2, 51);

        FakeHttp h = approve();

        assertEquals("Không đủ tồn kho cho \"Giày đá banh Nike Mercurial\" (tồn: 50, cần xuất: 51)", h.flashError());
        assertTrue(pending.isPending());
        verify(dao.issue, times(1)).update(pending); // chỉ lần addDetail, không có lần duyệt
    }

    @Test
    @DisplayName("TC-ISS-07 Phiếu nhiều SP, 1 SP thiếu tồn → không duyệt cả phiếu")
    void tcIss07_oneLineShort() throws Exception {
        addDetail(2, 10);
        addDetail(3, 1);

        FakeHttp h = approve();

        assertEquals("Không đủ tồn kho cho \"Nồi cơm điện cao tần Philips HD4539/62 1.5L\" (tồn: 0, cần xuất: 1)", h.flashError());
        assertTrue(pending.isPending());
    }

    @Test
    @DisplayName("TC-ISS-08 Tồn chỉ đến từ phiếu nhập chờ duyệt (tồn = 0) → không đủ tồn")
    void tcIss08_stockFromPendingReceiptOnly() throws Exception {
        addDetail(3, 5);
        assertEquals("Không đủ tồn kho cho \"Nồi cơm điện cao tần Philips HD4539/62 1.5L\" (tồn: 0, cần xuất: 5)", approve().flashError());
    }

    @Test
    @DisplayName("TC-ISS-09 Cộng dồn 30 + 30 rồi duyệt → 1 dòng 60, báo không đủ tồn")
    void tcIss09_mergeThenApprove() throws Exception {
        addDetail(2, 30);
        addDetail(2, 30);
        assertEquals(1, pending.getDetails().size());
        assertEquals(60, pending.getDetails().get(0).getQuantity());
        assertEquals("Không đủ tồn kho cho \"Giày đá banh Nike Mercurial\" (tồn: 50, cần xuất: 60)", approve().flashError());
    }

    @Test
    @DisplayName("TC-ISS-10 Duyệt phiếu xuất rỗng")
    void tcIss10_empty() throws Exception {
        assertEquals("Phiếu xuất chưa có sản phẩm nào", approve().flashError());
    }

    @Test
    @DisplayName("TC-ISS-11 Nhân viên kho duyệt phiếu xuất → bị chặn")
    void tcIss11_staffApprove() throws Exception {
        addDetail(2, 5);
        assertEquals("Chỉ Quản lý mới được duyệt phiếu xuất", post(Data.staff(), "action", "approve", "id", 2).flashError());
        assertTrue(pending.isPending());
    }

    @ParameterizedTest(name = "TC-ISS-12 Thao tác [{0}] trên phiếu xuất đã duyệt → bị chặn")
    @ValueSource(strings = { "addDetail", "removeDetail", "delete", "approve" })
    void tcIss12_approvedIsLocked(String action) throws Exception {
        FakeHttp h = post(Data.admin(), "action", action, "id", 1, "productId", 2, "quantity", 1);
        assertEquals("Phiếu đã duyệt, không thể thay đổi", h.flashError());
        verify(dao.issue, never()).update(any());
    }

    @Test
    @DisplayName("TC-ISS-13 Xóa phiếu xuất chờ duyệt")
    void tcIss13_delete() throws Exception {
        FakeHttp h = post(Data.staff(), "action", "delete", "id", 2);
        assertEquals("Đã xóa phiếu xuất", h.flashSuccess());
        assertEquals("/admin/issues", h.redirect());
        verify(dao.issue).deleteById(2);
    }
}
