# Buildcomputer

Website bán PC, laptop, linh kiện và công cụ tự xây dựng cấu hình PC.

- Đặc tả chức năng: `docs/Dac_ta_he_thong_ban_PC_Laptop.html`
- Đặc tả kỹ thuật: `docs/Dac_ta_ky_thuat_ban_PC_Laptop.html`
- Epic, story và kế hoạch: `_bmad-output/` (riêng S01 ở `docs/specs/`)

## Cần cài trước

| Công cụ | Phiên bản |
|---|---|
| Docker Desktop | Bản có Docker Compose v2 |
| Java | 21 |
| Node.js | 24, từ 24.15 |

Maven không cần cài, dùng `mvnw` có sẵn trong `backend/`.

## Chạy cả hệ thống bằng Docker

```bash
cd infra
cp .env.example .env        # rồi đặt DB_PASSWORD, ADMIN_EMAIL, ADMIN_PASSWORD trong file .env
docker compose up -d --build --wait
```

Mở http://localhost. Tài liệu API ở http://localhost/api/docs.

Khi chưa có Admin nào, API tạo một tài khoản từ `ADMIN_EMAIL` và `ADMIN_PASSWORD` (10 đến 128 ký tự) lúc khởi động. Đăng nhập ở http://localhost/dang-nhap. Có `MAIL_HOST` và `MAIL_FROM` thì mã OTP được gửi qua email. Bỏ trống cả hai thì mã nằm trong log: `docker compose logs api | grep OTP`. Kiểm thử E2E đọc mã từ log nên cần bỏ trống.

Khách chỉ chọn được chuyển khoản khi Admin đã nhập tài khoản ngân hàng ở `/admin/cau-hinh`. Đơn chưa thanh toán tự hủy sau số giờ đặt ở đó, mặc định 24 giờ.

Các biến khác được giải thích trong `infra/.env.example`.

Dừng bằng `docker compose down`. Dữ liệu vẫn được giữ. Thêm `-v` sẽ **xóa hết dữ liệu**.

Nếu cổng 80, 5435, 6380 hoặc 8333 đã có chương trình khác dùng, đổi `HTTP_PORT`, `DB_PORT`, `REDIS_PORT`, `S3_PORT` trong `.env`.

## Vận hành

Bật thêm sao lưu hằng ngày, giám sát và cảnh báo qua email (cần `MAIL_*` trong `infra/.env`):

```bash
cd infra && docker compose --profile ops up -d --build
```

| Việc | Lệnh, chạy trong `infra/` |
|---|---|
| Sao lưu ngay | `docker compose --profile ops run --rm backup run` |
| Thử khôi phục, làm mỗi tháng lúc vắng khách | `docker compose --profile ops run --rm backup check` |
| Khôi phục thật, **ghi đè dữ liệu hiện có** | `docker compose stop api`, `docker compose --profile ops run --rm --no-deps backup restore db-....dump`, `docker compose start api` |

- Bản sao lưu nằm ở `BACKUP_DIR`, giữ 30 ngày. Hãy đặt thư mục này trên máy khác hoặc ổ đĩa từ xa: để cùng máy chủ thì hỏng máy là mất cả hai. Bản sao lưu có dữ liệu khách hàng.
- Số liệu ở http://localhost:9090, chỉ mở trên máy chủ. Thời gian hoạt động 30 ngày: `site:uptime:30d`. Máy chủ sập thì phần giám sát này cũng sập, nên cần thêm một dịch vụ kiểm tra từ bên ngoài.
- Chạy thật thì đặt HTTPS phía trước Nginx, chuyển kèm header `X-Forwarded-Proto: https`.

## Chạy từng phần khi viết code

Chỉ bật cơ sở dữ liệu, Redis và kho ảnh bằng Docker:

```bash
cd infra && docker compose up -d --wait postgres redis storage
```

Backend, chạy ở cổng 8080 (`DB_PASSWORD` giống trong `infra/.env`):

```bash
cd backend && DB_PASSWORD=... ./mvnw spring-boot:run
```

Trên PowerShell: `$env:DB_PASSWORD="..."; .\mvnw.cmd spring-boot:run`

Frontend, chạy ở cổng 3000. Ở chế độ này, `/api` được chuyển tới backend cổng 8080:

```bash
cd frontend && npm ci && npm run dev
```

## Kiểm tra

| Lệnh | Kiểm tra gì |
|---|---|
| `cd backend && ./mvnw verify` | Toàn bộ test backend. Cần bật Docker. |
| `cd frontend && npm test` | Component và lớp gọi API |
| `cd frontend && npm run lint && npm run boundaries && npm run format:check && npm run typecheck` | Quy tắc code, ranh giới module, định dạng, kiểu dữ liệu |
| `cd frontend && npm run test:e2e` | Mở trình duyệt thật. Cần chạy cả hệ thống bằng Docker trước, và đặt `ADMIN_EMAIL`, `ADMIN_PASSWORD` giống trong `infra/.env`. |

Chạy E2E trên một hệ thống tạm, không đụng dữ liệu đang có và không gửi mail: `bash infra/verify-feature.sh`, thêm mã trong `docs/feature-map.md` để chỉ chạy một tính năng.

Lần đầu chạy E2E cần tải trình duyệt: `npx playwright install chromium-headless-shell`.

## Khi đổi API

```bash
cd backend && ./mvnw test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true
cd ../frontend && npm run api:types
```

Commit cả `backend/openapi.json` và `frontend/src/lib/api-types.ts`. Quên bước này thì CI báo lỗi.
