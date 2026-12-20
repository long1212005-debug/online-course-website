# English Course

Website bán và học khóa tiếng Anh dành cho học viên, giảng viên và quản trị viên. Dự án môn Quản lý dự án kế thừa hệ thống SOA của nhóm. Đợt cải tiến tập trung vào hành trình tìm lớp → ghi danh → học bài, khả năng dựng lại môi trường và kiểm tra từng bản thay đổi.

![Danh mục English Course với lớp mẫu đã duyệt](docs/demo/danh-muc.webp)

## Chạy trên máy cá nhân

Cần Docker Engine hoặc Docker Desktop với Compose **2.20 trở lên** (hỗ trợ `include`), Bash/sh và OpenSSL. Trên Windows có thể chạy các lệnh dưới trong WSL hoặc Git Bash. Chạy từ thư mục chứa README này. Lần build đầu cần Internet để tải image, Maven và npm. Stack gồm tám JVM, nên cấp khoảng 6 GB RAM cho Docker để chạy thử.

```bash
./scripts/init-env.sh
```

Script sinh mật khẩu ngẫu nhiên riêng cho từng database, RabbitMQ, JWT và kết nối nội bộ. File `.env` chỉ nằm trên máy đang chạy. Để demo cả bước duyệt khóa, điền `ADMIN_EMAIL` và `ADMIN_PASSWORD` của nhóm vào file đó trước khi khởi động. Tài khoản quản trị được tạo khi email chưa tồn tại. Nếu máy đang dùng cổng 3000 hoặc 8080, đổi `WEB_PORT` hoặc `GATEWAY_PORT` trong cùng file.

```bash
docker compose config -q
docker compose up -d --build
docker compose ps
curl -fsS http://localhost:3000/api/v1/courses
```

Mở **http://localhost:3000** khi lệnh cuối trả về JSON. Với database mới, `[]` là kết quả bình thường. Trong lúc các dịch vụ Java khởi động, Nginx có thể trả 502 hoặc 503. Nếu đã đổi `WEB_PORT`, thay số cổng trong URL. API Gateway dành cho Postman/k6 nằm tại **http://localhost:8080/api/v1**.

```bash
docker compose logs --tail=80 course-service
docker compose stop
docker compose start
```

### Demo qua giao diện

Repo có sẵn một bài đọc ngắn và phiếu luyện tập để nhóm có thể thử trên bản cài mới. [Video giới thiệu bản thân](docs/demo/gioi-thieu.mp4) · [Phiếu luyện tập](docs/demo/tu-gioi-thieu.txt)

1. Đăng ký tài khoản **Giáo viên**, đăng nhập, vào **Quản lý khóa học** và tạo khóa. Đặt học phí bằng 0 để demo trọn luồng tại máy. Trong trang chỉnh sửa, thêm chương và video MP4. Course Service dùng FFmpeg/FFprobe để tạo playlist HLS.
2. Đăng nhập tài khoản quản trị đã cấu hình, vào **Quản lý khóa học** và duyệt khóa. Khóa được duyệt mới xuất hiện trong danh mục công khai.
3. Mở cửa sổ riêng tư, tìm theo tên khóa hoặc giảng viên, xem đề cương, đăng ký **Học viên**, rồi chọn **Ghi danh miễn phí**. Có thể vào học lại từ **Khóa học của tôi**. Xem hết video để ghi nhận tiến độ.
4. Với lớp thu phí, ứng dụng lấy giá từ Course Service, tạo đơn ở Payment Service và chuyển sang VNPay sandbox. Máy chủ đối chiếu chữ ký, mã đơn và số tiền trả về trước khi ghi nhận doanh thu. Callback lặp của cùng đơn sử dụng lại kết quả đã ghi.

### Phát triển frontend

Chạy stack trước để có API. Dùng Node.js 22 và npm trong một terminal khác.

```bash
cd frontend
npm ci
npm run dev
```

Vite mặc định mở cổng 5173 và proxy API, ảnh, HLS, bài tập qua gateway ở cổng 8080. Khi đổi cổng gateway, đặt `GATEWAY_URL` cho tiến trình Vite, ví dụ `GATEWAY_URL=http://localhost:18080 npm run dev`. Khi cần email đặt lại mật khẩu hoặc VNPay quay về Vite, đặt `FRONTEND_URL=http://localhost:5173` và cấu hình URL trả về tương ứng cho sandbox.

## Kiến trúc

| Thành phần | Trách nhiệm |
| --- | --- |
| React, Vite, Tailwind, Nginx | Danh mục, chi tiết khóa, lớp học, màn hình giảng viên và quản trị. Nginx phục vụ SPA và chuyển tiếp API/media. |
| API Gateway, Eureka, Config Server | Tiếp nhận yêu cầu, đăng ký dịch vụ và phân phối cấu hình Spring. |
| User Service | Đăng ký, JWT, hồ sơ, phân quyền và đặt lại mật khẩu. |
| Course Service | Khóa học, duyệt nội dung, chương, video HLS, bài tập và tiến độ. |
| Enrollment Service | Ghi danh, thư viện cá nhân và kiểm tra quyền vào nội dung. |
| Payment Service | Đơn thanh toán, đối soát callback sandbox, lịch sử giao dịch và ví giảng viên. |
| Notification Service, RabbitMQ | Nhận sự kiện và gửi thông báo qua email. |
| MySQL 8 | Bốn schema nghiệp vụ trong cùng một MySQL instance cho bản đồ án. |

