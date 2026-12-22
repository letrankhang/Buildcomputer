---
type: epic
title: "Cửa hàng bán và chuyển hàng giữa nhiều kho"
parent: "initiative-buildcomputer"
covers: [E25]
okrs: []
invariants: [INV-1, INV-4, INV-5, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Cửa hàng bán và chuyển hàng giữa nhiều kho

## Description

S25, giai đoạn 3, cỡ L. Chức năng: KHO-01 (nhiều địa điểm).

## Outcome

Nhân viên thấy tồn theo từng kho, chọn kho xuất và chuyển hàng giữa các kho.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-4 — Tồn kho có chứng từ:** Hệ thống phải ghi một biến động kèm chứng từ cho mỗi lần tồn thực tế thay đổi.
- **INV-5 — Không bán quá tồn:** IF tồn khả dụng không đủ, THEN hệ thống phải từ chối giữ hàng cho cả đơn.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Tổng tồn không đổi khi chuyển kho.

## Boundaries

- Ngoài phạm vi: tự chọn kho gần khách nhất.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S25, dulieu
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KHO-01 (nhiều địa điểm)

## Notes

- Assumption: "Tự chọn kho gần khách nhất" nằm ngoài phạm vi vì đặc tả chỉ nói chọn kho xuất.
- Open question: Ai hoặc quy tắc nào chọn kho xuất cho một đơn?
