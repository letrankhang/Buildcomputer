---
type: epic
title: "Khách và nhân viên đăng nhập an toàn"
parent: "initiative-buildcomputer"
covers: [E02]
okrs: []
invariants: [INV-1, INV-6, INV-7, INV-8, INV-10]
sources: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
companions: []
after: []
refined: false
risk: high
---

# Khách và nhân viên đăng nhập an toàn

## Description

S02, giai đoạn 1, cỡ M. Chức năng: KH-01, KH-02, KH-03. Epic này cũng tạo nền phân quyền mà mọi API sau dùng.

## Outcome

Khách tự đăng ký, đăng nhập và lấy lại mật khẩu; nhân viên đăng nhập bằng cùng cơ chế.

## Invariants

- **INV-1 — Kiểm tra quyền:** API phải kiểm tra quyền dạng `đối_tượng:hành_động` ở máy chủ, không kiểm tra tên vai trò.
- **INV-6 — Dịch vụ ngoài:** Hệ thống phải gọi dịch vụ ngoài bên ngoài transaction cơ sở dữ liệu.
- **INV-7 — Bí mật trong log:** Hệ thống ở profile `prod` phải loại mật khẩu, token và OTP khỏi log.
- **INV-8 — Mẫu lỗi:** API phải trả mọi lỗi theo mẫu ProblemDetail, kèm `code` và câu tiếng Việt.
- **INV-10 — Thiết bị và bàn phím:** Giao diện phải dùng được từ bề ngang 360px và chỉ bằng bàn phím.

## Requirements

