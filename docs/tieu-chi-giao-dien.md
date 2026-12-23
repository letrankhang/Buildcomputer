# Tiêu chí giao diện

Dựa trên 10 nguyên tắc của Nielsen, các luật UX (Hick, Miller, Fitts) và WCAG 2.2 mức AA. Chấm ngày 23/12/2026 trên 60 trang, ở ba cỡ màn hình 1440, 360 và 320px.

Cột "Lần đầu" là kết quả trước khi sửa. Cột "Kiểm bằng" cho biết ai giữ tiêu chí này: `quality.spec.ts` chạy trong CI, "axe" và "mắt" là chấm tay.

| # | Tiêu chí | Lần đầu | Sau khi sửa | Kiểm bằng |
|---|---|---|---|---|
| **Nhận diện** | | | | |
| 1 | Mọi trang cửa hàng dùng chung kiểu tiêu đề, màu và hình minh họa | Chưa đạt: chỉ trang chủ có phong cách riêng | Đạt | mắt |
| 2 | Mỗi trang có một nút chính nổi nhất | Đạt | Đạt | mắt |
| 3 | Nút xóa, bỏ, hủy nhìn ra là nút và khác nút thường | Chưa đạt: trông như chữ thường | Đạt | mắt |
| 4 | Màu cảnh báo không đứng một mình, luôn kèm chữ | Đạt | Đạt | mắt |
| **Tìm đường** | | | | |
| 5 | Menu cho biết đang ở mục nào | Chưa đạt ở cửa hàng | Đạt | `quality.spec.ts` |
| 6 | Menu dài được chia nhóm, mỗi nhóm không quá 7 mục | Chưa đạt: quản trị có 23 mục liền nhau | Đạt: 5 nhóm | mắt |
| 7 | Trên điện thoại, menu không đẩy nội dung ra khỏi màn hình đầu | Chưa đạt: menu quản trị cao 460px, đầu trang cửa hàng tới 5 dòng | Đạt | `quality.spec.ts` (quản trị), mắt |
| 8 | Menu quản trị luôn trong tầm mắt khi cuộn trang dài | Chưa đạt | Đạt | mắt |
| 9 | Chân trang có đường tới mua hàng và hỗ trợ | Chưa đạt: chỉ có một liên kết | Đạt | mắt |
| 10 | Có đường dẫn vị trí và đường quay lại ở trang con | Đạt | Đạt | mắt |
| 11 | Tên trang trên tab đúng nội dung, kể cả trang lỗi | Chưa đạt ở trang không tìm thấy | Đạt | mắt |
| **Trạng thái** | | | | |
| 12 | Trang trống nói rõ và có nút đi tiếp | Chưa đạt ở 7 trang | Đạt | mắt |
| 13 | Đang tải, lỗi và nút thử lại đều có thông báo; thông báo không che nút khác | Chưa đạt: thông báo che nút giỏ hàng | Đạt | `reviews.spec.ts`, `invoices.spec.ts` |
| 14 | Thao tác không hoàn tác được phải xác nhận | Đạt | Đạt | mắt |
| **Biểu mẫu** | | | | |
| 15 | Mọi ô có nhãn nhìn thấy được | Đạt | Đạt | axe |
| 16 | Ô không bắt buộc được ghi rõ | Chưa đạt: ghi chú khi đặt hàng | Đạt | mắt |
| 17 | Báo lỗi ngay tại ô, nói cách sửa | Đạt | Đạt | mắt |
| 18 | Liên kết trong trang tài khoản được gom nhóm | Chưa đạt: 4 liên kết rời, cách xa nhau | Đạt | mắt |
| **Tiếp cận (WCAG 2.2 AA)** | | | | |
| 19 | Độ tương phản chữ từ 4,5:1 | Đạt | Đạt | axe |
| 20 | Đúng một tiêu đề cấp 1, không nhảy cấp | Chưa đạt ở danh mục, tìm kiếm, tin tức | Đạt | `quality.spec.ts` |
| 21 | Vùng bấm từ 24x24px | Chưa đạt: menu, đường dẫn, ô chọn | Đạt | `quality.spec.ts` |
| 22 | Tên đọc bằng máy chứa đúng chữ trên nút | Chưa đạt: "Bỏ khỏi bảng" ở trang so sánh | Đạt | axe |
| 23 | Phần ẩn với máy đọc màn hình không nhận bàn phím | Chưa đạt: biểu đồ doanh thu | Đạt | axe |
| 24 | Dùng được bằng bàn phím, thấy rõ ô đang chọn, đóng hộp thoại thì quay về nút đã mở | Chưa đạt: hộp chọn linh kiện ở Build PC | Đạt | `dialog.test.tsx`, đo khi bấm Tab |
| 25 | Có liên kết bỏ qua menu | Chưa đạt ở quản trị | Đạt | mắt |
| 26 | Tôn trọng cài đặt giảm chuyển động | Đạt | Đạt | mắt |
| **Màn hình nhỏ và tốc độ** | | | | |
| 27 | Không cuộn ngang ở 320px | Chưa đạt ở trang so sánh khi sản phẩm đang giảm giá | Đạt | `quality.spec.ts`, `reviews.spec.ts` |
| 28 | Nội dung chính hiện trong 2,5 giây trên 4G chậm | Đạt | Đạt | `shop.spec.ts` |
| **Câu chữ** | | | | |
| 29 | Nút nói đúng việc sẽ làm | Đạt | Đạt | mắt |
| 30 | Không có chữ quảng cáo sáo rỗng, không thúc ép giả | Đạt | Đạt | mắt |

