---
type: epic
title: "Khách lưu, chia sẻ và mua cả cấu hình"
parent: "initiative-buildcomputer"
covers: [E13]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Khách lưu, chia sẻ và mua cả cấu hình

## Description

S13, giai đoạn 2, cỡ M. Chức năng: BP-11, BP-12, BP-13, BP-14 (cấu hình mẫu), BP-16, BP-19.

## Outcome

Khách giữ lại cấu hình, gửi cho người khác, bắt đầu từ mẫu và đưa cả bộ vào giỏ.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Trang chia sẻ không lộ thông tin người tạo.
- Một món hết hàng thì không món nào vào giỏ.

## Boundaries

- Ngoài phạm vi: tự ghép linh kiện theo ngân sách; thuộc epic-s23-goi-y.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S13, frontend
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã BP-11, BP-12, BP-13, BP-14 (cấu hình mẫu), BP-16, BP-19
