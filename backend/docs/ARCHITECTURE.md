# Kiến trúc backend

## Bản đồ thư mục

```text
backend/
├── src/main/java/vn/drinkstore/
│   ├── DrinkStoreApplication.java  # Điểm khởi động Spring Boot
│   ├── administration/            # Tài khoản, vai trò quản trị
│   ├── auth/                      # Đăng nhập, OTP, đổi email, bootstrap admin
│   ├── billing/                   # Hóa đơn, thu/hoàn tiền, chuyển khoản QR
│   ├── catalog/                   # Danh mục công khai, sản phẩm, đánh giá
│   ├── customer/                  # Hồ sơ, địa chỉ, yêu thích
│   ├── management/                # Quản lý sản phẩm, NCC, khuyến mãi
│   ├── purchasing/                # Đặt/nhận hàng, trả NCC, công nợ
│   ├── reporting/                 # Báo cáo tồn, doanh thu, lãi sản phẩm
│   ├── sales/                     # Giỏ hàng, đơn hàng, tính voucher
│   ├── infrastructure/schema/     # Tất cả bean migration khi khởi động
│   ├── security/                  # Xác thực và phân quyền
│   └── common/                    # Lỗi, JDBC, tiện ích, audit repository
├── src/main/resources/
│   ├── application.yml            # Cấu hình qua biến môi trường
│   └── db/migrations/             # SQL được các bean migration đọc
├── database/                      # Snapshot khởi tạo và manifest ảnh
├── product-images/                # Ảnh ban đầu đóng gói vào Docker
├── scripts/                       # Chạy Java, xuất ảnh, kiểm tra giá
├── docs/                          # Tài liệu
├── compose.yaml                   # Dịch vụ API và PostgreSQL, volume
├── Dockerfile                     # Đóng gói API
└── pom.xml                        # Dependency và build Maven
```

## Quy tắc phân lớp

Giữ package theo phân hệ để đọc trọn một chức năng tại một nơi. Trong mỗi phân hệ đã chuyển đổi, Controller và Service ở gốc phân hệ, Repository nằm trong `repository/`.

```mermaid
flowchart LR
    Client[React] --> Controller
    Controller --> Service[Service: nghiệp vụ và transaction]
    Service --> Repository[Repository: SQL và khóa dòng]
    Repository --> Db[Db / JdbcTemplate]
    Db --> PostgreSQL[(PostgreSQL)]
```

| Thành phần | Trách nhiệm |
| --- | --- |
| `*Controller` | Endpoint, tham số, kiểm tra định dạng và quyền, gọi Service |
| `*Service` | Kiểm tra nghiệp vụ, điều phối, tính tiền và transaction |
| `repository/*Repository` | SQL, đọc/ghi dữ liệu, khóa dòng |
| `infrastructure/schema/*Schema` | Nâng cấp database khi khởi động |
| `common/Db` | Tiện ích JDBC, phân trang và chuyển bản ghi |
| `common/RowValues` | Đổi kiểu số/tiền trong `Map`, không truy vấn database |

Controller đã chuyển không gọi Repository hoặc JDBC. Service đã chuyển không phụ thuộc `Db`, `JdbcTemplate`, `DataSource`. Repository không gọi Service hoặc Controller.
Đặt `@Transactional` ở Service cho nghiệp vụ gồm nhiều thao tác ghi; các Repository tham gia cùng giao dịch. Giữ nguyên thứ tự khóa đơn, thanh toán, sản phẩm và trigger tồn kho.

## Phạm vi đã tách lớp

| Phân hệ | Luồng đã tách |
| --- | --- |
| `catalog` | Danh sách/chi tiết sản phẩm, danh mục, thương hiệu, khuyến mãi, đánh giá, tùy chọn checkout |
| `reporting` | Sản phẩm cho nhân viên, chi tiết tồn, nhập hàng, doanh thu, trạng thái đơn, khuyến mãi, giấy tờ, lãi sản phẩm |
| `sales` | Giỏ hàng, đặt đơn, tính voucher khi đặt hàng |
| `billing` | Hóa đơn, thu COD, hoàn tiền thủ công qua `BillingService` |
| `common` | Audit dùng bởi các Service đã tách |

Các phần còn dùng SQL trực tiếp và cần tách dần khi phát triển tiếp: `auth`, `security`, `administration`, `customer`, `management`, `purchasing`, `BankTransferService`, `PaymentEvents`, `ProductMediaController`.
Không coi toàn bộ backend đã hoàn tất tách Repository. Không tạo lớp trung gian chỉ để đổi tên SQL thành nghiệp vụ.

## Đọc một chức năng

- Xem catalog: `CatalogController.products` → `CatalogService.products` → `CatalogRepository.products`.
- Lãi sản phẩm: `ProductFinanceController.products` → `ProductFinanceService.products` → `ProductFinanceRepository.products`.
- Xác nhận đơn: `SalesController.transition` → `OrderService.transition` → các Repository đơn, thanh toán, tồn kho.
- Xem hóa đơn: `BillingController.staffInvoice` → `BillingService.invoice` → `OrderRepository` và `BillingRepository`.

`BankTransferConfig` là cấu hình ngân hàng dùng chung cho checkout và thanh toán, bao gồm chuẩn hóa khoảng trắng và điều kiện bật chuyển khoản.
Ứng dụng hiện dùng JDBC với `Map`/projection, không dùng JPA. Các record trong package `domain` cũ không có nơi sử dụng đã được bỏ cùng hàm `Db.entity` không có caller. Đối chiếu bảng/cột bằng snapshot SQL và migration thực tế.

## Migration và vận hành

Spring quét `infrastructure/schema` từ package gốc `vn.drinkstore`. Tên bean không đổi khi chuyển package, nên các quan hệ `@DependsOn` được giữ nguyên.
Migration có thể được database cũ cần đến dù snapshot mới đã chứa thay đổi đó; không xóa chỉ vì thấy SQL đã tồn tại trong snapshot. Không đổi mã phiên bản hoặc thứ tự nâng cấp như một thao tác dọn code.

Không đổi endpoint, JSON hoặc schema database trong lần sắp xếp này. Build lại API để chạy mã mới; xem [README](../README.md) về môi trường, database và ảnh.
