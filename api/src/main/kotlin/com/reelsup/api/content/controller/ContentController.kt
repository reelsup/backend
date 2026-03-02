package com.reelsup.api.content.controller

import com.reelsup.api.config.auth.CurrentUserId
import com.reelsup.api.content.dto.ContentListResponse
import com.reelsup.api.content.dto.ContentResponse
import com.reelsup.api.content.dto.CreateContentRequest
import com.reelsup.api.content.dto.CreateMediaRequest
import com.reelsup.api.content.dto.MediaResponse
import com.reelsup.api.content.dto.PresignedUrlResponse
import com.reelsup.api.content.dto.ScheduleContentRequest
import com.reelsup.api.content.dto.UpdateContentRequest
import com.reelsup.api.content.facade.ContentFacade
import com.reelsup.common.Constants.DEFAULT_PAGE_SIZE
import com.reelsup.common.dto.PaginatedResult
import com.reelsup.common.enums.ContentStatus
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.data.domain.Pageable
import org.springframework.data.web.PageableDefault
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@Tag(name = "콘텐츠", description = "콘텐츠 CRUD, 미디어 업로드, 게시, 예약")
@RestController
@RequestMapping("/api/v1/contents")
@Suppress("TooManyFunctions")
class ContentController(
    private val contentFacade: ContentFacade,
) {
    @Operation(
        summary = "콘텐츠 생성",
        description =
            "DRAFT 상태의 빈 콘텐츠를 생성합니다.\n\n" +
                "### 요청 예시\n" +
                "```json\n" +
                "{ \"caption\": \"오늘의 릴스 #reelsup\" }\n" +
                "```\n" +
                "- `caption`은 선택 사항 (null 허용), 최대 2,200자\n" +
                "- 생성 후 미디어 업로드 → 게시/예약 순서로 진행",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "201", description = "콘텐츠 생성 성공"),
            ApiResponse(responseCode = "400", description = "CT008: 캡션 2,200자 초과 / C001: 요청 body 검증 실패"),
            ApiResponse(responseCode = "401", description = "A001: 인증 실패"),
        ],
    )
    @PostMapping
    fun createContent(
        @CurrentUserId userId: Long,
        @Valid @RequestBody request: CreateContentRequest,
    ): ResponseEntity<ContentResponse> {
        val response = contentFacade.createContent(userId, request)
        return ResponseEntity.status(HttpStatus.CREATED).body(response)
    }

    @Operation(
        summary = "콘텐츠 상세 조회",
        description =
            "본인의 콘텐츠를 상세 조회합니다.\n\n" +
                "### 응답 포함 정보\n" +
                "- 콘텐츠 기본 정보 (caption, status)\n" +
                "- 첨부 미디어 목록 (type, originalFileName, status)\n" +
                "- 예약 시간 (scheduledAt, SCHEDULED 상태일 때)\n" +
                "- 게시 결과 (instagramMediaId, UPLOADED 상태일 때)",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "조회 성공"),
            ApiResponse(responseCode = "401", description = "A001: 인증 실패"),
            ApiResponse(responseCode = "403", description = "CT005: 본인의 콘텐츠가 아님"),
            ApiResponse(responseCode = "404", description = "CT001: 존재하지 않는 콘텐츠 ID"),
        ],
    )
    @GetMapping("/{id}")
    fun getContent(
        @CurrentUserId userId: Long,
        @Parameter(description = "콘텐츠 ID", example = "1") @PathVariable id: Long,
    ): ContentResponse = contentFacade.getContent(userId, id)

    @Operation(
        summary = "콘텐츠 목록 조회",
        description =
            "본인의 콘텐츠 목록을 페이지네이션으로 조회합니다.\n\n" +
                "### 필터링\n" +
                "- `status` 파라미터로 상태별 필터 가능\n" +
                "```\n" +
                "DRAFT      → 작성 중 (기본)\n" +
                "SCHEDULED  → 예약 게시 대기\n" +
                "PUBLISHING → 게시 진행 중\n" +
                "UPLOADED   → 게시 완료\n" +
                "FAILED     → 게시 실패\n" +
                "```\n\n" +
                "### 페이지네이션\n" +
                "- `page`: 페이지 번호 (0부터 시작, 기본 0)\n" +
                "- `size`: 페이지 크기 (기본 20)\n" +
                "- `sort`: 정렬 (예: `createdAt,desc`)",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "조회 성공"),
            ApiResponse(responseCode = "401", description = "A001: 인증 실패"),
        ],
    )
    @GetMapping
    fun getContents(
        @CurrentUserId userId: Long,
        @Parameter(description = "상태 필터 (DRAFT / SCHEDULED / PUBLISHING / UPLOADED / FAILED)", example = "DRAFT")
        @RequestParam(required = false)
        status: ContentStatus?,
        @ParameterObject @PageableDefault(size = DEFAULT_PAGE_SIZE) pageable: Pageable,
    ): PaginatedResult<ContentListResponse> = contentFacade.getContents(userId, status, pageable)

    @Operation(
        summary = "콘텐츠 수정",
        description =
            "전달한 필드만 변경합니다 (partial update).\n\n" +
                "### 요청 예시\n" +
                "```json\n" +
                "{ \"caption\": \"수정된 캡션 #updated\" }\n" +
                "```\n" +
                "- `caption`은 null 허용, 최대 2,200자\n" +
                "- PUBLISHING 상태에서는 수정 불가 (게시 진행 중)",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "수정 성공"),
            ApiResponse(responseCode = "400", description = "CT002: PUBLISHING 상태에서 수정 불가 / CT008: 캡션 2,200자 초과"),
            ApiResponse(responseCode = "401", description = "A001: 인증 실패"),
            ApiResponse(responseCode = "403", description = "CT005: 본인의 콘텐츠가 아님"),
            ApiResponse(responseCode = "404", description = "CT001: 존재하지 않는 콘텐츠 ID"),
        ],
    )
    @PatchMapping("/{id}")
    fun updateContent(
        @CurrentUserId userId: Long,
        @Parameter(description = "콘텐츠 ID", example = "1") @PathVariable id: Long,
        @Valid @RequestBody request: UpdateContentRequest,
    ): ContentResponse = contentFacade.updateContent(userId, id, request)

    @Operation(
        summary = "콘텐츠 삭제",
        description =
            "콘텐츠를 soft delete 합니다.\n\n" +
                "### 동작\n" +
                "- DB에서 물리 삭제하지 않고 `deletedAt` 타임스탬프를 기록\n" +
                "- 삭제 후 목록 조회에서 자동 제외\n" +
                "- PUBLISHING 상태에서는 삭제 불가 (게시 진행 중)",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "삭제 성공"),
            ApiResponse(responseCode = "400", description = "CT002: PUBLISHING 상태에서 삭제 불가"),
            ApiResponse(responseCode = "401", description = "A001: 인증 실패"),
            ApiResponse(responseCode = "403", description = "CT005: 본인의 콘텐츠가 아님"),
            ApiResponse(responseCode = "404", description = "CT001: 존재하지 않는 콘텐츠 ID"),
        ],
    )
    @DeleteMapping("/{id}")
    fun deleteContent(
        @CurrentUserId userId: Long,
        @Parameter(description = "콘텐츠 ID", example = "1") @PathVariable id: Long,
    ): ResponseEntity<Void> {
        contentFacade.deleteContent(userId, id)
        return ResponseEntity.noContent().build()
    }

    @Operation(
        summary = "미디어 Presigned URL 발급",
        description =
            "미디어 메타데이터를 등록하고 S3 업로드용 Presigned URL을 발급받습니다.\n\n" +
                "### 요청 예시\n" +
                "```json\n" +
                "{\n" +
                "  \"type\": \"VIDEO\",\n" +
                "  \"originalFileName\": \"my-reels.mp4\",\n" +
                "  \"fileSize\": 52428800\n" +
                "}\n" +
                "```\n\n" +
                "### 미디어 타입별 제한\n" +
                "```\n" +
                "VIDEO             → 최대 100MB\n" +
                "THUMBNAIL         → 최대  10MB\n" +
                "EDITED_THUMBNAIL  → 최대  10MB\n" +
                "```\n\n" +
                "### 업로드 플로우\n" +
                "1. 이 API로 Presigned URL 발급\n" +
                "2. Presigned URL로 S3에 파일 직접 업로드 (PUT)\n" +
                "3. `POST /{contentId}/media/{mediaId}/confirm`으로 업로드 완료 확인",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Presigned URL 발급 성공"),
            ApiResponse(responseCode = "400", description = "CT004: 파일 크기 제한 초과 / C001: 필수 필드 누락"),
            ApiResponse(responseCode = "401", description = "A001: 인증 실패"),
            ApiResponse(responseCode = "403", description = "CT005: 본인의 콘텐츠가 아님"),
            ApiResponse(responseCode = "404", description = "CT001: 존재하지 않는 콘텐츠 ID"),
        ],
    )
    @PostMapping("/{id}/media")
    fun createMedia(
        @CurrentUserId userId: Long,
        @Parameter(description = "콘텐츠 ID", example = "1") @PathVariable id: Long,
        @Valid @RequestBody request: CreateMediaRequest,
    ): PresignedUrlResponse = contentFacade.createMedia(userId, id, request)

    @Operation(
        summary = "미디어 업로드 완료 확인",
        description =
            "Presigned URL로 S3 업로드 완료 후 호출합니다.\n\n" +
                "### 동작\n" +
                "- S3에 파일이 존재하는지 확인\n" +
                "- 미디어 상태: `PENDING` → `UPLOADED`\n" +
                "- 이 API를 호출해야 콘텐츠 게시 시 해당 미디어가 포함됩니다",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "업로드 확인 성공"),
            ApiResponse(responseCode = "401", description = "A001: 인증 실패"),
            ApiResponse(responseCode = "403", description = "CT005: 본인의 콘텐츠가 아님"),
            ApiResponse(responseCode = "404", description = "CT001: 존재하지 않는 콘텐츠 ID / CT009: 존재하지 않는 미디어 ID"),
        ],
    )
    @PostMapping("/{contentId}/media/{mediaId}/confirm")
    fun confirmMedia(
        @CurrentUserId userId: Long,
        @Parameter(description = "콘텐츠 ID", example = "1") @PathVariable contentId: Long,
        @Parameter(description = "미디어 ID", example = "10") @PathVariable mediaId: Long,
    ): MediaResponse = contentFacade.confirmMedia(userId, contentId, mediaId)

    @Operation(
        summary = "콘텐츠 즉시 게시",
        description =
            "콘텐츠를 Instagram에 즉시 게시합니다.\n\n" +
                "### 동작\n" +
                "1. 콘텐츠 상태를 `PUBLISHING`으로 변경\n" +
                "2. 비동기로 Instagram API 호출\n" +
                "3. 성공 시 `UPLOADED`, 실패 시 `FAILED`로 전환\n\n" +
                "### 사전 조건\n" +
                "- 콘텐츠 상태: `DRAFT` 또는 `FAILED`\n" +
                "- 사용자 Instagram 계정 연결 필수 (`instagramConnected = true`)\n" +
                "- 응답 시점의 status는 `PUBLISHING` (비동기 완료 전)",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "게시 요청 성공 (비동기 처리 시작)"),
            ApiResponse(responseCode = "400", description = "CT002: DRAFT 또는 FAILED 상태에서만 게시 가능 / CT003: 인스타그램 계정 미연결"),
            ApiResponse(responseCode = "401", description = "A001: 인증 실패"),
            ApiResponse(responseCode = "403", description = "CT005: 본인의 콘텐츠가 아님"),
            ApiResponse(responseCode = "404", description = "CT001: 존재하지 않는 콘텐츠 ID"),
            ApiResponse(responseCode = "502", description = "CT007: 인스타그램 게시 실패"),
        ],
    )
    @PostMapping("/{id}/publish")
    fun publishContent(
        @CurrentUserId userId: Long,
        @Parameter(description = "콘텐츠 ID", example = "1") @PathVariable id: Long,
    ): ContentResponse = contentFacade.publishContent(userId, id)

    @Operation(
        summary = "콘텐츠 예약 게시",
        description =
            "지정한 시간에 자동으로 게시되도록 예약합니다.\n\n" +
                "### 요청 예시\n" +
                "```json\n" +
                "{ \"scheduledAt\": \"2026-03-08T15:00:00\" }\n" +
                "```\n\n" +
                "### 동작\n" +
                "- 콘텐츠 상태: `DRAFT` → `SCHEDULED`\n" +
                "- 예약 시간이 되면 배치 스케줄러가 자동 게시\n" +
                "- `scheduledAt`은 현재 시간 이후여야 함 (ISO 8601)\n" +
                "- DRAFT 상태에서만 예약 가능",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "예약 성공"),
            ApiResponse(
                responseCode = "400",
                description = "CT002: DRAFT 상태에서만 예약 가능 / CT006: 예약 시간이 현재 이전 / C001: scheduledAt 누락",
            ),
            ApiResponse(responseCode = "401", description = "A001: 인증 실패"),
            ApiResponse(responseCode = "403", description = "CT005: 본인의 콘텐츠가 아님"),
            ApiResponse(responseCode = "404", description = "CT001: 존재하지 않는 콘텐츠 ID"),
        ],
    )
    @PostMapping("/{id}/schedule")
    fun scheduleContent(
        @CurrentUserId userId: Long,
        @Parameter(description = "콘텐츠 ID", example = "1") @PathVariable id: Long,
        @Valid @RequestBody request: ScheduleContentRequest,
    ): ContentResponse = contentFacade.scheduleContent(userId, id, request)

    @Operation(
        summary = "예약 취소",
        description =
            "예약된 콘텐츠를 DRAFT 상태로 되돌립니다.\n\n" +
                "### 동작\n" +
                "- 콘텐츠 상태: `SCHEDULED` → `DRAFT`\n" +
                "- `scheduledAt` 값이 null로 초기화\n" +
                "- SCHEDULED 상태에서만 취소 가능",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "예약 취소 성공"),
            ApiResponse(responseCode = "400", description = "CT002: SCHEDULED 상태에서만 예약 취소 가능"),
            ApiResponse(responseCode = "401", description = "A001: 인증 실패"),
            ApiResponse(responseCode = "403", description = "CT005: 본인의 콘텐츠가 아님"),
            ApiResponse(responseCode = "404", description = "CT001: 존재하지 않는 콘텐츠 ID"),
        ],
    )
    @PostMapping("/{id}/cancel-schedule")
    fun cancelSchedule(
        @CurrentUserId userId: Long,
        @Parameter(description = "콘텐츠 ID", example = "1") @PathVariable id: Long,
    ): ContentResponse = contentFacade.cancelSchedule(userId, id)
}
