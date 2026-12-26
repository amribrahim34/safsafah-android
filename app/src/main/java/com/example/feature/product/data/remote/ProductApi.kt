package com.example.feature.product.data.remote

import com.example.core.network.DataEnvelope
import com.example.core.network.PaginatedEnvelope
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Public catalog endpoints under `/api/app` (products, home, filters, settings).
 */
interface ProductApi {

    @GET("products")
    suspend fun getProducts(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 12,
        @Query("searchQuery") searchQuery: String? = null,
        @Query("categoryIds[]") categoryIds: List<Int>? = null,
        @Query("brandIds[]") brandIds: List<Int>? = null,
        @Query("skinTypeIds[]") skinTypeIds: List<Int>? = null,
        @Query("skinConcernIds[]") skinConcernIds: List<Int>? = null,
        @Query("activeIngredientIds[]") activeIngredientIds: List<Int>? = null,
        @Query("minPrice") minPrice: Double? = null,
        @Query("maxPrice") maxPrice: Double? = null,
        // Sent as 1/null (Laravel's `boolean` rule rejects the strings "true"/"false").
        @Query("recommended") recommended: Int? = null,
        @Query("sale") sale: Int? = null,
        @Query("inStock") inStock: Int? = null
    ): PaginatedEnvelope<ProductDto>

    @GET("products/{id}")
    suspend fun getProductDetails(@Path("id") id: String): DataEnvelope<ProductDto>

    @GET("products/{id}/similar")
    suspend fun getSimilarProducts(@Path("id") id: String): DataEnvelope<List<ProductDto>>

    // Home page: the curated sections, then the rows the website shows around them.
    @GET("home/sections")
    suspend fun getHomeSections(): DataEnvelope<List<HomeSectionDto>>

    @GET("home/new-arrival-products")
    suspend fun getNewArrivals(): DataEnvelope<List<ProductDto>>

    @GET("home/best-seller-products")
    suspend fun getBestSellers(): DataEnvelope<List<ProductDto>>

    @GET("home/categories")
    suspend fun getHomeCategories(): DataEnvelope<List<CategoryDto>>

    @GET("home/brands")
    suspend fun getHomeBrands(): DataEnvelope<List<BrandDto>>

    @GET("settings")
    suspend fun getSettings(): DataEnvelope<SettingsDto>

    @GET("filters/categories")
    suspend fun getCategories(): DataEnvelope<List<CategoryDto>>

    @GET("filters/brands")
    suspend fun getBrands(): DataEnvelope<List<BrandDto>>

    /** [target] "skin" | "hair"; null returns both groups (pre-split behaviour). */
    @GET("filters/skin-types")
    suspend fun getSkinTypes(@Query("target") target: String? = null): DataEnvelope<List<SkinAttributeDto>>

    @GET("filters/skin-concerns")
    suspend fun getSkinConcerns(@Query("target") target: String? = null): DataEnvelope<List<SkinAttributeDto>>

    @GET("filters/hair-types")
    suspend fun getHairTypes(): DataEnvelope<List<SkinAttributeDto>>

    @GET("filters/hair-concerns")
    suspend fun getHairConcerns(): DataEnvelope<List<SkinAttributeDto>>

    @GET("filters/active-ingredients")
    suspend fun getActiveIngredients(): DataEnvelope<List<NamedRefDto>>
}
