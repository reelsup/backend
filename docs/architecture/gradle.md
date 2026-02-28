# Gradle 멀티모듈 빌드 아키텍처

> Part 1 구현 완료 (2026.02.27), 횡단 관심사 반영 (2026.02.28)
> `./gradlew build` — BUILD SUCCESSFUL

---

## 프로젝트 구조

```
reelsup-backend/
├── gradle/
│   └── libs.versions.toml           # Version Catalog (모든 버전의 단일 소스)
├── build-logic/                     # Convention Plugins (included build)
│   ├── settings.gradle.kts          #   Version Catalog 공유 설정
│   ├── build.gradle.kts             #   kotlin-dsl + 플러그인 의존성
│   └── src/main/kotlin/
│       ├── reelsup.kotlin-conventions.gradle.kts      # 기반: Kotlin + 코드 품질 + 테스트
│       ├── reelsup.spring-conventions.gradle.kts      # Spring Boot + SpringDoc
│       ├── reelsup.jpa-conventions.gradle.kts         # JPA + Flyway + QueryDSL + PostgreSQL
│       └── reelsup.e2e-test-conventions.gradle.kts    # E2E 소스셋 + Testcontainers
├── api/                             # Spring Boot API 모듈 (bootJar 생성)
│   └── build.gradle.kts             #   spring + jpa + e2e-test conventions
├── batch/                           # Batch 모듈 (아직 빈 모듈, bootJar 비활성화)
│   └── build.gradle.kts             #   spring-conventions
├── common/                          # 공통 라이브러리 모듈 (BaseEntity, ErrorCode 등)
│   └── build.gradle.kts             #   kotlin-conventions + Spring Boot BOM (JPA, Web)
├── settings.gradle.kts              # 루트: 모듈 등록 + 저장소 중앙 관리
├── build.gradle.kts                 # 루트: 플러그인 apply false 선언
└── gradle.properties                # 빌드 성능 설정
```

---

## 의존성 관계

### 모듈 간

```
api ──→ common
batch ──→ common
common ──→ Spring Boot BOM (JPA, Web) — BaseEntity, BusinessException용
```

### Convention Plugin 상속

```
reelsup.kotlin-conventions              ← common이 직접 사용
    │
    ├── reelsup.spring-conventions      ← api, batch가 사용
    │       (kotlin-conventions 포함)
    │       │
    │       └── reelsup.e2e-test-conventions  ← api가 적용 (E2E 소스셋)
    │
    └── reelsup.jpa-conventions         ← api가 추가 적용
            (독립 — spring과 조합 사용)
```

---

## 핵심 기술 결정 & 근거

### 1. build-logic/ (included build) — buildSrc 아님

| 항목 | build-logic/ | buildSrc/ |
|------|-------------|-----------|
| 변경 영향 | 해당 모듈만 재빌드 | **전체 빌드 무효화** |
| 의존성 격리 | 독립 classpath | 메인 빌드와 공유 |
| Gradle 권장 | **공식 권장** (8.x+) | 레거시 |

> Gradle 공식 문서, Allegro Tech 블로그 모두 included build 권장

### 2. Version Catalog (libs.versions.toml)

- 모든 버전의 **단일 소스 (Single Source of Truth)**
- Gradle 7.0+부터 안정화된 공식 기능
- Spring Boot BOM이 관리하는 라이브러리는 버전 생략 (version 없이 module만 선언)
- Spring Boot BOM이 관리하지 않는 라이브러리는 명시적 버전 (Kotest, MockK, QueryDSL 등)

### 3. Version Catalog 접근 — LibrariesForLibs 우회법

```kotlin
// build-logic/build.gradle.kts
implementation(files(libs.javaClass.superclass.protectionDomain.codeSource.location))

// Convention Plugin 내부
import org.gradle.accessors.dm.LibrariesForLibs
val libs = the<LibrariesForLibs>()
```

