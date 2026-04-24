# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```bash
mvn clean package              # build JAR
mvn clean package -DskipTests  # build without tests
mvn test                       # run all tests
mvn test -Dtest=FileUploadControllerTest  # run a single test class

docker-compose up --build      # start full stack (app + MySQL + Redis + Redpanda)
docker-compose down            # stop and remove containers
```

## Architecture

**Upload flow** — `FileUploadService` orchestrates five ordered steps:
1. Persist `FileUploadRecord` (status=PENDING) in MySQL via `FileUploadRepository`
2. Upload file bytes to AWS S3 via `S3ClientUtil`
3. Update record status to UPLOADED
4. Publish a `FileUploadEvent` to the `file-uploaded-events` Kafka topic via `KafkaProducerUtil`
5. Cache the record status in Redis for 24 h via `RedisUtil`

**REST layer** — `FileUploadController` exposes three endpoints on `/api/files`:
- `POST /upload` — multipart file upload, returns `FileUploadResponse` with the record id
- `GET /{id}/status` — returns current status (reads from Redis cache first)
- `GET /health` — liveness check

**Infrastructure utilities** (`infrastructure/`) wrap the three external systems. Their Spring beans are configured in `config/KafkaConfig`, `config/RedisConfig`, and `config/S3Config`. `S3Config` supports both real AWS and LocalStack (set `AWS_S3_ENDPOINT`).

**Persistence** — `FileUploadRecord` is a JPA entity with a `status` enum (`PENDING / UPLOADING / UPLOADED / FAILED`). `FileUploadRepository` is a plain Spring Data JPA interface.

## External Services

All connection parameters are driven by env vars with fallback defaults in `application.yml`:

| Service | Default | Key env vars |
|---|---|---|
| MySQL 8 | `localhost:3306/fileuploader` | `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DB`, `MYSQL_USER`, `MYSQL_PASSWORD` |
| Redis 7 | `localhost:6379` | `REDIS_HOST`, `REDIS_PORT` |
| Kafka (Redpanda) | `localhost:9092` | `KAFKA_BOOTSTRAP_SERVERS` |
| AWS S3 | — | `AWS_REGION`, `AWS_ACCESS_KEY_ID`, `AWS_SECRET_KEY`, `AWS_S3_BUCKET`, `AWS_S3_ENDPOINT` |

Copy `.env.example` to `.env` before running locally without Docker Compose.

## Stack

- Java 17, Spring Boot 3.2.4
- Spring Web, Data JPA, Data Redis, Kafka
- AWS SDK v1 (S3)
- MySQL Connector, Lombok
- Docker Compose: MySQL 8, Redis 7, Redpanda (Kafka-compatible), Redpanda Console (UI at port 8090)
