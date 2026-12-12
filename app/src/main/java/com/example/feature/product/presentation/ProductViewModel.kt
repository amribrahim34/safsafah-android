package com.example.feature.product.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
import com.example.core.Analytics
import com.example.core.network.toUserMessage
import com.example.core.session.SessionManager
import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.FilterOptions
import com.example.feature.product.domain.model.Product
import com.example.feature.product.domain.model.CatalogFilters
import kotlinx.coroutines.joinAll
import com.example.feature.product.domain.model.ProductQuery
import com.example.feature.product.domain.repository.ProductRepository
import com.example.feature.product.domain.usecase.GetProductDetailsUseCase
import com.example.feature.product.domain.usecase.GetProductsUseCase
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

data class ProductUiState(
    // Catalog screen
    val products: List<Product> = emptyList(),
    val options: FilterOptions = FilterOptions(),
    val filters: CatalogFilters = CatalogFilters(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val totalProducts: Int = 0,
    val page: Int = 1,
    val hasNextPage: Boolean = false,
    val isLoadingMore: Boolean = false,

    // Home screen, in the website's order
    val offers: List<Product> = emptyList(),
    val newArrivals: List<Product> = emptyList(),
    val homeCategories: List<Category> = emptyList(),
    val spotlight: List<Product> = emptyList(),
    val sunCare: List<Product> = emptyList(),
    val homeBrands: List<Brand> = emptyList(),
    val makeup: List<Product> = emptyList(),
    val bestSellers: List<Product> = emptyList(),
    val isHomeLoading: Boolean = true,
    val homeError: String? = null,

    val favorites: List<Product> = emptyList(),
    val selectedProduct: Product? = null,
    val detailError: String? = null
)

class ProductViewModel(
    private val getProductsUseCase: GetProductsUseCase,
    private val getProductDetailsUseCase: GetProductDetailsUseCase,
    private val productRepository: ProductRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductUiState())
    val uiState: StateFlow<ProductUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        refresh()
        observeFavorites()
        observeSession()
    }

    /** (Re)loads everything, also used by the retry buttons. */
    fun refresh() {
        loadFilterOptions()
        loadHome()
        loadProducts()
    }

    private fun loadFilterOptions() {
        viewModelScope.launch {
            productRepository.getFilterOptions().onSuccess { options ->
                _uiState.update { it.copy(options = options) }
            }
        }
    }

    /** Each section fills in on its own; an error shows only when nothing at all arrived. */
    private fun loadHome() {
        _uiState.update { it.copy(isHomeLoading = true, homeError = null) }
        viewModelScope.launch {
            var failure: Throwable? = null
            var loaded = false

            fun <T> section(load: suspend () -> Result<T>, apply: ProductUiState.(T) -> ProductUiState) = launch {
                load()
                    .onSuccess { value -> loaded = true; _uiState.update { it.apply(value) } }
                    .onFailure { failure = it }
            }

            fun products(query: ProductQuery, apply: ProductUiState.(List<Product>) -> ProductUiState) =
                section({ getProductsUseCase(query).map { it.products } }, apply)

            listOf(
                products(ProductQuery(limit = 4, onSale = true)) { copy(offers = it) },
                section(productRepository::getNewArrivals) { copy(newArrivals = it) },
                section(productRepository::getHomeCategories) { copy(homeCategories = it) },
                products(ProductQuery(limit = 4, brandIds = listOf(SPOTLIGHT_BRAND_ID))) { copy(spotlight = it) },
                products(ProductQuery(limit = 4, categoryIds = listOf(SUNSCREEN_CATEGORY_ID))) { copy(sunCare = it) },
                section(productRepository::getHomeBrands) { copy(homeBrands = it) },
                products(ProductQuery(limit = 4, categoryIds = listOf(MAKEUP_CATEGORY_ID))) { copy(makeup = it) },
                section(productRepository::getBestSellers) { copy(bestSellers = it) }
            ).joinAll()

            _uiState.update {
                it.copy(isHomeLoading = false, homeError = if (loaded) null else failure?.toUserMessage())
            }
        }
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            productRepository.getFavorites().collectLatest { favorites ->
                _uiState.update { it.copy(favorites = favorites) }
            }
        }
    }

    private fun observeSession() {
        viewModelScope.launch {
            // drop(1): ignore the initial emission already reflected at construction.
            sessionManager.authState.drop(1).collectLatest { state ->
                if (state.isLoggedIn) {
                    productRepository.syncWishlist()
                } else {
                    productRepository.clearFavorites()
                    // "Recommended" needs a saved profile, so it means nothing to a guest.
                    _uiState.update { it.copy(filters = it.filters.copy(recommended = false)) }
                }
                loadProducts()
            }
        }
    }

    fun loadProducts(debounceMs: Long = 0) {
        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = true, isLoadingMore = false, error = null) }
        loadJob = viewModelScope.launch {
            delay(debounceMs)
            val query = buildQuery(page = 1)
            query.searchQuery?.let(Analytics::search)
            getProductsUseCase(query)
                .onSuccess { result ->
                    _uiState.update {
                        it.copy(
                            products = result.products.markRecommended(query),
                            page = 1,
                            hasNextPage = result.hasNextPage,
                            totalProducts = result.total,
                            isLoading = false
                        )
                    }
                }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    _uiState.update {
                        it.copy(products = emptyList(), totalProducts = 0, isLoading = false, error = err.toUserMessage())
                    }
                }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || !state.hasNextPage) return
        _uiState.update { it.copy(isLoadingMore = true) }
        loadJob = viewModelScope.launch {
            val next = state.page + 1
            val query = buildQuery(page = next)
            getProductsUseCase(query)
                .onSuccess { result ->
                    _uiState.update {
                        it.copy(
                            products = (it.products + result.products.markRecommended(query)).distinctBy { p -> p.id },
                            page = next,
                            hasNextPage = result.hasNextPage,
                            isLoadingMore = false
                        )
                    }
                }
                .onFailure { _uiState.update { it.copy(isLoadingMore = false) } }
        }
    }

    private fun buildQuery(page: Int): ProductQuery = _uiState.value.let {
        it.filters.toQuery(page = page, limit = PAGE_SIZE, search = it.searchQuery.trim().ifBlank { null })
    }

    /**
     * The API never fills `isRecommended` (ProductResource reads an `is_recommended` attribute nothing
     * sets). When the server applied the "recommended" filter — it only does for a signed-in shopper
     * with a beauty profile — every product it returns is a match, so flag them for the card's
     * highlighted border and "Recommended" badge.
     */
    private fun List<Product>.markRecommended(query: ProductQuery): List<Product> =
        if (query.recommended && sessionManager.isLoggedIn) map { if (it.isRecommended) it else it.copy(isRecommended = true) }
        else this

    /** Opens the catalog showing exactly these filters (home sections, banners, quiz results). */
    fun showOnly(filters: CatalogFilters = CatalogFilters()) {
        _uiState.update { it.copy(searchQuery = "", filters = filters) }
        loadProducts()
    }

    fun updateFilters(filters: CatalogFilters) {
        _uiState.update { it.copy(filters = filters) }
        loadProducts()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        loadProducts(debounceMs = 350)
    }

    /**
     * Opens a product from a notification link, which may carry its id or its slug. A slug is
     * looked up first, because the details screen is keyed by id.
     */
    fun openFromLink(selector: String, onResolved: (String) -> Unit) {
        if (selector.all { it.isDigit() }) {
            onResolved(selector)
            return
        }
        viewModelScope.launch {
            getProductDetailsUseCase(selector).onSuccess { details ->
                _uiState.update { it.copy(selectedProduct = details, detailError = null) }
                onResolved(details.id)
            }
        }
    }

    fun selectProduct(productId: String?) {
        if (productId == null) {
            _uiState.update { it.copy(selectedProduct = null) }
            return
        }
        _uiState.update { it.copy(detailError = null) }
        viewModelScope.launch {
            getProductDetailsUseCase(productId)
                .onSuccess { details ->
                    _uiState.update { it.copy(selectedProduct = details) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(detailError = err.toUserMessage()) }
                }
        }
    }

    fun toggleFavorite(product: Product) {
        viewModelScope.launch {
            val isFav = _uiState.value.favorites.any { it.id == product.id }
            if (isFav) {
                productRepository.removeFavorite(product.id)
            } else {
                Analytics.addToWishlist(product.toAnalyticsItem())
                productRepository.addFavorite(product)
            }
        }
    }

    companion object {
        private const val PAGE_SIZE = 20

        // The same ids the website's home page is built from.
        const val SPOTLIGHT_BRAND_ID = 3
        const val SUNSCREEN_CATEGORY_ID = 18
        const val MAKEUP_CATEGORY_ID = 22

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SafsafahApplication
                ProductViewModel(
                    getProductsUseCase = application.container.getProductsUseCase,
                    getProductDetailsUseCase = application.container.getProductDetailsUseCase,
                    productRepository = application.container.productRepository,
                    sessionManager = application.container.sessionManager
                )
            }
        }
    }
}
