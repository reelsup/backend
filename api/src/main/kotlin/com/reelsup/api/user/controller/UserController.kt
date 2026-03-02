package com.reelsup.api.user.controller

import com.reelsup.api.user.dto.CreateUserRequest
import com.reelsup.api.user.dto.UpdateUserRequest
import com.reelsup.api.user.dto.UserResponse
import com.reelsup.api.user.facade.UserFacade
import com.reelsup.common.dto.PaginatedResult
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

@RestController
@RequestMapping("/api/v1/users")
class UserController(
    private val userFacade: UserFacade,
) {
    companion object {
        private const val DEFAULT_PAGE_SIZE = 20
    }

    @PostMapping
    fun createUser(
        @Valid @RequestBody request: CreateUserRequest,
    ): ResponseEntity<UserResponse> {
        val response = userFacade.createUser(request)
        return ResponseEntity.status(HttpStatus.CREATED).body(response)
    }

    @GetMapping("/{id}")
    fun getUser(
        @PathVariable id: Long,
    ): UserResponse = userFacade.getUser(id)

    @GetMapping
    fun getUsers(
        @ParameterObject @PageableDefault(size = DEFAULT_PAGE_SIZE) pageable: Pageable,
    ): PaginatedResult<List<UserResponse>> = userFacade.getUsers(pageable)

    @PatchMapping("/{id}")
    fun updateUser(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateUserRequest,
    ): UserResponse = userFacade.updateUser(id, request)

    @DeleteMapping("/{id}")
    fun deleteUser(
        @PathVariable id: Long,
    ): ResponseEntity<Void> {
        userFacade.deleteUser(id)
        return ResponseEntity.noContent().build()
    }
}
