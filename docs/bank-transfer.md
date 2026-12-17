# Chuyển khoản và nhắn tin

Ứng dụng mở tại `/login`. Đăng nhập xong sẽ chuyển đến màn hình của role tương ứng. Đăng xuất quay lại màn hình đăng nhập.

## Cấu hình ngân hàng

Sửa `app.payment` trong `backend/src/main/resources/application.yml`, hoặc đặt các biến môi trường:

| Biến | Ý nghĩa | Giá trị mẫu |
| --- | --- | --- |
| `PAYMENT_STK` | Số tài khoản, giữ kiểu chuỗi để giữ số 0 ở đầu | `0000000000` |
| `PAYMENT_BANK` | Tên ngân hàng | `Ngân hàng mẫu` |
| `PAYMENT_QR_IMAGE` | Đường dẫn ảnh QR hiển thị trên frontend | `/assets/images/payment-qr-demo.svg` |
| `PAYMENT_DEMO` | Hiện nhãn thông tin minh họa | `true` |

Ảnh QR mẫu chỉ mã hóa nội dung minh họa. Thay số tài khoản, ngân hàng và ảnh QR thật, đặt `PAYMENT_DEMO=false`, rồi khởi động lại backend khi sử dụng chuyển khoản thật. Ảnh có thể đặt trong `FE/src/assets/images` hoặc dùng URL ảnh HTTPS của phòng khám.

## Luồng thanh toán

Áp dụng cho đặt lịch, dịch vụ khám, đơn thuốc và giỏ hàng. Mở thanh toán để xem ngân hàng, số tài khoản, QR, số tiền và nội dung chuyển khoản. Người dùng bấm **Tôi đã thanh toán**, giao dịch chuyển từ `PENDING` sang `AWAITING_CONFIRMATION`; tiền và tồn kho chưa được ghi nhận đã thanh toán.

Chỉ chủ giao dịch được mở chi tiết, xem lịch sử cá nhân và bấm **Tôi đã thanh toán**. Nhân viên mở **Xác nhận thanh toán** tại `/staff/payments`. Danh sách chỉ hiện mã đối chiếu, loại giao dịch, thời gian và số tiền chờ nhận của chi nhánh được phân công. Sau khi đối chiếu, nhân viên bấm **Đã nhận tiền**. Hệ thống lưu người xác nhận và cập nhật hóa đơn cùng tồn kho một lần. Nhân viên không thể duyệt giao dịch do chính mình thanh toán. Admin không được xem chi tiết giao dịch của người khác hoặc duyệt thay.

Tạo tài khoản nhân viên và gán chi nhánh trước khi đối chiếu giao dịch. Đơn mua online thuộc chi nhánh kho trung tâm. Đặt lịch, dịch vụ khám và đơn thuốc thuộc chi nhánh khám.

## Nhắn tin

Biểu tượng chat hiển thị cho mọi role sau đăng nhập. Nhập ít nhất 2 ký tự của email hoặc họ tên, chọn người nhận rồi nhắn tin. Kết quả chỉ gồm thông tin liên hệ của người dùng đang hoạt động. Không cho tự nhắn mình; chỉ thành viên được đọc/gửi tin trong cuộc hội thoại. Tin nhắn lưu PostgreSQL, truyền qua WebSocket, có tải lại qua HTTP khi mất kết nối.

## Kiểm tra

```powershell
mvn -f backend/pom.xml '-Djava.version=21' test
npm --prefix FE run build
node scripts/smoke-test.mjs
```

Máy hiện tại dùng Maven/JDK 25 để biên dịch mức tương thích Java 21, chạy JAR bằng Java 21. Tham số `-Djava.version=21` phù hợp cấu hình máy này.