Các module Java 17 ở `SOA/*-service` và `SOA/api-gateway`. Cấu hình dùng chung ở `SOA/config-service/src/main/resources/configurations`. File Compose ở thư mục gốc nạp `SOA/docker-compose.yml`.

## Database và dữ liệu bền vững

Mỗi service dùng tài khoản riêng, ví dụ `course_app` chỉ có quyền trên `course_service_db`. MySQL, RabbitMQ và file tải lên dùng các volume `mysql-data`, `rabbit-data`, `course-uploads`. Chỉ web và gateway công bố cổng trên loopback. Có thể mở MySQL CLI qua container, mật khẩu lấy từ môi trường của container.

```bash
docker compose exec mysql sh -c 'MYSQL_PWD="$COURSE_DB_PASSWORD" exec mysql -ucourse_app course_service_db'
```

Flyway chạy migration trong `src/main/resources/db/migration` của từng service trước khi Hibernate kiểm tra mapping với `ddl-auto=validate`. Thêm file `V<n>__mo_ta.sql` cho thay đổi tiếp theo. MySQL dùng InnoDB, utf8mb4 và khóa duy nhất cho cặp học viên–khóa học cùng mã giao dịch.

**Sao lưu.** Dừng các thao tác ghi và lưu đồng thời các schema, thư mục upload, cùng bản sao riêng của `.env`. Lệnh sau tạo bản dump logic của dữ liệu nghiệp vụ. Khi diễn tập khôi phục, dùng một Compose project và volume mới rồi nhập dump trước khi khởi động các JVM.

```bash
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -uroot --single-transaction --no-tablespaces --databases user_service_db course_service_db enrollment_service_db payment_service_db' | gzip > course-backup.sql.gz
# Trên stack khôi phục, chỉ khởi động MySQL trước và đợi healthy
gzip -dc course-backup.sql.gz | docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot'
```

**Nâng cấp dữ liệu từ bản cũ.** Thử lần đầu trên bản sao. Giữ nguyên tên Compose project để gắn đúng volume MySQL và đặt `MYSQL_ROOT_PASSWORD` bằng mật khẩu root hiện có. Với media cũ, đặt `UPLOAD_STORAGE` bằng đường dẫn tuyệt đối đến `SOA/uploads_data` và bảo đảm user `spring` trong container có quyền ghi. Init script của MySQL chỉ tự chạy với volume trống.

1. Sao lưu và đối chiếu bảng cũ với migration V1 của mỗi service. Kiểm tra bản ghi trùng theo `(student_email, course_id)` và `transaction_id` trước khi thêm khóa duy nhất ở V2. Nhóm cần quyết định cách đối soát nếu có bản ghi trùng.
2. Chạy `docker compose up -d mysql`, đợi healthy, rồi `docker compose exec mysql sh /docker-entrypoint-initdb.d/02-service-users.sh` để cấp tài khoản mới vào các schema cũ.
3. Chạy `DB_BASELINE_EXISTING=true docker compose up -d --build` một lần sau khi xác nhận schema cũ khớp V1. Flyway đánh dấu V1 cho schema đã có bảng rồi áp dụng các migration tiếp theo. Với lần chạy sau, dùng `docker compose up -d` để trở lại mặc định. Đăng nhập lại vì khóa JWT đã đổi. Tạo lại các đơn sandbox còn chờ của phiên bản cũ.

## Cấu hình tích hợp

| Biến trong `.env` | Khi cần dùng |
| --- | --- |
| `FRONTEND_URL` | Địa chỉ trình duyệt dùng để vào web. Mặc định lấy từ `WEB_PORT`. |
| `VNPAY_TMN_CODE`, `VNPAY_SECRET_KEY`, `VNPAY_RETURN_URL` | Thông tin merchant sandbox của nhóm và URL gateway/Nginx dẫn tới `/api/v1/payments/vnpay-return`. Dùng đúng địa chỉ đã đăng ký với VNPay. |
| `SMTP_USERNAME`, `SMTP_PASSWORD` | Tài khoản Gmail SMTP và mật khẩu ứng dụng để gửi email. |
| `PAYMENT_TEST_MODE_ENABLED` | Mặc định `false`. Chỉ bật khi chạy mô phỏng ghi dữ liệu trên database thử riêng. |

Cập nhật container bằng `docker compose up -d` sau khi chỉnh cấu hình. Nếu nhóm từng sử dụng thông tin xác thực lưu trong phiên bản cũ, hãy xoay vòng chúng tại nhà cung cấp vì lịch sử Git vẫn chứa bản cũ.

