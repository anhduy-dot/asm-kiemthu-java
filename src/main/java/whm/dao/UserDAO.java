package whm.dao;

import whm.entity.User;
import java.util.List;
import java.util.Set;

public interface UserDAO {
    List<User> findAll();
    User findById(Integer id);
    User findByUsername(String username);
    User findByEmail(String email);
    User create(User u);
    User update(User u);
    void deleteById(Integer id);

    /** Số phiếu nhập + phiếu xuất mà nhân viên đã tạo hoặc đã duyệt. */
    long countDocuments(Integer userId);

    /** Id các nhân viên chưa tạo / duyệt phiếu nào → xóa được mà không mất lịch sử. */
    Set<Integer> findIdsWithoutDocuments();

    /** Số tài khoản Quản lý đang hoạt động. */
    long countActiveAdmins();
}
