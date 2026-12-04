# 02 – Viết Page Object & Test Script bằng AI: prompt + code AI vs code cuối

## 1. Yêu cầu giao cho AI và ngữ cảnh AI dùng

- Yêu cầu: *"làm tiếp asm hết yêu cầu và nhớ chụp minh chứng"* (Y3–Y6 của `Assignment.pdf`).
- Ngữ cảnh AI tự đọc trước khi viết code: `Assignment.pdf`; `TestCase_Final.json` (122 test case Y2);
  mã nguồn `whm.servlet`, `whm.service`, `whm.dao`, `whm.util`, các JSP (để lấy locator); project Lab 08
  `selenium-testng` của nhóm (DriverFactory, BaseTest, ExtentReportListener, cấu hình surefire 3.5.6).

## 2. Prompt mẫu tương đương (để tái lập bằng Cursor / ChatGPT / Copilot)

```text
[P-Y3] Tôi có dự án Jakarta Servlet + Hibernate (đính kèm src/main/java). Viết test JUnit 5 + Mockito cho các phương
thức doGet/doPost của servlet theo bộ test case (đính kèm TestCase_Final.json). Yêu cầu:
- Không sửa kiến trúc dự án. Service/DAO được tạo bằng `new` trong field final.
- Giả lập HttpServletRequest/Response/Session có trạng thái để kiểm tra redirect, forward, flash message, cookie.
- Mỗi test có @DisplayName bắt đầu bằng mã test case (TC-AUTH-01 ...). Test case "(đề xuất)" phải viết theo kết quả
  mong đợi đúng và gắn @Tag("defect").
- Thêm test tích hợp với SQL Server thật cho các test case phụ thuộc dữ liệu (tìm kiếm, phân trang, báo cáo, đồng thời).

[P-Y4] Viết Selenium WebDriver 4 + TestNG theo Page Object cho ứng dụng (đính kèm các JSP): đăng nhập, "đăng ký"
(= Quản lý thêm nhân viên rồi đăng nhập bằng tài khoản mới), CRUD trang Sản phẩm và Danh mục. Có nhóm smoke/regression,
chụp ảnh từng bước, Extent Report nhúng ảnh, chờ tường minh (không Thread.sleep), dữ liệu test không trùng giữa các lần chạy.
```

## 3. Code AI viết lần đầu vs code cuối (thay đổi sau khi chạy thật)

| # | File | Code AI viết lần đầu | Vấn đề khi chạy | Code cuối |
|---|---|---|---|---|
| 1 | `ui/pages/ProductsPage.java` | `td.get(1).getText()` lấy tên SP | Ô tên có biểu tượng Material Symbols → đọc ra `"inventory_2\nBàn phím…"` (log `03_Debug/logs/loi4…`) | đọc riêng `span.font-medium` trong ô (hàm `nameIn`) |
| 2 | `ui/pages/BasePage.java` | `wait.until(ExpectedConditions.stalenessOf(html))` | chromedriver ném `Node with given id does not belong to the document` khi trang đang chuyển (loi5) | điều kiện `replaced()` coi lỗi đó là "trang cũ đã bị thay" |
| 3 | `ui/support/DriverFactory.java` | headless luôn thêm `--no-sandbox --disable-dev-shm-usage` | trên macOS mọi test timeout "Timed out receiving message from renderer" (loi3) | 2 cờ này chỉ thêm khi chạy Linux (GitHub Actions) |
| 4 | `ui/support/DriverFactory.java` | không xử lý hiệu ứng trang | hàng bảng đang mờ dần (opacity 0) → `getText()` trả rỗng, `edit()` không thấy dòng (loi6) | thêm `--force-prefers-reduced-motion` (ứng dụng tắt hiệu ứng khi "giảm chuyển động") |
| 5 | `ui/support/Evidence.java` | tên ảnh = tên method; ảnh lúc FAIL chụp trong `@AfterMethod` | 2 lớp đều có `create/update/delete` → ảnh ghi đè nhau; ảnh FAIL bị gắn vào hàm cấu hình `closeBrowser` | tên ảnh `Lớp_method_NN.png`; truyền đúng `ITestResult` của test vào `shot()` |
| 6 | `ui/tests/CategoryCrudUiTest.java` | `delete` phụ thuộc `update` | chạy nhóm smoke (không có update) sẽ thiếu phụ thuộc | `dependsOnMethods = {"create","update"}, ignoreMissingDependencies = true`, xóa theo tên đang có |
| 7 | `whm/servlet/AuthServletTest.java` | TC-AUTH-05 có `verify(dao.user, never()).findByUsername("")` | thực tế server vẫn truy vấn CSDL với tên rỗng → test sai giả định | bỏ dòng verify, chỉ kiểm thông báo và không tạo phiên |
| 8 | `whm/it/CategoryDbTest.java` | `assertEquals(5, dao.findAll().size())` | phụ thuộc thứ tự chạy (test 150 ký tự đã thêm 1 danh mục) | so sánh số lượng trước / sau |
| 9 | `whm/it/ReportDbTest.java` | test biên 00:00 đặt tên TC-RPT-07b | không có trong bộ Y2, làm TC-RPT-07 bị tính FAIL oan | tách thành test case mới **TC-RPT-13** (DEF-07) |
| 10 | `pom.xml` | chỉ khai báo `junit-jupiter` | surefire kèm launcher cũ → *OutputDirectoryCreator not available* (loi1) | import `junit-bom`, khai báo `junit-platform-launcher` |
| 11 | `pom.xml` | không ghim byte-buddy | hibernate kéo byte-buddy 1.14.15 → Mockito lỗi *Java 25 (69) is not supported* (loi2) | ghim `byte-buddy 1.17.7` trong `dependencyManagement` |

Chi tiết trước / sau của từng thay đổi: `code_AI_vs_cuoi.md`.

## 4. Phần AI viết được giữ nguyên

`FakeHttp` (request/response/session giả có bộ nhớ), `DaoMocks` (gắn mock DAO bằng reflection), 15 lớp test JUnit,
Page Object `LoginPage / LayoutPage / UsersPage / ProductsPage / CategoriesPage / ReceiptsPage`, `ExtentReportListener`,
`DbSetup`, `scripts/test_summary.py`. Kết quả cuối: JUnit 196 test (188 PASS, 8 FAIL đúng các lỗi DEF), Selenium 26/26 PASS.
