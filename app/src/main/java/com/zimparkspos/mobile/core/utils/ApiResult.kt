package com.zimparkspos.mobile.core.utils

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val exception: ApiException) : ApiResult<Nothing>()
    object Loading : ApiResult<Nothing>()
}

sealed class ApiException(message: String) : Exception(message) {
    class NetworkException : ApiException("No internet connection. Please check your network.")
    class TimeoutException : ApiException("Request timed out. Please try again.")
    class UnauthorizedException : ApiException("Session expired. Please login again.")
    class ServerException(message: String) : ApiException(message)
    class UnknownException : ApiException("Something went wrong. Please try again.")
}