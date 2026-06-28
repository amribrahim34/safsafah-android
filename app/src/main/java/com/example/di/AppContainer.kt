package com.example.di

import android.content.Context
import com.example.core.database.AppDatabase
import com.example.core.network.ApiClient
import com.example.feature.beautyprofile.data.repository.BeautyProfileRepositoryImpl
import com.example.feature.beautyprofile.domain.repository.BeautyProfileRepository
import com.example.feature.beautyprofile.domain.usecase.GetBeautyProfileUseCase
import com.example.feature.beautyprofile.domain.usecase.SaveBeautyProfileUseCase
import com.example.feature.cart.data.repository.CartRepositoryImpl
import com.example.feature.cart.domain.repository.CartRepository
import com.example.feature.cart.domain.usecase.GetCartUseCase
import com.example.feature.cart.domain.usecase.AddToCartUseCase
import com.example.feature.cart.domain.usecase.UpdateCartQtyUseCase
import com.example.feature.cart.domain.usecase.RemoveFromCartUseCase
import com.example.feature.cart.domain.usecase.ClearCartUseCase
import com.example.feature.product.data.repository.ProductRepositoryImpl
import com.example.feature.product.domain.repository.ProductRepository
import com.example.feature.product.domain.usecase.GetProductsUseCase
import com.example.feature.product.domain.usecase.GetProductDetailsUseCase

class AppContainer(private val context: Context) {

    // Database & API dependencies
    private val database: AppDatabase by lazy {
        AppDatabase.getDatabase(context)
    }

    private val productApi by lazy {
        ApiClient.productApi
    }

    // Repositories
    val productRepository: ProductRepository by lazy {
        ProductRepositoryImpl(productApi, database.favoriteDao())
    }

    val cartRepository: CartRepository by lazy {
        CartRepositoryImpl(database.cartDao())
    }

    val beautyProfileRepository: BeautyProfileRepository by lazy {
        BeautyProfileRepositoryImpl(database.beautyProfileDao())
    }

    // Product Use Cases
    val getProductsUseCase: GetProductsUseCase by lazy {
        GetProductsUseCase(productRepository)
    }

    val getProductDetailsUseCase: GetProductDetailsUseCase by lazy {
        GetProductDetailsUseCase(productRepository)
    }

    // Cart Use Cases
    val getCartUseCase: GetCartUseCase by lazy {
        GetCartUseCase(cartRepository)
    }

    val addToCartUseCase: AddToCartUseCase by lazy {
        AddToCartUseCase(cartRepository)
    }

    val updateCartQtyUseCase: UpdateCartQtyUseCase by lazy {
        UpdateCartQtyUseCase(cartRepository)
    }

    val removeFromCartUseCase: RemoveFromCartUseCase by lazy {
        RemoveFromCartUseCase(cartRepository)
    }

    val clearCartUseCase: ClearCartUseCase by lazy {
        ClearCartUseCase(cartRepository)
    }

    // Beauty Profile Use Cases
    val getBeautyProfileUseCase: GetBeautyProfileUseCase by lazy {
        GetBeautyProfileUseCase(beautyProfileRepository)
    }

    val saveBeautyProfileUseCase: SaveBeautyProfileUseCase by lazy {
        SaveBeautyProfileUseCase(beautyProfileRepository)
    }
}
