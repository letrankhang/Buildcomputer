---
description: Chạy test E2E của một tính năng trên hệ thống tạm và báo kết quả
argument-hint: [mã tính năng trong docs/feature-map.md, bỏ trống để chạy hết]
---

1. Đọc dòng của tính năng `$ARGUMENTS` trong `docs/feature-map.md`.
2. Ở gốc repo, chạy `bash infra/verify-feature.sh $ARGUMENTS`. Lệnh mất vài phút và tự xóa hệ thống tạm.
3. Báo từng test đạt hay lỗi, so với cột "Kết quả mong đợi".
4. Khi có lỗi: mở từng ảnh `.png` được liệt kê bằng công cụ Read, nói ảnh cho thấy gì, và nêu file, dòng của bước bị lỗi. Không sửa code nếu người dùng chưa yêu cầu.
