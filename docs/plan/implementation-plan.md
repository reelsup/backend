# ReelsUp Backend - 구현 계획서

> **기반 문서**: `docs/plan/claude-setup-plan.md` (의사결정 완료)
> **참조**: SAY-BE-API `.claude` 구조 (4 agents, 9 skills, 20 rules)
> **목표**: 6개 파트로 나누어 순서대로 구현
>
> Part 1 ✅ | Part 2 ✅ | Part 3 ✅ | Part 4 ✅ | Part 5 ✅ | Part 6 ✅
> 횡단 관심사 (A~G) ✅ — `docs/plan/cross-cutting-concerns-plan.md` 참조

---

## 파트 구성 개요

| 파트 | 내용 | 산출물 수 | 의존성 |
|------|------|----------|--------|
| **Part 1** | Gradle 멀티모듈 빌드 시스템 | 12개 파일 | 없음 |
| **Part 2** | Docker + 로컬 개발 환경 | 2개 파일 | Part 1 |
| **Part 3** | .claude 설정 (settings, CLAUDE.md) | 2개 파일 | Part 1 |
| **Part 4** | .claude/rules (코딩 규칙 9개 + 기존 2개 = 11개) | 9개 파일 | Part 3 |
| **Part 5** | .claude/agents (서브에이전트 4개) | 4개 파일 | Part 4 |
| **Part 6** | .claude/skills (스킬 3개 + 기존 1개) | 3개 파일 | Part 4, 5 |

---

## Part 1: Gradle 멀티모듈 빌드 시스템

> 프로젝트의 기반. 처음부터 멀티모듈 구조로 세팅한다.
> 초기에는 `api` 모듈만 활성화하고, `batch`/`common`은 구조만 준비.

### 산출물

