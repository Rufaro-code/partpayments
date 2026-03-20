package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.core.utils.ApiException
import com.zimparkspos.mobile.data.remote.api.DashboardApiService
import com.zimparkspos.mobile.domain.model.ActiveOperatorData
import com.zimparkspos.mobile.domain.model.DashboardData
import com.zimparkspos.mobile.domain.model.PendingCreditNoteData
import com.zimparkspos.mobile.domain.model.PrinterData
import com.zimparkspos.mobile.domain.model.ShiftSummaryData
import com.zimparkspos.mobile.domain.model.SupervisorDashboardData
import javax.inject.Inject

class DashboardRepository @Inject constructor(
    private val api: DashboardApiService,
    private val errorHandler: NetworkErrorHandler
) {
    suspend fun getDashboardSummary(): ApiResult<DashboardData> {
        return when (val result = errorHandler.safeApiCall { api.getDashboardSummary() }) {
            is ApiResult.Success -> {
                val d = result.data
                ApiResult.Success(
                    DashboardData(
                        fullName = d.fullName,
                        shiftNumber = d.shiftNumber,
                        shiftType = d.shiftType,
                        startTime = d.startTime,
                        status = d.status,
                        totalRevenue = d.totalRevenue,
                        revenueByCurrency = mapOf(
                            "USD" to d.revenueByCurrency.USD,
                            "ZAR" to d.revenueByCurrency.ZAR,
                            "ZWG" to d.revenueByCurrency.ZWG,
                            "GBP" to d.revenueByCurrency.GBP,
                            "EUR" to d.revenueByCurrency.EUR,
                            "PUL" to d.revenueByCurrency.PUL
                        ),
                        revenueByPaymentType = mapOf(
                            "Cash" to d.revenueByPaymentType.CASH,
                            "Card" to d.revenueByPaymentType.CARD,
                            "Mobile" to d.revenueByPaymentType.MOBILE,
                            "Bank Transfer" to d.revenueByPaymentType.BANK_TRANSFER,
                            "Coupon" to d.revenueByPaymentType.COUPON,
                            "Other" to d.revenueByPaymentType.OTHER
                        ),
                        totalTransactions = d.totalTransactions,
                        unitsPerTransaction = d.unitsPerTransaction,
                        voids = d.voids,
                        creditNotes = d.creditNotes
                    )
                )
            }
            is ApiResult.Error -> ApiResult.Error(result.exception)
            else -> ApiResult.Error(ApiException.UnknownException())
        }
    }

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

    suspend fun getSupervisorDashboard(): ApiResult<SupervisorDashboardData> {
        return when (val result = errorHandler.safeApiCall {
            api.getSupervisorDashboard()
        }) {
            is ApiResult.Success -> {
                val d = result.data
                ApiResult.Success(
                    SupervisorDashboardData(
                        stationName = d.stationName,
                        totalRevenue = d.totalRevenue,
                        totalTransactions = d.totalTransactions,
                        activeOperators = d.activeOperators.map {
                            ActiveOperatorData(
                                fullName = it.fullName,
                                shiftNumber = it.shiftNumber,
                                shiftType = it.shiftType,
                                startTime = it.startTime,
                                totalRevenue = it.totalRevenue,
                                totalTransactions = it.totalTransactions
                            )
                        },
                        pendingCreditNotes = d.pendingCreditNotes.map {
                            PendingCreditNoteData(
                                creditNoteNumber = it.creditNoteNumber,
                                clientName = it.clientName,
                                amount = it.amount,
                                reason = it.reason,
                                requestedBy = it.requestedBy,
                                date = it.date
                            )
                        },
                        shifts = d.shifts.map {
                            ShiftSummaryData(
                                shiftNumber = it.shiftNumber,
                                operatorName = it.operatorName,
                                shiftType = it.shiftType,
                                startTime = it.startTime,
                                endTime = it.endTime,
                                status = it.status,
                                totalRevenue = it.totalRevenue
                            )
                        }
                    )
                )
            }
            is ApiResult.Error -> ApiResult.Error(result.exception)
            else -> ApiResult.Error(ApiException.UnknownException())
        }
    }
}