# Kết quả kiểm tra sau migration

## Hoàn thiện chức năng web ngày 17/12/2026

- Build Angular production và đóng gói backend đều thành công. 46 test Angular qua trên Chrome Headless, gồm thao tác sửa hồ sơ nhân viên, lưu trang mở mặc định, đổi mật khẩu, xem lịch sử khám và ngừng bán sản phẩm.
- 14 test Maven và 155 lần gọi HTTP trong smoke test qua trên bản sao PostgreSQL. Smoke test chạy các vai trò admin, nhân viên, bác sĩ và bệnh nhân, đồng thời kiểm tra nhắn tin qua WebSocket.
- Đã xác minh giới hạn xóa tồn kho ở mức 0, sản phẩm ngừng bán bị chặn khi lập hóa đơn mới, bảng điều khiển nhân viên lấy dữ liệu của chi nhánh, và báo cáo bán hàng loại trừ vật tư tiêu hao của dịch vụ. Tin liên hệ được lưu để quản trị viên đọc trong ứng dụng.
- Lệnh đóng gói trên máy kiểm thử là `mvn -f backend/pom.xml -Djava.version=21 package`. Luồng chuyển khoản sử dụng dữ liệu mẫu và xác nhận nội bộ.

## Cập nhật ngày 17/12/2026

Chủ giao dịch xem chi tiết và báo chuyển tiền. Nhân viên được phân công đối chiếu các khoản chờ xác nhận của chi nhánh qua `/staff/payments`. Bộ kiểm thử phân quyền bao gồm chủ giao dịch, người dùng khác, Admin, nhân viên đúng chi nhánh, sai chi nhánh và chưa có chi nhánh. Kiểm thử Angular dùng Chrome Headless để bấm mục **Đơn hàng của tôi** từ giỏ hàng và kiểm tra đường dẫn cùng danh sách đơn.

Hướng dẫn: [chuyển khoản](bank-transfer.md), [phân trang](pagination.md). Phần dưới ghi lại kết quả migration trước đợt thay đổi này.

Kiểm tra ngày 07/12/2026 trên Windows, PostgreSQL 17 với dữ liệu khôi phục từ `backup_db/init.sql`. Backend chạy bằng Java 21; Maven trên máy sử dụng JDK 25 để biên dịch target Java 21. Frontend dùng Node.js 22.

## Build và kiểm thử tự động

| Lệnh | Kết quả |
| --- | --- |
| `mvn -f backend/pom.xml clean package` | Thành công: build sạch, đóng gói một Spring Boot JAR, 2 tests qua |
| `mvn -f backend/pom.xml package` sau chỉnh sửa nghiệp vụ cuối | Thành công, 2 tests qua, không có test lỗi/bỏ qua |
| `npm --prefix FE run build` | Thành công, tạo bản production |
| `node scripts/smoke-test.mjs` | Thành công: 86 kiểm tra HTTP, các assertion nghiệp vụ và WebSocket sau khi nạp cấu hình VNPay |
| `git diff --check` | Thành công |

Đã dọn thư mục microservice `services/` cùng toàn bộ cây thư mục rỗng còn sót, thư mục `tools/` rỗng, cấu hình IntelliJ trỏ đến các module cũ, controller chat rỗng, specification không dùng và hai access-denied handler không còn được cấu hình. `.gitignore` đã chuyển sang cấu trúc backend monolith. Các module nghiệp vụ hiện tại, dữ liệu và cấu hình VNPay local được giữ nguyên.

Hai tests JUnit kiểm tra thanh toán lặp không trừ kho lại, rollback cả giao dịch khi một dòng thiếu tồn, và giữ bác sĩ online đến khi phiên cuối cùng ngắt kết nối. Test giao dịch chạy trực tiếp với PostgreSQL và tự dọn fixture có UUID riêng.

## Các luồng đã chạy qua API thật

