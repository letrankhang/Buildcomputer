---
type: epic
title: "Vận đơn tự tạo và tự cập nhật từ hãng"
parent: "initiative-buildcomputer"
covers: [E24]
okrs: []
invariants: [INV-1, INV-2, INV-6, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Vận đơn tự tạo và tự cập nhật từ hãng

## Description

S24, giai đoạn 3, cỡ M. Chức năng: DH-06 (kết nối API).

## Outcome

Nhân viên không phải nhập tay vận đơn, khách thấy hành trình giao hàng.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-6 — Dịch vụ ngoài:** Hệ thống phải gọi dịch vụ ngoài bên ngoài transaction cơ sở dữ liệu.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E24-REQ-01 — Tạo vận đơn:** WHEN nhân viên giao đơn qua hãng đã kết nối, hệ thống phải tự gửi đơn cho hãng và lưu mã vận đơn.
- **E24-REQ-02 — Ngoài transaction:** Hệ thống phải gọi hãng qua outbox; gọi lại không được tạo hai vận đơn.
- **E24-REQ-03 — Hãng lỗi:** IF hãng từ chối hoặc không trả lời, THEN nhân viên phải thấy lý do, gửi lại được và nhập tay được mã vận đơn.
- **E24-REQ-04 — Hãng chưa kết nối:** Nhân viên vẫn nhập tay được đơn vị vận chuyển và mã vận đơn như trước.
- **E24-REQ-05 — Webhook:** Hệ thống phải từ chối tin sai chữ ký và chỉ ghi mỗi tin một lần.
- **E24-REQ-06 — Hành trình:** Khách và nhân viên phải thấy các chặng giao hàng trong trang đơn hàng.
- **E24-REQ-07 — Hãng thử nghiệm:** Hãng thử nghiệm không được chạy ở môi trường thật.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Hãng vận chuyển trả mã vận đơn và khách xem hành trình | E24-REQ-01, E24-REQ-02, E24-REQ-03, E24-REQ-04, E24-REQ-05, E24-REQ-06, E24-REQ-07 | INV-1, INV-2, INV-6, INV-8, INV-10 | - |

## Done when

- Hãng lỗi thì vẫn nhập tay được mã vận đơn.

## Boundaries

- Ngoài phạm vi: phí giao tính theo báo giá của hãng; phí vẫn theo bảng tỉnh thành.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S24, api
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã DH-06 (kết nối API)

## Notes

- Open question: Kết nối đơn vị vận chuyển nào? Phương án tạm: nhập tay mã vận đơn.
- Decision: Chưa chọn hãng, nên phần kết nối nằm sau interface `Carrier` với một hãng thử nghiệm. Thêm hãng thật là viết thêm một lớp hiện thực, không sửa luồng đơn hàng.
- Assumption: Tin của hãng chỉ ghi vào hành trình. Nhân viên vẫn là người chuyển đơn sang "Hoàn thành" hoặc "Giao không thành công", đúng bảng trạng thái của đặc tả.
