package whm.service;

import whm.dao.UserDAO;
import whm.dao.UserDAOImpl;
import whm.entity.User;
import whm.util.XAuth;
import whm.util.XStr;
import whm.util.XToken;

public class AuthServiceImpl implements AuthService {
    private final UserDAO userDAO = new UserDAOImpl();

    @Override
    public User login(String username, String password) {
        if (username == null || password == null)
            return null;
        User u = userDAO.findByUsername(username.trim());
        if (u == null || Boolean.FALSE.equals(u.getIsActive()))
            return null;
        return XAuth.matches(password, u.getPassword()) ? u : null;
    }

    @Override
    public boolean changePassword(Integer userId, String oldPassword, String newPassword) {
        User u = userDAO.findById(userId);
        if (u == null || !XAuth.matches(oldPassword, u.getPassword()))
            return false;
        u.setPassword(XAuth.hash(newPassword));
        userDAO.update(u);
        return true;
    }

    @Override
    public User findByEmail(String email) {
        return XStr.isBlank(email) ? null : userDAO.findByEmail(email.trim());
    }

    @Override
    public User findByResetToken(String token) {
        Integer userId = XToken.userIdOf(token);
        if (userId == null)
            return null;
        User u = userDAO.findById(userId);
        if (u == null || Boolean.FALSE.equals(u.getIsActive()) || !XToken.matches(token, u))
            return null;
        return u;
    }

    @Override
    public void resetPassword(String token, String newPassword) {
        User u = findByResetToken(token);
        if (u == null)
            throw new IllegalStateException("Link đặt lại mật khẩu không hợp lệ hoặc đã hết hạn");
        if (newPassword == null || newPassword.length() < 6)
            throw new IllegalStateException("Mật khẩu mới phải từ 6 ký tự");
        if (XAuth.matches(newPassword, u.getPassword()))
            throw new IllegalStateException("Mật khẩu mới phải khác mật khẩu cũ");
        u.setPassword(XAuth.hash(newPassword));
        userDAO.update(u);
    }
}