| Nhóm | Phạm vi đã xác minh |
| --- | --- |
| Khởi động | Health trả UP; Angular dev server trả trang HTML |
| Danh mục công khai | Chi nhánh, dịch vụ và tìm kiếm sản phẩm khi chưa đăng nhập |
| Xác thực | Admin, bác sĩ, nhân viên, bệnh nhân; đăng ký; mật khẩu sai; JWT sai; chặn tạo nhân viên khi chưa đăng nhập |
| Phân quyền và tài khoản | Bệnh nhân bị chặn thao tác quản trị; tìm kiếm tài khoản theo vai trò; đọc/cập nhật hồ sơ bệnh nhân, bác sĩ; hồ sơ không trả password hash |
| Dịch vụ, liệu trình | Tạo dịch vụ, gắn vật tư, tạo/gắn dịch vụ vào liệu trình, đăng ký và xem tiến độ liệu trình |
| Kho | Nhập kho theo chi nhánh, tìm kiếm/phân trang tồn kho, danh sách tồn thấp |
| Lịch hẹn | Lấy giờ trống, đặt lịch, chặn trùng lịch, xem theo bác sĩ/bệnh nhân/nhân viên, sửa ghi chú, xác nhận và hủy; khung giờ được trả lại sau hủy |
| Bệnh án | Tạo bệnh án có dịch vụ và đơn thuốc; đọc chi tiết/lịch sử; tính tiền dịch vụ/thuốc; ký khóa bệnh án |
| Hoàn tất khám, đánh giá | Hoàn tất khám; cộng điểm đúng một lần; tạo đánh giá và chặn đánh giá lặp |
| Hóa đơn | Tính giá từ danh mục server; đọc hóa đơn không có thông tin người nhận; xác nhận thanh toán nội bộ; trừ đúng tồn kho; xác nhận lặp không trừ thêm; chặn số lượng âm |
| Báo cáo | Doanh thu đúng theo chi nhánh và hóa đơn đã thanh toán; xuất Excel/PDF trả thành công |
| Dự báo | Phản hồi chưa đủ dữ liệu; trả 7 điểm dự báo sau khi có lịch sử hóa đơn đã thanh toán |
| Ảnh | Upload avatar và ảnh sản phẩm vào filesystem; tải lại ảnh qua URL backend |
| Chat trực tiếp | Tạo phòng, danh sách thành viên; kết nối STOMP/WebSocket bằng JWT; gửi/nhận qua topic; lưu và đọc lịch sử; online và offline của bác sĩ |
| VNPay | Đã khôi phục cấu hình local từ Git, tạo được URL sandbox có chữ ký và callback frontend đúng; callback sai chữ ký bị từ chối và lịch hẹn giữ PENDING |

Kết quả cuối có timestamp, số kiểm tra và các tài khoản E2E tại `.local/smoke-result.json`. Dữ liệu smoke test được giữ với tiền tố `E2E` để xem lại. Các tài khoản E2E dùng mật khẩu local `Clinic@12345`.

## Phạm vi còn cần xác minh bên ngoài

- Chưa kiểm thử thao tác/hiển thị bằng trình duyệt vì công cụ Browser không có trình duyệt kết nối. Frontend đã build production và server trả HTTP 200; các API phục vụ luồng đã chạy thật.
- Đã tìm và thử 2 bộ merchant/key từ 6 phiên bản cấu hình trong Git. VNPay sandbox trả về “The terminal (website) not approved” cho cả hai. Vì vậy chưa hoàn tất thanh toán trên cổng; cần VNPay duyệt/kích hoạt merchant. Kết quả phản hồi tại `.local/vnpay-provider-history-result.json` và `.local/vnpay-result.json`. Thông tin merchant/key được lưu riêng trong `.local/vnpay.properties`, không đưa vào Git.
- Chưa gửi email qua SMTP thực tế; mặc định `MAIL_ENABLED=false`.
- Dự báo dùng mức tiêu thụ trung bình/ngày từ hóa đơn đã thanh toán; không sử dụng mô hình ML trước đây.

Build frontend còn các cảnh báo có sẵn về template/import không dùng, AOS CommonJS và kích thước bundle/style. Budget production đã được điều chỉnh theo kích thước giao diện hiện có; không có lỗi build.

Trang kết quả thanh toán chỉ báo thành công khi backend trả `SUCCESS` hoặc `ALREADY_CONFIRMED`; HTTP 200 kèm `FAILED` được hiển thị là thất bại. Backend chặn tạo thanh toán mới cho hóa đơn đã thanh toán.

Tham chiếu định dạng request/checksum: [tài liệu thanh toán VNPay 2.1.0](https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html).

## Trạng thái vận hành

- Frontend: http://localhost:4200
- Backend: http://localhost:8088
- PostgreSQL riêng của project: `127.0.0.1:5436`, Compose service `db`.
- Backend log của phiên chạy kiểm tra: `.local/backend.log`; PID lưu ở `.local/backend.pid`.

Các tiến trình/dịch vụ khác sẵn có trên máy được giữ nguyên. Hệ thống mới không kết nối gateway, Eureka, Redis, MongoDB hoặc Python.
