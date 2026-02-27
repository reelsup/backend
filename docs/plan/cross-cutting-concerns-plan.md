# 횡단 관심사 구현 계획서

> 도메인 구현 전 반드시 완료해야 할 공통 인프라 작업
> 작성일: 2026.02.28

---

## 작업 범위

| # | 작업 | 상태 | 의존성 |
|---|------|------|--------|
| **A** | Logging 전략 수립 + 구현 | ✅ 완료 | 없음 |
| **B** | 스키마 마이그레이션 (Flyway) 도입 | ✅ 완료 | 없음 |
| **C** | 공통 인프라 코드 구현 | ✅ 완료 | B (ddl-auto 변경) |
| **D** | 예외 처리 구조 구현 | ✅ 완료 | C (common 모듈) |
| **E** | Health Check (Actuator) | ✅ 완료 | 없음 |
| **F** | Warmup + Graceful Shutdown | ✅ 완료 | E (Actuator 의존성) |
| **G** | Metrics (Micrometer + Prometheus) | ✅ 완료 | E (Actuator 의존성) |

---

## A. Logging 전략

### A-1. 기술 선택

| 항목 | 선택 | 근거 |
|------|------|------|
| JSON 로깅 | Spring Boot 4.0 네이티브 structured logging | 외부 의존성 불필요, `logging.structured.format` 프로퍼티 |
| JSON 포맷 | `logstash` | 범용 JSON, ELK/CloudWatch/Datadog 모두 호환 |
| 설정 방식 | `application-{profile}.yml` | logback-spring.xml 불필요 |
| Kotlin 로거 | `kotlin-logging` 7.x (`io.github.oshai`) | Kotlin 커뮤니티 표준, lazy 평가, 파일 레벨 선언 |
| 요청/응답 로깅 | Servlet Filter (`OncePerRequestFilter`) | Servlet 레벨 가장 빠름, body 캡처 가능 |
| MDC | Filter로 requestId 주입 | traceId는 향후 Micrometer Tracing 연동 시 자동 |

### A-2. 프로파일별 로그 설정

| 프로파일 | 포맷 | com.reelsup 레벨 | root 레벨 |
|----------|------|-----------------|----------|
| `local` | Plain text | DEBUG | INFO |
| `dev` | JSON (logstash) | DEBUG | INFO |
| `staging` | JSON (logstash) | INFO | INFO |
| `prod` | JSON (logstash) | INFO | WARN |

### A-3. 산출물

| # | 파일 | 작업 |
|---|------|------|
| A-1 | `gradle/libs.versions.toml` | `kotlin-logging` 의존성 추가 |
| A-2 | `build-logic/.../reelsup.spring-conventions.gradle.kts` | `kotlin-logging` 의존성 선언 |
| A-3 | `api/src/main/resources/application.yml` | 공통 로깅 설정 추가 |
| A-4 | `api/src/main/resources/application-local.yml` | local 로깅 설정 (plain text, DEBUG) |
| A-5 | `api/src/main/kotlin/.../config/MdcLoggingFilter.kt` | requestId MDC 주입 Filter |
| A-6 | `api/src/main/kotlin/.../config/RequestLoggingFilter.kt` | 요청/응답 로깅 Filter |
| A-7 | `.claude/rules/logging.md` | 로깅 규칙 추가 |

### A-4. 로깅 규칙 (rules/logging.md) 핵심 내용

```kotlin
// 로거 선언 — 파일 레벨, private
private val logger = KotlinLogging.logger {}

// 로그 작성 — lazy 평가 (람다)
logger.info { "User created: ${user.id}" }
logger.debug { "Request payload: $request" }
logger.error(exception) { "Failed to process order: ${order.id}" }

// 구조화된 로그 — SLF4J Fluent API (key-value 자동 JSON 포함)
logger.atInfo()
    .addKeyValue("orderId", orderId)
    .addKeyValue("amount", amount)
    .log("Order created")
```

규칙:
- `LoggerFactory.getLogger()` 사용 금지 → `KotlinLogging.logger {}` 사용
- 문자열 연결(`"msg" + var`) 금지 → 템플릿 리터럴(`"msg: $var"`) 사용
- 민감 정보(비밀번호, 토큰) 로깅 금지
- ERROR: 즉시 대응 필요, WARN: 주의 필요, INFO: 비즈니스 이벤트, DEBUG: 디버깅 상세

