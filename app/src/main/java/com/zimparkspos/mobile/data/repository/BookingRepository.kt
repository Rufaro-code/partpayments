package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.BookingApiService
import com.zimparkspos.mobile.data.remote.dto.BookingPaymentResponse
import com.zimparkspos.mobile.data.remote.dto.BookingResponse
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookingRepository @Inject constructor(
    private val api          : BookingApiService,
    private val errorHandler : NetworkErrorHandler
) {
    suspend fun getBooking(bookingNumber: String): ApiResult<BookingResponse> =
        errorHandler.safeApiCall { api.getBookingByNumber(bookingNumber) }

    suspend fun getBookingPayments(bookingId: Long): ApiResult<List<BookingPaymentResponse>> =
        errorHandler.safeApiCall { api.getBookingPayments(bookingId) }
}