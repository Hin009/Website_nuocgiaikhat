# Phạm vi backend

Nguồn đối chiếu cấu trúc dữ liệu là file hoàn chỉnh `database/beverage_store_13UC_HOAN_CHINH.sql` và các migration trong `infrastructure/schema`, `src/main/resources/db/migrations`. Snapshot ngày 11/12/2026 có 58 bảng sau migration; các migration mới về sau có thể bổ sung cấu trúc.

Các chức năng hiện có: xác thực và phân quyền, OTP đặt lại mật khẩu/đổi email, catalog và quy cách, giỏ hàng/đơn online, hồ sơ/địa chỉ/yêu thích/đánh giá, quản lý sản phẩm và ảnh, điều chỉnh tồn có lịch sử, nhà cung cấp, khuyến mãi, đặt/nhận hàng nhiều đợt, trả NCC, công nợ, hóa đơn, COD, chuyển khoản QR và báo cáo.

Chuyển khoản được xác nhận thủ công: khách xác nhận đã chuyển, quản trị kiểm tra tiền trước khi xác nhận đơn. Các bảng thanh toán cũ trong snapshot được giữ để bảo toàn lịch sử. Chưa cung cấp quy trình POS mới qua API dù SQL có hàm liên quan.

Xem [API](API.md), [kiến trúc và phạm vi tách lớp](ARCHITECTURE.md), [chạy backend](../README.md).
