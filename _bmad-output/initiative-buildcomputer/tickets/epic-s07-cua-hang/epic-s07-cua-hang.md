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
| OKR-1 | Nội dung chính của trang cửa hàng hiện ra (LCP) | chưa đo | 2,5 giây hoặc ít hơn trên 4G | chưa đặt | chưa đặt | Đo với cấu hình 4G giả lập | chưa chia |

## Invariants

- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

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
