package whm.service;

import whm.entity.User;
import java.util.List;
import java.util.Set;

public interface UserService {
    List<User> findAll();

    User findById(Integer id);

    User findByUsername(String username);

    /** @throws IllegalStateException when username already exists */
    void save(User u, String rawPassword);

    void deactivate(Integer id);

    void activate(Integer id);

    /**
     * Xóa vĩnh viễn nhân viên. Chỉ xóa được người chưa tạo / duyệt phiếu nào
     * (để giữ lịch sử nhập – xuất); người đã có phiếu thì chỉ vô hiệu hóa.
     * @throws IllegalStateException khi không được phép xóa (kèm lý do)
     */
    void delete(Integer id, Integer currentUserId);

    /** Id các nhân viên có thể xóa (chưa có phiếu nào). */
    Set<Integer> findDeletableIds();
}
