package whm.filter;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedConstruction;
import whm.dao.UserDAOImpl;
import whm.entity.User;
import whm.support.Data;
import whm.support.FakeHttp;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Y3 – AuthFilter.doFilter: bắt đăng nhập, phân quyền phía server, đăng xuất khi tài khoản đổi.
 * Test case: TC-AUTH-08, 09, 12, 13, 14, 15 (phần quyền), 16, 19.
 * XAuth.refreshCurrentUser() gọi {@code new UserDAOImpl()} → dùng Mockito mockConstruction.
 */
@DisplayName("AuthFilter – bắt đăng nhập và phân quyền")
class AuthFilterTest {
    private static final String NO_PERMISSION = "Bạn không có quyền truy cập chức năng này";

    private final AuthFilter filter = new AuthFilter();
    private final FilterChain chain = mock(FilterChain.class);
    /** "CSDL" mà UserDAOImpl giả lập đọc ra, theo UserID */
    private final Map<Integer, User> db = new HashMap<>();
    private MockedConstruction<UserDAOImpl> userDao;

    @BeforeEach
    void mockUserDao() {
        db.put(1, Data.admin());
        db.put(4, Data.staff());
        userDao = mockConstruction(UserDAOImpl.class,
                (mock, ctx) -> when(mock.findById(any())).thenAnswer(i -> db.get(i.<Integer>getArgument(0))));
    }

    @AfterEach
    void close() {
        userDao.close();
    }

    private FakeHttp run(FakeHttp h) throws Exception {
        filter.doFilter(h.req, h.resp, chain);
        return h;
    }

    private void assertPassedThrough(FakeHttp h) throws Exception {
        verify(chain).doFilter(h.req, h.resp);
        assertNull(h.redirectedTo);
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-AUTH-08 Chưa đăng nhập vào trang quản trị → chuyển về /login")
    void tcAuth08_notSignedIn() throws Exception {
        FakeHttp h = run(FakeHttp.get("/admin/products"));
        assertEquals("/login", h.redirect());
        verifyNoInteractions(chain);
    }

    @ParameterizedTest(name = "TC-AUTH-09 Trang công khai {0} không cần đăng nhập")
    @ValueSource(strings = { "/login", "/forgot-password", "/reset-password", "/assets/css/app.css", "/favicon.ico" })
    void tcAuth09_publicPages(String path) throws Exception {
        assertPassedThrough(run(FakeHttp.get(path)));
    }

    @Test
    @DisplayName("TC-AUTH-12 Tài khoản bị khóa khi đang đăng nhập → đăng xuất ở request kế tiếp")
    void tcAuth12_deactivatedWhileSignedIn() throws Exception {
        User inDb = Data.copy(Data.staff());
        inDb.setIsActive(false);
        db.put(4, inDb);

        FakeHttp h = run(FakeHttp.get("/admin/receipts").loggedIn(Data.staff()));

        assertTrue(h.sessionInvalidated);
        assertEquals("/login", h.redirect());
        verifyNoInteractions(chain);
    }

    @Test
    @DisplayName("TC-AUTH-13 Bị đổi vai trò khi đang đăng nhập → đăng xuất ở request kế tiếp")
    void tcAuth13_roleChangedWhileSignedIn() throws Exception {
        User inDb = Data.copy(Data.staff());
        inDb.setRole(Data.role(1));
        db.put(4, inDb);

        FakeHttp h = run(FakeHttp.get("/dashboard").loggedIn(Data.staff()));

        assertTrue(h.sessionInvalidated);
        assertEquals("/login", h.redirect());
    }

    @Test
    @DisplayName("TC-AUTH-13b Chỉ đổi họ tên → giữ phiên, cập nhật tên mới ngay")
    void tcAuth13b_profileChangeKeepsSession() throws Exception {
        User inDb = Data.copy(Data.staff());
        inDb.setFullName("Nguyễn Anh Duy (mới)");
        db.put(4, inDb);

        FakeHttp h = run(FakeHttp.get("/dashboard").loggedIn(Data.staff()));

        assertPassedThrough(h);
        assertEquals("Nguyễn Anh Duy (mới)", h.sessionUser().getFullName());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC-AUTH-14 Nhân viên kho vào trang Nhân viên → về /dashboard, báo không có quyền")
    void tcAuth14_staffOpensUsers() throws Exception {
        FakeHttp h = run(FakeHttp.get("/admin/users").loggedIn(Data.staff()));
        assertEquals("/dashboard", h.redirect());
        assertEquals(NO_PERMISSION, h.flashError());
        verifyNoInteractions(chain);
    }

    @ParameterizedTest(name = "TC-AUTH-15 Nhân viên kho được XEM {0}")
    @ValueSource(strings = { "/admin/categories", "/admin/products", "/admin/reports", "/admin/receipts", "/admin/issues" })
    void tcAuth15_staffCanView(String path) throws Exception {
        assertPassedThrough(run(FakeHttp.get(path).loggedIn(Data.staff())));
    }

    @ParameterizedTest(name = "TC-AUTH-16 Nhân viên kho gửi POST {0} → bị chặn")
    @ValueSource(strings = { "/admin/products", "/admin/categories", "/admin/users", "/admin/reports" })
    void tcAuth16_staffPostBlocked(String path) throws Exception {
        FakeHttp h = run(FakeHttp.post(path).loggedIn(Data.staff()));
        assertEquals("/dashboard", h.redirect());
        assertEquals(NO_PERMISSION, h.flashError());
        verifyNoInteractions(chain);
    }

    @Test
    @DisplayName("TC-AUTH-16b Nhân viên kho được POST phiếu nhập / phiếu xuất")
    void tcAuth16b_staffPostOrdersAllowed() throws Exception {
        assertPassedThrough(run(FakeHttp.post("/admin/receipts").loggedIn(Data.staff())));
    }

    @Test
    @DisplayName("TC-AUTH-19 WebSocket /admin/ws khi chưa đăng nhập → 302 về /login")
    void tcAuth19_websocketRequiresLogin() throws Exception {
        FakeHttp h = run(FakeHttp.get("/admin/ws"));
        assertEquals("/login", h.redirect());
        verifyNoInteractions(chain);
    }

    @Test
    @DisplayName("TC-AUTH-19b WebSocket /admin/ws: nhân viên kho đã đăng nhập được kết nối")
    void tcAuth19b_websocketSignedIn() throws Exception {
        assertPassedThrough(run(FakeHttp.get("/admin/ws").loggedIn(Data.staff())));
    }
}
