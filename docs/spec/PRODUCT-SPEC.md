# ReelsUp 제품 기획서

> Notion 1차 기획 + FE 코드 분석 기반 정리 (2026.03.01)
> 1차 기능 완성 후 결제 시스템 도입 예정

---

## 서비스 개요

인스타그램 릴스 업로드를 도와주는 앱.
사진/영상을 업로드하고, 썸네일을 자동 추출 + AI로 커스터마이징한 뒤, 인스타그램에 자동/예약 게시할 수 있다.

---

## 유저 플로우

### 메인 플로우 (전체)

```mermaid
flowchart TD
    START((앱 실행)) --> LOGIN_CHECK{로그인 여부}
    LOGIN_CHECK -->|미로그인| LOGIN[소셜 로그인]
    LOGIN_CHECK -->|로그인됨| HOME

    LOGIN -->|Google / Apple| HOME[홈 대시보드]
    LOGIN -->|Instagram| IG_AUTO[인스타 자동 연결] --> HOME

    HOME --> IG_CHECK{인스타 연결 여부}
    IG_CHECK -->|미연결| CONNECT_IG[인스타 계정 연결]
    CONNECT_IG --> HOME
    IG_CHECK -->|연결됨| UPLOAD_CHOICE

    HOME --> UPLOAD_CHOICE{업로드 유형}
    UPLOAD_CHOICE -->|영상| VIDEO_UPLOAD[영상 선택]
    UPLOAD_CHOICE -->|사진| PHOTO_UPLOAD[사진 선택]

    HOME --> LIBRARY_TAB[보관함]
    HOME --> PROFILE_TAB[마이페이지]
```

### 콘텐츠 제작 플로우 (영상)

```mermaid
flowchart TD
    VIDEO[영상 선택] --> THUMB_EXTRACT[썸네일 자동 추출]
    THUMB_EXTRACT --> THUMB_SELECT[썸네일 선택\n추천 컷 or 직접 선택]
    THUMB_SELECT --> EDITOR_CHOICE{에디터 진입?}

    EDITOR_CHOICE -->|예| EDITOR["썸네일 에디터\n텍스트 / 스티커 / AI 제안"]
    EDITOR_CHOICE -->|건너뛰기| PREVIEW

    EDITOR --> SAVE_CHOICE{다음 동작}
    SAVE_CHOICE -->|미리보기| PREVIEW["게시 미리보기\n캡션 입력, 영상 재생"]
    SAVE_CHOICE -->|임시저장| DRAFT["임시저장 - 보관함"]

    PREVIEW --> BACK_EDIT{수정?}
    BACK_EDIT -->|예| EDITOR
    BACK_EDIT -->|아니오| PUBLISH_CHOICE{게시 방식}

    PUBLISH_CHOICE -->|즉시| PUBLISH_NOW[인스타 즉시 게시]
    PUBLISH_CHOICE -->|예약| SCHEDULE["예약 설정 - 보관함"]

    PUBLISH_NOW --> DONE["완료 - 보관함 히스토리"]
    SCHEDULE --> DONE_SCHEDULE["예약 등록 - 보관함 예약 목록"]
```

### 콘텐츠 제작 플로우 (사진/썸네일 단독)

```mermaid
flowchart TD
    PHOTO[사진 선택] --> EDITOR["썸네일 에디터\n텍스트 / 스티커 / AI 제안"]

    EDITOR --> SAVE_CHOICE{다음 동작}
    SAVE_CHOICE -->|미리보기| PREVIEW["게시 미리보기\n캡션 입력"]
    SAVE_CHOICE -->|임시저장| DRAFT["임시저장 - 보관함"]

    PREVIEW --> BACK_EDIT{수정?}
    BACK_EDIT -->|예| EDITOR
    BACK_EDIT -->|아니오| PUBLISH_CHOICE{게시 방식}

    PUBLISH_CHOICE -->|즉시| PUBLISH_NOW[인스타 즉시 게시]
    PUBLISH_CHOICE -->|예약| SCHEDULE["예약 설정 - 보관함"]

    PUBLISH_NOW --> DONE["완료 - 보관함 히스토리"]
    SCHEDULE --> DONE_SCHEDULE["예약 등록 - 보관함 예약 목록"]
```

