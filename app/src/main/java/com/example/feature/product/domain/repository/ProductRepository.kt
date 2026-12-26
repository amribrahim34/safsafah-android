package com.example.feature.product.domain.repository

import com.example.feature.product.domain.model.AppSettings
import com.example.feature.product.domain.model.FilterOptions
import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.HomeSection
import com.example.feature.product.domain.model.Product
import com.example.feature.product.domain.model.ProductPage
import com.example.feature.product.domain.model.ProductQuery
import kotlinx.coroutines.flow.Flow

interface ProductRepository {

    suspend fun getProducts(query: ProductQuery): Result<ProductPage>

    suspend fun getProductDetails(id: String): Result<Product>
    /** Products close to this one, for the bottom of its page. */
    suspend fun getSimilarProducts(id: String): Result<List<Product>> = Result.success(emptyList())
    suspend fun getHomeSections(): Result<List<HomeSection>>
    suspend fun getNewArrivals(): Result<List<Product>>
    suspend fun getBestSellers(): Result<List<Product>>
    suspend fun getHomeCategories(): Result<List<Category>>
    suspend fun getHomeBrands(): Result<List<Brand>>

    suspend fun getFilterOptions(): Result<FilterOptions>

    suspend fun getSettings(): Result<AppSettings>

    // --- Favorites / wishlist (Room-backed, synced with the server when logged in) ---
    fun getFavorites(): Flow<List<Product>>
    suspend fun addFavorite(product: Product)
    suspend fun removeFavorite(productId: String)
    fun isFavorite(productId: String): Flow<Boolean>

    /** Pulls the server wishlist into the local cache (no-op when signed out). */
    suspend fun syncWishlist()

    /** Clears the local favorites cache (used on logout). */
    suspend fun clearFavorites()
}
