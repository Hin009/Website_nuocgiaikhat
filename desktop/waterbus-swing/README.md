# WaterBus Desktop (Java Swing)

Ứng dụng desktop Java 21 + Swing, Maven, MVC. Ứng dụng gọi REST API Spring Boot đang có; không mở kết nối PostgreSQL, không tạo database riêng và không lưu mật khẩu/token trong mã nguồn. Token tồn tại trong bộ nhớ phiên và được xóa khi đăng xuất hoặc hết hạn.

## Chạy trên Windows

1. Khởi động backend như hướng dẫn ở `../../backend/README.md` (mặc định `http://127.0.0.1:8080/api/v1`).
2. Cài JDK 21 trở lên. Dự án dùng Maven Wrapper có sẵn trong backend.
3. Mở PowerShell tại `desktop/waterbus-swing` rồi chạy:

```powershell
..\..\backend\mvnw.cmd clean package
.\run.ps1
```

`run.ps1` chọn bản mới nhất giữa `waterbus-desktop-0.1.0.jar` và `waterbus-desktop-updated.jar` trong `target`. Khi đang mở ứng dụng cũ, đóng cửa sổ đó và chạy lại `run.ps1` để nhận giao diện mới.

Nếu backend ở máy/địa chỉ khác, cấu hình trước khi chạy:

```powershell
$env:WATERBUS_API_BASE_URL = "http://localhost:8080/api/v1"
.\run.ps1
```

## Vai trò và nghiệp vụ

- Admin: sản phẩm, điều chỉnh tồn kho, nhà cung cấp, đơn nhập, nhân viên, doanh thu.
- Mã khuyến mãi có màn hình riêng theo bố cục web admin: tìm kiếm, bộ lọc trạng thái, thông tin giảm giá/thời gian/phạm vi/lượt dùng, thao tác trên từng dòng và hộp thoại chọn đối tượng bằng tên. Trạng thái hiển thị tính cả thời gian hiệu lực và giới hạn lượt dùng.
- Các bộ lọc dùng nút xanh “Lọc”. Nhập từ khóa hoặc đổi lựa chọn chỉ chuẩn bị điều kiện; bấm “Lọc” mới áp dụng. Chuyển trang kết quả và tải lại dữ liệu giữ điều kiện đã áp dụng. Hộp thoại giữ một dấu X trên thanh tiêu đề Windows.
- Hộp thoại xem/chỉnh sửa có kích thước gọn theo nội dung và giới hạn theo màn hình; biểu mẫu dài cuộn riêng, nút Lưu/Hủy luôn ở dưới. Lịch sử khách hàng có thông tin liên hệ gọn, bảng cuộn giữ tiêu đề, trạng thái dễ đọc và mã đơn rút ngắn có thể bấm để sao chép đầy đủ.
- Các trang sản phẩm, loại sản phẩm, nhà cung cấp, khách hàng, tài khoản và hồ sơ nhân viên dùng tiêu đề, bộ lọc phía trên bảng, phân trang 7 dòng và nút thao tác tại từng dòng. Bảng rộng cuộn ngang; bộ lọc và thẻ thống kê tự xuống hàng khi thu nhỏ cửa sổ.
- Thanh đầu trang chỉ hiển thị tên trang hiện tại. Nút cạnh tên trang thu gọn thanh bên từ 240 xuống 80 px, giữ các biểu tượng và tên gợi ý khi rê chuột; bấm lại để mở rộng. Mục đang chọn và các thao tác vẫn được giữ nguyên.
- Sản phẩm có ảnh thu nhỏ, sửa tồn kho kèm lý do, xem lịch sử điều chỉnh và hạn sử dụng theo lô. Nhà cung cấp chọn sản phẩm bằng tên, không nhập ID.
- Nhập sản phẩm từ `.xlsx`: tải file mẫu, xem trước và kiểm tra tối đa 200 dòng trước khi lưu. Sản phẩm mới có tồn kho bằng 0. Chức năng đọc/ghi Excel dùng OOXML, không yêu cầu cài Microsoft Excel.
- Báo cáo có kỳ ngày/tháng/năm/toàn bộ, tìm kiếm theo tên/SKU, sắp xếp số đúng giá trị, xuất `.xlsx` theo thứ tự đang xem và in/lưu PDF qua hộp thoại máy in của hệ điều hành.
- Nhận hàng có một hộp thoại kiểm đủ số giao, hàng lỗi, lý do, NSX/HSD và giá thực tế. Ngày sản phẩm và xác nhận nhập kho đặt ngay tại từng phiếu; phiếu thiếu NSX/HSD chưa được xác nhận.
- Nhân viên: tra cứu sản phẩm/tồn, xử lý đơn bán, lập phiếu nhận và xác nhận nhập theo quyền API.
- Phiếu nhận nhập số lượng giao và hàng lỗi riêng. Payload gửi hàng đạt vào `quantity = giao - lỗi`, số hàng lỗi vào `rejectedQuantity`; chỉ hàng đạt được nhập tồn sau khi xác nhận phiếu.
- Tìm kiếm và lọc ngày/tháng/năm ở danh sách hiện lọc trên các trang dữ liệu tải từ API. API danh sách đơn bán/đơn nhập/phiếu nhập chưa có bộ lọc phía server.
- API hiện có chưa cung cấp bán hàng POS tại quầy; màn hình đơn bán dùng luồng đơn online `/staff/orders`.
- API tạo đơn NCC hiện đưa đơn mới sang `DA_DUYET`; có thể nhận hàng từ danh sách đơn chờ nhận. Backend không cung cấp endpoint sửa dòng hàng của đơn đã tạo.

## Cấu trúc MVC

- `app/`: điểm khởi chạy và cấu hình địa chỉ API.
- `controller/`: đăng nhập và điều phối logic giao diện.
- `model/`: phiên đăng nhập và mô hình dữ liệu.
- `service/`: HTTP client, Bearer token và phân trang API.
- `view/`: các màn hình Swing tiếng Việt.

## Ghi chú bảo mật

Chỉ nhập thông tin đăng nhập trong màn hình. Không commit file `.env`, mật khẩu hay access token. Backend kiểm tra quyền cho từng API; nếu thiếu quyền, Desktop hiển thị lỗi API thay vì tự bỏ qua kiểm tra đó.
