---
type: epic
title: "Khách thanh toán online và đơn tự ghi nhận"
parent: "initiative-buildcomputer"
covers: [E15]
okrs: []
invariants: [INV-2, INV-3, INV-6, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Khách thanh toán online và đơn tự ghi nhận

## Description

S15, giai đoạn 2, cỡ M. Chức năng: KH-14 (ví, cổng online).

## Outcome

Đơn chỉ được ghi đã thanh toán khi cổng gửi kết quả có chữ ký hợp lệ, và mỗi giao dịch chỉ ghi một lần.

## Invariants

- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-6 — Dịch vụ ngoài:** Hệ thống phải gọi dịch vụ ngoài bên ngoài transaction cơ sở dữ liệu.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E15-REQ-01 — Trả qua cổng:** WHEN khách chọn thanh toán online, hệ thống phải giữ hàng 15 phút và cho chủ đơn mở phiên trả tiền tại cổng đã chọn. Khách khác gọi tới phải nhận 404.
- **E15-REQ-02 — Kết quả có chữ ký:** WHEN cổng gửi kết quả, hệ thống phải kiểm tra chữ ký trên nội dung gốc. IF chữ ký sai, THEN hệ thống phải từ chối, ghi log và báo động.
- **E15-REQ-03 — Ghi nhận một lần:** WHEN cùng một giao dịch được gửi nhiều lần hoặc cùng lúc, hệ thống phải ghi nhận đúng một lần.
- **E15-REQ-04 — Sai số tiền:** IF số tiền khác tổng đơn, THEN đơn phải giữ nguyên trạng thái và nhân viên phải thấy giao dịch cần xử lý.
- **E15-REQ-05 — Tiền về muộn:** WHEN tiền về sau khi đơn đã hủy, hệ thống phải tạo yêu cầu hoàn tiền chờ Admin duyệt.
- **E15-REQ-06 — Đối soát:** Mỗi 5 phút hệ thống phải hỏi cổng về các phiên chưa có kết quả.
- **E15-REQ-07 — Trang chờ và kết quả:** WHILE chưa có kết quả, trang phải tự cập nhật và cho khách trả lại.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Khách trả tiền qua cổng và đơn tự ghi nhận | E15-REQ-01, E15-REQ-02, E15-REQ-03, E15-REQ-04, E15-REQ-05, E15-REQ-06, E15-REQ-07 | INV-2, INV-3, INV-6, INV-8, INV-10 | - |

## Done when

- Webhook gửi lặp chỉ ghi nhận một lần.
- Sai chữ ký hoặc sai số tiền thì không đổi trạng thái.
- Tiền về muộn tạo yêu cầu hoàn tiền.

## Boundaries

- Ngoài phạm vi: lưu số thẻ.
- Ngoài phạm vi: COD và chuyển khoản; thuộc epic-s09-dat-hang.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S15, luong
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-14 (ví, cổng online)

## Notes

- Open question: Dùng cổng thanh toán hay ví nào? Phương án tạm: làm cổng giả để phát triển trước.
- Assumption: Chưa chọn cổng thật. Cổng thử nghiệm chỉ chạy khi PAYMENT_FAKE=true và trang ở localhost; API từ chối khởi động nếu bật trên trang thật.
- Assumption: Khoản trả thừa hoặc sai số tiền được báo động và hiện trong đơn; nhân viên hoàn tiền tại cổng, hệ thống không tự hoàn.
- Assumption: Hệ thống hỏi lại cổng trong 24 giờ kể từ lúc mở phiên.