- **E02-REQ-01 — Đăng nhập:** WHEN người dùng gửi đúng email và mật khẩu, API phải mở một phiên mới.
- **E02-REQ-02 — Access token:** API phải ký access token bằng RS256, hạn 15 phút, chỉ chứa mã người dùng, vai trò, quyền và `ver`.
- **E02-REQ-03 — Cookie refresh:** API phải đặt refresh token trong cookie `HttpOnly`, `Secure`, `SameSite=Strict`, `Path=/api/v1/auth`.
- **E02-REQ-04 — Refresh token lưu dạng băm:** API phải chỉ lưu băm SHA-256 của refresh token.
- **E02-REQ-05 — Hạn phiên:** API phải đặt hạn refresh token là 14 ngày với khách và 12 giờ với nhân viên.
- **E02-REQ-06 — Xoay vòng:** WHEN trình duyệt làm mới phiên, API phải thay refresh token cũ bằng token mới.
- **E02-REQ-07 — Dùng lại token cũ:** IF một refresh token đã dùng được gửi lại, THEN API phải hủy cả phiên đó.
- **E02-REQ-08 — Nhiều tab:** WHILE nhiều tab cùng cần làm mới phiên, web phải làm mới lần lượt để không tab nào bị đăng xuất.
- **E02-REQ-09 — Nhiều request:** WHEN nhiều request trong một tab cùng nhận 401, web phải chỉ làm mới phiên một lần.
- **E02-REQ-10 — Tải lại trang:** WHEN người dùng tải lại trang trong hạn phiên, web phải khôi phục phiên mà không hỏi mật khẩu.
- **E02-REQ-11 — Đăng xuất:** WHEN người dùng đăng xuất, API phải hủy phiên hiện tại.
- **E02-REQ-12 — Token bị thu hồi:** IF `ver` trong access token cũ hơn giá trị hiện tại, THEN API phải trả 401.
- **E02-REQ-13 — Redis lỗi khi kiểm tra token:** IF Redis lỗi, THEN API phải đọc `token_version` từ PostgreSQL.
- **E02-REQ-14 — Chống CSRF:** IF header `Origin` không thuộc website, THEN API phải từ chối làm mới phiên và đăng xuất.
- **E02-REQ-15 — Không lộ tài khoản khi đăng nhập:** IF email không tồn tại hoặc mật khẩu sai, THEN API phải trả cùng một lỗi trong thời gian tương đương.
- **E02-REQ-16 — Giới hạn theo tài khoản:** IF một tài khoản nhập sai 5 lần trong 15 phút, THEN API phải trả 429 kèm `Retry-After`.
- **E02-REQ-17 — Giới hạn theo IP:** IF một IP vượt giới hạn đăng nhập, THEN API phải trả 429 kèm `Retry-After`.
- **E02-REQ-18 — Mặc định cần đăng nhập:** IF request chưa đăng nhập gọi API không được khai báo công khai, THEN API phải trả 401.
- **E02-REQ-19 — Thiếu quyền:** IF người dùng thiếu quyền mà API yêu cầu, THEN API phải trả 403.
- **E02-REQ-20 — Băm mật khẩu:** API phải băm mật khẩu bằng Argon2id với 19 MiB bộ nhớ, 2 vòng, 1 luồng.
- **E02-REQ-21 — Admin đầu tiên:** IF chưa có Admin nào khi khởi động, THEN API phải tạo một Admin từ biến môi trường.
- **E02-REQ-22 — Gửi đăng ký:** WHEN khách gửi thông tin đăng ký hợp lệ, API phải gửi OTP 6 số tới email đó.
- **E02-REQ-23 — Hoàn tất đăng ký:** WHEN khách nhập đúng OTP đăng ký, API phải mở tài khoản với vai trò Khách hàng.
- **E02-REQ-24 — Email đã có tài khoản:** IF email đăng ký đã có tài khoản, THEN API phải trả 409 ngay và không gửi thư.
- **E02-REQ-25 — Mật khẩu hợp lệ:** IF mật khẩu ngoài khoảng 10 đến 128 ký tự hoặc thuộc nhóm phổ biến, THEN API phải từ chối và nêu lý do.
- **E02-REQ-26 — Lưu OTP:** API phải chỉ lưu HMAC của OTP trong Redis, hạn 5 phút.
- **E02-REQ-27 — Nhập sai OTP:** IF khách nhập sai OTP 5 lần, THEN API phải hủy mã đó.
- **E02-REQ-28 — Gửi lại OTP:** IF khách yêu cầu mã mới trong 60 giây kể từ lần gửi trước, THEN API phải từ chối và báo số giây còn lại.
- **E02-REQ-29 — Giới hạn gửi OTP:** IF một IP hoặc một người nhận vượt giới hạn gửi OTP, THEN API phải trả 429 kèm `Retry-After`.
- **E02-REQ-30 — Redis lỗi khi gửi OTP:** IF Redis lỗi, THEN API phải tạm ngưng gửi OTP và báo rõ cho khách.
- **E02-REQ-31 — Quên mật khẩu:** WHEN ai đó yêu cầu đặt lại mật khẩu, API phải trả cùng một phản hồi dù tài khoản có tồn tại hay không.
- **E02-REQ-32 — Đặt lại mật khẩu:** WHEN khách nhập đúng OTP và mật khẩu mới hợp lệ, API phải thay mật khẩu.
- **E02-REQ-33 — Hủy phiên sau khi đặt lại:** WHEN mật khẩu được đặt lại, API phải hủy mọi phiên và access token cũ của tài khoản.
- **E02-REQ-34 — Lỗi trên form:** IF API trả lỗi theo trường, THEN form phải hiện câu lỗi cạnh trường đó.
- **E02-REQ-35 — Đăng ký bằng số điện thoại:** WHEN khách đăng ký bằng số điện thoại, API phải gửi OTP qua Zalo.
- **E02-REQ-36 — Số không dùng Zalo:** IF số điện thoại không dùng Zalo, THEN web phải mời khách đăng ký bằng email.
- **E02-REQ-37 — Đăng nhập bằng số điện thoại:** WHEN khách gửi đúng số điện thoại và mật khẩu, API phải mở một phiên mới.
- **E02-REQ-38 — Đặt lại qua Zalo:** WHEN khách quên mật khẩu bằng số điện thoại, API phải gửi OTP qua Zalo.
- **E02-REQ-39 — Chưa cấu hình Zalo:** WHILE Zalo chưa được cấu hình, web phải chỉ hiện lựa chọn email.
- **E02-REQ-40 — Đồng ý chính sách:** WHEN khách đăng ký, API phải bắt buộc khách đồng ý chính sách bảo mật và lưu thời điểm đồng ý.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Người dùng đăng nhập và giữ phiên an toàn | E02-REQ-01, E02-REQ-02, E02-REQ-03, E02-REQ-04, E02-REQ-05, E02-REQ-06, E02-REQ-07, E02-REQ-08, E02-REQ-09, E02-REQ-10, E02-REQ-11, E02-REQ-12, E02-REQ-13, E02-REQ-14, E02-REQ-15, E02-REQ-16, E02-REQ-17, E02-REQ-18, E02-REQ-19, E02-REQ-20, E02-REQ-21 | INV-1, INV-7, INV-8, INV-10 | - |
| **S2** | Khách đăng ký và lấy lại mật khẩu bằng email | E02-REQ-22, E02-REQ-23, E02-REQ-24, E02-REQ-25, E02-REQ-26, E02-REQ-27, E02-REQ-28, E02-REQ-29, E02-REQ-30, E02-REQ-31, E02-REQ-32, E02-REQ-33, E02-REQ-34, E02-REQ-40 | INV-6, INV-7, INV-8, INV-10 | - |
| **S3** | Khách dùng số điện thoại với OTP qua Zalo | E02-REQ-35, E02-REQ-36, E02-REQ-37, E02-REQ-38, E02-REQ-39 | INV-6, INV-7, INV-8, INV-10 | - |

