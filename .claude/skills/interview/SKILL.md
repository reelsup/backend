---
name: interview
description: "Feature implementation interview — Claude asks structured questions to clarify requirements, edge cases, and tradeoffs before writing a SPEC.md. Use before /implement for non-trivial features."
argument-hint: "[feature name or brief description]"
allowed-tools: Read, Write, Grep, Glob
---

# /interview — 피처 요구사항 인터뷰

$ARGUMENTS에 구현할 피처의 이름 또는 간단한 설명을 전달받는다.

핵심 원칙: **구현 전에 모호함을 제거한다.** 뻔한 질문은 하지 않고, 사용자가 놓쳤을 가능성이 있는 기술적 결정, edge case, 트레이드오프에 집중한다.

---

## Phase 1: 컨텍스트 수집

### 1-1. 기존 코드 스캔

$ARGUMENTS와 관련된 기존 코드를 탐색한다:

```bash
# 관련 도메인 코드 확인
ls api/src/main/kotlin/com/reelsup/api/*/
# 기존 패턴 확인 (Entity, Service, Controller 등)
```

- 관련 Entity, Service, Controller가 이미 존재하는지
- 재사용 가능한 기존 컴포넌트가 있는지
- 기존 코드와의 의존 관계

### 1-2. 관련 문서 확인

```bash
# 기존 spec, 아키텍처 문서, FE 가이드 확인
ls docs/spec/ docs/architecture/ docs/for-fe/
```

---

## Phase 2: 인터뷰

AskUserQuestion 도구를 사용하여 **1~3개씩** 질문한다.
한 번에 너무 많은 질문을 던지지 않는다.

### 인터뷰 카테고리

아래 카테고리를 **모두 커버할 필요는 없다.** 피처의 성격에 따라 관련 있는 것만 선별한다.

#### A. 기능 범위

- 어떤 사용자/역할이 이 기능을 사용하는가?
- CRUD 중 어떤 범위인가?
- MVP 범위는 어디까지인가? (향후 확장 예정인 부분이 있는가?)

#### B. API 계약

- 엔드포인트 경로, HTTP 메서드
- 요청/응답 필드 중 nullable인 것
- 페이지네이션, 정렬, 필터링이 필요한가?
- 인증/인가 요구사항 (누구나 접근? 본인만? 관리자?)

#### C. 비즈니스 규칙 + Edge Case

- 유효성 검증 규칙 (최소/최대, 형식, 중복 검사 등)
- 동시성 이슈가 발생할 수 있는가?
- soft delete 대상인가?
- 실패 시 에러 코드는 기존 것을 재사용하는가, 새로 추가하는가?

#### D. 외부 연동

- 외부 API, SDK, 서드파티 서비스가 필요한가?
- 비동기 처리가 필요한가? (이벤트, 큐, 배치)
- 파일 업로드/다운로드가 있는가?

#### E. 테스트 전략

- 필수 테스트 시나리오 (사용자가 반드시 검증하고 싶은 것)
- E2E 테스트가 필요한가?
- 외부 연동이 있으면 mock 전략은?

### 인터뷰 진행 규칙

1. Phase 1에서 파악한 기존 코드 기반으로 구체적 질문을 구성한다
2. 사용자의 답변에서 새로운 모호함이 발견되면 즉시 후속 질문한다
3. 코드베이스에서 답을 유추할 수 있는 질문은 하지 않는다 (예: "Kotest 사용하나요?" — 이미 알고 있음)
4. 모든 카테고리를 다 물어봐야 하는 것은 아니다. **해당 피처에 모호한 부분만** 질문한다
5. 사용자가 "나머지는 알아서 결정해"라고 하면 best practice 기준으로 결정하고 spec에 명시한다

---

## Phase 3: SPEC.md 생성

인터뷰가 충분히 진행되면 spec 문서를 작성한다.

### 파일 위치

`docs/spec/SPEC-{feature-name}.md`

(feature-name은 kebab-case, 예: `kakao-oauth`, `video-upload`, `user-profile-image`)

### SPEC.md 템플릿

```markdown
# {Feature Name} Spec

## 개요
한 문장 요약.

## 배경
이 피처가 필요한 이유. (간결하게)

## 기능 범위

### 포함
- (구현할 것)

### 제외 (향후)
- (이번에 하지 않는 것)

## API 설계

### {METHOD} /api/v1/{path}

**Request**
| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|

**Response**
| 필드 | 타입 | 설명 |
|------|------|------|

**에러**
| code | 상황 |
|------|------|

## 비즈니스 규칙
1. (규칙 나열)

## 데이터 모델 변경
- 새 Entity / 기존 Entity 수정 / 마이그레이션 필요 여부

## 에러 코드
| code | title | message | HTTP |
|------|-------|---------|------|
(신규 추가 또는 기존 재사용 명시)

## 테스트 시나리오
- [ ] (성공 케이스)
- [ ] (실패 케이스)
- [ ] (edge case)

## 파일 변경 예상
| 파일 | 작업 (생성/수정) | 설명 |
|------|-----------------|------|

## 미결 사항
- (인터뷰에서 결정되지 않은 것, 있으면)
```

---

## Phase 4: 사용자 확인

SPEC.md를 작성한 후 사용자에게 보여주고 확인을 받는다.

```
SPEC 작성 완료: docs/spec/SPEC-{feature-name}.md

요약:
- 엔드포인트: N개
- 새 Entity: M개
- 에러 코드: K개 (신규 X, 재사용 Y)
- 테스트 시나리오: T개

확인 후 `/implement docs/spec/SPEC-{feature-name}.md`로 구현을 시작할 수 있습니다.
```
