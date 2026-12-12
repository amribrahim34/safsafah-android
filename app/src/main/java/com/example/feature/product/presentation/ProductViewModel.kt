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
import com.example.feature.beautyprofile.domain.model.BeautyProfile
import com.example.feature.beautyprofile.domain.repository.BeautyProfileRepository
import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.FilterOption
import com.example.feature.product.domain.model.FilterOptions
import com.example.feature.product.domain.model.Product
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
    val products: List<Product> = emptyList(),
    val categories: List<Category> = emptyList(),
    val brands: List<Brand> = emptyList(),
    /** Hair filter groups from the server; empty hides them in the filter sheet. */
    val hairTypeOptions: List<FilterOption> = emptyList(),
    val hairConcernOptions: List<FilterOption> = emptyList(),
    val favorites: List<Product> = emptyList(),
    val selectedProduct: Product? = null,
    val selectedCategory: String? = null,
    val selectedBrand: String? = null,
    val searchQuery: String = "",
    val isSkinMatchActive: Boolean = false,
    val userBeautyProfile: BeautyProfile = BeautyProfile(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val totalProducts: Int = 0,
    val page: Int = 1,
    val hasNextPage: Boolean = false,
    val isLoadingMore: Boolean = false,

    // Home screen sections:
    val newArrivals: List<Product> = emptyList(),
    val bestSellers: List<Product> = emptyList(),
    val offers: List<Product> = emptyList(),
    val spotlight: List<Product> = emptyList(),
    val sunCare: List<Product> = emptyList(),
    val isHomeLoading: Boolean = true,
    val homeError: String? = null,
    val detailError: String? = null,

    // Custom Filter Sheet state:
    val filterSearchQuery: String = "",
    val filterSelectedBrands: Set<String> = emptySet(),
    val filterSelectedCategories: Set<String> = emptySet(),
    val filterMinPrice: Float = 0f,
    val filterMaxPrice: Float = 5000f,
    val filterDiscountsOnly: Boolean = false,
    val filterRecommendedOnly: Boolean = false,
    val filterSelectedSkinTypes: Set<String> = emptySet(),
    val filterSelectedConcerns: Set<String> = emptySet(),
    val filterSelectedHairTypes: Set<Int> = emptySet(),
    val filterSelectedHairConcerns: Set<Int> = emptySet()
) {
    fun activeFiltersCount(): Int {
        var count = 0
        if (filterSearchQuery.isNotEmpty()) count++
        if (filterSelectedBrands.isNotEmpty()) count++
        if (filterSelectedCategories.isNotEmpty()) count++
        if (filterMinPrice > 0f || filterMaxPrice < 5000f) count++
        if (filterDiscountsOnly) count++
        if (filterRecommendedOnly) count++
        if (filterSelectedSkinTypes.isNotEmpty()) count++
        if (filterSelectedConcerns.isNotEmpty()) count++
        if (filterSelectedHairTypes.isNotEmpty()) count++
        if (filterSelectedHairConcerns.isNotEmpty()) count++
        return count
    }
}

