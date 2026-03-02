package com.reelsup.api.content.controller

import com.reelsup.api.content.dto.ContentListResponse
import com.reelsup.api.content.dto.ContentResponse
import com.reelsup.api.content.dto.CreateContentRequest
import com.reelsup.api.content.dto.CreateMediaRequest
import com.reelsup.api.content.dto.MediaResponse
import com.reelsup.api.content.dto.PresignedUrlResponse
import com.reelsup.api.content.dto.ScheduleContentRequest
import com.reelsup.api.content.dto.UpdateContentRequest
import com.reelsup.api.content.facade.ContentFacade
import com.reelsup.common.dto.PaginatedResult
import com.reelsup.common.enums.ContentStatus
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.data.domain.Pageable
import org.springframework.data.web.PageableDefault
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/contents")
@Suppress("TooManyFunctions")
class ContentController(
    private val contentFacade: ContentFacade,
) {
    companion object {
        private const val DEFAULT_PAGE_SIZE = 20
    }

    @PostMapping
    fun createContent(
        authentication: Authentication,
        @Valid @RequestBody request: CreateContentRequest,
    ): ResponseEntity<ContentResponse> {
        val userId = requireUserId(authentication)
        val response = contentFacade.createContent(userId, request)
        return ResponseEntity.status(HttpStatus.CREATED).body(response)
    }

    @GetMapping("/{id}")
    fun getContent(
        authentication: Authentication,
        @PathVariable id: Long,
    ): ContentResponse {
        val userId = requireUserId(authentication)
        return contentFacade.getContent(userId, id)
    }

    @GetMapping
    fun getContents(
        authentication: Authentication,
        @RequestParam(required = false) status: ContentStatus?,
        @ParameterObject @PageableDefault(size = DEFAULT_PAGE_SIZE) pageable: Pageable,
    ): PaginatedResult<ContentListResponse> {
        val userId = requireUserId(authentication)
        return contentFacade.getContents(userId, status, pageable)
    }

    @PatchMapping("/{id}")
    fun updateContent(
        authentication: Authentication,
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateContentRequest,
    ): ContentResponse {
        val userId = requireUserId(authentication)
        return contentFacade.updateContent(userId, id, request)
    }

    @DeleteMapping("/{id}")
    fun deleteContent(
        authentication: Authentication,
        @PathVariable id: Long,
    ): ResponseEntity<Void> {
        val userId = requireUserId(authentication)
        contentFacade.deleteContent(userId, id)
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/{id}/media")
    fun createMedia(
        authentication: Authentication,
        @PathVariable id: Long,
        @Valid @RequestBody request: CreateMediaRequest,
    ): PresignedUrlResponse {
        val userId = requireUserId(authentication)
        return contentFacade.createMedia(userId, id, request)
    }

    @PostMapping("/{contentId}/media/{mediaId}/confirm")
    fun confirmMedia(
        authentication: Authentication,
        @PathVariable contentId: Long,
        @PathVariable mediaId: Long,
    ): MediaResponse {
        val userId = requireUserId(authentication)
        return contentFacade.confirmMedia(userId, contentId, mediaId)
    }

    @PostMapping("/{id}/publish")
    fun publishContent(
        authentication: Authentication,
        @PathVariable id: Long,
    ): ContentResponse {
        val userId = requireUserId(authentication)
        return contentFacade.publishContent(userId, id)
    }

    @PostMapping("/{id}/schedule")
    fun scheduleContent(
        authentication: Authentication,
        @PathVariable id: Long,
        @Valid @RequestBody request: ScheduleContentRequest,
    ): ContentResponse {
        val userId = requireUserId(authentication)
        return contentFacade.scheduleContent(userId, id, request)
    }

    @PostMapping("/{id}/cancel-schedule")
    fun cancelSchedule(
        authentication: Authentication,
        @PathVariable id: Long,
    ): ContentResponse {
        val userId = requireUserId(authentication)
        return contentFacade.cancelSchedule(userId, id)
    }

    private fun requireUserId(authentication: Authentication): Long =
        requireNotNull(authentication.principal as? Long) { "Authentication principal must be Long userId" }
}
