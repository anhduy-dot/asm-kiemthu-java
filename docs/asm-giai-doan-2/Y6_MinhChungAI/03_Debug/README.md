# 03 – Xử lý lỗi & Debug: log lỗi + cách AI hỗ trợ

Cách làm: mỗi lần chạy test lỗi, toàn bộ stack trace (console Maven, file `.dump` / `.txt` của surefire, log TestNG)
được đưa cho AI. AI tìm dòng *Caused by* sâu nhất, đối chiếu phiên bản thư viện / môi trường, đề xuất cách sửa;
sau khi sửa thì chạy lại để xác nhận. Log gốc nằm trong `logs/`.

## Lỗi 1 – JUnit không chạy được test nào
- **Log** (`logs/loi1_junit_platform_launcher.dump`):
  `TestEngine with ID 'junit-jupiter' failed to discover tests` →
  `Caused by: OutputDirectoryCreator not available; probably due to unaligned versions of the junit-platform-engine and junit-platform-launcher jars`
- **AI phân tích:** surefire 3.5.6 tự kèm `junit-platform-launcher` bản cũ, còn `junit-jupiter 5.14.1` cần engine/launcher 1.14.1 → lệch phiên bản.
- **Sửa:** import `junit-bom` trong `dependencyManagement`, khai báo `junit-platform-launcher` (scope test) cùng BOM.
- **Kết quả:** `Tests run: 33, Failures: 0` (2 lớp test đầu tiên).

## Lỗi 2 – Mockito không mock được `UserDAOImpl` (22 test AuthFilter lỗi)
- **Log** (`logs/loi2_bytebuddy_java25.txt`):
  `Mockito Could not modify all classes [class java.lang.Object, class whm.dao.CrudDAO, class whm.dao.UserDAOImpl]` →
  `Caused by: IllegalArgumentException: Java 25 (69) is not supported by the current version of Byte Buddy which officially supports Java 22 (66)`
- **AI phân tích:** classpath có `byte-buddy-1.14.15.jar` – Maven chọn bản của `hibernate-core 6.5.2` (khai báo trước, "nearest wins"),
  không phải bản 1.17.x Mockito 5.23 cần. Máy chạy JDK 25 nên Byte Buddy 1.14 không đọc được class file.
- **Sửa:** ghim `net.bytebuddy:byte-buddy:1.17.7` trong `dependencyManagement` (tương thích ngược với Hibernate);
  nạp Mockito làm `-javaagent` trong `argLine` để JDK 21+ không cảnh báo tự attach agent.
- **Kết quả:** 33/33 PASS; ứng dụng vẫn chạy bình thường trên Tomcat (26 test Selenium PASS với WAR mới).

## Lỗi 3 – Selenium headless: mọi test timeout ở bước mở trang
- **Log** (`logs/loi3_selenium_headless_macos.log`):
  `org.openqa.selenium.TimeoutException: timeout: Timed out receiving message from renderer: 29.980` ở `LoginPage.open()`,
  `Tests run: 28, Failures: 8, Skipped: 20`.
- **AI phân tích:** kiểm tra lần lượt: `curl /login` trả 200 trong 0,004 s → máy chủ không chậm; chạy lại 1 test có giao diện → PASS
  → lỗi nằm ở tùy chọn headless. `--no-sandbox --disable-dev-shm-usage` là cờ dành cho container Linux; trên macOS làm renderer treo.
- **Sửa:** chỉ thêm 2 cờ khi `os.name` là Linux (runner GitHub Actions).
- **Kết quả:** chạy lại headless → `Tests run: 24, Failures: 1` (còn lỗi 4).

## Lỗi 4 – Tên sản phẩm đọc ra có chữ "inventory_2"
- **Log** (`logs/loi4_locator_ten_san_pham.log`):
  `AssertionError: Lists differ at element [0]: Bàn phím Selenium xcdhf != inventory_2 \n Bàn phím Selenium xcdhf`
- **AI phân tích:** đối chiếu `sanpham.jsp`: sản phẩm không có ảnh thì ô tên hiển thị `<span class="material-symbols-outlined">inventory_2</span>`
  (font biểu tượng – chữ "inventory_2" chính là tên icon) đứng trước `<span class="font-medium">tên</span>`.
- **Sửa:** chỉ đọc `span.font-medium` trong ô tên.

## Lỗi 5 – "Node with given id does not belong to the document"
- **Log** (`logs/loi5_stale_node_chromedriver.log`): `WebDriverException: unknown error: unhandled inspector error: {"code":-32000,...}`
  tại `BasePage.submitAndWait` ← `ProductsPage.search` ← `ProductCrudUiTest.update`.
- **AI phân tích:** `ExpectedConditions.stalenessOf` chỉ bắt `StaleElementReferenceException`; khi trang đang chuyển, chromedriver có lúc
  trả lỗi inspector này thay vì "stale" → điều kiện chờ ném lỗi thay vì trả `true`.
- **Sửa:** viết điều kiện `replaced()` coi lỗi này là trang cũ đã bị thay.

## Lỗi 6 – `edit()` không tìm thấy dòng sản phẩm vừa tìm kiếm
- **Log** (`logs/loi6_getText_rong_do_hieu_ung.log`): `java.util.NoSuchElementException: No value present at ProductsPage.edit(ProductsPage.java:78)`,
  lặp lại 2/2 lần chạy. Ảnh lúc FAIL cho thấy bảng đang **mờ** (hiệu ứng tải trang).
- **AI phân tích:** `ui-effects.css` cho hàng bảng `animation: ui-fade-up … backwards` (bắt đầu opacity 0). Selenium `getText()` chỉ trả chữ
  đang hiển thị → trả rỗng khi hàng còn mờ. CSS của ứng dụng có `@media (prefers-reduced-motion: reduce)` tắt toàn bộ hiệu ứng.
