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