---

## B. 스키마 마이그레이션 (Flyway)

### B-1. 기술 선택

| 항목 | 선택 | 근거 |
|------|------|------|
| 도구 | **Flyway** | Spring Boot 생태계 표준, SQL 기반, 학습 비용 낮음 |
| 스크립트 | 순수 SQL | PostgreSQL 단일 DB, 코드 리뷰 용이 |
| 의존성 | `spring-boot-starter-flyway` | Spring Boot 4.0부터 전용 스타터 필수 |
| ddl-auto | `validate` (전 환경) | Flyway가 스키마 관리, Hibernate는 검증만 |

### B-2. ddl-auto 변경

| 환경 | 변경 전 | 변경 후 |
|------|---------|---------|
| local | `update` | `validate` |
| 기본(application.yml) | 미설정 | `validate` |

### B-3. 산출물

| # | 파일 | 작업 |
|---|------|------|
| B-1 | `gradle/libs.versions.toml` | `spring-boot-starter-flyway` 의존성 추가 |
| B-2 | `build-logic/.../reelsup.jpa-conventions.gradle.kts` | Flyway 의존성 선언 |
| B-3 | `api/src/main/resources/application.yml` | Flyway 설정 + `ddl-auto: validate` |
| B-4 | `api/src/main/resources/application-local.yml` | `ddl-auto: update` 제거 |
| B-5 | `api/src/main/resources/db/migration/V1__init_schema.sql` | 초기 스키마 (BaseEntity 컬럼 정의) |

### B-4. Flyway 규칙

- 네이밍: `V{번호}__{설명}.sql` (언더스코어 2개)
- 한 번 실행된 스크립트는 절대 수정 금지 (새 버전 추가)
- 프로덕션 안전 설정:
  ```yaml
  spring.flyway:
    clean-disabled: true        # clean 명령 차단
    validate-on-migrate: true   # 체크섬 검증
    out-of-order: false         # 순서 외 마이그레이션 차단
  ```

---

## C. 공통 인프라 코드

### C-1. common 모듈 패키지 구조

```
common/src/main/kotlin/com/reelsup/common/
├── entity/
│   └── BaseEntity.kt           # id, createdAt, updatedAt, deletedAt
└── exception/
    ├── ErrorCode.kt             # enum (code, title, message, httpStatus)
    └── BusinessException.kt     # ErrorResponseException 상속
```

### C-2. 산출물

| # | 파일 | 작업 |
|---|------|------|
| C-1 | `common/build.gradle.kts` | spring-boot-starter-data-jpa 의존성 추가 (BaseEntity용) |
| C-2 | `common/.../entity/BaseEntity.kt` | MappedSuperclass + AuditingEntityListener |
| C-3 | `common/.../exception/ErrorCode.kt` | 공통 에러 코드 enum |
| C-4 | `common/.../exception/BusinessException.kt` | ErrorResponseException 상속 |

### C-3. BaseEntity 설계

```kotlin
@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0L
        protected set

    @CreatedDate
    @Column(nullable = false, updatable = false)
    var createdAt: LocalDateTime = LocalDateTime.now()
        protected set

    @LastModifiedDate
    @Column(nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now()
        protected set

    @Column
    var deletedAt: LocalDateTime? = null
        protected set

    fun softDelete() {
        deletedAt = LocalDateTime.now()
    }

    val isDeleted: Boolean
        get() = deletedAt != null
}
```

### C-4. ErrorCode 설계

```kotlin
enum class ErrorCode(
    val code: String,
    val title: String,
    val message: String,
    val httpStatus: HttpStatus,
) {
    // Common
    INVALID_INPUT("C001", "Invalid Input", "잘못된 입력입니다", HttpStatus.BAD_REQUEST),
    INTERNAL_ERROR("C002", "Internal Error", "서버 내부 오류", HttpStatus.INTERNAL_SERVER_ERROR),
    RESOURCE_NOT_FOUND("C003", "Resource Not Found", "리소스를 찾을 수 없습니다", HttpStatus.NOT_FOUND),
}
```

### C-5. BusinessException 설계

