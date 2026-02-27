---
name: gradle-review
description: "Validates Gradle build files against Do/Don't best practices. Checks version catalog usage, convention plugins, task registration patterns, and build performance settings. Use when the user asks to review Gradle configuration."
argument-hint: "[file path]"
allowed-tools: Read, Glob, Grep
---

# Gradle Best Practice 리뷰

@docs/insight/gradle-best-practice.md 문서를 기반으로 Gradle 빌드 파일을 리뷰한다.

## 대상 파일

$ARGUMENTS가 지정되면 해당 파일만, 없으면 프로젝트 전체 Gradle 파일을 검사한다.

- `build.gradle.kts`, `settings.gradle.kts`
- `gradle/libs.versions.toml`
- `build-logic/**/*.gradle.kts`
- `buildSrc/**/*.gradle.kts`
- `**/build.gradle.kts`

## 검증 체크리스트

아래 Do/Don't 항목을 순서대로 검사하고 위반 사항을 보고한다.

### 1. Task 등록 방식
- ✅ Do: `tasks.register()` — Configuration Avoidance (지연 생성)
- ❌ Don't: `tasks.create()` — 즉시 생성, 불필요한 Configuration 비용

### 2. 의존성 스코프
- ✅ Do: `implementation` — 내부 구현 의존성, 전이 노출 차단
- ❌ Don't: `api` 남용 — 모든 의존성을 api로 선언하면 불필요한 재컴파일 유발
- ✅ Do: `compileOnly` / `runtimeOnly` 적절히 분리

### 3. 버전 관리
- ✅ Do: Version Catalog (`gradle/libs.versions.toml`)에서 중앙 관리
- ❌ Don't: 각 모듈 `build.gradle.kts`에 버전 하드코딩
- ✅ Do: BOM/Platform으로 관련 라이브러리 버전 통합 (`platform()`)

### 4. 저장소 선언
- ✅ Do: `settings.gradle.kts`의 `dependencyResolutionManagement`에서 중앙 선언
- ❌ Don't: 각 모듈 `build.gradle.kts`에 `repositories {}` 개별 선언

### 5. 빌드 로직 공유 (멀티모듈)
- ✅ Do: Convention Plugin (`build-logic/` included build)
- ❌ Don't: `allprojects {}` / `subprojects {}` 블록으로 설정 주입
- ❌ Don't: `buildSrc` 사용 (변경 시 전체 재빌드)

### 6. 플러그인 선언
- ✅ Do: `plugins { alias(libs.plugins.xxx) }` — type-safe 접근
- ❌ Don't: `buildscript { classpath ... }` + `apply plugin:` 레거시 방식
- ✅ Do: 루트에서 `apply false`로 버전 통일 후 서브모듈에서 적용

### 7. 빌드 성능
- ✅ Do: `gradle.properties`에 캐시/병렬 설정
  ```properties
  org.gradle.caching=true
  org.gradle.parallel=true
  org.gradle.configuration-cache=true
  ```
- ❌ Don't: 기본값 그대로 두고 매번 전체 빌드
- ✅ Do: JVM Toolchain으로 JDK 버전 관리 (`jvmToolchain(21)`)
- ❌ Don't: `JAVA_HOME` 환경변수에 의존

### 8. settings.gradle.kts 구조
- ✅ Do: `rootProject.name` 명시
- ✅ Do: `include()` + `dependencyResolutionManagement` + Version Catalog 활성화
- ❌ Don't: 서브프로젝트 설정을 `build.gradle.kts`에서 처리

### 9. 프로퍼티 참조
- ✅ Do: `providers.gradleProperty("key")` — Configuration Cache 호환
- ❌ Don't: `project.findProperty("key")` — Configuration Cache 비호환

### 10. Task 의존성
- ✅ Do: `dependsOn`, `mustRunAfter`, `finalizedBy`로 명시적 선언
- ❌ Don't: 실행 순서를 암묵적으로 가정

## 출력 형식

```markdown
# Gradle Best Practice 리뷰 결과

## 검사 대상
- (파일 목록)

## 위반 사항
| # | 파일 | 라인 | 항목 | 현재 (Don't) | 권장 (Do) |
|---|------|------|------|-------------|----------|
| 1 | build.gradle.kts | 15 | Task 등록 | `tasks.create()` | `tasks.register()` |

## 준수 사항
- ✅ (잘 지키고 있는 항목들)

## 요약
- 위반: N건 / 준수: M건
- 우선 개선 제안: (가장 임팩트 큰 항목)
```