| # | 파일 | 설명 |
|---|------|------|
| **루트** | | |
| 1-1 | `settings.gradle.kts` | rootProject.name, includeBuild("build-logic"), include 모듈, dependencyResolutionManagement |
| 1-2 | `build.gradle.kts` | plugins { apply false }, 서브모듈 공통 설정 없음 (Convention Plugin으로 위임) |
| 1-3 | `gradle/libs.versions.toml` | 모든 의존성 + 플러그인 버전 중앙 관리 |
| 1-4 | `gradle.properties` | 빌드 성능 (caching, parallel, configuration-cache, JVM 옵션) |
| **build-logic/** | | |
| 1-5 | `build-logic/settings.gradle.kts` | Version Catalog 공유 설정 |
| 1-6 | `build-logic/build.gradle.kts` | `kotlin-dsl` 플러그인, Spring Boot/Kotlin 플러그인 의존성 |
| 1-7 | `build-logic/src/main/kotlin/reelsup.kotlin-conventions.gradle.kts` | Kotlin 공통 — JVM Toolchain 21, ktlint, detekt |
| 1-8 | `build-logic/src/main/kotlin/reelsup.spring-conventions.gradle.kts` | Spring Boot 공통 — starter, test, 프로필 |
| 1-9 | `build-logic/src/main/kotlin/reelsup.jpa-conventions.gradle.kts` | JPA 공통 — kapt/ksp, QueryDSL, PostgreSQL |
| **모듈별** | | |
| 1-10 | `api/build.gradle.kts` | `plugins { id("reelsup.spring-conventions"); id("reelsup.jpa-conventions") }` |
| 1-11 | `batch/build.gradle.kts` | `plugins { id("reelsup.spring-conventions") }` (초기 빈 모듈) |
| 1-12 | `common/build.gradle.kts` | `plugins { id("reelsup.kotlin-conventions") }` (공통 라이브러리 모듈, Spring Boot BOM) |

### Convention Plugin 역할 분리

```
reelsup.kotlin-conventions        ← 모든 모듈의 기반
├── Kotlin JVM + JDK 21 Toolchain
├── ktlint 플러그인
├── detekt 플러그인
└── 공통 테스트 (Kotest BehaviorSpec + MockK + kotest-extensions-spring)

reelsup.spring-conventions        ← api, batch가 사용
├── apply: reelsup.kotlin-conventions (상속)
├── Spring Boot 플러그인
├── spring-boot-starter-web
├── spring-boot-starter-test
└── SpringDoc (API 문서화)

reelsup.jpa-conventions           ← api (나중에 batch도)가 사용
├── spring-boot-starter-data-jpa
├── QueryDSL (kapt/ksp)
├── PostgreSQL 드라이버
└── allOpen (JPA Entity용)
```

### 모듈 의존성 방향

```
api ──→ common
batch ──→ common
common ──→ Spring Boot BOM (JPA, Web) — BaseEntity, BusinessException용
```

### 핵심 의존성 (libs.versions.toml)

```toml
[versions]
kotlin = "2.1.x"             # Spring Boot 4.0 호환 확인 필요
spring-boot = "4.0.3"
jdk = "21"

# 코드 품질
ktlint-plugin = "..."        # jlleitschuh/ktlint-gradle 플러그인
detekt = "..."

# 테스트
kotest = "..."               # Kotest BOM (BehaviorSpec, Assertions, Property)
kotest-extensions-spring = "..."  # Spring 통합
mockk = "..."

# DB
postgresql = "..."
querydsl = "..."             # Jackson 3 호환 확인 필요

# 문서화
springdoc = "..."            # Spring Boot 4.0 호환 확인 필요

[libraries]
spring-boot-starter-web = { module = "org.springframework.boot:spring-boot-starter-web" }
spring-boot-starter-data-jpa = { module = "org.springframework.boot:spring-boot-starter-data-jpa" }
spring-boot-starter-test = { module = "org.springframework.boot:spring-boot-starter-test" }
# ... (BOM으로 버전 생략 가능)

[plugins]
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
kotlin-spring = { id = "org.jetbrains.kotlin.plugin.spring", version.ref = "kotlin" }
kotlin-jpa = { id = "org.jetbrains.kotlin.plugin.jpa", version.ref = "kotlin" }
spring-boot = { id = "org.springframework.boot", version.ref = "spring-boot" }
ktlint = { id = "org.jlleitschuh.gradle.ktlint", version.ref = "ktlint-plugin" }
detekt = { id = "io.gitlab.arturbosch.detekt", version.ref = "detekt" }
```

### 초기 앱 소스 (api 모듈)

| # | 파일 | 설명 |
|---|------|------|
| — | `api/src/main/kotlin/com/reelsup/api/ReelsUpApplication.kt` | `@SpringBootApplication` 진입점 |
| — | `api/src/main/resources/application.yml` | 공통 설정 |
| — | `api/src/main/resources/application-local.yml` | Docker Compose DB 접속 |
| — | `api/src/test/kotlin/com/reelsup/api/ReelsUpApplicationTest.kt` | 컨텍스트 로드 테스트 |

### 검증 기준
- [x] `./gradlew build` 전체 빌드 성공 (api, batch, common 모두)
- [x] `./gradlew :api:bootRun` 앱 기동 가능
- [x] `./gradlew ktlintCheck` 전체 모듈 린트 검사
- [x] `./gradlew detekt` 전체 모듈 정적 분석
- [x] `./gradlew :api:dependencies` 에서 Version Catalog 버전 확인
- [x] Convention Plugin이 모듈별 올바르게 적용 확인

### 호환성 검증 결과 (2026.02 확인)

| 라이브러리 | 버전 | Spring Boot 4.0 호환 | 비고 |
|-----------|------|---------------------|------|
| MockK + SpringMockK | 5.x | ✅ | Spring Framework 7 지원 |
| QueryDSL | 5.x (Jakarta) | ✅ | Jackson 직접 의존 없음 |
| SpringDoc | 3.0.1 | ⚠️ 조건부 | swagger-core가 Jackson 2 의존 → `spring-boot-jackson2` 폴백 필요 |

### 주의사항
- SpringDoc 사용 시 `spring-boot-jackson2` 의존성 추가 필요 (swagger-core Jackson 2 호환)
- `plugins {}` 블록에서 `alias(libs.plugins.xxx)` 방식 사용 (Best Practice)
- `allprojects {}` / `subprojects {}` 사용 금지 — Convention Plugin으로 대체
- `buildSrc/` 사용 금지 — `build-logic/` included build 방식 사용

---

## Part 2: Docker + 로컬 개발 환경

> 로컬 개발에 필요한 인프라(PostgreSQL 등)를 Docker Compose로 제공한다.

### 산출물

| # | 파일 | 설명 |
|---|------|------|
| 2-1 | `docker/compose.yml` | PostgreSQL 17 + (옵션: Redis) |
| 2-2 | `docker/Dockerfile` | 멀티스테이지 빌드 (JDK 21 기반) |

### compose.yml 구성

```yaml
services:
  postgres:
    image: postgres:17-alpine
    ports: ["127.0.0.1:5433:5432"]
    environment:
      POSTGRES_DB: ${POSTGRES_DB:-reelsup_local}
      POSTGRES_USER: ${POSTGRES_USER:-reelsup}
      POSTGRES_PASSWORD_FILE: /run/secrets/db_password
    secrets:
      - db_password
```

### Dockerfile 구성 (모듈별, 멀티스테이지)

> 멀티모듈에서는 모듈별로 Dockerfile을 두거나, 루트에서 ARG로 모듈을 선택한다.

```dockerfile
# docker/Dockerfile
ARG MODULE=api

# Stage 1: Build
FROM gradle:8.14-jdk21 AS builder
COPY . /app
WORKDIR /app
RUN ./gradlew :${MODULE}:bootJar --no-daemon

# Stage 2: Runtime
FROM eclipse-temurin:21-jre
ARG MODULE=api
COPY --from=builder /app/${MODULE}/build/libs/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```

```bash
# 사용 예시
docker build --build-arg MODULE=api -f docker/Dockerfile -t reelsup-api .
docker build --build-arg MODULE=batch -f docker/Dockerfile -t reelsup-batch .
```

### Spring Boot 프로필 설정 (Part 1 연계)

| 파일 | 용도 |
|------|------|
| `api/src/main/resources/application.yml` | 공통 설정 |
| `api/src/main/resources/application-local.yml` | Docker Compose PostgreSQL 접속 |
| `api/src/test/resources/application-test.yml` | 테스트 설정 |

### 검증 기준
- [x] `docker compose up -d` 후 PostgreSQL 17 접속 가능
- [x] `./gradlew :api:bootRun --args='--spring.profiles.active=local'` 앱 기동
- [x] `docker build --build-arg MODULE=api -f docker/Dockerfile .` 이미지 빌드 성공

---

## Part 3: .claude 설정

> Claude Code가 프로젝트를 이해하기 위한 핵심 설정 파일.

### 산출물

| # | 파일 | 설명 |
|---|------|------|
| 3-1 | `.claude/settings.json` | hooks + permissions |
| 3-2 | `CLAUDE.md` | 프로젝트 루트 메모리 |

### 3-1. settings.json

```json
{
  "hooks": {
    "PostToolUse": [
      {
        "matcher": "Write|Edit",
        "hooks": [
          {
            "type": "command",
            "command": "./gradlew ktlintFormat -q 2>/dev/null || true"
          }
        ]
      },
      {
        "matcher": "Write|Edit",
        "hooks": [
          {
            "type": "command",
            "command": "./gradlew compileKotlin -q 2>/dev/null || true"
          }
        ]
      }
    ]
  },
  "permissions": {
    "allow": [
      "Write",
      "Edit",
      "Bash(./gradlew *)",
      "Bash(docker *)",
      "Bash(docker compose *)",
      "Bash(git *)"
    ]
  }
}
```

### 3-2. CLAUDE.md (~60줄)

계획서 Section 6의 확정 내용을 그대로 반영:
- 기술 스택 요약
- 프로젝트 구조 설명
- 필수 강제 규칙 4개
- 로컬 개발 명령어
- 문제 해결 가이드

### 검증 기준
- [x] Claude Code 세션 시작 시 CLAUDE.md 자동 로드 확인
- [x] Write/Edit 후 ktlintFormat hook 자동 실행 확인
- [x] permissions에 설정된 명령어 자동 승인 확인

---

## Part 4: .claude/rules (코딩 규칙)

> 코드 작성 시 Claude가 준수할 규칙. 주제별 파일 분리, paths 스코핑 적용.

### 산출물

| # | 파일 | paths 스코핑 | 줄 수(목표) |
|---|------|-------------|-----------|
| 4-1 | `rules/architecture.md` | `src/**/*.kt`, `**/src/**/*.kt` | 60-80줄 |
| 4-2 | `rules/coding-conventions.md` | `**/*.kt`, `**/*.kts` | 80-100줄 |
| 4-3 | `rules/database.md` | `**/entity/**`, `**/repository/**` | 50-70줄 |
| 4-4 | `rules/error-handling.md` | `src/**/*.kt`, `**/src/**/*.kt` | 40-60줄 |
| 4-5 | `rules/git-workflow.md` | (무조건 로드) | 40-50줄 |
| 4-6 | `rules/naming-conventions.md` | `**/*.kt` | 50-70줄 |
| 4-7 | `rules/testing.md` | `**/test/**/*.kt` | 60-80줄 |
| 4-8 | `rules/transaction-patterns.md` | `**/service/**`, `**/facade/**` | 40-50줄 |

### 각 규칙 핵심 내용

**4-1. architecture.md**
- Layered: Controller → Facade → Service → Repository
- Controller: 요청 검증 + Envelope 응답 변환만
- Facade: 복합 로직 조합 (Service 간 호출은 반드시 Facade 경유)
- Service: 단일 도메인 로직 (Service → Service 직접 호출 금지)
- Repository: Spring Data JPA + QueryDSL

**4-2. coding-conventions.md**
- Kotlin 공식 스타일 (ktlint 기준)
- data class 활용 (DTO, VO, Request, Response)
- nullable 최소화, `!!` 사용 금지
- 확장 함수: 유틸성만, 비즈니스 로직 금지
- `var` 최소화, `val` 우선

**4-3. database.md**
- BaseEntity: `id`, `createdAt`, `updatedAt`, `deletedAt`
- Soft Delete: `@SQLRestriction("deleted_at IS NULL")`
- Entity 규칙: `@Entity`, `protected constructor`, `companion object`
- QueryDSL: 복잡한 쿼리에만 사용, 단순 CRUD는 JPA Repository
- 초기: `ddl-auto=validate` (로컬: `update`)

**4-4. error-handling.md**
- 예외 클래스: `{Domain}{Condition}Exception` (예: `UserNotFoundException`)
- GlobalExceptionHandler: `@RestControllerAdvice`
- ErrorCode enum: `code`, `message`, `httpStatus`
- Envelope 에러 응답: `{ success: false, data: null, error: { code, message } }`

**4-5. git-workflow.md**
- 커밋: `<type>(<scope>): <subject>` (한글, 50자 이내)
- type: feat, fix, refactor, test, docs, chore
- 커밋/푸시 전 3문단 요약 필수
- PR: 제목 + 변경사항 + 테스트 결과

**4-6. naming-conventions.md**
- 패키지: `com.reelsup.{module}.{domain}` (lowercase)
- 클래스: PascalCase — `UserService`, `UserFacade`, `UserController`
- DTO: `{Action}{Domain}Request`, `{Domain}Response`
- Entity: 도메인명 그대로 (예: `User`, `Video`)
- 상수: UPPER_SNAKE_CASE

**4-7. testing.md**
- Kotest (BehaviorSpec) + MockK
- Given-When-Then: `given {} / when {} / then {}` 구조
- 클래스: `{Class}Test : BehaviorSpec({})`
- 한글 서술: `given("유효한 사용자") { when("로그인하면") { then("토큰을 반환한다") } }`
- Assertion: Kotest 내장 matcher (`shouldBe`, `shouldNotBeNull()` 등)
- 단위 테스트 필수, 통합 테스트 권장
- Spring 통합: `kotest-extensions-spring` 사용

**4-8. transaction-patterns.md**
- `@Transactional`: Service 메서드 레벨에서만 선언
- 읽기 전용: `@Transactional(readOnly = true)`
- 트랜잭션 내 외부 API 호출 금지
- Facade에서 트랜잭션 경계 결정 (여러 Service 조합 시)

### 기존 rules (유지)
- `rules/claude-config.md` — .claude 파일 편집 시 Best Practice 참조
- `rules/gradle-config.md` — Gradle 빌드 파일 편집 시 Best Practice 참조

### 검증 기준
- [x] 각 규칙 파일에 paths frontmatter 올바르게 설정
- [x] 해당 파일 타입 편집 시 규칙이 로드되는지 확인
- [x] 규칙 간 모순/중복 없음

---

## Part 5: .claude/agents (서브에이전트)

> SAY-BE-API의 4개 에이전트를 Kotlin/Spring Boot 맥락으로 변환.

### 산출물

| # | 파일 | model | tools | 줄 수(목표) |
|---|------|-------|-------|-----------|
| 5-1 | `agents/feature-impl.md` | sonnet | Read, Write, Edit, Bash, Grep, Glob, Task | 120-150줄 |
| 5-2 | `agents/senior-reviewer.md` | opus | Read, Grep, Glob, Bash | 140-170줄 |
| 5-3 | `agents/test-runner.md` | haiku | Bash, Read | 80-100줄 |
| 5-4 | `agents/impl-reviewer.md` | sonnet | Read, Grep, Glob, Bash | 120-150줄 |

### 각 에이전트 핵심 설계

**5-1. feature-impl.md (기능 구현)**
- TDD 사이클: RED → GREEN → REFACTOR
- 구현 순서: Entity → Repository → Service → Facade → Controller
- 테스트 먼저 작성 → 구현 → 리팩터링
- 린팅: `ktlintCheck` → `detekt` → `compileKotlin`
- rules 참조: architecture, coding-conventions, database, naming-conventions

**5-2. senior-reviewer.md (시니어 리뷰)**
- 체크리스트:
  - 트랜잭션 경계 올바른가?
  - N+1 쿼리 발생 가능성?
  - 동시성 이슈?
  - 보안 취약점? (SQL Injection, XSS 등)
  - 엣지케이스 처리?
- Spring 특화: `@Transactional` 전파, Bean 스코프, 순환 의존성
- 출력: 심각도별 분류 (CRITICAL / WARNING / INFO)

**5-3. test-runner.md (테스트 실행)**
- 실행 순서: `ktlintCheck` → `detekt` → `compileKotlin` → `test`
- 전체: `./gradlew check`
- 모듈별: `./gradlew :module:test`
- 단일: `./gradlew test --tests "패키지.클래스"`
- 타임아웃: 5분
- 실패 시 상세 로그 출력

**5-4. impl-reviewer.md (구현 검증)**
- 규칙 준수 검증:
  - Facade 패턴 준수? (Service 간 직접 호출 없는지)
  - 네이밍 컨벤션 일치?
  - Envelope 패턴 적용?
  - 테스트 존재 여부?
  - Soft Delete 패턴 적용?
- 기획 대비 완성도 확인
- senior-reviewer와 역할 분리: impl-reviewer=**규칙**, senior-reviewer=**설계**

### 검증 기준
- [x] 각 에이전트 YAML frontmatter 유효
- [x] Task tool로 에이전트 호출 가능
- [x] tools 권한이 역할에 맞게 최소화됨

---

## Part 6: .claude/skills (스킬)

> 워크플로우 자동화. 기존 gradle-review 외 3개 추가.

### 산출물

| # | 파일 | 설명 |
|---|------|------|
| 6-1 | `skills/implement/SKILL.md` | 구현 오케스트레이터 (SAY의 /implement 차용) |
| 6-2 | `skills/code-review/SKILL.md` | 코드 리뷰 자동화 |
| 6-3 | `skills/api-docs/SKILL.md` | SpringDoc/Swagger 문서 검증 |
| — | `skills/gradle-review/SKILL.md` | (이미 생성됨) |

### 각 스킬 핵심 설계

**6-1. /implement (구현 오케스트레이터) — ~200줄**

```
Phase 1: 분석
  - 기획서/요구사항 파악
  - 기존 코드 스캔 (관련 파일 탐색)
  - 영향 범위 분석

Phase 2: 계획
  - 태스크 분해
  - 테스트 시나리오 추출
  - 파일별 변경 범위 정리
  → Sync Point ① — 사용자 승인

Phase 3: 구현
  - feature-impl 에이전트로 병렬 구현
  - 파일 소유권 분리 (에이전트 간 충돌 방지)

Phase 4: 검증
  - test-runner: ktlint + detekt + compile + test
  - impl-reviewer: 규칙 준수 검증
  - senior-reviewer: 설계/품질 리뷰
  → Sync Point ② — 최종 확인
```

**6-2. /code-review — ~80줄**

- rules 기반 컨벤션 검증
- `./gradlew ktlintCheck detekt compileKotlin test` 자동 실행
- 위반 사항 리포트 (테이블 형식)
- $ARGUMENTS로 특정 파일/디렉토리 지정 가능

**6-3. /api-docs — ~100줄**

- SpringDoc 어노테이션 검증
  - `@Operation(summary, description)` 존재?
  - `@ApiResponse` 상태 코드별 정의?
  - Request/Response 스키마 example 존재?
- Controller 엔드포인트별 문서화 완성도 체크
- 출력: 엔드포인트별 문서화 상태 테이블

### 검증 기준
- [x] `/implement`, `/code-review`, `/api-docs` 슬래시 커맨드로 호출 가능
- [x] implement 스킬에서 에이전트 위임 정상 동작
- [x] 각 스킬 출력 형식이 일관적

---

## 구현 순서 및 의존성 그래프

```
Part 1 (Gradle)
  ↓
Part 2 (Docker) ──→ Part 3 (.claude 설정)
                       ↓
                    Part 4 (rules)
                       ↓
                    Part 5 (agents) ──→ Part 6 (skills)
```

### 작업 전략

- **Part 1~2**: 순차 실행 (빌드 → 환경)
- **Part 3**: Part 1 완료 후 (Gradle 명령어 의존)
- **Part 4**: 8개 rules 파일은 **병렬 작성 가능** (독립적)
- **Part 5**: 4개 agents 파일은 **병렬 작성 가능** (rules 참조만)
- **Part 6**: agents 완료 후 (implement 스킬이 에이전트를 위임)

### 총 산출물 요약

| 카테고리 | 파일 수 | 신규/수정 |
|---------|--------|----------|
| Gradle 빌드 (루트 + build-logic) | 8 | 신규 |
| Gradle 빌드 (모듈별) | 3 | 신규 |
| Spring Boot 앱 소스 (api 모듈) | 4 | 신규 |
| Docker | 2 | 신규 |
| .claude 설정 | 2 | 1 수정 + 1 신규 |
| .claude/rules | 8 | 신규 |
| .claude/agents | 4 | 신규 |
| .claude/skills | 3 | 신규 |
| **합계** | **34** | |

---

## 파트별 실행 질문

각 파트를 실행할 때 추가로 확인해야 할 사항:

### Part 1 실행 전 — ✅ 호환성 검증 완료
- ~~Spring Boot 4.0.x + QueryDSL 호환성~~ → ✅ 문제 없음
- ~~Spring Boot 4.0.x + SpringDoc 호환성~~ → ⚠️ `spring-boot-jackson2` 폴백 필요
- ~~MockK 호환성~~ → ✅ SpringMockK 5.x 사용
- Kotlin 버전: Spring Boot 4.0 릴리스 노트에서 요구 버전 확인 후 확정

### Part 2 실행 전 — ✅ 완료
- ~~PostgreSQL 버전~~ → ✅ PostgreSQL 17-alpine 선택
- ~~Redis 필요 여부~~ → 초기 불필요, 향후 추가 예정

### Part 4 실행 전
- SAY-BE-API rules 중 추가로 차용할 것이 있는지 리뷰
