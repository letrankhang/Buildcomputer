---
type: epic
title: "Khách chat trực tiếp với nhân viên"
parent: "initiative-buildcomputer"
covers: [E22]
okrs: []
invariants: [INV-1, INV-2, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Khách chat trực tiếp với nhân viên

## Description

S22, giai đoạn 3, cỡ L. Chức năng: KH-19.

## Outcome

Khách hỏi và nhận trả lời ngay trên website, lịch sử không mất khi rớt mạng.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Mất kết nối rồi nối lại không mất tin nhắn.

## Boundaries

- Ngoài phạm vi: trả lời tự động.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S22, api
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-19

## Notes

- Assumption: "Trả lời tự động" nằm ngoài phạm vi vì đặc tả chỉ nói trao đổi với nhân viên.
