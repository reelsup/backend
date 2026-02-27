# Claude Code Skills Best Practice

> 공식 문서(code.claude.com/docs/en/skills, platform.claude.com) 및 커뮤니티 기반 정리

---

## 1. SKILL.md 구조

### 디렉토리 레이아웃

```
my-skill/
├── SKILL.md              # 진입점 (필수, 500줄 이하)
├── reference.md          # 상세 레퍼런스 (@import로 참조)
├── examples.md           # 사용 예시
└── scripts/
    └── helper.sh         # 실행 스크립트
```

### YAML Frontmatter 전체 옵션

```yaml
---
name: my-skill                          # 소문자/숫자/하이픈 (생략 시 디렉토리명)
description: "무엇을 하는지 + 언제 사용하는지"   # 3인칭, max 1024자
argument-hint: "[issue-number]"         # 자동완성 시 힌트
disable-model-invocation: true          # true = 사용자 수동 호출만 허용
user-invocable: false                   # false = 슬래시 메뉴에서 숨김
allowed-tools: Read, Grep, Bash(git *)  # 자동 승인 도구
model: haiku                            # 특정 모델 지정
context: fork                           # subagent로 격리 실행
agent: Explore                          # context:fork 시 agent 타입
---
```

---

## 2. description 작성 (가장 중요)

description의 품질이 자동 호출 정확도를 결정한다.

### Do

```yaml
# 3인칭 + "무엇" + "언제"
description: "Analyzes git diffs and generates Conventional Commits messages. Use when the user asks for help writing commit messages or reviewing staged changes."
```

### Don't

```yaml
description: "Helps with commits"              # 너무 모호
description: "I help you commit"               # 1인칭 금지
description: "You can use this for commits"    # 2인칭 금지
```

### 측정 효과

- 기본 description: ~20% 자동 활성화율
- 최적화된 description: ~50%
- 예시 포함: ~72-90%

---

## 3. 동적 컨텍스트 주입

`` !`command` `` 문법으로 스킬 로드 시 셸 명령 결과를 인라인 삽입한다.
Claude가 명령을 실행하는 것이 아니라, **전처리**로 결과가 대체된다.

### 실전 예시

```markdown
## 현재 브랜치 컨텍스트
- 브랜치: !`git branch --show-current`
- 변경 파일: !`git diff --name-only HEAD~1`
- PR 정보: !`gh pr view`
- PR diff: !`gh pr diff`
```

### 유용한 패턴

| 용도 | 명령 |
|------|------|
| 변경 파일 목록 | `` !`git diff --name-only` `` |
| 최근 커밋 | `` !`git log --oneline -10` `` |
| PR diff | `` !`gh pr diff` `` |
| 현재 브랜치 | `` !`git branch --show-current` `` |
| 환경 정보 | `` !`java --version 2>&1` `` |
| Docker 상태 | `` !`docker compose ps 2>/dev/null` `` |

---

## 4. $ARGUMENTS 활용

### 변수 체계

| 변수 | 설명 |
|------|------|
| `$ARGUMENTS` | 모든 인자 (문자열) |
| `$ARGUMENTS[0]` 또는 `$0` | 첫 번째 인자 |
| `$ARGUMENTS[1]` 또는 `$1` | 두 번째 인자 |

### 인자 힌트

```yaml
argument-hint: "[domain-name]"              # /implement user
argument-hint: "[file-or-directory]"        # /code-review api/src/
argument-hint: "[controller-name]"          # /api-docs UserController
```

### 에러 처리 패턴

인자 검증은 스킬 본문에서 명시:

```markdown
$ARGUMENTS가 비어있으면:
- 사용자에게 대상을 물어본다.
- 기본값으로 최근 변경사항(git diff)을 사용한다.
```

---

## 5. context: fork vs 메인 컨텍스트

### 판단 기준

| 특성 | 메인 컨텍스트 | `context: fork` |
|------|-------------|-----------------|
| 대화 히스토리 | 접근 가능 | 접근 불가 |
| subagent 생성 | Task 도구 가능 | **불가능** |
| 결과 반환 | 인라인 | 요약본 반환 |
| 컨텍스트 오염 | 있음 | 격리됨 |

### 사용 시기

