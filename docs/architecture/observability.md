# Observability 아키텍처

> 횡단 관심사 E/F/G + A 구현 완료 (2026.02.28)
> Logging, Health Check, Warmup, Metrics의 전체 흐름

---

## 전체 구조

```
                        ┌─────────────────────────────────────────────────┐
                        │              reelsup-api (Spring Boot 4.0)      │
                        │                                                 │
  HTTP Request ───────► │  ┌─ MdcLoggingFilter (requestId 주입)           │
                        │  │     ↓                                        │
                        │  ├─ RequestLoggingFilter (요청/응답 로깅)        │
                        │  │     ↓                                        │
                        │  ├─ Spring MVC (Controller → Facade → Service)  │
                        │  │     ↓                                        │
                        │  └─ GlobalExceptionHandler (ProblemDetail)      │
                        │                                                 │
  GET /actuator/health  │  → Health Endpoint ──► liveness (내부)          │
                        │                    └─► readiness (내부 + DB)     │
                        │                                                 │
  GET /actuator/        │  → Prometheus Endpoint                          │
      prometheus        │      JVM, HTTP, HikariCP, System 메트릭         │
                        │                                                 │
                        │  ┌─ ApplicationWarmupListener (기동 시 1회)      │
                        │  │   ReadinessState 제어 + Hibernate 초기화      │
                        │  │                                              │
                        │  └─ Graceful Shutdown (종료 시 30s 대기)         │
                        └─────────────────────────────────────────────────┘
```

---

## 1. 요청 처리 흐름 (Request Lifecycle)

HTTP 요청이 들어오면 아래 순서로 처리됩니다:

```
클라이언트
  │
  ▼
┌──────────────────────────────────────────────────────────────────┐
│ MdcLoggingFilter (@Order HIGHEST_PRECEDENCE)                     │
│                                                                  │
│  X-Request-ID 헤더 확인 (없으면 UUID 생성)                        │
│  → MDC.put("requestId", ...)                                     │
│  → 응답 헤더에 X-Request-ID 설정                                  │
│  → 이후 모든 로그에 requestId 자동 포함                            │
└──────┬───────────────────────────────────────────────────────────┘
       ▼
┌──────────────────────────────────────────────────────────────────┐
│ RequestLoggingFilter (@Order HIGHEST_PRECEDENCE + 1)             │
│                                                                  │
│  요청 시작: "GET /api/users"                                      │
│  요청 완료: "GET /api/users 200 45ms"                             │
│                                                                  │
│  제외 경로: /actuator/**, /swagger/**, /v3/api-docs/**            │
└──────┬───────────────────────────────────────────────────────────┘
       ▼
┌──────────────────────────────────────────────────────────────────┐
│ Spring MVC DispatcherServlet                                     │
│                                                                  │
│  Controller → Facade → Service → Repository                      │
│                                                                  │
│  Micrometer가 http.server.requests 메트릭 자동 수집               │
│  (method, status, uri, exception 태그)                           │
└──────┬───────────────────────────────────────────────────────────┘
       ▼
  정상 응답 or 예외 발생
       │
       ├─ BusinessException (ErrorResponseException 상속)
       │    → ResponseEntityExceptionHandler가 자동 처리
       │    → RFC 9457 ProblemDetail 응답
       │
       └─ 예상치 못한 Exception
            → GlobalExceptionHandler.handleUnexpected()
            → 500 ProblemDetail + 로그 ERROR
```

---

## 2. 로깅 (Logging)

### 의존성 흐름

```
kotlin-logging 7.x (KotlinLogging.logger {})
       ↓
  SLF4J API
       ↓
  Logback (Spring Boot 기본)
       ↓
  출력 포맷
    └─ 현재: Plain text (모든 프로파일)
       → 향후: dev/staging/prod에서 JSON structured logging 설정 예정
```

### 현재 설정 (application.yml)

| 프로파일 | 포맷 | com.reelsup | root |
|----------|------|-------------|------|
| `local` | Plain text | DEBUG | INFO |
| 기본 (prod) | Plain text | INFO | INFO |

> **TODO**: dev/staging/prod 프로파일에서 Spring Boot 4.0 `logging.structured.*` 설정 추가 예정
> JSON logstash 포맷으로 전환하면 Promtail/Fluent Bit 연동 시 기계 파싱 가능

### MDC (Mapped Diagnostic Context)

