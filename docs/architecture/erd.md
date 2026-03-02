# ERD (Entity Relationship Diagram)

> 전체 데이터 모델 — 테이블 5개 (2026.03.01 기준)

---

## 전체 ERD

```mermaid
erDiagram
    USER ||--o{ CONTENT : creates
    CONTENT ||--o{ MEDIA : has
    CONTENT ||--o{ PUBLISH_LOG : tracks
    CONTENT ||--o{ AI_ANALYSIS_LOG : analyzes

    USER {
        bigint id PK "BIGSERIAL"
        varchar provider "GOOGLE/APPLE/INSTAGRAM/MASTER"
        varchar provider_id "OAuth 제공자별 ID"
        varchar email "UNIQUE"
        varchar nickname
        varchar profile_image_url "nullable"
        varchar role "USER/MASTER"
        timestamp created_at
        timestamp updated_at
        timestamp deleted_at "nullable, soft delete"
    }

    CONTENT {
        bigint id PK "BIGSERIAL"
        bigint user_id FK "NOT NULL"
        varchar caption "nullable, max 2200자"
        varchar status "DRAFT/SCHEDULED/PUBLISHING/UPLOADED/FAILED"
        varchar fail_reason "nullable"
        timestamp scheduled_at "nullable"
        timestamp published_at "nullable"
        varchar instagram_media_id "nullable"
        timestamp created_at
        timestamp updated_at
        timestamp deleted_at "nullable, soft delete"
    }

    MEDIA {
        bigint id PK "BIGSERIAL"
        bigint content_id FK "NOT NULL"
        varchar type "VIDEO/THUMBNAIL/EDITED_THUMBNAIL"
        varchar url
        varchar original_file_name
        bigint file_size "bytes"
        varchar status "PENDING/UPLOADED"
        varchar storage_key "S3 object key"
        int sort_order "기본 0"
        timestamp created_at
        timestamp updated_at
        timestamp deleted_at "nullable, soft delete"
    }

    PUBLISH_LOG {
        bigint id PK "BIGSERIAL"
        bigint content_id FK "NOT NULL"
        varchar action "PUBLISH/SCHEDULE/CANCEL/RETRY"
        varchar result "SUCCESS/FAILED"
        varchar detail "nullable"
        varchar instagram_media_id "nullable"
        timestamp created_at
    }

    AI_ANALYSIS_LOG {
        bigint id PK "BIGSERIAL"
        bigint content_id FK "NOT NULL"
        varchar type "THUMBNAIL_EXTRACT/TEXT_SUGGEST"
        varchar status "REQUESTED/COMPLETED/FAILED"
        text request_payload "nullable, JSON"
        text response_payload "nullable, JSON"
        timestamp created_at
    }
```

---

## 테이블 요약

| 테이블 | 구현 차수 | 설명 | BaseEntity | soft delete |
|--------|-----------|------|------------|-------------|
| `users` | 완료 | 소셜 로그인 사용자 | O | O |
| `contents` | 1차 | 콘텐츠 (릴스/사진) | O | O |
| `media` | 1차 | 미디어 파일 메타데이터 | O | O |
| `publish_logs` | 2차 | 인스타 게시 이력 | X | X |
| `ai_analysis_logs` | 3차 | AI 분석 요청/결과 | X | X |

---

## 관계

```
USER (1) ──< CONTENT (N)           사용자가 콘텐츠를 생성
CONTENT (1) ──< MEDIA (N)          콘텐츠에 미디어 첨부 (영상, 썸네일 등)
CONTENT (1) ──< PUBLISH_LOG (N)    게시 시도마다 이력 추적
CONTENT (1) ──< AI_ANALYSIS_LOG (N) AI 분석 요청마다 이력 추적
```

---

## 설계 원칙

### BaseEntity 상속 (핵심 테이블)

`users`, `contents`, `media`는 `BaseEntity`를 상속한다:

- `id` (BIGSERIAL, PK) — 자동 증가
- `createdAt` / `updatedAt` — `@CreatedDate` / `@LastModifiedDate` 자동 감사
- `deletedAt` — soft delete (`@SQLRestriction("deleted_at IS NULL")`)

### 이력 테이블 (append-only)

`publish_logs`, `ai_analysis_logs`는 BaseEntity를 **상속하지 않는다**:

- `createdAt`만 보유 — 수정/삭제 불필요
- append-only 로그 성격 — 한번 기록 후 변경 없음
- soft delete 미적용 — 이력은 삭제하지 않음

### Enum 저장 방식

모든 enum은 `@Enumerated(EnumType.STRING)`으로 문자열 저장:

| Enum | 위치 | 값 |
|------|------|-----|
| AuthProvider | common | `GOOGLE`, `APPLE`, `INSTAGRAM`, `MASTER` |
| UserRole | common | `USER`, `MASTER` |
| ContentStatus | api/content | `DRAFT`, `SCHEDULED`, `PUBLISHING`, `UPLOADED`, `FAILED` |
| MediaType | api/content | `VIDEO`, `THUMBNAIL`, `EDITED_THUMBNAIL` |
| MediaStatus | api/content | `PENDING`, `UPLOADED` |
| PublishAction | api/content | `PUBLISH`, `SCHEDULE`, `CANCEL`, `RETRY` |
| PublishResult | api/content | `SUCCESS`, `FAILED` |
| AiAnalysisType | api/content | `THUMBNAIL_EXTRACT`, `TEXT_SUGGEST` |
| AiAnalysisStatus | api/content | `REQUESTED`, `COMPLETED`, `FAILED` |

---

## Content 상태 전이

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

## Flyway 마이그레이션

| 파일 | 내용 |
|------|------|
| `V1__create_users.sql` | users 테이블 + UK(provider, provider_id) |
| `V2__seed_master_user.sql` | 마스터 사용자 초기 데이터 |
| `V3__create_contents.sql` | contents + media 테이블 (1차) |
| `V4__add_media_status_and_storage_key.sql` | media 테이블 status, storage_key 컬럼 추가 (1차) |
| `V5__create_publish_logs.sql` | publish_logs 테이블 (2차) |
| `V6__create_ai_analysis_logs.sql` | ai_analysis_logs 테이블 (3차) |

---

## 향후 확장 예상

| 테이블 | 시점 | 설명 |
|--------|------|------|
| `subscriptions` | 결제 도입 시 | 사용자 구독 정보 |
| `payments` | 결제 도입 시 | 결제 이력 |
