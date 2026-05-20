package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.HsCodeResponse
import retrofit2.Response
import retrofit2.http.GET

interface HsCodeApiService {

    @GET("hs-codes")
    suspend fun getHsCodes(): Response<List<HsCodeResponse>>
}