## Kiểm thử và phát hành

- **Frontend** — `cd frontend && npm ci && npm run lint && npm run build`.
- **Kiểm thử tích hợp** — Trên stack thử có admin, đặt `BASE_URL`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` trong môi trường terminal rồi chạy `python3 scripts/smoke.py`. Script cần curl và tạo tài khoản, lớp học thật trong database thử. Nếu đặt `SMOKE_VNPAY_KEY` bằng khóa thử của Payment Service và có `VNPAY_TMN_CODE`, script kiểm tra thêm callback ký cục bộ, quyền học, số dư ví và gửi lặp callback. Đây là kiểm tra tích hợp nội bộ. Đặt thêm `SMOKE_VIDEO_PATH` trỏ tới MP4 ngắn để kiểm tra upload, playlist, segment, đề bài và tiến độ. Nghiệm thu với merchant sandbox là một bước riêng.
- **Kiểm thử tải** — Kịch bản k6 kiểm tra danh mục, banner và hồ sơ. Đọc hướng dẫn để bật kịch bản thanh toán cho khóa có thu phí đã duyệt. [Hướng dẫn k6](load-tests/README.md)
- **CI** — Pull request vào `main`, push lên `main` và tag phát hành chạy GitHub Actions. Pipeline lint/build React, build và khởi động toàn stack, chạy smoke qua Nginx, kiểm tra migration và quyền MySQL. [Workflow](.github/workflows/ci.yml)
- **CD** — Khi người quản lý phát hành đẩy tag dạng `v1.0.0`, job delivery lấy đúng chín image ứng dụng đã kiểm tra và đẩy lên `ghcr.io/<owner>/<repo>/<module>:<tag>`. Pull request chỉ chạy kiểm tra. Quy trình dừng ở registry để nhóm tự chọn thời điểm triển khai.

## Phạm vi đồ án và việc còn lại

| Mức ưu tiên | So với một website vận hành thật | Tiêu chí nghiệm thu cho nhóm |
| --- | --- | --- |
| Đã triển khai | Luồng tìm và ghi danh trước đây có tìm kiếm chưa hoạt động, đề cương mẫu, tiến độ cố định và thiếu luồng miễn phí. | Tìm tiếng Việt có/không dấu, mở đề cương từ DB, đăng nhập quay về khóa đã chọn, ghi danh, vào lớp và xem tiến độ video. |
| Đã triển khai | Bản cũ dùng DB root, tự sửa bảng lúc khởi động và CI chỉ đóng gói Java. | Dựng được database trống bằng migration, giới hạn quyền theo schema, smoke qua gateway, tạo image phiên bản hóa. |
| P0 trước khi thu tiền | Callback trình duyệt phụ thuộc học viên quay về web. Ghi nhận thanh toán và cấp quyền học chạy ở hai service. | Thêm IPN server-to-server, hàng đợi thử lại cấp quyền, đối soát đơn đã thu nhưng chưa ghi danh và quy trình hoàn tiền. |
| P0 trước khi mở công khai | Playlist HLS, segment và đề bài nội bộ dùng liên kết ký có hạn 3 giờ sau khi kiểm tra quyền học. Liên kết còn hạn có thể được chia sẻ. | Nếu bán nội dung có bản quyền, ràng buộc phiên truy cập với người học tại CDN, rà soát quyền từng tài nguyên và thử thu hồi phiên. |
| P1 vận hành | Upload trên volume gắn với một instance. Chưa có cảnh báo hay bản ghi diễn tập khôi phục của nhóm. | Chọn object storage/private CDN cho media, cấu hình backup tự động, khôi phục thử DB + media, đo thời gian phục hồi, cảnh báo lỗi thanh toán và email. |
| P2 sản phẩm | Đánh giá đã xác minh, thảo luận lớp, chứng chỉ, quy trình hỗ trợ học viên. | Chọn theo nhu cầu phỏng vấn học viên, có người phụ trách và tiêu chí nghiệm thu trước khi đưa vào sprint. |

## Chọn nơi triển khai sau khi nghiệm thu

**Đề xuất Render cho bản demo có ngân sách.** Dùng một web service làm điểm vào, đặt các Spring service và RabbitMQ trong private network. MySQL cần dịch vụ ngoài hoặc container có persistent disk. Course Service cũng cần disk hoặc object storage cho media. Hãy tính tổng chi phí của đủ tám JVM và lưu trữ trước khi đăng ký. [Render Private Services](https://render.com/docs/private-services) · [Render Persistent Disks](https://render.com/docs/disks)

**Fly.io** phù hợp khi nhóm muốn tự vận hành container và thiết kế cách sao lưu/nhân bản volume gắn với từng Machine. **Vercel** là lựa chọn cho riêng React nếu tách frontend, khi đó nhóm cần một nơi khác cho các tiến trình Java, RabbitMQ và MySQL. [Fly Volumes](https://fly.io/docs/volumes/overview/) · [Vercel Runtimes](https://vercel.com/docs/functions/runtimes)
