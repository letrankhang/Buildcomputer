---
type: epic
title: "Khách tìm và xem sản phẩm, Google đọc được trang"
parent: "initiative-buildcomputer"
covers: [E07]
okrs: [OKR-1]
invariants: [INV-3, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Khách tìm và xem sản phẩm, Google đọc được trang

## Description

S07, giai đoạn 1, cỡ L. Chức năng: KH-05, KH-06, KH-07, KH-08, KH-09, LT-03, LT-05.

## Outcome

Khách tìm không dấu, lọc theo thông số và xem đúng giá, tình trạng hàng trên trang tải nhanh.

## OKRs

| ID | Measure | Baseline | Passable | Good | Excellent | How Measured | Owning Stories |
| --- | --- | --- | --- | --- | --- | --- | --- |
| OKR-1 | Nội dung chính của trang cửa hàng hiện ra (LCP) | chưa đo | 2,5 giây hoặc ít hơn trên 4G | chưa đặt | chưa đặt | Đo với cấu hình 4G giả lập | S4 |

## Invariants

- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E07-REQ-01 — Danh sách theo danh mục:** WHEN khách mở một danh mục, website phải hiện sản phẩm đang bán của danh mục đó và các danh mục con, kèm giá và tình trạng hàng.
- **E07-REQ-02 — Lọc:** WHEN khách chọn thương hiệu, khoảng giá hoặc thông số, website phải chỉ hiện sản phẩm có biến thể khớp mọi nhóm đã chọn.
- **E07-REQ-03 — Sắp xếp:** WHEN khách chọn cách sắp xếp, website phải xếp theo mới nhất, giá tăng hoặc giá giảm.
- **E07-REQ-04 — Tìm kiếm:** WHEN khách tìm theo tên, mã hoặc thương hiệu, có dấu hoặc không dấu, website phải trả sản phẩm chứa mọi từ đã nhập.
- **E07-REQ-05 — Gợi ý:** WHILE khách đang gõ, ô tìm kiếm phải gợi ý tối đa 8 sản phẩm và dùng được bằng bàn phím.
- **E07-REQ-06 — Chi tiết:** WHEN khách mở một sản phẩm, website phải hiện ảnh, thông số, giá, bảo hành và tình trạng của từng biến thể.
- **E07-REQ-07 — Tình trạng hàng:** API phải trả còn hàng, hết hàng hoặc sắp về, và không trả số lượng tồn.
- **E07-REQ-08 — Sản phẩm ẩn:** IF sản phẩm bị ẩn hoặc danh mục bị ẩn, THEN website phải trả 404.
- **E07-REQ-09 — Đọc được không cần JavaScript:** Trang danh mục và chi tiết phải có tên, giá, mô tả trong HTML do máy chủ trả về, và hiện nội dung chính trong 2,5 giây trên 4G (OKR-1).
- **E07-REQ-10 — Đổi đường dẫn:** WHEN khách mở đường dẫn cũ của sản phẩm, website phải chuyển hướng vĩnh viễn tới đường dẫn mới.
- **E07-REQ-11 — Dữ liệu cho máy tìm kiếm:** Trang cửa hàng phải có tiêu đề, mô tả, canonical, JSON-LD, sitemap và robots.
- **E07-REQ-12 — Làm mới:** WHEN sản phẩm, giá, ảnh hoặc danh mục đổi, hệ thống phải bỏ bản lưu của website; nếu bước này lỗi thì trang tự mới sau tối đa 60 giây.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Khách xem danh mục, lọc và sắp xếp | E07-REQ-01, E07-REQ-02, E07-REQ-03 | INV-3, INV-8, INV-10 | - |
| **S2** | Khách tìm sản phẩm không cần gõ dấu | E07-REQ-04, E07-REQ-05 | INV-3, INV-8, INV-10 | - |
| **S3** | Khách xem chi tiết và tình trạng hàng | E07-REQ-06, E07-REQ-07, E07-REQ-08 | INV-3, INV-8, INV-10 | - |
| **S4** | Google đọc được trang và luôn thấy giá mới | E07-REQ-09, E07-REQ-10, E07-REQ-11, E07-REQ-12 | INV-3, INV-8, INV-10 | OKR-1 |

## Done when

- HTML trả về đã có tên, giá, mô tả khi tắt JavaScript.
- Tìm "man hinh" ra "Màn hình".
- LCP không quá 2,5 giây với cấu hình 4G giả lập (OKR-1).

## Boundaries

- Ngoài phạm vi: so sánh, yêu thích, đánh giá; thuộc epic-s17-danh-gia.
- Ngoài phạm vi: banner và tin tức; thuộc epic-s20-noi-dung.
- Touch point: nút thêm vào giỏ trên trang chi tiết; chủ quản: epic-s08-gio-hang.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S07, frontend, dulieu
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-05, KH-06, KH-07, KH-08, KH-09, LT-03, LT-05

## Notes

- Open question: Sắp xếp theo "độ phổ biến" và "bán chạy" (KH-08) tính bằng gì khi chưa có đơn hàng?
- Assumption: Chưa có đơn hàng nên chưa có sắp xếp theo bán chạy và độ phổ biến; bổ sung khi có số liệu bán.
- Assumption: Chuyển hướng dùng mã 308 của Next.js, máy tìm kiếm coi như 301.
- Assumption: Danh mục đã được website lưu 60 giây nên chưa cần thêm bản lưu category:tree trong Redis.
- Assumption: Lọc theo nhu cầu của Laptop dùng các danh mục con gaming, văn phòng, đồ họa, mỏng nhẹ.
