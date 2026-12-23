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

## Requirements

- **E23-REQ-01 — Nhu cầu:** Khách phải nhập được mục đích, ngân sách, RAM và dung lượng SSD tối thiểu.
- **E23-REQ-02 — Tương thích:** Mỗi phương án phải đủ linh kiện, còn hàng và qua mọi luật tương thích, không có cảnh báo.
- **E23-REQ-03 — Ngân sách:** Tổng tiền linh kiện không được vượt ngân sách.
- **E23-REQ-04 — So sánh:** Khách phải thấy cạnh nhau tối đa ba phương án: cân bằng, ưu tiên món chính và tiết kiệm.
- **E23-REQ-05 — Ngân sách thấp:** WHEN không ghép được bộ nào, hệ thống phải báo giá của bộ rẻ nhất theo yêu cầu đó.
- **E23-REQ-06 — Tải máy chủ:** Hệ thống phải giới hạn 30 lần ghép mỗi phút cho một địa chỉ.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Khách nhận và so sánh các bộ PC ghép theo ngân sách | E23-REQ-01, E23-REQ-02, E23-REQ-03, E23-REQ-04, E23-REQ-05, E23-REQ-06 | INV-3, INV-8, INV-10 | - |

## Done when

- Mọi kết quả đạt luật tương thích và không vượt ngân sách.

## Boundaries

- Ngoài phạm vi: cấu hình mẫu do Admin tạo; thuộc epic-s13-cau-hinh.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S23, api
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã BP-14 (thông minh)

## Notes

- Assumption: Chưa có điểm hiệu năng, nên giá được dùng thay cho sức mạnh của CPU, card đồ họa, mainboard, nguồn và vỏ máy. RAM và ổ cứng tính theo dung lượng.
- Assumption: Ngân sách chỉ gồm tiền linh kiện, chưa gồm phí lắp ráp và phí giao hàng.
- Assumption: Phương án tiết kiệm dùng tối đa 80% ngân sách. Ổ HDD không được chọn làm ổ duy nhất.
