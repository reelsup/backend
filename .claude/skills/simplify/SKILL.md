---
name: simplify
description: "PR 전 코드 정리 — 병렬 에이전트로 lint 자동 수정, 코드 품질 개선, CLAUDE.md 준수를 한 번에 처리한다. 코드 변경 후 '/simplify' 실행."
argument-hint: "[file or directory path]"
allowed-tools: Read, Edit, Write, Bash, Grep, Glob, Task
---

# /simplify — PR 전 코드 정리

코드 변경 후 PR을 올리기 전, 병렬 에이전트로 코드를 자동 정리한다.
`/code-review`가 **문제를 보고**하는 반면, `/simplify`는 **문제를 직접 수정**한다.

## 대상 파일 결정

$ARGUMENTS가 지정되면 해당 경로를, 없으면 최근 변경 파일을 대상으로 한다:

```bash
git diff --name-only HEAD~1 2>/dev/null || git diff --name-only
```

Kotlin 소스 파일(`*.kt`)만 대상으로 한다. 테스트 파일도 포함.

## 실행 — 3개 에이전트 병렬

아래 3개 에이전트를 **동시에** 실행한다. 모두 `subagent_type="general-purpose"`를 사용한다.

### Agent 1: Lint 자동 수정

```
프롬프트:
대상 파일에 ktlint 포맷팅을 자동 수정하고, detekt 경고를 해결하라.

1. `./gradlew ktlintFormat --no-daemon` 실행
2. detekt 경고 확인: `./gradlew detekt --no-daemon 2>&1`
3. detekt 경고가 있으면 해당 파일을 읽고 직접 수정
4. 다시 `./gradlew ktlintCheck detekt --no-daemon`으로 검증

수정한 내용을 파일명:줄번호 형태로 보고하라.
```

### Agent 2: 코드 품질 개선

```
프롬프트:
대상 파일에서 아래 패턴을 찾아 직접 수정하라. 기능 변경 없이 품질만 개선한다.

체크리스트:
- `!!` (non-null assertion) → 안전한 대안으로 교체 (?.let, ?:, requireNotNull)
- 불필요한 중간 변수 제거 (바로 return 가능한 경우)
- scope 함수 3단계 이상 중첩 → 풀어서 작성
- 사용하지 않는 import 제거
- 빈 catch 블록 → 최소한 logger.warn 추가
- magic number → companion object 상수로 추출
- String concatenation in logger → 템플릿 리터럴 (`{ }`)

주의:
- 로직 변경 금지 — 리팩터링만 수행
- 테스트 파일에서는 !! 패턴만 수정
- 수정한 내용을 파일명:줄번호 형태로 보고하라
```

### Agent 3: CLAUDE.md 준수 확인 + 수정

```
프롬프트:
프로젝트 루트의 CLAUDE.md와 .claude/rules/ 디렉토리의 규칙을 읽고,
대상 파일이 규칙을 위반하는지 확인하라. 위반이 있으면 직접 수정하라.

주요 규칙:
- Service 간 직접 호출 금지 → Facade 패턴 (수정 불가 시 WARNING 보고)
- Controller → Facade만 호출 (Service 직접 호출 금지)
- Entity: BaseEntity 상속, var 프로퍼티, @SQLRestriction
- 트랜잭션: 클래스 @Transactional(readOnly=true), 쓰기 메서드 @Transactional
- 네이밍: {Domain}Controller, {Domain}Facade, {Domain}Service 등
- 테스트: BehaviorSpec, given/when/then 한글 서술

자동 수정 가능한 것은 수정하고, 구조 변경이 필요한 것은 WARNING으로 보고하라.
```

## 에이전트 완료 후

### 최종 검증

3개 에이전트 결과를 수집한 뒤:

```bash
./gradlew ktlintCheck detekt compileKotlin --no-daemon
```

컴파일 에러가 있으면 직접 수정한다.

### 결과 출력

```markdown
# /simplify 결과

## 대상
- 파일: N개
- 브랜치: {branch}

## 자동 수정 내역

### Lint (Agent 1)
| # | 파일 | 수정 내용 |
|---|------|----------|
| 1 | UserService.kt:15 | import 정리 |

### 코드 품질 (Agent 2)
| # | 파일 | 수정 내용 |
|---|------|----------|
| 1 | AuthService.kt:42 | !! → requireNotNull |

### CLAUDE.md 준수 (Agent 3)
| # | 파일 | 수정 내용 |
|---|------|----------|
| 1 | UserService.kt:8 | @Transactional(readOnly=true) 추가 |

## 수동 확인 필요 (WARNING)
- (자동 수정 불가한 항목만 나열)

## 최종 빌드
- ktlintCheck: ✅
- detekt: ✅
- compileKotlin: ✅

## 요약
- 자동 수정: X건
- 수동 확인 필요: Y건
```
