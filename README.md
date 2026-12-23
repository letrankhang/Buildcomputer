<div align="center">

<img src="frontend/src/app/icon.svg" alt="Logo Buildcomputer" width="88">

# Buildcomputer

**Website bán PC, laptop, linh kiện, có công cụ tự ráp PC và kiểm tra tương thích**

[![CI](https://github.com/letrankhang/Buildcomputer/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/letrankhang/Buildcomputer/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-0b3d2e)
![Spring Boot 4](https://img.shields.io/badge/Spring_Boot-4-0b3d2e)
![Next.js 16](https://img.shields.io/badge/Next.js-16-0b3d2e)
![TypeScript 5.9](https://img.shields.io/badge/TypeScript-5.9-0b3d2e)
![PostgreSQL 18](https://img.shields.io/badge/PostgreSQL-18-0b3d2e)

[Tính năng](#tính-năng) · [Chạy thử](#chạy-thử) · [Kiến trúc](#kiến-trúc) · [Phát triển](#phát-triển) · [Tài liệu](#tài-liệu)

</div>

![Trang chủ Buildcomputer](docs/images/trang-chu.jpg)

## Giới thiệu

Buildcomputer là project cá nhân mô phỏng trọn một cửa hàng máy tính: khách chọn linh kiện và đặt hàng, nhân viên xử lý đơn, lắp máy, xuất kho và bảo hành, Admin quản lý sản phẩm và xem báo cáo.

Phần đáng chú ý nhất là **Build PC**. Khách chọn từng linh kiện, trang tính tổng tiền, ước lượng công suất và báo ngay món nào không lắp được với nhau, kèm món thay thế phù hợp.

> [!NOTE]
> Project không dùng để bán hàng thật. Thanh toán online, hóa đơn điện tử và hãng vận chuyển chỉ có bản thử nghiệm.

## Tính năng

| Khách hàng | Nhân viên và Admin |
|---|---|
| Tìm sản phẩm không cần gõ dấu, lọc theo giá, hãng và thông số | Quản lý sản phẩm, danh mục, thương hiệu, thông số |
| Tự ráp PC, kiểm tra tương thích, lưu và chia sẻ cấu hình | Xử lý đơn từ lúc xác nhận đến khi giao xong hoặc hoàn tiền |
| Nhận gợi ý bộ PC theo nhu cầu và ngân sách | Nhập, xuất, kiểm kê, chuyển hàng giữa nhiều kho, theo dõi serial |
| Đặt hàng, trả bằng COD, chuyển khoản hoặc online | Phiếu lắp ráp và kiểm tra máy |
| Theo dõi đơn và hành trình giao hàng | Bảo hành, đổi trả |
| So sánh, yêu thích, đánh giá sản phẩm | Flash Sale, combo, mã giảm giá, email khuyến mãi |
| Yêu cầu bảo hành, tải hóa đơn | Báo cáo kinh doanh, xuất Excel và PDF |
| Chat trực tiếp với nhân viên | Phân quyền theo từng hành động, nhật ký hệ thống |

Danh sách đầy đủ, kèm đường đi và test của từng tính năng: [docs/feature-map.md](docs/feature-map.md).

### Hình ảnh

| Build PC | Danh mục linh kiện |
|---|---|
| ![Trang Build PC báo CPU không hợp với Mainboard](docs/images/build-pc.jpg) | ![Danh sách linh kiện và bộ lọc](docs/images/danh-muc.jpg) |

| Trang quản trị |
|---|
| ![Trang tổng quan của Admin](docs/images/quan-tri.jpg) |

## Chạy thử

Chỉ cần [Docker Desktop](https://www.docker.com/products/docker-desktop/) và Git.

**1. Tải code**

```bash
git clone https://github.com/letrankhang/Buildcomputer.git
cd Buildcomputer/infra
```

**2. Tạo file cấu hình**

```bash
cp .env.example .env
```

Mở `infra/.env` và điền ba dòng:

```ini
DB_PASSWORD=     # mật khẩu database, tự đặt
ADMIN_EMAIL=     # email đăng nhập của Admin
ADMIN_PASSWORD=  # từ 10 đến 128 ký tự
```

**3. Chạy**

```bash
docker compose up -d --build --wait
```

Lần đầu mất vài phút để tải và build. Xong thì mở:

| Địa chỉ | Nội dung |
|---|---|
| http://localhost | Cửa hàng |
| http://localhost/admin | Trang quản trị, đăng nhập bằng tài khoản Admin ở bước 2 |
| http://localhost/api/docs | Tài liệu API |

**4. Có hàng để bán**

Bản mới cài có sẵn danh mục nhưng chưa có sản phẩm. Vào trang quản trị và làm theo thứ tự:

1. **Thương hiệu** và **Sản phẩm**: thêm sản phẩm, biến thể, giá, rồi cho hiện trên website.
2. **Nhà cung cấp** và **Phiếu kho**: lập phiếu nhập và duyệt để có tồn kho.
3. **Phí giao hàng**: đặt phí cho các tỉnh sẽ giao.
4. **Cấu hình**: nhập tài khoản ngân hàng nếu muốn nhận chuyển khoản.

### Tùy chọn trong `infra/.env`

| Biến | Tác dụng |
|---|---|
| `PAYMENT_FAKE=true` | Bật cổng thanh toán thử nghiệm, không thu tiền |
| `INVOICE_FAKE=true` | Bật hóa đơn điện tử thử nghiệm, không có giá trị pháp lý |
| `SHIPPING_FAKE=true` | Bật hãng vận chuyển thử nghiệm, tự trả mã vận đơn |
| `MAIL_HOST`, `MAIL_FROM`, ... | Gửi email thật. Bỏ trống thì email và mã OTP nằm trong log |
| `HTTP_PORT`, `DB_PORT`, `REDIS_PORT`, `S3_PORT` | Đổi cổng khi 80, 5435, 6380 hoặc 8333 đã có chương trình khác dùng |

Đổi xong thì chạy lại lệnh ở bước 3. Các biến còn lại được giải thích trong [infra/.env.example](infra/.env.example).

### Lệnh hay dùng

Chạy trong `infra/`:

| Việc | Lệnh |
|---|---|
| Xem mã OTP khi không cấu hình email | `docker compose logs api \| grep OTP` |
| Xem log | `docker compose logs -f api web` |
| Dừng, giữ dữ liệu | `docker compose down` |
| Dừng và **xóa hết dữ liệu** | `docker compose down -v` |

Trên PowerShell, thay `grep OTP` bằng `Select-String OTP`.

## Kiến trúc

```mermaid
flowchart LR
    U[Trình duyệt] --> N[Nginx]
    N -->|"trang web"| W[Next.js]
    N -->|"/api, WebSocket"| A[Spring Boot]
    W --> A
    A --> P[(PostgreSQL)]
    A --> R[(Redis)]
    A --> S[(Kho ảnh S3)]
```

| Phần | Công nghệ |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Security, JPA, Flyway, WebSocket |
| Frontend | Next.js 16, React 19, TypeScript, Tailwind CSS 4, TanStack Query, Zustand |
| Dữ liệu | PostgreSQL 18, Redis 8, SeaweedFS |
| Kiểm thử | JUnit, Testcontainers, ArchUnit, Vitest, Playwright |
| Vận hành | Docker Compose, Nginx, GitHub Actions, Prometheus, Alertmanager |

Vài điểm trong thiết kế:

- **Không bán quá tồn.** Giữ hàng bằng một câu `UPDATE` có điều kiện, có test nhiều người mua cùng lúc.
- **Tồn kho có chứng từ.** Mỗi thay đổi đều gắn với một phiếu, sổ biến động chỉ thêm, không sửa.
- **Outbox.** Email, vận đơn và hóa đơn được gửi ngoài transaction và tự gửi lại khi lỗi.
- **Ranh giới module được test.** ArchUnit và dependency-cruiser chặn import sai chiều.
- **API và frontend luôn khớp.** Kiểu TypeScript sinh từ OpenAPI, CI báo lỗi khi lệch nhau.

```text
backend/    API, chia theo module: order, inventory, builder, payment, ...
frontend/   Website và trang quản trị; test E2E ở frontend/e2e
infra/      Docker Compose, Nginx, sao lưu, giám sát
docs/       Đặc tả, danh sách tính năng, ảnh
```

## Phát triển

Cần thêm **Java 21** và **Node.js 24** (từ 24.15). Maven có sẵn qua `mvnw`.

Bật riêng database, Redis và kho ảnh, sau khi đã tạo `infra/.env`:

```bash
cd infra
docker compose up -d --wait postgres redis storage
```

Mở terminal thứ hai cho backend, cổng 8080. `DB_PASSWORD` giống trong `infra/.env`:

```bash
cd backend
DB_PASSWORD=... ./mvnw spring-boot:run
```

Trên PowerShell: `$env:DB_PASSWORD="..."; .\mvnw.cmd spring-boot:run`

Mở terminal thứ ba cho frontend, rồi vào http://localhost:3000:

```bash
cd frontend
npm ci
npm run dev
```

### Kiểm tra

| Lệnh | Kiểm tra gì |
|---|---|
| `cd backend && ./mvnw verify` | Toàn bộ test backend, cần bật Docker |
| `cd frontend && npm test` | Component và lớp gọi API |
| `cd frontend && npm run lint && npm run boundaries && npm run format:check && npm run typecheck` | Quy tắc code, ranh giới module, định dạng, kiểu dữ liệu |
| `bash infra/verify-feature.sh` | E2E trên một hệ thống tạm, không đụng dữ liệu đang có. Thêm mã trong [feature-map](docs/feature-map.md) để chạy một tính năng |

Lần đầu chạy E2E, vào `frontend/`, chạy `npm ci` rồi `npx playwright install chromium-headless-shell`.

Muốn chạy E2E trên hệ thống đang mở bằng `npm run test:e2e` thì đặt biến môi trường `ADMIN_EMAIL`, `ADMIN_PASSWORD` giống trong `infra/.env`, và bỏ trống `MAIL_HOST` vì test đọc mã OTP từ log.

### Khi đổi API

```bash
cd backend && ./mvnw test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true
cd ../frontend && npm run api:types
```

Commit cả `backend/openapi.json` và `frontend/src/lib/api-types.ts`.

<details>
<summary><b>Vận hành: sao lưu, giám sát, cảnh báo</b></summary>

Bật thêm sao lưu hằng ngày, giám sát và cảnh báo qua email (cần `MAIL_*` trong `infra/.env`):

```bash
cd infra && docker compose --profile ops up -d --build
```

| Việc | Lệnh, chạy trong `infra/` |
|---|---|
| Sao lưu ngay | `docker compose --profile ops run --rm backup run` |
| Thử khôi phục | `docker compose --profile ops run --rm backup check` |
| Khôi phục thật, **ghi đè dữ liệu hiện có** | `docker compose stop api`, `docker compose --profile ops run --rm --no-deps backup restore db-....dump`, `docker compose start api` |

- Bản sao lưu nằm ở `BACKUP_DIR`, giữ 30 ngày và có dữ liệu khách hàng. Nên đặt trên máy khác hoặc ổ đĩa từ xa.
- Số liệu ở http://localhost:9090, chỉ mở được trên máy chủ.
- Đưa lên mạng thì đặt `APP_PROFILE=prod`, `JWT_PRIVATE_KEY`, `OTP_HMAC_SECRET`, `MAIL_*`, `SITE_URL`, `WEB_ORIGINS`, và đặt HTTPS phía trước Nginx, chuyển kèm header `X-Forwarded-Proto: https`.

</details>

## Tài liệu

- [Danh sách tính năng](docs/feature-map.md)
- [Tiêu chí giao diện](docs/tieu-chi-giao-dien.md)
- [Đặc tả chức năng](docs/Dac_ta_he_thong_ban_PC_Laptop.html) và [đặc tả kỹ thuật](docs/Dac_ta_ky_thuat_ban_PC_Laptop.html), tải về rồi mở bằng trình duyệt
- [Thiết kế phần nền tảng](docs/specs/S01-nen-tang/spec.md)
- [Quy định khi viết code](AGENTS.md)
