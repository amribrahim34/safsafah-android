package com.example.feature.product.domain.repository

import com.example.feature.product.domain.model.Product
import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.Category
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    suspend fun getProducts(
        page: Int,
        limit: Int,
        category: String? = null,
        brand: String? = null,
        search: String? = null
    ): Result<List<Product>>

    suspend fun getProductDetails(id: String): Result<Product>

    suspend fun getBrands(): Result<List<Brand>>

    suspend fun getCategories(): Result<List<Category>>

    // Favorites support
    fun getFavorites(): Flow<List<Product>>
    suspend fun addFavorite(product: Product)
    suspend fun removeFavorite(productId: String)
    fun isFavorite(productId: String): Flow<Boolean>
}
