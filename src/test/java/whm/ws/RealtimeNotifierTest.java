package whm.ws;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Y3 – RealtimeNotifier. Test case: TC-RCP-16 (phần server; phần trình duyệt tự cập nhật kiểm bằng tay / Selenium) */
@DisplayName("RealtimeNotifier – thông báo duyệt phiếu realtime")
class RealtimeNotifierTest {

    @Test
    @DisplayName("TC-RCP-16 Phiếu được duyệt khi chưa ai mở trang → ghi nhớ để báo ngay khi nhân viên mở trang")
    void tcRcp16_rememberApprovalWithoutListener() {
        assertFalse(RealtimeNotifier.hasListener("receipt", 424242));
        assertFalse(RealtimeNotifier.isApproved("receipt", 424242));

        RealtimeNotifier.notifyApproved("receipt", 424242, "Quản lý \"kho\"");

        assertTrue(RealtimeNotifier.isApproved("receipt", 424242));
        assertFalse(RealtimeNotifier.isApproved("issue", 424242), "kênh phiếu xuất cùng số không bị ảnh hưởng");
    }

    @Test
    @DisplayName("Các thông báo broadcast không lỗi khi không có ai kết nối")
    void broadcastWithoutListeners() {
        assertDoesNotThrow(() -> {
            RealtimeNotifier.notifyOrderCreated("issue", 1);
            RealtimeNotifier.notifyDetailChanged("issue", 1, null);
            RealtimeNotifier.notifyUsersChanged("admin");
            RealtimeNotifier.notifyCatalogChanged("admin");
        });
    }
}
