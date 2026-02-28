# ReelsUp Backend

AI를 활용한 숏폼 영상 자동 생성 서비스의 백엔드 API 서버입니다.

## Tech Stack

| 분류 | 기술 |
|------|------|
| Language | Kotlin 2.2 |
| Framework | Spring Boot 4.0 (Spring Framework 7) |
| Database | PostgreSQL 17, JPA + Kotlin JDSL |
| Build | Gradle 8.14 (Kotlin DSL), Convention Plugins |
| Test | Kotest 6.x (BehaviorSpec) + MockK + Testcontainers |
| Code Quality | ktlint + detekt |
| API Docs | SpringDoc OpenAPI 3 |
| Observability | Micrometer + Prometheus, kotlin-logging |
| Runtime | JDK 21 |

## Project Structure

```
reelsup-backend/
├── api/           # REST API 서버 (Spring Boot)
├── batch/         # 배치 처리
├── common/        # 공유 도메인 (BaseEntity, ErrorCode 등)
├── build-logic/   # Gradle Convention Plugins
├── docker/        # Dockerfile + compose.yml
├── docs/          # 아키텍처 · 계획 · 리서치 문서
└── infra/         # Terraform + K8s (향후)
```

## Getting Started

### Prerequisites

- JDK 21+
- Docker & Docker Compose

### Setup

```bash
# 1. 시크릿 파일 생성 (최초 1회)
echo "reelsup" > docker/secrets/db_password.txt

# 2. PostgreSQL 실행
cd docker && docker compose up -d && cd ..

# 3. 빌드 + 테스트
./gradlew build

# 4. API 서버 실행
./gradlew :api:bootRun
```

서버가 `http://localhost:8080`에서 실행됩니다.

### API Documentation

서버 실행 후 Swagger UI에서 API를 확인할 수 있습니다:

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Testing

단위 테스트와 E2E 테스트가 소스셋으로 분리되어 있습니다.

```bash
./gradlew test        # 단위 테스트 (MockK, DB 불필요)
./gradlew e2eTest     # E2E 테스트 (Testcontainers, Docker 필요)
./gradlew check       # 전체 (단위 + E2E + ktlint + detekt)
```

| 구분 | 소스셋 | 특성 |
|------|--------|------|
| 단위 | `src/test/` | MockK 기반, 병렬, ~6초 |
| E2E | `src/e2eTest/` | Testcontainers (PostgreSQL + Redis), WebTestClient, 순차, ~10초 |

E2E 테스트는 Docker가 실행 중이어야 합니다 (Testcontainers가 컨테이너를 자동 생성/정리).

자세한 내용은 [`docs/architecture/testing.md`](docs/architecture/testing.md)를 참조하세요.

## Architecture

```
Controller → Facade → Service → Repository
```

- **Facade 패턴**: Service 간 직접 호출 금지, Facade를 통한 조합
- **RFC 9457 ProblemDetail**: 표준 에러 응답
- **Soft Delete**: `deletedAt` + `@SQLRestriction`

자세한 내용은 [`docs/`](docs/README.md)를 참조하세요.
