---
id: 2
type: story
title: "Khách đăng ký và lấy lại mật khẩu bằng email"
parent: epic-s02-xac-thuc
covers: [E02-REQ-22, E02-REQ-23, E02-REQ-24, E02-REQ-25, E02-REQ-26, E02-REQ-27, E02-REQ-28, E02-REQ-29, E02-REQ-30, E02-REQ-31, E02-REQ-32, E02-REQ-33, E02-REQ-34, E02-REQ-40]
invariants: [INV-6, INV-7, INV-8, INV-10]
context: [docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, docs/Dac_ta_he_thong_ban_PC_Laptop.html]
after: [1]
refined: true
hitl: false
risk: high
---

# Khách đăng ký và lấy lại mật khẩu bằng email

## Description

Khách tự mở tài khoản và đặt lại mật khẩu bằng OTP gửi qua email. Quên mật khẩu không để lộ email nào có tài khoản.

## Requirements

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
- **E02-REQ-40 — Đồng ý chính sách:** WHEN khách đăng ký, API phải bắt buộc khách đồng ý chính sách bảo mật và lưu thời điểm đồng ý.

## Invariants & Boundaries

- Binding invariants: `INV-6` (Dịch vụ ngoài), `INV-7` (Bí mật trong log), `INV-8` (Mẫu lỗi), `INV-10` (Thiết bị và bàn phím)
- Must not change: đăng nhập, xoay vòng phiên và giới hạn đăng nhập của story 1.
- Ngoài phạm vi: số điện thoại và Zalo (story 3); đổi mật khẩu khi đang đăng nhập và hồ sơ (epic-s03-phan-quyen); nội dung chính sách bảo mật.

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E02-REQ-22 | Gửi form với email mới | 204; email đó nhận mã 6 số; chưa có tài khoản nào được tạo | Integration test |
| E02-REQ-23 | Nhập đúng mã | Có tài khoản vai trò Khách hàng và phiên đăng nhập | Integration test, Playwright |
| E02-REQ-24 | Gửi form với email đã có tài khoản, khác hoa thường | 409 `EMAIL_TAKEN`, không gửi thư; hai lần xác nhận cùng lúc chỉ tạo một tài khoản | Integration test |
| E02-REQ-25 | Mật khẩu 9 ký tự, 129 ký tự, `1q2w3e4r5t` | 400, lỗi ở trường `password` nêu rõ lý do | Integration test |
| E02-REQ-26 | Đọc Redis sau khi gửi mã | Không có mã gốc; hạn không quá 5 phút | Integration test |
| E02-REQ-27 | Nhập sai 5 lần rồi nhập đúng | 400 `OTP_INVALID` cả lần nhập đúng | Integration test |
| E02-REQ-28 | Gửi lại trong 60 giây, rồi sau 60 giây | 429 kèm số giây; sau đó gửi được và mã cũ hết hiệu lực | Integration test |
| E02-REQ-29 | Quá 5 mã mỗi giờ cho một email; quá 20 lần mỗi giờ từ một IP | 429 kèm `Retry-After` | Integration test |
| E02-REQ-30 | Tắt Redis rồi đăng ký, quên mật khẩu | 503 `OTP_UNAVAILABLE` | Integration test |
| E02-REQ-31 | Quên mật khẩu với email có và không có tài khoản | Cùng 204; chỉ email có tài khoản nhận mã | Integration test |
| E02-REQ-32 | Nhập đúng mã và mật khẩu mới | Đăng nhập được bằng mật khẩu mới, mật khẩu cũ bị từ chối, kể cả khi vừa bị khóa do nhập sai | Integration test, Playwright |
| E02-REQ-33 | Dùng phiên và access token cũ sau khi đặt lại | 401 | Integration test |
| E02-REQ-34 | API trả lỗi theo trường | Câu lỗi hiện cạnh trường đó | Vitest |
| E02-REQ-40 | Không đồng ý; có đồng ý | 400 ở trường `acceptPrivacy`; thời điểm đồng ý được lưu | Integration test |
| INV-6 | Gửi thư | Không nằm trong transaction | Integration test |
| INV-7 | Đọc log của profile `prod` | Không có OTP, mật khẩu hay email | Unit test |
| INV-10 | Đăng ký ở bề ngang 360px | Không cuộn ngang | Playwright |

Verify: Trên Docker Compose, khách đăng ký bằng email mới với OTP lấy từ log của máy phát triển, đăng nhập, đặt lại mật khẩu, và phiên cũ hết hiệu lực; email đã có tài khoản thì được báo ngay.

## References

- parent — _bmad-output/initiative-buildcomputer/tickets/epic-s02-xac-thuc/epic-s02-xac-thuc.md
- spec — docs/Dac_ta_ky_thuat_ban_PC_Laptop.html, id S02, baomat, redis, api
- spec — docs/Dac_ta_he_thong_ban_PC_Laptop.html, mã KH-01, KH-03

## Notes

- Decision: 2026-12-22, chủ repo. Email đã có tài khoản báo 409 ngay; form có ô đồng ý chính sách bảo mật.
- Assumption: Khách được đăng nhập luôn sau khi đăng ký xong.
- Assumption: Trình duyệt giữ form trong bộ nhớ của tab và gửi lại cùng mã, nên máy chủ không lưu đăng ký dở dang. Vì vậy API là `/auth/register`, `/auth/register/confirm` thay cho `/auth/otp/send`, `/auth/otp/verify`.
- Assumption: Không ghi OTP vào outbox vì outbox lưu nội dung gốc trong PostgreSQL. Thư được gửi trực tiếp, ngoài transaction.
- Assumption: Profile `prod` thiếu cấu hình gửi thư hoặc `OTP_HMAC_SECRET` thì không khởi động.
