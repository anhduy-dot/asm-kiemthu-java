# Thay đổi workflow sau khi chạy thật trên GitHub

Repo: https://github.com/anhduy-dot/asm-kiemthu-java – trang Actions: https://github.com/anhduy-dot/asm-kiemthu-java/actions
Ảnh minh chứng: `asm-giai-doan-2/Y5_GitHubActions/anh/` (Y5-01 … Y5-15).

## Các lần chạy

| Lần | Sự kiện | Commit | Kết quả | Ghi chú |
|---|---|---|---|---|
| #1 | push `main` | 436c0c7 | ❌ Thất bại (28 s) | Job 1: bước JUnit đạt, bước "Tổng hợp kết quả vào Job Summary" lỗi `unexpected EOF while looking for matching '"'`, exit code 2. Job 2 bị bỏ qua vì `needs: junit`. |
| #2 | push `main` | eeb0514 | ❌ Thất bại (26 s) | Commit này chỉ sửa bản sao `docs/…/ci.yml`, file workflow thật chưa sửa nên lỗi lặp lại y hệt. |
| #3 | push `main` | ade7768 | ✅ Thành công (3 m 26 s) | Job 1: JUnit 160/160. Job 2: JUnit CSDL 36 (28 đạt + 8 test lỗi đã biết DEF cố ý FAIL, hiện cảnh báo vàng), Selenium 26/26. Artifact `junit-report-all`, `selenium-report-all`. |
| #4 | pull_request (PR #1) | d425f22 | ✅ Thành công (4 m 5 s) | Workflow tự chạy khi mở PR vào `main`. |
| #5 | workflow_dispatch, group = smoke | ade7768 | ✅ Thành công (2 m 24 s) | Chỉ chạy nhóm smoke: JUnit 18/18, Selenium 10/10 (`ui-smoke.xml`); bước CSDL đầy đủ và bước DEF bị bỏ qua. Artifact `junit-report-smoke`, `selenium-report-smoke`. |
| #6 | pull_request (PR #1 cập nhật) | dff57d2 | ✅ Thành công (4 m 28 s) | Thêm commit vào PR → workflow chạy lại. |
| #7 | push `main` (merge PR #1) | 24165f0 | ❌ Thất bại (3 m 26 s) | JUnit 160/160, CSDL 28 + 8 DEF như cũ, nhưng **Selenium 25/26**: TC-AUTH-01 không thấy header sau khi đăng nhập. Nguyên nhân: Tomcat tự deploy lại ứng dụng giữa lúc test (xem Lỗi 3). |
| #8 | push `main` | 02f468b | ✅ Thành công (3 m 8 s) | Mount bản sao WAR. Selenium 26/26; `tomcat.log` chỉ còn 1 lần deploy, Hibernate khởi tạo 1 lần. |

## Lỗi 1 – dấu " #" trong lệnh `run:` một dòng (do AI viết, phát hiện ở lần chạy #1)

Dòng AI sinh ra:

```yaml
run: python3 scripts/test_summary.py --title "JUnit (${GROUP}) – lần chạy #${{ github.run_number }}" --markdown >> "$GITHUB_STEP_SUMMARY"
```

Trong YAML, giá trị viết thẳng (plain scalar) gặp chuỗi `" #"` (dấu cách + `#`) thì phần sau bị hiểu là **chú thích**.
Lệnh thật mà runner nhận được chỉ còn `python3 scripts/test_summary.py --title "JUnit (${GROUP}) – lần chạy` → thiếu dấu `"` đóng → bash báo `unexpected EOF`, exit code 2.

Vì sao không phát hiện sớm: file vẫn là YAML hợp lệ (chú thích là cú pháp đúng), nên kiểm tra cú pháp YAML trên máy không báo lỗi; chỉ khi bash chạy lệnh đã bị cắt mới lỗi.

Cách sửa (commit ade7768): đổi sang khối `run: |` cho mọi lệnh có ký tự `#`, kèm chú thích giải thích:

```yaml
# dùng block "|": trong YAML, " #" ở dòng thường bị hiểu là bắt đầu chú thích (lỗi ở lần chạy #1)
run: |
  python3 scripts/test_summary.py --title "JUnit (${GROUP}) – lần chạy #${{ github.run_number }}" --markdown >> "$GITHUB_STEP_SUMMARY"
```

Bài học ghi lại cho lần sau: khi nhờ AI viết workflow, yêu cầu AI dùng `run: |` cho lệnh có `#`, `:` hoặc dấu nháy; và đọc kỹ log bước bị đỏ chứ không chỉ nhìn tên job.

## Lỗi 2 – token không có quyền `workflow` (không phải lỗi của workflow)

