package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.OperatorDashboardResponse
import com.zimparkspos.mobile.data.remote.dto.PrinterStatusResponse
import com.zimparkspos.mobile.data.remote.dto.SupervisorDashboardResponse
import retrofit2.Response
import retrofit2.http.GET

interface DashboardApiService {

    @GET("dashboard/operator")
    suspend fun getOperatorDashboard(): Response<OperatorDashboardResponse>

    @GET("dashboard/supervisor")
    suspend fun getSupervisorDashboard(): Response<SupervisorDashboardResponse>

    @GET("printer/status")
    suspend fun getPrinterStatus(): Response<PrinterStatusResponse>
}