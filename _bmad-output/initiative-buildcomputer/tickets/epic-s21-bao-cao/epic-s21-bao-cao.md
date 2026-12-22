---
type: epic
title: "Admin xem và xuất báo cáo kinh doanh"
parent: "initiative-buildcomputer"
covers: [E21]
okrs: []
invariants: [INV-1, INV-3, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Admin xem và xuất báo cáo kinh doanh

## Description

S21, giai đoạn 2, cỡ M. Chức năng: AD-10, AD-11, AD-12.

## Outcome

Admin thấy hàng bán chạy, hàng tồn lâu, nhóm khách, và tải được file Excel hoặc PDF.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E21-REQ-01 — Bán chạy:** Hệ thống phải liệt kê sản phẩm bán chạy trong khoảng ngày, kèm số lượng và doanh thu sau giảm giá.
- **E21-REQ-02 — Tồn lâu:** Hệ thống phải liệt kê hàng còn trong kho mà không nhập, không xuất trong 60 ngày.
- **E21-REQ-03 — Khách hàng:** Hệ thống phải đếm khách mua lần đầu, khách mua lại và xếp khách mua nhiều.
- **E21-REQ-04 — Khớp đơn hàng:** Số liệu phải khớp truy vấn trực tiếp trên đơn hàng hoàn thành, theo ngày Việt Nam.
- **E21-REQ-05 — Tổng tiền:** Báo cáo phải tách tiền hàng, giảm giá, tiền hoàn, phí giao hàng và phí lắp ráp.
- **E21-REQ-06 — Tải file:** Admin phải tải được Excel và PDF. Xuất 50.000 đơn không được làm tràn bộ nhớ.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Admin xem và tải báo cáo kinh doanh | E21-REQ-01, E21-REQ-02, E21-REQ-03, E21-REQ-04, E21-REQ-05, E21-REQ-06 | INV-1, INV-3, INV-8, INV-10 | - |

## Done when

- Số liệu khớp truy vấn trực tiếp trên đơn hàng.
- Xuất 50.000 dòng không làm tràn bộ nhớ.

## Boundaries

- Ngoài phạm vi: phân tích nâng cao; chưa có yêu cầu cụ thể.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S21, dulieu
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã AD-10, AD-11, AD-12

## Notes

- Assumption: Bán chạy tính lúc đơn hoàn thành, không trừ hàng trả lại sau đó; tiền hoàn được trừ ở phần tổng.
- Assumption: Mỗi file Excel có tối đa 100.000 đơn. Khoảng lớn hơn thì phải chia nhỏ.
- Assumption: Chưa có lãi gộp, vì đơn hàng chưa ghi giá vốn.
