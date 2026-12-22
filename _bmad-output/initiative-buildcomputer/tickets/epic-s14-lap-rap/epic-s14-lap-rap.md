---
type: epic
title: "Khách mua PC được lắp và kiểm tra sẵn"
parent: "initiative-buildcomputer"
covers: [E14]
okrs: []
invariants: [INV-1, INV-3, INV-4, INV-5, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Khách mua PC được lắp và kiểm tra sẵn

## Description

S14, giai đoạn 2, cỡ L. Chức năng: BS-02, BS-03, BS-04.

## Outcome

Khách chọn lắp ráp có phí, kỹ thuật viên theo từng phiếu, và Admin bán được PC ghép từ linh kiện.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-4 — Tồn kho có chứng từ:** Hệ thống phải ghi một biến động kèm chứng từ cho mỗi lần tồn thực tế thay đổi.
- **INV-5 — Không bán quá tồn:** IF tồn khả dụng không đủ, THEN hệ thống phải từ chối giữ hàng cho cả đơn.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Bộ ghép giữ đúng từng linh kiện khi có đơn.
- Đơn chưa kiểm tra đạt thì không giao được.
- Đổi linh kiện lỗi thì serial trong đơn được cập nhật.

## Boundaries

- Ngoài phạm vi: PC bộ tồn riêng; đã bán như sản phẩm thường từ epic-s05-san-pham.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S14, dulieu
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã BS-02, BS-03, BS-04

## Notes

- Open question: Phí lắp ráp bao nhiêu, và hủy sau khi đã lắp có mất phí không? Phương án tạm: một mức phí cho mỗi bộ, không hoàn sau khi đã lắp.
