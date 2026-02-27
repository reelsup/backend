---
name: implement
description: "Orchestrates feature implementation through 4 phases: analyze, plan, implement, verify. Use when the user asks to implement a new feature, API endpoint, or domain functionality."
argument-hint: "[feature description or spec]"
allowed-tools: Read, Write, Edit, Bash, Grep, Glob, Task
---

# /implement — 기능 구현 오케스트레이터

$ARGUMENTS에 구현할 기능의 기획서, 요구사항, 또는 설명을 전달받는다.

---

## Phase 1: 분석

### 1-1. 요구사항 파악

$ARGUMENTS에서 구현 범위를 파악한다:
- 어떤 도메인인가? (User, Video, Order 등)
- CRUD 중 어떤 기능인가?
- 비즈니스 규칙은 무엇인가?
- 외부 연동이 필요한가?

### 1-2. 기존 코드 스캔

관련 파일을 탐색한다:

```bash
# 도메인 관련 기존 코드 확인
find api/src -type f -name "*.kt" | head -50
find common/src -type f -name "*.kt" | head -50

# 기존 패턴 확인 (이미 구현된 도메인 참고)
ls api/src/main/kotlin/com/reelsup/api/*/
```

### 1-3. 영향 범위 분석

- 신규 파일 목록
- 수정 파일 목록
- 관련 모듈 (api, common, batch)

---

## Phase 2: 계획

### 2-1. 태스크 분해

구현 순서에 따라 태스크를 분해한다:

```
1. Entity 생성 (common 또는 api 모듈)
2. Repository 인터페이스 (+ Kotlin JDSL 커스텀 쿼리)
3. Service 클래스 + 단위 테스트 (TDD)
4. Facade 클래스 (여러 Service 조합 시)
5. DTO (Request, Response)
6. Controller + 통합 테스트
7. 예외 클래스 + ErrorCode 추가
```

### 2-2. 테스트 시나리오 추출

각 Service/Facade 메서드별:
- 성공 케이스
- 실패 케이스 (예외 발생)
- 엣지 케이스 (빈 값, 중복 등)

### 2-3. 파일별 변경 범위

| 파일 | 작업 | 소유 에이전트 |
|------|------|-------------|
| (파일 목록) | 생성/수정 | feature-impl-1 / 2 |

### → Sync Point ① — 사용자 승인

위 계획을 사용자에게 보여주고 승인을 받는다. 승인 전에는 구현하지 않는다.

```
계획을 확인해주세요:
- 생성할 파일: N개
- 테스트 시나리오: M개
- 예상 변경 범위: (요약)

진행할까요?
```

---

## Phase 3: 구현

### 3-1. 에이전트 위임

독립적인 태스크는 feature-impl 에이전트를 병렬로 실행한다:

```
Task(subagent_type="feature-impl", prompt="User Entity + Repository 구현")
Task(subagent_type="feature-impl", prompt="User Service + 단위 테스트 구현")
```

**파일 소유권 규칙**: 하나의 에이전트가 하나의 파일을 소유한다. 여러 에이전트가 같은 파일을 동시에 수정하지 않도록 태스크를 분리한다.

### 3-2. 순차 구현 (단일 에이전트)

태스크가 적거나 의존성이 강한 경우 직접 구현한다:
- Entity → Repository → Service(테스트) → Facade → Controller(테스트)
- TDD 사이클: RED → GREEN → REFACTOR

---

## Phase 4: 검증

### 4-1. 빌드 검증 (test-runner)

```
Task(subagent_type="test-runner", prompt="전체 빌드 검증")
```

- ktlintCheck → detekt → compileKotlin → test
- 실패 시 수정 후 재실행

### 4-2. 규칙 준수 검증 (impl-reviewer)

```
Task(subagent_type="impl-reviewer", prompt="구현 규칙 준수 검증")
```

- Facade 패턴, 네이밍, RFC 9457 에러 처리, 테스트 존재 등

### 4-3. 설계 리뷰 (senior-reviewer)

```
Task(subagent_type="senior-reviewer", prompt="최근 변경사항 설계 리뷰")
```

- 트랜잭션, N+1, 보안, 동시성 등

### → Sync Point ② — 최종 확인

모든 검증 결과를 사용자에게 보고한다:

```
구현 완료:
- 생성/수정 파일: N개
- 테스트: M개 (전체 통과)
- impl-reviewer: 위반 0건
- senior-reviewer: CRITICAL 0건, WARNING N건

최종 확인해주세요.
```
