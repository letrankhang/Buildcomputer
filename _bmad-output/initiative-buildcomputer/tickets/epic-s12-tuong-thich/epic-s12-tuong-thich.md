---
type: epic
title: "Khách dựng cấu hình PC và biết ngay chỗ không khớp"
parent: "initiative-buildcomputer"
covers: [E12]
okrs: [OKR-2]
invariants: [INV-3, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Khách dựng cấu hình PC và biết ngay chỗ không khớp

## Description

S12, giai đoạn 2, cỡ L. Chức năng: BP-01, BP-02, BP-03, BP-04, BP-05, BP-06, BP-07, BP-08, BP-09, BP-10, BP-15, BP-17, BP-18.

## Outcome

Khách chọn linh kiện theo thứ tự bất kỳ và thấy lỗi tương thích, tổng tiền, công suất sau mỗi lần đổi.

## OKRs

| ID | Measure | Baseline | Passable | Good | Excellent | How Measured | Owning Stories |
| --- | --- | --- | --- | --- | --- | --- | --- |
| OKR-2 | Thời gian kiểm tra tương thích một cấu hình đầy đủ | chưa đo | dưới 1 giây | chưa đặt | chưa đặt | Test tự động | chưa chia |

## Invariants

- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Mỗi luật có test đạt, không đạt và thiếu dữ liệu.
- Kiểm tra một cấu hình đầy đủ dưới 1 giây (OKR-2).
- Ví dụ 405W ra khuyến nghị 550W.

## Boundaries

- Ngoài phạm vi: lưu, chia sẻ và mua cấu hình; thuộc epic-s13-cau-hinh.
- Ngoài phạm vi: phí lắp ráp; thuộc epic-s14-lap-rap.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S12, pattern
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã BP-01, BP-02, BP-03, BP-04, BP-05, BP-06, BP-07, BP-08, BP-09, BP-10, BP-15, BP-17, BP-18

## Notes

- Open question: Kỹ thuật viên của cửa hàng xác nhận hệ số 1,3 và mức 60W cho phần còn lại. Phương án tạm: dùng hai giá trị này.
