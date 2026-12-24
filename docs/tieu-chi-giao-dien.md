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

## Phong cách "Phòng trưng bày"

Trang trắng như phòng trưng bày: hình máy và ảnh sản phẩm mang màu, chữ đen gọn, màu xanh dương chỉ dành cho liên kết và hành động chính. Dải trắng xen dải xám nhạt `#f5f5f7`; thẻ phẳng, bo 28px, không đổ bóng.

Màu, cỡ chữ và góc bo khai báo ở `globals.css`, font ở `fonts.ts`. Hình máy, laptop và logo do dự án tự vẽ (`machine.tsx`, `laptop.tsx`, `logo.tsx`, `icon.svg`).

Đo ngày 24/12/2026 trên 25 trang cửa hàng và quản trị, ở 1440 và 360px.

| # | Tiêu chí | Kết quả đo | Kiểm bằng |
|---|---|---|---|
| P1 | Một họ chữ, độ đậm tối đa 600 | Inter, 400 đến 600 | `home.spec.ts` (họ chữ), đo CSS |
| P2 | Tiêu đề trang chủ 80px, giãn dòng 84px, giãn chữ -1,2px; chữ thường 17px, giãn chữ -0,374px | Đúng từng số ở 1440px | đo CSS |
| P3 | Mọi màu nền lấy từ bảng màu có tên | Không có màu lạ | `home.spec.ts` (4 trang) |
| P4 | Góc bo chỉ gồm 10, 20, 28px và bo tròn hẳn cho nút, ô tìm kiếm; ô nhập, ô chọn và nhãn danh mục bo 10px để mép trái thẳng với tiêu đề | Đạt | `home.spec.ts` (4 trang) |
| P5 | Không đổ bóng, không nền chuyển màu | Đạt; hình vẽ máy và laptop được phép có chuyển sắc | `home.spec.ts` (4 trang) |
| P6 | Nền xanh chỉ dành cho hành động chính, nút Chat và tin của mình; nút phụ là viền xám, nền trong | Đạt | mắt |
| P7 | Nhãn giảm giá là chữ cam trần, không có nền | Đạt | mắt |
| P8 | Màn hình đầu 1440x900 thấy trọn 8 linh kiện và ít nhất 90% hình máy | Đạt | `home.spec.ts` |
| P9 | Chỉ vào một linh kiện thì các món khác mờ đi | Đạt | `home.spec.ts` |
| P10 | Đầu trang trên máy tính là một hàng, dính khi cuộn | 49px | `home.spec.ts` (dính), đo CSS |
| P11 | Thẻ sản phẩm có thông số chính, giá và tình trạng hàng; thấy trọn 4 thẻ ở 1440x900 | Đạt | mắt |
| P12 | Tương phản chữ từ 4,5:1 | Không có lỗi trên 4.592 đoạn chữ | đo CSS |
| P13 | Không cuộn ngang ở 360px | Đạt | đo CSS, `quality.spec.ts` (320px) |

Ảnh sản phẩm nên có nền trắng, tỉ lệ 4:3.

Chưa kiểm được: dùng thử với người thật và với máy đọc màn hình (NVDA, VoiceOver).
