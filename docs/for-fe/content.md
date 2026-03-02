# Content API 가이드

## 설계 의도

콘텐츠(릴스) CRUD 및 게시/예약 관리 API입니다. 모든 엔드포인트에 JWT 인증이 필요합니다.

콘텐츠는 사용자별로 격리됩니다. 본인의 콘텐츠만 조회/수정/삭제할 수 있습니다.
삭제는 soft delete 방식입니다.

### 콘텐츠 상태 흐름

```
DRAFT → SCHEDULED → DRAFT (예약 취소)
DRAFT → PUBLISHING → UPLOADED (즉시 게시)
DRAFT → PUBLISHING → FAILED (게시 실패)
FAILED → PUBLISHING → UPLOADED (재게시)
FAILED → PUBLISHING → FAILED (재게시 실패)
SCHEDULED → PUBLISHING → UPLOADED (예약 시간 도래)
```

| 상태 | 설명 |
|------|------|
| `DRAFT` | 초안 (생성 직후, 예약 취소 후) |
| `SCHEDULED` | 예약됨 (scheduledAt 시간에 자동 게시) |
| `PUBLISHING` | 게시 진행 중 |
| `UPLOADED` | 게시 완료 |
| `FAILED` | 게시 실패 |

---

## 엔드포인트

### POST /api/v1/contents

콘텐츠 생성. **인증 필요**.
DRAFT 상태의 빈 콘텐츠를 생성합니다. 캡션은 선택 사항입니다.

