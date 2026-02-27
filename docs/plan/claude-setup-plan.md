# ReelsUp Backend - .claude 세팅 계획서

> **상태**: 초안 (문답을 통해 디벨롭 예정)
> **기술 스택**: Kotlin + Spring Boot + JPA
> **배포**: 초기 단일 → K8s 컨테이너 관리
> **인프라**: Terraform (클라우드 프로바이더 미정) + K8s 매니페스트
> **환경**: dev / prod
> **참조**: SAY-BE-API `.claude` 구조

---

## 1. 프로젝트 구조 (멀티모듈 확장 가능)

### 전체 레포 구조 (모노레포: 앱 + 인프라)

```
reelsup-backend/
├── CLAUDE.md                    # 프로젝트 전체 규칙 (60-100줄)
├── .claude/
│   ├── settings.json            # hooks, permissions
│   ├── agents/                  # 서브에이전트
│   ├── rules/                   # 코딩 규칙 (자동 로드)
│   └── skills/                  # 워크플로우
│
├── ── Gradle 빌드 ─────────────
├── build.gradle.kts             # 루트 빌드 (공통 설정)
├── settings.gradle.kts          # 모듈 정의 + Version Catalog
├── gradle/
│   └── libs.versions.toml       # 중앙 버전 관리
├── build-logic/                 # Convention Plugins (멀티모듈 시)
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   └── src/main/kotlin/
│       ├── reelsup.kotlin-conventions.gradle.kts
│       └── reelsup.spring-conventions.gradle.kts
│
├── ── 앱 코드 ──────────────────
├── src/                         # 초기: 싱글 모듈
│   ├── main/kotlin/com/reelsup/
│   └── test/kotlin/com/reelsup/
│
├── ── 인프라 ──────────────────
├── infra/
│   ├── CLAUDE.md                # Terraform/K8s 전용 규칙
│   ├── terraform/
│   │   ├── modules/             # 재사용 Terraform 모듈
│   │   │   ├── networking/
│   │   │   ├── database/
│   │   │   ├── compute/
│   │   │   └── storage/
│   │   └── environments/        # 환경별 구성
│   │       ├── dev/
│   │       │   ├── main.tf
│   │       │   ├── variables.tf
│   │       │   ├── outputs.tf
│   │       │   ├── terraform.tfvars
│   │       │   └── backend.tf
│   │       └── prod/
│   │           └── (동일 구조)
│   └── k8s/                     # K8s 매니페스트 / Helm chart
│       ├── base/                # 공통 리소스
│       │   ├── namespace.yaml
│       │   └── configmap.yaml
│       └── overlays/            # 환경별 오버레이 (Kustomize)
│           ├── dev/
│           └── prod/
│
├── ── 기타 ──────────────────
├── docker/
│   ├── Dockerfile               # 멀티스테이지 빌드
│   └── docker-compose.yml       # 로컬 개발용 (DB 등)
├── scripts/
└── docs/
```

### 멀티모듈 확장 시 (역할 기반 분리)

> **분리 기준: 역할(배포 단위)** — K8s에서 각 모듈이 독립 Pod로 배포됨
> - `api`: 웹 서버 (Deployment + Service)
> - `batch`: 배치 잡 (CronJob)
> - `common`: 공유 라이브러리 (배포 단위 아님, 빌드 의존성만)

```
reelsup-backend/
├── build.gradle.kts             # 루트 (공통 플러그인 apply false)
├── settings.gradle.kts          # include("api", "batch", "common")
├── build-logic/                 # Convention Plugins
│   └── src/main/kotlin/
│       ├── reelsup.kotlin-conventions.gradle.kts
│       ├── reelsup.spring-conventions.gradle.kts
│       └── reelsup.jpa-conventions.gradle.kts
│
├── api/                         # REST API 서버 (→ K8s Deployment)
│   ├── build.gradle.kts         # plugins { id("reelsup.spring-conventions") }
│   ├── CLAUDE.md                # API 모듈 규칙
│   ├── Dockerfile               # 모듈별 컨테이너 이미지
│   └── src/
│       ├── main/kotlin/com/reelsup/api/
│       └── test/
│
├── batch/                       # 배치 처리 (→ K8s CronJob)
│   ├── build.gradle.kts
│   ├── CLAUDE.md
│   ├── Dockerfile
│   └── src/
│       ├── main/kotlin/com/reelsup/batch/
│       └── test/
│
├── common/                      # 공유 도메인/유틸 (배포 안 됨)
│   ├── build.gradle.kts         # plugins { id("reelsup.kotlin-conventions") }
│   ├── CLAUDE.md
│   └── src/
│       ├── main/kotlin/com/reelsup/common/
│       │   ├── domain/          # 공유 Entity, VO
│       │   ├── exception/       # 공통 예외
│       │   └── util/            # 유틸리티
│       └── test/
│
├── infra/                       # Terraform + K8s (변경 없음)
└── ...
```