```
모든 로그 출력에 자동 포함되는 컨텍스트:

  requestId: "550e8400-e29b-41d4-a716-446655440000"  ← MdcLoggingFilter가 주입

Plain text 로그 예시 (local 프로파일, 현재):
  2026-02-28 01:00:00.000  INFO [requestId=550e8400...] --- RequestLoggingFilter : GET /api/users 200 45ms

JSON 로그 예시 (향후 structured logging 설정 후):
  {
    "@timestamp": "2026-02-28T01:00:00.000+09:00",
    "level": "INFO",
    "logger_name": "com.reelsup.api.config.RequestLoggingFilter",
    "message": "GET /api/users 200 45ms",
    "requestId": "550e8400-e29b-41d4-a716-446655440000"
  }
```

---

## 3. 예외 처리 (Error Handling)

### 예외 클래스 계층

```
Exception
  └─ ErrorResponseException (Spring Framework)
       └─ BusinessException (abstract, common 모듈)
            ├─ UserNotFoundException       ← 도메인별 정의 (향후)
            ├─ DuplicateEmailException     ← 도메인별 정의 (향후)
            └─ ...
```

### 응답 형식 (RFC 9457 ProblemDetail)

```json
{
  "type": "about:blank",
  "title": "Resource Not Found",
  "status": 404,
  "detail": "사용자를 찾을 수 없습니다",
  "instance": "/api/users/999",
  "code": "C003"
}
```

### 처리 전략

| 예외 유형 | 처리 주체 | 동작 |
|-----------|-----------|------|
| `BusinessException` | `ResponseEntityExceptionHandler` (자동) | ProblemDetail 응답, 별도 핸들러 불필요 |
| Spring MVC 예외 | `ResponseEntityExceptionHandler` (자동) | 400/405/415 등 표준 에러 |
| 기타 `Exception` | `GlobalExceptionHandler.handleUnexpected()` | 500 + ERROR 로그 |

---

## 4. Health Check

### 엔드포인트

```
/actuator/health            ← 전체 상태 (UP/DOWN)
/actuator/health/liveness   ← K8s liveness probe
/actuator/health/readiness  ← K8s readiness probe
/actuator/info              ← 앱 정보
```

### Health Group 설계

```
┌─ liveness ──────────────────────────────┐
│                                          │
│  livenessState (앱 자체 생존 여부)        │
│                                          │
│  ※ DB, Redis 등 외부 시스템 제외          │
│  → DB 장애 시 Pod 재시작 방지 (연쇄 장애) │
└──────────────────────────────────────────┘

┌─ readiness ─────────────────────────────┐
│                                          │
│  readinessState (트래픽 수신 가능 여부)   │
│  db (DataSourceHealthIndicator, 자동)    │
│                                          │
│  ※ DB 연결 불가 → 트래픽만 차단           │
│  → Pod는 유지, 복구 시 자동 트래픽 재개    │
└──────────────────────────────────────────┘
```

### 프로파일별 상세도

| 프로파일 | show-details | show-components |
|----------|-------------|-----------------|
| `local` | `always` | `always` |
| 기본 (prod) | `never` | `never` |

---

## 5. 애플리케이션 기동 흐름 (Startup + Warmup)

```
Spring Context 초기화
       ↓
CommandLineRunner / ApplicationRunner 실행
       ↓
ApplicationStartedEvent
       ↓
ReadinessState → ACCEPTING_TRAFFIC (Spring 기본)
       ↓
ApplicationReadyEvent ← ApplicationWarmupListener 수신
       │
       ├─ ReadinessState → REFUSING_TRAFFIC (트래픽 차단)
       │
       ├─ Hibernate warmup (SELECT 1)
       │     → 첫 쿼리 JPA 초기화 비용 흡수
       │     → 향후: Redis ping, 캐시 프리로드 등 추가
       │
       ├─ 로그: "Warmup completed in {duration}ms"
       │
       └─ ReadinessState → ACCEPTING_TRAFFIC (트래픽 수신)
              │
              ▼
       서버 정상 운영 (K8s readiness probe 통과)
```

---

## 6. 애플리케이션 종료 흐름 (Graceful Shutdown)

```
SIGTERM 수신 (K8s Pod 종료, 수동 중지)
       ↓
server.shutdown: graceful
       ↓
┌──────────────────────────────────────────┐
│  1. 새 요청 거부 (503 반환)               │
│  2. 진행 중인 요청 완료 대기               │
│     └─ 최대 30초 (timeout-per-shutdown)   │
│  3. Bean 정리 (DB 커넥션 풀 해제 등)      │
└──────────────────────────────────────────┘
       ↓
  프로세스 종료
```

---

## 7. Metrics (Micrometer + Prometheus)

### 의존성 흐름

```
@Timed 어노테이션 / MeterRegistry 수동 등록
       ↓
  Micrometer Core (벤더 중립 추상화)
       ↓
  micrometer-registry-prometheus (변환)
       ↓
  /actuator/prometheus (Prometheus 텍스트 포맷 노출)
       ↓
  Prometheus 서버가 scrape (향후 K8s)
       ↓
  Grafana 대시보드 (향후 K8s)
```

