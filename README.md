# Banking – Giao tiếp nội bộ giữa các service (Bài 4)

```
                          banking-network (bridge, DNS nội bộ của Docker)
 client ─► :8081 transaction-service ──HTTP──► http://account-service:8080 ──► core-db:5432 (banking_db)
 client ─► :8080 account-service ─────────────────────────────────────────────┘
```

| Service | Port host | Vai trò |
|---|---|---|
| `core-db` | – (không publish) | PostgreSQL 16, volume `pg-data` |
| `account-service` | `8080` | Quản lý tài khoản; thêm API nội bộ `debit` / `credit` |
| `transaction-service` | `8081` | **Mới** – chuyển tiền, gọi `account-service` bằng `RestTemplate` |

## Gọi service bằng tên container (không dùng localhost / IP)

`docker-compose.yml`:

```yaml
transaction-service:
  build: ./transaction-service
  ports:
    - "8081:8081"
  environment:
    ACCOUNT_SERVICE_URL: http://account-service:8080   # tên container, Docker DNS phân giải
  networks:
    - banking-network
```

`transaction-service/src/main/java/com/bank/transaction/AccountServiceClient.java`:

```java
// GET http://account-service:8080/api/accounts/number/{n}
AccountDto account = restTemplate.exchange(url, HttpMethod.GET, entity(requestId), AccountDto.class).getBody();
// 404 -> HttpClientErrorException.NotFound -> tài khoản không tồn tại
```

Mỗi request gửi kèm header `X-Request-Id` + `X-Caller`, `account-service` ghi log lại
(`RequestLoggingFilter`) → lần theo được một giao dịch qua cả 2 service.

## API chuyển tiền – `POST http://localhost:8081/api/transactions/transfer`

```json
{
  "sourceAccountNumber": "190326857744",
  "destinationAccountNumber": "190387278092",
  "amount": 1000000,
  "description": "Tra tien an trua"
}
```

Luồng xử lý (`TransferService`):

1. Gọi `account-service` kiểm tra **tài khoản nguồn có tồn tại** → không có: `404`, dừng.
2. Kiểm tra tài khoản đích tồn tại → không có: `404`.
3. Tài khoản nguồn phải `ACTIVE` và đủ số dư → không đủ: `409`.
4. `debit` tài khoản nguồn, `credit` tài khoản đích (nếu credit lỗi thì hoàn tiền lại nguồn).
5. Lưu giao dịch vào bảng `transactions` (`SUCCESS` / `FAILED` + lý do). Xem lại: `GET /api/transactions`.

| Tình huống | Kết quả |
|---|---|
| Chuyển 1.000.000 hợp lệ | `201`, `SUCCESS`; số dư 5.000.000 → 4.000.000 và 2.500.000 → 3.500.000 |
| Tài khoản nguồn không tồn tại | `404 Source account ... not found` |
| Tài khoản đích không tồn tại | `404 Destination account ... not found` |
| Không đủ số dư | `409 Insufficient balance` |

## Chạy

```bash
docker compose up -d --build
.\show-request-flow.ps1 <requestId>      # gộp log 2 service theo thời gian cho 1 giao dịch
```

Collection Postman: `postman/transaction-service.postman_collection.json`.

## Bằng chứng

Code gọi API liên service (`AccountServiceClient` – RestTemplate tới `http://account-service:8080`):

![code](evidence/01-code-resttemplate-call.png)

Log một giao dịch thành công chạy xuyên suốt `transaction-service` ↔ `account-service`:

![success](evidence/02-logs-transfer-success.png)

Log khi tài khoản nguồn không tồn tại (account-service trả 404, giao dịch bị từ chối):

![source not found](evidence/03-logs-source-not-found.png)
