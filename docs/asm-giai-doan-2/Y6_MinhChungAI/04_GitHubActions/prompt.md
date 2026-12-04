# Prompt mẫu tương đương cho workflow GitHub Actions

```text
Viết GitHub Actions workflow cho dự án Maven (Java 21, đóng gói WAR, chạy trên Tomcat 10.1, CSDL SQL Server).
Yêu cầu:
1. Chạy khi push và pull request vào main; có nút chạy tay chọn nhóm test "smoke" hoặc "all".
2. Job 1: JUnit 5 + Mockito (không cần CSDL). Job 2 chỉ chạy khi job 1 xanh.
3. Job 2: dựng SQL Server bằng service container (có health check), tạo CSDL test từ script seed bằng
   `mvn exec:java -Dexec.args="init"`, chạy test tích hợp tag "db", build WAR, chạy Tomcat bằng Docker,
   chờ /QuanLy_Kho/login trả 200, rồi chạy Selenium + TestNG headless qua `mvn verify -Pui` với suite smoke hoặc regression.
4. Không ghi mật khẩu vào file trong repo: ứng dụng đọc biến môi trường WHM_DB_URL, WHM_DB_USER, WHM_DB_PASSWORD.
5. Test có tag "defect" (lỗi đã biết) chạy nhưng không làm đỏ pipeline, ghi cảnh báo.
6. Luôn (kể cả khi fail) upload Extent Report, TestNG report, ảnh minh chứng, XML JUnit lên Artifacts và ghi bảng
   kết quả vào Job Summary.
Giải thích từng bước bằng tiếng Việt.
```
