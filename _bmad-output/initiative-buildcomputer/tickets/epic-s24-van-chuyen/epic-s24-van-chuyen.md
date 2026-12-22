---
type: epic
title: "Vận đơn tự tạo và tự cập nhật từ hãng"
parent: "initiative-buildcomputer"
covers: [E24]
okrs: []
invariants: [INV-1, INV-2, INV-6, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Vận đơn tự tạo và tự cập nhật từ hãng

## Description

S24, giai đoạn 3, cỡ M. Chức năng: DH-06 (kết nối API).

## Outcome

Nhân viên không phải nhập tay vận đơn, khách thấy hành trình giao hàng.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-6 — Dịch vụ ngoài:** Hệ thống phải gọi dịch vụ ngoài bên ngoài transaction cơ sở dữ liệu.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Hãng lỗi thì vẫn nhập tay được mã vận đơn.

## Boundaries

- Ngoài phạm vi: phí giao tính theo báo giá của hãng; phí vẫn theo bảng tỉnh thành.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S24, api
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã DH-06 (kết nối API)

## Notes

- Open question: Kết nối đơn vị vận chuyển nào? Phương án tạm: nhập tay mã vận đơn.
