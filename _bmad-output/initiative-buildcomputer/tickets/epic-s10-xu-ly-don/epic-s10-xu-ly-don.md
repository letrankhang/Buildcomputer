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
