# Content Domain Spec

## 개요

사용자가 사진/영상을 업로드하고, 썸네일을 편집한 뒤, 인스타그램에 즉시 또는 예약 게시할 수 있는 콘텐츠 관리 도메인.

## 배경

FE에서 업로드 → 에디터 → 미리보기 → 게시 플로우의 UI가 완성되어 있으나, BE API가 전무한 상태. Content 도메인은 서비스의 핵심 가치를 담당한다.

### Instagram API 캡션 구조 (리서치 결과)

- Instagram은 게시물에 `caption` 단일 텍스트 필드만 제공 (별도 `title` 없음)
- 최대 2,200자, 해시태그 30개, 멘션 30개 제한
- 릴스 게시 시 `thumb_offset` (ms)으로 썸네일 프레임 지정 가능
- `share_to_feed` 옵션으로 피드+릴스탭 동시 노출 제어
- 2단계 비동기 프로세스: 컨테이너 생성 → 게시 (10초 대기 권장)

→ 우리 Content 엔티티도 `caption` 단일 필드로 관리. 앱 내 별도 `title`은 필요 시 추후 추가.

## 구현 로드맵

### 1차: Content CRUD + 보관함

- Content CRUD (생성, 조회, 수정, 삭제)
- Media 메타데이터 관리 (Presigned URL 패턴 선설계)
- 보관함 목록 (히스토리/임시저장/예약 목록 조회, status 필터)
- 상태 전이 기본 구조 (DRAFT/SCHEDULED/PUBLISHING/UPLOADED/FAILED)
- 에러 코드, 도메인 예외, Flyway 마이그레이션
- FE 가이드 문서

### 2차: 업로드 + 인스타 게시 + 예약

- 스토리지 연동 (S3 or GCS, Presigned URL 실제 발급)
- Instagram Graph API 릴스 즉시 게시
- 예약 게시 (batch 모듈, Spring Batch Job)
- 게시 이력 추적 (PublishLog)
- FAILED 상태 사용자 재시도

### 3차: AI

- AI 썸네일 추출 (영상 분석 → 최적 컷 추천)
- AI 텍스트 제안 (썸네일 오버레이 텍스트)
- AI 커스터마이징 (자연어 → 에디터 편집 명령 변환)
- AI 분석 이력 추적 (AiAnalysisLog)

### 이후

- 영상 편집 / AI 음성 오버레이
- 결제 시스템

---

## 데이터 모델

### ERD

```mermaid
erDiagram
    USER ||--o{ CONTENT : creates
    CONTENT ||--o{ MEDIA : has
    CONTENT ||--o{ PUBLISH_LOG : tracks
    CONTENT ||--o{ AI_ANALYSIS_LOG : tracks

    CONTENT {
        bigint id PK
        bigint user_id FK
        varchar caption "Instagram caption, max 2200자"
        varchar status "DRAFT/SCHEDULED/PUBLISHING/UPLOADED/FAILED"
        varchar fail_reason "nullable"
        timestamp scheduled_at "nullable"
        timestamp published_at "nullable"
        varchar instagram_media_id "nullable, 게시 후 추적"
        timestamp created_at
        timestamp updated_at
        timestamp deleted_at "nullable, soft delete"
    }

    MEDIA {
        bigint id PK
        bigint content_id FK
        varchar type "VIDEO/THUMBNAIL/EDITED_THUMBNAIL"
        varchar url
        varchar original_file_name
        bigint file_size "bytes"
        int sort_order "기본 0"
        timestamp created_at
        timestamp updated_at
        timestamp deleted_at "nullable"
    }

    PUBLISH_LOG {
        bigint id PK
        bigint content_id FK
        varchar action "PUBLISH/SCHEDULE/CANCEL/RETRY"
        varchar result "SUCCESS/FAILED"
        varchar detail "nullable, 에러 메시지 등"
        varchar instagram_media_id "nullable"
        timestamp created_at
    }

    AI_ANALYSIS_LOG {
        bigint id PK
        bigint content_id FK
        varchar type "THUMBNAIL_EXTRACT/TEXT_SUGGEST"
        varchar status "REQUESTED/COMPLETED/FAILED"
        varchar request_payload "nullable, JSON"
        varchar response_payload "nullable, JSON"
        timestamp created_at
    }
```

### Entity 설계

