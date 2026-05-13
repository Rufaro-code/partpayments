package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.CustomerApiService
import com.zimparkspos.mobile.data.remote.dto.CustomerResponse
import com.zimparkspos.mobile.data.remote.dto.CreateCustomerRequest
import javax.inject.Inject
class CustomerRepository @Inject constructor(
    private val api: CustomerApiService,
    private val errorHandler: NetworkErrorHandler
) {
    suspend fun getCustomers(name: String? = null): ApiResult<List<CustomerResponse>> {
        return errorHandler.safeApiCall { api.getCustomers(name) }
    }

    suspend fun createCustomer(request: CreateCustomerRequest): ApiResult<CustomerResponse> {
        return errorHandler.safeApiCall { api.createCustomer(request) }
    }
}