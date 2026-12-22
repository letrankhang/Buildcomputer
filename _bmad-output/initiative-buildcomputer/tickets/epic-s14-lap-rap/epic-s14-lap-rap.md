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

## Requirements

- **E14-REQ-01 — Chọn lắp ráp:** Khi mua cả bộ, khách phải tự chọn lắp ráp hay chỉ mua linh kiện, không chọn sẵn, và thấy phí trước khi thêm vào giỏ.
- **E14-REQ-02 — Phí:** Hệ thống phải cộng một lần phí cho mỗi bộ, thành dòng riêng trong đơn.
- **E14-REQ-03 — Bộ thiếu món:** IF khách bỏ một món của bộ cần lắp, THEN hệ thống phải gỡ dịch vụ lắp ráp và báo cho khách.
- **E14-REQ-04 — Phiếu lắp ráp:** WHEN đơn có máy cần lắp được xác nhận, hệ thống phải tạo một phiếu đi qua Chờ linh kiện, Đang lắp, Đang kiểm tra, Đạt.
- **E14-REQ-05 — Xuất linh kiện:** Kho phải giao linh kiện kèm serial cho kỹ thuật viên; tồn thực tế giảm ngay lúc đó.
- **E14-REQ-06 — Chặn giao:** IF máy chưa kiểm tra đạt, THEN hệ thống phải từ chối giao đơn.
- **E14-REQ-07 — Thay món lỗi:** WHEN thay linh kiện lỗi, hệ thống phải nhận món lỗi về, loại khỏi hàng bán, xuất món mới và đổi serial trong đơn.
- **E14-REQ-08 — Hủy đơn:** Khi hủy đơn, hệ thống phải trả linh kiện về kho và giữ lại phí lắp nếu máy đã bắt đầu lắp.
- **E14-REQ-09 — PC bộ ghép:** Mẫu PC ghép phải lấy linh kiện từ cấu hình mẫu qua đủ luật tương thích; số bộ bán được tính theo linh kiện và đơn giữ từng linh kiện.
- **E14-REQ-10 — Đổi cách quản lý:** IF còn đơn chưa hoàn tất có mẫu PC, THEN hệ thống phải từ chối đổi cách quản lý tồn của mẫu đó.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Khách mua cấu hình kèm lắp ráp, cửa hàng lắp và giao máy | E14-REQ-01, E14-REQ-02, E14-REQ-03, E14-REQ-04, E14-REQ-05, E14-REQ-06, E14-REQ-07, E14-REQ-08 | INV-1, INV-3, INV-4, INV-5, INV-8, INV-10 | - |
| **S2** | Admin bán PC bộ ghép từ linh kiện | E14-REQ-09, E14-REQ-10 | INV-1, INV-3, INV-4, INV-5, INV-8, INV-10 | - |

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
- Assumption: Một đơn có một phiếu, kể cả khi có nhiều máy.
- Assumption: Giao linh kiện và thay món lỗi cần quyền kho; nhận phiếu và ghi kết quả cần quyền lắp ráp.
- Assumption: Món thay phải cùng loại; hết hàng thì cửa hàng hủy đơn hoặc chờ nhập.
- Assumption: Phí lắp ráp để trống nghĩa là cửa hàng chưa nhận lắp ráp.
