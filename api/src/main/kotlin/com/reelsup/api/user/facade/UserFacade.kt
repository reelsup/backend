package com.reelsup.api.user.facade

import com.reelsup.api.user.dto.CreateUserRequest
import com.reelsup.api.user.dto.UpdateUserRequest
import com.reelsup.api.user.dto.UserResponse
import com.reelsup.api.user.service.UserService
import com.reelsup.api.user.validator.UserValidator
import com.reelsup.common.dto.PaginatedResult
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Component

@Component
class UserFacade(
    private val userValidator: UserValidator,
    private val userService: UserService,
) {
    fun getUser(id: Long): UserResponse = UserResponse.from(userService.getUser(id))

    fun getUsers(pageable: Pageable): PaginatedResult<List<UserResponse>> {
        val page = userService.getUsers(pageable)
        return PaginatedResult(
            data = page.content.map { UserResponse.from(it) },
            totalElements = page.totalElements,
            totalPages = page.totalPages,
            number = page.number,
            size = page.size,
        )
    }

    fun createUser(request: CreateUserRequest): UserResponse {
        userValidator.validateCreateUser(request)
        return UserResponse.from(userService.createUser(request))
    }

    fun updateUser(
        id: Long,
        request: UpdateUserRequest,
    ): UserResponse = UserResponse.from(userService.updateUser(id, request))

    fun deleteUser(id: Long) {
        userService.deleteUser(id)
    }
}
