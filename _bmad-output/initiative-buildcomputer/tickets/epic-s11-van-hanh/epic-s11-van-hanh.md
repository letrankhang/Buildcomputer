---
type: epic
title: "Cửa hàng phát hành được và Admin thấy doanh thu"
parent: "initiative-buildcomputer"
covers: [E11]
okrs: [OKR-3]
invariants: [INV-1, INV-3, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Cửa hàng phát hành được và Admin thấy doanh thu

## Description

S11, giai đoạn 1, cỡ M. Chức năng: AD-01, AD-07, AD-09.

## Outcome

Admin theo dõi doanh thu, tự sửa thông tin cửa hàng, và hệ thống chạy thật có sao lưu, cảnh báo.

## OKRs

| ID | Measure | Baseline | Passable | Good | Excellent | How Measured | Owning Stories |
| --- | --- | --- | --- | --- | --- | --- | --- |
| OKR-3 | Thời gian hoạt động mỗi tháng | chưa đo | 99,5% | chưa đặt | chưa đặt | Giám sát từ ngoài, xem hằng tháng | chưa chia |

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E11-REQ-01 — Cấu hình cửa hàng:** Người có quyền `settings:write` phải sửa được tên, hotline, email, địa chỉ, tài khoản nhận chuyển khoản và số giờ chờ; mỗi lần sửa được ghi nhật ký.
- **E11-REQ-02 — Thông tin cho khách:** Tên và liên hệ phải hiện ở đầu, cuối trang và trên phiếu bán hàng; tài khoản ngân hàng không có trong API công khai.
- **E11-REQ-03 — Doanh thu:** Doanh thu phải bằng tiền hàng trừ giảm giá của đơn hoàn thành, theo ngày hoàn thành giờ Việt Nam, không gồm phí giao hàng.
- **E11-REQ-04 — Tổng quan:** Người có quyền `report:view` phải thấy doanh thu, số đơn, việc chờ xử lý, hàng sắp hết và biểu đồ theo ngày hoặc tháng.
- **E11-REQ-05 — Header bảo mật:** Nginx phải gửi CSP, X-Content-Type-Options, Referrer-Policy, và HSTS khi khách dùng HTTPS.
- **E11-REQ-06 — Sao lưu và khôi phục:** Hệ thống phải sao lưu dữ liệu và ảnh mỗi ngày, giữ 30 ngày, và có lệnh chứng minh bản sao lưu khôi phục được.
- **E11-REQ-07 — Giám sát:** Hệ thống phải đo thời gian hoạt động (OKR-3) và gửi cảnh báo khi trang sập, API lỗi 5xx nhiều, việc nền kẹt quá 5 phút hoặc thiếu bản sao lưu.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Admin sửa thông tin cửa hàng và khách thấy ngay | E11-REQ-01, E11-REQ-02 | INV-1, INV-3, INV-8, INV-10 | - |
| **S2** | Admin xem doanh thu và việc cần làm | E11-REQ-03, E11-REQ-04 | INV-1, INV-3, INV-8, INV-10 | - |
| **S3** | Hệ thống chạy thật có bảo vệ, sao lưu và cảnh báo | E11-REQ-05, E11-REQ-06, E11-REQ-07 | INV-1, INV-3, INV-8, INV-10 | - |

## Done when

- Doanh thu khớp cách tính trong đặc tả chức năng.
- Khôi phục thành công từ một bản sao lưu.
- Kịch bản E2E từ đặt hàng đến hoàn thành chạy đạt.
- Giám sát đo được thời gian hoạt động hằng tháng (OKR-3).

## Boundaries

- Ngoài phạm vi: thống kê sản phẩm, khách hàng và xuất file; thuộc epic-s21-bao-cao.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S11, docker
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã AD-01, AD-07, AD-09

## Notes

- Open question: Triển khai ở đâu? Phương án tạm: một VPS chạy Docker Compose, kho ảnh chuẩn S3.
- Assumption: Phí lắp ráp và tiền hoàn một phần chưa có, nên chưa có dòng riêng; đơn đã hoàn thành chưa thể hoàn tiền.
- Assumption: Chạy trên một VPS với Docker Compose; cần thêm dịch vụ kiểm tra từ bên ngoài vì phần giám sát nằm cùng máy chủ.
