package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.AppSettingsResponse
import retrofit2.Response
import retrofit2.http.GET

interface AppSettingsApiService {

    @GET("app-settings")
    suspend fun getAppSettings(): Response<AppSettingsResponse>
}