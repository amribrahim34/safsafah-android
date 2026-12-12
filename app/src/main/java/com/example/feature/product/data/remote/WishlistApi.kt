package com.example.feature.product.data.remote

import com.example.core.network.DataEnvelope
import com.example.core.network.MessageResponse
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/** Authenticated wishlist endpoints. */
interface WishlistApi {

    @GET("wishlist")
    suspend fun getWishlist(): DataEnvelope<List<ProductDto>>

    @POST("wishlist/{productId}")
    suspend fun addToWishlist(@Path("productId") productId: Int): MessageResponse

    @DELETE("wishlist/{productId}")
    suspend fun removeFromWishlist(@Path("productId") productId: Int): MessageResponse
}
