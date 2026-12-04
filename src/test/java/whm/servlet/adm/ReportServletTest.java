package whm.servlet.adm;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import whm.entity.Product;
import whm.report.StockReport;
import whm.support.DaoMocks;
import whm.support.Data;
import whm.support.FakeHttp;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Y3 – ReportServlet.doGet(type=stock|flow, format=json) + StockReport. Test case: TC-RPT-03, 04, 05, 07, 09, 10 */
@DisplayName("ReportServlet – báo cáo tồn kho, nhập – xuất")
class ReportServletTest {
    private final DaoMocks dao = new DaoMocks();
    private final ReportServlet servlet = dao.wire(new ReportServlet());
    private final SimpleDateFormat day = new SimpleDateFormat("yyyy-MM-dd");

    private static StockReport stock(int min, int max, long current) {
        Product p = Data.product(9, "SP biên");
        p.setMinStock(min);
        p.setMaxStock(max);
        return Data.stock(p, current, 0);
    }

    @ParameterizedTest(name = "TC-RPT-03 Biên tồn tối thiểu 50: tồn {0} → cảnh báo dưới mức = {1}")
    @CsvSource({ "51, false", "50, false", "49, true" })
    void tcRpt03_minBoundary(long current, boolean low) {
        assertEquals(low, stock(50, 1000, current).isLow());
    }

    @ParameterizedTest(name = "TC-RPT-04 Biên tồn tối đa 100: tồn {0} → vượt mức = {1}")
    @CsvSource({ "99, false", "100, false", "101, true", "400, true" })
    void tcRpt04_maxBoundary(long current, boolean over) {
        assertEquals(over, stock(10, 100, current).isOver());
    }

    @Test
    @DisplayName("TC-RPT-05 Tồn tối đa = 0 → không bao giờ báo vượt mức")
    void tcRpt05_maxZero() {
        assertFalse(stock(0, 0, 1_000_000).isOver());
    }

    @Test
    @DisplayName("TC-RPT-01 (controller) Trang báo cáo tồn hiển thị đúng dữ liệu tồn kho")
    void tcRpt01_stockPage() throws Exception {
        List<StockReport> s = List.of(Data.stock(Data.giay(), 50, 0));
        when(dao.report.stock()).thenReturn(s);
        FakeHttp h = FakeHttp.get("/admin/reports").loggedIn(Data.admin());

        servlet.doGet(h.req, h.resp);

        assertEquals("/WEB-INF/views/baocao.jsp", h.forwardedTo);
        assertSame(s, h.attr("stock"));
        assertEquals("stock", h.attr("type"));
    }

    @Test
    @Tag("smoke")
    @DisplayName("Báo cáo tồn dạng JSON (trang báo cáo realtime) có đủ trường và cờ cảnh báo")
    void stockJson() throws Exception {
        when(dao.report.stock()).thenReturn(List.of(Data.stock(Data.giay(), 50, 1)));
        FakeHttp h = FakeHttp.get("/admin/reports").loggedIn(Data.admin()).param("format", "json");

        servlet.doGet(h.req, h.resp);

        verify(h.resp).setContentType("application/json;charset=UTF-8");
        assertEquals("[{\"productId\":2,\"productName\":\"Giày đá banh Nike Mercurial\",\"unit\":\"Đôi\",\"received\":50,"
                + "\"issued\":1,\"stock\":49,\"minStock\":50,\"maxStock\":1000,\"low\":true,\"over\":false}]", h.body());
        assertNull(h.forwardedTo);
    }

    @Test
    @DisplayName("TC-RPT-07 (controller) Ngày cuối kỳ được tính trọn ngày: to=2026-11-24 → truy vấn tới 2026-11-25 00:00")
    void tcRpt07_endDateInclusive() throws Exception {
        FakeHttp h = FakeHttp.get("/admin/reports").loggedIn(Data.admin())
                .param("type", "flow").param("from", "2026-11-01").param("to", "2026-11-24");

        servlet.doGet(h.req, h.resp);

        verify(dao.report).flow(day.parse("2026-11-01"), day.parse("2026-11-25"));
    }

    @Test
    @DisplayName("TC-RPT-09 Không nhập ngày / sai định dạng → từ 30 ngày trước đến hôm nay")
    void tcRpt09_defaultPeriod() throws Exception {
        FakeHttp h = FakeHttp.get("/admin/reports").loggedIn(Data.admin()).param("type", "flow").param("from", "abc");

        servlet.doGet(h.req, h.resp);

        ArgumentCaptor<Date> from = ArgumentCaptor.forClass(Date.class);
        ArgumentCaptor<Date> to = ArgumentCaptor.forClass(Date.class);
        verify(dao.report).flow(from.capture(), to.capture());
        long days = Math.round((to.getValue().getTime() - from.getValue().getTime()) / 86_400_000.0);
        assertEquals(30, days);
        assertTrue(Math.abs(to.getValue().getTime() - System.currentTimeMillis()) < 60_000, "đến ngày = bây giờ");
        assertEquals(day.format(new Date()), h.attr("to"));
    }

    @Test
    @Tag("defect")
    @DisplayName("TC-RPT-10 [DEF-04] Từ ngày > đến ngày phải báo lỗi")
    void tcRpt10_fromAfterTo() throws Exception {
        FakeHttp h = FakeHttp.get("/admin/reports").loggedIn(Data.admin())
                .param("type", "flow").param("from", "2026-11-30").param("to", "2026-11-01");

        servlet.doGet(h.req, h.resp);

        Object error = h.attr("flashError") != null ? h.attr("flashError") : h.flashError();
        assertEquals("Từ ngày phải trước hoặc bằng đến ngày", error, "DEF-04: vẫn truy vấn và trả bảng toàn số 0");
        verify(dao.report, never()).flow(any(), any());
    }
}
