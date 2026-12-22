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

## Requirements

- **E12-REQ-01 — 16 luật tương thích:** Hệ thống phải kiểm tra TT-01 đến TT-16, mỗi luật một lớp riêng, và trả lỗi chặn, cảnh báo hoặc chưa đủ dữ liệu.
- **E12-REQ-02 — Thiếu dữ liệu:** IF linh kiện thiếu thông số để kiểm tra, THEN hệ thống phải báo cần nhân viên xác nhận và không coi cấu hình là mua được.
- **E12-REQ-03 — Công suất:** Hệ thống phải khuyến nghị nguồn bằng (CPU + GPU + 60W) nhân 1,3, làm tròn lên bậc 50W, hoặc mức của nhà sản xuất GPU nếu cao hơn.
- **E12-REQ-04 — Tổng tiền và phần còn thiếu:** Mỗi lần đổi linh kiện, API phải trả tổng tiền theo giá hiện tại, phần bắt buộc còn thiếu và kết quả luật trong dưới 1 giây (OKR-2).
- **E12-REQ-05 — Danh sách linh kiện phù hợp:** Danh sách chọn phải mặc định chỉ có linh kiện hợp với các phần đã chọn, và cho bật hiện cả linh kiện không tương thích.
- **E12-REQ-06 — Màn dựng cấu hình:** Khách phải chọn được linh kiện theo thứ tự bất kỳ; khi không khớp thì giữ cả hai món, nêu lý do và mở được danh sách thay thế.
- **E12-REQ-07 — Giữ cấu hình đang dựng:** Cấu hình đang dựng phải còn sau khi tải lại trang.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Máy chủ kiểm tra tương thích, tiền và công suất của một cấu hình | E12-REQ-01, E12-REQ-02, E12-REQ-03, E12-REQ-04 | INV-3, INV-8, INV-10 | - |
| **S2** | Khách dựng cấu hình trên màn Build PC | E12-REQ-05, E12-REQ-06, E12-REQ-07 | INV-3, INV-8, INV-10 | - |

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
- Assumption: Khe M.2 nhận cả NVMe lẫn SATA được khai ở cả hai trường, nên khi hai loại ổ có thể tranh khe thì chỉ cảnh báo.
- Assumption: Đầu 6+2 chân của nguồn dùng được cho ổ cắm 6 chân.
- Assumption: Cấu hình đang dựng nằm trong địa chỉ trang, không dùng localStorage.
