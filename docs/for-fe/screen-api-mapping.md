# FE 화면별 API 연계 시뮬레이션

> 가상의 FE 화면을 기준으로 각 화면에서 호출하는 API와 시간순 흐름을 정리합니다.
> API 상세 스펙은 [content.md](./content.md), [auth.md](./auth.md), [user.md](./user.md) 참고.

---

## 화면 구성 (가상)

```
┌─────────────────────────────────────────────┐
│  ReelsUp App                                │
│                                             │
│  1. 로그인 화면                              │
│  2. 보관함 (메인)                            │
│     ├─ 탭: 전체 / DRAFT / SCHEDULED / UPLOADED│
│     └─ 콘텐츠 카드 그리드                     │
│  3. 콘텐츠 에디터                            │
│     ├─ 캡션 입력                             │
│     ├─ 영상 업로드                            │
│     ├─ 썸네일 편집                            │
│     └─ 게시/예약 버튼                         │
│  4. 콘텐츠 상세                              │
│  5. 게시 진행/결과 화면                       │
│  6. 설정 (프로필, 인스타 연결)                │
└─────────────────────────────────────────────┘
```

---

## 1. 로그인 화면

### 호출 API

| 순서 | API | 트리거 |
|------|-----|--------|
| 1 | `POST /api/v1/auth/login` | 소셜 로그인 버튼 클릭 |

### Sequence Diagram

```mermaid
sequenceDiagram
    actor User
    participant FE
    participant BE

    User->>FE: 소셜 로그인 버튼 클릭
    FE->>FE: 소셜 SDK로 IdToken 획득
    FE->>BE: POST /api/v1/auth/login<br/>{provider: "GOOGLE", credential: idToken}
    BE-->>FE: 200 {accessToken, refreshToken, expiresIn}
    FE->>FE: 토큰 저장 (localStorage/SecureStorage)
    FE->>User: 보관함 화면으로 이동
```

---

## 2. 보관함 (메인 화면)

### 호출 API

| 순서 | API | 트리거 |
|------|-----|--------|
| 1 | `GET /api/v1/contents?page=0&size=20` | 화면 진입 |
| 2 | `GET /api/v1/contents?status=DRAFT&page=0&size=20` | 탭 전환 |
| 3 | `DELETE /api/v1/contents/{id}` | 삭제 버튼 |
| 4 | `GET /api/v1/contents?page=1&size=20` | 스크롤/다음 페이지 |

### UI 데이터 매핑

| 응답 필드 | UI 요소 |
|----------|---------|
| `stats.draftCount` | "작성 중" 탭 배지 숫자 |
| `stats.scheduledCount` | "예약됨" 탭 배지 숫자 |
| `stats.uploadedCount` | "게시 완료" 탭 배지 숫자 |
| `content[].thumbnailUrl` | 카드 썸네일 (null이면 placeholder) |
| `content[].mediaType` | VIDEO면 비디오 아이콘 표시 |
| `content[].status` | FAILED면 실패 배지 |
| `pagination.totalPages` | 무한 스크롤 종료 판단 |

### Sequence Diagram

```mermaid
sequenceDiagram
    actor User
    participant FE
    participant BE

    User->>FE: 보관함 진입
    FE->>BE: GET /api/v1/contents?page=0&size=20
    BE-->>FE: 200 {stats, content[], pagination}
    FE->>User: 탭 배지 (stats) + 카드 그리드 렌더링

    Note over User, FE: thumbnailUrl이 null이면 placeholder 표시

    User->>FE: "SCHEDULED" 탭 클릭
    FE->>BE: GET /api/v1/contents?status=SCHEDULED&page=0&size=20
    BE-->>FE: 200 {stats, content[], pagination}
    FE->>User: 필터된 목록 렌더링

    User->>FE: 스크롤 → 다음 페이지
    FE->>BE: GET /api/v1/contents?status=SCHEDULED&page=1&size=20
    BE-->>FE: 200 {content[], pagination}
    FE->>User: 목록 append

    User->>FE: 콘텐츠 카드 길게 누르기 → 삭제
    FE->>BE: DELETE /api/v1/contents/{id}
    BE-->>FE: 204 No Content
    FE->>User: 카드 제거 + stats 갱신
```

---

## 3. 콘텐츠 에디터 (신규 생성 + 편집)

### 호출 API — 신규 생성

