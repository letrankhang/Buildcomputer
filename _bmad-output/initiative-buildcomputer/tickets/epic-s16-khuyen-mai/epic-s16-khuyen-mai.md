---
type: epic
title: "Khách được giảm giá đúng thứ tự, đúng số lượt"
parent: "initiative-buildcomputer"
covers: [E16]
okrs: []
invariants: [INV-1, INV-3, INV-5, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Khách được giảm giá đúng thứ tự, đúng số lượt

## Description

S16, giai đoạn 2, cỡ L. Chức năng: KM-01, KM-02, KM-03, KM-04.

## Outcome

Flash Sale, combo và mã giảm giá cho ra một tổng tiền duy nhất, không vượt số lượt đã đặt.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-5 — Không bán quá tồn:** IF tồn khả dụng không đủ, THEN hệ thống phải từ chối giữ hàng cho cả đơn.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Ví dụ trong đặc tả ra đúng 8.750.000đ.
- Mã còn 1 lượt, 20 luồng cùng dùng thì chỉ 1 thành công.

## Boundaries

- Ngoài phạm vi: giá khuyến mãi theo thời gian của biến thể; thuộc epic-s05-san-pham.
- Ngoài phạm vi: email khuyến mãi; thuộc epic-s20-noi-dung.
- Touch point: sự kiện đơn hủy để trả lại lượt mã; chủ quản: epic-s09-dat-hang, epic-s10-xu-ly-don.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S16, pattern
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KM-01, KM-02, KM-03, KM-04
