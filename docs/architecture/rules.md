# .claude/rules 아키텍처

> Part 4 구현 완료 (2026.02.27), logging.md 추가 (2026.02.28)
> 2026 Best Practice 검증 후 반영 완료 — 총 11개 규칙

---

## 디렉토리 구조

```
.claude/rules/
├── architecture.md          # 레이어드 아키텍처 + RFC 9457 에러 응답
├── coding-conventions.md    # Kotlin 코딩 컨벤션
├── database.md              # JPA Entity + Kotlin JDSL + Soft Delete
├── error-handling.md        # RFC 9457 ProblemDetail + GlobalExceptionHandler
├── git-workflow.md          # 커밋 메시지 + PR 규칙 (무조건 로드)
├── naming-conventions.md    # 패키지/클래스/함수/변수 네이밍
├── testing.md               # Kotest BehaviorSpec + MockK
├── transaction-patterns.md  # @Transactional 사용 패턴
├── logging.md               # kotlin-logging + 로그 레벨 + 민감정보 금지
├── claude-config.md         # .claude 파일 편집 규칙 (기존)
└── gradle-config.md         # Gradle 빌드 파일 규칙 (기존)
```

---

## paths 스코핑 전략

| 규칙 | paths | 로드 조건 |
|------|-------|----------|
| architecture | `src/**/*.kt`, `**/src/main/**/*.kt` | 앱 소스 코드 편집 시 |
| coding-conventions | `**/*.kt`, `**/*.kts` | 모든 Kotlin 파일 편집 시 |
| database | `**/entity/**`, `**/repository/**` | Entity/Repository 편집 시 |
| error-handling | `src/**/*.kt`, `**/src/main/**/*.kt` | 앱 소스 코드 편집 시 |
| git-workflow | (없음) | **무조건 로드** |
| naming-conventions | `**/*.kt` | 모든 Kotlin 파일 편집 시 |
| testing | `**/test/**/*.kt` | 테스트 코드 편집 시 |
| transaction-patterns | `**/service/**`, `**/facade/**` | Service/Facade 편집 시 |
| logging | `**/*.kt` | 모든 Kotlin 파일 편집 시 |
| claude-config | `CLAUDE.md`, `.claude/**/*` | .claude 관련 파일 편집 시 |
| gradle-config | `build.gradle.kts`, `gradle/**/*`, `build-logic/**/*` | Gradle 파일 편집 시 |

### 설계 원칙

- **필요한 규칙만 로드**: paths 스코핑으로 컨텍스트 윈도우 절약
- **git-workflow만 무조건 로드**: 커밋은 모든 작업에 공통
- **겹치는 스코프 허용**: 같은 파일에 여러 규칙이 동시 적용 가능 (e.g. Service 파일 → architecture + coding-conventions + naming + transaction)

---

## 2026 Best Practice 검증 결과

### 반영된 변경사항 (6건)

| # | rule 파일 | 변경 전 | 변경 후 | 근거 |
|---|-----------|--------|---------|------|
| 1 | architecture, error-handling | Envelope `{success, data, error}` | **RFC 9457 ProblemDetail** | Spring Framework 7 네이티브 지원, 산업 표준 |
| 2 | database | `@SQLRestriction` only | **`@SoftDelete` (Hibernate 6.4+)** 추가 | 단순 soft delete에 더 간결한 API |
| 3 | database | QueryDSL (`com.querydsl`) | **Kotlin JDSL** 권장 | 원본 QueryDSL 유지보수 중단, metamodel 생성 불필요 |
| 4 | coding-conventions | sealed class/interface 동등 | **`sealed interface` 기본** | 다중 구현 가능, 커뮤니티 컨센서스 |
| 5 | testing | 스펙별 SpringExtension 등록 | **ProjectConfig 전역 등록** 권장 추가 | 반복 제거, Kotest 6.x 권장 패턴 |
| 6 | database | Entity `var`/`val` 혼용 | **`var` 사용 필수** | JEP 500, IntelliJ 2026.1 경고 |

### 유지 확인된 항목 (변경 불필요)

