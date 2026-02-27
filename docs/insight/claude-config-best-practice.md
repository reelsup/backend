# Claude Code 프로젝트 설정 Best Practice

> 공식 문서(https://code.claude.com/docs/) 기반 정리

---

## 1. CLAUDE.md 계층 구조와 로딩 메커니즘

### 메모리 타입 우선순위 (낮은 것부터)

| 메모리 타입 | 위치 | 용도 | 공유 범위 |
|---|---|---|---|
| Managed policy | `/Library/Application Support/ClaudeCode/CLAUDE.md` | 조직 전체 정책 | 조직 전체 |
| User memory | `~/.claude/CLAUDE.md` | 개인 전역 설정 | 본인만 |
| Project memory | `./CLAUDE.md` 또는 `./.claude/CLAUDE.md` | 팀 공유 프로젝트 지시 | 팀 (소스 컨트롤) |
| Project rules | `./.claude/rules/*.md` | 모듈형 프로젝트 규칙 | 팀 (소스 컨트롤) |
| Project local | `./CLAUDE.local.md` | 개인 프로젝트별 설정 | 본인만 (자동 gitignore) |
| Auto memory | `~/.claude/projects/<project>/memory/` | Claude 자동 저장 | 본인만 |

### Ancestor / Descendant 로딩

- **Ancestor (상위)**: cwd에서 루트까지 재귀 탐색 → 모든 `CLAUDE.md` 세션 시작 시 즉시 로드
- **Descendant (하위)**: 하위 디렉토리의 `CLAUDE.md`는 해당 파일을 읽을 때 on-demand 로드
- **형제 디렉토리**: 로드되지 않음. 공유 규칙은 반드시 루트에 배치

### Import 문법

```markdown
@README.md
@docs/git-instructions.md
@~/.claude/my-project-instructions.md
```

- 상대 경로는 해당 파일 위치 기준
- 최대 5단계 재귀 import
- 코드 블록/인라인 코드 안의 `@`는 무시

---

## 2. .claude/ 디렉토리 공식 구조

```
.claude/
├── CLAUDE.md                  # 팀 공유 프로젝트 메모리
├── settings.json              # 팀 공유 프로젝트 설정
├── settings.local.json        # 개인 프로젝트 설정 (gitignored)
├── rules/                     # 모듈형 규칙 파일들 (자동 로드)
│   └── *.md
├── agents/                    # 프로젝트 서브에이전트
│   └── *.md
└── skills/                    # 프로젝트 스킬
    └── my-skill/
        ├── SKILL.md           # 진입점 (필수)
        └── reference.md       # 보조 파일
```

---

## 3. .claude/rules/ — paths 스코핑

### 기본 동작

- `paths` frontmatter **없음** → 무조건 로드 (모든 파일에 적용)
- `paths` frontmatter **있음** → 매칭 파일 작업 시에만 적용

### 문법 (표준 glob)

```markdown
---
paths:
  - "src/**/*.kt"
  - "src/**/*.kts"
---

# Kotlin 코딩 규칙
```

| 패턴 | 매칭 대상 |
|---|---|
| `**/*.kt` | 모든 디렉토리의 Kotlin 파일 |
| `src/**/*` | src/ 하위 모든 파일 |
| `infra/**/*.tf` | infra/ 하위 Terraform 파일 |
| `*.md` | 루트의 Markdown 파일만 |

### 하위 디렉토리 구조화

```
.claude/rules/
├── backend/
│   ├── architecture.md
│   └── testing.md
├── infra/
│   └── terraform.md
└── general.md
```

모든 `.md` 파일이 재귀 탐색됨.

---

## 4. .claude/agents/ — 서브에이전트

### 포맷: YAML frontmatter + Markdown body

```markdown
---
name: code-reviewer
description: Reviews code for quality and best practices
tools: Read, Glob, Grep
model: sonnet
---

You are a code reviewer. Analyze the code and provide
specific, actionable feedback.
```

### 지원 frontmatter 필드

| 필드 | 필수 | 설명 |
|---|---|---|
| `name` | Yes | 고유 식별자 (소문자, 하이픈) |
| `description` | Yes | 언제 위임할지 설명 |
| `tools` | No | 허용 도구 목록 (생략 시 모두 상속) |
| `disallowedTools` | No | 거부할 도구 목록 |
| `model` | No | `sonnet`, `opus`, `haiku`, `inherit` |
| `permissionMode` | No | `default`, `acceptEdits`, `dontAsk`, `bypassPermissions`, `plan` |
| `maxTurns` | No | 최대 에이전틱 턴 수 |
| `skills` | No | 시작 시 주입할 스킬 목록 |
| `memory` | No | `user`, `project`, `local` |
| `background` | No | `true`면 백그라운드 실행 |
| `isolation` | No | `worktree`면 별도 git worktree |

---

## 5. .claude/skills/ — 스킬

### 디렉토리 구조

```
my-skill/
├── SKILL.md           # 메인 지시사항 (필수)
├── reference.md       # 상세 참조 파일
└── scripts/
    └── validate.sh
```

### SKILL.md 포맷

```yaml
---
name: fix-issue
description: Fix a GitHub issue
disable-model-invocation: true
allowed-tools: Read, Grep, Glob, Bash
---

Fix GitHub issue $ARGUMENTS following our coding standards.
```

### 주요 frontmatter 필드

| 필드 | 설명 |
|---|---|
| `name` | 표시 이름 (생략 시 디렉토리명) |
| `description` | 용도 설명 (자동 호출 판단에 사용) |
| `disable-model-invocation` | `true`면 사용자만 호출 가능 |
| `user-invocable` | `false`면 `/` 메뉴에서 숨김 |
| `allowed-tools` | 허용 도구 |
| `context` | `fork`면 서브에이전트에서 실행 |
| `agent` | `context: fork` 시 에이전트 타입 |

### 동적 컨텍스트 주입

```markdown
- PR diff: !`gh pr diff`
```

`` !`command` `` 문법으로 셸 명령 결과를 삽입.

### 변수

| 변수 | 설명 |
|---|---|
| `$ARGUMENTS` | 호출 시 전달된 모든 인자 |
| `$ARGUMENTS[N]` / `$N` | N번째 인자 (0-based) |

---

## 6. Hooks 설정

### settings.json 내 형식

```json
{
  "hooks": {
    "PostToolUse": [
      {
        "matcher": "Edit|Write",
        "hooks": [
          {
            "type": "command",
            "command": ".claude/hooks/lint.sh",
            "timeout": 600
          }
        ]
      }
    ]
  }
}
```

### Hook 이벤트

| 이벤트 | 발생 시점 | matcher 대상 |
|---|---|---|
| `SessionStart` | 세션 시작/재개 | `startup`, `resume` |
| `UserPromptSubmit` | 프롬프트 제출 시 | - |
| `PreToolUse` | 도구 실행 전 (차단 가능) | 도구 이름 |
| `PostToolUse` | 도구 실행 성공 후 | 도구 이름 |
| `PostToolUseFailure` | 도구 실행 실패 후 | 도구 이름 |
| `Notification` | 알림 전송 시 | 알림 타입 |
| `Stop` | Claude 응답 완료 | - |

### Matcher

정규식 패턴: `"Bash"`, `"Edit|Write"`, `"mcp__memory__.*"`

### Exit Code (command 타입, PreToolUse)

| Exit code | 의미 |
|---|---|
| 0 | 허용 |
| 2 | 차단 (도구 실행 거부) |
| 그 외 | 에러 |

---

## 7. Permissions 설정

### 기본 구조

```json
{
  "permissions": {
    "allow": [
      "Bash(npm run *)",
      "Read",
      "Edit(/src/**/*.ts)"
    ],
    "deny": [
      "Bash(git push *)",
      "Read(./.env)"
    ]
  }
}
```

### 평가 순서

**deny → ask → allow** (첫 번째 매칭 승리)

### 도구별 문법

| 도구 | 예시 |
|---|---|
| Bash | `Bash(./gradlew *)`, `Bash(docker *)` |
| Read/Edit | `Edit(/src/**/*.kt)` — gitignore 스펙 glob |
| WebFetch | `WebFetch(domain:example.com)` |
| MCP | `mcp__puppeteer__puppeteer_navigate` |
| Task | `Task(Explore)` |

---

## 8. 멀티모듈/모노레포 Best Practice

### 구조 예시

```
monorepo/
├── CLAUDE.md                    # 공통 규칙
├── .claude/
│   ├── settings.json
│   └── rules/
│       ├── general.md           # 무조건 로드
│       └── kotlin.md            # paths: ["**/*.kt"]
├── modules/
│   ├── api/
│   │   └── CLAUDE.md            # API 모듈 고유 규칙
│   └── domain/
│       └── CLAUDE.md            # Domain 모듈 고유 규칙
└── infra/
    └── CLAUDE.md                # Terraform 고유 규칙
```

### 핵심 원칙

1. **CLAUDE.md는 간결하게** — 구체적이고 짧은 지시가 효과적
2. **rules는 주제당 하나** — 서술적 파일명 사용
3. **SKILL.md는 500줄 이하** — 상세 내용은 별도 파일로 `@` import
4. **공통 규칙은 루트에** — 형제 디렉토리는 서로 로드 불가
5. **paths 스코핑 활용** — 특정 파일 타입에만 적용되는 규칙에 사용
6. **주기적 리뷰** — 프로젝트 변화에 맞게 업데이트

### 콘텐츠 분리 기준

| 루트에 넣을 것 | 모듈별에 넣을 것 |
|---|---|
| 프로젝트 구조 맵 | 모듈 고유 아키텍처 |
| 공통 강제 규칙 | 모듈 실행/검증 명령어 |
| Git 워크플로우 | 모듈 고유 환경변수 |
| 공통 실행 명령어 | 운영 주의사항 |
