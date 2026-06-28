package com.example.feature.product.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ProductApi {
    @GET("products")
    suspend fun getProducts(
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("category") category: String? = null,
        @Query("brand") brand: String? = null,
        @Query("search") search: String? = null
    ): List<ProductDto>

    @GET("products/{id}")
    suspend fun getProductDetails(
        @Path("id") id: String
    ): ProductDto

    @GET("brands")
    suspend fun getBrands(): List<BrandDto>

    @GET("categories")
    suspend fun getCategories(): List<CategoryDto>
}
