# 05 – Tối ưu & Review: AI review code, đề xuất cải tiến + quyết định

Yêu cầu review gửi AI: *"Review toàn bộ code test (src/test), pom.xml, workflow CI và phần mã nguồn ứng dụng liên quan;
liệt kê đề xuất cải tiến theo mức độ ưu tiên, nêu rủi ro nếu không làm."*
Cột **Quyết định** là quyết định đã áp dụng cho bản nộp; sinh viên kiểm tra lại từng dòng trước khi bảo vệ.

## A. Code kiểm thử

| # | Đề xuất của AI | Quyết định | Lý do |
|---|---|---|---|
| A1 | Dùng CSDL test riêng (`WarehouseManagementBV_Test`) tạo lại từ seed cho test tích hợp và Selenium | **Áp dụng** | Y1 từng bị sai số liệu khi nhiều người dùng chung 1 CSDL; kết quả lặp lại được |
| A2 | Seed xuất từ dữ liệu thật của nhóm, thay email cá nhân bằng `@whm.local` trước khi đưa lên GitHub | **Áp dụng** | test case Y2 bám dữ liệu thật (admin, anhduy, Giày đá banh 50…); không công khai email thành viên |
| A3 | Test lỗi đã biết viết theo kết quả **đúng**, gắn `@Tag("defect")` thay vì `@Disabled` | **Áp dụng** | vẫn chạy và hiện trong report; khi nhóm sửa lỗi test tự chuyển PASS |
| A4 | Thay `Thread.sleep` bằng chờ tường minh (`WebDriverWait`, điều kiện `replaced`) | **Áp dụng** | không có `sleep` trong test Selenium |
| A5 | Dữ liệu Selenium có hậu tố duy nhất (`uniqueSuffix`) và tự dọn (xóa tài khoản / danh mục vừa tạo) | **Áp dụng** | chạy lại nhiều lần không trùng tên |
| A6 | Nhúng ảnh base64 vào Extent Report | **Áp dụng** | file report tải từ Artifacts mở được độc lập |
| A7 | Thêm RetryAnalyzer cho test Selenium (như Lab 06) | **Không áp dụng** | sau khi sửa lỗi 6 không còn test chập chờn; retry dễ che lỗi thật |
| A8 | Chạy Selenium song song (`parallel="classes"`) | **Không áp dụng** | các lớp cùng sửa CSDL test (đếm danh mục, tồn kho) → dễ chập chờn; 26 test chỉ mất ~60 giây |
| A9 | Đo độ phủ bằng JaCoCo | **Để sau** | đề không yêu cầu; cần kiểm tra tương thích JDK 25 |
| A10 | Ma trận Chrome + Firefox trên CI (như Lab 08) | **Để sau** | tiết kiệm phút chạy CI; `DriverFactory` đã hỗ trợ `-Dbrowser=firefox` |

## B. Kiến trúc / cấu hình dự án

| # | Đề xuất của AI | Quyết định | Lý do |
|---|---|---|---|
| B1 | `XConfig` đọc System property → biến môi trường `WHM_*` → `app.properties` | **Áp dụng** | CI và bộ test trỏ được sang CSDL test mà không commit mật khẩu; sửa 1 hàm, không đổi hành vi cũ |
| B2 | Ghim `byte-buddy 1.17.7` | **Áp dụng** | bắt buộc để Mockito chạy trên JDK 25 (lỗi 2) |
| B3 | Thêm constructor nhận DAO/service cho servlet và service (dependency injection) để bỏ reflection trong `DaoMocks` | **Để sau** | đụng toàn bộ 11 servlet + 7 service của nhóm; test hiện tại không cần sửa mã ứng dụng |
| B4 | Không mang lịch sử commit cũ lên repo ASM | **Áp dụng** | lịch sử cũ chứa mật khẩu SQL Server trong `persistence.xml` |
| B5 | Thêm Maven Wrapper (`mvnw`) | **Áp dụng** | máy Windows của nhóm và GitHub Actions dùng cùng Maven 3.10.0 |

## C. Lỗi ứng dụng phát hiện khi test (đề xuất sửa cho nhóm phát triển)

| Lỗi | Đề xuất sửa | Quyết định |
|---|---|---|
| DEF-01 | Kiểm tra độ dài tên ≤ 150 trước khi lưu; chỉ bắt lỗi khóa ngoại ở nhánh `delete` | Ghi nhận, chuyển nhóm sửa |
| DEF-02 / DEF-03 | Kiểm tra `minStock ≥ 0`, `maxStock ≥ 0`, `min ≤ max` trong `ProductServlet` | Ghi nhận, chuyển nhóm sửa |
| DEF-04 | Báo lỗi khi `from > to` trong `ReportServlet` | Ghi nhận, chuyển nhóm sửa |
| DEF-05 | Kiểm tra định dạng và trùng email trong `UserServiceImpl.save` | Ghi nhận, chuyển nhóm sửa |
| DEF-06 | Kiểm tra tồn + duyệt trong 1 giao dịch có khóa (`UPDLOCK`) | Ghi nhận – mức Cao (tồn kho âm) |
| DEF-07 | Đổi `BETWEEN` thành `>= :from AND < :to` | Ghi nhận, chuyển nhóm sửa |

Không sửa các lỗi này trong ASM vì phạm vi môn là kiểm thử; test `defect` sẽ tự chuyển PASS khi nhóm sửa.