> **[확정]**
> - ~~Q1~~: 역할 기반 분리 (api / batch / common) — K8s 배포 단위와 일치
> - ~~Q2~~: 초기 싱글 모듈(`src/`)로 시작 → 필요 시 멀티모듈 분리

---

## 1.1 인프라 구조 (Terraform + K8s)

### 설계 원칙

- **환경 분리**: `infra/terraform/environments/{dev,prod}` — 환경별 독립 tfstate
- **모듈 재사용**: `infra/terraform/modules/` — 공통 리소스를 모듈로 추출
- **프로바이더 미정**: 클라우드 선택 후 모듈 내부만 구현하면 됨
- **tfstate**: 나중에 remote backend(S3/GCS 등)로 전환 가능하도록 `backend.tf` 분리
- **K8s**: `infra/k8s/` — Kustomize base/overlays 구조로 환경별 매니페스트 관리

### K8s 배포 전략

| 앱 모듈 | K8s 리소스 | 설명 |
|---------|-----------|------|
| `api` | Deployment + Service + Ingress | REST API 서버, HPA 적용 |
| `batch` | CronJob / Job | 배치 처리, 스케줄 기반 |
| `common` | — | 빌드 의존성만, 배포 대상 아님 |

### .claude/rules에 추가할 인프라 규칙

- `infra/` 하위 파일 수정 시 적용되는 별도 규칙 (paths 스코핑)
- `terraform fmt` 자동 실행 (hooks)
- `terraform validate` 검증
- 리소스 네이밍: `{project}-{env}-{resource}` (예: `reelsup-dev-rds`)
- K8s 매니페스트: Kustomize 구조 준수
- 민감 정보: `terraform.tfvars`는 `.gitignore`에 추가, 시크릿은 별도 관리

### .claude/settings.json hooks 추가

```json
{
  "matcher": "Write|Edit",
  "path": "infra/terraform/**/*.tf",
  "command": "cd infra/terraform && terraform fmt -recursive 2>/dev/null || true"
}
```

### .claude/settings.json permissions 추가

```json
"Bash(terraform *)",
"Bash(cd infra && terraform *)",
"Bash(kubectl *)",
"Bash(kustomize *)"
```

> **[확정]**
> - ~~Q17~~: **Kustomize** (base/overlays 구조)
>
> **[나중에 결정]**
> - Q15: CI/CD에서 Terraform 자동 apply? vs 수동 apply만?
> - Q16: 시크릿 관리 — 클라우드 프로바이더 선택 후 결정

---

## 2. .claude/settings.json

### hooks (PostToolUse)

