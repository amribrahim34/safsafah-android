package com.example.di

import android.content.Context
import com.example.core.database.AppDatabase
import com.example.core.network.ApiClient
import com.example.core.push.PushRegistrar
import com.example.core.session.SessionManager
import com.example.feature.auth.data.repository.AuthRepositoryImpl
import com.example.feature.auth.domain.repository.AuthRepository
import com.example.feature.auth.domain.usecase.GoogleLoginUseCase
import com.example.feature.giftwheel.WonCodeStore
import com.example.feature.giftbox.GiftCartStore
import com.example.feature.auth.domain.usecase.LoginUseCase
import com.example.feature.auth.domain.usecase.LogoutUseCase
import com.example.feature.auth.domain.usecase.RegisterUseCase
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
import com.example.feature.routine.data.RoutineRepository
import com.example.feature.quiz.QuizDraftStore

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

    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(apiClient.authApi, sessionManager)
    }

    val orderRepository: OrderRepository by lazy {
        OrderRepositoryImpl(apiClient.orderApi, sessionManager)
    }

    val routineRepository: RoutineRepository by lazy { RoutineRepository(apiClient.routineApi) }
    val quizDraftStore: QuizDraftStore by lazy { QuizDraftStore(context) }

    val beautyProfileApi get() = apiClient.beautyProfileApi
    val collaboratorApi get() = apiClient.collaboratorApi

    // --- Back-in-stock requests ---
    val stockAlertApi get() = apiClient.stockAlertApi

    // --- Push notifications ---
    val pushRegistrar: PushRegistrar by lazy { PushRegistrar(context, sessionManager, apiClient.deviceApi) }

    // --- Gift wheel ---
    val giftWheelApi get() = apiClient.giftWheelApi
    val wonCodeStore: WonCodeStore by lazy { WonCodeStore(context) }

    // --- Gift boxes ---
    val boxApi get() = apiClient.boxApi
    val giftCartStore: GiftCartStore by lazy { GiftCartStore(context, apiClient.boxApi) }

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

    // --- Auth use cases ---
    val loginUseCase: LoginUseCase by lazy { LoginUseCase(authRepository) }
    val registerUseCase: RegisterUseCase by lazy { RegisterUseCase(authRepository) }
    val logoutUseCase: LogoutUseCase by lazy { LogoutUseCase(authRepository) }
    val googleLoginUseCase: GoogleLoginUseCase by lazy { GoogleLoginUseCase(authRepository) }
}