**Content**

```kotlin
@Entity
@Table(name = "contents")
@SQLRestriction("deleted_at IS NULL")
class Content(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User,

    @Column(length = 2200)
    var caption: String? = null,

    @Enumerated(EnumType.STRING)
    var status: ContentStatus = ContentStatus.DRAFT,

    var failReason: String? = null,
    var scheduledAt: LocalDateTime? = null,
    var publishedAt: LocalDateTime? = null,
    var instagramMediaId: String? = null,
) : BaseEntity()
```

**Media**

```kotlin
@Entity
@Table(name = "media")
@SQLRestriction("deleted_at IS NULL")
class Media(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "content_id", nullable = false)
    val content: Content,

    @Enumerated(EnumType.STRING)
    val type: MediaType,

    var url: String,
    val originalFileName: String,
    val fileSize: Long,
    var sortOrder: Int = 0,
) : BaseEntity()
```

**PublishLog**

```kotlin
@Entity
@Table(name = "publish_logs")
class PublishLog(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "content_id", nullable = false)
    val content: Content,

    @Enumerated(EnumType.STRING)
    val action: PublishAction,

    @Enumerated(EnumType.STRING)
    val result: PublishResult,

    val detail: String? = null,
    val instagramMediaId: String? = null,

    @CreatedDate
    var createdAt: LocalDateTime = LocalDateTime.MIN,
)
```

**AiAnalysisLog**

```kotlin
@Entity
@Table(name = "ai_analysis_logs")
class AiAnalysisLog(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "content_id", nullable = false)
    val content: Content,

    @Enumerated(EnumType.STRING)
    val type: AiAnalysisType,

    @Enumerated(EnumType.STRING)
    var status: AiAnalysisStatus = AiAnalysisStatus.REQUESTED,

    var requestPayload: String? = null,
    var responsePayload: String? = null,

    @CreatedDate
    var createdAt: LocalDateTime = LocalDateTime.MIN,
)
```

### Enum 정의

```kotlin
enum class ContentStatus {
    DRAFT,       // 임시저장
    SCHEDULED,   // 예약 대기
    PUBLISHING,  // 게시 진행 중
    UPLOADED,    // 게시 완료
    FAILED,      // 게시 실패
}

enum class MediaType {
    VIDEO,              // 릴스 영상
    THUMBNAIL,          // 원본 썸네일 (FE 프레임 캡처 or AI 추출)
    EDITED_THUMBNAIL,   // 에디터 편집 결과
}

enum class PublishAction {
    PUBLISH,   // 즉시 게시
    SCHEDULE,  // 예약 등록
    CANCEL,    // 예약 취소
    RETRY,     // 재시도
}

enum class PublishResult {
    SUCCESS,
    FAILED,
}

enum class AiAnalysisType {
    THUMBNAIL_EXTRACT,  // AI 썸네일 추출
    TEXT_SUGGEST,        // AI 텍스트 제안
}

enum class AiAnalysisStatus {
    REQUESTED,
    COMPLETED,
    FAILED,
}
```

### 상태 전이

```mermaid
stateDiagram-v2
    [*] --> DRAFT : Content 생성
    DRAFT --> SCHEDULED : 예약 게시
    DRAFT --> PUBLISHING : 즉시 게시
    SCHEDULED --> PUBLISHING : 예약 시간 도래 (batch)
    SCHEDULED --> DRAFT : 예약 취소
    PUBLISHING --> UPLOADED : 인스타 게시 성공
    PUBLISHING --> FAILED : 인스타 게시 실패
    FAILED --> PUBLISHING : 사용자 재시도
    FAILED --> DRAFT : 수정 후 재시도
```

---

## API 설계

### POST /api/v1/contents

Content 생성 (DRAFT). **인증 필요**.

**Request**

