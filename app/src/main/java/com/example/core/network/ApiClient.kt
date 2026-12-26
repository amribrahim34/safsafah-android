package com.example.core.network

import com.example.BuildConfig
import com.example.core.push.DeviceApi
import com.example.core.session.SessionManager
import com.example.feature.product.data.remote.StockAlertApi
import com.example.feature.auth.data.remote.AuthApi
import com.example.feature.beautyprofile.data.remote.BeautyProfileApi
import com.example.feature.cart.data.remote.OrderApi
import com.example.feature.collaborator.CollaboratorApi
import com.example.feature.giftbox.BoxApi
import com.example.feature.giftwheel.GiftWheelApi
import com.example.feature.product.data.remote.ProductApi
import com.example.feature.product.data.remote.WishlistApi
import com.example.feature.routine.data.RoutineApi
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Builds the Retrofit stack and exposes the typed API interfaces.
 *
 * Constructed once in [com.example.di.AppContainer]; depends on [SessionManager]
 * so requests carry the bearer token while a session is active.
 */
class ApiClient(sessionManager: SessionManager) {

    // Every DTO uses Moshi codegen (@JsonClass(generateAdapter = true)), so no reflective
    // KotlinJsonAdapterFactory: faster parsing, and no kotlin-reflect in the APK.
    private val moshi: Moshi = Moshi.Builder().build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(sessionManager))
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                // No bodies or tokens in logcat: requests carry passwords and personal data.
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            }
        )
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val productApi: ProductApi = retrofit.create(ProductApi::class.java)
    val authApi: AuthApi = retrofit.create(AuthApi::class.java)
    val wishlistApi: WishlistApi = retrofit.create(WishlistApi::class.java)
    val orderApi: OrderApi = retrofit.create(OrderApi::class.java)
    val beautyProfileApi: BeautyProfileApi = retrofit.create(BeautyProfileApi::class.java)
    val giftWheelApi: GiftWheelApi = retrofit.create(GiftWheelApi::class.java)
    val collaboratorApi: CollaboratorApi = retrofit.create(CollaboratorApi::class.java)
    val deviceApi: DeviceApi = retrofit.create(DeviceApi::class.java)
    val stockAlertApi: StockAlertApi = retrofit.create(StockAlertApi::class.java)
    val routineApi: RoutineApi = retrofit.create(RoutineApi::class.java)
    val boxApi: BoxApi = retrofit.create(BoxApi::class.java)
}
