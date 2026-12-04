package whm.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import whm.entity.User;
import whm.support.DaoMocks;
import whm.support.Data;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Y3 – UserServiceImpl.delete (bảng quyết định). Test case: TC-USR-14 */
@DisplayName("UserServiceImpl – quy tắc xóa nhân viên")
class UserServiceTest {
    private final DaoMocks dao = new DaoMocks();
    private final UserServiceImpl service = dao.wire(new UserServiceImpl());

    @Test
    @DisplayName("TC-USR-14 Xóa Quản lý đang hoạt động cuối cùng → ném lỗi")
    void tcUsr14_lastActiveAdmin() {
        User otherAdmin = Data.user(7, "quanly2", 1, "123456");
        when(dao.user.findById(7)).thenReturn(otherAdmin);
        when(dao.user.countActiveAdmins()).thenReturn(1L);

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> service.delete(7, 99));

        assertEquals("Phải còn ít nhất một tài khoản Quản lý đang hoạt động", e.getMessage());
        verify(dao.user, never()).deleteById(any());
    }

    @Test
    @DisplayName("TC-USR-14b Còn Quản lý khác đang hoạt động → xóa được Quản lý chưa có phiếu")
    void tcUsr14b_otherAdminRemains() {
        when(dao.user.findById(7)).thenReturn(Data.user(7, "quanly2", 1, "123456"));
        when(dao.user.countActiveAdmins()).thenReturn(2L);
        service.delete(7, 1);
        verify(dao.user).deleteById(7);
    }

    @Test
    @DisplayName("TC-USR-14c Quản lý đã bị khóa thì không tính là Quản lý hoạt động cuối cùng")
    void tcUsr14c_inactiveAdmin() {
        User locked = Data.user(7, "quanly2", 1, "123456");
        locked.setIsActive(false);
        when(dao.user.findById(7)).thenReturn(locked);
        when(dao.user.countActiveAdmins()).thenReturn(1L);
        service.delete(7, 1);
        verify(dao.user).deleteById(7);
    }

    @Test
    @DisplayName("Xóa nhân viên không tồn tại")
    void deleteUnknown() {
        assertEquals("Nhân viên không tồn tại", assertThrows(IllegalStateException.class, () -> service.delete(404, 1)).getMessage());
    }
}
