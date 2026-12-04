package whm.support;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import whm.entity.User;
import whm.util.XAuth;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Request / response / session giả lập bằng Mockito, có "bộ nhớ" để kiểm tra kết quả:
 * trang được forward tới, địa chỉ redirect, flash message, cookie, nội dung JSON...
 * Dùng cho các test mức controller (doGet / doPost) của Y3 — không cần Tomcat, không cần CSDL.
 */
public final class FakeHttp {
    public static final String CTX = "/QuanLy_Kho";

    public final HttpServletRequest req = mock(HttpServletRequest.class);
    public final HttpServletResponse resp = mock(HttpServletResponse.class);
    public final HttpSession session = mock(HttpSession.class);

    public final Map<String, String> params = new HashMap<>();
    public final Map<String, Object> attrs = new HashMap<>();
    public final Map<String, Object> sessionAttrs = new HashMap<>();
    public final List<Cookie> addedCookies = new ArrayList<>();
    public final List<String> servletLog = new ArrayList<>();
    public Cookie[] requestCookies;
    public String forwardedTo;
    public String redirectedTo;
    public boolean sessionInvalidated;
    public int sessionIdChanges;
    private final StringWriter body = new StringWriter();

    public FakeHttp() {
        this("GET", "/");
    }

    public FakeHttp(String method, String path) {
        try {
            lenient().when(req.getMethod()).thenReturn(method);
            lenient().when(req.getContextPath()).thenReturn(CTX);
            lenient().when(req.getServletPath()).thenReturn(path);
            lenient().when(req.getRequestURI()).thenReturn(CTX + path);
            lenient().when(req.getScheme()).thenReturn("http");
            lenient().when(req.getServerName()).thenReturn("localhost");
            lenient().when(req.getServerPort()).thenReturn(8080);
            lenient().when(req.getParameter(anyString())).thenAnswer(i -> params.get(i.<String>getArgument(0)));
            lenient().when(req.getAttribute(anyString())).thenAnswer(i -> attrs.get(i.<String>getArgument(0)));
            lenient().doAnswer(i -> attrs.put(i.getArgument(0), i.getArgument(1))).when(req).setAttribute(anyString(), any());
            lenient().when(req.getCookies()).thenAnswer(i -> requestCookies);
            lenient().when(req.getSession()).thenReturn(session);
            lenient().when(req.getSession(anyBoolean())).thenReturn(session);
            lenient().when(req.changeSessionId()).thenAnswer(i -> "session-" + (++sessionIdChanges));
            lenient().when(req.getRequestDispatcher(anyString())).thenAnswer(i -> {
                String path0 = i.getArgument(0);
                RequestDispatcher rd = mock(RequestDispatcher.class);
                lenient().doAnswer(x -> forwardedTo = path0).when(rd).forward(any(), any());
                return rd;
            });

            lenient().when(session.getAttribute(anyString())).thenAnswer(i -> sessionAttrs.get(i.<String>getArgument(0)));
            lenient().doAnswer(i -> sessionAttrs.put(i.getArgument(0), i.getArgument(1))).when(session).setAttribute(anyString(), any());
            lenient().doAnswer(i -> sessionAttrs.remove(i.<String>getArgument(0))).when(session).removeAttribute(anyString());
            lenient().doAnswer(i -> { sessionAttrs.clear(); sessionInvalidated = true; return null; }).when(session).invalidate();

            lenient().doAnswer(i -> redirectedTo = i.getArgument(0)).when(resp).sendRedirect(anyString());
            lenient().doAnswer(i -> addedCookies.add(i.getArgument(0))).when(resp).addCookie(any());
            lenient().when(resp.getWriter()).thenReturn(new PrintWriter(body, true));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static FakeHttp get(String path) {
        return new FakeHttp("GET", path);
    }

    public static FakeHttp post(String path) {
        return new FakeHttp("POST", path);
    }

    public FakeHttp param(String name, Object value) {
        params.put(name, value == null ? null : String.valueOf(value));
        return this;
    }

    public FakeHttp loggedIn(User u) {
        sessionAttrs.put(XAuth.SESSION_USER, u);
        return this;
    }

    public FakeHttp cookie(String name, String value) {
        List<Cookie> list = requestCookies == null ? new ArrayList<>() : new ArrayList<>(List.of(requestCookies));
        list.add(new Cookie(name, value));
        requestCookies = list.toArray(new Cookie[0]);
        return this;
    }

    /** ServletConfig giả để gọi được {@code servlet.log(...)} (ForgotPasswordServlet ghi link ra log). */
    public ServletConfig servletConfig() {
        ServletConfig cfg = mock(ServletConfig.class);
        ServletContext ctx = mock(ServletContext.class);
        lenient().when(cfg.getServletContext()).thenReturn(ctx);
        lenient().when(cfg.getServletName()).thenReturn("test");
        lenient().doAnswer(i -> servletLog.add(i.getArgument(0))).when(ctx).log(anyString());
        lenient().doAnswer(i -> servletLog.add(i.getArgument(0))).when(ctx).log(anyString(), any(Throwable.class));
        return cfg;
    }

    // ---------- kết quả ----------

    /** Địa chỉ redirect đã bỏ context path, ví dụ "/dashboard". */
    public String redirect() {
        return redirectedTo == null ? null : redirectedTo.substring(CTX.length());
    }

    public String flashSuccess() {
        return (String) sessionAttrs.get("flashSuccess");
    }

    public String flashError() {
        return (String) sessionAttrs.get("flashError");
    }

    public Object attr(String name) {
        return attrs.get(name);
    }

    public Optional<Cookie> addedCookie(String name) {
        return addedCookies.stream().filter(c -> c.getName().equals(name)).reduce((a, b) -> b);
    }

    public String body() {
        return body.toString();
    }

    public User sessionUser() {
        return (User) sessionAttrs.get(XAuth.SESSION_USER);
    }
}
