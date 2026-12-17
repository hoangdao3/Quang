# Bản sao PostgreSQL dùng cho môi trường mẫu

`init.sql` gồm schema PostgreSQL 17, danh mục sản phẩm và dịch vụ, liệu trình, các chi nhánh mẫu và tồn kho mẫu. Bản này đã được khôi phục thử trên một database trống.

Docker Compose tự nhập file khi tạo volume database lần đầu.

```powershell
docker compose up -d db
```

Kết nối local tại `localhost:5436` với database `do_an`, user `postgres` và mật khẩu mặc định `1`. Backend tạo tài khoản quản trị mặc định khi khởi động trên database trống. Tạo các tài khoản khác qua ứng dụng hoặc chạy `node scripts/smoke-test.mjs` trên môi trường kiểm thử.
