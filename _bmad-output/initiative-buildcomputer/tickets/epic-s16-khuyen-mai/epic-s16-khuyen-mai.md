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

## Requirements

- **E16-REQ-01 — Thứ tự tính giá:** Hệ thống phải tính giá theo thứ tự: giá niêm yết hoặc khuyến mãi, Flash Sale, combo, mã giảm giá, phí giao hàng và phí lắp ráp.
- **E16-REQ-02 — Flash Sale:** WHILE Flash Sale còn số lượng, hệ thống phải bán theo giá thấp hơn giữa giá khuyến mãi và giá Flash Sale. IF hết số lượng, THEN giá phải về giá thường.
- **E16-REQ-03 — Combo:** WHEN giỏ có đủ các món của một combo, hệ thống phải giảm số tiền đã định cho mỗi bộ; một sản phẩm chỉ tính vào một combo.
- **E16-REQ-04 — Mã giảm giá:** WHEN khách nhập mã, hệ thống phải kiểm tra thời gian, phạm vi, đơn tối thiểu, tổng lượt và lượt mỗi khách, và nói rõ lý do nếu không dùng được.
- **E16-REQ-05 — Giới hạn lượt:** WHEN nhiều đơn cùng dùng lượt cuối, đúng một đơn phải thành công.
- **E16-REQ-06 — Hủy đơn:** WHEN đơn bị hủy, hệ thống phải trả lại số lượng Flash Sale, và trả lượt mã nếu mã còn hạn.
- **E16-REQ-07 — Quản trị:** Chỉ người có quyền promotion:write được tạo và sửa khuyến mãi, và mỗi lần lưu phải có trong nhật ký.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Khách mua với giá Flash Sale, combo và mã giảm giá | E16-REQ-01, E16-REQ-02, E16-REQ-03, E16-REQ-04, E16-REQ-05, E16-REQ-06, E16-REQ-07 | INV-1, INV-3, INV-5, INV-8, INV-10 | - |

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

## Notes

- Assumption: Khách mua nhiều hơn số lượng Flash Sale còn lại thì cả dòng tính giá thường.
- Assumption: Mã giảm giá nhập ở trang đặt hàng và kiểm tra trong /orders/preview, không có API /cart/coupon riêng.
- Assumption: Phạm vi sản phẩm của mã chọn theo SKU; phạm vi danh mục gồm cả danh mục con.
- Assumption: Khuyến mãi không xóa được, chỉ tắt, vì đơn cũ còn tham chiếu.
