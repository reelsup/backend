package com.reelsup.api.user.facade

import com.reelsup.api.user.dto.CreateUserRequest
import com.reelsup.api.user.dto.UpdateUserRequest
import com.reelsup.api.user.dto.UserResponse
import com.reelsup.api.user.service.UserService
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Component

@Component
class UserFacade(
    private val userService: UserService,
) {
    fun getUser(id: Long): UserResponse = UserResponse.from(userService.getUser(id))

    fun getUsers(pageable: Pageable): Page<UserResponse> = userService.getUsers(pageable).map { UserResponse.from(it) }

    fun createUser(request: CreateUserRequest): UserResponse = UserResponse.from(userService.createUser(request))

    fun updateUser(
        id: Long,
        request: UpdateUserRequest,
    ): UserResponse = UserResponse.from(userService.updateUser(id, request))

    fun deleteUser(id: Long) {
        userService.deleteUser(id)
    }
}
