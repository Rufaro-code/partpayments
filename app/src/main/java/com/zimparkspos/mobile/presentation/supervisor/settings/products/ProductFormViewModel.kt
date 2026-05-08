package com.zimparkspos.mobile.presentation.supervisor.settings.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.dto.ProductCategory
import com.zimparkspos.mobile.data.remote.dto.ProductId
import com.zimparkspos.mobile.data.remote.dto.ProductRequest
import com.zimparkspos.mobile.data.repository.ProductRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProductFormUiState(
    val productCode: String = "",
    val stationId: String = "",
    val description: String = "",
    val price: String = "",
    val selectedCategory: String = "",
    val selectedCategoryCode: String = "",
    val selectedRevenueCode: String = "",
    val categories: List<ProductCategory> = emptyList(),
    val isEntryProduct: Boolean = false,
    val hsCode: String = "",
    val parksProductCode: String = "",
    val revenueCode: String = "",
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class ProductFormViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductFormUiState())
    val uiState: StateFlow<ProductFormUiState> = _uiState

    fun init(productCode: String?) {
        viewModelScope.launch {
            val stationId = sessionManager.getStationId() ?: ""
            _uiState.value = _uiState.value.copy(stationId = stationId, isLoading = true)

            // Load categories and product (if edit) in parallel
            val categoriesDeferred = async { productRepository.getCategories() }
            val productsDeferred   = async { productRepository.getProducts(stationId) }

            val categoriesResult = categoriesDeferred.await()
            val productsResult   = productsDeferred.await()

            val categories = (categoriesResult as? ApiResult.Success)?.data ?: emptyList()
            val product    = (productsResult as? ApiResult.Success)
                ?.data?.find { it.id.code == productCode }

            _uiState.value = _uiState.value.copy(
                categories           = categories,
                productCode          = product?.id?.code ?: "",
                description          = product?.descr ?: "",
                price                = product?.price?.toString() ?: "",
                selectedCategory     = product?.category?.description ?: "",
                selectedCategoryCode = product?.category?.code ?: "",
                isEntryProduct       = product?.entryProduct ?: false,
                hsCode               = product?.hsCode ?: "",
                parksProductCode     = product?.parksProductCode ?: "",
                revenueCode          = product?.revenueCode ?: "",
                isLoading            = false,
                errorMessage         = if (productCode != null && product == null)
                    "Product not found." else null
            )
        }
    }

    fun onDescriptionChange(v: String)     { _uiState.value = _uiState.value.copy(description = v) }
    fun onPriceChange(v: String)           { _uiState.value = _uiState.value.copy(price = v) }
    fun onCategoryChange(v: ProductCategory)        {
        _uiState.value = _uiState.value.copy(selectedCategory = v.description, selectedCategoryCode = v.code, selectedRevenueCode = v.revenueCode)
        onRevenueCodeChange(v.revenueCode)
    }
    fun onEntryProductChange(v: Boolean)   { _uiState.value = _uiState.value.copy(isEntryProduct = v) }
    fun onHsCodeChange(v: String)          { _uiState.value = _uiState.value.copy(hsCode = v) }
    fun onParksProductCodeChange(v: String)          { _uiState.value = _uiState.value.copy(parksProductCode = v) }
    fun onRevenueCodeChange(v: String)          { _uiState.value = _uiState.value.copy(revenueCode = v) }

    fun save() {
        val state = _uiState.value
        if (state.description.isBlank()) { _uiState.value = state.copy(errorMessage = "Description is required."); return }
        if (state.price.toDoubleOrNull() == null) { _uiState.value = state.copy(errorMessage = "Enter a valid price."); return }
        if (state.selectedCategory.isBlank()) { _uiState.value = state.copy(errorMessage = "Please select a category."); return }

        viewModelScope.launch {
            _uiState.value = state.copy(isLoading = true, errorMessage = null)

            val request = ProductRequest(
                id           = ProductId(code = state.productCode, stationId = state.stationId),
                descr        = state.description,
                price        = state.price.toDouble(),
                category     = ProductCategory(code = state.selectedCategoryCode, description = state.selectedCategory, revenueCode = state.selectedRevenueCode),
                entryProduct = state.isEntryProduct,
                hsCode       = state.hsCode.ifBlank { null },
                parksProductCode        = state.parksProductCode,
                revenueCode        = state.selectedRevenueCode,
            )

            val result = if (state.productCode.isBlank())
                productRepository.createProduct(request)
            else
                productRepository.patchProduct(state.stationId, state.productCode, request)

            when (result) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    isLoading      = false,
                    isSaved        = true,
                    successMessage = if (state.productCode.isBlank()) "Product created successfully." else "Product updated successfully."
                )
                is ApiResult.Error   -> _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = result.exception.message)
                else                 -> _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }
}