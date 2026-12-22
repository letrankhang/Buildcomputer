---
type: epic
title: "Khách thanh toán online và đơn tự ghi nhận"
parent: "initiative-buildcomputer"
covers: [E15]
okrs: []
invariants: [INV-2, INV-3, INV-6, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Khách thanh toán online và đơn tự ghi nhận

## Description

S15, giai đoạn 2, cỡ M. Chức năng: KH-14 (ví, cổng online).

## Outcome

Đơn chỉ được ghi đã thanh toán khi cổng gửi kết quả có chữ ký hợp lệ, và mỗi giao dịch chỉ ghi một lần.

## Invariants

- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-6 — Dịch vụ ngoài:** Hệ thống phải gọi dịch vụ ngoài bên ngoài transaction cơ sở dữ liệu.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Webhook gửi lặp chỉ ghi nhận một lần.
- Sai chữ ký hoặc sai số tiền thì không đổi trạng thái.
- Tiền về muộn tạo yêu cầu hoàn tiền.

## Boundaries

- Ngoài phạm vi: lưu số thẻ.
- Ngoài phạm vi: COD và chuyển khoản; thuộc epic-s09-dat-hang.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S15, luong
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-14 (ví, cổng online)

## Notes

- Open question: Dùng cổng thanh toán hay ví nào? Phương án tạm: làm cổng giả để phát triển trước.
