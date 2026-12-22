---
type: epic
title: "Đơn hoàn thành tự có hóa đơn điện tử"
parent: "initiative-buildcomputer"
covers: [E19]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-6, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Đơn hoàn thành tự có hóa đơn điện tử

## Description

S19, giai đoạn 2, cỡ M. Chức năng: BS-05.

## Outcome

Khách nhận hóa đơn điện tử, còn nhân viên thấy và gửi lại được hóa đơn lỗi.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-6 — Dịch vụ ngoài:** Hệ thống phải gọi dịch vụ ngoài bên ngoài transaction cơ sở dữ liệu.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E19-REQ-01 — Lập khi hoàn thành:** WHEN đơn hoàn thành, hệ thống phải ghi nhận một hóa đơn và gửi dữ liệu sang nhà cung cấp.
- **E19-REQ-02 — Không trùng:** Gửi lại sau khi mất kết nối không được sinh hai hóa đơn: hệ thống phải hỏi nhà cung cấp theo mã yêu cầu trước khi lập.
- **E19-REQ-03 — Thử lại:** IF gửi lỗi, THEN hệ thống phải tự thử lại, ghi lý do và cho nhân viên thấy trong màn quản trị.
- **E19-REQ-04 — Khách nhận hóa đơn:** WHEN hóa đơn đã lập, hệ thống phải lưu số hóa đơn, gửi email và cho khách tải trong trang đơn hàng.
- **E19-REQ-05 — Điều chỉnh:** WHEN khoản hoàn tiền của đơn đã hoàn thành được duyệt, hệ thống phải lập đúng một hóa đơn điều chỉnh giảm.
- **E19-REQ-06 — Gửi lại:** Nhân viên có quyền `invoice:retry` phải gửi lại được hóa đơn chưa lập.
- **E19-REQ-07 — Chưa có nhà cung cấp:** WHILE chưa kết nối nhà cung cấp, hệ thống phải giữ hóa đơn ở trạng thái chờ lập và nói rõ điều đó.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Hóa đơn tự lập và nhân viên xử lý hóa đơn lỗi | E19-REQ-01, E19-REQ-02, E19-REQ-03, E19-REQ-04, E19-REQ-05, E19-REQ-06, E19-REQ-07 | INV-1, INV-2, INV-3, INV-6, INV-8, INV-10 | - |

## Done when

- Gọi lại sau khi mất kết nối không sinh hai hóa đơn.
- Hóa đơn lỗi hiện trong màn quản trị.

## Boundaries

- Ngoài phạm vi: phiếu bán hàng PDF; thuộc epic-s10-xu-ly-don.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S19, pattern
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã BS-05

## Notes

- Open question: Dùng nhà cung cấp nào và lập hóa đơn vào lúc nào? Cần kế toán xác nhận. Phương án tạm: lập khi đơn hoàn thành.
- Assumption: Chưa chọn nhà cung cấp, nên chỉ có nhà cung cấp thử nghiệm. API không khởi động nếu bật nó ngoài localhost.
- Assumption: Hóa đơn được lập khi đơn hoàn thành. Thời điểm này cần kế toán xác nhận.
- Assumption: Thông tin người mua sai thì phải sửa ở nhà cung cấp; màn quản trị chưa sửa được thông tin hóa đơn của đơn.
- Assumption: Số tiền gửi đi là giá đã gồm thuế. Thuế suất từng mặt hàng chưa có trong dữ liệu sản phẩm, cần bổ sung khi chọn nhà cung cấp.
- Assumption: Đơn hoàn thành trước khi có tính năng này không có hóa đơn trong hệ thống.