## Phong cách "Bo mạch"

Lấy hình ảnh từ bo mạch máy tính: nền xanh lục của bo, chân cắm mạ vàng, đường mạch nối. Trang chủ là một tấm bo: mỗi linh kiện có một đường mạch chạy xuống chân cắm dẫn tới danh mục của nó. Các trang còn lại giữ yên tĩnh để khách đọc giá và thông số.

Màu, chữ và góc bo khai báo ở `globals.css` và `fonts.ts`. Hình máy, laptop và logo do dự án tự vẽ (`machine.tsx`, `laptop.tsx`, `logo.tsx`, `icon.svg`).

| # | Tiêu chí | Kết quả đo | Kiểm bằng |
|---|---|---|---|
| B1 | Tối đa hai họ chữ, mỗi họ một việc | Saira Semi Condensed cho tiêu đề và giá, Be Vietnam Pro cho chữ thường | `home.spec.ts` |
| B2 | Mọi màu nền lấy từ bảng màu có tên | Không có màu lạ | `home.spec.ts` (4 trang) |
| B3 | Góc bo tối đa 8px | Đạt | `home.spec.ts` (4 trang) |
| B4 | Màn hình đầu 1440x900 thấy trọn 8 chân cắm và ít nhất 90% hình máy | Chân cắm kết thúc ở 727px | `home.spec.ts` |
| B5 | Rê chuột vào chân cắm thì đường mạch của nó sáng lên | Đạt | `home.spec.ts` |
| B6 | Đầu trang chủ có tối đa 2 lời mời bấm, cao từ 44px, chỉ một nút màu vàng | 2 lời mời, 44px | đo CSS |
| B7 | Thẻ sản phẩm có thông số chính, giá và tình trạng hàng | Đủ ở 8 danh mục đã đo; PC bộ và phụ kiện không có thông số | `ShopApiTest`, đo CSS |
| B8 | Danh mục 1440x900 thấy trọn ít nhất 4 thẻ mà không cuộn | 4 thẻ | đo CSS |
| B9 | Đầu trang trên máy tính dính khi cuộn, cao không quá 104px | 101px | `home.spec.ts` (dính), đo CSS |
| B10 | Tương phản chữ từ 4,5:1 trên cả nền trắng, nền xanh và nền vàng | Không có lỗi trên 60 trang | axe |
| B11 | Logo đọc được ở 16px, có mặt ở đầu trang, chân trang, quản trị và thẻ trình duyệt | Đạt | mắt, `home.spec.ts` (biểu tượng) |
| B12 | Chuyển động chạy một lần, dưới 1,5 giây, tắt được | 1,1 giây | mắt |

Ảnh sản phẩm nên có nền trắng, tỉ lệ 4:3.

Chưa kiểm được: dùng thử với người thật và với máy đọc màn hình (NVDA, VoiceOver).