| 순서 | API | 트리거 |
|------|-----|--------|
| 1 | `POST /api/v1/contents` | "새 릴스" 버튼 |
| 2 | `POST /api/v1/contents/{id}/media` | 파일 선택 |
| 3 | `PUT <presignedUrl>` | (S3 직접 업로드) |
| 4 | `POST /api/v1/contents/{id}/media/{mediaId}/confirm` | 업로드 완료 |
| 5 | `PATCH /api/v1/contents/{id}` | 캡션 입력/수정 |
| 5a | `POST /api/v1/contents/{contentId}/ai-analysis` | "AI 추천" 버튼 (선택) |
| 6a | `POST /api/v1/contents/{id}/publish` | "게시" 버튼 |
| 6b | `POST /api/v1/contents/{id}/schedule` | "예약" 버튼 |

### 호출 API — 기존 콘텐츠 편집

| 순서 | API | 트리거 |
|------|-----|--------|
| 1 | `GET /api/v1/contents/{id}` | 카드 클릭 (에디터 진입) |
| 2~6 | 위와 동일 | |

### FE 사전 검증 (BE 호출 전)

| 항목 | 조건 | 에러 시 |
|------|------|---------|
| 캡션 길이 | <= 2,200자 | 입력 UI에서 제한 |
| 영상 크기 | <= 100MB (104,857,600 bytes) | 파일 재선택 안내 |
| 이미지 크기 | <= 10MB (10,485,760 bytes) | 파일 재선택 안내 |

### Sequence Diagram — 신규 생성 + 영상 업로드 + 게시

```mermaid
sequenceDiagram
    actor User
    participant FE
    participant S3
    participant BE

    User->>FE: "새 릴스" 버튼
    FE->>BE: POST /api/v1/contents<br/>{caption: null}
    BE-->>FE: 201 {id: 42, status: "DRAFT"}
    FE->>FE: contentId = 42 저장

    User->>FE: 영상 파일 선택 (50MB mp4)
    FE->>FE: 파일 크기 사전 검증 (< 100MB)
    FE->>BE: POST /api/v1/contents/42/media<br/>{type: "VIDEO", originalFileName: "reels.mp4", fileSize: 52428800}
    BE-->>FE: 200 {mediaId: 10, presignedUrl: "https://s3.../...", expiresIn: 3600}

    FE->>S3: PUT presignedUrl (파일 업로드)
    S3-->>FE: 200 OK

    FE->>BE: POST /api/v1/contents/42/media/10/confirm
    BE-->>FE: 200 {status: "UPLOADED"}

    User->>FE: 썸네일 편집 완료
    FE->>BE: POST /api/v1/contents/42/media<br/>{type: "EDITED_THUMBNAIL", originalFileName: "thumb.png", fileSize: 2000000}
    BE-->>FE: 200 {mediaId: 11, presignedUrl: "..."}
    FE->>S3: PUT presignedUrl
    S3-->>FE: 200 OK
    FE->>BE: POST /api/v1/contents/42/media/11/confirm
    BE-->>FE: 200 {status: "UPLOADED"}

    User->>FE: "AI 추천" 버튼 클릭
    FE->>BE: POST /api/v1/contents/42/ai-analysis
    BE-->>FE: 200 {suggestedCaptions: [...], suggestedHashtags: [...]}
    FE->>User: 추천 캡션/해시태그 표시

    User->>FE: 캡션 입력 "오늘의 릴스 #shorts"
    FE->>BE: PATCH /api/v1/contents/42<br/>{caption: "오늘의 릴스 #shorts"}
    BE-->>FE: 200 {caption: "오늘의 릴스 #shorts"}

    User->>FE: "게시" 버튼
    FE->>BE: POST /api/v1/contents/42/publish
    BE-->>FE: 200 {status: "PUBLISHING"}
    FE->>User: 게시 진행 화면으로 이동
```

---

## 4. 콘텐츠 상세 화면

### 호출 API

| 순서 | API | 트리거 |
|------|-----|--------|
| 1 | `GET /api/v1/contents/{id}` | 카드 클릭 |
| 2 | `PATCH /api/v1/contents/{id}` | 캡션 수정 |
| 3 | `DELETE /api/v1/contents/{id}` | 삭제 |
| 4 | `POST /api/v1/contents/{id}/publish` | 재게시 (FAILED 상태) |
| 5 | `POST /api/v1/contents/{id}/cancel-schedule` | 예약 취소 |

### 상태별 UI 분기

| status | 사용자에게 보여줄 내용 | 노출 버튼 |
|--------|----------------------|-----------|
| `DRAFT` | "작성 중" | 편집, 삭제, 게시, 예약 |
| `SCHEDULED` | "예약됨" + scheduledAt | 예약 취소 |
| `PUBLISHING` | "게시 중..." 로딩 | 없음 (polling 시작) |
| `UPLOADED` | "게시 완료" + instagramMediaId | 삭제 |
| `FAILED` | "게시 실패" + failReason | 재시도 (publish) |

