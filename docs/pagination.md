# Phân trang

Các màn được bổ sung hoặc hoàn thiện:

- Chi nhánh, dịch vụ: phân trang tại backend, tìm kiếm kèm tổng số kết quả.
- Đơn hàng của tôi hiển thị đơn mua hàng của tài khoản đang đăng nhập theo từng trang.
- Thanh toán của tôi và danh sách xác nhận: chọn số dòng, nhảy đến trang đầu/cuối và các trang lân cận. Sau khi xác nhận giao dịch cuối cùng của một trang, tự trở về trang còn dữ liệu.
- Tìm người để nhắn tin: backend trả từng trang 10 người, gồm tổng số kết quả; không bị giới hạn vào 20 người đầu tiên.
- Hội thoại: phân trang danh sách, giữ tổng số tin chưa đọc trên toàn bộ hội thoại. Lịch sử tin nhắn giữ cách tải tin cũ hơn theo ID.
- Danh sách bác sĩ khi đặt lịch: 6/12/24 bác sĩ mỗi trang; giữ bác sĩ đã chọn, quay về trang đầu khi thay bộ lọc tìm bác sĩ.
- Giỏ hàng: phân trang phần hiển thị; tổng tiền và thanh toán vẫn dùng toàn bộ giỏ hàng.
- Bảng dự báo: phân trang theo kết quả lọc, giữ lựa chọn ở các trang khác; “Chọn trang này” chỉ chọn các sản phẩm đang hiển thị.

Các bảng người dùng, sản phẩm, kho, lịch hẹn và bệnh án đã có phân trang được giữ nguyên. Danh sách lựa chọn trong biểu mẫu và nội dung tĩnh như FAQ không bị cắt thành nhiều trang.

Thanh phân trang chung hiển thị khoảng bản ghi/tổng số, nút đầu/trước/sau/cuối, số trang lân cận và tùy chọn số dòng. Mặc định có các mức 5/10/20/50; cửa sổ chat dùng 10 kết quả cố định. Khi đổi từ khóa, bộ lọc hoặc số dòng, quay về trang đầu. Trang không có dữ liệu hiển thị 0 kết quả và khóa điều hướng.

## API

| API | Tham số |
| --- | --- |
| `GET /bills/mine/orders` | `page`, `size`, theo chủ đơn |
| `GET /branches/page` | `page`, `size`, `q`; Admin |
| `GET /api/chat/users/search` | `page`, `size`, `q`; người đã đăng nhập |
| `POST /services/search/page` | JSON: `page`, `size`, `search`, `sortBy`, `sortDir` |
| `GET /api/v1/payment/mine` | `page`, `size`, `status`; thanh toán của người đăng nhập |
| `GET /api/v1/payment/queue` | `page`, `size`; Nhân viên đúng chi nhánh |

Trang API bắt đầu từ 0. Số dòng được giới hạn từ 1 đến 100. Các API trả `content`, `number`, `size`, `totalElements`, `totalPages`. Sắp xếp có ID làm tiêu chí cuối để các bản ghi trùng tên hoặc thời gian không bị lặp giữa các trang. Các API trả danh sách cũ được giữ cho những luồng khác đang sử dụng.

## Kiểm tra

```powershell
mvn -f backend/pom.xml '-Djava.version=21' test
npm --prefix FE run build
npm --prefix FE test -- --watch=false --browsers=ChromeHeadless --include=src/app/shared/components/pagination/pagination.spec.ts
node scripts/smoke-test.mjs
```

Kiểm tra ngày 17/12/2026: 14 tests backend, 5 tests phân trang trong Chrome Headless và 121 kiểm tra HTTP cùng WebSocket qua. Bao gồm trang rỗng/cuối, giới hạn số dòng, tổng kết quả chính xác, phân trang tên trùng không lặp bản ghi, phân quyền, xác nhận chuyển khoản đồng thời và không trừ kho lần hai.