| 항목 | 결과 |
|------|------|
| `!!` 금지, `val` 우선 | 여전히 Kotlin 공식 권장 |
| data class → DTO 활용 | 여전히 best practice |
| Facade 패턴 (Service 간 직접 호출 금지) | 여전히 유효 |
| Layered Architecture | 초기 프로젝트에 적합 |
| BaseEntity + AuditingEntityListener | 여전히 표준 |
| `fetch = LAZY` 기본 | 여전히 권장 |
| `@Transactional` readOnly 패턴 | 여전히 권장 |
| Conventional Commits v1.0.0 | 변경 없음 |
| Kotest BehaviorSpec + MockK | Kotlin de facto 표준 |
| SpringMockK 5.0.1 | Spring Boot 4 호환 |

### 향후 조치 필요 사항

| 항목 | 현 상태 | 필요 조치 | 시점 |
|------|---------|----------|------|
| QueryDSL → Kotlin JDSL | 빌드에 QueryDSL 존재 | jpa-conventions 빌드 의존성 변경 | 첫 번째 도메인 구현 시 |
| KAPT → KSP | KAPT 사용 중 | KSP 마이그레이션 (K2 컴파일러 성능) | JDSL 마이그레이션과 동시 |
| Envelope 제거 | 아직 API 미구현 | 처음부터 RFC 9457로 시작 | 첫 번째 API 구현 시 |

---

## 규칙별 핵심 내용 요약

### architecture.md
- Layered: Controller → Facade → Service → Repository
- **Service 간 직접 호출 금지** → Facade 경유 필수
- **RFC 9457 ProblemDetail** 에러 응답 (Envelope 패턴 대체)
- 성공 응답은 도메인 객체 직접 반환 + HTTP 상태 코드

### coding-conventions.md
- `val` 우선, `!!` 사용 금지
- data class 활용 (DTO, VO)
- **`sealed interface` 기본** (공통 생성자 필요 시만 sealed class)
- scope 함수 중첩 최대 2단계

### database.md
- BaseEntity: id, createdAt, updatedAt, deletedAt
- Soft Delete: `@SoftDelete` (단순) / `@SQLRestriction` (deletedAt 필요)
- **Entity 필드 `var` 필수** (JEP 500)
- **Kotlin JDSL** 권장 (QueryDSL 대체)

### error-handling.md
- **RFC 9457 ProblemDetail** 표준 응답
- `BusinessException` → `ErrorResponseException` 상속
- `GlobalExceptionHandler` → `ResponseEntityExceptionHandler` 상속

### git-workflow.md
- `<type>(<scope>): <subject>` 형식, 한글
- 커밋 전 3문단 요약 필수

### naming-conventions.md
- 패키지: `com.reelsup.{module}.{domain}`
- Entity: 도메인명 그대로 (접미사 없음)
- DTO: `{Action}{Domain}Request`, `{Domain}Response`

### testing.md
- Kotest 6.x BehaviorSpec + 한글 서술
- **ProjectConfig 전역 SpringExtension 등록** 권장
- Kotest 내장 matcher 사용 (JUnit assertEquals 금지)

### transaction-patterns.md
- 클래스 레벨: `@Transactional(readOnly = true)`
- 쓰기 메서드: `@Transactional` 오버라이드
- 트랜잭션 내 외부 API 호출 금지

### logging.md
- `kotlin-logging` 파일 레벨 선언 (`KotlinLogging.logger {}`)
- lazy 평가 람다 사용, 문자열 연결 금지
- 민감 정보(비밀번호, 토큰, 개인정보) 로깅 금지
- 프로파일별: local=Plain text DEBUG, dev+prod=JSON logstash

---

## 기존 rules (Part 1에서 생성)

| 파일 | 역할 |
|------|------|
| claude-config.md | .claude 파일 편집 시 Best Practice 문서 참조 강제 |
| gradle-config.md | Gradle 빌드 파일 편집 시 Best Practice 문서 참조 강제 |

---

## 검증 결과

- [x] 9개 신규 규칙 파일 생성 (+ 기존 2개 유지 = 총 11개)
- [x] 모든 파일에 paths frontmatter 설정 (git-workflow 제외 — 무조건 로드)
- [x] 계획서(claude-setup-plan.md) Section 4의 모든 항목 반영
- [x] **2026 Best Practice 검증 완료** — 6건 수정, 14건 유지 확인
- [x] logging.md 추가 (2026.02.28) — kotlin-logging, 로그 레벨, 민감정보 금지
