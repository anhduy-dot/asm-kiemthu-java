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
Nếu nhóm muốn push workflow bằng dòng lệnh, cần tạo token có thêm quyền `workflow` (hoặc dùng SSH key).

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
