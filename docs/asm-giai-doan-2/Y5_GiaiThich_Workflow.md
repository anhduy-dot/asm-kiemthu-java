# Y5 – Giải thích workflow GitHub Actions (`.github/workflows/ci.yml`)

> Bản nháp do AI sinh từ prompt ở mục 4, nhóm chạy thử và chỉnh lại (mục 5). File YAML cuối cùng nằm trong repo.

## 1. Khi nào workflow chạy

| Sự kiện | Nhóm test | Mục đích |
|---|---|---|
| `push` lên `main` | `all` | mỗi lần đưa code lên đều chạy lại toàn bộ test |
| `pull_request` vào `main` | `all` | chặn PR làm hỏng chức năng trước khi merge |
| `workflow_dispatch` (nút **Run workflow**) | chọn `smoke` hoặc `all` | chạy nhanh nhóm smoke khi cần kiểm tra gấp |

`concurrency` hủy lần chạy cũ khi có push mới lên cùng nhánh. Biến `GROUP` = `inputs.group` khi chạy tay, ngược lại `all`.

## 2. Hai job nối tiếp

```
junit  ──(pass)──▶  db-selenium
```

**Job 1 – `junit`** (không cần CSDL, ~1 phút)
1. `actions/checkout`, `actions/setup-java` (Temurin 21, cache `~/.m2`).
2. `./mvnw test` – 160 test JUnit 5 + Mockito ở mức controller/service/util. Nhóm smoke: `-Djunit.groups=smoke`.
3. `scripts/test_summary.py --markdown >> $GITHUB_STEP_SUMMARY` – bảng kết quả hiện ngay trên trang lần chạy.
4. `upload-artifact` → artifact **junit-report-<nhóm>** (XML surefire + `test-summary.html`).

**Job 2 – `db-selenium`** (`needs: junit`: JUnit đỏ thì không tốn thời gian dựng CSDL + Tomcat)
1. *Service container* `mcr.microsoft.com/mssql/server:2022-latest`, có `--health-cmd` (sqlcmd `SELECT 1`) nên các bước
   sau chỉ chạy khi SQL Server đã sẵn sàng. Mật khẩu `sa` chỉ dùng cho container tạm của CI.
2. Biến `WHM_DB_URL / WHM_DB_USER / WHM_DB_PASSWORD / WHM_APP_SECRET`: `XConfig` đọc biến môi trường thay cho
   `app.properties` (file này không có trên Git).
3. `DbSetup init` – tạo CSDL `WarehouseManagementBV_Test` từ `schema.sql` + `data.sql` (dữ liệu khớp test case Y2).
4. *(nhóm all)* JUnit tích hợp CSDL `-Djunit.groups=db` (28 test).
5. *(nhóm all)* Test lỗi đã biết `-Djunit.groups=defect -Dmaven.test.failure.ignore=true`: 8 test cố ý FAIL để theo dõi
   DEF-01…07, ghi `::warning` lên trang lần chạy nhưng **không** làm đỏ pipeline.
6. Build WAR, tạo lại CSDL test, chép WAR sang `$RUNNER_TEMP` rồi chạy `tomcat:10.1-jdk21` bằng Docker
   (`--network host`, mount bản sao WAR chỉ đọc), chờ `/QuanLy_Kho/login` trả 200. Phải mount **bản sao**: bước 7 chạy
   `mvn verify` nên đóng gói lại `target/*.war`; mount thẳng file đó thì Tomcat tự deploy lại ứng dụng giữa lúc test chạy
   (lỗi ở lần chạy #7).
7. `./mvnw verify -Pui -Dheadless=true` – Selenium + TestNG qua failsafe với `ui-regression.xml` (26 test) hoặc
   `ui-smoke.xml` (10 test).
8. `if: always()` – tổng hợp kết quả, lưu log Tomcat, upload artifact **selenium-report-<nhóm>**:
   Extent Report (ảnh từng bước nhúng base64), TestNG `index.html` / `emailable-report.html`, ảnh `ui-evidence`,
   XML JUnit tích hợp + lỗi đã biết, `test-summary.html`, `tomcat.log`.

## 3. Hỗ trợ group smoke

| Tầng | Cách đánh dấu | Cách chọn |
|---|---|---|
| JUnit 5 | `@Tag("smoke")` | surefire `<groups>${junit.groups}</groups>` → `-Djunit.groups=smoke` |
| TestNG | `@Test(groups = {"smoke", "regression"})` | suite `ui-smoke.xml` có `<include name="smoke"/>` |

## 4. AI đã được dùng thế nào

Workflow do AI agent (Claude, chạy trong Claude desktop – Cowork) viết, dựa trên: đề `Assignment.pdf` (Y5), mã nguồn
dự án, `pom.xml` và workflow Lab 08 của nhóm (`selenium-testng-nhom3`). Yêu cầu giao cho AI: *"làm tiếp asm hết yêu
cầu và nhớ chụp minh chứng"*. Prompt mẫu tương đương để tái lập với công cụ AI khác nằm ở
`Y6_MinhChungAI/04_GitHubActions/prompt.md`.

## 5. Lý do chọn từng thiết kế (phương án khác đã cân nhắc)

| Thiết kế | Phương án khác | Lý do chọn |
|---|---|---|
| 2 job, `needs: junit` | 1 job chạy hết | JUnit đỏ thì dừng sớm, không mất 3–4 phút dựng CSDL + Tomcat |
| Image Docker `tomcat:10.1-jdk21` | tải Tomcat từ `archive.apache.org` | ít bước, không phụ thuộc mirror |
| Biến môi trường `WHM_*` | dùng `sed` ghi mật khẩu vào `app.properties` | không phải sửa file lúc chạy, không có nguy cơ commit mật khẩu |
| `--health-cmd` + `DbSetup` tự thử lại | `sleep 30` | chỉ chạy tiếp khi SQL Server thật sự nhận kết nối |
| `if: always()` cho tổng hợp và upload | chỉ upload khi pass | khi fail mới cần report nhất |
| Tag `defect` + `-Dmaven.test.failure.ignore=true` | để lỗi đã biết làm đỏ pipeline | phân biệt lỗi mới với lỗi đã ghi nhận (DEF-01…07) |
| surefire/failsafe 3.5.6, TestNG qua failsafe profile `ui` | surefire 3.6 | 3.6 chạy TestNG qua JUnit Platform, không đọc `testng.xml` (đã gặp ở Lab 08) |

## 6. Thay đổi sau khi chạy thật trên GitHub

Ghi ở `Y6_MinhChungAI/04_GitHubActions/thay-doi-sau-khi-chay.md` (cập nhật sau mỗi lần sửa workflow).
