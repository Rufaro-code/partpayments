package com.zimparkspos.mobile.data.repository

import androidx.compose.ui.semantics.Role
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.UserApiService
import com.zimparkspos.mobile.data.remote.dto.UpdateUserRequest
import com.zimparkspos.mobile.data.remote.dto.UserResponse
import javax.inject.Inject

class UserRepository @Inject constructor(
    private val api: UserApiService,
    private val errorHandler: NetworkErrorHandler
) {
    suspend fun getUsers(stationId: String, role: String): List<UserResponse> {
        return when (val result = errorHandler.safeApiCall {
            api.getUsersByStationAndRole(stationId, role)
        }) {
            is ApiResult.Success -> result.data.content
            else -> emptyList()
        }
    }

    suspend fun updateUser(
        id: String,
        request: UpdateUserRequest
    ): ApiResult<UserResponse> {
        return errorHandler.safeApiCall {
            api.updateUser(id, request)
        }
    }
}