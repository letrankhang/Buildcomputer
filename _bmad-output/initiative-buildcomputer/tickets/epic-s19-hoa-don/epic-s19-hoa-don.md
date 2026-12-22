---
type: epic
title: "Đơn hoàn thành tự có hóa đơn điện tử"
parent: "initiative-buildcomputer"
covers: [E19]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-6, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Đơn hoàn thành tự có hóa đơn điện tử

## Description

S19, giai đoạn 2, cỡ M. Chức năng: BS-05.

## Outcome

Khách nhận hóa đơn điện tử, còn nhân viên thấy và gửi lại được hóa đơn lỗi.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-6 — Dịch vụ ngoài:** Hệ thống phải gọi dịch vụ ngoài bên ngoài transaction cơ sở dữ liệu.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Gọi lại sau khi mất kết nối không sinh hai hóa đơn.
- Hóa đơn lỗi hiện trong màn quản trị.

## Boundaries

- Ngoài phạm vi: phiếu bán hàng PDF; thuộc epic-s10-xu-ly-don.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S19, pattern
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã BS-05

## Notes

- Open question: Dùng nhà cung cấp nào và lập hóa đơn vào lúc nào? Cần kế toán xác nhận. Phương án tạm: lập khi đơn hoàn thành.
