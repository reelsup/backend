# Docker + 로컬 개발 환경 아키텍처

> Part 2 구현 완료 (2026.02.27)
> `docker compose up -d` + `./gradlew build` — BUILD SUCCESSFUL

---

## 적용 범위

- Docker Compose는 **로컬 개발 전용** (PostgreSQL 등 의존 서비스 실행)
- dev / staging / prod 환경은 K8s (Kustomize overlay)로 운영
- Spring Boot 환경 분리는 `application-{profile}.yml`로 처리

```
local    → Docker Compose (개발자 로컬)
dev      → K8s (Kustomize overlay)
staging  → K8s (Kustomize overlay)
prod     → K8s (Kustomize overlay)
```

---

## 디렉토리 구조

```
docker/
├── compose.yml            # Docker Compose 정의 (git 커밋)
├── .env.example           # 환경변수 템플릿 (git 커밋)
├── .env                   # 실제 로컬 값 (gitignored)
├── Dockerfile             # 멀티스테이지 빌드 (git 커밋)
└── secrets/
    ├── .gitkeep           # 디렉토리 유지 (git 커밋)
    └── db_password.txt    # DB 비밀번호 (gitignored)
```

---

## Secret 관리 전략

### 계층별 흐름

```
[로컬 개발]
docker/secrets/db_password.txt
  ↓ Docker Compose secrets
/run/secrets/db_password (컨테이너 내부)
  ↓ Spring Boot configtree
${db_password} 프로퍼티로 자동 매핑

[프로덕션 K8s]
외부 시크릿 매니저 (Vault / AWS Secrets Manager)
  ↓ External Secrets Operator
K8s Secret (Volume Mount → /run/secrets/)
  ↓ Spring Boot configtree (동일 경로)
${db_password} 프로퍼티로 자동 매핑
```

### 핵심: 로컬과 프로덕션이 동일한 패턴

- 두 환경 모두 `/run/secrets/` + `configtree`로 통일
- `application.yml` 구조가 환경 간 변경 없이 동작
- Spring Boot `optional:configtree:/run/secrets/` — 파일 없으면 기본값 사용

### Git 관리 원칙

| 파일 | Git | 이유 |
|------|-----|------|
| `.env.example` | 커밋 | 키 목록 + 주석만, 실제 값 없음 |
| `.env` | gitignore | 실제 로컬 값 |
| `secrets/*.txt` | gitignore | 비밀번호 등 민감 데이터 |
| `secrets/.gitkeep` | 커밋 | 디렉토리 존재 표시 |

---

## Docker Compose 상세

### compose.yml

```yaml
services:
  postgres:
    image: postgres:17-alpine
    environment:
      POSTGRES_DB: ${POSTGRES_DB:-reelsup_local}
      POSTGRES_USER: ${POSTGRES_USER:-reelsup}
      POSTGRES_PASSWORD_FILE: /run/secrets/db_password    # 환경변수 아닌 파일 참조
    secrets:
      - db_password
    ports:
      - "127.0.0.1:${POSTGRES_PORT:-35432}:5432"           # 루프백만 바인딩
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ... -d ..."]
      start_period: 10s                                    # 초기화 유예
```

### 기술 결정 & 근거

| 항목 | 선택 | 근거 |
|------|------|------|
| PostgreSQL 버전 | **17-alpine** | 2024.09 GA, 신규 프로젝트 기준 최신 |
| 비밀번호 전달 | **POSTGRES_PASSWORD_FILE** | Docker 공식 권장, 환경변수 노출 방지 |
| 포트 바인딩 | **127.0.0.1:35432** | 루프백만 노출 (보안), 다른 프로젝트와 포트 충돌 회피 |
| 헬스체크 | **pg_isready + start_period** | DB 초기화 유예 + DB명까지 확인 |

---

## Dockerfile 상세

### 3-Stage 레이어드 JAR 빌드

```
Stage 1: gradle:8.14-jdk21 (빌드)
  - Gradle 캐시 마운트 (--mount=type=cache)
  - ARG MODULE로 모듈 선택
  - bootJar 생성

Stage 2: eclipse-temurin:21-jdk-alpine (레이어 추출)
  - java -Djarmode=tools extract --layers
  - Fat JAR → 4개 레이어로 분리

Stage 3: eclipse-temurin:21-jre-alpine (런타임)
  - 비루트 사용자 (UID/GID 1001)
  - 4개 레이어 순서대로 COPY
  - JarLauncher로 실행
```

