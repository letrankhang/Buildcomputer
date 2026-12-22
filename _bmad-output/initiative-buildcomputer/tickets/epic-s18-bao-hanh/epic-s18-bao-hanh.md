---
type: epic
title: "Khách được bảo hành và đổi trả theo từng serial"
parent: "initiative-buildcomputer"
covers: [E18]
okrs: []
invariants: [INV-1, INV-2, INV-4, INV-6, INV-8, INV-9, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Khách được bảo hành và đổi trả theo từng serial

## Description

S18, giai đoạn 2, cỡ L. Chức năng: KH-18, BH-01, BH-02, BH-03, BH-04, BH-05, BH-06, DH-08 (đổi trả, hoàn tiền).

## Outcome

Khách gửi yêu cầu cho món đã mua, nhân viên tra đúng hạn và khách nhận được kết quả.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-4 — Tồn kho có chứng từ:** Hệ thống phải ghi một biến động kèm chứng từ cho mỗi lần tồn thực tế thay đổi.
- **INV-6 — Dịch vụ ngoài:** Hệ thống phải gọi dịch vụ ngoài bên ngoài transaction cơ sở dữ liệu.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-9 — Đơn là bản chụp:** Đơn hàng phải giữ nguyên tên, giá và số tháng bảo hành tại lúc mua.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E18-REQ-01 — Hồ sơ bảo hành:** WHEN đơn hoàn thành, hệ thống phải ghi hạn bảo hành cho từng serial, tính từ ngày hoàn thành theo số tháng ghi trong đơn.
- **E18-REQ-02 — PC bộ:** Linh kiện của PC bộ ghép phải có hạn bảo hành riêng từng món.
- **E18-REQ-03 — Gửi yêu cầu:** Khách phải gửi được yêu cầu cho sản phẩm trong đơn đã hoàn thành, kèm mô tả và tối đa 5 ảnh.
- **E18-REQ-04 — Hạn đổi trả:** WHILE chưa quá 15 ngày từ ngày hoàn thành, hệ thống phải nhận yêu cầu đổi trả. IF đã sang ngày thứ 16, THEN hệ thống phải từ chối.
- **E18-REQ-05 — Một phiếu đang mở:** Mỗi serial chỉ được có một phiếu đang mở.
- **E18-REQ-06 — Tra cứu:** Nhân viên phải tra được sản phẩm đã bán bằng serial, mã đơn hoặc số điện thoại, kèm hạn và các phiếu trước.
- **E18-REQ-07 — Trạng thái phiếu:** Phiếu phải đi theo Đã tiếp nhận, Đang xử lý, Hoàn tất hoặc Từ chối. Từ chối phải có lý do.
- **E18-REQ-08 — Đổi máy mới:** WHEN đổi sản phẩm, serial mới phải giữ nguyên hạn còn lại, và hàng phải vào ra bằng phiếu kho.
- **E18-REQ-09 — Hàng lỗi:** Hàng lỗi nhận về không được đưa vào tồn bán.
- **E18-REQ-10 — Hoàn tiền:** Hoàn tiền phải chờ kho nhận hàng và Admin duyệt; tổng tiền hoàn không được vượt tiền hàng đã trả và phải trừ khỏi doanh thu.
- **E18-REQ-11 — Báo khách:** WHEN phiếu đổi trạng thái, hệ thống phải gửi email cho khách.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Khách gửi yêu cầu bảo hành, đổi trả | E18-REQ-01, E18-REQ-02, E18-REQ-03, E18-REQ-04, E18-REQ-05 | INV-1, INV-2, INV-4, INV-6, INV-8, INV-9, INV-10 | - |
| **S2** | Nhân viên xử lý phiếu, đổi hàng và hoàn tiền | E18-REQ-06, E18-REQ-07, E18-REQ-08, E18-REQ-09, E18-REQ-10, E18-REQ-11 | INV-1, INV-2, INV-4, INV-6, INV-8, INV-9, INV-10 | - |

## Done when

- Ngày thứ 15 còn được đổi trả, ngày thứ 16 thì không.
- Serial thay thế kế thừa đúng hạn còn lại.

## Boundaries

- Ngoài phạm vi: hóa đơn điều chỉnh khi đổi trả; thuộc epic-s19-hoa-don.
- Bàn giao: sự kiện đổi trả và hoàn tiền sau khi hoàn thành.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S18, pattern
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-18, BH-01, BH-02, BH-03, BH-04, BH-05, BH-06, DH-08 (đổi trả, hoàn tiền)

## Notes

- Assumption: Bảo hành và đổi trả dùng chung bảng warranty_ticket, phân biệt bằng loại phiếu, thay cho bảng return_request riêng.
- Assumption: Hồ sơ bảo hành là bảng warranty_item, chỉ có với đơn hoàn thành từ khi có tính năng này.
- Assumption: Đổi hàng chỉ đổi cùng biến thể. Giao sai mẫu thì kho chỉnh tồn của mẫu kia bằng phiếu kiểm kê.
- Assumption: Ảnh khách gửi có đường dẫn ngẫu nhiên không đoán được, không kiểm tra đăng nhập khi mở ảnh.
- Assumption: Tiền hoàn cho linh kiện của PC bộ do nhân viên nhập, vì từng món không có giá riêng trong đơn.
