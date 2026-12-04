-- Dữ liệu mẫu xuất từ CSDL WarehouseManagementBV của nhóm (DbSetup export-seed)
-- Giữ nguyên ID để test case Y2 (admin, anhduy, ndangkhoa, Giày đá banh, iPhone...) khớp dữ liệu.
-- Email cá nhân của thành viên đã được thay bằng địa chỉ @whm.local trước khi đưa lên GitHub.

-- Role: 2 dòng
SET IDENTITY_INSERT Role ON;
INSERT INTO Role (RoleID, RoleName) VALUES
  (1, N'Quản lý'),
  (2, N'Nhân viên kho');
SET IDENTITY_INSERT Role OFF;

-- [User]: 3 dòng
SET IDENTITY_INSERT [User] ON;
INSERT INTO [User] (UserID, Username, Password, FullName, Email, RoleID, IsActive) VALUES
  (1, N'admin', N'8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', N'Quản lý kho', N'admin@whm.local', 1, 1),
  (3, N'ndangkhoa', N'8bb0cf6eb9b17d0f7d22b456f121257dc1254e1f01665370476383ea776df414', N'Nguyễn Đăng Khoa', N'ndangkhoa@whm.local', 2, 1),
  (4, N'anhduy', N'8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', N'nguyễn anh duy', N'anhduy@whm.local', 2, 1);
SET IDENTITY_INSERT [User] OFF;

-- Category: 5 dòng
SET IDENTITY_INSERT Category ON;
INSERT INTO Category (CategoryID, CategoryName) VALUES
  (1, N'Điện thoại và phụ kiện'),
  (2, N'Thời trang nam nữ'),
  (3, N'Thiết bị gia dụng'),
  (4, N'Sách và văn phòng phẩm'),
  (5, N'Mỹ phẩm và làm đẹp');
SET IDENTITY_INSERT Category OFF;

-- Product: 5 dòng
SET IDENTITY_INSERT Product ON;
INSERT INTO Product (ProductID, ProductName, UnitOfMeasurement, ImageURL, CategoryID, MinStock, MaxStock, IsActive) VALUES
  (1, N'iPhone 17 Pro 256GB', N'Cái', N'https://cdn2.cellphones.com.vn/insecure/rs:fill:0:358/q:90/plain/https://cellphones.com.vn/media/catalog/product/i/p/iphone-17-pro-256-gb.png', 1, 10, 100, 1),
  (2, N'Giày đá banh Nike Mercurial', N'Đôi', N'https://product.hstatic.net/1000061481/product/anh_sp_add_web_ballak0201-02-02-02-2-2-2_9ada93cce3b24fe2a84b189d850b364a_master.jpg', 2, 50, 1000, 1),
  (3, N'Nồi cơm điện cao tần Philips HD4539/62 1.5L', N'Cái', N'https://cdn2.cellphones.com.vn/insecure/rs:fill:0:358/q:90/plain/https://cellphones.com.vn/media/catalog/product/n/o/noi-com-dien-cao-tan-philips-1-5-lit-hd4539-62-2.png', 3, 20, 500, 1),
  (4, N'Sách Tư Duy Ngược', N'Quyển', N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRqjYtAjSO3_uui0lguYg4sdBMbYL_Ww0XYOd685nf-SS_QQdOe4LxNmps&s=10', 4, 100, 2000, 1),
  (5, N'Nước Hoa Afternoon Swim', N'Chai', N'https://vn.louisvuitton.com/images/is/image/lv/1/PP_VP_L/louis-vuitton-afternoon-swim--LP0313_PM2_Front%20view.png?wid=730&hei=730', 5, 5, 50, 1);
SET IDENTITY_INSERT Product OFF;

-- Receipt: 2 dòng
SET IDENTITY_INSERT Receipt ON;
INSERT INTO Receipt (ReceiptID, CreatedBy, ApprovedBy, OrderDate, ApprovalDate, SupplierName, Status, Remarks) VALUES
  (1, 1, 1, '2026-08-18T10:22:49.693', '2026-08-18T10:23:16.223', N'truong', N'APPROVED', NULL),
  (2, 4, 1, '2026-10-09T21:50:34.430', '2026-11-24T14:04:25.780', N'khoa', N'APPROVED', NULL);
SET IDENTITY_INSERT Receipt OFF;

-- ReceiptDetail: 2 dòng
INSERT INTO ReceiptDetail (ReceiptID, ProductID, Quantity) VALUES
  (1, 2, 50),
  (2, 1, 400);

-- Issue: 0 dòng

-- IssueDetail: 0 dòng

