---
type: epic
title: "Khách gom hàng vào giỏ và biết phí giao"
parent: "initiative-buildcomputer"
covers: [E08]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: medium
---

# Khách gom hàng vào giỏ và biết phí giao

## Description

S08, giai đoạn 1, cỡ M. Chức năng: KH-12, BS-01.

## Outcome

Khách có giỏ trước khi đăng nhập, không mất giỏ sau khi đăng nhập và thấy phí giao theo tỉnh thành.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-3 — Tiền:** Hệ thống phải lưu và tính tiền bằng số nguyên, đơn vị đồng.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E08-REQ-01 — Thêm vào giỏ:** WHEN khách thêm sản phẩm đang bán, API phải cộng số lượng vào giỏ và trả giỏ mới.
- **E08-REQ-02 — Đổi và xóa:** WHEN khách đổi số lượng hoặc xóa sản phẩm, API phải trả giỏ với giá và tiền hàng tính lại ở máy chủ.
- **E08-REQ-03 — Không vượt tồn:** IF số lượng muốn mua lớn hơn tồn khả dụng, THEN API phải từ chối và nêu số còn lại.
- **E08-REQ-04 — Giỏ có vấn đề:** IF sản phẩm trong giỏ ngừng bán, hết hoặc không đủ hàng, THEN giỏ phải nêu rõ từng dòng và báo chưa đặt được.
- **E08-REQ-05 — Giỏ của khách chưa đăng nhập:** WHILE khách chưa đăng nhập, hệ thống phải giữ giỏ ở máy chủ theo mã ngẫu nhiên trong cookie HttpOnly, tối đa 30 ngày từ lần thêm cuối.
- **E08-REQ-06 — Gộp giỏ:** WHEN khách đăng nhập, hệ thống phải gộp giỏ tạm đúng một lần, không vượt tồn khả dụng, và báo nếu có sản phẩm bị bớt.
- **E08-REQ-07 — Giỏ riêng tư:** API phải chỉ cho chủ giỏ xem và sửa giỏ, và từ chối yêu cầu sửa từ website khác.
- **E08-REQ-08 — Phí giao:** WHEN khách chọn tỉnh thành, API phải trả phí giao của tỉnh đó.
- **E08-REQ-09 — Tỉnh chưa phục vụ:** IF tỉnh chưa có phí, THEN API phải từ chối và mời khách liên hệ.
- **E08-REQ-10 — Bảng phí:** WHEN người có quyền `shipping:write` lưu bảng phí, API phải áp dụng ngay và ghi nhật ký phần thay đổi.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Khách gom hàng vào giỏ | E08-REQ-01, E08-REQ-02, E08-REQ-03, E08-REQ-04, E08-REQ-05 | INV-1, INV-2, INV-3, INV-8, INV-10 | - |
| **S2** | Giỏ tạm vào tài khoản khi đăng nhập | E08-REQ-06, E08-REQ-07 | INV-1, INV-2, INV-3, INV-8, INV-10 | - |
| **S3** | Admin đặt phí, khách biết phí giao | E08-REQ-08, E08-REQ-09, E08-REQ-10 | INV-1, INV-2, INV-3, INV-8, INV-10 | - |

## Done when

- Gộp giỏ không vượt quá tồn khả dụng.
- Tỉnh chưa có phí thì báo rõ và không cho đặt.

## Boundaries

- Ngoài phạm vi: tạo đơn và giữ hàng; thuộc epic-s09-dat-hang.
- Ngoài phạm vi: mã giảm giá; thuộc epic-s16-khuyen-mai.
- Touch point: trang chi tiết sản phẩm; chủ quản: epic-s07-cua-hang. Epic làm sau sẽ nối nút thêm vào giỏ.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S08, frontend
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-12, BS-01

## Notes

- Assumption: Đặc tả lưu giỏ tạm trong localStorage, nhưng AGENTS.md cấm lưu dữ liệu ở đó; giỏ tạm được giữ ở máy chủ, nên GET /cart và các API sửa giỏ mở cho cả khách chưa đăng nhập.
- Assumption: Mỗi sản phẩm tối đa 99 cái, mỗi giỏ tối đa 50 loại.
- Assumption: Nút đặt hàng trong giỏ được nối ở epic S09.
