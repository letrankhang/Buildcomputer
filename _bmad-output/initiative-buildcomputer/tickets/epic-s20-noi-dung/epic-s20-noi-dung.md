---
type: epic
title: "Cửa hàng đăng tin, gửi email và nhận liên hệ"
parent: "initiative-buildcomputer"
covers: [E20]
okrs: []
invariants: [INV-1, INV-6, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Cửa hàng đăng tin, gửi email và nhận liên hệ

## Description

S20, giai đoạn 2, cỡ M. Chức năng: KM-05, KM-06, KM-07, AD-06, KH-20 (khuyến mãi).

## Outcome

Người viết tự đăng bài và banner; email khuyến mãi chỉ tới khách đã đồng ý.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-6 — Dịch vụ ngoài:** Hệ thống phải gọi dịch vụ ngoài bên ngoài transaction cơ sở dữ liệu.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- HTML bài viết đã được làm sạch.
- Khách đã hủy đăng ký không nhận email nữa.

## Boundaries

- Ngoài phạm vi: chat trực tuyến; thuộc epic-s22-chat.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S20, frontend, baomat
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KM-05, KM-06, KM-07, AD-06, KH-20 (khuyến mãi)
