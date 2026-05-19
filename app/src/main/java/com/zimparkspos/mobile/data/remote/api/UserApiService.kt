package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.PagedUserResponse
import com.zimparkspos.mobile.data.remote.dto.UpdateUserRequest
import com.zimparkspos.mobile.data.remote.dto.UserResponse
import retrofit2.http.Body
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface UserApiService {

    @GET("users/by-username/{username}/permissions")
    suspend fun getUserPermissions(
        @Path("username") username: String
    ): Response<List<String>>

    @GET("users")
    suspend fun getUsersByStationAndRole(
        @Query("stationId") stationId: String,
        @Query("role") role: String
    ): Response<PagedUserResponse>

    @GET("users")
    suspend fun getUsers(
        @Query("size") size: Int = 100
    ): Response<PagedUserResponse>
    @PATCH("users/{id}")
    suspend fun updateUser(
        @Path("id") id: String,
        @Body request: UpdateUserRequest
    ): Response<UserResponse>
}