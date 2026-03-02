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
    @Operation(summary = "콘텐츠 생성", description = "DRAFT 상태의 빈 콘텐츠를 생성합니다. 캡션은 선택 사항입니다.")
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

    @Operation(summary = "콘텐츠 상세 조회", description = "본인의 콘텐츠를 상세 조회합니다.")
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

    @Operation(summary = "콘텐츠 목록 조회", description = "본인의 콘텐츠 목록을 QuickStats와 함께 페이지네이션으로 조회합니다. 상태별 필터링이 가능합니다.")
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

    @Operation(summary = "콘텐츠 수정", description = "전달한 필드만 변경합니다 (partial update).")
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

    @Operation(summary = "콘텐츠 삭제", description = "콘텐츠를 soft delete 합니다.")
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

    @Operation(summary = "미디어 Presigned URL 발급", description = "미디어 메타데이터를 등록하고 S3 업로드용 Presigned URL을 발급받습니다.")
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
        description = "Presigned URL로 S3 업로드 완료 후 호출합니다. 미디어 상태가 PENDING에서 UPLOADED로 변경됩니다.",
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

    @Operation(summary = "콘텐츠 즉시 게시", description = "콘텐츠를 Instagram에 즉시 게시합니다. 비동기 처리되며 응답 status는 PUBLISHING입니다.")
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
        description = "지정한 시간에 자동으로 게시되도록 예약합니다. DRAFT 상태에서만 가능합니다.",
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

    @Operation(summary = "예약 취소", description = "예약된 콘텐츠를 DRAFT 상태로 되돌립니다. SCHEDULED 상태에서만 가능합니다.")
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
