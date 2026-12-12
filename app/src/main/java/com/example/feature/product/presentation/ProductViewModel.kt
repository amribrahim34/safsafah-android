package com.example.feature.product.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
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
    val favorites: List<Product> = emptyList(),
    val selectedProduct: Product? = null,
    val selectedCategory: String? = null,
    val selectedBrand: String? = null,
    val searchQuery: String = "",
    val isSkinMatchActive: Boolean = false,
    val userBeautyProfile: BeautyProfile = BeautyProfile(),
    val isLoading: Boolean = false,
    val error: String? = null,

    // Custom Filter Sheet state:
    val filterSearchQuery: String = "",
    val filterSelectedBrands: Set<String> = emptySet(),
    val filterSelectedCategories: Set<String> = emptySet(),
    val filterMinPrice: Float = 0f,
    val filterMaxPrice: Float = 5000f,
    val filterDiscountsOnly: Boolean = false,
    val filterRecommendedOnly: Boolean = false,
    val filterSelectedSkinTypes: Set<String> = emptySet(),
    val filterSelectedConcerns: Set<String> = emptySet()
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

    init {
        loadFilterOptions()
        observeFavoritesAndProfile()
        observeSession()
        loadProducts()
    }

    private fun loadFilterOptions() {
        viewModelScope.launch {
            productRepository.getFilterOptions().onSuccess { options ->
                filterOptions = options
                _uiState.value = _uiState.value.copy(
                    categories = options.categories,
                    brands = options.brands
                )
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

    fun loadProducts() {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            getProductsUseCase(buildQuery())
                .onSuccess { page ->
                    _uiState.value = _uiState.value.copy(products = page.products, isLoading = false)
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = err.toUserMessage("Failed to load products")
                    )
                }
        }
    }

    /** Builds the server-side query from the current selection + filter sheet state. */
    private fun buildQuery(): ProductQuery {
        val state = _uiState.value

        val categoryIds = (state.filterSelectedCategories + listOfNotNull(state.selectedCategory))
            .let { namesToIds(it, filterOptions.categories.map { c -> Triple(c.id, c.nameAr, c.nameEn) }) }
        val brandIds = (state.filterSelectedBrands + listOfNotNull(state.selectedBrand))
            .let { namesToIds(it, filterOptions.brands.map { b -> Triple(b.id, b.nameAr, b.nameEn) }) }
        val skinTypeIds = optionNamesToIds(state.filterSelectedSkinTypes, filterOptions.skinTypes)
        val concernIds = optionNamesToIds(state.filterSelectedConcerns, filterOptions.skinConcerns)

        val search = state.filterSearchQuery.ifBlank { state.searchQuery }.ifBlank { null }
        val recommended = state.filterRecommendedOnly ||
            (state.isSkinMatchActive && state.userBeautyProfile.isComplete())

        return ProductQuery(
            page = 1,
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
        concerns: Set<String>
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
            filterSelectedConcerns = concerns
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
            filterSelectedConcerns = emptySet()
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
        loadProducts()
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
        _uiState.value = _uiState.value.copy(isLoading = true)
        viewModelScope.launch {
            getProductDetailsUseCase(productId)
                .onSuccess { details ->
                    _uiState.value = _uiState.value.copy(selectedProduct = details, isLoading = false)
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(isLoading = false, error = err.toUserMessage())
                }
        }
    }

    fun toggleFavorite(product: Product) {
        viewModelScope.launch {
            val isFav = _uiState.value.favorites.any { it.id == product.id }
            if (isFav) productRepository.removeFavorite(product.id)
            else productRepository.addFavorite(product)
        }
    }

    fun isProductFavorite(productId: String): Boolean =
        _uiState.value.favorites.any { it.id == productId }

    companion object {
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