### 레이어드 JAR 구조

| 순서 | COPY 대상 | 변경 빈도 |
|------|----------|----------|
| 1 | dependencies/ | 매우 낮음 (라이브러리 업데이트 시만) |
| 2 | spring-boot-loader/ | 매우 낮음 (Spring Boot 업그레이드 시만) |
| 3 | snapshot-dependencies/ | 해당 없음 |
| 4 | application/ | 높음 (**코드 변경 시 이것만 교체**) |

> Fat JAR 방식 대비 코드만 변경된 경우 ~90% 이상 Docker 레이어 캐시 재사용 가능

### 빌드 소스 레이어 캐시 최적화 순서

```
변경 빈도 낮음 → 높음 순서로 COPY (Stage 1)
1. gradle/, gradlew, *.kts, gradle.properties  (빌드 스크립트)
2. build-logic/                                 (Convention Plugins)
3. common/                                      (공통 모듈)
4. ${MODULE}/                                   (실제 소스 — 가장 빈번)
```

### 기술 결정

| 항목 | 선택 | 근거 |
|------|------|------|
| JAR 방식 | **레이어드 JAR** | 코드 변경 시 application 레이어만 교체, 빌드 캐시 극대화 |
| 베이스 이미지 | **eclipse-temurin:21-jre-alpine** | Adoptium 공식, 경량(~130MB) |
| 비루트 사용자 | **UID/GID 1001 고정** | K8s SecurityContext와 매핑 용이 |
| Gradle 캐시 | **--mount=type=cache** | 반복 빌드 시 의존성 다운로드 재사용 |
| 테스트 스킵 | **-x test** | 이미지 빌드 시 테스트 불필요 (CI에서 별도 실행) |
| ENTRYPOINT | **JarLauncher** | 레이어드 JAR 실행 방식 (`java -jar` 대신) |

### 사용 예시

```bash
# API 모듈 이미지 빌드
docker build --build-arg MODULE=api -f docker/Dockerfile -t reelsup-api .

# Batch 모듈 이미지 빌드 (bootJar가 활성화된 경우만)
docker build --build-arg MODULE=batch -f docker/Dockerfile -t reelsup-batch .
```

---

## Spring Boot 프로파일 설정

### application.yml (공통)

```yaml
spring:
  profiles:
    active: ${SPRING_PROFILES_ACTIVE:local}    # 환경변수 없으면 local
  jpa:
    open-in-view: false                        # OSIV 비활성화 (best practice)
server:
  port: ${SERVER_PORT:8080}
```

### application-local.yml (로컬 개발)

```yaml
spring:
  config:
    import: "optional:configtree:/run/secrets/"  # Docker/K8s secrets 자동 읽기
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:35432}/${POSTGRES_DB:reelsup_local}
    username: ${POSTGRES_USER:reelsup}
    password: ${db_password:reelsup}             # configtree에서 주입, 없으면 기본값
```

- `driver-class-name` 제거: Spring Boot가 JDBC URL에서 자동 감지
- `hibernate.dialect` 제거: Hibernate가 DB 연결 후 자동 감지

---

## 로컬 개발 시작 가이드

```bash
# 1. 시크릿 파일 생성 (최초 1회)
echo "reelsup" > docker/secrets/db_password.txt

# 2. PostgreSQL 실행
cd docker && docker compose up -d

# 3. 앱 실행
./gradlew :api:bootRun

# 4. 종료
cd docker && docker compose down
```

---

## 알려진 제약사항

### 테스트 시 Docker Compose 필요

- `@SpringBootTest` 테스트가 실제 DB 연결을 시도
- `./gradlew build` 전에 `docker compose up -d` 필요
- 향후 **Testcontainers** 도입으로 해결 예정 (테스트 자체에서 컨테이너 관리)

### spring-boot-jackson2 (deprecated)

- Spring Boot 4.3에서 제거 예정
- SpringDoc swagger-core의 Jackson 3 지원 시 제거

---

## 검증 결과

- [x] `docker compose up -d` → PostgreSQL 17.9 healthy
- [x] `./gradlew :api:bootRun` → DB 접속 성공 (35432 포트)
- [x] `./gradlew build` → 전체 빌드 + 테스트 통과
- [x] Secret 파일 → configtree → Spring Boot 프로퍼티 매핑 정상
- [x] `127.0.0.1` 바인딩으로 외부 노출 차단 확인
