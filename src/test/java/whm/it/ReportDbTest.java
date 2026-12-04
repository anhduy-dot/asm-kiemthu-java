package whm.it;

import org.junit.jupiter.api.*;
import whm.report.FlowReport;
import whm.report.StockReport;
import whm.service.IssueServiceImpl;
import whm.service.ReceiptServiceImpl;
import whm.service.ReportServiceImpl;
import whm.servlet.HomeServlet;
import whm.servlet.adm.ReportServlet;
import whm.support.Data;
import whm.support.FakeHttp;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Y3 – Tích hợp báo cáo tồn kho / nhập – xuất / tổng quan trên dữ liệu thật.
 * Test case: TC-RPT-01, 02, 03, 04, 06, 07, 08, 11, 13 (bổ sung), TC-RCP-10 (tồn tăng sau duyệt)
 */
@DisplayName("[CSDL] Báo cáo – công thức tồn kho, báo cáo theo kỳ, tổng quan")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ReportDbTest extends DbTestBase {
    private final ReportServiceImpl report = new ReportServiceImpl();

    private Map<String, StockReport> stock() {
        return report.stock().stream().collect(Collectors.toMap(StockReport::getProductName, s -> s));
    }

    @SuppressWarnings("unchecked")
    private Map<String, FlowReport> flow(String from, String to) throws Exception {
        FakeHttp h = FakeHttp.get("/admin/reports").loggedIn(Data.admin()).param("type", "flow").param("from", from).param("to", to);
        new ReportServlet().service(h.req, h.resp);
        return ((List<FlowReport>) h.attr("flow")).stream().collect(Collectors.toMap(FlowReport::getProductName, f -> f));
    }

    @Test
    @Order(1)
    @DisplayName("TC-RPT-11 Số liệu tổng quan: 5 SP, 5 danh mục, 3 nhân viên, 0 phiếu chờ duyệt, 3 SP cần nhập thêm")
    void tcRpt11_dashboard() throws Exception {
        FakeHttp h = FakeHttp.get("/dashboard").loggedIn(Data.admin());
        new HomeServlet().service(h.req, h.resp);
        assertEquals(5, h.attr("productCount"));
        assertEquals(5, h.attr("categoryCount"));
        assertEquals(3, h.attr("userCount"));
        assertEquals(0L, h.attr("pendingReceipts"));
        assertEquals(0L, h.attr("pendingIssues"));
        assertEquals(3, ((List<?>) h.attr("lowStock")).size());
    }

    @Test
    @Order(2)
    @DisplayName("TC-RPT-01 Công thức tồn = nhập đã duyệt − xuất đã duyệt: Giày = 50, iPhone = 400")
    void tcRpt01_stockFormula() {
        Map<String, StockReport> s = stock();
        assertEquals(50, s.get("Giày đá banh Nike Mercurial").getStock());
        assertEquals(400, s.get("iPhone 17 Pro 256GB").getStock());
        assertEquals(0, s.get("Sách Tư Duy Ngược").getStock());
    }

    @Test
    @Order(3)
    @DisplayName("TC-RPT-04 (dữ liệu thật) iPhone tồn 400 > tối đa 100 → cảnh báo vượt mức")
    void tcRpt04_overOnRealData() {
        assertTrue(stock().get("iPhone 17 Pro 256GB").isOver());
        assertFalse(stock().get("Giày đá banh Nike Mercurial").isOver());
    }

    @Test
    @Order(4)
    @DisplayName("TC-RPT-02 Phiếu nhập chờ duyệt không tính vào tồn")
    void tcRpt02_pendingNotCounted() {
        ReceiptServiceImpl receipts = new ReceiptServiceImpl();
        var r = receipts.create("NCC chờ duyệt", null, 4);
        receipts.addDetail(r.getReceiptId(), 2, 10);
        assertEquals(50, stock().get("Giày đá banh Nike Mercurial").getStock());
    }

    @Test
    @Order(5)
    @DisplayName("TC-RPT-03 (dữ liệu thật) Giày tồn 50 = tối thiểu: không cảnh báo; xuất 1 → 49: \"Dưới mức tối thiểu\"")
    void tcRpt03_minBoundaryOnRealData() {
        assertFalse(stock().get("Giày đá banh Nike Mercurial").isLow());
        IssueServiceImpl issues = new IssueServiceImpl();
        var i = issues.create("Kiểm biên", null, 4);
        issues.addDetail(i.getIssueId(), 2, 1);
        issues.approve(i.getIssueId(), 1);
        StockReport giay = stock().get("Giày đá banh Nike Mercurial");
        assertEquals(49, giay.getStock());
        assertTrue(giay.isLow());
        assertTrue(report.lowStock().stream().anyMatch(x -> x.getProductId() == 2));
    }

    @Test
    @Order(6)
    @DisplayName("TC-RCP-10 (CSDL) Duyệt phiếu nhập 30 Nồi cơm điện → tồn Nồi cơm điện = 30")
    void tcRcp10_approvedReceiptAddsStock() {
        ReceiptServiceImpl receipts = new ReceiptServiceImpl();
        var r = receipts.create("Công ty ABC", null, 4);
        receipts.addDetail(r.getReceiptId(), 3, 30);
        receipts.approve(r.getReceiptId(), 1);
        assertEquals(30, stock().get("Nồi cơm điện cao tần Philips HD4539/62 1.5L").getStock());
        assertEquals("APPROVED", receipts.findById(r.getReceiptId()).getStatus());
        assertNotNull(receipts.findById(r.getReceiptId()).getApprovalDate());
    }

    @Test
    @Order(7)
    @DisplayName("TC-RPT-06 Báo cáo nhập – xuất theo kỳ 01/08 – 30/11/2026: Giày nhập 50, iPhone nhập 400")
    void tcRpt06_flowInPeriod() throws Exception {
        Map<String, FlowReport> f = flow("2026-08-01", "2026-11-30");
        assertEquals(50, f.get("Giày đá banh Nike Mercurial").getReceived());
        assertEquals(400, f.get("iPhone 17 Pro 256GB").getReceived());
    }

    @Test
    @Order(8)
    @DisplayName("TC-RPT-07 Phiếu duyệt đúng ngày cuối kỳ (24/11 14:04) được tính trọn ngày")
    void tcRpt07_approvedOnLastDay() throws Exception {
        assertEquals(400, flow("2026-11-01", "2026-11-24").get("iPhone 17 Pro 256GB").getReceived());
    }

    @Test
    @Order(9)
    @DisplayName("TC-RPT-08 Phiếu duyệt ngày sau kỳ (kỳ kết thúc 23/11) không được tính")
    void tcRpt08_approvedAfterPeriod() throws Exception {
        assertEquals(0, flow("2026-11-01", "2026-11-23").get("iPhone 17 Pro 256GB").getReceived());
    }

    @Test
    @Order(10)
    @Tag("defect")
    @DisplayName("TC-RPT-13 [DEF-07] (bổ sung ở Y3) Biên trên của kỳ: phiếu duyệt lúc 00:00 ngày 25/11 không thuộc kỳ kết thúc 24/11")
    void tcRpt13_midnightAfterPeriod() throws Exception {
        sql("UPDATE Receipt SET ApprovalDate = '2026-11-25T00:00:00' WHERE ReceiptID = 2");
        long received = flow("2026-11-01", "2026-11-24").get("iPhone 17 Pro 256GB").getReceived();
        sql("UPDATE Receipt SET ApprovalDate = '2026-11-24T14:04:25.780' WHERE ReceiptID = 2");
        assertEquals(0, received, "BETWEEN :from AND :to bao gồm cả mốc 00:00 của ngày hôm sau");
    }
}
