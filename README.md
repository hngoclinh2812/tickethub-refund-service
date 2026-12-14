# TicketHub – Refund service

Mô phỏng hoàn tiền cho TicketHub. Một trong 4 service backend (xem `README.md` của `tickethub-service`
và `docs/ke-hoach-tach-service.md`).

Service **không** đứng sau ALB và không có DB: nó chỉ đọc queue `refunds`, chờ ngẫu nhiên 2-3 giây (không gọi cổng
thanh toán thật), rồi gửi kết quả `{orderId, type: "REFUND", success, instanceId, az}` vào queue `order-results`.
Order service nhận kết quả và cập nhật đơn. Trên AWS, ASG của service này scale theo độ dài queue `refunds`.

Java 21 · Spring Boot 4 · Spring Cloud AWS (SQS)

## Hành vi khi lỗi

- Mỗi instance xử lý tối đa 5 message song song (`APP_CONCURRENCY`).
- Ném exception (ví dụ không gửi được kết quả) thì message hiện lại sau visibility timeout 30s; quá 3 lần thì vào `refunds-dlq`.
- SQS giao trùng thì service mô phỏng thêm một lần; order service bỏ qua kết quả thứ hai vì đơn đã đổi trạng thái.
- Khi ASG scale-in, app chờ tối đa 30s để xử lý xong message đang dở.

## Chạy local

```bash
./mvnw spring-boot:run   # cổng 8083, đọc refunds-dev, gửi order-results-dev
```

Hoặc chạy cả bộ bằng `docker compose --profile app up -d --build` trong `tickethub-service` (dùng ElasticMQ).
Chạy thêm instance để xem các instance chia nhau message:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--server.port=9083 --app.instance-id=refund-2"
```

## Cấu hình

| Biến môi trường | Mặc định | Ý nghĩa |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `local` | `local` hoặc `aws` |
| `AWS_REGION` | `ap-southeast-1` | Region của SQS |
| `APP_REQUESTS_QUEUE` | `refunds-dev` (local), `refunds` (aws) | Queue nhận yêu cầu |
| `APP_RESULTS_QUEUE` | `order-results-dev` / `order-results` | Queue gửi kết quả |
| `APP_CONCURRENCY` | `5` | Số message xử lý song song trên một instance |
| `APP_FAIL_RATE` | `0` | Tỉ lệ hoàn tiền thất bại (0..1), dùng khi demo |
| `INSTANCE_ID` | (trống) | Ghi đè tên instance; trống thì lấy từ EC2 metadata hoặc hostname |

Trên EC2, credentials AWS lấy từ IAM Role (chỉ cần nhận `refunds` và gửi `order-results`, xem `docs/aws-tach-service.md`).
