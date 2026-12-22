---
type: epic
title: "Khách được bảo hành và đổi trả theo từng serial"
parent: "initiative-buildcomputer"
covers: [E18]
okrs: []
invariants: [INV-1, INV-2, INV-4, INV-6, INV-8, INV-9, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Khách được bảo hành và đổi trả theo từng serial

## Description

S18, giai đoạn 2, cỡ L. Chức năng: KH-18, BH-01, BH-02, BH-03, BH-04, BH-05, BH-06, DH-08 (đổi trả, hoàn tiền).

## Outcome

Khách gửi yêu cầu cho món đã mua, nhân viên tra đúng hạn và khách nhận được kết quả.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-4 — Tồn kho có chứng từ:** Hệ thống phải ghi một biến động kèm chứng từ cho mỗi lần tồn thực tế thay đổi.
- **INV-6 — Dịch vụ ngoài:** Hệ thống phải gọi dịch vụ ngoài bên ngoài transaction cơ sở dữ liệu.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-9 — Đơn là bản chụp:** Đơn hàng phải giữ nguyên tên, giá và số tháng bảo hành tại lúc mua.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Ngày thứ 15 còn được đổi trả, ngày thứ 16 thì không.
- Serial thay thế kế thừa đúng hạn còn lại.

## Boundaries

- Ngoài phạm vi: hóa đơn điều chỉnh khi đổi trả; thuộc epic-s19-hoa-don.
- Bàn giao: sự kiện đổi trả và hoàn tiền sau khi hoàn thành.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S18, pattern
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-18, BH-01, BH-02, BH-03, BH-04, BH-05, BH-06, DH-08 (đổi trả, hoàn tiền)
