---
type: epic
title: "Khách lưu, chia sẻ và mua cả cấu hình"
parent: "initiative-buildcomputer"
covers: [E13]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Khách lưu, chia sẻ và mua cả cấu hình

## Description

S13, giai đoạn 2, cỡ M. Chức năng: BP-11, BP-12, BP-13, BP-14 (cấu hình mẫu), BP-16, BP-19.

## Outcome

Khách giữ lại cấu hình, gửi cho người khác, bắt đầu từ mẫu và đưa cả bộ vào giỏ.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E13-REQ-01 — Lưu cấu hình:** Khách đã đăng nhập phải lưu, sửa, xóa được cấu hình của mình, kể cả khi chưa đủ phần; cấu hình đang dựng phải còn sau khi đăng nhập.
- **E13-REQ-02 — Giá hiện tại:** Khi mở lại, hệ thống phải tính theo giá hiện tại và nêu món nào đổi giá hoặc không đủ hàng.
- **E13-REQ-03 — Chia sẻ:** Đường dẫn chia sẻ phải chỉ cho xem, không có tên cấu hình hay thông tin người tạo, và chủ cấu hình ngừng chia sẻ được.
- **E13-REQ-04 — Mua cả bộ:** Hệ thống phải thêm toàn bộ linh kiện vào giỏ hoặc không thêm món nào; cấu hình có lỗi thì không mua được, có lưu ý thì khách phải xác nhận đã đọc.
- **E13-REQ-05 — Món thay thế:** WHEN một món không đủ hàng, hệ thống phải mở được danh sách món thay thế hợp với các phần còn lại.
- **E13-REQ-06 — Cấu hình mẫu:** Người có quyền `product:write` phải tạo, ẩn, xóa được cấu hình mẫu theo nhu cầu; mẫu phải đủ phần và tương thích.
- **E13-REQ-07 — Gợi ý:** Hệ thống phải gợi ý mẫu đúng nhu cầu, còn đủ hàng, không vượt ngân sách, mẫu gần ngân sách nhất đứng trước.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Khách lưu, chia sẻ và mua cả bộ cấu hình | E13-REQ-01, E13-REQ-02, E13-REQ-03, E13-REQ-04, E13-REQ-05 | INV-1, INV-2, INV-3, INV-8, INV-10 | - |
| **S2** | Khách nhận cấu hình mẫu theo nhu cầu và ngân sách | E13-REQ-06, E13-REQ-07 | INV-1, INV-2, INV-3, INV-8, INV-10 | - |

## Done when

- Trang chia sẻ không lộ thông tin người tạo.
- Một món hết hàng thì không món nào vào giỏ.

## Boundaries

- Ngoài phạm vi: tự ghép linh kiện theo ngân sách; thuộc epic-s23-goi-y.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S13, frontend
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã BP-11, BP-12, BP-13, BP-14 (cấu hình mẫu), BP-16, BP-19

## Notes

- Assumption: Mẫu không lưu khoảng ngân sách riêng, vì tổng tiền tính theo giá hiện tại.
- Assumption: Mỗi khách lưu tối đa 50 cấu hình.
- Assumption: Muốn đổi linh kiện của mẫu thì tạo mẫu mới từ màn Build PC.
