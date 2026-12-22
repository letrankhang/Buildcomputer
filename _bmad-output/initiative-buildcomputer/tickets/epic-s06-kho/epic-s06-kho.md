---
type: epic
title: "Nhân viên kho nhập, xuất, kiểm kê với số tồn đúng"
parent: "initiative-buildcomputer"
covers: [E06]
okrs: []
invariants: [INV-1, INV-4, INV-5, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Nhân viên kho nhập, xuất, kiểm kê với số tồn đúng

## Description

S06, giai đoạn 1, cỡ L. Chức năng: KHO-01 (một kho), KHO-02, KHO-03, KHO-04, KHO-05, KHO-06, SP-07.

## Outcome

Số tồn luôn giải thích được bằng chứng từ và không bán quá số hàng đang có.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-4 — Tồn kho có chứng từ:** Hệ thống phải ghi một biến động kèm chứng từ cho mỗi lần tồn thực tế thay đổi.
- **INV-5 — Không bán quá tồn:** IF tồn khả dụng không đủ, THEN hệ thống phải từ chối giữ hàng cho cả đơn.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- 100 luồng cùng giữ 10 sản phẩm thì đúng 10 luồng thành công.
- Tồn luôn bằng tổng biến động.
- Hàng có bảo hành thiếu serial thì không xuất được.

## Boundaries

- Ngoài phạm vi: xuất kho theo đơn; thuộc epic-s10-xu-ly-don.
- Ngoài phạm vi: nhiều kho và chuyển kho; thuộc epic-s25-nhieu-kho.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S06, dulieu, jpa
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KHO-01 (một kho), KHO-02, KHO-03, KHO-04, KHO-05, KHO-06, SP-07