```kotlin
abstract class BusinessException(
    val errorCode: ErrorCode,
    detail: String = errorCode.message,
) : ErrorResponseException(
    errorCode.httpStatus,
    ProblemDetail.forStatusAndDetail(errorCode.httpStatus, detail).apply {
        title = errorCode.title
        setProperty("code", errorCode.code)
    },
    null,
)
```

---

## D. 예외 처리 구조

### D-1. api 모듈 패키지 구조

```
api/src/main/kotlin/com/reelsup/api/
└── config/
    ├── GlobalExceptionHandler.kt    # ResponseEntityExceptionHandler 상속
    └── JpaAuditingConfig.kt         # @EnableJpaAuditing
```

### D-2. 산출물

| # | 파일 | 작업 |
|---|------|------|
| D-1 | `api/.../config/GlobalExceptionHandler.kt` | RFC 9457 ProblemDetail 예외 처리 |
| D-2 | `api/.../config/JpaAuditingConfig.kt` | @EnableJpaAuditing 설정 |

### D-3. GlobalExceptionHandler 설계

```kotlin
@RestControllerAdvice
class GlobalExceptionHandler : ResponseEntityExceptionHandler() {

    // BusinessException은 ErrorResponseException을 상속하므로
    // Spring이 자동으로 ProblemDetail 응답을 생성함 (별도 핸들러 불필요)

    // 예상치 못한 예외만 처리
    @ExceptionHandler(Exception::class)
    fun handleUnexpected(e: Exception, request: WebRequest): ProblemDetail {
        logger.error("Unexpected error", e)
        return ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "서버 내부 오류가 발생했습니다",
        ).apply {
            title = "Internal Server Error"
            setProperty("code", "C002")
        }
    }
}
```

---

## E. Health Check (Actuator)

### E-1. 기술 선택

| 항목 | 선택 | 근거 |
|------|------|------|
| 도구 | `spring-boot-starter-actuator` | Spring Boot 표준 모니터링/헬스체크 |
| 관리 포트 | 메인 포트와 동일 (8080) | 초기 단계, K8s 배포 시 분리 가능 |
| Health Groups | liveness + readiness | K8s probe 표준, Spring Boot 4.0 기본 활성화 |
| 자동 Indicator | DataSourceHealthIndicator | JPA 클래스패스 존재 시 자동 등록 |
| 상세 정보 | local: `always`, 기본: `never` | 프로덕션 보안, 개발 편의 |

### E-2. Actuator 엔드포인트 노출 전략

| 엔드포인트 | 노출 | 용도 |
|-----------|------|------|
| `/actuator/health` | ✅ | 전체 상태 |
| `/actuator/health/liveness` | ✅ | K8s liveness probe (내부 상태만) |
| `/actuator/health/readiness` | ✅ | K8s readiness probe (외부 의존성 포함) |
| `/actuator/info` | ✅ | 앱 정보 |
| 그 외 | ❌ | 보안상 비노출 |

### E-3. Health Group 설계 원칙

- **Liveness**: 앱 자체가 살아있는지만 확인. 외부 시스템(DB, Redis) 제외
  - 이유: DB 다운 시 모든 인스턴스 재시작 → 연쇄 장애 방지
- **Readiness**: 트래픽 수신 가능 여부. DB 등 외부 의존성 포함
  - 이유: DB 연결 불가 시 트래픽만 차단, 인스턴스는 유지

### E-4. 산출물

| # | 파일 | 작업 |
|---|------|------|
| E-1 | `gradle/libs.versions.toml` | `spring-boot-starter-actuator` 의존성 추가 |
| E-2 | `build-logic/.../reelsup.spring-conventions.gradle.kts` | Actuator 의존성 선언 |
| E-3 | `api/src/main/resources/application.yml` | Actuator 설정 (endpoints, health groups) |
| E-4 | `api/src/main/resources/application-local.yml` | local: show-details=always |

---

## F. Warmup + Graceful Shutdown

### F-1. 기술 선택

| 항목 | 선택 | 근거 |
|------|------|------|
| Warmup 시점 | `ApplicationReadyEvent` | 모든 빈/Runner 실행 후 발생, 가장 안전 |
| Readiness 제어 | `AvailabilityChangeEvent` | Warmup 중 REFUSING_TRAFFIC → 완료 후 ACCEPTING_TRAFFIC |
| Graceful Shutdown | `server.shutdown: graceful` | Spring Boot 네이티브, 진행 중 요청 완료 대기 |
| Shutdown 타임아웃 | 30초 | 커뮤니티 표준 기본값 |

