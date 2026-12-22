---
type: epic
title: "Khách so sánh, lưu yêu thích và đánh giá hàng đã mua"
parent: "initiative-buildcomputer"
covers: [E17]
okrs: []
invariants: [INV-1, INV-2, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: low
---

# Khách so sánh, lưu yêu thích và đánh giá hàng đã mua

## Description

S17, giai đoạn 2, cỡ M. Chức năng: KH-10, KH-11, KH-17, LT-04, AD-05.

## Outcome

Khách chọn hàng dựa trên bảng so sánh và đánh giá của người đã mua thật.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Chưa mua thì không đánh giá được.
- Điểm trung bình khớp dữ liệu JSON-LD.

## Boundaries

- Ngoài phạm vi: so sánh khác danh mục hoặc quá 4 món.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S17, frontend
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-10, KH-11, KH-17, LT-04, AD-05
