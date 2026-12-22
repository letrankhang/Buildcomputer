# S01: Nền tảng dự án

Trạng thái: thiết kế đã duyệt ngày 22/12/2026. Nguồn: `id="S01"` trong `docs/Dac_ta_ky_thuat_ban_PC_Laptop.html`.

## 1. Mục tiêu

Dựng bộ khung chạy được từ giao diện đến cơ sở dữ liệu, để các spec sau chỉ thêm tính năng. S01 không gắn với mã chức năng nào.

## 2. Phạm vi

**Trong phạm vi:** khung backend, mẫu lỗi, mã request, Flyway, outbox, luật kiến trúc, OpenAPI; khung frontend, component gốc, trang lỗi, lớp gọi API; Docker Compose, Nginx, CI.

**Ngoài phạm vi:**

- Đăng nhập, Spring Security, dùng Redis từ backend, làm mới phiên trong Axios: S02.
- Bảng `idempotency_key`: chuyển sang S09, vì bảng gắn với người dùng (có từ S02) và S09 là nơi đầu tiên dùng.
- Sitemap, JSON-LD: S07. Triển khai lên máy chủ, HTTPS, sao lưu, cảnh báo: làm khi chốt nơi triển khai (cần trước S11).
- Bộ nhận diện: chưa có. Dùng màu trung tính, gom vào `globals.css`.

## 3. Cách làm

Kiến trúc và thư viện đã chốt trong spec kỹ thuật, nên không có phương án khác cần chọn ở mức tổng thể. Riêng outbox có hai cách:

| Cách | Đánh đổi |
|---|---|
| Giữ khóa dòng trong lúc gọi dịch vụ ngoài | Ít code, nhưng gọi dịch vụ ngoài trong transaction và giữ kết nối cơ sở dữ liệu |
| **Nhận việc có thời hạn (chọn)** | Transaction ngắn để nhận việc, gọi dịch vụ ngoài transaction, transaction ngắn để ghi kết quả. Worker chết giữa chừng thì hết hạn, việc được nhận lại |

## 4. Quy tắc

### Mẫu lỗi

Mọi lỗi của API trả `application/problem+json` gồm `title`, `status`, `code`, `detail`, `errors`, `requestId`. `errors` là danh sách `{field, message}`, rỗng khi không có.

| Trường hợp | HTTP | `code` |
|---|---|---|
| Dữ liệu không qua Bean Validation | 400 | `VALIDATION_FAILED` |
| JSON hỏng, sai kiểu tham số, thiếu tham số | 400 | `MALFORMED_REQUEST` |
| Không có đường dẫn hoặc dữ liệu | 404 | `NOT_FOUND` |
| Sai phương thức | 405 | `METHOD_NOT_ALLOWED` |
| Sai Content-Type | 415 | `UNSUPPORTED_MEDIA_TYPE` |
| Hai người sửa cùng lúc (`@Version`) | 409 | `CONCURRENT_UPDATE` |
| Lỗi nghiệp vụ | 409 hoặc 422 | do từng module đặt |
| Lỗi không lường trước | 500 | `INTERNAL_ERROR` |

Lỗi 500 chỉ trả câu chung và `requestId`. Chi tiết và stack trace chỉ nằm trong log.

### Mã request

- Nginx luôn tạo `X-Request-Id` mới, ghi đè giá trị từ bên ngoài.
- API nhận mã khớp `^[A-Za-z0-9-]{8,64}$`, không khớp thì tự tạo UUID. Mã có trong mọi dòng log của request, trong header trả về và trong mẫu lỗi.

### Outbox

- `publish` bắt buộc nằm trong transaction có sẵn. Transaction hoàn tác thì sự kiện cũng mất.
- Worker quét mỗi 2 giây, mỗi lượt tối đa 20 sự kiện, nhận từng sự kiện bằng `FOR UPDATE SKIP LOCKED`.
- Mỗi lần nhận có hạn 5 phút. Bên xử lý phải đặt timeout ngắn hơn hạn này.
- Lần thử thứ n thất bại thì chờ 30 giây × 2^(n−1), tối đa 1 giờ. Thất bại lần thứ 10 thì chuyển `FAILED` và ghi log ERROR.
- Sự kiện chưa có bên xử lý được tính là một lần thất bại, không bị bỏ qua.
- Một sự kiện có thể được xử lý hơn một lần. Bên xử lý dùng `id` để bỏ bản trùng.

