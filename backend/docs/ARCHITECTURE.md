# Kiến trúc 3 lớp — đợt chuyển đổi đầu tiên

Dự án đang chuyển từng phân hệ sang kiến trúc 3 lớp. Đợt đầu áp dụng cho giỏ hàng, đặt đơn, tính voucher khi đặt hàng, hóa đơn, thu tiền và hoàn tiền thủ công. Chưa coi toàn bộ backend đã hoàn tất chuyển đổi.

## Ba lớp và trách nhiệm

| Lớp | Thành phần | Trách nhiệm |
| --- | --- | --- |
| Giao tiếp / trình bày | React và REST Controller | Nhận thao tác, kiểm tra định dạng đầu vào, kiểm tra quyền ở endpoint, gọi Service và trả kết quả |
| Nghiệp vụ | Các lớp `*Service` | Tính tiền, kiểm tra trạng thái, điều phối đặt hàng, thanh toán, áp dụng voucher và quản lý transaction |
| Truy cập dữ liệu | Các lớp trong package `repository` | Chứa SQL, truy vấn, ghi dữ liệu và thực hiện khóa dòng trên PostgreSQL |

PostgreSQL là nơi lưu trữ dữ liệu; bản thân database không thay thế cho lớp truy cập dữ liệu trong mã nguồn. MVC là cách phân chia khác; phần backend này được trình bày theo kiến trúc 3 lớp.

```mermaid
flowchart LR
    UI[React] --> Controller[REST Controller]
    Controller --> Service[Service: nghiệp vụ và transaction]
    Service --> Repository[Repository: SQL và khóa dữ liệu]
    Repository --> Db[Db / JdbcTemplate]
    Db --> PostgreSQL[(PostgreSQL)]
```

`Db` tiếp tục là công cụ JDBC dùng chung phía dưới Repository. Service đã chuyển đổi không phụ thuộc vào `Db`, `JdbcTemplate` hoặc `DataSource`. `RowValues` chỉ đổi kiểu số/tiền trong các bản ghi `Map`, không mở kết nối hay truy vấn dữ liệu.

## Cấu trúc đã chuyển đổi

```text
vn.drinkstore
├── sales
│   ├── SalesController.java
│   ├── OrderService.java
│   ├── CartService.java
│   ├── PromotionService.java
│   └── repository
│       ├── OrderRepository.java
│       ├── CartRepository.java
│       └── PromotionRepository.java
├── billing
│   ├── BillingController.java
│   ├── BillingService.java
│   └── repository
│       └── BillingRepository.java
└── common
    ├── Db.java
    ├── RowValues.java
    └── repository
        └── AuditRepository.java
```

Giữ cách chia package theo phân hệ; không cần gom toàn bộ Controller, Service và Repository vào ba thư mục lớn. Ranh giới lớp được thể hiện bằng trách nhiệm và chiều phụ thuộc.

## Ví dụ luồng xử lý

### Xem danh sách đơn

`GET /api/v1/staff/orders` → `SalesController.all()` → `OrderService.listStaff()` → `OrderRepository.listStaff()` → PostgreSQL.

Controller không chứa SQL và không gọi Repository trực tiếp. Điều kiện lọc SQL và phân trang được xử lý trong Repository; dữ liệu trả về giữ cấu trúc API hiện tại.

### Xác nhận đơn

`SalesController.transition()` gọi `OrderService.transition()`. Service kiểm tra quyền và trạng thái, xác nhận khoản chuyển tiền, kiểm tra voucher, yêu cầu Repository khóa tồn kho và lưu giá vốn, sau đó đổi trạng thái đơn và phát hành hóa đơn.

`@Transactional` nằm tại Service để tất cả các lời gọi Repository tham gia cùng một giao dịch. Không chuyển transaction xuống từng thao tác Repository. Khóa đơn, khóa thanh toán, thứ tự khóa sản phẩm và trigger cập nhật tồn kho được giữ nguyên.

### Xem hóa đơn

`BillingController.staffInvoice()` → `BillingService.invoice()` → `OrderRepository` và `BillingRepository`.

Service giữ các điều kiện: đơn phải hoàn thành, hóa đơn phải đã thanh toán và có giao dịch thành công khi xem từ trang quản lý. Repository chỉ thực hiện truy vấn. Tiền giảm giá, phí vận chuyển và tổng thanh toán lấy từ bản ghi hóa đơn đã lập.

## Phạm vi còn lại

Các phân hệ sau chưa hoàn tất tách Repository trong đợt này:

- Catalog và quản lý sản phẩm, danh mục, nhà cung cấp, chiến dịch khuyến mãi.
- Nhập hàng và trả nhà cung cấp.
- Tài khoản, hồ sơ khách hàng và xác thực/phân quyền.
- Báo cáo, QR chuyển khoản và thông báo/sự kiện thanh toán.

`PromotionService` đã tách phần tính voucher phục vụ đặt hàng; màn hình quản lý chiến dịch trong `ManagementService` vẫn thuộc phần chuyển đổi tiếp theo. Các lớp `*Schema` là tác vụ khởi tạo/migration, cần giữ riêng với luồng xử lý yêu cầu.

## Kiểm thử

Chạy tại `backend/`:

```powershell
.\mvnw.cmd test
```

Các kiểm thử bổ sung:

- `ThreeLayerArchitectureTest`: kiểm tra Controller/Service đã chuyển không chứa SQL hay phụ thuộc JDBC; Controller không gọi Repository; Repository không phụ thuộc Service/Controller; các phương thức ghi vẫn giữ transaction ở Service.
- `OrderServiceTest`: quyền xem chi tiết và giá vốn, tính lặp an toàn của checkout, chặn xác nhận khi số tiền chuyển khoản không khớp.
- `BillingInvoiceTest`: kiểm tra quyền xem và số tiền hóa đơn thông qua Repository giả lập.
- `BillingPaymentTest`: thứ tự khóa đơn trước thanh toán, điều kiện thu COD, chống thu lặp và số tiền hoàn.

Kiểm thử tích hợp cần PostgreSQL riêng và biến `BACKEND_TEST_DB_URL`, `BACKEND_TEST_DB_USER`, `BACKEND_TEST_DB_PASSWORD`; xem hướng dẫn trong README backend. Các ca tích hợp chạy qua Spring và Repository thật, bao gồm trigger tồn kho và rollback giao dịch. Không dùng database đang vận hành để chạy kiểm thử.

Không thay đổi endpoint, cấu trúc JSON, giao diện hoặc schema database trong đợt tách lớp này. Đây là thay đổi mã nguồn; container API đang chạy chỉ nhận phiên bản mới sau khi được build và khởi động lại.
