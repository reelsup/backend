package com.reelsup.api.user.controller

import com.reelsup.api.user.dto.CreateUserRequest
import com.reelsup.api.user.dto.UpdateUserRequest
import com.reelsup.api.user.dto.UserResponse
import com.reelsup.api.user.facade.UserFacade
import com.reelsup.common.Constants.DEFAULT_PAGE_SIZE
import com.reelsup.common.dto.PaginatedResult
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
import org.springframework.web.bind.annotation.RestController

@Tag(name = "사용자", description = "사용자 CRUD")
@RestController
@RequestMapping("/api/v1/users")
class UserController(
    private val userFacade: UserFacade,
) {
    @Operation(
        summary = "사용자 생성",
        description = "새 사용자를 생성합니다. 일반 FE 플로우에서는 로그인 시 자동 생성되므로 사용하지 않습니다. 인증 필요.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "201", description = "사용자 생성 성공"),
        ApiResponse(responseCode = "400", description = "필수 필드 누락 또는 이메일 형식 오류 (C001)"),
        ApiResponse(responseCode = "409", description = "이미 등록된 provider + providerId 조합 (U002)"),
    )
    @PostMapping
    fun createUser(
        @Valid @RequestBody request: CreateUserRequest,
    ): ResponseEntity<UserResponse> {
        val response = userFacade.createUser(request)
        return ResponseEntity.status(HttpStatus.CREATED).body(response)
    }

    @Operation(summary = "사용자 단건 조회", description = "ID로 사용자를 조회합니다. 인증 필요.")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 사용자 ID (U001)"),
    )
    @GetMapping("/{id}")
    fun getUser(
        @Parameter(description = "사용자 ID", example = "1") @PathVariable id: Long,
    ): UserResponse = userFacade.getUser(id)

    @Operation(summary = "사용자 목록 조회", description = "페이지네이션으로 사용자 목록을 조회합니다. 인증 필요.")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @GetMapping
    fun getUsers(
        @ParameterObject @PageableDefault(size = DEFAULT_PAGE_SIZE) pageable: Pageable,
    ): PaginatedResult<List<UserResponse>> = userFacade.getUsers(pageable)

    @Operation(
        summary = "사용자 정보 수정",
        description = "전달한 필드만 변경합니다 (partial update). 빈 body 전송 시 변경 없이 200 응답합니다. 인증 필요.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "수정 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 사용자 ID (U001)"),
    )
    @PatchMapping("/{id}")
    fun updateUser(
        @Parameter(description = "사용자 ID", example = "1") @PathVariable id: Long,
        @Valid @RequestBody request: UpdateUserRequest,
    ): UserResponse = userFacade.updateUser(id, request)

    @Operation(summary = "사용자 삭제", description = "사용자를 soft delete합니다. 인증 필요.")
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "삭제 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 사용자 ID (U001)"),
    )
    @DeleteMapping("/{id}")
    fun deleteUser(
        @Parameter(description = "사용자 ID", example = "1") @PathVariable id: Long,
    ): ResponseEntity<Void> {
        userFacade.deleteUser(id)
        return ResponseEntity.noContent().build()
    }
}