class ProductViewModel(
    private val getProductsUseCase: GetProductsUseCase,
    private val getProductDetailsUseCase: GetProductDetailsUseCase,
    private val productRepository: ProductRepository,
    private val beautyProfileRepository: BeautyProfileRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductUiState())
    val uiState: StateFlow<ProductUiState> = _uiState.asStateFlow()

    /** Server-provided filter options (with IDs), used to translate UI selections. */
    private var filterOptions = FilterOptions()

    private var loadJob: Job? = null

    init {
        refresh()
        observeFavoritesAndProfile()
        observeSession()
    }

    /** (Re)loads everything, also used by the retry button. */
    fun refresh() {
        viewModelScope.launch {
            productRepository.getFilterOptions().onSuccess { options ->
                filterOptions = options
                _uiState.update {
                    it.copy(
                        categories = options.categories,
                        brands = options.brands,
                        hairTypeOptions = options.hairTypes,
                        hairConcernOptions = options.hairConcerns
                    )
                }
                loadHomeSections()
            }
        }
        loadHome()
        loadProducts()
    }

    private fun loadHome() {
        _uiState.update { it.copy(isHomeLoading = true, homeError = null) }
        viewModelScope.launch {
            productRepository.getHome()
                .onSuccess { home ->
                    _uiState.update {
                        it.copy(newArrivals = home.newArrivals, bestSellers = home.featuredProducts, isHomeLoading = false)
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isHomeLoading = false, homeError = err.toUserMessage()) }
                }
        }
    }

    private fun loadHomeSections() {
        fun section(query: ProductQuery, apply: (ProductUiState, List<Product>) -> ProductUiState) {
            viewModelScope.launch {
                getProductsUseCase(query).onSuccess { page -> _uiState.update { apply(it, page.products) } }
            }
        }
        section(ProductQuery(limit = 10, onSale = true)) { state, products -> state.copy(offers = products) }
        filterOptions.brands.firstOrNull { it.nameEn.equals(SPOTLIGHT_BRAND, true) }?.let { brand ->
            section(ProductQuery(limit = 10, brandIds = listOf(brand.id))) { state, products ->
                state.copy(spotlight = products)
            }
        }
        filterOptions.categories.firstOrNull { it.nameEn.equals("Sunscreen", true) }?.let { category ->
            section(ProductQuery(limit = 10, categoryIds = listOf(category.id))) { state, products ->
                state.copy(sunCare = products)
            }
        }
    }

    private fun observeFavoritesAndProfile() {
        viewModelScope.launch {
            combine(
                productRepository.getFavorites(),
                beautyProfileRepository.getBeautyProfile()
            ) { favs, profile -> favs to profile }
                .collectLatest { (favs, profile) ->
                    _uiState.value = _uiState.value.copy(favorites = favs, userBeautyProfile = profile)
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

    /** Opens the catalog narrowed to one category, one brand or discounted products. */
    fun showOnly(category: String? = null, brand: String? = null, saleOnly: Boolean = false) {
        _uiState.update {
            it.copy(
                searchQuery = "",
                filterSearchQuery = "",
                filterSelectedCategories = setOfNotNull(category),
                filterSelectedBrands = setOfNotNull(brand),
                filterDiscountsOnly = saleOnly,
                filterRecommendedOnly = false,
                filterSelectedSkinTypes = emptySet(),
                filterSelectedConcerns = emptySet(),
                filterSelectedHairTypes = emptySet(),
                filterSelectedHairConcerns = emptySet(),
                filterMinPrice = 0f,
                filterMaxPrice = 5000f
            )
        }
        loadProducts()
    }

    /** Builds the server-side query from the current selection + filter sheet state. */
    private fun buildQuery(page: Int): ProductQuery {
        val state = _uiState.value

        val categoryIds = (state.filterSelectedCategories + listOfNotNull(state.selectedCategory))
            .let { namesToIds(it, filterOptions.categories.map { c -> Triple(c.id, c.nameAr, c.nameEn) }) }
        val brandIds = (state.filterSelectedBrands + listOfNotNull(state.selectedBrand))
            .let { namesToIds(it, filterOptions.brands.map { b -> Triple(b.id, b.nameAr, b.nameEn) }) }
        // Hair types/concerns share the skin tables, so their ids go in the same query params.
        val skinTypeIds = optionNamesToIds(state.filterSelectedSkinTypes, filterOptions.skinTypes) +
            state.filterSelectedHairTypes.filter { id -> filterOptions.hairTypes.any { it.id == id } }
        val concernIds = optionNamesToIds(state.filterSelectedConcerns, filterOptions.skinConcerns) +
            state.filterSelectedHairConcerns.filter { id -> filterOptions.hairConcerns.any { it.id == id } }

        val search = state.filterSearchQuery.ifBlank { state.searchQuery }.ifBlank { null }
        val recommended = state.filterRecommendedOnly ||
            (state.isSkinMatchActive && state.userBeautyProfile.isComplete())

        return ProductQuery(
            page = page,
            limit = 20,
            searchQuery = search,
            categoryIds = categoryIds,
            brandIds = brandIds,
            skinTypeIds = skinTypeIds,
            skinConcernIds = concernIds,
            minPrice = state.filterMinPrice.takeIf { it > 0f }?.toDouble(),
            maxPrice = state.filterMaxPrice.takeIf { it < 5000f }?.toDouble(),
            recommended = recommended,
            onSale = state.filterDiscountsOnly
        )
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

    /** Maps a set of brand/category names (Arabic or English) to their backend IDs. */
    private fun namesToIds(names: Collection<String>, options: List<Triple<Int, String, String>>): List<Int> =
        options.filter { (_, ar, en) -> names.any { it.equals(ar, true) || it.equals(en, true) } }
            .map { it.first }

    /** Maps filter-option names with a tolerant contains-match (e.g. "Oily" -> "Oily Skin"). */
    private fun optionNamesToIds(names: Collection<String>, options: List<FilterOption>): List<Int> =
        options.filter { option ->
            names.any { name ->
                option.nameEn.contains(name, true) || name.contains(option.nameEn, true) ||
                    option.nameAr.contains(name, true) || name.contains(option.nameAr, true)
            }
        }.map { it.id }

    fun updateFilters(
        search: String,
        brands: Set<String>,
        categories: Set<String>,
        minPrice: Float,
        maxPrice: Float,
        discountsOnly: Boolean,
        recommendedOnly: Boolean,
        skinTypes: Set<String>,
        concerns: Set<String>,
        hairTypes: Set<Int>,
        hairConcerns: Set<Int>
    ) {
        _uiState.value = _uiState.value.copy(
            filterSearchQuery = search,
            filterSelectedBrands = brands,
            filterSelectedCategories = categories,
            filterMinPrice = minPrice,
            filterMaxPrice = maxPrice,
            filterDiscountsOnly = discountsOnly,
            filterRecommendedOnly = recommendedOnly,
            filterSelectedSkinTypes = skinTypes,
            filterSelectedConcerns = concerns,
            filterSelectedHairTypes = hairTypes,
            filterSelectedHairConcerns = hairConcerns
        )
        loadProducts()
    }

    fun clearAllFilters() {
        _uiState.value = _uiState.value.copy(
            filterSearchQuery = "",
            filterSelectedBrands = emptySet(),
            filterSelectedCategories = emptySet(),
            filterMinPrice = 0f,
            filterMaxPrice = 5000f,
            filterDiscountsOnly = false,
            filterRecommendedOnly = false,
            filterSelectedSkinTypes = emptySet(),
            filterSelectedConcerns = emptySet(),
            filterSelectedHairTypes = emptySet(),
            filterSelectedHairConcerns = emptySet()
        )
        loadProducts()
    }

    fun removeDiscountFilter() {
        _uiState.value = _uiState.value.copy(filterDiscountsOnly = false)
        loadProducts()
    }

    fun selectCategory(category: String?) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
        loadProducts()
    }

    fun selectBrand(brand: String?) {
        _uiState.value = _uiState.value.copy(selectedBrand = brand)
        loadProducts()
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        loadProducts(debounceMs = 350)
    }

    fun toggleSkinMatch() {
        _uiState.value = _uiState.value.copy(isSkinMatchActive = !_uiState.value.isSkinMatchActive)
        loadProducts()
    }

    fun selectProduct(productId: String?) {
        if (productId == null) {
            _uiState.value = _uiState.value.copy(selectedProduct = null)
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

    fun isProductFavorite(productId: String): Boolean =
        _uiState.value.favorites.any { it.id == productId }

    companion object {
        private const val SPOTLIGHT_BRAND = "Some By Mi"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SafsafahApplication
                ProductViewModel(
                    getProductsUseCase = application.container.getProductsUseCase,
                    getProductDetailsUseCase = application.container.getProductDetailsUseCase,
                    productRepository = application.container.productRepository,
                    beautyProfileRepository = application.container.beautyProfileRepository,
                    sessionManager = application.container.sessionManager
                )
            }
        }
    }
}
