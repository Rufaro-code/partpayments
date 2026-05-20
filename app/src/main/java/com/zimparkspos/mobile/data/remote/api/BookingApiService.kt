package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.BookingPaymentResponse
import com.zimparkspos.mobile.data.remote.dto.BookingResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface BookingApiService {

    /** GET /api/bookings/{bookingNumber} */
    @GET("bookings/{bookingNumber}")
    suspend fun getBookingByNumber(
        @Path("bookingNumber") bookingNumber: String
    ): Response<BookingResponse>

    /** GET /api/bookings/{bookingId}/payments */
    @GET("bookings/{bookingId}/payments")
    suspend fun getBookingPayments(
        @Path("bookingId") bookingId: Long
    ): Response<List<BookingPaymentResponse>>
}