### 자동 수집 메트릭

| 카테고리 | 주요 메트릭 | 용도 |
|----------|-----------|------|
| **JVM** | `jvm_memory_used_bytes`, `jvm_gc_pause_seconds`, `jvm_threads_live_threads` | 메모리/GC/스레드 |
| **HTTP** | `http_server_requests_seconds` (method, status, uri) | API 성능, 에러율 |
| **HikariCP** | `hikaricp_connections_active`, `_idle`, `_pending` | DB 커넥션 풀 포화도 |
| **System** | `process_cpu_usage`, `system_cpu_usage` | CPU 사용률 |

### HTTP 메트릭 SLO 설정

```yaml
management.metrics.distribution:
  percentiles-histogram:
    http.server.requests: true       # Prometheus histogram 버킷 활성화
  percentiles:
    http.server.requests: 0.5,0.95,0.99   # p50, p95, p99
  slo:
    http.server.requests: 100ms,500ms,1s,5s  # SLO 버킷
```

### Common Tags

모든 메트릭에 자동 태깅:

```yaml
management.metrics.tags:
  application: reelsup-api    # ${spring.application.name}
```

### Custom 메트릭 작성법

```kotlin
// 방법 1: @Timed 선언적 (TimedAspect 빈 등록 완료)
@Timed("orders.processing", description = "주문 처리 시간")
fun processOrder(request: OrderRequest): Order { ... }

// 방법 2: MeterRegistry 수동 제어
class OrderService(private val meterRegistry: MeterRegistry) {
    private val counter = Counter.builder("orders.created")
        .tag("type", "standard")
        .register(meterRegistry)

    fun create() {
        counter.increment()
    }
}
```

---

## 파일 맵

```
api/src/main/
├── kotlin/com/reelsup/api/
│   ├── config/
│   │   ├── JpaAuditingConfig.kt       # @EnableJpaAuditing
│   │   └── MetricsConfig.kt           # TimedAspect 빈 등록
│   ├── filter/
│   │   ├── MdcLoggingFilter.kt        # requestId MDC 주입 (HIGHEST_PRECEDENCE)
│   │   └── RequestLoggingFilter.kt    # 요청/응답 로깅 (HIGHEST_PRECEDENCE + 1)
│   ├── exception/
│   │   └── GlobalExceptionHandler.kt  # 예상치 못한 예외 → 500 ProblemDetail
│   └── bootstrap/
│       └── ApplicationWarmupListener.kt  # ApplicationReadyEvent + Readiness 제어
│
├── resources/
│   ├── application.yml            # 공통 설정 (actuator, metrics, graceful shutdown)
│   ├── application-local.yml      # local (health show-details: always, DEBUG)
│   └── application-test.yml       # test (Flyway 비활성, ddl-auto: create-drop)

common/src/main/kotlin/com/reelsup/common/
├── entity/
│   └── BaseEntity.kt              # id, createdAt, updatedAt, deletedAt
└── exception/
    ├── ErrorCode.kt               # 공통 에러 코드 enum
    └── BusinessException.kt       # ErrorResponseException 상속

build-logic/src/main/kotlin/
└── reelsup.spring-conventions.gradle.kts  # actuator + prometheus registry 의존성

gradle/
└── libs.versions.toml             # spring-boot-starter-actuator, micrometer-registry-prometheus

.claude/rules/
└── logging.md                     # 로깅 규칙 (kotlin-logging, 레벨, 민감정보 금지)
```

---

## 향후 확장 (K8s Observability 전체 스택)

현재는 **애플리케이션 레벨**까지 구현 완료. K8s 인프라 구축 시 아래 순서로 확장:

```
현재 (완료)                        향후 (K8s)
─────────────                     ─────────────

/actuator/prometheus ──────────► Prometheus (scrape)
                                       ↓
                                  Grafana Dashboard
                                  (JVM, HTTP, HikariCP)
                                       ↓
                                  AlertManager
                                  (5xx 비율, SLO 위반)

JSON structured logging ───────► Promtail/Fluent Bit
                                       ↓
                                  Grafana Loki
                                  (로그 검색, 필터)

(향후) micrometer-tracing ─────► OpenTelemetry Collector
                                       ↓
                                  Grafana Tempo
                                  (분산 트레이싱)

                                  ┌─────────────┐
                                  │   Grafana    │
                                  │ Logs ↔ Metrics│
                                  │   ↔ Traces   │
                                  └─────────────┘
```

상세 TODO: `docs/plan/cross-cutting-concerns-plan.md` → "전체 Observability 스택" 섹션 참조