### 보관함 플로우

```mermaid
flowchart TD
    LIB[보관함] --> TAB{탭 선택}

    TAB -->|히스토리| HISTORY[업로드 완료 목록]
    HISTORY --> H_ACTION{동작}
    H_ACTION -->|확인| VIEW[상세 보기]
    H_ACTION -->|삭제| DELETE_H[앱 내 삭제]

    TAB -->|임시저장| DRAFTS[임시저장 목록]
    DRAFTS --> D_ACTION{동작}
    D_ACTION -->|수정| EDITOR[에디터로 이동\n이어서 편집]
    D_ACTION -->|삭제| DELETE_D[삭제]

    TAB -->|예약| SCHEDULED[예약 목록]
    SCHEDULED --> S_ACTION{동작}
    S_ACTION -->|수정| EDIT_S[예약 콘텐츠 수정]
    S_ACTION -->|취소| CANCEL_S[예약 취소]
```

### 도메인 맵

```
[Auth] ── 소셜 로그인 + 인스타 계정 연결
[Content] ── 사진/영상 업로드 + 썸네일 + 에디터 + 미리보기 + 게시
[Library] ── 업로드 이력 / 임시저장 / 예약 관리
[User] ── 프로필 + 설정 + 계정 관리
```

---

## 1. Auth (로그인 + 인스타 연결)

### 1-1. 소셜 로그인

| provider | 설명 |
|----------|------|
| Google | 로그인만. 영상 제작 가능, 자동 업로드는 인스타 연동 후 |
| Apple | 로그인만. 영상 제작 가능, 자동 업로드는 인스타 연동 후 |
| Instagram (Meta) | 로그인 시 인스타 계정 자동 연결. 영상 제작 후 바로 자동 업로드 가능 |

> 핵심: 로그인과 인스타 연결은 **독립적**. Google/Apple 로그인 후 별도로 인스타 연결 가능.

**BE 현황**: Google/Apple/Instagram OAuth 구현 완료
**FE 현황**: 로그인 UI 완성, 실제 OAuth 미연동

### 1-2. 인스타그램 계정 연결

- Google/Apple 로그인 사용자가 인스타 계정을 연결하는 별도 플로우
- 연결 완료 시 릴스 자동/예약 업로드 가능

**BE 현황**: Instagram OAuth 부분 구현 (토큰 교환까지)
**FE 현황**: 사용자명 입력 방식 Mock UI

---

## 2. Content (사진/영상 업로드 + 편집 + 게시)

### 2-1. 사진 업로드 (썸네일 단독)

```
사진 선택 → 커스텀 에디터 (AI 챗봇 활용) → 임시저장 or 추출
→ 미리보기 (수정 가능) → 업로드 (자동/예약)
```

- 원하는 사진을 직접 업로드
- 에디터에서 텍스트/스티커 추가 (AI 제안 활용)
- 임시저장 가능

**FE 현황**: `/thumbnail-upload` → `/editor` → `/preview` 플로우 구현됨

### 2-2. 영상 업로드 (릴스)

```
영상 선택 → 썸네일 자동 추출 (추천 컷 or 원하는 사진)
→ 커스텀 에디터 (AI 챗봇 활용) → 임시저장 or 추출
→ 미리보기 (영상 재생, 수정 가능) → 업로드 (자동/예약)
```

- 기기 갤러리에서 영상 선택
- 썸네일 자동 추출 (영상 내 추천 컷 또는 별도 사진)
- 에디터에서 커스터마이징
- 영상 편집 (AI 목소리 입히기) → **추가 기능 (1차 제외)**

**FE 현황**: `/(tabs)/upload` → `/editor` → `/preview` 플로우 구현됨, 업로드는 Mock

### 2-3. 썸네일 에디터

