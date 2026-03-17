package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.ForgotPasswordRequest
import com.zimparkspos.mobile.data.remote.dto.ForgotPasswordResponse
import com.zimparkspos.mobile.data.remote.dto.LoginRequest
import com.zimparkspos.mobile.data.remote.dto.LoginResponse
import com.zimparkspos.mobile.data.remote.dto.RefreshTokenRequest
import com.zimparkspos.mobile.data.remote.dto.RefreshTokenResponse
import com.zimparkspos.mobile.data.remote.dto.ResetPasswordRequest
import com.zimparkspos.mobile.data.remote.dto.ResetPasswordResponse
import com.zimparkspos.mobile.data.remote.dto.VerifyOtpRequest
import com.zimparkspos.mobile.data.remote.dto.VerifyOtpResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApiService {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("auth/refresh-token")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<RefreshTokenResponse>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<ForgotPasswordResponse>

    @POST("auth/verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): Response<VerifyOtpResponse>

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<ResetPasswordResponse>
}