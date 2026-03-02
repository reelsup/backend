# .claude/skills 아키텍처

> Part 6 구현 완료 (2026.02.27)

---

## 디렉토리 구조

```
.claude/skills/
├── interview/           # /interview — 피처 요구사항 인터뷰 → SPEC.md 생성
│   └── SKILL.md
├── implement/           # /implement — 기능 구현 오케스트레이터
│   └── SKILL.md
├── simplify/            # /simplify — PR 전 코드 정리 (병렬)
│   └── SKILL.md
├── code-review/         # /code-review — 코드 리뷰 통합
│   └── SKILL.md
├── api-docs/            # /api-docs — API 문서화 검증
│   └── SKILL.md
└── gradle-review/       # /gradle-review — Gradle Best Practice 검증 (기존)
    └── SKILL.md
```

---

## 스킬 설계 전략

### 역할 분담

| 스킬 | 유형 | 에이전트 활용 |
|------|------|-------------|
| `/interview` | **요구사항 인터뷰** | 자체 수행 (읽기 + SPEC.md 작성) |
| `/implement` | **오케스트레이터** | feature-impl, test-runner, impl-reviewer, senior-reviewer 위임 |
| `/simplify` | **자동 수정** | 3개 병렬 에이전트 (lint, 품질, 준수) — 직접 코드 수정 |
| `/code-review` | **통합 검증** | test-runner, impl-reviewer, senior-reviewer 위임 |
| `/api-docs` | **단독 검증** | 자체 수행 (읽기 전용) |
| `/gradle-review` | **단독 검증** | 자체 수행 (읽기 전용) |

### 도구 권한

| 스킬 | Write/Edit | Task | 근거 |
|------|-----------|------|------|
| interview | Write만 | ❌ | SPEC.md 작성만, 코드 수정 없음 |
| implement | ✅ | ✅ | 코드 작성 + 에이전트 위임 |
| simplify | ✅ | ✅ | 코드 자동 수정 + 에이전트 위임 |
| code-review | ❌ | ✅ | 읽기 전용 + 에이전트 위임 |
| api-docs | ❌ | ❌ | 읽기 전용, 단독 검증 |
| gradle-review | ❌ | ❌ | 읽기 전용, 단독 검증 |

---

## 스킬별 상세

### /interview — 피처 요구사항 인터뷰

4단계 워크플로우:

```
Phase 1: 컨텍스트 수집 — 기존 코드 스캔 + 관련 문서 확인
Phase 2: 인터뷰 — AskUserQuestion으로 모호한 점 해소 (1~3개씩)
Phase 3: SPEC.md 생성 — docs/spec/SPEC-{feature-name}.md 작성
Phase 4: 사용자 확인 — spec 요약 → 승인 → /implement로 연결
```

핵심 설계:
- **뻔한 질문 금지**: 코드베이스에서 유추 가능한 것은 묻지 않음
- **카테고리 선별**: 기능 범위, API 계약, 비즈니스 규칙, 외부 연동, 테스트 전략 중 해당되는 것만
- **SPEC.md → /implement 연결**: `/interview`로 생성한 spec을 `/implement`의 입력으로 사용
- **도구 권한**: Read, Write, Grep, Glob만 (코드 수정 없음, SPEC.md 작성만)

### /implement (148줄) — 구현 오케스트레이터

4단계 워크플로우:

```
Phase 1: 분석 — 요구사항 파악 + 기존 코드 스캔 + 영향 범위
Phase 2: 계획 — 태스크 분해 + 테스트 시나리오 → Sync Point ①
Phase 3: 구현 — feature-impl 에이전트 (병렬 가능)
Phase 4: 검증 — test-runner + impl-reviewer + senior-reviewer → Sync Point ②
```

핵심 설계:
- **Sync Point 2개**: 계획 승인(①), 최종 확인(②) — 사용자 컨트롤 보장
- **파일 소유권**: 하나의 에이전트가 하나의 파일 소유 (충돌 방지)
- **구현 순서**: Entity → Repository → Service → Facade → Controller

### /simplify — PR 전 코드 정리

3개 에이전트를 **병렬** 실행하여 코드를 직접 수정:

```
Agent 1: Lint — ktlintFormat + detekt 경고 자동 수정
Agent 2: 코드 품질 — !! 제거, import 정리, magic number 추출 등
Agent 3: CLAUDE.md 준수 — 규칙 위반 자동 수정 (구조 변경은 WARNING 보고)
```

- `/code-review`와의 차이: review는 **보고만**, simplify는 **직접 수정**
- 최종 검증: `ktlintCheck + detekt + compileKotlin`
- 사용 시점: 코드 변경 완료 → `/simplify` → `/code-review` → 커밋

### /code-review (95줄) — 코드 리뷰 통합

3개 에이전트를 순차 실행:

```
Step 1: test-runner — ktlintCheck + detekt + compileKotlin + test
Step 2: impl-reviewer — rules 준수 (7개 항목)
Step 3: senior-reviewer — 설계 품질 (CRITICAL/WARNING/INFO)
```

- `$ARGUMENTS`로 특정 파일/디렉토리 지정 가능
- 인자 없으면 `git diff` 기반 최근 변경사항 대상

### /api-docs (129줄) — API 문서화 검증

SpringDoc 어노테이션 완성도 검사:

| 레벨 | 검증 항목 |
|------|----------|
| 클래스 | `@Tag(name, description)` |
| 메서드 | `@Operation(summary, description)`, `@ApiResponse` |
| DTO | `@Schema(description, example)` |

- grep 기반 자동 검증 스크립트 내장
- 엔드포인트별 문서화 상태 테이블 출력

### /gradle-review (96줄) — Gradle Best Practice (기존)

10개 Do/Don't 체크리스트:
- Task 등록, 의존성 스코프, 버전 관리, 저장소 선언, Convention Plugin 등
- `@docs/insight/gradle-best-practice.md` 참조

---

## 호출 방법

```bash
# 슬래시 커맨드로 호출
/interview 카카오 소셜 로그인 추가
/implement docs/spec/SPEC-kakao-oauth.md
/simplify
/simplify api/src/main/kotlin/com/reelsup/api/user/
/code-review api/src/main/kotlin/com/reelsup/api/user/
/api-docs UserController
/gradle-review
```

---

## 검증 결과

- [x] 6개 스킬 생성 (interview, implement, simplify, code-review, api-docs, gradle-review)
- [x] YAML frontmatter 공식 필드만 사용 (name, description, argument-hint, allowed-tools)
- [x] implement/code-review: Task tool로 에이전트 위임 (disable-model-invocation 미사용)
- [x] api-docs/gradle-review: 읽기 전용 단독 검증
- [x] 비공식 필드(context, agent) 제거 완료
