package whm.it;

import org.junit.jupiter.api.*;
import whm.report.StockReport;
import whm.service.IssueServiceImpl;
import whm.service.ReceiptServiceImpl;
import whm.service.ReportServiceImpl;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Y3 – Phiếu xuất trên CSDL thật. Test case: TC-ISS-04 (xuất đúng bằng tồn), TC-ISS-14 (duyệt đồng thời – RISK-01).
 */
@DisplayName("[CSDL] Phiếu xuất – xuất hết tồn, duyệt đồng thời")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class IssueConcurrencyDbTest extends DbTestBase {
    private static final int IPHONE = 1, GIAY = 2;
    private final IssueServiceImpl issues = new IssueServiceImpl();

    private long stockOf(int productId) {
        return new ReportServiceImpl().stock().stream().filter(s -> s.getProductId() == productId)
                .mapToLong(StockReport::getStock).findFirst().orElseThrow();
    }

    private int pendingIssue(int productId, int qty) {
        var i = issues.create("Cửa hàng Q1", null, 4);
        issues.addDetail(i.getIssueId(), productId, qty);
        return i.getIssueId();
    }

    @Test
    @Order(1)
    @DisplayName("TC-ISS-04 (CSDL) Xuất đúng bằng tồn 50 Giày → duyệt được, tồn = 0")
    void tcIss04_issueAllStock() {
        assertEquals(50, stockOf(GIAY));
        int id = pendingIssue(GIAY, 50);
        issues.approve(id, 1);
        assertEquals(0, stockOf(GIAY));
        assertEquals("APPROVED", issues.findById(id).getStatus());
    }

    @Test
    @Order(2)
    @Tag("defect")
    @DisplayName("TC-ISS-14 [DEF-06 / RISK-01] Hai phiếu xuất duyệt đồng thời vượt tổng tồn → chỉ 1 phiếu được duyệt, tồn không âm")
    void tcIss14_concurrentApprovals() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (int round = 1; round <= 5; round++) {
                long stock = stockOf(IPHONE);
                if (stock < 10) { // nạp thêm hàng cho vòng sau
                    ReceiptServiceImpl r = new ReceiptServiceImpl();
                    var rec = r.create("Nạp thêm", null, 4);
                    r.addDetail(rec.getReceiptId(), IPHONE, 400);
                    r.approve(rec.getReceiptId(), 1);
                    stock = stockOf(IPHONE);
                }
                int each = (int) (stock / 2 + 1); // mỗi phiếu ≤ tồn, nhưng tổng 2 phiếu > tồn
                int a = pendingIssue(IPHONE, each), b = pendingIssue(IPHONE, each);
                CyclicBarrier start = new CyclicBarrier(2);
                List<Future<String>> results = new ArrayList<>();
                for (int id : new int[] { a, b })
                    results.add(pool.submit(() -> {
                        start.await();
                        try {
                            issues.approve(id, 1);
                            return "APPROVED";
                        } catch (IllegalStateException e) {
                            return e.getMessage();
                        }
                    }));
                String ra = results.get(0).get(30, TimeUnit.SECONDS), rb = results.get(1).get(30, TimeUnit.SECONDS);
                long after = stockOf(IPHONE);
                System.out.printf("[TC-ISS-14] vòng %d: tồn %d, 2 phiếu x %d → #%d: %s | #%d: %s | tồn sau: %d%n",
                        round, stock, each, a, ra, b, rb, after);
                assertFalse("APPROVED".equals(ra) && "APPROVED".equals(rb),
                        "Cả 2 phiếu cùng được duyệt → tồn kho âm (" + after + "). Kiểm tra tồn và cập nhật nằm ở 2 giao dịch riêng.");
                assertTrue(after >= 0, "tồn âm: " + after);
            }
        } finally {
            pool.shutdownNow();
        }
    }
}
