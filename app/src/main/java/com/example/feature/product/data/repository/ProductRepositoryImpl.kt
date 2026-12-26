package com.example.feature.product.data.repository

import com.example.core.Telemetry
import com.example.core.session.SessionManager
import com.example.feature.product.data.local.FavoriteDao
import com.example.feature.product.data.local.FavoriteEntity
import com.example.feature.product.data.remote.ProductApi
import com.example.feature.product.data.remote.WishlistApi
import com.example.feature.product.domain.model.AppSettings
import com.example.feature.product.domain.model.FilterOption
import com.example.feature.product.domain.model.FilterOptions
import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.HomeSection
import com.example.feature.product.domain.model.Product
import com.example.feature.product.domain.model.ProductPage
import com.example.feature.product.domain.model.ProductQuery
import com.example.feature.product.domain.repository.ProductRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class ProductRepositoryImpl(
    private val productApi: ProductApi,
    private val wishlistApi: WishlistApi,
    private val favoriteDao: FavoriteDao,
    private val sessionManager: SessionManager
) : ProductRepository {

    override suspend fun getProducts(query: ProductQuery): Result<ProductPage> = runCatching {
        val response = productApi.getProducts(
            page = query.page,
            limit = query.limit,
            searchQuery = query.searchQuery?.ifBlank { null },
            categoryIds = query.categoryIds.ifEmpty { null },
            brandIds = query.brandIds.ifEmpty { null },
            skinTypeIds = query.skinTypeIds.ifEmpty { null },
            skinConcernIds = query.skinConcernIds.ifEmpty { null },
            activeIngredientIds = query.activeIngredientIds.ifEmpty { null },
            minPrice = query.minPrice,
            maxPrice = query.maxPrice,
            recommended = if (query.recommended) 1 else null,
            sale = if (query.onSale) 1 else null,
            inStock = if (query.inStock) 1 else null
        )
        ProductPage(
            // Mapping strips HTML from every description: keep it off the main thread.
            products = withContext(Dispatchers.Default) { response.data.map { it.toDomain() } },
            currentPage = response.meta?.currentPage ?: query.page,
            hasNextPage = response.meta?.hasNextPage ?: false,
            total = response.meta?.total ?: response.data.size
        )
    }.onFailure { Telemetry.captureError(it, "api_getProducts") }.onFailure { if (it is kotlin.coroutines.cancellation.CancellationException) throw it }

    override suspend fun getProductDetails(id: String): Result<Product> = runCatching {
        val dto = productApi.getProductDetails(id).data
        withContext(Dispatchers.Default) { dto.toDomain() }
    }.onFailure { Telemetry.captureError(it, "api_getProductDetails") }

    override suspend fun getSimilarProducts(id: String): Result<List<Product>> = runCatching {
        val dtos = productApi.getSimilarProducts(id).data
        withContext(Dispatchers.Default) { dtos.map { it.toDomain() } }
    }.onFailure { Telemetry.captureError(it, "api_getSimilarProducts") }

    override suspend fun getHomeSections(): Result<List<HomeSection>> = runCatching {
        val dtos = productApi.getHomeSections().data
        // Mapping strips HTML from every description: keep it off the main thread.
        withContext(Dispatchers.Default) { dtos.map { it.toDomain() } }
    }.onFailure { Telemetry.captureError(it, "api_getHomeSections") }

    override suspend fun getNewArrivals(): Result<List<Product>> = runCatching {
        val dtos = productApi.getNewArrivals().data
        withContext(Dispatchers.Default) { dtos.map { it.toDomain() } }
    }.onFailure { Telemetry.captureError(it, "api_getNewArrivals") }

    override suspend fun getBestSellers(): Result<List<Product>> = runCatching {
        val dtos = productApi.getBestSellers().data
        withContext(Dispatchers.Default) { dtos.map { it.toDomain() } }
    }.onFailure { Telemetry.captureError(it, "api_getBestSellers") }

    override suspend fun getHomeCategories(): Result<List<Category>> = runCatching {
        productApi.getHomeCategories().data.map { it.toDomain() }
    }.onFailure { Telemetry.captureError(it, "api_getHomeCategories") }

    override suspend fun getHomeBrands(): Result<List<Brand>> = runCatching {
        productApi.getHomeBrands().data.map { it.toDomain() }
    }.onFailure { Telemetry.captureError(it, "api_getHomeBrands") }

    override suspend fun getFilterOptions(): Result<FilterOptions> = runCatching {
        FilterOptions(
            categories = productApi.getCategories().data.map { it.toDomain() },
            brands = productApi.getBrands().data.map { it.toDomain() },
            skinTypes = productApi.getSkinTypes(target = SKIN).data.map { it.toFilterOption() },
            skinConcerns = productApi.getSkinConcerns(target = SKIN).data.map { it.toFilterOption() },
            // Optional groups: a failure here (e.g. an older backend) must not hide the other filters.
            hairTypes = optionalOptions { productApi.getHairTypes().data.map { it.toFilterOption() } },
            hairConcerns = optionalOptions { productApi.getHairConcerns().data.map { it.toFilterOption() } },
            activeIngredients = productApi.getActiveIngredients().data.map { it.toFilterOption() }
        )
    }.onFailure { Telemetry.captureError(it, "api_getFilterOptions") }

    private suspend fun optionalOptions(load: suspend () -> List<FilterOption>): List<FilterOption> =
        try {
            load()
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }

    override suspend fun getSettings(): Result<AppSettings> = runCatching {
        productApi.getSettings().data.toDomain()
    }.onFailure { Telemetry.captureError(it, "api_getSettings") }

    // --- Favorites / wishlist ---

    override fun getFavorites(): Flow<List<Product>> =
        favoriteDao.getFavorites()
            .map { entities -> entities.map { it.toProduct() } }
            .flowOn(Dispatchers.Default)

    override suspend fun addFavorite(product: Product) {
        favoriteDao.addFavorite(product.toFavoriteEntity())
        if (sessionManager.isLoggedIn) {
            product.id.toIntOrNull()?.let { id ->
                runCatching { wishlistApi.addToWishlist(id) }.onFailure { Telemetry.captureError(it, "wishlist") }
            }
        }
    }

    override suspend fun removeFavorite(productId: String) {
        favoriteDao.removeFavorite(productId)
        if (sessionManager.isLoggedIn) {
            productId.toIntOrNull()?.let { id ->
                runCatching { wishlistApi.removeFromWishlist(id) }.onFailure { Telemetry.captureError(it, "wishlist") }
            }
        }
    }

    override fun isFavorite(productId: String): Flow<Boolean> = favoriteDao.isFavorite(productId)

    override suspend fun syncWishlist() {
        if (!sessionManager.isLoggedIn) return
        runCatching { wishlistApi.getWishlist().data.map { it.toDomain() } }.onFailure { Telemetry.captureError(it, "wishlist") }
            .onSuccess { products ->
                favoriteDao.clearAll()
                favoriteDao.addFavorites(products.map { it.toFavoriteEntity() })
            }
    }

    override suspend fun clearFavorites() {
        favoriteDao.clearAll()
    }

    private fun FavoriteEntity.toProduct(): Product = Product(
        sku = sku,
        id = productId,
        nameAr = nameAr,
        nameEn = nameEn,
        brandAr = brandAr,
        brandEn = brandEn,
        categoryAr = "",
        categoryEn = "",
        price = price,
        rating = rating,
        reviewsCount = 0,
        skinTypeAr = "",
        skinTypeEn = "",
        skinConcernAr = "",
        skinConcernEn = "",
        imageUrl = imageUrl,
        descriptionAr = "",
        descriptionEn = "",
        isInWishlist = true
    )

    private fun Product.toFavoriteEntity(): FavoriteEntity = FavoriteEntity(
        sku = sku,
        productId = id,
        nameAr = nameAr,
        nameEn = nameEn,
        brandAr = brandAr,
        brandEn = brandEn,
        price = price,
        imageUrl = imageUrl,
        rating = rating
    )

    private companion object {
        const val SKIN = "skin"
    }
}
