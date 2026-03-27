package com.zimparkspos.mobile.data.remote.dto

data class PagedProductResponse(
    val content: List<ProductResponse>,
    val totalElements: Long,
    val totalPages: Int,
    val size: Int,
    val first: Boolean,
    val last: Boolean
)

data class ProductResponse(
    val id: ProductId,
    val descr: String,
    val price: Double,
    val category: ProductCategory,
    val createdBy: String,
    val createdAt: String,
    val entryProduct: Boolean
)

data class ProductId(
    val code: String,
    val stationId: String
)

data class ProductCategory(
    val code: String,
    val description: String
)