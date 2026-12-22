---
type: epic
title: "Khách gom hàng vào giỏ và biết phí giao"
parent: "initiative-buildcomputer"
covers: [E08]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Khách gom hàng vào giỏ và biết phí giao

## Description

S08, giai đoạn 1, cỡ M. Chức năng: KH-12, BS-01.

## Outcome

Khách có giỏ trước khi đăng nhập, không mất giỏ sau khi đăng nhập và thấy phí giao theo tỉnh thành.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Gộp giỏ không vượt quá tồn khả dụng.
- Tỉnh chưa có phí thì báo rõ và không cho đặt.

## Boundaries

- Ngoài phạm vi: tạo đơn và giữ hàng; thuộc epic-s09-dat-hang.
- Ngoài phạm vi: mã giảm giá; thuộc epic-s16-khuyen-mai.
- Touch point: trang chi tiết sản phẩm; chủ quản: epic-s07-cua-hang. Epic làm sau sẽ nối nút thêm vào giỏ.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S08, frontend
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-12, BS-01
