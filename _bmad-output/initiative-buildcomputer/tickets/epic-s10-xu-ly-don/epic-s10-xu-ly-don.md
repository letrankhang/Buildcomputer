---
type: epic
title: "Nhân viên đưa đơn từ xác nhận đến hoàn thành"
parent: "initiative-buildcomputer"
covers: [E10]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-4, INV-5, INV-8, INV-9, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Nhân viên đưa đơn từ xác nhận đến hoàn thành

## Description

S10, giai đoạn 1, cỡ L. Chức năng: DH-01, DH-02, DH-03, DH-04, DH-05, DH-06 (nhập tay), DH-07, DH-08 (hủy đơn), KHO-07, KH-15, KH-16.

## Outcome

Nhân viên xử lý đơn theo đúng thứ tự trạng thái, còn khách theo dõi và hủy được đơn của mình.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-4 — Tồn kho có chứng từ:** Hệ thống phải ghi một biến động kèm chứng từ cho mỗi lần tồn thực tế thay đổi.
- **INV-5 — Không bán quá tồn:** IF tồn khả dụng không đủ, THEN hệ thống phải từ chối giữ hàng cho cả đơn.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-9 — Đơn là bản chụp:** Đơn hàng phải giữ nguyên tên, giá và số tháng bảo hành tại lúc mua.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E10-REQ-01 — Tìm đơn:** WHEN nhân viên có quyền `order:read` tìm theo mã, tên hoặc số điện thoại, API phải trả đơn khớp, mới nhất trước.
- **E10-REQ-02 — Thứ tự trạng thái:** IF bước chuyển không có trong bảng trạng thái, THEN API phải từ chối và giữ nguyên đơn.
- **E10-REQ-03 — Xác nhận đơn:** IF đơn trả trước chưa thanh toán, THEN API phải từ chối xác nhận.
- **E10-REQ-04 — Xác nhận tiền:** WHEN người có quyền `payment:confirm` xác nhận đã nhận tiền, API phải ghi người xác nhận, thời điểm và nhật ký.
- **E10-REQ-05 — Xuất kho theo đơn:** WHEN người có quyền `stock:write` giao đơn, hệ thống phải lập phiếu xuất, trừ tồn, bỏ giữ hàng và lưu mã vận đơn trong một transaction.
- **E10-REQ-06 — Serial:** IF hàng có bảo hành thiếu serial, THEN API phải từ chối giao đơn.
- **E10-REQ-07 — Hoàn thành:** IF đơn chưa thu đủ tiền, THEN API phải từ chối hoàn thành.
- **E10-REQ-08 — Phiếu bán hàng:** WHEN nhân viên tải phiếu, API phải trả PDF có đủ dấu tiếng Việt.
- **E10-REQ-09 — Theo dõi đơn:** WHEN khách mở đơn của mình, API phải trả trạng thái, vận đơn và quá trình xử lý, không kèm tên nhân viên.
- **E10-REQ-10 — Lịch sử mua hàng:** WHEN khách mở danh sách đơn, API phải chỉ trả đơn của khách đó.
- **E10-REQ-11 — Khách hủy đơn:** WHILE đơn chờ xác nhận, khách phải hủy được ngay; WHILE đơn đang xử lý, khách phải gửi được yêu cầu hủy để nhân viên quyết định.
- **E10-REQ-12 — Trả hàng đang giữ:** WHEN đơn chưa giao bị hủy, hệ thống phải trả đúng số hàng đang giữ.
- **E10-REQ-13 — Giao không thành công:** WHEN kho nhận lại hàng, hệ thống phải lập phiếu hàng hoàn, cộng tồn và cho phép xuất lại serial; đơn chỉ hủy được sau bước này.
- **E10-REQ-14 — Hoàn tiền:** WHEN đơn đã trả tiền bị hủy, hoặc tiền tới sau khi hủy, hệ thống phải tạo yêu cầu hoàn tiền để người có quyền `refund:approve` duyệt.
- **E10-REQ-15 — Thư theo trạng thái:** WHEN trạng thái đơn đổi, hệ thống phải gửi thư cho khách qua outbox.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Nhân viên đưa đơn từ xác nhận tới hoàn thành | E10-REQ-01, E10-REQ-02, E10-REQ-03, E10-REQ-04, E10-REQ-05, E10-REQ-06, E10-REQ-07, E10-REQ-08 | INV-1, INV-2, INV-3, INV-4, INV-5, INV-8, INV-9, INV-10 | - |
| **S2** | Khách theo dõi và hủy đơn | E10-REQ-09, E10-REQ-10, E10-REQ-11, E10-REQ-12 | INV-1, INV-2, INV-3, INV-4, INV-5, INV-8, INV-9, INV-10 | - |
| **S3** | Đơn giao hỏng được nhận lại và hoàn tiền | E10-REQ-13, E10-REQ-14, E10-REQ-15 | INV-1, INV-2, INV-3, INV-4, INV-5, INV-8, INV-9, INV-10 | - |

## Done when

- Mọi cặp chuyển trạng thái được test, kể cả cặp bị cấm.
- Hủy đơn trả lại đúng số hàng đang giữ.
- Khách không xem được đơn của người khác.

## Boundaries

- Ngoài phạm vi: đổi trả sau khi hoàn thành; thuộc epic-s18-bao-hanh.
- Ngoài phạm vi: hóa đơn điện tử; thuộc epic-s19-hoa-don. PDF ở đây chỉ là phiếu bán hàng.
- Bàn giao: sự kiện đơn hoàn thành, đơn hủy và hoàn tiền cho các epic sau.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S10, luong
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã DH-01, DH-02, DH-03, DH-04, DH-05, DH-06 (nhập tay), DH-07, DH-08 (hủy đơn), KHO-07, KH-15, KH-16

## Notes

- Assumption: Đường dẫn xác nhận tiền và hoàn tiền dùng mã đơn, vì giai đoạn này mỗi đơn có tối đa một khoản thu và một khoản hoàn.
- Assumption: Giao lại dùng hàng vẫn ở đơn vị vận chuyển nên không đổi tồn; hàng đã về kho thì chỉ hủy đơn.
- Assumption: COD chỉ ghi đã nhận tiền khi đơn đang giao.
- Assumption: Trạng thái thanh toán "Chờ đối soát" chưa cần khi đối soát bằng tay.
