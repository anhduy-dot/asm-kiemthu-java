package whm.servlet;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import whm.entity.Category;
import whm.entity.Product;
import whm.entity.User;
import whm.support.DaoMocks;
import whm.support.Data;
import whm.support.FakeHttp;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/** Y3 – HomeServlet.doGet (/dashboard). Test case: TC-RPT-11 (số liệu tổng quan, đối chiếu thêm ở DashboardDbTest) */
@DisplayName("HomeServlet – trang Tổng quan")
class HomeServletTest {
    private final DaoMocks dao = new DaoMocks();
    private final HomeServlet servlet = dao.wire(new HomeServlet());

    @Test
    @DisplayName("TC-RPT-11 (controller) Số liệu tổng quan: số SP đang bán, danh mục, nhân viên, phiếu chờ duyệt, SP cần nhập thêm")
    void tcRpt11_dashboardNumbers() throws Exception {
        when(dao.product.findActive()).thenReturn(Collections.nCopies(5, new Product()));
        when(dao.category.findAll()).thenReturn(Collections.nCopies(5, new Category()));
        when(dao.user.findAll()).thenReturn(Collections.nCopies(3, new User()));
        when(dao.receipt.countByStatus("PENDING")).thenReturn(0L);
        when(dao.issue.countByStatus("PENDING")).thenReturn(2L);
        Product giay = Data.giay(); // min 50
        when(dao.report.stock()).thenReturn(List.of(Data.stock(giay, 50, 0), Data.stock(giay, 49, 0), Data.stock(giay, 0, 0)));
        FakeHttp h = FakeHttp.get("/dashboard").loggedIn(Data.admin());

        servlet.doGet(h.req, h.resp);

        assertEquals("/WEB-INF/views/dashboard.jsp", h.forwardedTo);
        assertEquals(5, h.attr("productCount"));
        assertEquals(5, h.attr("categoryCount"));
        assertEquals(3, h.attr("userCount"));
        assertEquals(0L, h.attr("pendingReceipts"));
        assertEquals(2L, h.attr("pendingIssues"));
        assertEquals(2, ((List<?>) h.attr("lowStock")).size(), "chỉ SP có tồn < mức tối thiểu");
        assertEquals("dashboard", h.attr("active"));
        assertNotNull(h.attr("currentUser"));
    }
}
