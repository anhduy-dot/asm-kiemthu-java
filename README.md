# QuanLy_Kho — Hệ thống quản lý kho · ASM SOF3091 Kiểm thử nâng cao cùng AI (Java)

[![CI - Kiem thu tu dong](https://github.com/anhduy-dot/asm-kiemthu-java/actions/workflows/ci.yml/badge.svg)](https://github.com/anhduy-dot/asm-kiemthu-java/actions/workflows/ci.yml)

Dự án môn *Phát triển web nâng cao cùng AI* (Jakarta Servlet/JSP + Hibernate + SQL Server) được dùng làm đối tượng
kiểm thử cho Assignment SOF3091: **JUnit 5 + Mockito** (Y3), **Selenium WebDriver + TestNG + Extent Report** (Y4),
**GitHub Actions** (Y5). Mã nguồn ứng dụng gốc: nhóm 3 (`LuongCongTruong2k7/DuAn1Java`).

## Kiểm thử tự động (ASM giai đoạn 2)

| Lệnh | Chạy gì | Cần |
|---|---|---|
| `./mvnw test` | 160 test JUnit mức controller / service / util (Mockito giả lập tầng DAO) | JDK 21+ |
| `./mvnw test -Djunit.groups=smoke` | nhóm smoke của JUnit | JDK 21+ |
| `./mvnw test -Djunit.groups=db -Djunit.excludedGroups=defect` | 28 test tích hợp trên SQL Server thật (CSDL `WarehouseManagementBV_Test` tạo lại từ seed) | SQL Server |
| `./mvnw test -Djunit.groups=defect -Djunit.excludedGroups=` | 8 test ghi nhận lỗi đã biết DEF-01…07 (**cố ý FAIL** cho tới khi sửa lỗi) | SQL Server |
| `./mvnw test -Djunit.excludedGroups=` | toàn bộ 196 test JUnit | SQL Server |
| `scripts/tomcat-local.sh start` | tạo CSDL test, build WAR, chạy Tomcat 10.1 cổng 8081 | Tomcat 10.1 |
| `./mvnw verify -Pui` | Selenium regression (26 test): đăng nhập, đăng ký, CRUD sản phẩm, CRUD danh mục, giao diện theo vai trò | ứng dụng đang chạy, Chrome |
| `./mvnw verify -Pui -Dui.suite=src/test/resources/suites/ui-smoke.xml` | Selenium nhóm smoke | như trên |
| `python3 scripts/test_summary.py` | gộp kết quả theo mã test case Y2 → `target/reports/test-summary.html` | Python 3 |

### Chạy bằng VS Code

Cần **Extension Pack for Java** (VS Code sẽ gợi ý cài khi mở dự án) và JDK 21+.

1. *File → Open Folder…* → chọn thư mục `asm-kiemthu` (thư mục có `pom.xml`), đợi Java tải xong dự án (thanh trạng thái hết "Importing…").
2. **Chạy test JUnit:** mở khung *Testing* (biểu tượng bình thí nghiệm) → ▶ cạnh `whm` hoặc cạnh từng lớp / từng test;
   hoặc mở file test, bấm ▶ ở lề trái cạnh `@Test`. Cấu hình mặc định chạy 160 test không cần CSDL; chọn cấu hình khác
   (28 test CSDL, 8 test lỗi đã biết, Selenium) bằng chuột phải nút ▶ → *Run Test with Configuration* (định nghĩa trong `.vscode/settings.json`).
3. **Chạy theo kịch bản demo:** *Terminal → Run Task…* (hoặc Cmd/Ctrl+Shift+P → "Tasks: Run Task") → chọn task 1–10
   (`.vscode/tasks.json`): JUnit 160 test, 1 lớp test, 28 test CSDL, 8 test lỗi đã biết, bật Tomcat, Selenium smoke / 26 test,
   mở Extent Report, báo cáo theo mã test case, tắt Tomcat. Task 5 và 10 (Tomcat) chỉ chạy trên macOS / Linux.
4. Test Selenium cần ứng dụng đang chạy ở `http://localhost:8081/QuanLy_Kho` (task 5). Chạy qua task 6 / 7 mới có Extent Report;
   chạy lẻ một lớp test Selenium bằng ▶ thì Chrome vẫn mở và test vẫn chạy nhưng không ghi Extent Report.

Tùy chọn Selenium: `-Dbase.url=http://localhost:8080/QuanLy_Kho`, `-Dbrowser=chrome|firefox|edge`, `-Dheadless=true`.
Report: `target/extent-report/ExtentReport.html` (ảnh từng bước nhúng sẵn), `target/testng-reports/index.html`,
`target/ui-evidence/*.png`.

Cấu hình kết nối đọc theo thứ tự: `-Ddb.url=…` → biến môi trường `WHM_DB_URL` → `app.properties`
(tương tự `db.user`, `db.password`, `app.secret`) — nhờ vậy CI và bộ test dùng CSDL test mà không cần commit mật khẩu.

```
src/test/java/whm/servlet, filter, service, util, ws   JUnit 5 + Mockito (FakeHttp: request/response giả, DaoMocks: DAO giả)
src/test/java/whm/it                                   JUnit tích hợp CSDL (tag "db")
src/test/java/whm/support                              FakeHttp, DaoMocks, Data, DbSetup (tạo CSDL test từ seed)
src/test/java/ui/pages                                 Page Object: LoginPage, LayoutPage, UsersPage, ProductsPage, CategoriesPage, ReceiptsPage
src/test/java/ui/tests                                 Selenium + TestNG: LoginUiTest, RegisterUiTest, ProductCrudUiTest, CategoryCrudUiTest, RoleUiTest
src/test/resources/db                                  schema.sql + data.sql (seed khớp dữ liệu test case Y2)
src/test/resources/suites                              ui-regression.xml, ui-smoke.xml (TestNG)
.github/workflows/ci.yml                               CI: push / PR → JUnit → CSDL + Selenium; chạy tay chọn smoke / all
docs/asm-giai-doan-2                                   giải thích workflow, nhật ký dùng AI (Y6)
```

Ứng dụng **không có trang tự đăng ký**: kịch bản "đăng ký" của Y4 là Quản lý tạo tài khoản ở trang Nhân viên → tài khoản
mới đăng nhập được với quyền Nhân viên kho (đã thống nhất trong Test Plan Y2).

---

Java 21 · Jakarta Servlet 6 / JSP + JSTL · Hibernate 6.5 (JPA) · SQL Server · Maven (WAR)

## Chạy dự án

1. **Tạo database**: chạy toàn bộ file `src/main/resources/META-INF/WarehouseManagement.sql`
   trong SSMS (đã gồm schema + dữ liệu mẫu).
2. **Cấu hình máy của bạn**: copy `src/main/resources/app.example.properties` thành
   `app.properties` (cùng thư mục) rồi điền mật khẩu SQL Server (`db.password`), và tài khoản
   Gmail + App Password nếu muốn gửi mail quên mật khẩu. File `app.properties` **không commit**
   (đã có trong `.gitignore`) — mỗi máy một file, không để mật khẩu trong code.
3. **Build**: `mvn clean package` → file `target/QuanLy_Kho-1.0.war`.
4. **Deploy**: Tomcat **10.1+** (bắt buộc, vì dùng Jakarta EE 10). Trong Eclipse:
   Run As → Run on Server.

## Tài khoản mẫu

| Tài khoản  | Mật khẩu | Vai trò    |
|------------|----------|-----------|
| `admin`    | `123456` | Quản lý       |
| `nhanvien` | `123456` | Nhân viên kho |

Mật khẩu lưu dạng SHA-256. Chỉ **Quản lý** vào được mục **Nhân viên**.

## Chức năng

- Đăng nhập / đăng xuất, ghi nhớ tên đăng nhập, đổi mật khẩu
- Quên mật khẩu: gửi link đặt lại mật khẩu qua email (hiệu lực 30 phút, dùng 1 lần).
  Máy chưa cấu hình mail thì link được in ra console Tomcat để chạy thử.
- Giao diện Tailwind + font phục vụ từ `src/main/webapp/assets` → chạy được khi không có Internet
- CRUD danh mục, sản phẩm (ngừng kinh doanh thay vì xóa để giữ lịch sử)
- Phiếu **nhập kho** / **xuất kho**: tạo phiếu → thêm dòng sản phẩm → duyệt.
  Chỉ phiếu đã duyệt mới tính vào tồn kho; duyệt phiếu xuất có kiểm tra đủ tồn.
- Báo cáo tồn kho (cảnh báo dưới min / vượt max) và nhập–xuất theo khoảng ngày
- Quản lý nhân viên + phân quyền (chỉ Quản lý)

## Cấu trúc

```
whm.entity   – 10 entity JPA khớp schema SQL (bảng [User], khóa kép ReceiptDetail/IssueDetail)
whm.dao      – XJpa (EntityManagerFactory), CrudDAO generic, DAO từng bảng, ReportDAO
whm.service  – business logic (duyệt phiếu, kiểm tra tồn, hash mật khẩu…)
whm.servlet  – AuthServlet, HomeServlet, AccountServlet + adm/* (CRUD, duyệt phiếu, báo cáo)
whm.filter   – AppFilter (UTF-8), AuthFilter (bắt đăng nhập, chặn /admin/users)
whm.util     – XAuth, XParam, XAttr, XPath, XCookie, XStr, XHttp, XMail
WEB-INF/views – JSP + JSTL (không truy cập trực tiếp được, phải qua servlet)
```
