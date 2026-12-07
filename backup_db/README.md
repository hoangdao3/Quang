# Bản sao PostgreSQL

`init.sql` là dữ liệu của hệ thống ban đầu. Compose tại thư mục gốc tự nhập file này khi tạo volume database lần đầu.

```powershell
docker compose up -d db
```

Kết nối mặc định: `localhost:5436`, database `do_an`, user `postgres`, mật khẩu local `clinic_local`. Volume được giữ khi dừng container. Không nhập lại file SQL vào database đã có dữ liệu.