### Luật kiến trúc (ArchUnit)

1. Controller → Service → Repository, không gọi tắt, không gọi ngược.
2. Controller không dùng entity.
3. Module không dùng `repository` hay `entity` của module khác.
4. Các module không phụ thuộc vòng.

## 5. Dữ liệu

`V1__outbox_event.sql`:

| Cột | Kiểu | Ghi chú |
|---|---|---|
| `id` | `bigint` identity | Khóa chính |
| `event_type` | `varchar(100) NOT NULL` | |
| `payload` | `jsonb NOT NULL` | |
| `status` | `varchar(16) NOT NULL DEFAULT 'PENDING'` | CHECK: `PENDING`, `DONE`, `FAILED` |
| `attempts` | `int NOT NULL DEFAULT 0` | Số lần đã nhận |
| `next_attempt_at` | `timestamptz NOT NULL DEFAULT now()` | Cũng là hạn của lần nhận hiện tại |
| `last_error` | `varchar(1000)` | |
| `created_at` | `timestamptz NOT NULL DEFAULT now()` | |
| `processed_at` | `timestamptz` | |

Chỉ mục: `(next_attempt_at, id) WHERE status = 'PENDING'`.

## 6. API

| API | Quyền | Trả về |
|---|---|---|
| `GET /api/v1/status` | Công khai | `200 {"status":"UP"}`. Dùng để theo dõi từ ngoài và thử đường đi Nginx → API. |

- Swagger UI ở `/api/docs`, OpenAPI ở `/api/openapi`. Cả hai tắt ở profile `prod`.
- Actuator (`health`, `prometheus`) chạy ở cổng 8081, không đi qua Nginx.

## 7. Giao diện

- Khung cửa hàng: đầu trang, nội dung, chân trang. Trang chủ tạm có tên cửa hàng và một câu giới thiệu.
- Khung `/admin`: menu bên và nội dung, có `noindex`.
- Component gốc: `Button`, `Input`, `Dialog`, thông báo ngắn. Dùng được bằng bàn phím, có viền focus.
- Trang 404 và trang lỗi bằng tiếng Việt, có nút thử lại hoặc về trang chủ.
- Dùng được từ bề ngang 360px.

## 8. Hạ tầng

- Compose gồm `postgres`, `redis`, `api`, `web`, `nginx`. Mở cổng 80 cho Nginx; PostgreSQL 5433 và Redis 6380 chỉ mở cho máy cục bộ.
- Nginx chặn `/internal/` từ bên ngoài.
- Container `api` và `web` không chạy bằng root.
- CI chạy khi push, ba phần song song: backend, frontend, chạy thử Compose.

## 9. Tiêu chí nghiệm thu

| # | Tiêu chí | Kiểm bằng |
|---|---|---|
| 1 | `docker compose up` chạy đủ 5 dịch vụ, `http://localhost` có trang chủ | Playwright trên Compose, chạy cả trong CI |
| 2 | Vi phạm luật kiến trúc làm build đỏ | Test chạy luật trên lớp mẫu cố tình sai |
| 3 | Lỗi 400 và 500 đúng mẫu, 500 không lộ chi tiết | Test controller |
| 4 | Hai worker không nhận trùng sự kiện | Test đồng thời với PostgreSQL thật |
| 5 | API đổi mà chưa sinh lại kiểu thì CI đỏ | So file OpenAPI và file kiểu |

## 10. Rủi ro

- Với repo riêng tư, GitHub có thể không cho khóa nút Merge ở gói miễn phí. Khi đó chủ repo tự kiểm tra CI trước khi gộp.
- Chưa dọn sự kiện `DONE`. Thêm việc dọn khi bảng lớn.
