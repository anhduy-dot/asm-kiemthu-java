# 01 – Thiết kế Test Case & Test Plan bằng Gen AI + RAG

Đã làm ở **giai đoạn 1 (Y2)** – minh chứng đầy đủ ở `asm-giai-doan-1/Y2_ThietKeTest/`:

| Nội dung | File |
|---|---|
| Kho tri thức nghiệp vụ (49 business rule) – nguồn RAG | `01_KnowledgeBase/business-rules.md` |
| Script RAG (truy xuất top-k quy tắc theo chức năng) + nhật ký truy xuất | `02_RAG/rag_build_prompt.py`, `02_RAG/retrieval_log.md` |
| 9 prompt (Test Plan + 8 nhóm chức năng) | `03_Prompt/P1…P9_*.md` |
| Bản AI sinh ra | `04_BanAI/TestPlan_AI.md`, `04_BanAI/TestCase_AI.md` |
| Bản đã chỉnh sửa + nhật ký chỉnh sửa | `05_BanChinhSua/TestPlan_Final.md`, `TestCase_Final.md`, `NhatKyChinhSua.md` |

## Hoàn thiện test case ở giai đoạn 2 (Y3)

Sau khi viết và chạy test script, bộ test case được hoàn thiện (file `Y3_JUnit/TestCase_HoanThien.xlsx`):

- Thêm cột **Test script tự động**, **Kết quả thực tế**, **Trạng thái**, **Lỗi** cho cả 122 test case.
- **Bổ sung TC-RPT-13** (biên trên của kỳ báo cáo: phiếu duyệt lúc 00:00 ngày sau ngày cuối) – phát hiện khi
  AI viết test biên cho TC-RPT-07 → lỗi mới **DEF-07**.
- **RISK-01 (TC-ISS-14) được xác nhận thành lỗi DEF-06**: test đa luồng cho 2 phiếu xuất duyệt cùng lúc làm tồn kho âm.
- Các test case "(đề xuất)" DEF-01…05 đều FAIL đúng như dự đoán ở Y2.
