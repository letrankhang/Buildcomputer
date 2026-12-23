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

## Requirements

- **E25-REQ-01 — Địa điểm kho:** Admin phải thêm và sửa được kho; tên kho không được trùng.
- **E25-REQ-02 — Tồn theo kho:** Nhân viên phải thấy tồn của từng kho và tổng tồn của mỗi sản phẩm.
- **E25-REQ-03 — Chuyển kho:** WHEN phiếu chuyển kho được duyệt, hệ thống phải trừ kho chuyển và cộng kho nhận trong cùng một bước, tổng tồn không đổi.
- **E25-REQ-04 — Hàng đang giữ:** IF hàng chuyển đi làm kho chuyển còn ít hơn số đang giữ cho đơn, THEN hệ thống phải từ chối duyệt.
- **E25-REQ-05 — Giữ hàng trên nhiều kho:** Hệ thống phải bán được tổng tồn của mọi kho và không bán quá tổng đó, kể cả khi nhiều người mua cùng lúc.
- **E25-REQ-06 — Chọn kho xuất:** Nhân viên phải chọn được kho xuất trước khi giao; món nào kho đó thiếu thì hệ thống lập phiếu chuyển từ kho đang giữ.
- **E25-REQ-07 — Hàng quay về:** Hàng hoàn, hàng trả phải về đúng kho đã xuất.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Kho chuyển hàng giữa các địa điểm và chọn kho xuất cho đơn | E25-REQ-01, E25-REQ-02, E25-REQ-03, E25-REQ-04, E25-REQ-05, E25-REQ-06, E25-REQ-07 | INV-1, INV-4, INV-5, INV-8, INV-10 | - |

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
- Assumption: Khi khách đặt, hệ thống giữ hàng ở kho đầu tiên đủ cả đơn, ưu tiên kho chính; không kho nào đủ thì giữ ở nhiều kho. Nhân viên có quyền `stock:write` đổi được kho xuất. Chủ shop có thể thay bằng quy tắc khác.
- Assumption: Ngưỡng báo sắp hết tính trên tổng tồn của mọi kho.
- Decision: Phiếu chuyển là một loại phiếu kho (`stock_document` loại `TRANSFER` với cột `to_warehouse_id`) thay vì bảng `stock_transfer` riêng, để dùng chung bước duyệt, sổ biến động và ràng buộc của phiếu kho.
- Decision: Phiếu chuyển lập tay cần duyệt như phiếu khác. Phiếu chuyển do chọn kho xuất được duyệt ngay, giống phiếu xuất của đơn hàng.