**Request**
```json
{
  "caption": "오늘의 릴스 #reelsup"
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| caption | string | | 캡션 (최대 2,200자) |

**Response** `201 Created`
```json
{
  "success": true,
  "data": {
    "id": 1,
    "caption": "오늘의 릴스 #reelsup",
    "status": "DRAFT",
    "failReason": null,
    "media": [],
    "scheduledAt": null,
    "publishedAt": null,
    "instagramMediaId": null,
    "createdAt": "2026-03-01T12:00:00",
    "updatedAt": "2026-03-01T12:00:00"
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123"
  }
}
```

**에러**

| code | 상황 |
|------|------|
| CT008 | 캡션이 2,200자 초과 |
| C001 | 요청 body 검증 실패 |

---

### GET /api/v1/contents/{id}

콘텐츠 상세 조회. **인증 필요**.
본인의 콘텐츠만 조회할 수 있습니다.

**Response** `200 OK`
```json
{
  "success": true,
  "data": {
    "id": 1,
    "caption": "오늘의 릴스 #reelsup",
    "status": "DRAFT",
    "failReason": null,
    "media": [
      {
        "id": 10,
        "type": "VIDEO",
        "url": "https://cdn.reelsup.com/videos/abc123.mp4",
        "originalFileName": "my-reels.mp4",
        "fileSize": 52428800,
        "sortOrder": 0,
        "status": "UPLOADED"
      }
    ],
    "scheduledAt": null,
    "publishedAt": null,
    "instagramMediaId": null,
    "createdAt": "2026-03-01T12:00:00",
    "updatedAt": "2026-03-01T12:00:00"
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123"
  }
}
```

| 필드 | 타입 | nullable | 설명 |
|------|------|----------|------|
| data.id | number | | 콘텐츠 ID |
| data.caption | string | O | 캡션 (최대 2,200자) |
| data.status | string | | `DRAFT` / `SCHEDULED` / `PUBLISHING` / `UPLOADED` / `FAILED` |
| data.failReason | string | O | 게시 실패 사유 (FAILED 상태에서만 값 존재) |
| data.media | array | | 미디어 목록 (빈 배열 가능) |
| data.media[].id | number | | 미디어 ID |
| data.media[].type | string | | `VIDEO` / `THUMBNAIL` / `EDITED_THUMBNAIL` |
| data.media[].url | string | | 미디어 URL |
| data.media[].originalFileName | string | | 원본 파일명 |
| data.media[].fileSize | number | | 파일 크기 (bytes) |
| data.media[].sortOrder | number | | 정렬 순서 |
| data.media[].status | string | | 미디어 상태 (`PENDING` / `UPLOADED`) |
| data.scheduledAt | string | O | 예약 게시 시간 (ISO 8601) |
| data.publishedAt | string | O | 실제 게시 시간 (ISO 8601) |
| data.instagramMediaId | string | O | Instagram 게시물 ID |
| data.createdAt | string | | 생성일시 (ISO 8601) |
| data.updatedAt | string | | 수정일시 (ISO 8601) |

**에러**

| code | 상황 |
|------|------|
| CT001 | 존재하지 않는 콘텐츠 ID |
| CT005 | 본인의 콘텐츠가 아님 |

---

### GET /api/v1/contents

콘텐츠 목록 조회 (QuickStats + 페이지네이션). **인증 필요**.
본인의 콘텐츠만 조회됩니다. 상태별 필터링이 가능합니다.

**Query Parameters**

| 파라미터 | 타입 | 기본값 | 설명 |
|----------|------|--------|------|
| status | string | | 상태 필터 (`DRAFT` / `SCHEDULED` / `UPLOADED` 등) |
| page | number | 0 | 페이지 번호 (0부터 시작) |
| size | number | 20 | 페이지 크기 |
| sort | string | | 정렬 기준 (예: `createdAt,desc`) |

**Response** `200 OK`

pagination 정보는 `metadata.pagination`으로 자동 추출됩니다.

```json
{
  "success": true,
  "data": {
    "stats": {
      "draftCount": 5,
      "scheduledCount": 2,
      "uploadedCount": 10
    },
    "content": [
      {
        "id": 1,
        "caption": "오늘의 릴스",
        "status": "DRAFT",
        "thumbnailUrl": "https://cdn.reelsup.com/thumbs/abc123.jpg",
        "mediaType": "VIDEO",
        "scheduledAt": null,
        "createdAt": "2026-03-01T12:00:00"
      }
    ]
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123",
    "pagination": {
      "totalElements": 17,
      "totalPages": 1,
      "number": 0,
      "size": 20
    }
  }
}
```

| 필드 | 타입 | nullable | 설명 |
|------|------|----------|------|
| data.stats.draftCount | number | | DRAFT 상태 콘텐츠 수 |
| data.stats.scheduledCount | number | | SCHEDULED 상태 콘텐츠 수 |
| data.stats.uploadedCount | number | | UPLOADED 상태 콘텐츠 수 |
| data.content[] | array | | 콘텐츠 요약 목록 |
| data.content[].id | number | | 콘텐츠 ID |
| data.content[].caption | string | O | 캡션 |
| data.content[].status | string | | 콘텐츠 상태 |
| data.content[].thumbnailUrl | string | O | 썸네일 URL |
| data.content[].mediaType | string | O | 대표 미디어 타입 (VIDEO가 있으면 `VIDEO`, 없으면 첫 번째 미디어 타입) |
| data.content[].scheduledAt | string | O | 예약 시간 (ISO 8601) |
| data.content[].createdAt | string | | 생성일시 (ISO 8601) |
| metadata.pagination.totalElements | number | | 전체 콘텐츠 수 |
| metadata.pagination.totalPages | number | | 전체 페이지 수 |
| metadata.pagination.number | number | | 현재 페이지 번호 |
| metadata.pagination.size | number | | 페이지 크기 |

---

### PATCH /api/v1/contents/{id}

콘텐츠 수정. **인증 필요**.
전달한 필드만 변경됩니다 (partial update).

**Request**
```json
{
  "caption": "수정된 캡션 #updated"
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| caption | string | | 변경할 캡션 (최대 2,200자) |

**Response** `200 OK`
```json
{
  "success": true,
  "data": {
    "id": 1,
    "caption": "수정된 캡션 #updated",
    "status": "DRAFT",
    "failReason": null,
    "media": [],
    "scheduledAt": null,
    "publishedAt": null,
    "instagramMediaId": null,
    "createdAt": "2026-03-01T12:00:00",
    "updatedAt": "2026-03-01T12:30:00"
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:30:00",
    "requestId": "abc-456"
  }
}
```

**에러**

| code | 상황 |
|------|------|
| CT001 | 존재하지 않는 콘텐츠 ID |
| CT002 | PUBLISHING 상태에서는 수정 불가 |
| CT005 | 본인의 콘텐츠가 아님 |
| CT008 | 캡션이 2,200자 초과 |

---

### DELETE /api/v1/contents/{id}

콘텐츠 삭제 (soft delete). **인증 필요**.

**Response** `204 No Content`

Body 없음.

**에러**

| code | 상황 |
|------|------|
| CT001 | 존재하지 않는 콘텐츠 ID |
| CT002 | PUBLISHING 상태에서는 삭제 불가 |
| CT005 | 본인의 콘텐츠가 아님 |

---

### POST /api/v1/contents/{id}/media

미디어 Presigned URL 발급. **인증 필요**.
미디어 메타데이터를 등록하고 S3 업로드용 Presigned URL을 발급받습니다.

**Request**
```json
{
  "type": "VIDEO",
  "originalFileName": "my-reels.mp4",
  "fileSize": 52428800
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| type | string | O | `VIDEO` / `THUMBNAIL` / `EDITED_THUMBNAIL` |
| originalFileName | string | O | 원본 파일명 |
| fileSize | number | O | 파일 크기 (bytes, 양수). VIDEO: 최대 100MB(104,857,600), THUMBNAIL/EDITED_THUMBNAIL: 최대 10MB(10,485,760) |

**Response** `200 OK`
```json
{
  "success": true,
  "data": {
    "mediaId": 10,
    "presignedUrl": "https://storage.reelsup.local/upload/550e8400-e29b-41d4-a716-446655440000/my-reels.mp4",
    "expiresIn": 3600
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123"
  }
}
```

| 필드 | 타입 | 설명 |
|------|------|------|
| data.mediaId | number | 생성된 미디어 ID |
| data.presignedUrl | string | S3 업로드용 Presigned URL |
| data.expiresIn | number | URL 만료까지 남은 초 (기본 3600 = 1시간) |

> Presigned URL로 파일을 직접 업로드합니다 (PUT 요청).
> URL 만료 전에 업로드를 완료해야 합니다.

> **Mock 안내 (현재)**
> - presignedUrl은 `https://storage.reelsup.local/upload/{UUID}/{fileName}` 형식의 **더미 URL**입니다
> - 이 URL로 실제 PUT 업로드는 불가합니다 (호스트가 존재하지 않음)
> - API 호출 자체는 200 성공 + mediaId 정상 발급되므로, **업로드 UI 플로우 개발은 가능**합니다
> - FE에서는 presignedUrl 수신 → 업로드 시도 → 네트워크 에러 처리까지 구현해두면 됩니다
>
> **2차 연동 후 변경 예측:**
> - presignedUrl이 `https://s3.ap-northeast-2.amazonaws.com/reelsup-media/...` 형태의 실제 S3 URL로 변경
> - `PUT <presignedUrl>` + 적절한 `Content-Type` 헤더로 실제 파일 업로드 가능 (VIDEO: `video/mp4`, THUMBNAIL: `image/jpeg` 등)
> - 업로드 완료 확인 API → 아래 confirm API 참조
> - FE 코드 변경 없음 — presignedUrl을 그대로 사용하면 동작

**에러**

| code | 상황 |
|------|------|
| CT001 | 존재하지 않는 콘텐츠 ID |
| CT004 | 파일 크기 제한 초과 |
| CT005 | 본인의 콘텐츠가 아님 |
| C001 | 필수 필드 누락 |

---

### POST /api/v1/contents/{contentId}/media/{mediaId}/confirm

미디어 업로드 완료 확인. **인증 필요**.
Presigned URL로 S3 업로드를 완료한 후 호출합니다. 미디어 상태가 `PENDING` → `UPLOADED`로 변경됩니다.

**Request**

Body 없음.

**Response** `200 OK`
```json
{
  "success": true,
  "data": {
    "id": 10,
    "type": "VIDEO",
    "url": "https://storage.reelsup.local/550e8400.../my-reels.mp4",
    "originalFileName": "my-reels.mp4",
    "fileSize": 52428800,
    "sortOrder": 0,
    "status": "UPLOADED"
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-02T12:00:00",
    "requestId": "abc-123"
  }
}
```

| 필드 | 타입 | 설명 |
|------|------|------|
| data.id | number | 미디어 ID |
| data.type | string | `VIDEO` / `THUMBNAIL` / `EDITED_THUMBNAIL` |
| data.status | string | `PENDING` → `UPLOADED`로 변경됨 |

> **Mock 안내 (현재)**
> - 실제 S3 업로드 없이도 confirm 호출은 정상 동작합니다
> - confirm 호출 시 미디어 상태가 `UPLOADED`로 변경됩니다
> - 게시 시 미디어가 있으면 모든 미디어가 `UPLOADED` 상태여야 합니다

**에러**

| code | 상황 |
|------|------|
| CT001 | 존재하지 않는 콘텐츠 ID |
| CT005 | 본인의 콘텐츠가 아님 |
| CT009 | 존재하지 않는 미디어 ID |

---

### POST /api/v1/contents/{id}/publish

콘텐츠 즉시 게시. **인증 필요**.
콘텐츠를 Instagram에 즉시 게시합니다. **비동기 처리**됩니다.

**Request**

Body 없음.

**Response** `200 OK`
```json
{
  "success": true,
  "data": {
    "id": 1,
    "caption": "게시된 릴스",
    "status": "PUBLISHING",
    "failReason": null,
    "media": [],
    "scheduledAt": null,
    "publishedAt": null,
    "instagramMediaId": null,
    "createdAt": "2026-03-01T12:00:00",
    "updatedAt": "2026-03-01T12:30:00"
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:30:00",
    "requestId": "abc-123"
  }
}
```

> **비동기 게시 안내**
> - 즉시 응답은 `status: "PUBLISHING"` 입니다
> - 백그라운드에서 Instagram API 호출 (현재 Mock: 즉시 완료)
> - FE에서 polling (`GET /contents/{id}`)으로 최종 상태 확인
> - 최종 상태: `UPLOADED` (성공) 또는 `FAILED` + `failReason` (실패)
> - Mock 환경에서는 수초 내 `UPLOADED`로 전이됩니다
>
> **게시 전 필수**: 미디어가 있으면 모든 미디어가 `UPLOADED` 상태여야 합니다 (confirm 호출 필수)
>
> **FE 권장 구현:**
> ```
> POST /publish → 응답 status = "PUBLISHING" → 로딩 UI 표시
> GET /contents/{id} polling (매 2초):
>   ├─ status = "PUBLISHING" → 대기 계속
>   ├─ status = "UPLOADED"   → 완료 UI
>   └─ status = "FAILED"     → failReason 표시 + 재시도 버튼
> ```

**에러**

| code | 상황 |
|------|------|
| CT001 | 존재하지 않는 콘텐츠 ID |
| CT002 | 현재 상태에서 게시할 수 없음 (DRAFT 또는 FAILED만 가능) |
| CT003 | 인스타그램 계정 미연결 (User.instagramConnected = false) |
| CT005 | 본인의 콘텐츠가 아님 |
| CT007 | 인스타그램 게시 실패 (현재 mock에서는 미발생, 2차 연동 후 발생) |

---

### POST /api/v1/contents/{id}/schedule

콘텐츠 예약 게시. **인증 필요**.
지정한 시간에 자동으로 게시되도록 예약합니다.

**Request**
```json
{
  "scheduledAt": "2026-03-08T15:00:00"
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| scheduledAt | string | O | 예약 시간 (ISO 8601, 현재 시간 이후) |

**Response** `200 OK`
```json
{
  "success": true,
  "data": {
    "id": 1,
    "caption": "예약된 릴스",
    "status": "SCHEDULED",
    "failReason": null,
    "media": [],
    "scheduledAt": "2026-03-08T15:00:00",
    "publishedAt": null,
    "instagramMediaId": null,
    "createdAt": "2026-03-01T12:00:00",
    "updatedAt": "2026-03-01T12:00:00"
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123"
  }
}
```

**에러**

| code | 상황 |
|------|------|
| CT001 | 존재하지 않는 콘텐츠 ID |
| CT002 | 현재 상태에서 예약할 수 없음 (DRAFT만 가능) |
| CT005 | 본인의 콘텐츠가 아님 |
| CT006 | 예약 시간이 현재 이전 |
| C001 | scheduledAt 누락 또는 형식 오류 |

---

### POST /api/v1/contents/{id}/cancel-schedule

예약 취소. **인증 필요**.
예약된 콘텐츠를 DRAFT 상태로 되돌립니다.

**Request**

Body 없음.

**Response** `200 OK`
```json
{
  "success": true,
  "data": {
    "id": 1,
    "caption": "예약 취소된 릴스",
    "status": "DRAFT",
    "failReason": null,
    "media": [],
    "scheduledAt": null,
    "publishedAt": null,
    "instagramMediaId": null,
    "createdAt": "2026-03-01T12:00:00",
    "updatedAt": "2026-03-01T13:00:00"
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T13:00:00",
    "requestId": "abc-123"
  }
}
```

**에러**

| code | 상황 |
|------|------|
| CT001 | 존재하지 않는 콘텐츠 ID |
| CT002 | 현재 상태에서 예약 취소할 수 없음 (SCHEDULED만 가능) |
| CT005 | 본인의 콘텐츠가 아님 |

---

### POST /api/v1/contents/{contentId}/ai-analysis

AI 캡션/해시태그 추천. **인증 필요**.
콘텐츠를 기반으로 AI가 캡션과 해시태그를 추천합니다.

**Request**

Body 없음.

**Response** `200 OK`
```json
{
  "success": true,
  "data": {
    "suggestedCaptions": [
      "오늘도 열심히 촬영한 릴스! 🎬",
      "새로운 콘텐츠가 왔어요 ✨"
    ],
    "suggestedHashtags": [
      "#릴스",
      "#reelsup",
      "#인스타그램"
    ]
  },
  "error": null,
  "metadata": {
    "timestamp": "2026-03-01T12:00:00",
    "requestId": "abc-123"
  }
}
```

| 필드 | 타입 | 설명 |
|------|------|------|
| data.suggestedCaptions | string[] | AI가 추천한 캡션 목록 |
| data.suggestedHashtags | string[] | AI가 추천한 해시태그 목록 |

> **FE 권장 구현:**
> - 추천 캡션을 리스트로 표시 → 사용자가 선택하면 캡션 입력란에 자동 입력
> - 추천 해시태그를 태그 형태로 표시 → 클릭 시 캡션 끝에 추가
> - 로딩 시간이 있을 수 있으므로 로딩 인디케이터 표시 권장

**에러**

| code | 상황 |
|------|------|
| CT001 | 존재하지 않는 콘텐츠 ID |
| CT005 | 본인의 콘텐츠가 아님 |
| AI001 | AI 분석 실패 (외부 AI 서비스 장애) |

---

## FE 구현 가이드

### 콘텐츠 생성 → 미디어 업로드 플로우

```
1. POST /contents                              → 빈 콘텐츠 생성 (DRAFT)
2. POST /contents/{id}/media                   → Presigned URL 발급
3. PUT  <presignedUrl>                         → S3에 직접 파일 업로드
4. POST /contents/{id}/media/{mediaId}/confirm → 업로드 완료 확인
5. PATCH /contents/{id}                        → 캡션 수정 (필요 시)
5a. POST /contents/{id}/ai-analysis            → AI 캡션/해시태그 추천 (선택)
6. POST /contents/{id}/publish 또는 /schedule  → 게시 또는 예약
7. GET  /contents/{id}                         → polling (게시 시 비동기 완료 대기)
```

### 상태별 UI 가이드

| 상태 | 사용자에게 보여줄 내용 | 가능한 액션 |
|------|----------------------|------------|
| `DRAFT` | "작성 중" | 수정, 삭제, 게시, 예약 |
| `SCHEDULED` | "예약됨 (시간 표시)" | 예약 취소 |
| `PUBLISHING` | "게시 중..." | 없음 (대기) |
| `UPLOADED` | "게시 완료" | 삭제 |
| `FAILED` | "게시 실패 (사유 표시)" | 재시도 (publish) |

### 에러 처리

```
API 호출 → 에러 응답
  ├─ error.code: CT001 (404) → "콘텐츠를 찾을 수 없습니다" → 목록으로 이동
  ├─ error.code: CT002 (400) → "현재 상태에서 수행할 수 없습니다" → 상태 새로고침 (PUBLISHING 중 수정/삭제 시도, 또는 잘못된 상태에서 게시/예약 시도)
  ├─ error.code: CT003 (400) → "인스타그램 계정을 연결해주세요" → 설정 페이지로 이동
  ├─ error.code: CT004 (400) → "파일 크기가 너무 큽니다" → 파일 재선택 안내
  ├─ error.code: CT005 (403) → "접근 권한이 없습니다" → 목록으로 이동
  ├─ error.code: CT006 (400) → "예약 시간은 현재 이후여야 합니다" → 시간 재선택
  ├─ error.code: CT007 (502) → "게시에 실패했습니다. 잠시 후 재시도해주세요"
  ├─ error.code: CT008 (400) → "캡션은 2,200자까지 입력 가능합니다"
  └─ error.code: AI001 (502) → "AI 분석에 실패했습니다. 잠시 후 재시도해주세요"
```

---

## Mock 현황 및 2차 로드맵 예측

> 현재 1차 범위(Content CRUD + 보관함)가 완료된 상태입니다.
> 외부 연동(S3, Instagram)은 2차 범위이며, 아래는 현재 mock 동작과 실제 연동 후 변화를 정리한 내용입니다.
> **API 계약(요청/응답 스키마)은 동일하게 유지되므로, 아래 예측에 맞춰 UI를 미리 만들어두면 2차 연동 시 FE 코드 변경이 최소화됩니다.**

### 전체 플로우 — 현재 vs 2차

```
FE 사용자 플로우               현재                           2차 (실제 연동)
─────────────────────────────────────────────────────────────────────────────────
1. POST /contents              ✅ 정상 동작                    변경 없음
2. POST /contents/{id}/media   ✅ 200 + 더미 presignedUrl     ✅ 200 + 실제 S3 URL
3. PUT  <presignedUrl>         ❌ 네트워크 에러 (호스트 없음)  ✅ S3 직접 업로드
4. POST .../confirm            ✅ UPLOADED 상태 변경           변경 없음
5. PATCH /contents/{id}        ✅ 정상 동작                    변경 없음
6. POST .../publish            ✅ PUBLISHING → 비동기 UPLOADED ⚡ 실제 Instagram API 호출
7. GET  /contents/{id}         ✅ polling으로 최종 상태 확인    변경 없음
```

### Mock 상세 — FE가 알아야 할 것

#### 1. Presigned URL (`POST /contents/{id}/media`)

| 항목 | 현재 Mock | 2차 실제 |
|------|----------|---------|
| presignedUrl 도메인 | `storage.reelsup.local` | `s3.ap-northeast-2.amazonaws.com` |
| PUT 업로드 | 불가 (호스트 미존재) | 가능 |
| mediaId | 정상 발급 (DB 저장됨) | 동일 |
| expiresIn | 3600 (고정값) | 3600 (S3 설정에 따라 동일) |

**FE 권장 구현:**
- presignedUrl 수신 후 `PUT` 업로드 시도 → 성공/실패 분기 처리
- 현재는 네트워크 에러 발생 → catch에서 "업로드 실패" UI 표시
- 2차에서 실제 S3 URL이 오면 동일 코드로 자동 동작

#### 2. Instagram 게시 (`POST /contents/{id}/publish`)

| 항목 | 현재 Mock | 2차 실제 |
|------|----------|---------|
| 응답 속도 | 즉시 (~50ms, 비동기 처리) | 3~30초 (Instagram API 처리) |
| 응답 status | `PUBLISHING` (비동기) | `PUBLISHING` (비동기 시작) |
| instagramMediaId | `mock-ig-media-{id}` | Instagram 실제 ID |
| 실패 가능성 | 없음 (Mock 항상 성공) | 있음 (CT003, CT007 발생 가능) |

**FE 권장 구현:**
```
POST /publish 호출
  └─ 응답 status = "PUBLISHING" → 로딩 UI + polling 시작

Polling:
  GET /contents/{id} → 매 2초
    ├─ status = "PUBLISHING" → 대기 계속
    ├─ status = "UPLOADED"   → 완료 UI
    └─ status = "FAILED"     → failReason 표시 + 재시도 버튼
```

#### 3. 썸네일

| 항목 | 현재 | 2차 예정 |
|------|------|---------|
| 자동 추출 | 없음 | 영상 업로드 후 백엔드에서 자동 생성 |
| 수동 등록 | `POST /contents/{id}/media` (type=`THUMBNAIL`) | 동일 (커스텀 썸네일) |
| 목록 표시 | `thumbnailUrl` 필드 (null 가능) | 자동 썸네일 URL |

**FE 권장 구현:**
- `thumbnailUrl`이 null이면 기본 placeholder 이미지 표시
- 사용자가 커스텀 썸네일 업로드 시 `type: "THUMBNAIL"`로 등록
- 2차에서 자동 생성되면 `thumbnailUrl`에 값이 채워져 자동 표시

### 2차에서 추가될 API (예측)

| 엔드포인트 | 용도 | FE 영향 |
|-----------|------|--------|
| WebSocket 또는 SSE (미정) | 게시 상태 실시간 알림 | polling 대체 (선택적) |

> **핵심:** confirm API와 비동기 게시(polling)는 이미 구현되어 있습니다.
> 2차 연동 시 presignedUrl이 실제 S3 URL로 변경되는 것 외에 FE 코드 변경이 없습니다.