## Done when

- Dùng lại refresh token cũ thì cả phiên bị hủy.
- Hai tab cùng làm mới phiên không bị đăng xuất.
- Đăng nhập và quên mật khẩu không để lộ email đã tồn tại hay chưa; đăng ký thì báo ngay.
- Khách đăng ký, đăng nhập, đăng xuất và đặt lại mật khẩu bằng email trên Docker Compose.
- Khách đăng ký được bằng số điện thoại khi tài khoản Zalo đã sẵn sàng.

## Boundaries

- Ngoài phạm vi: hồ sơ, sổ địa chỉ, khóa tài khoản, cấp thêm quyền, màn quản lý nhân viên; thuộc epic-s03-phan-quyen.
- Ngoài phạm vi: OTP qua SMS, đăng nhập bằng Google hay Facebook.
- Bàn giao: vai trò, quyền, kiểm tra `token_version` và Admin đầu tiên cho epic-s03-phan-quyen, epic-s04-danh-muc.
- Touch point: mẫu lỗi, outbox và lớp gọi API; chủ quản: S01.

## References

- parent — _bmad-output/initiative-buildcomputer/initiative-buildcomputer.md, section Capabilities
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S02, baomat, redis, api, frontend, docker
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-01, KH-02, KH-03

## Notes

- Decision: 2026-12-22, chủ repo. Đăng ký bằng email đã có tài khoản thì báo 409 ngay khi gửi form, không gửi thư. Chấp nhận việc người khác dò được email nào có tài khoản; giới hạn theo IP chỉ làm chậm việc này.
- Decision: 2026-12-22, chủ repo. Form đăng ký có ô đồng ý chính sách bảo mật và lưu thời điểm đồng ý. Nội dung chính sách do chủ repo chuẩn bị trước khi mở bán.
- Decision: 2026-12-22, chủ repo. Chưa có tài khoản doanh nghiệp Zalo và mẫu tin OTP, nên mở đăng ký bằng email trước; story 3 chờ đến khi có.
- Decision: 2026-12-22, chủ repo duyệt. Admin đầu tiên được tạo từ biến môi trường. Spec chưa nói tài khoản này từ đâu ra.
- Assumption: Form đăng ký gồm họ tên, email và mật khẩu.
- Decision: 2026-12-22, chủ repo duyệt. Mỗi lần làm mới, refresh token mới có lại đủ hạn 14 ngày hoặc 12 giờ.
- Decision: 2026-12-22, chủ repo duyệt. Theo đúng spec, không có thời gian ân hạn. Mất mạng đúng lúc làm mới phiên có thể khiến khách phải đăng nhập lại.
- Decision: 2026-12-22, chủ repo duyệt. Giới hạn khởi điểm theo IP là 30 lần đăng nhập sai mỗi 15 phút, sửa được bằng cấu hình.
- Assumption: Giới hạn gửi OTP khởi điểm, sửa được bằng cấu hình: 5 lần mỗi giờ theo người nhận và 20 lần mỗi giờ theo IP.
- Decision: 2026-12-22, chủ repo duyệt. Khi Redis lỗi, đăng nhập vẫn chạy nhưng tạm không đếm được số lần sai.
- Assumption: Đặt lại mật khẩu sẽ đăng xuất mọi thiết bị. Spec chỉ nói điều này cho khóa tài khoản và đổi quyền.
- Assumption: Ở máy phát triển, OTP được ghi ra log thay cho gửi thật. Profile `prod` không bao giờ ghi.
