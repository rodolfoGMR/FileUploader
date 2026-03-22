# file-uploader

Microservice responsible for uploading local files to **AWS S3**, built with **Java 17 + Spring Boot 3**.

| Layer | Technology |
|---|---|
| Web | Spring MVC (REST) |
| Persistence | Spring Data JPA + MySQL 8 |
| Cache | Redis 7 |
| Messaging | Apache Kafka (Redpanda) |
| Storage | AWS S3 (SDK v1) |
| Containers | Docker + Docker Compose |

---

## Project Structure

```
file-uploader/
├── src/main/java/com/filesender/
│   ├── FileUploaderApplication.java       # Main class
│   ├── config/
│   │   ├── KafkaConfig.java               # KafkaTemplate + topic creation
│   │   ├── RedisConfig.java               # RedisTemplate bean
│   │   └── S3Config.java                  # AmazonS3 bean (real AWS or LocalStack)
│   ├── controller/
│   │   └── FileUploadController.java      # REST endpoints
│   ├── dto/
│   │   ├── FileUploadEvent.java           # Kafka event DTO
│   │   └── FileUploadResponse.java        # HTTP response DTO
│   ├── infrastructure/
│   │   ├── KafkaProducerUtil.java         # Kafka tooling helper
│   │   ├── RedisUtil.java                 # Redis tooling helper
│   │   └── S3ClientUtil.java              # S3 tooling helper
│   ├── model/
│   │   └── FileUploadRecord.java          # JPA entity (MySQL)
│   ├── repository/
│   │   └── FileUploadRepository.java      # Spring Data JPA repo
│   └── service/
│       └── FileUploadService.java         # Orchestration logic
├── docker/
│   ├── mysql/init.sql
│   └── redpanda/console-config.yml
├── test-files/                            # Mount point for test uploads
├── docker-compose.yml
├── Dockerfile
└── pom.xml
```

---

## Quick Start

### 1. Set AWS credentials (or use LocalStack)

```bash
# Copy and edit the env file
cp .env.example .env
# Fill in: AWS_ACCESS_KEY_ID, AWS_SECRET_KEY, AWS_S3_BUCKET
```

### 2. Start all services

```bash
docker-compose up --build
```

Services:
- **App**: http://localhost:8080
- **Redpanda Console**: http://localhost:8090
- **MySQL**: localhost:3306 (user: `appuser`, pass: `apppassword`, db: `fileuploader`)
- **Redis**: localhost:6379

### 3. Upload a file

```bash
curl -X POST http://localhost:8080/api/files/upload \
  -F "file=@test-files/sample.txt"
```

### 4. Check status

```bash
curl http://localhost:8080/api/files/1/status
```

---

## API

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/files/upload` | Upload a file (multipart/form-data, field: `file`) |
| `GET` | `/api/files/{id}/status` | Get upload status by record ID |
| `GET` | `/api/files/health` | Health check |

---

## Running Tests

```bash
mvn test
```

---

## Upload Flow

```
HTTP POST /api/files/upload
        │
        ▼
FileUploadController
        │
        ▼
FileUploadService
  ├─ 1. Save PENDING record → MySQL
  ├─ 2. Upload file → AWS S3
  ├─ 3. Update record to UPLOADED → MySQL
  ├─ 4. Publish event → Kafka (Redpanda) [topic: file-uploaded-events]
  └─ 5. Cache status → Redis (TTL 24h)
        │
        ▼
FileUploadResponse (JSON)
```
