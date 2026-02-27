# Gradle Best Practice (공식 문서 기반)

> Gradle 공식 문서(https://docs.gradle.org/current/userguide/) 전체 분석 기반 종합 가이드
> 25개 페이지에서 추출한 Best Practice를 6개 주제로 구성

---

## 목차

0. [Gradle 개요 — 철학, 활용 영역, 방향성](#0-gradle-개요)
1. [Core & Build Lifecycle](#1-core--build-lifecycle)
2. [Dependency Management](#2-dependency-management)
3. [Multi-Project & Convention Plugins](#3-multi-project--convention-plugins)
4. [Performance & Caching](#4-performance--caching)
5. [Java/JVM & Testing](#5-javajvm--testing)

---

## 0. Gradle 개요

### 0.1 Gradle이란

Gradle은 **"빠르고, 신뢰할 수 있으며, 적응 가능한 오픈소스 빌드 자동화 도구"**이다.
슬로건: **"Adaptable, fast automation for all"**

단순 빌드 도구가 아니라, 소프트웨어의 **빌드(building), 테스트(testing), 배포(deployment)** 전체를 자동화하는 도구이다. 빌드 스크립트의 정보를 바탕으로 **프로젝트(Projects)와 태스크(Tasks)** 단위로 작업을 정의하며, Groovy 또는 Kotlin으로 작성된 빌드 스크립트를 통해 구성한다.

### 0.2 핵심 설계 원칙 5가지

| 원칙 | 설명 |
|------|------|
| **Convention over Configuration** | 표준 관례(디렉토리 구조, 태스크 순서 등)를 제공하되, 모든 관례를 재정의 가능 |
| **Task 기반 접근** | 태스크가 입력을 출력으로 변환. 태스크 간 의존성을 DAG(방향 비순환 그래프)로 모델링 |
| **선언적 DSL** | 단계별 명령형 지시가 아닌 **데이터 지정**에 초점. Kotlin DSL / Groovy DSL 지원 |
| **성능과 확장성** | 증분 빌드, Build Cache, Daemon으로 대규모 빌드 지원 |
| **확장성** | 플러그인 시스템으로 모든 생태계 지원. Google이 Android 공식 빌드 도구로 선택한 이유 |

### 0.3 활용 영역

Gradle은 JVM 빌드를 넘어 다양한 생태계를 지원한다.

| 영역 | 지원 내용 |
|------|----------|
| **JVM** | Java, Kotlin, Groovy, Scala — 증분 컴파일, ABI 호환 시 재컴파일 회피 |
| **Android** | 공식 빌드 도구 (AGP + Android Studio) |
| **Native** | C, C++, Objective-C, Assembler — GCC, Clang, MSVC 지원 |
| **Kotlin Multiplatform** | Declarative Gradle EAP에서 탐색 중 |
| **도구 제공자** | Tooling API로 IDE에 Gradle 임베드 (IntelliJ, Android Studio, Eclipse, VS Code) |

### 0.4 Gradle vs Maven

공식 비교(https://gradle.org/maven-vs-gradle/) 핵심:

**성능:**
- 일반 빌드: Gradle이 **최소 2배 이상** 빠름
- Build Cache 활성화 시: **최대 100배** 빠름
- 증분 빌드: 변경된 파일만 처리하여 대폭 단축

**의존성 관리:**

| 항목 | Maven | Gradle |
|------|-------|--------|
| 충돌 해결 | 최단 경로 (선언 순서 영향) | **전체 그래프 해석** (가장 높은 버전) |
| API/Implementation 분리 | 미지원 | `api` vs `implementation` |
| 의존성 다운그레이드 | 불가능 | 가능 (`strictly`) |
| 커스텀 스코프 | 제한적 내장 스코프 | 커스텀 configuration 지원 |

**유연성:**
- Maven: Convention over Configuration이지만 **매우 경직된 구조**, 커스터마이징 어려움
- Gradle: **근본적으로 확장 가능**하도록 설계, 모든 생태계로 확장 가능

### 0.5 Gradle 9.x 이후 방향성

| 변화 | 상태 | 영향 |
|------|------|------|
| **Configuration Cache** | Gradle 9.0에서 "선호 실행 모드", **Gradle 10에서 기본 활성화** 예정 | Configuration 단계 결과를 캐시하여 후속 빌드에서 건너뜀 |
| **Isolated Projects** | Pre-alpha | 프로젝트 간 완전 격리, 구성의 안전한 병렬 실행, IDE sync 대폭 개선 |
| **Declarative Gradle** | EAP3 (실험) | `.gradle.dcl` 파일로 완전 선언적 빌드. 루프/조건문 금지, 매우 빠른 해석 |
| **Java 17 최소 요구** | Gradle 9.0 | Java 24까지 지원 |
| **Kotlin 2.2** | Gradle 9.0 | Kotlin DSL 빌드 스크립트 컴파일 2.5배 가속 |
| **Kotlin DSL 기본값** | Gradle 8.2+ | `gradle init`이 기본으로 `.gradle.kts` 생성 |

**Configuration Cache 성능 수치 (공식 데이터):**
- 캐시 크기: Android X 사례 270MB → 65MB (3.75배 감소)
- 약 600개 프로젝트: 2m4s → 55s (50% 단축)
- Tony Robalik(Gradle Fellow): "연간 약 4년의 엔지니어링 시간을 절약할 수 있다"

### 0.6 Best Practice의 배경

2025년 5월, **Gradle + Google + JetBrains** 3사 협력으로 Best Practice 가이드가 탄생했다.

**문제 인식:** "Gradle의 높은 유연성은 강점이지만, 팀 규모가 커질수록 혼란과 불일치를 야기한다"

**3가지 운영 원칙:**

| 원칙 | 설명 |
|------|------|
| 복잡성 감소 | Gradle의 유연성을 혼동 없이 활용하도록 지원 |
| 견고한 기초 | 입증된 신뢰할 수 있는 관행 제공 |
| Gradle의 미래와 정렬 | 진화하는 플랫폼과 연계한 권장사항 유지 |

**핵심 권장사항 요약:**

1. **Gradle Wrapper** 사용 — 팀 전체 동일 버전 보장
2. **Kotlin DSL** 사용 — 엄격한 타입, IDE 지원 우수
3. **Version Catalog** 사용 — 의존성 버전 중앙 관리
4. **Convention Plugins** 사용 — 공통 빌드 로직 캡슐화
5. **Build Scan** 활용 — 빌드 시각화, 디버깅, 최적화
6. **최신 버전 유지** — 마이너 버전 및 플러그인 정기 업데이트

**Sources:**
- [What is Gradle?](https://docs.gradle.org/current/userguide/what_is_gradle.html)
- [Gradle and Maven Comparison](https://gradle.org/maven-and-gradle/)
- [General Best Practices](https://docs.gradle.org/current/userguide/best_practices_general.html)
- [Gradle Best Practices Blog](https://blog.gradle.org/gradle-best-practices)
- [State of the Configuration Cache](https://blog.gradle.org/road-to-configuration-cache)
- [Declarative Gradle EAP3](https://blog.gradle.org/declarative-gradle-april-2025-update)

---

## 1. Core & Build Lifecycle

### 1.1 Build Lifecycle — 3단계

Gradle 빌드는 **Initialization → Configuration → Execution** 순서로 진행된다.

| 단계 | 설명 | 실행 대상 |
|------|------|----------|
| Initialization | `settings.gradle.kts` 실행, 빌드 참여 프로젝트 결정 | Settings 객체 |
| Configuration | 모든 `build.gradle.kts` 평가, DAG 구성 | 모든 프로젝트 (요청 태스크와 무관) |
| Execution | DAG 기반으로 실제 태스크 실행 | 요청된 태스크만 |

```kotlin
val hello by tasks.registering {
    // Configuration phase에서 실행됨
    doLast {
        // Execution phase에서만 실행됨
        println("Hello!")
    }
}
```

**핵심 규칙:** Configuration phase에서 파일 I/O, 네트워크 호출 등 무거운 작업 금지. `doLast {}`/`doFirst {}` 블록에서 수행한다.

### 1.2 프로젝트 구조 — Gradle 권장

```
my-project/
├── gradle/
│   ├── wrapper/
│   │   ├── gradle-wrapper.jar
│   │   └── gradle-wrapper.properties
│   └── libs.versions.toml          # Version Catalog
├── build-logic/                     # Convention Plugins (included build)
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   └── src/main/kotlin/
│       └── myproject.kotlin-conventions.gradle.kts
├── gradlew / gradlew.bat           # Gradle Wrapper
├── settings.gradle.kts
├── build.gradle.kts
└── src/
    ├── main/kotlin/
    └── test/kotlin/
```

### 1.3 settings.gradle.kts 권장 구성

```kotlin
// 1. pluginManagement (반드시 첫 번째 블록)
pluginManagement {
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

// 2. settings 플러그인
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.9.0"
}

// 3. Repository 중앙 관리
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}

// 4. 프로젝트 이름 (항상 명시)
rootProject.name = "my-project"

// 5. 서브프로젝트
include("app", "core")
```

### 1.4 build.gradle.kts 권장 구성 순서

```kotlin
// 1. Plugins (최상단 — type-safe accessor 생성 필수)
plugins {
    id("myproject.kotlin-conventions")
    id("org.springframework.boot")
}

// 2. Group, Version
group = "com.example"
version = "1.0.0-SNAPSHOT"

// 3. Java/Kotlin 설정
java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

// 4. Dependencies
dependencies {
    implementation(libs.spring.boot.starter.web)
    testImplementation(libs.junit.jupiter)
}

// 5. Task Configuration
tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
```

### 1.5 Kotlin DSL Best Practice

| 규칙 | 설명 |
|------|------|
| `plugins {}` 블록 사용 | `apply()` 사용 금지 — type-safe accessor 생성에 필수 |
| `tasks.register()` 사용 | `tasks.create()` 금지 — Configuration Avoidance |
| `TaskProvider.get()` 호출 금지 | lazy 등록의 이점이 무효화됨 |
| `allprojects`/`subprojects` 사용 금지 | Convention Plugin으로 대체 |
| `${project.name}` 중괄호 필수 | Kotlin에서 dotted expression 시 필수 |

**type-safe accessor 확인:**

```bash
./gradlew :kotlinDslAccessorsReport
```

### 1.6 Version Catalog (libs.versions.toml)

```toml
# gradle/libs.versions.toml
[versions]
kotlin = "1.9.22"
spring-boot = "3.2.3"
junit = "5.10.2"

[libraries]
spring-boot-starter-web = { module = "org.springframework.boot:spring-boot-starter-web", version.ref = "spring-boot" }
junit-jupiter = { module = "org.junit.jupiter:junit-jupiter", version.ref = "junit" }

[bundles]
testing = ["junit-jupiter"]

[plugins]
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
spring-boot = { id = "org.springframework.boot", version.ref = "spring-boot" }
```

사용:

```kotlin
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.spring.boot)
}

dependencies {
    implementation(libs.spring.boot.starter.web)
    testImplementation(libs.bundles.testing)
}
```

**네이밍 컨벤션:** 별칭에서 `-`, `_`, `.`은 모두 `.` 접근자로 변환된다. `spring-boot-starter-web` → `libs.spring.boot.starter.web`

---

## 2. Dependency Management

### 2.1 의존성 선언 — 세 가지 유형

```kotlin
dependencies {
    // Module Dependency (가장 일반적)
    implementation("org.apache.commons:commons-lang3:3.17.0")

    // Project Dependency (멀티모듈)
    implementation(project(":core"))

    // File Dependency (가능하면 피할 것)
    implementation(files("libs/some.jar"))
}
```

**단일 문자열 GAV 표기법** `"group:name:version"` 사용. named argument 표기법은 deprecated (Gradle 10에서 제거).

### 2.2 Configuration 사용 가이드

| Configuration | 컴파일 | 런타임 | 소비자 노출 | 사용 시점 |
|---------------|:------:|:------:|:----------:|----------|
| `implementation` | O | O | X | 기본값. 내부 구현에만 사용 |
| `api` | O | O | O | 공개 API에 타입이 노출될 때 (java-library 필요) |
| `compileOnly` | O | X | X | Lombok, Servlet API 등 |
| `runtimeOnly` | X | O | X | JDBC 드라이버, SLF4J 바인딩 |
| `testImplementation` | O(test) | O(test) | X | 테스트 의존성 |
| `testRuntimeOnly` | X | O(test) | X | 테스트 런타임 전용 |
| `annotationProcessor` | AP | X | X | MapStruct, Lombok AP 등 |

**핵심 규칙:** `implementation`을 기본으로 사용하고, 소비자에게 API를 노출해야 할 때만 `api`를 사용한다.

### 2.3 Repository 선언 — 중앙 집중식 (권장)

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}
```

| 모드 | 설명 |
|------|------|
| `FAIL_ON_PROJECT_REPOS` | 프로젝트에서 repository 직접 선언 시 빌드 에러 (가장 엄격) |
| `PREFER_SETTINGS` | 프로젝트 repository 무시 |
| `PREFER_PROJECT` | 프로젝트 repository 우선 |

**`mavenLocal()` 사용 최소화** — Gradle 캐싱을 비활성화하여 빌드 속도 저하.

### 2.4 Platform (BOM)으로 버전 관리

```kotlin
dependencies {
    // BOM import — 버전을 "권장"으로 처리
    implementation(platform("org.springframework.boot:spring-boot-dependencies:3.2.3"))

    // 버전 미지정 — BOM에서 관리
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
}
```

`enforcedPlatform()`은 **강제 버전** — 전이적으로 전파되므로 주의해서 사용.

### 2.5 Dependency Constraints

```kotlin
dependencies {
    constraints {
        implementation("commons-codec:commons-codec:1.11") {
            because("httpclient에서 끌어온 1.9 버전에 버그 존재")
        }
    }
}
```

**`because()`로 제약 이유를 항상 문서화.**

### 2.6 의존성 관리 금지 사항

| 금지 | 이유 |
|------|------|
| Dynamic version (`2.+`, `latest.integration`) | 비결정적 빌드, 성능 저하 |
| `mavenLocal()` 남용 | 캐싱 비활성화 |
| `enforcedPlatform()` 남용 | 소비자에게 강제 전파 |
| File dependency 남용 | 전이적 의존성 관리 불가 |

---

## 3. Multi-Project & Convention Plugins

### 3.1 멀티 프로젝트 구조

```kotlin
// settings.gradle.kts
rootProject.name = "my-project"
include("app", "core", "util")

// 중첩 서브프로젝트
include("services:person-service", "services:order-service")
```

**프로젝트 간 의존성:**

```kotlin
// app/build.gradle.kts
dependencies {
    implementation(project(":core"))
    implementation(project(":services:person-service"))
}
```

### 3.2 Convention Plugin — build-logic (공식 권장)

```
my-project/
├── build-logic/
│   ├── settings.gradle.kts
│   ├── build.gradle.kts
│   └── src/main/kotlin/
│       ├── myproject.java-conventions.gradle.kts
│       └── myproject.kotlin-conventions.gradle.kts
├── settings.gradle.kts         # includeBuild("build-logic")
├── app/
│   └── build.gradle.kts        # plugins { id("myproject.kotlin-conventions") }
└── core/
    └── build.gradle.kts
```

**build-logic/settings.gradle.kts:**

```kotlin
rootProject.name = "build-logic"
```

**build-logic/build.gradle.kts:**

```kotlin
plugins {
    `kotlin-dsl`   // 필수 — precompiled script plugin 발견
}

repositories {
    gradlePluginPortal()
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-gradle-plugin:1.9.22")
    implementation("org.springframework.boot:spring-boot-gradle-plugin:3.2.3")
}
```

**Convention Plugin 예시:**

```kotlin
// build-logic/src/main/kotlin/myproject.kotlin-conventions.gradle.kts
plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        freeCompilerArgs.add("-Xjsr305=strict")
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
```

**서브프로젝트 적용:**

```kotlin
// app/build.gradle.kts
plugins {
    id("myproject.kotlin-conventions")
    id("org.springframework.boot")
}
```

### 3.3 Convention Plugin 계층화

```
myproject.java-conventions        ← 기본 규칙 (컴파일러, 테스트)
├── myproject.library-conventions ← 라이브러리 (publishing 추가)
└── myproject.app-conventions     ← 애플리케이션 (실행 설정)
```

각 플러그인이 **단일 책임(single responsibility)**을 수행하도록 설계.

### 3.4 buildSrc vs build-logic 비교

| 항목 | buildSrc | build-logic (Composite Build) |
|------|----------|-------------------------------|
| 설정 | 자동 인식 | `includeBuild()` 필요 |
| 변경 시 영향 | **전체 빌드** 무효화 | 해당 프로젝트만 |
| 확장성 | 단일 빌드 전용 | 여러 빌드에서 공유 가능 |
| Gradle 권장 | 소규모 적합 | **공식 권장** |

### 3.5 Plugin ID 결정 규칙

| 파일 경로 | Package | Plugin ID |
|----------|---------|-----------|
| `src/main/kotlin/java-lib.gradle.kts` | 없음 | `java-lib` |
| `src/main/kotlin/my/java-lib.gradle.kts` | `package my` | `my.java-lib` |

### 3.6 Anti-Pattern

```kotlin
// ❌ 절대 금지
allprojects { repositories { mavenCentral() } }
subprojects { apply(plugin = "java") }

// ✅ Convention Plugin 사용
plugins { id("myproject.java-conventions") }
```

**금지 이유:** 프로젝트 간 coupling, 성능 저하, 투명성 부족, configuration-on-demand 방해.

---

## 4. Performance & Caching

### 4.1 gradle.properties 성능 설정

```properties
# Daemon
org.gradle.daemon=true

# JVM 메모리
org.gradle.jvmargs=-Xmx4g -XX:MaxMetaspaceSize=512m -XX:+HeapDumpOnOutOfMemoryError -Dfile.encoding=UTF-8

# 병렬 실행
org.gradle.parallel=true

# Build Cache
org.gradle.caching=true

# Configuration Cache
org.gradle.configuration-cache=true

# File System Watching
org.gradle.vfs.watch=true
```

**JVM 메모리 가이드:**

| 프로젝트 규모 | `-Xmx` | `MaxMetaspaceSize` |
|---|---|---|
| 소규모 (<10 모듈) | 1g-2g | 384m |
| 중규모 (10-50 모듈) | 2g-4g | 512m |
| 대규모 (50+) | 4g-8g | 768m-1g |

### 4.2 Build Cache

```kotlin
// settings.gradle.kts
val isCiServer = System.getenv().containsKey("CI")

buildCache {
    local {
        isEnabled = true
        isPush = true
    }
    remote<HttpBuildCache> {
        url = uri("https://cache.example.com/cache/")
        isEnabled = true
        isPush = isCiServer  // CI에서만 push
    }
}
```

**커스텀 태스크 캐시 지원:**

```kotlin
@CacheableTask
abstract class MyTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)  // 캐시 공유에 필수
    abstract val sourceFiles: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty
}
```

### 4.3 Configuration Cache

Configuration phase 결과를 캐시하여 후속 빌드 속도 향상. Gradle 9.0+에서 기본 실행 모드.

**점진적 도입:**

```properties
org.gradle.configuration-cache=true
org.gradle.configuration-cache.problems=warn   # 초기에는 warn
```

**핵심 요구사항:** 태스크에서 `Project` 참조 금지 → `Property<T>` 사용.

```kotlin
// ❌ 금지
abstract class BadTask : DefaultTask() {
    @Internal lateinit var project: Project
}

// ✅ 올바름
abstract class GoodTask : DefaultTask() {
    @get:Input
    abstract val projectVersion: Property<String>
}
```

### 4.4 JVM Toolchains

```kotlin
java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}
```

**auto-provisioning:** Foojay resolver plugin이 로컬에 없는 JDK를 자동 다운로드.

```kotlin
// settings.gradle.kts
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.9.0"
}
```

### 4.5 성능 최적화 체크리스트

```
[ ] Build Scan / Profile로 현재 성능 측정
[ ] gradle.properties 성능 설정 적용
[ ] Dynamic version(+) 제거, 정확한 버전 사용
[ ] implementation vs api 올바르게 사용
[ ] plugins {} 블록으로 마이그레이션
[ ] tasks.register() 사용 (configuration avoidance)
[ ] 커스텀 태스크에 Input/Output 어노테이션
[ ] @CacheableTask + @PathSensitive 적용
[ ] CI에서 리모트 Build Cache 설정
[ ] Configuration Cache 점진적 도입
[ ] JVM Toolchain 설정
```

---

## 5. Java/JVM & Testing

### 5.1 소스셋과 컴파일 설정

**Toolchain 설정 (권장):**

```kotlin
java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}
```

**컴파일 옵션:**

```kotlin
tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.isIncremental = true
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}
```

**Annotation Processing:**

```kotlin
dependencies {
    annotationProcessor("org.mapstruct:mapstruct-processor:1.5.5.Final")
}
```

### 5.2 Configuration 상속 계층

```
implementation ──────> compileClasspath + runtimeClasspath
compileOnly ─────────> compileClasspath
runtimeOnly ─────────> runtimeClasspath
testImplementation ──> testCompileClasspath + testRuntimeClasspath
  (extends implementation)
testRuntimeOnly ─────> testRuntimeClasspath
```

### 5.3 JUnit5 통합

```kotlin
dependencies {
    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}
```

**태그 기반 필터링:**

```kotlin
tasks.test {
    useJUnitPlatform {
        includeTags("fast")
        excludeTags("slow")
    }
}
```

### 5.4 테스트 병렬 실행

```kotlin
tasks.test {
    maxParallelForks = Runtime.getRuntime().availableProcessors() / 2
    setForkEvery(100)   // N개 테스트 후 새 JVM fork
    minHeapSize = "128m"
    maxHeapSize = "512m"
}
```

### 5.5 테스트 로깅

```kotlin
tasks.test {
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStackTraces = true
    }
}
```

### 5.6 통합 테스트 (JVM Test Suite)

```kotlin
testing {
    suites {
        val test by getting(JvmTestSuite::class) {
            useJUnitJupiter()
        }
        register<JvmTestSuite>("integrationTest") {
            useJUnitJupiter()
            dependencies {
                implementation(project())
            }
            targets {
                all {
                    testTask.configure {
                        shouldRunAfter(test)
                    }
                }
            }
        }
    }
}

tasks.named("check") {
    dependsOn(testing.suites.named("integrationTest"))
}
```

### 5.7 Test Fixtures

```kotlin
plugins {
    `java-library`
    `java-test-fixtures`
}

// 다른 프로젝트에서 사용
dependencies {
    testImplementation(testFixtures(project(":core")))
}
```

### 5.8 Custom Task — Input/Output 어노테이션

```kotlin
abstract class ProcessTask : DefaultTask() {
    @get:Input
    abstract val message: Property<String>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceFiles: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Internal
    abstract val debugMode: Property<Boolean>

    @TaskAction
    fun execute() { /* ... */ }
}
```

**주요 어노테이션:**

| Input | Output | 기타 |
|-------|--------|------|
| `@Input` | `@OutputFile` | `@Internal` |
| `@InputFile` | `@OutputDirectory` | `@Optional` |
| `@InputDirectory` | `@OutputFiles` | `@Nested` |
| `@InputFiles` | `@OutputDirectories` | `@PathSensitive` |
| `@Classpath` | | `@Incremental` |

### 5.9 Task 관계

| 메서드 | 강도 | 대상 실행 강제 | 실패 시에도 실행 |
|--------|------|:------------:|:--------------:|
| `dependsOn` | Strong | O | X |
| `finalizedBy` | Strong | O | O |
| `mustRunAfter` | Soft | X | X |
| `shouldRunAfter` | Softer | X | X |

```kotlin
tasks.register("myTask") {
    dependsOn("otherTask")        // otherTask가 먼저 실행됨
    finalizedBy("cleanupTask")    // 실패해도 cleanup 실행
    mustRunAfter("initTask")      // 둘 다 실행 시 순서만 보장
}
```

---

## 종합 Best Practice 체크리스트

| # | 규칙 | 근거 |
|---|------|------|
| 1 | Kotlin DSL (`.gradle.kts`) 사용 | Gradle 8.0+ 기본값, IDE 지원 우수 |
| 2 | `plugins {}` 블록으로 플러그인 적용 | type-safe accessor 생성 필수 |
| 3 | `tasks.register()` 사용 | Configuration Avoidance |
| 4 | `allprojects`/`subprojects` 사용 금지 | Convention Plugin으로 대체 |
| 5 | build-logic (Composite Build) 사용 | buildSrc보다 성능, 확장성 우수 |
| 6 | `dependencyResolutionManagement`로 저장소 중앙 관리 | `FAIL_ON_PROJECT_REPOS` |
| 7 | Version Catalog 사용 | 의존성 버전 중앙 관리 |
| 8 | `implementation` 기본 사용 | 소비자 노출 시에만 `api` |
| 9 | Dynamic version 금지 | 비결정적 빌드, 성능 저하 |
| 10 | Platform(BOM)으로 버전 정렬 | 일관된 버전 관리 |
| 11 | JVM Toolchain 설정 | 빌드 재현성 보장 |
| 12 | Build Cache + Configuration Cache 활성화 | 빌드 성능 |
| 13 | 병렬 실행 활성화 | `org.gradle.parallel=true` |
| 14 | 커스텀 태스크에 Input/Output 선언 | up-to-date 체크, 캐싱 |
| 15 | `rootProject.name` 항상 명시 | 빌드 식별 |
| 16 | Gradle Wrapper VCS 커밋 | 빌드 재현성 |

---

## Sources

### Core & Build Lifecycle
- [Build Lifecycle](https://docs.gradle.org/current/userguide/build_lifecycle.html)
- [Gradle Basics](https://docs.gradle.org/current/userguide/gradle_basics.html)
- [Organizing Gradle Projects](https://docs.gradle.org/current/userguide/organizing_gradle_projects.html)
- [Kotlin DSL Primer](https://docs.gradle.org/current/userguide/kotlin_dsl.html)
- [Settings File Basics](https://docs.gradle.org/current/userguide/settings_file_basics.html)
- [Best Practices: Structuring Builds](https://docs.gradle.org/current/userguide/best_practices_structuring_builds.html)
- [Best Practices: General](https://docs.gradle.org/current/userguide/best_practices_general.html)

### Dependency Management
- [Declaring Dependencies](https://docs.gradle.org/current/userguide/declaring_dependencies.html)
- [Dependency Configurations](https://docs.gradle.org/current/userguide/dependency_configurations.html)
- [Declaring Repositories](https://docs.gradle.org/current/userguide/declaring_repositories.html)
- [Version Catalogs](https://docs.gradle.org/current/userguide/version_catalogs.html)
- [Best Practices: Dependencies](https://docs.gradle.org/current/userguide/best_practices_dependencies.html)
- [Platforms](https://docs.gradle.org/current/userguide/platforms.html)
- [Dependency Constraints](https://docs.gradle.org/current/userguide/dependency_constraints.html)

### Multi-Project & Convention Plugins
- [Multi-Project Builds](https://docs.gradle.org/current/userguide/multi_project_builds.html)
- [Structuring Multi-Project Builds](https://docs.gradle.org/current/userguide/multi_project_builds_intermediate.html)
- [Convention Plugins](https://docs.gradle.org/current/userguide/implementing_gradle_plugins_convention.html)
- [Plugins](https://docs.gradle.org/current/userguide/plugins.html)
- [Sharing Build Logic (buildSrc)](https://docs.gradle.org/current/userguide/sharing_build_logic_between_subprojects.html)

### Performance & Caching
- [Performance](https://docs.gradle.org/current/userguide/performance.html)
- [Build Cache](https://docs.gradle.org/current/userguide/build_cache.html)
- [Incremental Build](https://docs.gradle.org/current/userguide/incremental_build.html)
- [Configuration Cache](https://docs.gradle.org/current/userguide/configuration_cache.html)
- [Toolchains for JVM](https://docs.gradle.org/current/userguide/toolchains.html)
- [Best Practices: Performance](https://docs.gradle.org/current/userguide/best_practices_performance.html)

### Java/JVM & Testing
- [Building Java Projects](https://docs.gradle.org/current/userguide/building_java_projects.html)
- [Java Plugin](https://docs.gradle.org/current/userguide/java_plugin.html)
- [Testing in Java Projects](https://docs.gradle.org/current/userguide/java_testing.html)
- [Custom Tasks](https://docs.gradle.org/current/userguide/implementing_custom_tasks.html)
- [Understanding Tasks](https://docs.gradle.org/current/userguide/more_about_tasks.html)
- [JVM Test Suite Plugin](https://docs.gradle.org/current/userguide/jvm_test_suite_plugin.html)
- [Kotlin Gradle Best Practices](https://kotlinlang.org/docs/gradle-best-practices.html)
