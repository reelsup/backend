# 잔여 기능 Mock 완성 Spec — Batch Job + PublishLog + AI 분석

## 개요

Content 도메인의 잔여 3개 기능(PublishLog, 예약 게시 Batch, AI 분석)을 인터페이스 추상화 + Mock 구현체로 완성한다.
실제 외부 연동(Instagram API, AI 모델 서버)은 2차/3차에서 Mock을 교체하는 방식으로 진행.

## 배경

현재 Content CRUD + 즉시 게시 + 예약(상태 전환만)은 구현 완료.
그러나 아래 3가지가 미구현:

1. **PublishLog** — 게시 시도/성공/실패 이력 기록 (내부 기록용, API 없음)
2. **예약 게시 Batch** — SCHEDULED 상태의 Content를 scheduledAt 도래 시 자동 게시
3. **AI 분석** — 캡션 추천 3개 + 해시태그 5개 반환 (동기 API)

## 기능 범위

### 포함

- PublishLog Entity + Repository (내부 기록용, FE 조회 API 없음)
- 게시 성공/실패 시 PublishLog 자동 기록
- `@Scheduled` 기반 예약 게시 (1분 폴링)
- AI 분석 동기 API (`POST /api/v1/contents/{id}/ai-analysis`)
- AiAnalysisLog Entity + Repository (이력 기록)
- 모든 외부 의존성은 Mock 구현체

### 제외 (향후)

- PublishLog FE 조회 API
- 실제 Instagram API 연동
- 실제 AI 모델 서버 연동
- AI 썸네일 추출 (영상 프레임 분석)
- AI 커스터마이징 (자연어 → 편집 명령)

---

## 1. PublishLog

### 1-1. Entity

```
PublishLog
├── id: Long (PK, auto)
├── contentId: Long (FK → contents)
├── action: PublishAction (PUBLISH, RETRY, SCHEDULED_PUBLISH)
├── result: PublishResultType (SUCCESS, FAILURE)
├── instagramMediaId: String? (성공 시)
├── failReason: String? (실패 시)
├── createdAt: LocalDateTime
```

### 1-2. Enum

```kotlin
enum class PublishAction { PUBLISH, RETRY, SCHEDULED_PUBLISH }
enum class PublishResultType { SUCCESS, FAILURE }
```

### 1-3. 기록 시점

| 시점 | action | result |
|------|--------|--------|
| 즉시 게시 성공 | PUBLISH | SUCCESS |
| 즉시 게시 실패 | PUBLISH | FAILURE |
| 재시도 성공 | RETRY | SUCCESS |
| 재시도 실패 | RETRY | FAILURE |
| 예약 게시 성공 | SCHEDULED_PUBLISH | SUCCESS |
| 예약 게시 실패 | SCHEDULED_PUBLISH | FAILURE |

> `ContentFacade.executePublish()`에서 성공/실패 시 PublishLog 기록 추가.
> 예약 게시는 별도 action으로 구분.

---

## 2. 예약 게시 Batch

### 2-1. 방식

`@Scheduled` (cron 1분 폴링) — Spring Batch 미사용.

**결정 근거**:
- 현재 규모에서 Spring Batch의 Job/Step/Reader/Writer는 과도
- 기존 AsyncConfig + EventListener 패턴과 일관성 유지
- `@Scheduled`로 충분하며, 대규모 확장 시 Spring Batch로 전환 가능

### 2-2. 동작 흐름

```
1분마다 실행 (@Scheduled)
  ↓
ContentRepository에서 SCHEDULED + scheduledAt <= now() 조회
  ↓
각 Content에 대해:
  - publishContent() 호출 (SCHEDULED → PUBLISHING 상태 전환)
  - ContentPublishEvent 발행 → 기존 비동기 게시 파이프라인 재사용
  ↓
성공/실패 시 PublishLog 기록 (action = SCHEDULED_PUBLISH)
```

### 2-3. 위치

**api 모듈**에 구현 (batch 모듈이 아닌 api 모듈).