```
context: fork를 쓸 때:
- 대량 출력 작업 (테스트 실행, 로그 분석)
- 독립 실행 태스크 (명확한 입력 → 출력)
- 메인 컨텍스트 보호가 필요한 탐색

메인 컨텍스트를 쓸 때:
- 지식/컨벤션 주입 (스타일 가이드)
- 대화 히스토리에 의존하는 작업
- subagent 위임이 필요한 오케스트레이터
```

**주의**: `context: fork` 스킬에 "이 규칙을 따라라" 같은 가이드라인만 있고 실행 가능한 태스크가 없으면, subagent가 할 일 없이 종료된다.

---

## 6. disable-model-invocation vs user-invocable

| 설정 | 사용자 호출 | Claude 자동 호출 | 사용 시기 |
|------|-----------|-----------------|----------|
| 기본값 | ✅ | ✅ | 일반 스킬 |
| `disable-model-invocation: true` | ✅ | ❌ | 사이드이펙트 있는 작업 (배포, 메시지, DB 변경) |
| `user-invocable: false` | ❌ | ✅ | 배경 지식 주입 (사용자 직접 호출 무의미) |

---

## 7. Agents 위임 패턴

### 사용 가능한 내장 Agent 타입

| Agent | 모델 | 도구 | 사용 시점 |
|-------|------|------|----------|
| `Explore` | Haiku | 읽기 전용 | 코드 탐색, 파일 검색 |
| `Plan` | inherit | 읽기 전용 | 계획 수립, 리서치 |
| `general-purpose` | inherit | 전체 | 복잡한 다단계 작업 |
| 커스텀 | 설정 가능 | 설정 가능 | `.claude/agents/`의 에이전트 |

### Agent에 Skills 주입

```yaml
# .claude/agents/api-developer.md
---
name: api-developer
skills:
  - api-conventions       # 스킬 내용이 에이전트 컨텍스트에 자동 주입
  - error-handling-patterns
---
```

---

## 8. Reference 파일 설계

### Progressive Disclosure (점진적 공개)

```markdown
# SKILL.md (500줄 이하)

## 핵심 사용법
간단한 핵심만.

## 상세 정보
- API 레퍼런스: @reference/api.md
- 사용 예시: @reference/examples.md
```

Claude는 필요할 때만 참조 파일을 읽으므로 컨텍스트 토큰 절약.

### 긴 레퍼런스 파일의 목차

```markdown
# API Reference (200줄)

## Contents
- Authentication
- Core methods (CRUD)
- Error handling
- Code examples

## Authentication
...
```

`head -100` 프리뷰로도 전체 범위를 파악할 수 있게 목차 제공.

---

## 9. 안티패턴 (피할 것)

### YAML

```yaml
# BAD: 멀티라인 지시어 (파싱 오류 가능)
description: >-
  This skill...

# GOOD: 따옴표 감싸기
description: "This skill processes X when the user asks about Y."
```

### 선택지 과다

```markdown
# BAD: 선택지를 과하게 제공
"You can use pypdf, or pdfplumber, or PyMuPDF, or..."

# GOOD: 하나를 확정
"Use pdfplumber. 스캔된 PDF에는 pdf2image를 사용한다."
```

### 깊은 중첩 참조

```
# BAD: 3단계 이상 중첩
SKILL.md → advanced.md → details.md → actual_info.md

# GOOD: 최대 1단계
SKILL.md → reference.md
SKILL.md → examples.md
```

### 시간 민감 정보

```markdown
# BAD
"2025년 8월 이전에는 구 API를 사용. 이후에는 신 API."

# GOOD: 현재 기준만 기술
"신 API를 사용한다."
```

---

## 10. 의사결정 가이드

```
Q: 사이드이펙트 있음? (배포, 메시지 전송, DB 변경)
  → disable-model-invocation: true

Q: 사용자가 직접 호출할 의미 없는 배경 지식?
  → user-invocable: false

Q: 독립 실행 태스크? (메인 컨텍스트 오염 불필요)
  → context: fork + agent: Explore (읽기) 또는 general-purpose (전체)

Q: subagent 위임이 필요한 오케스트레이터?
  → 메인 컨텍스트에서 실행 (context: fork에서는 Task 사용 불가)

Q: 500줄 초과?
  → SKILL.md는 개요만, 나머지는 reference 파일로 분리
```
