---
name: code-review
description: "Runs a comprehensive code review pipeline: build verification, rules compliance check, and senior design review. Use when the user asks for code review or wants to verify code quality."
argument-hint: "[file or directory path]"
allowed-tools: Read, Bash, Grep, Glob, Task
---

# /code-review — 코드 리뷰

$ARGUMENTS가 지정되면 해당 파일/디렉토리를 대상으로, 없으면 최근 변경사항을 대상으로 리뷰한다.

## 현재 컨텍스트

- 현재 브랜치: !`git branch --show-current`
- 변경 파일: !`git diff --name-only HEAD~1 2>/dev/null || echo "(no commits)"`

## Step 1: 빌드 검증

test-runner 에이전트로 자동 빌드 검증:

```
Task(subagent_type="test-runner", prompt="전체 빌드 검증")
```

실행 순서: ktlintCheck → detekt → compileKotlin → test

## Step 2: 규칙 준수 검증

impl-reviewer 에이전트로 rules 준수 검증:

```
Task(subagent_type="impl-reviewer", prompt="변경된 코드의 규칙 준수 검증")
```

검증 항목:
- 아키텍처 패턴 (Facade, 레이어 의존성)
- RFC 9457 에러 처리
- Entity 규칙 (var, BaseEntity, Soft Delete)
- 네이밍 컨벤션
- 테스트 존재 여부
- 코딩 컨벤션 (!! 금지)
- 트랜잭션 패턴

## Step 3: 설계 리뷰

senior-reviewer 에이전트로 설계 품질 리뷰:

```
Task(subagent_type="senior-reviewer", prompt="변경된 코드의 설계 품질 리뷰")
```

체크리스트:
- 트랜잭션 경계
- N+1 쿼리
- 보안 취약점
- 동시성 이슈
- 엣지케이스

## 출력 형식

```markdown
# 코드 리뷰 결과

## 대상
- 파일: N개
- 변경: +X줄 / -Y줄

## 1. 빌드 검증
| Step | 결과 |
|------|------|
| ktlintCheck | ✅ |
| detekt | ✅ |
| compileKotlin | ✅ |
| test | ✅ |

## 2. 규칙 준수 (impl-reviewer)
- 위반: N건 (CRITICAL: X, WARNING: Y)
- (위반 상세 테이블)

## 3. 설계 리뷰 (senior-reviewer)
- CRITICAL: N건
- WARNING: N건
- INFO: N건
- (상세 내용)

## 종합
- 빌드: ✅ PASS
- 규칙 준수: ✅ PASS / ❌ N건 위반
- 설계: ✅ PASS / ⚠️ N건 주의
```