### Sequence Diagram

```mermaid
sequenceDiagram
    actor User
    participant FE
    participant BE

    User->>FE: 콘텐츠 카드 클릭
    FE->>BE: GET /api/v1/contents/42
    BE-->>FE: 200 {id, caption, status, media[], failReason, ...}
    FE->>User: 상세 화면 렌더링

    alt status = FAILED
        FE->>User: 실패 사유 표시 + "재시도" 버튼
        User->>FE: "재시도" 클릭
        FE->>BE: POST /api/v1/contents/42/publish
        BE-->>FE: 200 {status: "PUBLISHING"}
        FE->>User: 게시 진행 화면으로 이동
    end

    alt status = SCHEDULED
        FE->>User: 예약 시간 표시 + "예약 취소" 버튼
        User->>FE: "예약 취소" 클릭
        FE->>BE: POST /api/v1/contents/42/cancel-schedule
        BE-->>FE: 200 {status: "DRAFT"}
        FE->>User: 상태 갱신 (DRAFT)
    end
```

---

## 5. 게시 진행/결과 화면

### 호출 API

| 순서 | API | 트리거 |
|------|-----|--------|
| 1 | `GET /api/v1/contents/{id}` | polling (2초 간격) |

### polling 로직

| 응답 status | FE 동작 |
|-------------|---------|
| `PUBLISHING` | 대기 계속 (로딩 애니메이션) |
| `UPLOADED` | "게시 완료!" 성공 화면 |
| `FAILED` | failReason 표시 + "재시도" 버튼 |
| 30회 초과 (60초) | "시간 초과" 안내 |

### Sequence Diagram

```mermaid
sequenceDiagram
    actor User
    participant FE
    participant BE

    Note over FE: publish 호출 직후 진입

    loop 매 2초 polling
        FE->>BE: GET /api/v1/contents/42
        BE-->>FE: 200 {status: "PUBLISHING"}
        FE->>User: "게시 중..." 로딩 애니메이션
    end

    FE->>BE: GET /api/v1/contents/42
    BE-->>FE: 200 {status: "UPLOADED", instagramMediaId: "...", publishedAt: "..."}
    FE->>User: "게시 완료!" 성공 화면

    Note over FE, User: 또는 실패 시:

    FE->>BE: GET /api/v1/contents/42
    BE-->>FE: 200 {status: "FAILED", failReason: "Instagram API 오류"}
    FE->>User: "게시 실패" + 사유 표시 + "재시도" 버튼
```

---

## 6. 예약 게시 플로우

### 호출 API

| 순서 | API | 트리거 |
|------|-----|--------|
| 1 | `POST /api/v1/contents/{id}/schedule` | "예약" 버튼 + DateTimePicker |
| 2 | `POST /api/v1/contents/{id}/cancel-schedule` | "예약 취소" 버튼 |

### Sequence Diagram

```mermaid
sequenceDiagram
    actor User
    participant FE
    participant BE

    User->>FE: DateTimePicker로 시간 선택
    FE->>FE: 과거 시간 체크 (사전 검증)

    FE->>BE: POST /api/v1/contents/42/schedule<br/>{scheduledAt: "2026-03-08T15:00:00"}
    BE-->>FE: 200 {status: "SCHEDULED", scheduledAt: "2026-03-08T15:00:00"}
    FE->>User: "3월 8일 15:00 예약 완료"

    Note over BE: 예약 시간 도래 시 batch가 자동 게시

    User->>FE: "예약 취소" 클릭
    FE->>BE: POST /api/v1/contents/42/cancel-schedule
    BE-->>FE: 200 {status: "DRAFT", scheduledAt: null}
    FE->>User: "예약이 취소되었습니다"
```

---

## 에러 처리 가이드

### 화면별 에러 대응