- 텍스트/스티커 추가, 드래그 이동, 폰트/색상 선택
- AI 텍스트 제안 (채팅 UI로 프롬프트 → 텍스트 오버레이 제안)
- ViewShot으로 편집 결과 캡처

**FE 현황**: 에디터 UI 완성, AI는 Mock 응답
**BE 필요**: AI 텍스트 제안 API

### 2-4. 게시 미리보기

- 인스타그램 Post 스타일 미리보기 카드
- 캡션 입력 (인스타 게시글용)
- 영상인 경우 재생 가능
- 이전으로 돌아가서 수정 가능

**FE 현황**: Preview UI 완성, 업로드 Mock (3초 딜레이)

### 2-5. 게시 (자동/예약)

- **자동 업로드**: 즉시 인스타그램에 게시
- **예약 업로드**: 지정한 시간에 자동 게시

**FE 현황**: 예약 상태 타입만 존재 (`scheduled`), 예약 설정 UI 없음
**BE 필요**: Instagram Graph API 릴스 게시 + 예약 스케줄러

---

## 3. Library (보관함)

### 3-1. 히스토리 (업로드 완료)

- 올렸던 영상, 썸네일 확인
- 앱 내 삭제 가능

### 3-2. 임시저장

- 편집 중 임시저장한 콘텐츠 목록
- 수정/삭제 가능
- 이어서 편집 → 게시 가능

### 3-3. 예약 목록

- 예약 게시 대기 중인 콘텐츠
- 수정/예약 취소 가능

**FE 현황**: 라이브러리 UI (업로드/임시저장/예약 탭) 완성, 모두 Mock 데이터
**BE 필요**: Content CRUD + 상태 관리 (draft/scheduled/uploaded)

---

## 4. User (마이페이지)

| 기능 | 설명 | 1차 포함 |
|------|------|----------|
| 계정 바꾸기 | 연결된 소셜 계정 변경/추가 | O |
| 언어 | 한/영 전환 | O |
| 로그아웃 | | O |
| 회원탈퇴 | soft delete | O |
| 결제정보 | 구독/결제 관리 | X (추가 기능) |

**BE 현황**: User CRUD + 로그아웃 구현 완료
**FE 현황**: 프로필 UI 완성, 설정 항목 핸들러 미구현

---

## BE 구현 로드맵

### 완료

| 도메인 | 비고 |
|--------|------|
| Auth (소셜 로그인) | Google/Apple/Instagram OAuth |
| User (CRUD + 로그아웃) | |

### 1차: Content CRUD + 보관함

| 항목 | 설명 |
|------|------|
| Content CRUD | 생성, 조회, 수정, 삭제 (soft delete) |
| Media 메타데이터 | Presigned URL 패턴 선설계, 파일 메타 관리 |
| 보관함 | 히스토리/임시저장/예약 목록, status 필터 |
| 상태 전이 | DRAFT/SCHEDULED/PUBLISHING/UPLOADED/FAILED |
| SPEC | `docs/spec/SPEC-content-domain.md` |

### 2차: 업로드 + 인스타 게시 + 예약

| 항목 | 설명 |
|------|------|
| 스토리지 연동 | S3 or GCS, Presigned URL 실제 발급 |
| 인스타 즉시 게시 | Instagram Graph API Content Publishing |
| 예약 게시 | batch 모듈, Spring Batch Job |
| 게시 이력 | PublishLog 테이블 |
| 재시도 | FAILED 상태 사용자 재시도 |

### 3차: AI

| 항목 | 설명 |
|------|------|
| AI 썸네일 추출 | 영상 분석 → 최적 컷 추천 |
| AI 텍스트 제안 | 썸네일 오버레이 텍스트 생성 |
| AI 커스터마이징 | 자연어 → 에디터 편집 명령 변환 (채팅 UI) |
| AI 분석 이력 | AiAnalysisLog 테이블 |

### 이후

| 항목 | 설명 |
|------|------|
| 영상 편집 (AI 목소리) | 릴스 영상에 AI 음성 오버레이 |
| 결제 시스템 | 구독/결제 |
