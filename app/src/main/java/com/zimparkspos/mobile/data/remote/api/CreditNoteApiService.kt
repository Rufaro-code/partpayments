package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.CreateCreditNoteRequest
import com.zimparkspos.mobile.data.remote.dto.CreditNoteResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface CreditNoteApiService {

    @GET("credit-notes")
    suspend fun getCreditNotes(
        @Query("status") status: String? = null
    ): Response<List<CreditNoteResponse>>

    @POST("credit-notes")
    suspend fun createCreditNote(
        @Body request: CreateCreditNoteRequest
    ): Response<CreditNoteResponse>

    @PATCH("credit-notes/{id}/approve")
    suspend fun approveCreditNote(
        @Path("id") id: String
    ): Response<CreditNoteResponse>

    @PATCH("credit-notes/{id}/reject")
    suspend fun rejectCreditNote(
        @Path("id") id: String
    ): Response<CreditNoteResponse>
}