### F-2. Warmup 동작 흐름

```
ApplicationReadyEvent 수신
    ↓
ReadinessState → REFUSING_TRAFFIC (K8s: 트래픽 차단)
    ↓
1. Hibernate 첫 쿼리 실행 (JPA 초기화 비용 흡수)
    ↓
ReadinessState → ACCEPTING_TRAFFIC (K8s: 트래픽 수신)
    ↓
로그: "Warmup completed in {duration}ms"
```

### F-3. 현재 Warmup 범위

현재는 비즈니스 로직이 없으므로 최소한의 인프라만 warmup:
- Hibernate 초기화 (첫 쿼리 페널티 흡수)
- 향후 Redis, 캐시 등 추가 시 warmup 단계 확장

### F-4. 산출물

| # | 파일 | 작업 |
|---|------|------|
| F-1 | `api/src/main/resources/application.yml` | graceful shutdown + lifecycle 설정 |
| F-2 | `api/src/main/kotlin/.../config/WarmupRunner.kt` | ApplicationReadyEvent 리스너, Readiness 제어 |

---

## G. Metrics (Micrometer + Prometheus)

### G-1. 기술 선택

| 항목 | 선택 | 근거 |
|------|------|------|
| 메트릭 수집 | Micrometer (actuator 내장) | Spring Boot 표준, 벤더 중립 |
| 메트릭 노출 | `micrometer-registry-prometheus` | Prometheus 생태계 표준, K8s 호환 |
| Custom 메트릭 | `@Timed` + `TimedAspect` + `MeterRegistry` 주입 | AOP 기반 선언적 + 수동 제어 |
| Common Tags | `MeterFilter.commonTags()` | application, env 자동 태깅 |

### G-2. 자동 수집 메트릭 (Spring Boot 기본 제공)

| 카테고리 | 주요 메트릭 | 용도 |
|----------|-----------|------|
| JVM | `jvm.memory.used`, `jvm.gc.pause`, `jvm.threads.live` | 메모리/GC/스레드 모니터링 |
| HTTP | `http.server.requests` (method, status, uri) | API 성능/에러율 |
| HikariCP | `hikaricp.connections.active`, `.idle`, `.pending` | DB 커넥션 풀 |
| System | `process.cpu.usage`, `system.cpu.usage` | CPU 사용률 |
| Tomcat | `tomcat.threads.busy`, `tomcat.sessions.active` | 웹서버 상태 |

### G-3. HTTP 메트릭 SLO 설정

```yaml
management.metrics.distribution:
  percentiles-histogram:
    http.server.requests: true
  percentiles:
    http.server.requests: 0.5, 0.95, 0.99
  slo:
    http.server.requests: 100ms, 500ms, 1s, 5s
```

### G-4. Custom 비즈니스 메트릭 패턴

```kotlin
// 패턴 1: @Timed 선언적 (TimedAspect 빈 필요)
@Timed("orders.processing", description = "주문 처리 시간")
fun processOrder(request: OrderRequest): Order { ... }

// 패턴 2: MeterRegistry 수동 제어
class OrderService(private val meterRegistry: MeterRegistry) {
    private val counter = Counter.builder("orders.created")
        .tag("type", "standard")
        .register(meterRegistry)
}
```

### G-5. 산출물

| # | 파일 | 작업 |
|---|------|------|
| G-1 | `gradle/libs.versions.toml` | `micrometer-registry-prometheus` 추가 |
| G-2 | `build-logic/.../reelsup.spring-conventions.gradle.kts` | Prometheus registry 의존성 선언 |
| G-3 | `api/src/main/resources/application.yml` | prometheus 엔드포인트 노출 + 메트릭 설정 |
| G-4 | `api/src/main/kotlin/.../config/MetricsConfig.kt` | TimedAspect + commonTags 설정 |

---

## TODO: 전체 Observability 스택 (K8s 연계)

> 도메인 구현 후, K8s 인프라 구축 시 순차적으로 진행

### Phase 1: K8s 기본 배포
- [ ] Dockerfile 최적화 (multi-stage, JRE only)
- [ ] K8s Deployment + Service + Ingress YAML
- [ ] ConfigMap / Secret 매핑
- [ ] Liveness/Readiness/Startup Probe 설정 (management 포트 분리)

