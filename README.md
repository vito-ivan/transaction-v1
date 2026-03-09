# Transaction V1 API

- Java 25 · Spring Boot 4 · WebFlux (reactive)
- OpenAPI Generator — delegate pattern
- R2DBC + H2 in-memory
- Reactive HTTP client toward `account-v1` (port 8080)

---

## Architecture

```mermaid
flowchart LR
  Client["Client / Swagger UI"] -->|HTTP JSON| API["TransactionsApiDelegateImpl"]
  API --> UC["Use Cases\n- CreateDepositService\n- CreateWithdrawalService\n- CreateTransferService\n- GetTransactionHistoryService"]
  UC --> Repo["TransactionRepository (port)"]
  UC --> AccClient["AccountApiClient (port)"]
  Repo --> R2DBC["R2dbcTransactionRepository"]
  AccClient --> HTTP["AccountClient (WebClient)"]
  R2DBC --> H2[(H2 in-memory)]
  HTTP --> AccountSvc["account-v1\n:8080"]
```

---

## Run with Docker Compose

```bash
# 1. Build + run
docker compose up --build

# 2. Logs
docker compose logs -f --tail=120

# 3. Stop
docker compose down
```

---

## API

| Resource     | URL                                                         |
|--------------|-------------------------------------------------------------|
| Swagger UI   | http://localhost:8085/webjars/swagger-ui/index.html         |
| OpenAPI spec | `src/main/resources/openapi/api.yaml`                       |
| Health       | http://localhost:8085/actuator/health                       |

### Endpoints

| Method | Path                               | Description                    |
|--------|------------------------------------|--------------------------------|
| POST   | `/transactions/deposits`           | Register a deposit             |
| POST   | `/transactions/withdrawals`        | Register a withdrawal          |
| POST   | `/transactions/transfers`          | Register a transfer            |
| GET    | `/transactions/{accountId}/history`| Get transaction history        |

---

## Tests

```bash
# Compile without tests
.\mvnw.cmd -DskipTests clean package

# Run tests
.\mvnw.cmd -DskipTests=false test
```