- **Sửa:** mở Chrome với `--force-prefers-reduced-motion` (Firefox: `ui.prefersReducedMotion=1`) – không sửa ứng dụng, ảnh minh chứng cũng rõ nét hơn.
- **Kết quả:** chạy lại 2 lần liên tiếp → `Tests run: 24, Failures: 0`; sau khi thêm `RoleUiTest` → 26/26.

## Lỗi 7 – GitHub Actions lần chạy #1 đỏ ở bước ghi Job Summary
- **Log** (`logs/loi7_github_actions_yaml_comment.log`, ảnh `Y5_GitHubActions/anh/Y5-14_run1_log_loi.png`):
  `line 1: unexpected EOF while looking for matching '"'` → `Error: Process completed with exit code 2.`; job 2 bị bỏ qua vì `needs: junit`.
- **AI phân tích:** dòng lệnh hiện trong log bị cắt ngay trước `#${{ github.run_number }}`. Lệnh được viết dạng `run:` một dòng
  (plain scalar), mà trong YAML chuỗi `" #"` là bắt đầu chú thích → phần sau bị bỏ, dấu `"` mở không có dấu đóng.
  File vẫn là YAML hợp lệ nên kiểm tra cú pháp trên máy không phát hiện.
- **Sửa:** chuyển các lệnh có `#` sang khối `run: |` (commit ade7768, sửa trên web vì token không có quyền `workflow`).
- **Kết quả:** lần chạy #3 xanh: JUnit 160/160, CSDL 28 đạt + 8 DEF (cảnh báo), Selenium 26/26. Chi tiết: `04_GitHubActions/thay-doi-sau-khi-chay.md`.

## Lỗi 8 – GitHub Actions lần chạy #7: TC-AUTH-01 FAIL dù code test không đổi
- **Log** (`logs/loi8_github_actions_tomcat_redeploy.log`, ảnh `logs/loi8_anh_FAIL_404.png`):
  `TimeoutException: waiting for visibility of element found by By.cssSelector: header a[href$='/account'] b` tại
  `LoginUiTest.loginAdminSuccess:25`; URL lúc FAIL là `/dashboard`. Selenium 25/26 – các lần #3 → #6 cùng code đều 26/26.
- **Cách tìm nguyên nhân:** không đoán "test chập chờn" mà đặt các mốc thời gian của 3 nguồn cạnh nhau:
  log Maven (`Building war … target/QuanLy_Kho-1.0.war` lúc 02:22:42), log test (đăng nhập lúc 02:22:46) và
  `tomcat.log` trong artifact (02:22:49 ứng dụng bị dừng, `Deploying web application archive` lại, Hibernate khởi tạo lần 2).
  Ảnh lúc FAIL là trang `HTTP Status 404 – Not Found` của Tomcat.
- **Nguyên nhân:** bước Selenium chạy `mvn verify` nên chạy lại phase `package` và ghi đè WAR trong `target/` – đúng file đang
  mount vào `webapps` của container Tomcat. Tomcat bật `autoDeploy` nên thấy file đổi và deploy lại ứng dụng ~7 s sau,
  đúng lúc test đang mở `/dashboard`. Lỗi có sẵn từ đầu; các lần trước test đăng nhập đầu tiên chạy sau khi deploy lại xong
  nên không lộ. Trên máy không gặp vì `scripts/tomcat-local.sh` **chép** WAR vào Tomcat.
- **Sửa:** workflow chép WAR sang `$RUNNER_TEMP` rồi mount bản sao (commit 02f468b). Không tăng thời gian chờ, không thêm retry
  vì đó chỉ che lỗi.
- **Kết quả:** lần chạy #8 xanh, Selenium 26/26; `tomcat.log` chỉ còn 1 lần deploy (chi tiết: `04_GitHubActions/thay-doi-sau-khi-chay.md`).

## Lỗi của ỨNG DỤNG tìm ra nhờ test (không sửa test – ghi nhận thành DEF)
| Mã | Test | Kết quả thực tế | AI phân tích nguyên nhân |
|---|---|---|---|
| DEF-06 (RISK-01) | TC-ISS-14 `IssueConcurrencyDbTest` | vòng 2: tồn 199, 2 phiếu × 100 cùng được duyệt → **tồn −1** | `IssueServiceImpl.approve()` đọc tồn (`reportDAO.stock()`) và cập nhật phiếu ở 2 EntityManager / giao dịch khác nhau, không khóa → race condition. Đề xuất: kiểm tra + cập nhật trong 1 giao dịch với `UPDLOCK` hoặc cột tồn có ràng buộc `CHECK (stock >= 0)`. |
| DEF-07 | TC-RPT-13 `ReportDbTest` | phiếu duyệt lúc 25/11 00:00:00 vẫn tính vào kỳ kết thúc 24/11 (nhập 400, mong đợi 0) | `ReportServlet` cộng 1 ngày vào "đến ngày" rồi `ReportDAOImpl` dùng `BETWEEN :f AND :t` (bao gồm cả 2 đầu) → mốc 00:00 ngày hôm sau bị tính. Đề xuất: `approvalDate >= :f AND approvalDate < :t`. |
| DEF-01 | TC-CAT-11b | thêm tên 151 ký tự báo "Không thể xóa: danh mục đang được sử dụng bởi sản phẩm" | `catch (RuntimeException)` trong `CategoryServlet.doPost` bao cả nhánh lưu → mọi lỗi CSDL khi lưu đều thành thông báo xóa. |
