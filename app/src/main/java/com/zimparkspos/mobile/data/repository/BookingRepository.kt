package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiException
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.BookingApiService
import com.zimparkspos.mobile.data.remote.dto.BookingPaymentRequest
import com.zimparkspos.mobile.data.remote.dto.BookingPaymentResponse
import com.zimparkspos.mobile.data.remote.dto.BookingResponse
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookingRepository @Inject constructor(
    private val api          : BookingApiService,
    private val errorHandler : NetworkErrorHandler
) {
    /** Fetch booking from external system via backend proxy.
     *  Unwraps the { status, message, data } envelope. */
    suspend fun getBooking(bookingNumber: String): ApiResult<BookingResponse> {
        return when (val result = errorHandler.safeApiCall { api.getBookingByNumber(bookingNumber) }) {
            is ApiResult.Success -> {
                val envelope = result.data
                val booking  = envelope.data
                if (envelope.status && booking != null) {
                    ApiResult.Success(booking)
                } else {
                    ApiResult.Error(ApiException.ServerException(
                        envelope.message ?: "Booking not found"
                    ))
                }
            }
            is ApiResult.Error -> ApiResult.Error(result.exception)
            else               -> ApiResult.Error(ApiException.UnknownException())
        }
    }

    /** Confirm a POS payment against the external booking system. */
    suspend fun confirmPayment(
        bookingId : Long,
        request   : BookingPaymentRequest
    ): ApiResult<BookingPaymentResponse> =
        errorHandler.safeApiCall { api.confirmPayment(bookingId, request) }
}
