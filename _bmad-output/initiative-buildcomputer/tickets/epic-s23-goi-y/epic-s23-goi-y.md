---
type: epic
title: "Hệ thống tự ghép cấu hình theo ngân sách"
parent: "initiative-buildcomputer"
covers: [E23]
okrs: []
invariants: [INV-3, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Hệ thống tự ghép cấu hình theo ngân sách

## Description

S23, giai đoạn 3, cỡ L. Chức năng: BP-14 (thông minh).

## Outcome

Khách nhập nhu cầu, ngân sách và nhận phương án mua được ngay.

## Invariants

- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Mọi kết quả đạt luật tương thích và không vượt ngân sách.

## Boundaries

- Ngoài phạm vi: cấu hình mẫu do Admin tạo; thuộc epic-s13-cau-hinh.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S23, api
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã BP-14 (thông minh)
