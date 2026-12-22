---
type: epic
title: "Admin quản lý tài khoản, quyền và xem nhật ký"
parent: "initiative-buildcomputer"
covers: [E03]
okrs: []
invariants: [INV-1, INV-2, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Admin quản lý tài khoản, quyền và xem nhật ký

## Description

S03, giai đoạn 1, cỡ M. Chức năng: KH-04, AD-02, AD-03, AD-04, AD-08.

## Outcome

Khách tự sửa hồ sơ và địa chỉ; Admin cấp quyền, khóa tài khoản và tra được ai đã làm gì.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-2 — Dữ liệu của khách khác:** IF khách gọi tới dữ liệu của người khác, THEN API phải trả 404.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Done when

- Mỗi API quản trị có test cho vai trò bị từ chối.
- Khóa tài khoản có hiệu lực ngay ở request kế tiếp.
- Không khóa được Admin cuối cùng.

## Boundaries

- Ngoài phạm vi: đăng ký, đăng nhập, quên mật khẩu; thuộc epic-s02-xac-thuc.
- Ngoài phạm vi: phí giao hàng theo tỉnh thành của địa chỉ; thuộc epic-s08-gio-hang.
- Bàn giao: khung trang quản trị và API ghi nhật ký cho các epic sau dùng.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S03, baomat
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-04, AD-02, AD-03, AD-04, AD-08
