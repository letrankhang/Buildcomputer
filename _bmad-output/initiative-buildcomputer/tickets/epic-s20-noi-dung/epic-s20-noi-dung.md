---
type: epic
title: "Cửa hàng đăng tin, gửi email và nhận liên hệ"
parent: "initiative-buildcomputer"
covers: [E20]
okrs: []
invariants: [INV-1, INV-6, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Cửa hàng đăng tin, gửi email và nhận liên hệ

## Description

S20, giai đoạn 2, cỡ M. Chức năng: KM-05, KM-06, KM-07, AD-06, KH-20 (khuyến mãi).

## Outcome

Người viết tự đăng bài và banner; email khuyến mãi chỉ tới khách đã đồng ý.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-6 — Dịch vụ ngoài:** Hệ thống phải gọi dịch vụ ngoài bên ngoài transaction cơ sở dữ liệu.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E20-REQ-01 — Bài viết:** Người viết phải soạn, lưu nháp, đăng và gỡ bài mà không cần lập trình viên.
- **E20-REQ-02 — Làm sạch:** WHEN lưu bài, máy chủ phải loại mọi thẻ, thuộc tính và đường dẫn không nằm trong danh sách cho phép.
- **E20-REQ-03 — Banner:** Trang chủ chỉ hiện banner đang bật, có ảnh và trong thời gian chạy. Banner chỉ dẫn tới trang của website.
- **E20-REQ-04 — Liên hệ:** Khách phải gửi được câu hỏi không cần đăng nhập, có giới hạn số lần. Nhân viên phải ghi được kết quả xử lý.
- **E20-REQ-05 — Đồng ý nhận tin:** Hệ thống chỉ gửi email khuyến mãi cho khách đã chủ động đồng ý. Mặc định là không nhận.
- **E20-REQ-06 — Hủy nhận tin:** WHEN khách hủy, hệ thống không được gửi thêm email khuyến mãi nào, kể cả đợt đang gửi dở. Khách hủy từ email không cần đăng nhập.
- **E20-REQ-07 — Gửi theo lô:** Hệ thống phải gửi theo lô nhỏ, mỗi khách một email mỗi đợt, và dừng được giữa chừng.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Người viết đăng bài và banner | E20-REQ-01, E20-REQ-02, E20-REQ-03 | INV-1, INV-6, INV-8, INV-10 | - |
| **S2** | Khách gửi câu hỏi cho cửa hàng | E20-REQ-04 | INV-1, INV-6, INV-8, INV-10 | - |
| **S3** | Email khuyến mãi cho khách đã đồng ý | E20-REQ-05, E20-REQ-06, E20-REQ-07 | INV-1, INV-6, INV-8, INV-10 | - |

## Done when

- HTML bài viết đã được làm sạch.
- Khách đã hủy đăng ký không nhận email nữa.

## Boundaries

- Ngoài phạm vi: chat trực tuyến; thuộc epic-s22-chat.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S20, frontend, baomat
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KM-05, KM-06, KM-07, AD-06, KH-20 (khuyến mãi)

## Notes

- Assumption: Chỉ khách có tài khoản mới đăng ký nhận tin, vì email của họ đã được xác nhận.
- Assumption: Nội dung bài viết chưa chèn được ảnh; mỗi bài có một ảnh bìa.
- Assumption: Đường dẫn bài viết lấy từ tiêu đề lúc tạo và không đổi khi sửa tiêu đề.
- Assumption: Email khuyến mãi là chữ thuần, tiêu đề có nhãn [QC]. Nếu máy chủ dừng đúng lúc đang gửi, khách đó có thể không nhận được, nhưng không ai nhận hai lần.
- Assumption: Gmail giới hạn số email mỗi ngày, nên cần dịch vụ gửi email riêng khi danh sách lớn.
