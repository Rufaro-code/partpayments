package com.zimparkspos.mobile.data.repository

import com.google.gson.Gson
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.ShiftApiService
import com.zimparkspos.mobile.data.remote.dto.ActiveShiftResponse
import com.zimparkspos.mobile.data.remote.dto.OpenShiftRequest
import com.zimparkspos.mobile.data.remote.dto.OperatorResponse
import com.zimparkspos.mobile.data.remote.dto.ShiftErrorResponse
import com.zimparkspos.mobile.data.remote.dto.ShiftResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.domain.model.CloseShiftData
import com.zimparkspos.mobile.domain.model.ShiftData
import com.zimparkspos.mobile.domain.model.ShiftResult
import javax.inject.Inject

class ShiftRepository @Inject constructor(
    private val api: ShiftApiService,
    private val errorHandler: NetworkErrorHandler
) {
    suspend fun openShift(username: String): ShiftResult {
        return when (val result = errorHandler.safeApiCall {
            api.openShift(OpenShiftRequest(username))
        }) {
            is ApiResult.Success -> {
                val s = result.data
                ShiftResult.Success(
                    ShiftData(
                        id = s.id,
                        type = s.type,
                        status = s.status,
                        operator = s.operator ?: "",
                        startTime = s.startTime,
                        endTime = s.endTime,
                        startFull = s.startFull,
                        endFull = s.endFull,
                        closedBy = s.closedBy
                    )
                )
            }
            is ApiResult.Error -> {
                // Parse backend error message
                ShiftResult.Error(result.exception.message ?: "Failed to open shift.")
            }
            else -> ShiftResult.Error("Something went wrong.")
        }
    }

    suspend fun closeShift(username: String, cashupLines: List<com.zimparkspos.mobile.data.remote.dto.CashupLineDto>): ShiftResult {
        return when (val result = errorHandler.safeApiCall {
            api.closeShift(username, com.zimparkspos.mobile.data.remote.dto.CloseShiftRequest(cashupLines))
        }) {
            is ApiResult.Success -> {
                val s = result.data
                ShiftResult.CloseSuccess(
                    CloseShiftData(
                        closedBy = s.closedBy,
                        date = s.date,
                        creditNotes = s.creditNotes,
                        totalBaseAmount = s.totalBaseAmount,
                        byCurrency = s.byCurrency,
                        start = s.start,
                        end = s.end,
                        totalTxns = s.totalTxns,
                        id = s.id,
                        voids = s.voids,
                        operator = s.operator ?: "",
                        status = s.status
                    )
                )
            }
            is ApiResult.Error -> ShiftResult.Error(result.exception.message ?: "Failed to close shift.")
            else -> ShiftResult.Error("Something went wrong.")
        }
    }

    suspend fun getShift(username: String): ShiftResult {
        return when (val result = errorHandler.safeApiCall {
            api.getShift(username)
        }) {
            is ApiResult.Success -> {
                val s = result.data
                ShiftResult.Success(
                    ShiftData(
                        id = s.id,
                        type = s.type,
                        status = s.status,
                        operator = s.operator ?: "",
                        startTime = s.startTime,
                        endTime = s.endTime,
                        startFull = s.startFull,
                        endFull = s.endFull,
                        closedBy = s.closedBy
                    )
                )
            }
            is ApiResult.Error -> ShiftResult.Error(result.exception.message ?: "Failed to fetch shift.")
            else -> ShiftResult.Error("Something went wrong.")
        }
    }

    suspend fun getOperators(stationId: String): List<OperatorResponse> {
        return when (val result = errorHandler.safeApiCall {
            api.getOperatorsByStation(stationId)
        }) {
            is ApiResult.Success -> result.data.content
            else -> emptyList()
        }
    }

    suspend fun getActiveShifts(): List<ActiveShiftResponse> {
        return when (val result = errorHandler.safeApiCall {
            api.getActiveShifts()
        }) {
            is ApiResult.Success -> result.data
            else -> emptyList()
        }
    }

    suspend fun getShiftSummary(username: String): ShiftResult {
        return when (val result = errorHandler.safeApiCall {
            api.getShiftSummary(username)
        }) {
            is ApiResult.Success -> {
                val s = result.data
                ShiftResult.CloseSuccess(
                    CloseShiftData(
                        closedBy = s.closedBy,
                        date = s.date,
                        creditNotes = s.creditNotes,
                        totalBaseAmount = s.totalBaseAmount,
                        byCurrency = s.byCurrency,
                        start = s.start,
                        end = s.end,
                        totalTxns = s.totalTxns,
                        id = s.id,
                        voids = s.voids,
                        operator = s.operator ?: "",
                        status = s.status
                    )
                )
            }
            is ApiResult.Error -> ShiftResult.Error(result.exception.message ?: "Failed to fetch shift summary.")
            else -> ShiftResult.Error("Something went wrong.")
        }
    }

    suspend fun getStationShifts(stationId: String): List<ShiftResponse> {
        return when (val result = errorHandler.safeApiCall {
            api.getStationShifts(stationId)
        }) {
            is ApiResult.Success -> result.data
            else -> emptyList()
        }
    }

    suspend fun getShiftTransactions(shiftId: String): List<TransactionResponse> {
        return when (val result = errorHandler.safeApiCall {
            api.getShiftTransactions(shiftId)
        }) {
            is ApiResult.Success -> result.data
            else                 -> emptyList()
        }
    }
}