**이유**: 예약 게시는 기존 ContentFacade/ContentService/EventListener를 그대로 재사용하는 단순 스케줄러.
별도 batch 모듈로 분리하면 Entity/Repository/Service를 모두 공유해야 하는 복잡성 발생.
향후 대규모 배치가 필요하면 batch 모듈에 Spring Batch Job으로 분리.

### 2-4. Repository 추가 메서드

```kotlin
// ContentRepository에 추가
fun findByStatusAndScheduledAtBefore(
    status: ContentStatus,
    scheduledAt: LocalDateTime,
): List<Content>
```

### 2-5. 동시 실행 방지

단일 인스턴스 환경에서는 `@Scheduled` 자체가 직렬 실행.
멀티 인스턴스 환경에서는 ShedLock 등 분산 락 도입 (향후 확장, 현재 미구현).

---

## 3. AI 분석

### 3-1. API 설계

#### POST /api/v1/contents/{contentId}/ai-analysis

**인증**: Bearer Token 필수

**Request**: Body 없음 (Content의 미디어/캡션 기반으로 분석)

**Response** (200 OK):
```json
{
  "success": true,
  "data": {
    "contentId": 1,
    "suggestedCaptions": [
      "오늘도 좋은 하루 되세요!",
      "일상의 작은 행복을 담았습니다",
      "소소한 일상 기록"
    ],
    "suggestedHashtags": [
      "#일상",
      "#daily",
      "#소통",
      "#instadaily",
      "#좋아요"
    ],
    "analyzedAt": "2026-03-02T10:00:00"
  }
}
```

**에러**:

| code | 상황 | HTTP |
|------|------|------|
| CT001 | Content를 찾을 수 없음 | 404 |
| CT005 | 본인의 Content가 아님 | 403 |
| AI001 | AI 분석 실패 (Mock에서는 미발생) | 502 |

### 3-2. AiAnalysisLog Entity

```
AiAnalysisLog
├── id: Long (PK, auto)
├── contentId: Long (FK → contents)
├── suggestedCaptions: String (JSON array as text)
├── suggestedHashtags: String (JSON array as text)
├── status: AiAnalysisStatus (SUCCESS, FAILURE)
├── failReason: String?
├── createdAt: LocalDateTime
```

### 3-3. Mock 구현체

```kotlin
interface AiAnalysisService {
    fun analyze(contentId: Long, caption: String?, mediaUrls: List<String>): AiAnalysisResult
}

data class AiAnalysisResult(
    val suggestedCaptions: List<String>,
    val suggestedHashtags: List<String>,
)
```

Mock은 고정 응답 반환:
- 캡션 3개: 하드코딩된 한글 캡션
- 해시태그 5개: 하드코딩된 해시태그

### 3-4. Facade 흐름

```
ContentController.analyzeContent(userId, contentId)
  → ContentFacade.analyzeContent(userId, contentId)
    → contentService.getContent(contentId)
    → contentValidator.validateOwnership(content, userId)
    → mediaService.getMediaByContentId(contentId)
    → aiAnalysisService.analyze(contentId, caption, mediaUrls)
    → AiAnalysisLog 저장 (성공/실패)
    → AiAnalysisResponse 반환
```

---

## 에러 코드

| code | title | message | HTTP | 비고 |
|------|-------|---------|------|------|
| AI001 | AI Analysis Failed | AI 분석에 실패했습니다 | 502 | 신규 |

기존 CT001, CT005 재사용.

---

## 데이터 모델 변경

### V6 마이그레이션: publish_logs + ai_analysis_logs

```sql
CREATE TABLE publish_logs (
    id BIGSERIAL PRIMARY KEY,
    content_id BIGINT NOT NULL REFERENCES contents(id),
    action VARCHAR(30) NOT NULL,
    result VARCHAR(20) NOT NULL,
    instagram_media_id VARCHAR(255),
    fail_reason VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_publish_logs_content_id ON publish_logs(content_id);

CREATE TABLE ai_analysis_logs (
    id BIGSERIAL PRIMARY KEY,
    content_id BIGINT NOT NULL REFERENCES contents(id),
    suggested_captions TEXT NOT NULL,
    suggested_hashtags TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    fail_reason VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_ai_analysis_logs_content_id ON ai_analysis_logs(content_id);
```

