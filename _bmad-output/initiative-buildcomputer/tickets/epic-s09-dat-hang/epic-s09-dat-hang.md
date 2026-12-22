---
type: epic
title: "Khách đặt hàng bằng COD hoặc chuyển khoản"
parent: "initiative-buildcomputer"
covers: [E09]
okrs: []
invariants: [INV-2, INV-3, INV-5, INV-6, INV-8, INV-9, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Khách đặt hàng bằng COD hoặc chuyển khoản

## Description

S09, giai đoạn 1, cỡ L. Chức năng: KH-13, KH-14 (COD, chuyển khoản), KH-20 (đơn hàng).

## Outcome

Khách tạo đúng một đơn với giá được tính lại ở máy chủ, và hàng được giữ cho đơn đó.

## Invariants

- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-5 — Không bán quá tồn:** IF tồn khả dụng không đủ, THEN hệ thống phải từ chối giữ hàng cho cả đơn.
- **INV-6 — Dịch vụ ngoài:** Hệ thống phải gọi dịch vụ ngoài bên ngoài transaction cơ sở dữ liệu.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-9 — Đơn là bản chụp:** Đơn hàng phải giữ nguyên tên, giá và số tháng bảo hành tại lúc mua.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Gửi hai lần cùng Idempotency-Key chỉ tạo một đơn.
- Lỗi giữa chừng không để lại hàng bị giữ.
- Giá đổi thì khách được yêu cầu xác nhận lại.

## Boundaries

- Ngoài phạm vi: xử lý đơn sau khi tạo; thuộc epic-s10-xu-ly-don.
- Ngoài phạm vi: ví và cổng thanh toán; thuộc epic-s15-thanh-toan.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S09, luong, dulieu
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-13, KH-14 (COD, chuyển khoản), KH-20 (đơn hàng)
