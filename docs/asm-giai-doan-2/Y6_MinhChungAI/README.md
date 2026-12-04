# Y6 – Minh chứng sử dụng AI (ASM SOF3091, giai đoạn 2)

Công cụ AI dùng ở giai đoạn 2: **Claude (Anthropic) dạng AI agent trong Claude desktop**. Agent đọc đề `Assignment.pdf`,
mã nguồn dự án Quản lý kho, bộ test case Y2, các Lab 04–08 của nhóm, rồi viết code test, chạy test trên máy
(Maven, Docker SQL Server, Tomcat, Chrome) và đọc log lỗi để sửa. Sinh viên giao việc, theo dõi, kiểm tra kết quả
và quyết định giữ / bỏ từng đề xuất (mục 05).

| Giai đoạn (theo đề) | Yêu cầu dùng AI | Minh chứng nộp | Thư mục |
|---|---|---|---|
| Thiết kế Test Case & Test Plan | Gen AI + RAG | Prompt + bản AI + bản chỉnh sửa | `01_TestCase_TestPlan` (tham chiếu giai đoạn 1 + phần hoàn thiện ở Y3) |
| Viết Page Object & Test Script | Gen AI | Prompt + code AI vs code cuối | `02_PageObject_TestScript` |
| Xử lý lỗi & Debug | Đưa stack trace cho AI phân tích | Log lỗi + cách AI hỗ trợ | `03_Debug` (6 log gốc trong `logs/`) |
| Viết GitHub Actions | AI sinh workflow + giải thích | File YAML + giải thích | `04_GitHubActions` |
| Tối ưu & Review | AI review code, đề xuất cải tiến | Danh sách đề xuất + quyết định | `05_Review` |

Nguyên tắc ghi chép: chỉ ghi lại những gì đã thực sự xảy ra trong lúc làm (log, lần chạy, file). Những chỗ ghi
"prompt mẫu tương đương" là prompt viết lại để người khác tái lập bằng công cụ AI khác, không phải nguyên văn đã gõ.
