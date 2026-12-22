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

## Requirements

- **E06-REQ-01 — Nhà cung cấp:** WHEN người có quyền `supplier:write` thêm, sửa, ngừng dùng hoặc xóa nhà cung cấp, API phải lưu thay đổi và từ chối xóa khi đã có phiếu nhập.
- **E06-REQ-02 — Lập phiếu:** WHEN người có quyền `stock:write` lập phiếu nhập, xuất hoặc kiểm kê, API phải lưu phiếu ở trạng thái chờ duyệt và chưa đổi tồn.
- **E06-REQ-03 — Duyệt phiếu:** WHEN người có quyền `stock:approve` duyệt phiếu, API phải đổi tồn, ghi biến động và nhật ký trong cùng transaction.
- **E06-REQ-04 — Phiếu đã đóng:** IF phiếu đã duyệt hoặc đã hủy, THEN API phải từ chối mọi thay đổi.
- **E06-REQ-05 — Lịch sử:** API phải ghi mỗi biến động kèm chứng từ, người làm, thời gian, số trước và số sau, không sửa hay xóa được.
- **E06-REQ-06 — Xem tồn:** WHEN người có quyền `stock:read` mở tồn kho, API phải trả số thực tế, đang giữ và khả dụng của từng biến thể.
- **E06-REQ-07 — Sắp hết hàng:** IF khả dụng bằng hoặc thấp hơn ngưỡng của biến thể, THEN API phải báo sắp hết.
- **E06-REQ-08 — Serial khi xuất:** IF biến thể có bảo hành mà số serial khác số lượng xuất, THEN API phải từ chối duyệt.
- **E06-REQ-09 — Serial duy nhất:** IF serial của biến thể đã xuất kho, THEN API phải từ chối dùng lại.
- **E06-REQ-10 — Kiểm kê:** WHEN duyệt phiếu kiểm kê, API phải áp phần chênh lệch so với lúc đếm; chênh lệch phải có lý do.
- **E06-REQ-11 — Giữ hàng:** WHEN giữ hàng cho một đơn, hệ thống phải giữ đủ mọi dòng hoặc không giữ dòng nào, kể cả khi nhiều người cùng mua.
- **E06-REQ-12 — Trả hàng đã giữ:** WHEN trả hàng của một đơn nhiều lần, hệ thống phải chỉ trả một lần.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Kho nhập hàng và xem tồn | E06-REQ-01, E06-REQ-02, E06-REQ-03, E06-REQ-04, E06-REQ-05, E06-REQ-06, E06-REQ-07 | INV-1, INV-4, INV-5, INV-8, INV-10 | - |
| **S2** | Kho xuất hàng có serial và kiểm kê | E06-REQ-08, E06-REQ-09, E06-REQ-10 | INV-1, INV-4, INV-5, INV-8, INV-10 | - |
| **S3** | Hệ thống giữ và trả hàng cho đơn | E06-REQ-11, E06-REQ-12 | INV-1, INV-4, INV-5, INV-8, INV-10 | - |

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

## Notes

- Assumption: Theo bảng API, mọi phiếu đều cần quyền `stock:approve` để duyệt; Admin có sẵn và có thể cấp thêm cho nhân viên kho.
- Assumption: Giai đoạn 1 có một kho tạo sẵn nên chưa có màn hình danh sách kho.
- Assumption: Serial được nhập lúc xuất kho, đúng theo đặc tả; phiếu nhập chưa cần serial.