Write/Edit 후 자동 실행:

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
  }
}
```

### permissions

```json
{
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

> **[확정]**
> - ~~Q3~~: **ktlint + detekt 둘 다** — ktlint(포맷팅) + detekt(정적 분석)
> - ~~Q4~~: **Docker Compose 사용** — 로컬 PostgreSQL, Redis 등 인프라 관리

---

## 3. .claude/agents/ (서브에이전트)

SAY-BE-API에서 차용하되 Kotlin/Spring Boot 맥락으로 변환.

### 3.1 feature-impl.md (기능 구현 에이전트)

- TDD 사이클: RED → GREEN → REFACTOR
- 구현 순서: Entity → Repository → Service → Controller
- 테스트 프레임워크: Kotest + MockK
- 린팅: ktlintCheck → compileKotlin

### 3.2 senior-reviewer.md (시니어 리뷰 에이전트)

- SAY에서 거의 그대로 차용 가능
- 체크리스트: 트랜잭션 경계, N+1, 동시성, 보안, 엣지케이스
- Spring 특화 추가: `@Transactional` 전파, Bean 스코프, 순환 의존성

### 3.3 test-runner.md (테스트 실행 에이전트)

- 실행 순서: `ktlintCheck` → `detekt` → `compileKotlin` → `test`
- 모듈별 테스트: `./gradlew :module:test`
- 5분 타임아웃

### 3.4 impl-reviewer.md (구현 검증 에이전트)

- 구현 후 자동 검증: rules 준수, 테스트 커버리지, 패턴 일관성
- Facade 패턴 준수 여부 검증 (Service 간 직접 호출 금지)
- 네이밍/구조 컨벤션 일치 여부 확인
- senior-reviewer와 역할 분리: impl-reviewer는 **규칙 준수**, senior-reviewer는 **설계/품질**

> **[확정]**
> - ~~Q5~~: **impl-reviewer 필요** — rules 준수 자동 검증용

---

## 4. .claude/rules/ (코딩 규칙)

### 4.1 architecture.md
- Layered Architecture: Controller → Facade → Service → Repository
- Controller: 요청 검증 + 응답 변환만
- Facade: 복합 비즈니스 로직 조합 (Service 간 호출은 Facade를 통해서만)
- Service: 단일 도메인 비즈니스 로직 (Service → Service 직접 호출 금지)
- Repository: Spring Data JPA + QueryDSL

### 4.2 coding-conventions.md
- Kotlin 공식 컨벤션 (ktlint 기준)
- data class 활용 (DTO, VO)
- nullable 최소화, `!!` 사용 금지
- 확장 함수 활용 범위

### 4.3 database.md
- JPA Entity 규칙 (BaseEntity, soft delete 적용)
- Soft Delete: `deletedAt` 필드 + `@SQLRestriction` 자동 필터링
- QueryDSL 사용 패턴
- DB: PostgreSQL (로컬: Docker Compose)
- DB 마이그레이션: 나중에 Flyway 도입 (초기에는 JPA ddl-auto)

### 4.4 error-handling.md
- 도메인별 예외 클래스: `{Domain}{Condition}Exception`
- GlobalExceptionHandler (`@RestControllerAdvice`)
- ErrorCode enum 패턴
- API 에러 응답 형식 통일

### 4.5 git-workflow.md
- 커밋: `<type>(<scope>): <subject>` (한글, 50자 이내)
- 커밋/푸시 전 3문단 요약 필수
- PR 규칙

### 4.6 naming-conventions.md
- 패키지: lowercase (`com.reelsup.api.user`)
- 클래스: PascalCase
- 함수/변수: camelCase
- 상수: UPPER_SNAKE_CASE
- Entity vs DTO vs Response 네이밍

### 4.7 testing.md
- Kotest (BehaviorSpec) + MockK
- Given-When-Then 구조: `given {} / when {} / then {}`
- 테스트 클래스 네이밍: `{Class}Test : BehaviorSpec({})`
- 한글 서술: `given("유효한 사용자") { when("로그인하면") { then("토큰을 반환한다") } }`
- Assertion: Kotest 내장 matcher (`shouldBe`, `shouldNotBeNull()` 등)

### 4.8 transaction-patterns.md
- `@Transactional` 사용 규칙
- readOnly 분리
- 트랜잭션 내 외부 API 호출 금지
- 전파 레벨 가이드

> **[확정]**
> - ~~Q6~~: **Facade 패턴 강제** — Service 간 직접 호출 금지, Facade를 통해서만
> - ~~Q7~~: **Kotest BehaviorSpec 한글 서술** — `given("유효한 사용자") { when("로그인") { then("토큰 반환") } }`
> - ~~Q8~~: **soft delete 사용** — `deletedAt` 필드 + `@SQLRestriction`
> - ~~Q9~~: **Envelope 패턴** — `{ success, data, error }` 통일

---

## 5. .claude/skills/ (워크플로우)

### 5.1 implement (구현 오케스트레이터)

SAY의 `/implement` 스킬을 차용:
1. 컨텍스트 파악 (기획서 + 코드 스캔)
2. 태스크 분해 + 테스트 시나리오 추출
3. **Sync Point ①** — 사용자 승인
4. feature-impl 에이전트로 병렬 구현
5. 리뷰 (senior-reviewer)
6. **Sync Point ②** — 최종 확인

### 5.2 code-review

- rules 기반 컨벤션 검증
- ktlint + detekt + compileKotlin + test 자동 실행
- 리포트 생성

### 5.3 gradle-review (이미 생성됨)

- Gradle Best Practice Do/Don't 검증
- `@docs/insight/gradle-best-practice.md` 참조

### 5.4 api-docs

- SpringDoc/Swagger 어노테이션 검증
- API 엔드포인트별 문서화 완성도 확인
- `/api-docs` 접근 가능 여부 검증

> **[확정]**
> - ~~Q10~~: **API 문서화 스킬 처음부터 포함** — SpringDoc + 어노테이션 규칙
> - ~~Q11~~: **DB 마이그레이션 스킬 나중에 추가** — Flyway 도입 시점에

---

## 6. CLAUDE.md (프로젝트 루트)

```markdown
# ReelsUp Backend

## 기술 스택
- Kotlin + Spring Boot 4.0.x (Spring Framework 7)
- JPA + QueryDSL
- PostgreSQL (로컬: Docker Compose)
- Gradle (Kotlin DSL) + Version Catalog
- JDK 21 (Gradle Toolchain)
- Kotest + MockK (Kotlin 네이티브 테스트)
- ktlint + detekt

## 프로젝트 구조
- 초기: 싱글 모듈 (`src/`)
- 확장: 역할 기반 멀티모듈 (`api/`, `batch/`, `common/`)
- 인프라: `infra/terraform/` + `infra/k8s/` (Kustomize)
- 배포: K8s 컨테이너

## 필수 강제 규칙
1. 코드 수정 후: `./gradlew ktlintCheck detekt compileKotlin`
2. 테스트 포함 검증: `./gradlew test`
3. 커밋 전 3문단 요약 필수
4. Service 간 직접 호출 금지 — Facade 패턴 사용

## 로컬 개발
- DB 실행: `docker compose up -d`
- 빌드: `./gradlew build`
- 테스트: `./gradlew test`

## 문제 해결
- 빌드 에러: `./gradlew clean build --stacktrace`
- 테스트 실패: 개별 실행 `./gradlew test --tests "패키지.클래스"`
- DB 관련: `docker compose logs postgres`
```

> **[확정]**
> - ~~Q12~~: **PostgreSQL** (로컬: Docker Compose)
> - ~~Q13~~: **Spring Boot 4.0.x** (Spring Framework 7, Jackson 3)
> - ~~Q14~~: **JDK 21** (LTS, Gradle Toolchain 관리)

---

## 7. 질문 목록

### 확정됨 ✅ (15/17)

| # | 질문 | 결정 |
|---|------|------|
| Q1 | 멀티모듈 분리 기준 | **역할 기반** (api / batch / common) |
| Q2 | 초기 전략 | **싱글 모듈 → 필요 시 분리** |
| Q3 | 린터 | **ktlint + detekt 둘 다** |
| Q4 | Docker Compose | **사용** (로컬 PostgreSQL 등) |
| Q5 | impl-reviewer 에이전트 | **필요** (rules 준수 자동 검증) |
| Q6 | Service 간 호출 | **Facade 패턴 강제** (직접 호출 금지) |
| Q7 | 테스트 네이밍 | **Kotest BehaviorSpec 한글 서술** |
| Q8 | soft delete | **사용** (deletedAt + @SQLRestriction) |
| Q9 | API 응답 형식 | **Envelope 패턴** ({ success, data, error }) |
| Q10 | API 문서화 스킬 | **처음부터 포함** (SpringDoc) |
| Q11 | DB 마이그레이션 스킬 | **나중에 추가** (Flyway 도입 시) |
| Q12 | DB | **PostgreSQL** (로컬: Docker Compose) |
| Q13 | Spring Boot 버전 | **4.0.x** |
| Q14 | JDK 버전 | **21** (LTS) |
| Q17 | K8s 매니페스트 | **Kustomize** (base/overlays) |

### 나중에 결정 🔜 (2/17)

| # | 질문 | 비고 |
|---|------|------|
| Q15 | CI/CD Terraform apply 방식 | CI/CD 구성 시 결정 |
| Q16 | 시크릿 관리 방식 | 클라우드 프로바이더 선택 후 결정 |