- Gradle 이슈 [#15383](https://github.com/gradle/gradle/issues/15383)가 2020년부터 **미해결 상태**
- precompiled script plugin에서 Version Catalog의 type-safe accessor를 사용할 수 없는 구조적 한계
- 현재 우회법이 커뮤니티 표준 해결책

### 4. Spring Boot BOM — Gradle native platform()

```kotlin
// spring-conventions.gradle.kts
dependencies {
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))
}
```

| 항목 | platform() | io.spring.dependency-management |
|------|-----------|--------------------------------|
| 빌드 성능 | **빠름** | 오버헤드 있음 |
| 표준 | Gradle native (5.0+) | Spring 전용 플러그인 |
| 버전 커스터마이징 | resolutionStrategy 사용 | property 기반 (`ext["..."]`) |

> Spring Boot 공식 문서에서 두 방식 모두 지원, native가 빌드 성능 우수

### 5. QueryDSL → Kotlin JDSL 마이그레이션 예정

- 현재 빌드에 QueryDSL + kapt 설정이 존재하나 **Kotlin JDSL로 마이그레이션 예정**
- Kotlin JDSL: 어노테이션 프로세서 불필요, kapt/KSP 의존성 제거 가능
- 첫 번째 도메인 구현 시 jpa-conventions 빌드 의존성 변경 예정
- kapt는 maintenance mode (새 기능 없음) — JDSL 전환 시 함께 제거

### 6. dependencyResolutionManagement + FAIL_ON_PROJECT_REPOS

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { mavenCentral() }
}
```

- 저장소를 settings.gradle.kts에 중앙 관리
- 하위 모듈에서 `repositories {}` 선언 시 빌드 실패 → 일관성 강제
- Gradle 공식 best practice

---

## Convention Plugin 상세

### reelsup.kotlin-conventions (기반)

| 역할 | 내용 |
|------|------|
| Kotlin JVM | jvmToolchain(21) — Version Catalog에서 JDK 버전 참조 |
| 코드 품질 | ktlint (14.0.1), detekt (1.23.8) |
| 테스트 | Kotest BOM (6.1.4) + runner-junit5 + assertions-core + property + MockK |

### reelsup.spring-conventions (Spring Boot 모듈용)

| 역할 | 내용 |
|------|------|
| 상속 | kotlin-conventions 포함 |
| Spring Boot | starter-web, starter-validation, kotlin-spring 플러그인 |
| BOM | `platform(SpringBootPlugin.BOM_COORDINATES)` |
| Monitoring | starter-actuator + micrometer-registry-prometheus (runtimeOnly) |
| Logging | kotlin-logging 7.0.3 |
| API 문서 | SpringDoc 3.0.1 + spring-boot-jackson2 (Jackson 2 폴백) |
| 테스트 | starter-test, kotest-extensions-spring, SpringMockK 5.0.1 |

### reelsup.jpa-conventions (JPA 모듈용)

| 역할 | 내용 |
|------|------|
| JPA | starter-data-jpa, kotlin-jpa 플러그인 (allOpen 자동 적용) |
| 마이그레이션 | starter-flyway (Flyway SQL 기반) |
| 쿼리 | QueryDSL (현재) → **Kotlin JDSL (마이그레이션 예정)** |
| DB | PostgreSQL 드라이버 (runtimeOnly) |
| BOM | `platform(SpringBootPlugin.BOM_COORDINATES)` |

### reelsup.e2e-test-conventions (E2E 테스트용)

| 역할 | 내용 |
|------|------|
| 상속 | spring-conventions 포함 |
| 소스셋 | JVM Test Suite로 `e2eTest` 등록 |
| 의존성 | Testcontainers BOM (1.21.0), spring-boot-testcontainers, WebTestClient, Kotest, Spring Test |
| 의존성 상속 | `e2eTestImplementation extendsFrom implementation` |
| 실행 순서 | `e2eTest shouldRunAfter test`, `check dependsOn e2eTest` |
| kapt | e2eTest 소스셋에서 비활성화 (QueryDSL 불필요) |

> 상세: [testing.md](testing.md)

---

## 빌드 성능 설정

```properties
# gradle.properties
org.gradle.caching=true              # 빌드 캐시
org.gradle.parallel=true             # 병렬 모듈 빌드
org.gradle.configuration-cache=true  # Configuration Cache
org.gradle.jvmargs=-Xmx2g -XX:+UseParallelGC
```

---

## 의존성 버전 요약

| 라이브러리 | 버전 | 관리 방식 |
|-----------|------|----------|
| Kotlin | 2.2.21 | Version Catalog |
| Spring Boot | 4.0.3 | Version Catalog |
| Spring Framework | 7.0.5 | Spring Boot BOM |
| JDK | 21 | jvmToolchain |
| Gradle | 8.14.4 | Wrapper |
| Kotest | 6.1.4 | Version Catalog + Kotest BOM |
| MockK | 1.14.9 | Version Catalog |
| SpringMockK | 5.0.1 | Version Catalog |
| QueryDSL | 5.1.0 | Version Catalog (→ Kotlin JDSL로 교체 예정) |
| SpringDoc | 3.0.1 | Version Catalog |
| kotlin-logging | 7.0.3 | Version Catalog |
| Micrometer Prometheus | — | Spring Boot BOM |
| Flyway | — | Spring Boot BOM (starter-flyway) |
| PostgreSQL | — | Spring Boot BOM |
| Jackson | — | Spring Boot BOM |
| Testcontainers | 1.21.0 | Version Catalog + Testcontainers BOM |
| ktlint plugin | 14.0.1 | Version Catalog |
| detekt | 1.23.8 | Version Catalog |

---

## 알려진 제약사항

### spring-boot-jackson2 (deprecated)

- Spring Boot 4.0에서 deprecated, **4.3.0에서 제거 예정**
- SpringDoc의 swagger-core가 Jackson 2에 의존하여 현재 필요
- swagger-core가 Jackson 3 지원 시 제거 예정

### kapt + QueryDSL (마이그레이션 대상)

- 현재 kapt + QueryDSL이 빌드에 존재하나 Kotlin JDSL로 교체 예정
- Kotlin JDSL 전환 시 kapt, querydsl-jpa, querydsl-apt 모두 제거
- Configuration Cache 호환성도 개선됨 (kapt의 잠재적 충돌 해소)

---

## 검증 결과

- [x] `./gradlew build` 전체 빌드 성공 (api, batch, common)
- [x] `./gradlew ktlintCheck` 린트 통과
- [x] `./gradlew detekt` 정적 분석 통과
- [x] Configuration Cache 정상 동작
- [x] api 모듈 단위 테스트 통과 (Kotest BehaviorSpec + MockK)
- [x] api 모듈 E2E 테스트 통과 (Testcontainers + WebTestClient)
- [x] api 모듈 bootJar 생성 성공
- [x] batch 모듈 bootJar 비활성화 + jar 생성 성공
