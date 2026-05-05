package com.zimparkspos.mobile.core.utils

import com.google.gson.Gson
import retrofit2.Response
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Singleton

@Singleton
class NetworkErrorHandler @Inject constructor() {

    private data class ErrorBody(
        val message: String = "Something went wrong."
    )

    suspend fun <T> safeApiCall(apiCall: suspend () -> Response<T>): ApiResult<T> {
        return withContext(Dispatchers.IO) { try {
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

                response.code() == 401 -> {
                    val errorBody = response.errorBody()?.string()
                    val errorMessage = try {
                        Gson().fromJson(errorBody, ErrorBody::class.java).message
                            .takeIf { it.isNotBlank() } ?: "Invalid username or password."
                    } catch (e: Exception) {
                        "Invalid username or password."
                    }
                    ApiResult.Error(ApiException.ServerException(errorMessage))
                }
                response.code() == 403 -> {
                    val errorBody = response.errorBody()?.string()
                    val errorMessage = try {
                        Gson().fromJson(errorBody, ErrorBody::class.java).message
                            .takeIf { it.isNotBlank() } ?: "Access forbidden. You don't have permission to access this resource."
                    } catch (e: Exception) {
                        "Access forbidden. You don't have permission to access this resource."
                    }
                    ApiResult.Error(ApiException.ServerException(errorMessage))
                }
                else -> {
                    val errorBody = response.errorBody()?.string()
                    val errorMessage = try {
                        Gson().fromJson(errorBody, ErrorBody::class.java).message
                    } catch (e: Exception) {
                        "HTTP ${response.code()}: ${response.message()}"
                    }
                    ApiResult.Error(ApiException.ServerException(errorMessage))
                }
            }
        } catch (e: UnknownHostException) {
            ApiResult.Error(ApiException.NetworkException())
        } catch (e: SocketTimeoutException) {
            ApiResult.Error(ApiException.TimeoutException())
        } catch (e: Exception) {
            ApiResult.Error(ApiException.UnknownException())
        } }
    }
}