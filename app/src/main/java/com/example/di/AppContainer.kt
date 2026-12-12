package com.example.di

import android.content.Context
import com.example.core.database.AppDatabase
import com.example.core.network.ApiClient
import com.example.core.session.SessionManager
import com.example.feature.auth.data.repository.AuthRepositoryImpl
import com.example.feature.auth.domain.repository.AuthRepository
import com.example.feature.auth.domain.usecase.GoogleLoginUseCase
import com.example.feature.giftwheel.WonCodeStore
import com.example.feature.auth.domain.usecase.LoginUseCase
import com.example.feature.auth.domain.usecase.LogoutUseCase
import com.example.feature.auth.domain.usecase.RegisterUseCase
import com.example.feature.beautyprofile.data.repository.BeautyProfileRepositoryImpl
import com.example.feature.beautyprofile.domain.repository.BeautyProfileRepository
import com.example.feature.beautyprofile.domain.usecase.GetBeautyProfileUseCase
import com.example.feature.beautyprofile.domain.usecase.SaveBeautyProfileUseCase
import com.example.feature.beautyprofile.domain.usecase.SyncBeautyProfileUseCase
import com.example.feature.cart.data.repository.CartRepositoryImpl
import com.example.feature.cart.data.repository.OrderRepositoryImpl
import com.example.feature.cart.domain.repository.CartRepository
import com.example.feature.cart.domain.repository.OrderRepository
import com.example.feature.cart.domain.usecase.AddToCartUseCase
import com.example.feature.cart.domain.usecase.ClearCartUseCase
import com.example.feature.cart.domain.usecase.GetCartUseCase
import com.example.feature.cart.domain.usecase.GetOrdersUseCase
import com.example.feature.cart.domain.usecase.PlaceOrderUseCase
import com.example.feature.cart.domain.usecase.RemoveFromCartUseCase
import com.example.feature.cart.domain.usecase.UpdateCartQtyUseCase
import com.example.feature.product.data.repository.ProductRepositoryImpl
import com.example.feature.product.domain.repository.ProductRepository
import com.example.feature.product.domain.usecase.GetProductDetailsUseCase
import com.example.feature.product.domain.usecase.GetProductsUseCase

/**
 * Manual dependency-injection container. Owns the singletons (database, session,
 * network) and wires repositories and use cases together.
 */
class AppContainer(private val context: Context) {

    // --- Core singletons ---
    private val database: AppDatabase by lazy { AppDatabase.getDatabase(context) }

    val sessionManager: SessionManager by lazy { SessionManager(context) }

    private val apiClient: ApiClient by lazy { ApiClient(sessionManager) }

    // --- Repositories ---
    val productRepository: ProductRepository by lazy {
        ProductRepositoryImpl(
            productApi = apiClient.productApi,
            wishlistApi = apiClient.wishlistApi,
            favoriteDao = database.favoriteDao(),
            sessionManager = sessionManager
        )
    }

    val cartRepository: CartRepository by lazy {
        CartRepositoryImpl(database.cartDao())
    }

    val beautyProfileRepository: BeautyProfileRepository by lazy {
        BeautyProfileRepositoryImpl(
            beautyProfileDao = database.beautyProfileDao(),
            beautyProfileApi = apiClient.beautyProfileApi,
            sessionManager = sessionManager
        )
    }

    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(apiClient.authApi, sessionManager)
    }

    val orderRepository: OrderRepository by lazy {
        OrderRepositoryImpl(apiClient.orderApi, sessionManager)
    }

    // --- Gift wheel ---
    val giftWheelApi get() = apiClient.giftWheelApi
    val wonCodeStore: WonCodeStore by lazy { WonCodeStore(context) }

    // --- Product use cases ---
    val getProductsUseCase: GetProductsUseCase by lazy { GetProductsUseCase(productRepository) }
    val getProductDetailsUseCase: GetProductDetailsUseCase by lazy { GetProductDetailsUseCase(productRepository) }

    // --- Cart use cases ---
    val getCartUseCase: GetCartUseCase by lazy { GetCartUseCase(cartRepository) }
    val addToCartUseCase: AddToCartUseCase by lazy { AddToCartUseCase(cartRepository) }
    val updateCartQtyUseCase: UpdateCartQtyUseCase by lazy { UpdateCartQtyUseCase(cartRepository) }
    val removeFromCartUseCase: RemoveFromCartUseCase by lazy { RemoveFromCartUseCase(cartRepository) }
    val clearCartUseCase: ClearCartUseCase by lazy { ClearCartUseCase(cartRepository) }

    // --- Order use cases ---
    val placeOrderUseCase: PlaceOrderUseCase by lazy { PlaceOrderUseCase(orderRepository) }
    val getOrdersUseCase: GetOrdersUseCase by lazy { GetOrdersUseCase(orderRepository) }

    // --- Beauty profile use cases ---
    val getBeautyProfileUseCase: GetBeautyProfileUseCase by lazy { GetBeautyProfileUseCase(beautyProfileRepository) }
    val saveBeautyProfileUseCase: SaveBeautyProfileUseCase by lazy { SaveBeautyProfileUseCase(beautyProfileRepository) }
    val syncBeautyProfileUseCase: SyncBeautyProfileUseCase by lazy { SyncBeautyProfileUseCase(beautyProfileRepository) }

    // --- Auth use cases ---
    val loginUseCase: LoginUseCase by lazy { LoginUseCase(authRepository) }
    val registerUseCase: RegisterUseCase by lazy { RegisterUseCase(authRepository) }
    val logoutUseCase: LogoutUseCase by lazy { LogoutUseCase(authRepository) }
    val googleLoginUseCase: GoogleLoginUseCase by lazy { GoogleLoginUseCase(authRepository) }
}
