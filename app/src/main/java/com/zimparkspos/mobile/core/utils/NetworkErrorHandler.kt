package com.zimparkspos.mobile.core.utils

import retrofit2.Response
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetworkErrorHandler @Inject constructor() {

    suspend fun <T> safeApiCall(apiCall: suspend () -> Response<T>): ApiResult<T> {
        return try {
            val response = apiCall()
            when {
                response.isSuccessful -> {
                    val body = response.body()
                    if (body != null) {
                        ApiResult.Success(body)
                    } else {
                        ApiResult.Error(ApiException.UnknownException())
                    }
                }
                response.code() == 401 -> ApiResult.Error(ApiException.UnauthorizedException())
                response.code() == 500 -> ApiResult.Error(ApiException.ServerException("Internal server error. Please try again later."))
                else -> {
                    val errorMsg = response.errorBody()?.string() ?: "Unknown error occurred"
                    ApiResult.Error(ApiException.ServerException(errorMsg))
                }
            }
        } catch (e: UnknownHostException) {
            ApiResult.Error(ApiException.NetworkException())
        } catch (e: SocketTimeoutException) {
            ApiResult.Error(ApiException.TimeoutException())
        } catch (e: Exception) {
            ApiResult.Error(ApiException.UnknownException())
        }
    }
}