Khi `git push` lần đầu, GitHub từ chối commit có file `.github/workflows/ci.yml` vì token dùng để push không có scope `workflow`.
Cách xử lý: push mã nguồn trước (bỏ file workflow khỏi lịch sử commit), sau đó tạo/sửa `.github/workflows/ci.yml` bằng trình sửa file trên web GitHub. Các commit 436c0c7 và ade7768 vì thế được tạo từ giao diện web.
Nếu nhóm muốn push workflow bằng dòng lệnh, cần tạo token có thêm quyền `workflow` (hoặc dùng SSH key). Bản sửa ở commit 02f468b được push qua kết nối GitHub của phiên Claude (có quyền sửa workflow), không qua token trên máy.

## Lỗi 3 – Tomcat tự deploy lại ứng dụng giữa lúc chạy Selenium (lần chạy #7)

Triệu chứng: TC-AUTH-01 FAIL (`header a[href$='/account'] b` không xuất hiện sau 10 s), URL lúc FAIL là `/dashboard`,
ảnh lúc FAIL là trang **HTTP Status 404 – Not Found** của Tomcat. Code test giống hệt các lần #3–#6 (đều 26/26).

Cách tìm nguyên nhân (log: `03_Debug/logs/loi8_github_actions_tomcat_redeploy.log`) – đặt mốc thời gian của 3 nguồn cạnh nhau:

| Thời điểm (UTC) | Nguồn | Sự kiện |
|---|---|---|
| 02:22:37 | tomcat.log | Tomcat deploy `QuanLy_Kho.war` lần 1 |
| 02:22:42 | log Maven bước Selenium | `war:3.4.0:war` – `Building war: …/target/QuanLy_Kho-1.0.war` (`mvn verify` chạy lại phase package) |
| 02:22:46 | log test | TC-AUTH-01 bấm Đăng nhập; Hibernate khởi tạo lúc 02:22:47 |
| 02:22:49 | tomcat.log | ứng dụng bị dừng, `Deploying web application archive` lần 2 (autoDeploy thấy file WAR đổi) |
| 02:22:59 | log test | TC-AUTH-01 FAIL – trang /dashboard là 404 của Tomcat |
| 02:23:00 | tomcat.log | Hibernate khởi tạo lần 2 (ứng dụng mới); các test sau đều PASS |

Nguyên nhân: workflow mount **thẳng** `target/QuanLy_Kho-1.0.war` vào `webapps` của container. Bước Selenium chạy `mvn verify`
nên ghi đè file này → Tomcat gỡ và deploy lại ứng dụng. Lỗi nằm sẵn từ lần #3; các lần trước khoảng cách giữa lúc đóng gói và
test đăng nhập đầu tiên đủ dài (#3: 13 s) nên không lộ. Trên máy không gặp vì `scripts/tomcat-local.sh` chép WAR sang Tomcat.

Cách sửa (commit 02f468b): `cp target/QuanLy_Kho-1.0.war "$RUNNER_TEMP/QuanLy_Kho.war"` rồi mount bản sao. Nhóm **không** tăng
thời gian chờ hay thêm retry, vì như vậy chỉ che lỗi chứ không bỏ được việc ứng dụng bị deploy lại giữa chừng.
Kiểm chứng ở lần #8: `tomcat.log` chỉ còn 1 dòng `Deploying web application archive`, Selenium 26/26.

Bài học: khi Selenium bỗng FAIL trên CI mà code không đổi, đừng vội gọi là "test chập chờn" – lấy log của **ứng dụng** (ở đây là
`tomcat.log` trong artifact) đặt cạnh log test theo thời gian.

## Khác biệt giữa máy local và CI cần biết

- TC-ISS-14 (DEF-06, duyệt đồng thời 2 phiếu xuất): trên máy local tồn kho xuống −1, trên CI xuống −2. Đây là lỗi tranh chấp đồng thời nên số âm phụ thuộc thời điểm hai luồng chạy; test vẫn FAIL đúng như mong đợi ở cả hai nơi.
- Trên Linux (runner) Chrome headless cần `--no-sandbox`; trên macOS thêm cờ này làm Chrome treo ("Timed out receiving message from renderer"), nên `DriverFactory` chỉ thêm khi chạy trên Linux.
- Job 2 mất khoảng 30 s cho bước `Initialize containers` (khởi động SQL Server); `health-cmd` giúp job chỉ chạy tiếp khi CSDL đã sẵn sàng.

## Quyết định giữ / bỏ

| Đề xuất | Quyết định | Lý do |
|---|---|---|
| Tách test lỗi đã biết (tag `defect`) sang bước riêng, không làm đỏ pipeline | Giữ | Pipeline phải xanh để bảo vệ nhánh, nhưng lỗi vẫn hiện thành cảnh báo + nằm trong Job Summary và báo cáo. |
| Cho phép chọn nhóm `smoke` / `all` khi chạy tay | Giữ | Đáp ứng yêu cầu Y5 "hỗ trợ chạy nhóm smoke"; lần chạy #5 chứng minh. |
| Ghi bảng kết quả vào Job Summary | Giữ | Giảng viên xem kết quả ngay trên trang run, không cần tải artifact. |
| Chạy workflow theo lịch (cron) mỗi đêm | Bỏ | Repo bài tập, không cần; tốn phút chạy miễn phí. |
