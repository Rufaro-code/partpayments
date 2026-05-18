package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiException
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.DashboardApiService
import com.zimparkspos.mobile.domain.model.DashboardData
import com.zimparkspos.mobile.domain.model.PrinterData
import com.zimparkspos.mobile.domain.model.SupervisorDashboardData
import javax.inject.Inject

class DashboardRepository @Inject constructor(
    private val api: DashboardApiService,
    private val errorHandler: NetworkErrorHandler
) {

    // GET /api/dashboard/operator
    /* VOID_HIDDEN_START — void field
    // Returns: shiftId, status, startTime, totalRevenue, totalVoids,
    // VOID_HIDDEN_END */
    //          totalCreditNotes, revenueByCurrency == to add more
    suspend fun getOperatorDashboard(): ApiResult<DashboardData> {
        return when (val result = errorHandler.safeApiCall { api.getOperatorDashboard() }) {
            is ApiResult.Success -> {
                val d = result.data
                ApiResult.Success(
                    DashboardData(
                        shiftId = d.shiftId,
                        status = d.status,
                        startTime = d.startTime,
                        totalRevenue = d.totalRevenue,
                        /* VOID_HIDDEN_START — void field
                                            totalVoids = d.totalVoids,
                        // VOID_HIDDEN_END */
                        totalCreditNotes = d.totalCreditNotes,
                        revenueByCurrency = d.revenueByCurrency
                        // totalTransactions and revenueByPaymentType are derived
                        // in the ViewModel from GET /api/transactions
                    )
                )
            }
            is ApiResult.Error -> ApiResult.Error(result.exception)
            else -> ApiResult.Error(ApiException.UnknownException())
        }
    }

    // GET /api/dashboard/supervisor
    // Returns: stationId, stationName, totalOpenShifts, totalRevenueFromOpenShifts,
    /* VOID_HIDDEN_START — void field
    //          revenueByCurrency, pendingCreditNotes (count), pendingVoids (count)
    // VOID_HIDDEN_END */
    suspend fun getSupervisorDashboard(): ApiResult<SupervisorDashboardData> {
        return when (val result = errorHandler.safeApiCall { api.getSupervisorDashboard() }) {
            is ApiResult.Success -> {
                val d = result.data
                ApiResult.Success(
                    SupervisorDashboardData(
                        stationId = d.stationId,
                        stationName = d.stationName,
                        totalOpenShifts = d.totalOpenShifts,
                        totalRevenue = d.totalRevenueFromOpenShifts,
                        totalTransactions = 0, // computed in ViewModel from active operator summaries
                        revenueByCurrency = d.revenueByCurrency,
                        pendingCreditNotes = d.pendingCreditNotes,
                        /* VOID_HIDDEN_START — void field
                                            pendingVoids = d.pendingVoids
                        // VOID_HIDDEN_END */
                    )
                )
            }
            is ApiResult.Error -> ApiResult.Error(result.exception)
            else -> ApiResult.Error(ApiException.UnknownException())
        }
    }

    // GET /api/printer/status
    suspend fun getPrinterStatus(): ApiResult<PrinterData> {
        return when (val result = errorHandler.safeApiCall { api.getPrinterStatus() }) {
            is ApiResult.Success -> {
                val p = result.data
                ApiResult.Success(
                    PrinterData(
                        status = p.status,
                        address = p.address,
                        lastPrintTime = p.lastPrintTime
                    )
                )
            }
            is ApiResult.Error -> ApiResult.Error(result.exception)
            else -> ApiResult.Error(ApiException.UnknownException())
        }
    }
}