```json
{
  "caption": "릴스 캡션 텍스트"
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| caption | string | | 인스타그램 캡션 (nullable, 최대 2,200자) |

**Response** `201 Created`

```json
{
  "id": 1,
  "caption": "릴스 캡션 텍스트",
  "status": "DRAFT",
  "media": [],
  "scheduledAt": null,
  "publishedAt": null,
  "createdAt": "2026-03-01T12:00:00",
  "updatedAt": "2026-03-01T12:00:00"
}
```

---

### POST /api/v1/contents/{id}/media

Media 업로드용 Presigned URL 발급. **인증 필요**.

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
| fileSize | number | O | 파일 크기 (bytes) |

**Response** `200 OK`

```json
{
  "mediaId": 1,
  "presignedUrl": "https://storage.example.com/...",
  "expiresIn": 3600
}
```

> FE가 presignedUrl로 직접 스토리지에 업로드.
> 업로드 완료 후 별도 콜백 불필요 — Media 생성 시점에 URL이 확정됨.

---

### PATCH /api/v1/contents/{id}

Content 수정. **인증 필요**. 본인 콘텐츠만.

**Request**

```json
{
  "caption": "수정된 캡션",
  "scheduledAt": "2026-03-05T18:00:00"
}
```

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| caption | string | | 캡션 수정 |
| scheduledAt | string | | 예약 시간 수정 (ISO 8601) |

**Response** `200 OK` — ContentResponse

---

### POST /api/v1/contents/{id}/publish

즉시 게시. **인증 필요**. DRAFT 또는 FAILED 상태에서만 가능.

**Request** — Body 없음.

**Response** `200 OK`

```json
{
  "id": 1,
  "status": "PUBLISHING",
  ...
}
```

> 비동기 처리: 응답은 PUBLISHING 상태로 즉시 반환.
> Instagram API 호출 결과는 PublishLog에 기록.
> 완료/실패 시 status 업데이트.

---

### POST /api/v1/contents/{id}/schedule

예약 게시. **인증 필요**. DRAFT 상태에서만 가능.

**Request**

```json
{
  "scheduledAt": "2026-03-05T18:00:00"
}
```

**Response** `200 OK` — ContentResponse (status: SCHEDULED)

---

### POST /api/v1/contents/{id}/cancel-schedule

예약 취소. **인증 필요**. SCHEDULED 상태에서만 가능.

**Request** — Body 없음.

**Response** `200 OK` — ContentResponse (status: DRAFT)

---

### DELETE /api/v1/contents/{id}

Content 삭제 (soft delete). **인증 필요**. 본인 콘텐츠만.
PUBLISHING 상태에서는 삭제 불가.

**Response** `204 No Content`

---

### GET /api/v1/contents

보관함 목록 조회 (페이지네이션). **인증 필요**. 본인 콘텐츠만.

**Query Parameters**

| 파라미터 | 타입 | 기본값 | 설명 |
|----------|------|--------|------|
| status | string | | 상태 필터 (`DRAFT`, `SCHEDULED`, `UPLOADED`, `FAILED`) |
| page | number | 0 | 페이지 번호 |
| size | number | 20 | 페이지 크기 |
| sort | string | createdAt,desc | 정렬 |

**Response** `200 OK`

```json
{
  "stats": {
    "draftCount": 12,
    "scheduledCount": 5,
    "uploadedCount": 25
  },
  "content": [
    {
      "id": 1,
      "caption": "릴스 캡션",
      "status": "DRAFT",
      "thumbnailUrl": "https://...",
      "mediaType": "VIDEO",
      "scheduledAt": null,
      "createdAt": "2026-03-01T12:00:00"
    }
  ],
  "totalElements": 42,
  "totalPages": 3,
  ...
}
```

> **stats** (QuickStats): 본인 콘텐츠의 상태별 카운트. FE 보관함 탭 배지 표시용.
> **thumbnailUrl**: EDITED_THUMBNAIL > THUMBNAIL 우선순위로 반환. 없으면 null.
> **mediaType**: 콘텐츠의 주 미디어 타입 (VIDEO/IMAGE). FE 그리드 카드에서 타입 아이콘 표시용.

---

### GET /api/v1/contents/{id}

Content 상세 조회. **인증 필요**. 본인 콘텐츠만.

**Response** `200 OK` — ContentDetailResponse

```json
{
  "id": 1,
  "caption": "릴스 캡션",
  "status": "DRAFT",
  "failReason": null,
  "scheduledAt": null,
  "publishedAt": null,
  "instagramMediaId": null,
  "media": [
    {
      "id": 1,
      "type": "VIDEO",
      "url": "https://...",
      "originalFileName": "my-reels.mp4",
      "fileSize": 52428800,
      "sortOrder": 0
    },
    {
      "id": 2,
      "type": "THUMBNAIL",
      "url": "https://...",
      "originalFileName": "thumb.jpg",
      "fileSize": 204800,
      "sortOrder": 0
    }
  ],
  "createdAt": "2026-03-01T12:00:00",
  "updatedAt": "2026-03-01T12:00:00"
}
```

---

## 비즈니스 규칙

1. Content는 본인 것만 조회/수정/삭제 가능
2. 상태 전이 규칙 위반 시 에러 (예: UPLOADED 상태에서 publish 호출 불가)
3. 예약 게시 시 scheduledAt은 현재 시각 이후여야 함
4. PUBLISHING 상태 Content는 수정/삭제 불가
5. 즉시 게시 시 인스타그램 계정 연결 필수 (미연결 시 에러)
6. 썸네일은 optional — FE에서 전달하면 사용, 없으면 null (향후 AI 추출)
7. Media 파일 크기 제한: 영상 100MB, 이미지 10MB (Presigned URL 발급 시 검증)
8. caption 길이 제한: 최대 2,200자 (Instagram 제한과 동일)
9. 목록 API는 QuickStats (상태별 카운트)를 포함 — FE 보관함 탭 배지 표시용

---

## 에러 코드

| code | title | message | HTTP | 상황 |
|------|-------|---------|------|------|
| CT001 | Content Not Found | 콘텐츠를 찾을 수 없습니다 | 404 | 존재하지 않는 Content ID |
| CT002 | Invalid Status Transition | 현재 상태에서 수행할 수 없는 동작입니다 | 400 | 상태 전이 규칙 위반 |
| CT003 | Instagram Not Connected | 인스타그램 계정 연결이 필요합니다 | 400 | 게시 시 인스타 미연결 |
| CT004 | File Size Exceeded | 파일 크기가 제한을 초과했습니다 | 400 | 영상 100MB / 이미지 10MB 초과 |
| CT005 | Content Access Denied | 본인의 콘텐츠만 접근할 수 있습니다 | 403 | 타인 콘텐츠 접근 |
| CT006 | Schedule Time Invalid | 예약 시간은 현재 이후여야 합니다 | 400 | 과거 시간 예약 |
| CT007 | Publish Failed | 인스타그램 게시에 실패했습니다 | 502 | Instagram API 호출 실패 |
| CT008 | Caption Too Long | 캡션은 2,200자를 초과할 수 없습니다 | 400 | caption 길이 초과 |

---

## 테스트 시나리오

### Content CRUD

- [x] Content 생성 (DRAFT) — caption 있는 경우
- [x] Content 생성 (DRAFT) — caption 없는 경우 (빈 body)
- [x] Content 수정 — caption 변경
- [x] Content 수정 — PUBLISHING 상태에서 수정 시도 → CT002
- [x] Content 삭제 (soft delete)
- [x] Content 삭제 — PUBLISHING 상태에서 삭제 시도 → CT002
- [x] Content 조회 — 본인 것만 조회 가능
- [x] Content 조회 — 타인 콘텐츠 접근 → CT005
- [x] Content 목록 — status 필터 동작 확인
- [x] Content 목록 — 페이지네이션 동작 확인
- [x] Content 목록 — QuickStats (상태별 카운트) 정확성 확인
- [x] Content 목록 — thumbnailUrl 우선순위 (EDITED_THUMBNAIL > THUMBNAIL)
- [x] Content 생성 — caption 2,200자 초과 시 검증 에러

### Media

- [x] Presigned URL 발급 — VIDEO 타입
- [x] Presigned URL 발급 — THUMBNAIL 타입
- [x] Presigned URL 발급 — 파일 크기 초과 → CT004
- [x] Presigned URL 발급 — 존재하지 않는 Content → CT001

### 게시

- [x] 즉시 게시 — DRAFT 상태에서 성공
- [x] 즉시 게시 — FAILED 상태에서 재시도 성공
- [x] 즉시 게시 — 인스타 미연결 → CT003
- [x] 즉시 게시 — UPLOADED 상태에서 시도 → CT002
- [x] 예약 게시 — 정상 등록
- [x] 예약 게시 — 과거 시간 → CT006
- [x] 예약 취소 — SCHEDULED → DRAFT
- [x] 예약 취소 — DRAFT 상태에서 시도 → CT002

### Batch (예약 게시)

- [ ] 예약 시간 도래한 Content를 PUBLISHING으로 전이
- [ ] Instagram API 호출 성공 → UPLOADED + PublishLog 기록
- [ ] Instagram API 호출 실패 → FAILED + PublishLog 기록 + failReason 저장

---

## 파일 변경 예상

### 1차: Content CRUD + 보관함

| 파일 | 작업 | 설명 |
|------|------|------|
| `common/.../exception/ErrorCode.kt` | 수정 | CT001~CT008 추가 |
| `api/.../content/entity/Content.kt` | 생성 | Content 엔티티 |
| `api/.../content/entity/Media.kt` | 생성 | Media 엔티티 |
| `api/.../content/entity/ContentStatus.kt` | 생성 | 상태 enum |
| `api/.../content/entity/MediaType.kt` | 생성 | 미디어 타입 enum |
| `api/.../content/repository/ContentRepository.kt` | 생성 | Content JPA Repository |
| `api/.../content/repository/MediaRepository.kt` | 생성 | Media JPA Repository |
| `api/.../content/service/ContentService.kt` | 생성 | Content CRUD |
| `api/.../content/service/MediaService.kt` | 생성 | Media + Presigned URL (패턴 선설계) |
| `api/.../content/validator/ContentValidator.kt` | 생성 | 상태 전이 검증, 권한 검증, caption 검증 |
| `api/.../content/facade/ContentFacade.kt` | 생성 | Controller - Service 중재 |
| `api/.../content/controller/ContentController.kt` | 생성 | REST API (8개 엔드포인트) |
| `api/.../content/dto/*.kt` | 생성 | Request/Response DTO |
| `api/.../content/exception/*.kt` | 생성 | 도메인 예외 클래스 |
| `api/src/main/resources/db/migration/V3__create_contents.sql` | 생성 | Flyway 마이그레이션 |
| `docs/for-fe/content.md` | 생성 | FE 가이드 |

### 2차: 업로드 + 인스타 게시 + 예약

| 파일 | 작업 | 설명 |
|------|------|------|
| `api/.../content/entity/PublishLog.kt` | 생성 | 게시 이력 |
| `api/.../content/entity/PublishAction.kt` | 생성 | 게시 액션 enum |
| `api/.../content/entity/PublishResult.kt` | 생성 | 게시 결과 enum |
| `api/.../content/repository/PublishLogRepository.kt` | 생성 | PublishLog Repository |
| `api/.../content/service/PublishService.kt` | 생성 | Instagram 게시 로직 |
| `batch/.../job/ScheduledPublishJob.kt` | 생성 | 예약 게시 배치 |

### 3차: AI

| 파일 | 작업 | 설명 |
|------|------|------|
| `api/.../content/entity/AiAnalysisLog.kt` | 생성 | AI 분석 이력 |
| `api/.../content/entity/AiAnalysisType.kt` | 생성 | AI 분석 타입 enum |
| `api/.../content/entity/AiAnalysisStatus.kt` | 생성 | AI 분석 상태 enum |
| `api/.../content/repository/AiAnalysisLogRepository.kt` | 생성 | AiAnalysisLog Repository |

---

## 미결 사항

- **스토리지 선택 (S3 vs GCS)**: 미정. Presigned URL 패턴으로 선설계하되, 스토리지 구현은 결정 후 연동
- **Instagram Graph API 상세**: Content Publishing API의 비동기 폴링 주기, Rate Limit 대응 전략은 2차 구현 시 상세화
- **AI 도입 시점**: AI 썸네일 추출 + 텍스트 제안은 3차 별도 SPEC으로 분리 예정

## 해결된 사항

- **caption vs title**: Instagram API에 `title` 필드 없음. `caption` 단일 필드로 관리 (최대 2,200자). 앱 내 별도 title은 필요 시 추후 추가
- **파일 크기 제한**: Instagram 릴스 제한이 100MB이므로 영상 100MB로 확정. 이미지는 10MB 유지
- **릴스 영상 스펙**: MOV/MP4, H264/HEVC, 9:16 권장, 최대 90초
- **QuickStats**: 목록 API 응답에 상태별 카운트 포함 (draftCount, scheduledCount, uploadedCount)
- **thumbnailUrl**: 목록 API ContentSummaryResponse에 포함 — EDITED_THUMBNAIL > THUMBNAIL 우선순위
