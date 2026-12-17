# Hệ thống quản lý phòng khám — Monolith

Hệ thống gồm frontend Angular, **một ứng dụng Spring Boot** và một cơ sở dữ liệu PostgreSQL. Frontend gọi trực tiếp backend; các module gọi Java nội bộ và dùng chung transaction/database. Không cần API gateway, Eureka, Redis, MongoDB, Feign hoặc tiến trình Python. Tính năng chatbot đã được bỏ; chat trực tiếp bác sĩ–bệnh nhân vẫn được giữ.

## Cấu trúc

```text
FE/                  Angular
backend/             Một Maven project, một Spring Boot executable JAR
  src/main/java/
    com/clinic/      Entry point, bảo mật/CORS, lưu ảnh, dự báo
    com/service/     Tài khoản, chat, lịch hẹn, hồ sơ bệnh án
    com/product_inventory_service/   Sản phẩm, kho
    com/reporting_service/           Báo cáo, xuất Excel/PDF
backup_db/init.sql   Bản sao dữ liệu có sẵn, giữ nguyên tên bảng/UUID
scripts/             Kiểm tra các luồng API và WebSocket
```

Tên package nghiệp vụ cũ được giữ để giảm thay đổi các entity/DTO; chúng được build và chạy trong cùng một backend. Các lớp `client` hiện là adapter gọi bean Java trực tiếp, không gọi HTTP vòng lại vào ứng dụng.

Thư mục triển khai microservice cũ đã được xóa. Khi dùng IntelliJ, mở/import `backend/pom.xml` để làm việc với backend hiện tại.

## Chạy local

Cần JDK 27, Maven 3.9+, Node.js 22 và PostgreSQL 17. Docker chỉ dùng để chạy database nếu máy chưa có PostgreSQL.

Từ thư mục gốc:

```powershell
docker compose up -d db
mvn -f backend/pom.xml spring-boot:run
```

Trong terminal thứ hai:

```powershell
cd FE
npm ci
npm start
```

- Frontend: http://localhost:4200
- Backend: http://localhost:8089
- Health: http://localhost:8089/actuator/health
- Swagger: http://localhost:8089/swagger-ui/index.html
- PostgreSQL local: `localhost:5436`, database `do_an`, user `postgres`, password local `1`.
- Admin mặc định nếu chưa tồn tại: `admin@gmail.com` / `sa123456`.

Compose tự nhập `backup_db/init.sql` **khi volume database được tạo lần đầu**. File cung cấp schema và danh mục mẫu. Chạy lại giữ dữ liệu có sẵn. Có thể dùng PostgreSQL đã cài sẵn bằng các biến `DB_URL`, `DB_USER`, `DB_PASSWORD`. Hibernate cập nhật schema bằng `ddl-auto=update`.

Build JAR:

```powershell
mvn -f backend/pom.xml package
java -jar backend/target/clinic-1.0.0.jar
```

## Cấu hình

Tính năng hiện tại: [chuyển khoản và nhắn tin](docs/bank-transfer.md), [phân trang](docs/pagination.md). Ứng dụng mở tại màn hình đăng nhập.

Backend đọc biến môi trường, xem [application.yml](backend/src/main/resources/application.yml). Đổi địa chỉ backend tại [environment.ts](FE/src/environments/environment.ts) nếu đổi `PORT`. CORS dùng `FRONTEND_URL` (mặc định `http://localhost:4200`).

Ảnh upload được lưu dưới `./uploads`, trả URL `/uploads/...`, không cần tài khoản lưu trữ bên ngoài. Giữ thư mục này khi chuyển máy hoặc triển khai. Tin nhắn chat lưu trong PostgreSQL; trạng thái online lưu trong bộ nhớ và được thiết lập lại khi người dùng kết nối sau khi backend khởi động lại.

`CENTRAL_WAREHOUSE_ID` mặc định trỏ đến chi nhánh Trung tâm trong bản sao SQL. Nếu dùng database mới không có dữ liệu mẫu, đặt biến này bằng UUID chi nhánh kho trung tâm đã tạo.

Gửi email tắt mặc định. Muốn sử dụng, đặt `MAIL_ENABLED=true` cùng các biến `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` phù hợp SMTP server.

Thanh toán dùng chuyển khoản ngân hàng với số tài khoản (`stk`), ngân hàng (`bank`) và ảnh QR. Người dùng báo đã chuyển khoản. Nhân viên đúng chi nhánh xác nhận đã nhận tiền. Xem cấu hình và hướng dẫn tại [docs/bank-transfer.md](docs/bank-transfer.md).

Dự báo kho chạy trong Spring Boot, dùng mức tiêu thụ trung bình/ngày từ hóa đơn đã thanh toán để ước tính 7 ngày tiếp theo. Đây là phương pháp thống kê đơn giản, không phải mô hình Python/ML. Sản phẩm chưa có lịch sử trả thông báo chưa đủ dữ liệu.

## Kiểm tra

Với database đang chạy:

```powershell
mvn -f backend/pom.xml test
```

Kiểm thử transaction tạo fixture có UUID riêng rồi dọn fixture sau khi chạy. Kiểm tra tính nguyên tử khi thanh toán thiếu hàng, không trừ kho lần hai khi xác nhận lặp, và online nhiều phiên của bác sĩ.

Với backend đang chạy:

```powershell
node scripts/smoke-test.mjs
```

Smoke test tạo dữ liệu `E2E`, chạy API thật cho các vai trò admin/bác sĩ/nhân viên/bệnh nhân, đặt và hủy lịch, bệnh án/đơn thuốc, kho, hóa đơn, báo cáo và WebSocket chat. Dữ liệu E2E được giữ để có thể xem lại; kết quả nằm trong `.local/smoke-result.json`. Có thể đặt `API_URL`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` nếu môi trường khác mặc định.

Build frontend production:

```powershell
npm --prefix FE run build
```

Xem phạm vi và kết quả kiểm tra tại [docs/verification.md](docs/verification.md).
