package whm.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import whm.entity.User;
import whm.support.Data;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

/** Y3 – XToken (link đặt lại mật khẩu) và XAuth (băm mật khẩu). Test case: TC-ACC-13 + kiểm tra đơn vị bổ sung */
@DisplayName("XToken / XAuth – token đặt lại mật khẩu, băm mật khẩu")
class XTokenTest {
    private final User admin = Data.admin();

    /** Tạo token với hạn dùng tùy ý, ký bằng đúng khóa của ứng dụng (gọi hàm private sign qua reflection). */
    private static String tokenExpiringAt(User u, long expiresMillis) throws Exception {
        String payload = u.getUserId() + ":" + expiresMillis;
        Method sign = XToken.class.getDeclaredMethod("sign", String.class, User.class);
        sign.setAccessible(true);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8))
                + "." + sign.invoke(null, payload, u);
    }

    @Test
    @DisplayName("TC-ACC-13 Biên thời hạn link: hết hạn 1 giây trước bị từ chối, còn 1 giây được chấp nhận")
    void tcAcc13_expiryBoundary() throws Exception {
        long now = System.currentTimeMillis();
        String expired = tokenExpiringAt(admin, now - 1_000);
        String valid = tokenExpiringAt(admin, now + 1_000);

        assertNull(XToken.userIdOf(expired));
        assertFalse(XToken.matches(expired, admin));
        assertEquals(1, XToken.userIdOf(valid));
        assertTrue(XToken.matches(valid, admin));
    }

    @Test
    @DisplayName("TC-ACC-13b Token mới tạo có hạn đúng 30 phút")
    void tcAcc13b_ttl30Minutes() throws Exception {
        long before = System.currentTimeMillis();
        String t = XToken.create(admin);
        String payload = new String(Base64.getUrlDecoder().decode(t.substring(0, t.indexOf('.'))), StandardCharsets.UTF_8);
        long expires = Long.parseLong(payload.split(":")[1]);
        assertTrue(expires - before >= 30 * 60_000L && expires - before <= 30 * 60_000L + 1_000);
        assertEquals(30, XToken.TTL_MINUTES);
    }

    @Test
    @DisplayName("TC-ACC-14 (đơn vị) Đổi mật khẩu → chữ ký cũ không còn khớp")
    void tcAcc14_signatureBoundToPassword() {
        String t = XToken.create(admin);
        admin.setPassword(XAuth.hash("mat-khau-moi"));
        assertFalse(XToken.matches(t, admin));
    }

    @Test
    @DisplayName("TC-ACC-12 (đơn vị) Token của user này không dùng được cho user khác")
    void tcAcc12_tokenOfAnotherUser() {
        assertFalse(XToken.matches(XToken.create(admin), Data.staff()));
    }

    @ParameterizedTest(name = "TC-ACC-12 (đơn vị) Token sai định dạng [{0}] → null")
    @NullAndEmptySource
    @ValueSource(strings = { "abc", ".abc", "@@@.x", "MTp4eXo.abc" })
    void tcAcc12_malformed(String token) {
        assertNull(XToken.userIdOf(token));
    }

    @Test
    @DisplayName("XAuth.hash: SHA-256 hex của 123456 khớp dữ liệu mẫu, so sánh không phân biệt hoa thường")
    void hash() {
        assertEquals("8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92", XAuth.hash("123456"));
        assertTrue(XAuth.matches("123456", XAuth.hash("123456").toUpperCase()));
        assertFalse(XAuth.matches(null, XAuth.hash("123456")));
        assertFalse(XAuth.matches("123456", null));
    }
}
