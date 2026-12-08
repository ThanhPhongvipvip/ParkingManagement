# Parking Management (iParking)

Hệ thống quản lý bãi đỗ xe thông minh viết bằng Java Web (Jakarta EE / Servlet / JSP) và Microsoft SQL Server.

## Công nghệ sử dụng

- Ngôn ngữ & Platform: Java 17, Jakarta EE 6.0 (Servlet, JSP, JSTL)
- Web Server: Apache Tomcat 10.1
- Cơ sở dữ liệu: Microsoft SQL Server (`sqljdbc42`)
- Gửi email OTP: Jakarta Mail (`smtp.gmail.com`)
- Giao diện: HTML, CSS, JavaScript (AJAX, Cropper.js)
- Build tool: Apache Ant (NetBeans Web Project)

## Chức năng chính

1. **Xác thực & Tài khoản**
   - Đăng nhập, đăng xuất phân quyền theo vai trò (`Admin`, `Staff`).
   - Quên mật khẩu qua mã OTP 6 số gửi email (hiệu lực 5 phút, yêu cầu email đã xác minh).
   - Hồ sơ cá nhân (`/profile`): cập nhật thông tin, cắt và tải ảnh đại diện, xác minh email qua OTP, đổi mật khẩu.
2. **Tổng quan (`/admin-dashboard`)**
   - Thống kê xe đang gửi, chỗ trống khả dụng, vé tháng sắp hết hạn (0-5 ngày), doanh thu vé lượt trong ngày và 5 giao dịch gần nhất.
3. **Sơ đồ bãi xe (`/parking-map`)**
   - Theo dõi trực quan theo khu vực A (Xe máy), B (Ô tô), C (Xe đạp / Xe điện).
   - Check-in xe vãng lai, check-in xe vé tháng tại ô `Reserved` (từ chối nếu hết hạn), check-out tự động tính phí, bật/tắt trạng thái bảo trì ô đỗ.
4. **Quản lý vé tháng (`/monthly-ticket`)**
   - Tìm kiếm và lọc theo biển số, khách hàng/SĐT, trạng thái (`Active`, `ExpiringSoon`, `Expired`).
   - Đăng ký vé tháng mới (tự động giữ ô `Reserved`) và gia hạn gói 1 / 3 / 6 tháng (chiết khấu 5% cho 3 tháng, 10% cho 6 tháng).
5. **Quản lý giao dịch (`/transactions`)**
   - Lịch sử xe ra vào phân trang (13 dòng/trang), lọc đa tiêu chí theo thời gian thực.
   - Ghi nhận xe vào và cho xe ra (tính phí tối thiểu 1 giờ, làm tròn giờ lên theo `PricePerHour`; 0đ đối với vé tháng).
6. **Báo cáo doanh thu (`/revenue` - Chỉ Admin)**
   - Tổng hợp doanh thu từ vé lượt (`Tickets`) và vé tháng (`MonthlyPassPayments`) theo khoảng ngày.
7. **Quản lý nhân viên (`/staff` - Chỉ Admin)**
   - Thêm mới, chỉnh sửa thông tin/vai trò, khóa/mở tài khoản và xóa nhân viên chưa phát sinh giao dịch.

## Cấu trúc thư mục chính

```text
ParkingManagement-master/
├── database/
│   └── ParkingManagement.sql          # Script tạo CSDL và dữ liệu mẫu
├── src/java/
│   ├── controller/                    # Các Servlet xử lý nghiệp vụ
│   ├── dal/                           # DBContext và các lớp DAO truy vấn SQL Server
│   ├── filter/                        # AuthenticationFilter kiểm soát truy cập /views/*
│   ├── model/                         # Entity và DTO
│   └── util/                          # EmailUtil gửi OTP qua Gmail SMTP
├── web/
│   ├── css/                           # Stylesheet (Light/Dark theme)
│   ├── images/                        # Ảnh nền và thư mục lưu avatar
│   ├── views/                         # Các trang JSP giao diện
│   ├── WEB-INF/
│   │   ├── ConnectDB.properties       # Cấu hình kết nối SQL Server
│   │   └── web.xml                    # Khai báo Servlet, Filter và UTF-8
│   └── login.jsp                      # Trang đăng nhập và khôi phục mật khẩu
├── build.xml                          # File build Apache Ant
└── ParkingManagement_Report.docx      # Tài liệu đặc tả và thiết kế hệ thống
```

## Hướng dẫn cài đặt và chạy

1. **Khởi tạo cơ sở dữ liệu**
   - Mở SQL Server Management Studio (SSMS) và chạy file `database/ParkingManagement.sql`.
2. **Cấu hình kết nối SQL Server**
   - Kiểm tra file `web/WEB-INF/ConnectDB.properties`:
     ```properties
     url=jdbc:sqlserver://localhost:1433;databaseName=ParkingManagement;trustServerCertificate=true
     userID=sa
     password=123
     ```
3. **Cấu hình gửi email OTP (nếu dùng Quên mật khẩu / Xác minh Email)**
   - Mở `src/java/util/EmailUtil.java` và thay `APP_PASSWORD` bằng App Password 16 ký tự của tài khoản Gmail `FROM_EMAIL`.
4. **Build và chạy ứng dụng**
   - Mở project trong NetBeans (Java 17, Tomcat 10.1) và nhấn Run, hoặc build file WAR bằng Ant:
     ```powershell
     ant clean dist
     ```
   - Truy cập ứng dụng tại: `http://localhost:8080/ParkingManagement`

## Tài khoản mẫu (trong `ParkingManagement.sql`)

| Vai trò | Tên đăng nhập | Mật khẩu |
| :--- | :--- | :--- |
| Admin | `admin` | `admin123` |
| Staff | `staff01` | `staff123` |
| Staff | `staff02` | `staff123` |
