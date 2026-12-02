# WaterBus Desktop

Desktop chính của đồ án là ứng dụng Java Swing trong `waterbus-swing/` (Maven, MVC), dùng chung REST API của backend. Ứng dụng không kết nối PostgreSQL trực tiếp.

## Chạy trên Windows

1. Đảm bảo backend đang chạy theo hướng dẫn trong [`../backend/README.md`](../backend/README.md).
2. Cài JDK 21 trở lên.
3. Mở PowerShell tại thư mục `desktop` rồi chạy:

   ```powershell
   .\run-desktop.ps1
   ```

   Lần đầu chạy, Maven Wrapper sẽ tải/cài các thư viện cần thiết, build Swing rồi mở màn hình đăng nhập. Đăng nhập bằng tài khoản Admin hoặc nhân viên đã có trên backend.

Nếu backend ở địa chỉ khác, đặt URL trước khi chạy:

```powershell
$env:WATERBUS_API_BASE_URL = "http://localhost:8080/api/v1"
.\run-desktop.ps1
```

Hoặc mở PowerShell trong `desktop/waterbus-swing`, chạy `..\..\backend\mvnw.cmd -f pom.xml package`, sau đó `.\run.ps1`.

## Các thư mục

- `waterbus-swing/`: ứng dụng desktop theo yêu cầu Java Swing.
- `src/`, `electron/` và các file `package*.json`: bản thử Electron/React riêng, hiện chỉ có đăng nhập và danh sách sản phẩm; không phải ứng dụng Swing ở trên.

Chi tiết API, vai trò và nghiệp vụ nhận hàng xem [`waterbus-swing/README.md`](waterbus-swing/README.md).