### Phase 2: Prometheus + Grafana
- [ ] `kube-prometheus-stack` Helm chart 배포
- [ ] ServiceMonitor CRD 작성 (Spring Boot 앱 자동 scrape)
- [ ] Grafana 대시보드 구성
  - JVM 대시보드 (ID: 4701)
  - Spring Boot 대시보드 (ID: 12900)
  - HikariCP 대시보드
  - Custom 비즈니스 메트릭 대시보드
- [ ] AlertManager 알림 규칙 (5xx 비율, 응답 시간 SLO 위반 등)

### Phase 3: 로그 수집 (Loki)
- [ ] Grafana Loki 배포 (Helm)
- [ ] Promtail / Fluent Bit 로그 수집기
- [ ] JSON structured logging → Loki 라벨 매핑
- [ ] Grafana에서 로그 ↔ 메트릭 연동

### Phase 4: 분산 트레이싱 (Tempo)
- [ ] Grafana Tempo 배포 (Helm)
- [ ] `micrometer-tracing-bridge-otel` + `opentelemetry-exporter-otlp` 의존성
- [ ] application.yml 트레이싱 설정
- [ ] Grafana에서 Traces ↔ Logs ↔ Metrics 통합 뷰

---

## 전체 산출물 요약

| 작업 | 신규 파일 | 수정 파일 |
|------|----------|----------|
| A. Logging | 3개 (Filter 2 + rule 1) | 3개 (toml, conventions, yml) |
| B. Flyway | 1개 (V1 SQL) | 3개 (toml, conventions, yml) |
| C. 공통 인프라 | 3개 (BaseEntity, ErrorCode, BusinessException) | 1개 (common build.gradle.kts) |
| D. 예외 처리 | 2개 (GlobalExceptionHandler, JpaAuditingConfig) | 0개 |
| E. Health Check | 0개 | 4개 (toml, conventions, yml ×2) |
| F. Warmup | 1개 (WarmupRunner) | 1개 (yml) |
| G. Metrics | 1개 (MetricsConfig) | 3개 (toml, conventions, yml) |
| **합계** | **11개** | **9개 (중복 제거)** |

---

## 구현 순서

```
A (Logging) + B (Flyway)     ← 독립적, 병렬 가능     ✅ 완료
         ↓
C (공통 인프라)               ← B의 ddl-auto 변경 후   ✅ 완료
         ↓
D (예외 처리)                 ← C의 common 모듈 코드 후 ✅ 완료
         ↓
빌드 검증                     ← ./gradlew build         ✅ 완료
         ↓
rules/logging.md 추가         ← A 완료 후               ✅ 완료
         ↓
E (Health Check)              ← Actuator 의존성 추가     ✅ 완료
         ↓
F (Warmup + Graceful Shutdown) ← E 완료 후              ✅ 완료
         ↓
빌드 검증                     ← ./gradlew build         ✅ 완료
         ↓
G (Metrics)                   ← E 완료 후
         ↓
빌드 검증                     ← ./gradlew build
```

---

## 검증 기준

- [x] `./gradlew build` 전체 빌드 성공 (2026.02.28)
- [x] `./gradlew ktlintCheck detekt compileKotlin` 통과
- [x] `./gradlew test` 통과 (Docker Compose 실행 상태에서)
- [ ] `./gradlew :api:bootRun` 앱 기동 성공 (Flyway 마이그레이션 실행)
- [ ] JSON 로그 출력 확인 (dev 프로파일)
- [ ] Plain text 로그 출력 확인 (local 프로파일)
- [ ] ProblemDetail 응답 형식 확인 (첫 번째 도메인 구현 시)
- [ ] BaseEntity 상속 동작 확인 (첫 번째 Entity 구현 시)
- [x] `./gradlew build` 전체 빌드 성공 (E+F 추가 후, 2026.02.28)
- [ ] `/actuator/health` 응답 확인
- [ ] `/actuator/health/liveness`, `/actuator/health/readiness` 응답 확인
- [ ] Warmup 로그 출력 확인 (`Warmup completed in {duration}ms`)
- [ ] `/actuator/prometheus` 메트릭 노출 확인
- [ ] `http_server_requests` 히스토그램 확인
- [ ] `hikaricp_connections` 메트릭 확인
