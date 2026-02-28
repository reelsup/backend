# 테스트 아키텍처

> 2026.02.28 구축 — Unit / E2E 소스셋 분리 + Testcontainers
> `./gradlew test` (단위) / `./gradlew e2eTest` (E2E) / `./gradlew check` (전체)

---

## 소스셋 구조

```
api/src/
├── test/                              ← 단위 테스트 (병렬, MockK)
│   ├── kotlin/
│   │   ├── io/kotest/provided/ProjectConfig.kt
│   │   └── com/reelsup/api/
│   │       ├── auth/{service,validator,jwt}/*Test.kt
│   │       └── user/{service,facade,validator}/*Test.kt
│   └── resources/application-test.yml
└── e2eTest/                           ← E2E 테스트 (순차, 실제 DB)
    ├── kotlin/
    │   ├── io/kotest/provided/ProjectConfig.kt
    │   └── com/reelsup/api/
    │       ├── support/
    │       │   ├── TestcontainersConfiguration.kt
    │       │   ├── DatabaseCleaner.kt
    │       │   └── E2eTestSupport.kt
    │       ├── auth/AuthE2eTest.kt
    │       └── user/UserE2eTest.kt
    └── resources/application-e2e.yml
```

---

## 단위 테스트 (src/test/)

### 특성

| 항목 | 값 |
|------|---|
| 프레임워크 | Kotest 6.x BehaviorSpec (Given-When-Then) |
| 모킹 | MockK + SpringMockK |
| 실행 모드 | Spec 간 Random 순서, 테스트 케이스 Sequential |
| DB/Redis | 불필요 (전부 Mock) |
| 실행 시간 | ~6초 |

### ProjectConfig

```kotlin
// api/src/test/kotlin/io/kotest/provided/ProjectConfig.kt
class ProjectConfig : AbstractProjectConfig() {
    override val specExecutionOrder = SpecExecutionOrder.Random  // Spec 순서 의존성 방지
    override val testCaseOrder = TestCaseOrder.Sequential        // 각 Spec 내부는 순차
}
```

### 실행

```bash
./gradlew test                    # 전체 단위 테스트
./gradlew :api:test --tests "*.AuthServiceTest"  # 특정 클래스
```

---

## E2E 테스트 (src/e2eTest/)

### 특성

| 항목 | 값 |
|------|---|
| 프레임워크 | Kotest 6.x BehaviorSpec + SpringExtension |
| HTTP 클라이언트 | WebTestClient (spring-boot-webtestclient) |
| DB | PostgreSQL 17 (Testcontainers, `@ServiceConnection`) |
| Redis | Redis 7 (Testcontainers, `@ServiceConnection`) |
| 실행 모드 | Spec/TestCase 모두 Sequential |
| 프로파일 | `e2e` + `local` |
| DB 초기화 | 매 테스트 후 TRUNCATE CASCADE |
| 실행 시간 | ~10초 (컨테이너 재사용 시) |

### ProjectConfig

```kotlin
// api/src/e2eTest/kotlin/io/kotest/provided/ProjectConfig.kt
class ProjectConfig : AbstractProjectConfig() {
    override val testCaseOrder = TestCaseOrder.Sequential
    override val extensions: List<Extension> = listOf(SpringExtension())  // DI 전역 활성화
}
```

### 실행

```bash
./gradlew e2eTest                 # E2E 전체 (Docker 필요)
./gradlew check                   # 단위 + E2E + 정적 분석
```

---

## E2E 인프라 구성

### Testcontainers (`TestcontainersConfiguration.kt`)

```kotlin
@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {
    @Bean @ServiceConnection
    fun postgresContainer(): PostgreSQLContainer<*> = ...  // postgres:17-alpine

    @Bean @ServiceConnection(name = "redis")
    fun redisContainer(): GenericContainer<*> = ...        // redis:7-alpine
}
```

- `@ServiceConnection` — DataSource/Redis 연결 정보를 자동 주입 (application.yml에 URL 설정 불필요)
- Spring Context 캐싱 — 같은 `@SpringBootTest` 설정의 테스트 간 컨테이너 공유

### DatabaseCleaner (`DatabaseCleaner.kt`)

```kotlin
@Component
class DatabaseCleaner(@PersistenceContext val entityManager: EntityManager) {
    private val tableNames by lazy {
        entityManager.metamodel.entities
            .filter { it.javaType.isAnnotationPresent(Table::class.java) }
            .mapNotNull { it.javaType.getAnnotation(Table::class.java).name }
    }

    @Transactional
    fun clean() {
        entityManager.flush()
        entityManager.createNativeQuery("SET CONSTRAINTS ALL DEFERRED").executeUpdate()
        tableNames.forEach { entityManager.createNativeQuery("TRUNCATE TABLE $it CASCADE").executeUpdate() }
    }
}
```

