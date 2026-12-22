---
type: epic
title: "Admin khai báo danh mục, thương hiệu và bộ thông số"
parent: "initiative-buildcomputer"
covers: [E04]
okrs: []
invariants: [INV-1, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Admin khai báo danh mục, thương hiệu và bộ thông số

## Description

S04, giai đoạn 1, cỡ M. Chức năng: SP-02, SP-03, SP-04, LT-01, LT-02.

## Outcome

Mỗi loại hàng có bộ thông số có kiểu rõ ràng, đủ để lọc và kiểm tra tương thích sau này.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Có sẵn bộ thông số cho 8 loại linh kiện và Laptop.
- Trường bắt buộc cho PC Builder không để trống được.

## Boundaries

- Ngoài phạm vi: sản phẩm và biến thể; thuộc epic-s05-san-pham.
- Ngoài phạm vi: luật tương thích; thuộc epic-s12-tuong-thich.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S04, dulieu
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã SP-02, SP-03, SP-04, LT-01, LT-02
