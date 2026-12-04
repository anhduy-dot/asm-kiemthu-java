package whm.service;

import whm.entity.User;

public interface AuthService {
    /**
     * @return user when credentials are valid and account active, otherwise null
     */
    User login(String username, String password);

    boolean changePassword(Integer userId, String oldPassword, String newPassword);

    User findByEmail(String email);

    /**
     * @return user ứng với link đặt lại mật khẩu khi token hợp lệ, còn hạn, chưa dùng
     *         và tài khoản đang hoạt động; ngược lại null
     */
    User findByResetToken(String token);

    /**
     * Đặt mật khẩu mới qua link "quên mật khẩu".
     * @throws IllegalStateException khi token không hợp lệ hoặc mật khẩu mới không đạt yêu cầu
     */
    void resetPassword(String token, String newPassword);
}