- `@Entity` + `@Table` 기반 동적 테이블 수집
- `TRUNCATE CASCADE` — DELETE보다 빠르고, `@SQLRestriction` 영향 없음 (native SQL)
- 매 테스트 후 `afterEach`에서 호출

### E2eTestSupport (`E2eTestSupport.kt`)

```kotlin
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("e2e", "local")
abstract class E2eTestSupport(
    private val webTestClient: WebTestClient,
    private val databaseCleaner: DatabaseCleaner,
    body: E2eTestSupport.() -> Unit = {},
) : BehaviorSpec({})
```

| 어노테이션/설정 | 역할 |
|----------------|------|
| `RANDOM_PORT` | 실제 서버 기동 (포트 충돌 방지) |
| `@AutoConfigureWebTestClient` | WebTestClient 자동 설정 |
| `@Import(TestcontainersConfiguration)` | 컨테이너 Bean 등록 |
| `@ActiveProfiles("e2e", "local")` | `MasterIdTokenVerifier` 활성화 (프로덕션 코드 변경 없음) |

#### 헬퍼 메서드

| 메서드 | 설명 |
|--------|------|
| `client()` | 인증 없는 WebTestClient |
| `obtainTokens(idToken)` | MASTER 로그인 → `TokenInfo(accessToken, refreshToken)` |
| `authenticatedClient(idToken)` | 인증된 `AuthenticatedContext` (get/post/patch/delete 자동 Bearer 포함) |

### application-e2e.yml

```yaml
spring:
  jpa.hibernate.ddl-auto: create-drop   # 스키마 자동 생성/삭제
  flyway.enabled: false                 # E2E에서는 Flyway 비활성화
jwt:
  secret: <테스트 전용 Base64 시크릿>
```

---

## Gradle Convention Plugin (`reelsup.e2e-test-conventions`)

### 역할

| 항목 | 내용 |
|------|------|
| 소스셋 등록 | JVM Test Suite로 `e2eTest` 소스셋 + 태스크 자동 생성 |
| 의존성 상속 | `e2eTestImplementation extendsFrom implementation` (main 전체 classpath 접근) |
| E2E 전용 의존성 | Testcontainers BOM, spring-boot-testcontainers, WebTestClient, Kotest, Spring Test |
| 실행 순서 | `e2eTest shouldRunAfter test` |
| check 포함 | `check dependsOn e2eTest` |
| kapt 비활성화 | QueryDSL kapt가 e2eTest에 불필요하므로 skip |

### 의존성 구조

```
reelsup.kotlin-conventions           ← 기반 (Kotest, MockK)
    │
    ├── reelsup.spring-conventions   ← Spring Boot + 테스트
    │       │
    │       └── reelsup.e2e-test-conventions  ← E2E 소스셋 + Testcontainers
    │
    └── reelsup.jpa-conventions      ← JPA + DB
```

---

## 핵심 설계 결정

| 결정 | 근거 |
|------|------|
| JVM Test Suite | Gradle 공식 권장, 소스셋 + 태스크 자동 생성, 의존성 격리 |
| `@ServiceConnection` | application.yml에 DB/Redis URL 수동 설정 불필요, Spring Boot 4.0 네이티브 |
| TRUNCATE CASCADE | DELETE보다 빠름, `@SQLRestriction` 영향 없음 (native SQL) |
| `@ActiveProfiles("e2e", "local")` | `MasterIdTokenVerifier` 활성화로 프로덕션 코드 변경 없이 E2E 인증 해결 |
| ProjectConfig 분리 | 각 소스셋의 `io.kotest.provided` 패키지에 별도 배치 → 클래스패스 격리 |
| Sequential E2E | DB 상태 공유로 인한 race condition 방지 |
| extendsFrom | JVM Test Suite의 `implementation(project())`만으로는 전이 의존성 부족 → 명시적 상속 |

---

## 의존성 버전 (E2E 추가분)

| 라이브러리 | 버전 | 관리 방식 |
|-----------|------|----------|
| Testcontainers | 1.21.0 | Version Catalog + Testcontainers BOM |
| spring-boot-testcontainers | — | Spring Boot BOM |
| spring-boot-webtestclient | — | Spring Boot BOM |
| spring-webflux | — | Spring Boot BOM |

---

## 검증 결과

- [x] `./gradlew test` — 단위 테스트 전체 통과
- [x] `./gradlew e2eTest` — E2E 16/16 통과 (Auth 6 + User 10)
- [x] `./gradlew build` — 전체 빌드 성공 (ktlint + detekt + 컴파일 + 테스트)
- [x] Configuration Cache 정상 동작
- [x] Spring Context 캐싱으로 E2E 테스트 간 컨테이너 공유 확인
