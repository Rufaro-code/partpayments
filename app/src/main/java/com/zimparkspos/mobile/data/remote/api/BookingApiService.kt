package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.BookingApiResponse
import com.zimparkspos.mobile.data.remote.dto.BookingPaymentRequest
import com.zimparkspos.mobile.data.remote.dto.BookingPaymentResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface BookingApiService {

    /** GET /api/bookings/{bookingNumber}
     *  Response is wrapped: { status: Boolean, message: String, data: BookingResponse } */
    @GET("bookings/{bookingNumber}")
    suspend fun getBookingByNumber(
        @Path("bookingNumber") bookingNumber: String
    ): Response<BookingApiResponse>

    /** POST /api/bookings/{bookingId}/payments
     *  Uses Map body to guarantee field names reach the external booking system exactly. */
    @POST("bookings/{bookingId}/payments")
    suspend fun confirmPayment(
        @Path("bookingId") bookingId: Long,
        @Body payload: Map<String, @JvmSuppressWildcards Any>
    ): Response<BookingPaymentResponse>
}