| 에러 코드 | 화면 | 대응 |
|----------|------|------|
| CT001 | 상세/에디터 | "콘텐츠를 찾을 수 없습니다" → 보관함으로 이동 |
| CT002 | 에디터 | "현재 상태에서 수행할 수 없습니다" → 상태 새로고침 |
| CT003 | 에디터 (게시) | "인스타그램 계정을 연결해주세요" → 설정 화면으로 |
| CT004 | 에디터 (업로드) | "파일이 너무 큽니다" → 파일 재선택 (사전 검증으로 방지 가능) |
| CT005 | 상세 | "접근 권한이 없습니다" → 보관함으로 이동 |
| CT008 | 에디터 | "캡션은 2,200자까지" → 입력 UI에서 글자 수 제한 (사전 검증 권장) |
| CT010 | 에디터 (게시) | "업로드가 완료되지 않은 미디어가 있습니다" → 미디어 상태 확인 |
| AI001 | 에디터 (AI 추천) | "AI 분석에 실패했습니다" → 재시도 안내 또는 수동 입력 유도 |
| A002 | 전역 | 토큰 만료 → `POST /auth/refresh`로 자동 갱신, 실패 시 로그인 화면 |

---

## 전체 플로우 통합 Sequence Diagram

```mermaid
sequenceDiagram
    actor User
    participant FE
    participant S3
    participant BE

    %% 로그인
    User->>FE: 앱 실행
    FE->>BE: POST /auth/login {provider, credential}
    BE-->>FE: {accessToken, refreshToken}

    %% 보관함
    FE->>BE: GET /contents?page=0&size=20
    BE-->>FE: {stats, content[], pagination}
    FE->>User: 보관함 렌더링

    %% 새 릴스
    User->>FE: "새 릴스"
    FE->>BE: POST /contents {caption: null}
    BE-->>FE: {id: 42, status: DRAFT}

    %% 영상 업로드
    User->>FE: 영상 선택
    FE->>BE: POST /contents/42/media {type: VIDEO, ...}
    BE-->>FE: {mediaId: 10, presignedUrl}
    FE->>S3: PUT presignedUrl
    S3-->>FE: 200
    FE->>BE: POST /contents/42/media/10/confirm
    BE-->>FE: {status: UPLOADED}

    %% 썸네일
    User->>FE: 썸네일 편집
    FE->>BE: POST /contents/42/media {type: EDITED_THUMBNAIL, ...}
    BE-->>FE: {mediaId: 11, presignedUrl}
    FE->>S3: PUT presignedUrl
    S3-->>FE: 200
    FE->>BE: POST /contents/42/media/11/confirm
    BE-->>FE: {status: UPLOADED}

    %% AI 추천 (선택)
    User->>FE: "AI 추천" 버튼
    FE->>BE: POST /contents/42/ai-analysis
    BE-->>FE: {suggestedCaptions, suggestedHashtags}

    %% 캡션 수정
    User->>FE: 캡션 입력
    FE->>BE: PATCH /contents/42 {caption: "..."}
    BE-->>FE: 200

    %% 게시
    User->>FE: "게시" 버튼
    FE->>BE: POST /contents/42/publish
    BE-->>FE: {status: PUBLISHING}

    %% Polling
    loop 매 2초
        FE->>BE: GET /contents/42
        BE-->>FE: {status: PUBLISHING}
    end
    FE->>BE: GET /contents/42
    BE-->>FE: {status: UPLOADED, instagramMediaId: "..."}
    FE->>User: "게시 완료!"
```

---

## API 총정리 — 화면별 매핑표

| 화면 | 사용 API | HTTP | 비고 |
|------|----------|------|------|
| **로그인** | `/auth/login` | POST | 인증 불필요 |
| | `/auth/refresh` | POST | 인증 불필요, 자동 갱신 |
| **보관함** | `/contents` | GET | 페이지네이션, status 필터 |
| | `/contents/{id}` | DELETE | 삭제 |
| **에디터 (생성)** | `/contents` | POST | DRAFT 생성 |
| | `/contents/{id}/media` | POST | 미디어 등록 |
| | `<presignedUrl>` | PUT | S3 직접 업로드 |
| | `/contents/{id}/media/{mediaId}/confirm` | POST | 업로드 확인 |
| | `/contents/{id}` | PATCH | 캡션 수정 |
| **에디터 (AI 추천)** | `/contents/{contentId}/ai-analysis` | POST | 캡션/해시태그 추천 |
| **에디터 (편집)** | `/contents/{id}` | GET | 기존 데이터 로드 |
| | (이하 생성과 동일) | | |
| **게시** | `/contents/{id}/publish` | POST | 비동기 |
| **예약** | `/contents/{id}/schedule` | POST | scheduledAt 필수 |
| | `/contents/{id}/cancel-schedule` | POST | SCHEDULED → DRAFT |
| **게시 진행** | `/contents/{id}` | GET | polling (2초) |
| **상세** | `/contents/{id}` | GET | 상세 + media[] |
| | `/contents/{id}/publish` | POST | FAILED 재시도 |
| **로그아웃** | `/auth/logout` | POST | |
