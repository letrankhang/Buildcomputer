---
type: epic
title: "Admin quản lý tài khoản, quyền và xem nhật ký"
parent: "initiative-buildcomputer"
covers: [E03]
okrs: []
invariants: [INV-1, INV-2, INV-7, INV-8, INV-10]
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
- **INV-7 — Bí mật trong log:** Hệ thống ở profile `prod` phải loại mật khẩu, token và OTP khỏi log.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E03-REQ-01 — Xem hồ sơ:** WHEN người đã đăng nhập mở trang tài khoản, web phải hiện họ tên, email và số điện thoại của chính họ.
- **E03-REQ-02 — Sửa hồ sơ:** WHEN người dùng lưu họ tên và số điện thoại hợp lệ, API phải cập nhật hồ sơ của chính họ.
- **E03-REQ-03 — Sổ địa chỉ:** WHEN người dùng thêm, sửa hoặc xóa địa chỉ của mình, API phải lưu thay đổi đó.
- **E03-REQ-04 — Địa chỉ mặc định:** WHILE người dùng có ít nhất một địa chỉ, API phải giữ đúng một địa chỉ mặc định.
- **E03-REQ-05 — Địa chỉ của người khác:** IF người dùng gọi tới địa chỉ không phải của mình, THEN API phải trả 404.
- **E03-REQ-06 — Giới hạn sổ địa chỉ:** IF sổ đã có 20 địa chỉ, THEN API phải từ chối thêm và nêu lý do.
- **E03-REQ-07 — Cần đăng nhập:** IF khách chưa đăng nhập mở trang tài khoản, THEN web phải đưa họ tới trang đăng nhập rồi quay lại trang đó.
- **E03-REQ-08 — Khung quản trị:** WHEN nhân viên mở trang quản trị, web phải chỉ hiện các mục mà họ có quyền.
- **E03-REQ-09 — Chặn trang quản trị:** IF người mở trang quản trị không có quyền quản trị nào, THEN web phải không hiện nội dung quản trị.
- **E03-REQ-10 — Danh sách tài khoản:** WHEN người có quyền `user:manage` tìm tài khoản, API phải trả danh sách theo trang, lọc được theo email, họ tên, vai trò và trạng thái.
- **E03-REQ-11 — Tạo tài khoản nhân viên:** WHEN người có quyền `user:manage` tạo tài khoản nhân viên, API phải tạo tài khoản chưa có mật khẩu và gửi email mời đặt mật khẩu.
- **E03-REQ-12 — Sửa tài khoản:** WHEN người có quyền `user:manage` sửa họ tên, số điện thoại hoặc vai trò, API phải lưu thay đổi.
- **E03-REQ-13 — Khóa tài khoản:** WHEN tài khoản bị khóa, API phải từ chối access token, phiên và lần đăng nhập của tài khoản đó ngay ở request kế tiếp.
- **E03-REQ-14 — Mở khóa:** WHEN tài khoản được mở khóa, người dùng phải đăng nhập lại được.
- **E03-REQ-15 — Admin cuối cùng:** IF một thao tác làm hệ thống không còn Admin nào đang hoạt động, THEN API phải từ chối, kể cả khi nhiều thao tác chạy cùng lúc.
- **E03-REQ-16 — Tự khóa mình:** IF người quản lý tự khóa hoặc tự đổi vai trò, quyền của mình, THEN API phải từ chối.
- **E03-REQ-17 — Quyền cấp thêm:** WHEN Admin cấp thêm hoặc thu lại một quyền của nhân viên, thay đổi phải có hiệu lực ngay ở request kế tiếp.
- **E03-REQ-18 — Không vượt quyền:** IF người quản lý không phải Admin gán vai trò Admin, sửa tài khoản Admin hoặc cấp quyền mà chính họ không có, THEN API phải trả 403.
- **E03-REQ-19 — Ghi nhật ký:** WHEN có đăng nhập của nhân viên, tạo, sửa, khóa, mở khóa tài khoản hoặc đổi quyền, API phải ghi nhật ký trong cùng transaction với thay đổi.
- **E03-REQ-20 — Nội dung nhật ký:** API phải ghi người làm, thời điểm, hành động, đối tượng, IP và giá trị trước, sau; không ghi mật khẩu hay token.
- **E03-REQ-21 — Nhật ký không sửa được:** API phải không cung cấp cách sửa hay xóa nhật ký, và cơ sở dữ liệu phải từ chối cập nhật, xóa.
- **E03-REQ-22 — Xem nhật ký:** WHEN người có quyền `audit:read` mở nhật ký, API phải trả theo trang, lọc được theo người làm, hành động và khoảng thời gian.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Khách quản lý hồ sơ và sổ địa chỉ | E03-REQ-01, E03-REQ-02, E03-REQ-03, E03-REQ-04, E03-REQ-05, E03-REQ-06, E03-REQ-07 | INV-2, INV-8, INV-10 | - |
| **S2** | Admin quản lý tài khoản và quyền | E03-REQ-08, E03-REQ-09, E03-REQ-10, E03-REQ-11, E03-REQ-12, E03-REQ-13, E03-REQ-14, E03-REQ-15, E03-REQ-16, E03-REQ-17, E03-REQ-18, E03-REQ-19, E03-REQ-20, E03-REQ-21 | INV-1, INV-7, INV-8, INV-10 | - |
| **S3** | Admin xem nhật ký hệ thống | E03-REQ-22 | INV-1, INV-8, INV-10 | - |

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

## Notes

- Assumption: Email hiện trong hồ sơ nhưng chưa đổi được, vì email là tên đăng nhập và đổi cần xác nhận bằng OTP ở cả hai địa chỉ.
- Assumption: Địa chỉ gồm người nhận, số điện thoại, tỉnh thành, phường xã và số nhà, đường. Không có quận huyện, theo đơn vị hành chính hai cấp từ 01/07/2025. Tỉnh thành chọn từ danh sách 34 đơn vị, phường xã nhập tay.
- Assumption: Admin không đặt mật khẩu hộ nhân viên. Nhân viên nhận email mời và tự đặt mật khẩu ở trang quên mật khẩu.
- Assumption: Quyền cấp thêm chỉ cộng vào quyền của vai trò, không trừ bớt. Chỉ nhân viên được cấp thêm quyền.
- Assumption: Ở epic này chỉ Admin có sẵn `user:manage` và `audit:read`. Epic sau tự thêm quyền của mình.
- Decision: Không cần đếm số Admin. Không ai tự khóa hay tự hạ quyền mình, và mọi thao tác chạy lần lượt trên một khóa, nên luôn còn ít nhất một Admin đang hoạt động.