---

## 테스트 시나리오

### PublishLog
- [ ] 즉시 게시 성공 시 PublishLog(PUBLISH, SUCCESS) 기록 확인
- [ ] 즉시 게시 실패 시 PublishLog(PUBLISH, FAILURE) 기록 확인
- [ ] FAILED 재시도 성공 시 PublishLog(RETRY, SUCCESS) 기록 확인

### 예약 게시 Batch
- [ ] SCHEDULED + scheduledAt 도래 시 자동 게시 → UPLOADED 전환
- [ ] 예약 게시 실패 시 FAILED 전환 + PublishLog(SCHEDULED_PUBLISH, FAILURE) 기록
- [ ] scheduledAt 미도래 Content는 게시되지 않음

### AI 분석
- [ ] POST /api/v1/contents/{id}/ai-analysis → 200 + 캡션 3개 + 해시태그 5개
- [ ] 존재하지 않는 Content → 404 CT001
- [ ] 타인의 Content → 403 CT005
- [ ] AiAnalysisLog 기록 확인

---

## 파일 변경 예상

| 파일 | 작업 | 설명 |
|------|------|------|
| `api/src/main/resources/db/migration/V6__create_publish_logs_and_ai_analysis_logs.sql` | 생성 | 2개 테이블 마이그레이션 |
| `api/src/main/kotlin/com/reelsup/api/content/entity/PublishLog.kt` | 생성 | PublishLog 엔티티 |
| `api/src/main/kotlin/com/reelsup/api/content/entity/PublishAction.kt` | 생성 | Enum |
| `api/src/main/kotlin/com/reelsup/api/content/entity/PublishResultType.kt` | 생성 | Enum |
| `api/src/main/kotlin/com/reelsup/api/content/entity/AiAnalysisLog.kt` | 생성 | AiAnalysisLog 엔티티 |
| `api/src/main/kotlin/com/reelsup/api/content/entity/AiAnalysisStatus.kt` | 생성 | Enum |
| `api/src/main/kotlin/com/reelsup/api/content/repository/PublishLogRepository.kt` | 생성 | Repository |
| `api/src/main/kotlin/com/reelsup/api/content/repository/AiAnalysisLogRepository.kt` | 생성 | Repository |
| `api/src/main/kotlin/com/reelsup/api/content/service/PublishLogService.kt` | 생성 | 게시 이력 기록 서비스 |
| `api/src/main/kotlin/com/reelsup/api/content/service/ai/AiAnalysisService.kt` | 생성 | AI 분석 인터페이스 |
| `api/src/main/kotlin/com/reelsup/api/content/service/ai/MockAiAnalysisService.kt` | 생성 | Mock 구현체 |
| `api/src/main/kotlin/com/reelsup/api/content/dto/AiAnalysisResponse.kt` | 생성 | 응답 DTO |
| `api/src/main/kotlin/com/reelsup/api/content/scheduler/ScheduledPublishJob.kt` | 생성 | 예약 게시 스케줄러 |
| `api/src/main/kotlin/com/reelsup/api/content/facade/ContentFacade.kt` | 수정 | analyzeContent() 추가, executePublish()에 PublishLog 기록 |
| `api/src/main/kotlin/com/reelsup/api/content/controller/ContentController.kt` | 수정 | AI 분석 엔드포인트 추가 |
| `api/src/main/kotlin/com/reelsup/api/content/repository/ContentRepository.kt` | 수정 | 예약 게시 조회 메서드 추가 |
| `api/src/main/kotlin/com/reelsup/api/content/service/ContentService.kt` | 수정 | SCHEDULED → PUBLISHING 전환 허용 |
| `common/src/main/kotlin/com/reelsup/common/exception/ErrorCode.kt` | 수정 | AI001 추가 |
| `api/src/test/kotlin/com/reelsup/api/content/facade/ContentFacadeTest.kt` | 수정 | 신규 메서드 단위 테스트 |
| `api/src/e2eTest/kotlin/com/reelsup/api/content/ContentE2eTest.kt` | 수정 | AI 분석 + 예약 게시 E2E |

---

## 미결 사항

없음. 모든 결정 사항 확정.
