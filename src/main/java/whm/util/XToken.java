package whm.util;

import whm.entity.User;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Token cho link "đặt lại mật khẩu" — không cần thêm bảng trong DB.
 *
 * Token = base64(userId:hạnDùng) + "." + HMAC-SHA256(khóa bí mật, userId:hạnDùng:hashMậtKhẩuHiệnTại)
 * - Hết hạn sau {@link #TTL_MINUTES} phút.
 * - Chỉ dùng được 1 lần: sau khi đổi mật khẩu, hash mật khẩu thay đổi nên chữ ký cũ không còn khớp.
 * - Không giả mạo được nếu không biết khóa bí mật (app.secret trong app.properties).
 */
public final class XToken {
    public static final int TTL_MINUTES = 30;
    private static final byte[] SECRET = loadSecret();
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();

    private XToken() {
    }

    private static byte[] loadSecret() {
        String s = XConfig.get("app.secret");
        if (s != null)
            return s.getBytes(StandardCharsets.UTF_8);
        byte[] random = new byte[32]; // chưa cấu hình → khóa tạm, mất khi restart server
        new SecureRandom().nextBytes(random);
        return random;
    }

    public static String create(User u) {
        long expires = System.currentTimeMillis() + TTL_MINUTES * 60_000L;
        String payload = u.getUserId() + ":" + expires;
        return B64.encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + "." + sign(payload, u);
    }

    /** @return userId ghi trong token nếu đúng định dạng và còn hạn, ngược lại null (chưa kiểm tra chữ ký) */
    public static Integer userIdOf(String token) {
        String[] payload = payload(token);
        if (payload == null)
            return null;
        try {
            long expires = Long.parseLong(payload[1]);
            return System.currentTimeMillis() > expires ? null : Integer.valueOf(payload[0]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Kiểm tra chữ ký của token với trạng thái hiện tại của user. */
    public static boolean matches(String token, User u) {
        if (u == null || !u.getUserId().equals(userIdOf(token)))
            return false;
        String raw = new String(B64D.decode(token.substring(0, token.indexOf('.'))), StandardCharsets.UTF_8);
        byte[] expected = sign(raw, u).getBytes(StandardCharsets.US_ASCII);
        byte[] actual = token.substring(token.indexOf('.') + 1).getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, actual);
    }

    private static String[] payload(String token) {
        if (XStr.isBlank(token) || token.indexOf('.') <= 0)
            return null;
        try {
            String raw = new String(B64D.decode(token.substring(0, token.indexOf('.'))), StandardCharsets.UTF_8);
            String[] parts = raw.split(":");
            return parts.length == 2 ? parts : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String sign(String payload, User u) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET, "HmacSHA256"));
            byte[] sig = mac.doFinal((payload + ":" + u.getPassword()).getBytes(StandardCharsets.UTF_8));
            return B64.encodeToString(sig);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
