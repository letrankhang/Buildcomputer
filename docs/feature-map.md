# Bản đồ tính năng

Mỗi tính năng nhìn từ phía người dùng. Chạy test của một tính năng: `/verify-feature <mã>`, hoặc `bash infra/verify-feature.sh <mã>`.

Thêm tính năng mới thì thêm một dòng ở đây và gắn tag `@<mã>` cho test. `npm test` báo lỗi khi bảng này và các test không khớp nhau.

| Mã | Tính năng | Đường đi | Kết quả mong đợi | File test |
|---|---|---|---|---|
| `nen-tang` | Mở website | Vào `/`, một trang không tồn tại, `/admin` | Trang hiện đúng ở 360px và 1280px, trang lạ báo 404 tiếng Việt, cổng nội bộ bị chặn | `smoke.spec.ts` |
| `dang-ky` | Đăng ký tài khoản | `/dang-ky` → điền form → nhập mã 6 số từ email | Đăng nhập luôn và về trang chủ; email đã có tài khoản thì được báo ngay | `account.spec.ts` |
| `quen-mat-khau` | Đặt lại mật khẩu | `/dang-nhap` → "Quên mật khẩu?" → nhập email, mã và mật khẩu mới | Đăng nhập được bằng mật khẩu mới; mọi thiết bị cũ bị đăng xuất | `account.spec.ts` |
| `dang-nhap` | Đăng nhập, đăng xuất | `/dang-nhap` → email, mật khẩu | Phiên còn sau khi tải lại ở nhiều tab; đăng xuất ở một tab thì mọi tab thoát; sai 5 lần phải chờ 15 phút | `auth.spec.ts` |
| `tai-khoan` | Hồ sơ và sổ địa chỉ | `/tai-khoan` → sửa hồ sơ, thêm, sửa, xóa địa chỉ | Chưa đăng nhập thì được đưa tới trang đăng nhập rồi quay lại; luôn có đúng một địa chỉ mặc định; không mất địa chỉ nào | `profile.spec.ts`, `address-book.spec.ts` |
| `quan-ly-tai-khoan` | Admin quản lý tài khoản và quyền | `/admin/tai-khoan` → thêm nhân viên, mở một tài khoản, cấp quyền, khóa | Nhân viên tự đặt mật khẩu qua email; chỉ thấy mục mình có quyền; bị khóa thì bị đăng xuất ngay | `admin-users.spec.ts` |
| `nhat-ky` | Admin xem nhật ký hệ thống | `/admin/nhat-ky` → lọc theo người làm, hành động, ngày | Thấy đúng thao tác vừa làm, ai làm, giá trị trước và sau; người không có quyền không xem được | `admin-audit.spec.ts` |
| `danh-muc` | Admin khai báo danh mục, thương hiệu, thông số | `/admin/danh-muc`, `/admin/danh-muc/<id>`, `/admin/thuong-hieu` | Mục đang hiện có trong API công khai; thêm socket ở CPU thì Mainboard cũng có; không xóa được thông số PC Builder cần | `admin-catalog.spec.ts` |
| `san-pham` | Admin đăng bán sản phẩm | `/admin/san-pham` → thêm sản phẩm, thêm biến thể kèm giá và thông số, tải ảnh, hiện trên website | Thiếu thông số thì báo đúng ô; giá khuyến mãi chỉ có hiệu lực trong thời gian đã chọn; chưa có biến thể thì không hiện được; tệp giả ảnh bị từ chối, đổi được thứ tự ảnh | `admin-products.spec.ts` |
| `kho` | Nhân viên kho nhập, xuất, kiểm kê | `/admin/phieu-kho` → lập phiếu, duyệt; `/admin/kho` → tồn, ngưỡng báo, lịch sử; `/admin/nha-cung-cap` | Tồn chỉ đổi khi phiếu được duyệt và bằng tổng biến động; hàng có bảo hành thiếu serial thì không duyệt được phiếu xuất | `admin-inventory.spec.ts` |
| `cua-hang` | Khách tìm và xem sản phẩm | `/` → danh mục, bộ lọc, ô tìm kiếm → `/san-pham/<đường dẫn>` | Tìm không dấu ra sản phẩm; tắt JavaScript vẫn có tên, giá, mô tả; đổi đường dẫn thì chuyển hướng; ẩn thì trả 404; LCP không quá 2,5 giây trên 4G giả lập | `shop.spec.ts` |
| `gio-hang` | Khách gom hàng vào giỏ, Admin đặt phí giao | `/san-pham/<đường dẫn>` → thêm vào giỏ; `/gio-hang` → đổi số lượng, xem phí giao; `/admin/phi-giao-hang` | Giỏ còn sau khi tải lại trang và sau khi đăng ký; không vượt quá tồn; tỉnh chưa có phí thì báo rõ | `cart.spec.ts` |
| `dat-hang` | Khách đặt hàng | `/gio-hang` → `/dat-hang` → chọn địa chỉ, cách thanh toán, hóa đơn → `/don-hang/<mã>` | Bấm hai lần chỉ có một đơn; giá đổi thì phải xác nhận lại; chuyển khoản hiện đủ số tài khoản, số tiền, nội dung; đặt xong giỏ trống | `checkout.spec.ts` |
| `xu-ly-don` | Nhân viên xử lý đơn, khách theo dõi và hủy đơn | `/admin/don-hang` → mở đơn → xác nhận, xuất kho và giao, đã nhận tiền, hoàn thành; `/don-hang` → mở đơn, hủy | Thiếu serial thì không giao được; tồn giảm đúng khi giao và trả lại khi hủy; chưa thu tiền thì không hoàn thành được; tải được phiếu PDF; khách thấy trạng thái mới | `order-processing.spec.ts` |
| `van-hanh` | Admin xem doanh thu và sửa thông tin cửa hàng | `/admin` → số liệu hôm nay, việc cần làm, biểu đồ; `/admin/cau-hinh` → sửa liên hệ, tài khoản ngân hàng | Doanh thu tăng đúng bằng tiền hàng khi đơn hoàn thành; hotline mới hiện ở cuối trang; header bảo mật có đủ và trang không báo lỗi CSP | `operations.spec.ts` |
| `build-pc` | Khách dựng cấu hình PC | `/build-pc` → chọn Mainboard, chọn CPU khác socket → bấm "Xem Mainboard thay thế" | Danh sách mặc định chỉ có linh kiện hợp; lỗi nêu tên hai socket; tổng tiền và công suất đúng; tải lại trang vẫn còn cấu hình | `builder.spec.ts` |
| `cau-hinh` | Khách lưu, chia sẻ, mua cả bộ và xem cấu hình gợi ý | `/build-pc` → "Lưu cấu hình"; `/cau-hinh` → chia sẻ, thêm cả bộ vào giỏ; `/goi-y-cau-hinh` → chọn nhu cầu, ngân sách | Đăng nhập xong vẫn còn cấu hình đang dựng; trang chia sẻ không có tên người tạo; giỏ có đủ mọi món; mẫu vượt ngân sách không được gợi ý | `saved-builds.spec.ts` |
