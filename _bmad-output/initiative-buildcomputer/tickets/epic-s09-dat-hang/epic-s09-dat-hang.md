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

## Requirements

- **E09-REQ-01 — Xem trước:** WHEN khách chọn địa chỉ, API phải trả tiền hàng, phí giao và tổng tiền tính ở máy chủ.
- **E09-REQ-02 — Tạo đơn:** WHEN khách đặt hàng, API phải ghi đơn, giữ hàng và bỏ hàng đã đặt khỏi giỏ trong một transaction.
- **E09-REQ-03 — Một yêu cầu một đơn:** WHEN khách gửi lại cùng Idempotency-Key và nội dung, API phải trả đơn đã tạo; IF nội dung khác, THEN API phải trả 422.
- **E09-REQ-04 — Giá đổi:** IF tổng tiền khác số khách đã thấy, THEN API phải từ chối và yêu cầu khách xác nhận lại.
- **E09-REQ-05 — Không đặt được:** IF sản phẩm ngừng bán, thiếu hàng hoặc tỉnh chưa có phí, THEN API phải từ chối cả đơn và không giữ hàng.
- **E09-REQ-06 — Hóa đơn:** WHERE khách chọn xuất hóa đơn, API phải lưu tên, mã số thuế, địa chỉ và email vào đơn.
- **E09-REQ-07 — Xem đơn vừa đặt:** WHEN chủ đơn mở trang đơn hàng, API phải trả sản phẩm, giá, địa chỉ và trạng thái tại đơn đó.
- **E09-REQ-08 — Hướng dẫn chuyển khoản:** WHILE đơn chờ chuyển khoản, trang đơn hàng phải hiện tài khoản, số tiền, nội dung và hạn chuyển.
- **E09-REQ-09 — Hết hạn chuyển khoản:** WHEN đơn chuyển khoản quá hạn mà chưa thanh toán, hệ thống phải hủy đơn và trả hàng đúng một lần.
- **E09-REQ-10 — Thư đơn hàng:** WHEN đơn được tạo hoặc tự hủy, hệ thống phải gửi thư cho khách qua outbox.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Khách đặt hàng trả tiền khi nhận | E09-REQ-01, E09-REQ-02, E09-REQ-03, E09-REQ-04, E09-REQ-05, E09-REQ-06, E09-REQ-07 | INV-2, INV-3, INV-5, INV-6, INV-8, INV-9, INV-10 | - |
| **S2** | Khách đặt hàng bằng chuyển khoản | E09-REQ-08, E09-REQ-09, E09-REQ-10 | INV-2, INV-3, INV-5, INV-6, INV-8, INV-9, INV-10 | - |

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

## Notes

- Assumption: Hạn chuyển khoản mặc định 24 giờ, đổi bằng `ORDER_TRANSFER_TIME`.
- Assumption: Chưa khai báo tài khoản ngân hàng thì chỉ có COD.
- Assumption: Thư gửi tới email của tài khoản.
- Assumption: Bảng `payment` để S10 tạo khi nhân viên xác nhận tiền; bảng `notification` để epic dùng thông báo trên website.
