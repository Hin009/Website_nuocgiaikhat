# Backend cửa hàng nước giải khát

Java 21+, Spring Boot 3.4.4, PostgreSQL 16. API gốc: `http://localhost:8080/api/v1`.

## Bắt đầu đọc code

Đọc [kiến trúc và bản đồ thư mục](docs/ARCHITECTURE.md), sau đó xem [hợp đồng API](docs/API.md).
Điểm khởi động là `src/main/java/vn/drinkstore/DrinkStoreApplication.java`.

Code chia theo phân hệ. Trong phân hệ đã tách lớp, đi theo thứ tự **Controller → Service → repository**:

- Controller: endpoint, tham số và quyền truy cập.
- Service: quy tắc nghiệp vụ, điều phối và transaction.
- Repository: SQL, truy vấn và khóa dữ liệu.
- `infrastructure/schema`: migration chạy khi khởi động; không đặt nghiệp vụ API ở đây.
- `security`: token, xác thực request và phân quyền.
- `common`: lỗi API, tiện ích dùng chung và JDBC.

Catalog, báo cáo, giỏ hàng, đặt đơn, tính voucher và hóa đơn đã có ba lớp. Các phân hệ còn lại vẫn có SQL trong Service hoặc Controller; xem phạm vi cụ thể trong tài liệu kiến trúc.

## Chạy bằng Docker

Chạy các lệnh sau tại `backend/`. Nếu chưa có `.env`:

```powershell
Copy-Item .env.example .env
```

Đặt `DB_PASSWORD` và `BOOTSTRAP_ADMIN_PASSWORD` trong `.env` (mật khẩu admin gồm 12–72 ký tự ASCII), rồi:

```powershell
docker compose up -d --build
docker compose ps
docker compose logs -f api
```

Kiểm tra `GET http://localhost:8080/api/v1/health`. PostgreSQL từ máy host: `localhost:15432`; API trong Docker dùng `db:5432`.
Đăng nhập bằng `POST /api/v1/auth/login` với `{email,password}`. Email admin lấy từ `BOOTSTRAP_ADMIN_EMAIL` (mặc định `admin@example.com`). Bootstrap chỉ tạo admin khi chưa có, không đổi mật khẩu tài khoản đã tồn tại.

Sau khi sửa code, chạy lại `docker compose up -d --build`. Giữ `.env` và các volume hiện có.

## Chạy Java trên máy

Cần JDK 21+. Khởi động PostgreSQL, rồi chạy script đọc cấu hình `.env`:

```powershell
docker compose up -d db
.\scripts\run.ps1
```

Đóng gói: `.\scripts\run.ps1 -Package`. Chạy từ IDE hoặc `java -jar` cần tự đặt các biến môi trường trong `.env.example`.
Cấu hình Spring nằm tại `src/main/resources/application.yml`; cấu hình dịch vụ Docker tại `compose.yaml`.

## Đóng gói và kiểm tra khởi động

```powershell
.\mvnw.cmd package
Invoke-RestMethod http://localhost:8080/api/v1/health
```

File chạy được tạo tại `target/drink-store-api-0.1.0.jar`. `target/` là kết quả build, Maven tự tạo lại.

## Database và migration

[`database/beverage_store_13UC_HOAN_CHINH.sql`](database/beverage_store_13UC_HOAN_CHINH.sql) là file database hoàn chỉnh duy nhất, xuất từ PostgreSQL đang chạy ngày 11/12/2026 sau migration. File gồm 58 bảng cùng dữ liệu, hàm, view, bộ đếm ID, khóa, chỉ mục và 17 trigger nghiệp vụ. Đầu file có bản đồ tìm theo chức năng; mỗi INSERT ghi rõ tên cột. Đây là dữ liệu riêng, gồm khách hàng, hash mật khẩu và phiên xác thực; không đưa snapshot lên kho công khai.

Khôi phục vào database trống bằng `psql -X -v ON_ERROR_STOP=1 -U <user> -d <database> -f database/beverage_store_13UC_HOAN_CHINH.sql` hoặc Docker init. File có lệnh riêng của psql, không chạy trực tiếp toàn bộ bằng Query Tool của pgAdmin. Dữ liệu lịch sử được giữ theo nguồn xuất; khôi phục thành công không thay thế đối soát nghiệp vụ.

Compose chỉ tự nạp snapshot khi volume database còn trống. Không nạp lại SQL khởi tạo hoặc xóa volume để cập nhật code.
Với database đã có, các bean `*Schema` trong `infrastructure/schema` thực hiện nâng cấp khi ứng dụng khởi động. Giữ nguyên tên bean, `@DependsOn`, mã phiên bản, khóa advisory và SQL khi di chuyển mã nguồn. Các file SQL được một số bean đọc nằm tại `src/main/resources/db/migrations`.

Snapshot giữ các bảng lịch sử của cổng thanh toán cũ; ứng dụng hiện dùng COD và chuyển khoản QR. Tài khoản admin sau khôi phục giữ mật khẩu của database nguồn.

## Ảnh sản phẩm

`product-images/` chứa bộ ảnh đóng gói cùng Docker; `database/product-images-manifest.json` ghi dung lượng và SHA-256. Docker sao chép bộ ảnh vào volume `product_images` khi volume mới được tạo. Ảnh tải lên sau này nằm trong volume tại `/app/uploads`.

Với volume đã có nhưng thiếu ảnh, bổ sung bằng:

```powershell
docker compose cp ./product-images/. api:/app/uploads/
```

Lệnh này chép đè file trùng tên. Khi chạy Java trên máy, sao chép ảnh vào `uploads/` hoặc đặt `UPLOAD_DIR`.
Sau khi thay ảnh trong ứng dụng, xuất lại ảnh bằng Python 3:

```powershell
python scripts/export-product-images.py
```

Script tự tạo lại `.tools/` để lưu bản sao ảnh khi xuất; có thể xóa các bản sao cũ sau khi đồng bộ. Script kiểm tra ảnh theo database rồi cập nhật ảnh và manifest. Nếu dữ liệu sản phẩm đổi, cần xuất lại SQL tương ứng. Sao lưu database cùng volume ảnh.

## Tài liệu liên quan

- [Hợp đồng API](docs/API.md), [client của frontend](../frontend/src/services/api.js).
- [Chuyển khoản QR](docs/BANK_TRANSFER.md): cấu hình ngân hàng và quy trình xác nhận thủ công.
- [Email OTP](docs/GMAIL_OTP.md): cấu hình gửi email.
- [Phạm vi nghiệp vụ](docs/PHAM_VI.md), [kết nối frontend](docs/FRONTEND.md).
