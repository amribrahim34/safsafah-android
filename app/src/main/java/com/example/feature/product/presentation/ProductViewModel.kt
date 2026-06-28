package com.example.feature.product.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.SafsafahApplication
import com.example.feature.beautyprofile.domain.model.BeautyProfile
import com.example.feature.beautyprofile.domain.repository.BeautyProfileRepository
import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.Product
import com.example.feature.product.domain.repository.ProductRepository
import com.example.feature.product.domain.usecase.GetProductsUseCase
import com.example.feature.product.domain.usecase.GetProductDetailsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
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
    private val beautyProfileRepository: BeautyProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductUiState())
    val uiState: StateFlow<ProductUiState> = _uiState.asStateFlow()

    init {
        loadCategoriesAndBrands()
        observeFavoritesAndProfile()
        loadProducts()
    }

    private fun loadCategoriesAndBrands() {
        viewModelScope.launch {
            productRepository.getCategories().onSuccess { cats ->
                _uiState.value = _uiState.value.copy(categories = cats)
            }
            productRepository.getBrands().onSuccess { brs ->
                _uiState.value = _uiState.value.copy(brands = brs)
            }
        }
    }

    private fun observeFavoritesAndProfile() {
        viewModelScope.launch {
            // Combine favorites flow and beauty profile flow to keep state updated
            combine(
                productRepository.getFavorites(),
                beautyProfileRepository.getBeautyProfile()
            ) { favs, profile ->
                Pair(favs, profile)
            }.collectLatest { (favs, profile) ->
                _uiState.value = _uiState.value.copy(
                    favorites = favs,
                    userBeautyProfile = profile
                )
                // If skin match is active, we should re-filter products
                if (_uiState.value.isSkinMatchActive) {
                    loadProducts()
                }
            }
        }
    }

    fun loadProducts() {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            getProductsUseCase(
                category = _uiState.value.selectedCategory,
                brand = _uiState.value.selectedBrand,
                search = _uiState.value.searchQuery
            ).onSuccess { list ->
                // Apply all filters locally
                var finalProducts = list
                val state = _uiState.value

                // 1. Filter by search query from filter menu
                if (state.filterSearchQuery.isNotEmpty()) {
                    finalProducts = finalProducts.filter {
                        it.nameEn.contains(state.filterSearchQuery, ignoreCase = true) ||
                        it.nameAr.contains(state.filterSearchQuery, ignoreCase = true) ||
                        it.brandEn.contains(state.filterSearchQuery, ignoreCase = true) ||
                        it.brandAr.contains(state.filterSearchQuery, ignoreCase = true)
                    }
                }

                // 2. Filter by selected brands
                if (state.filterSelectedBrands.isNotEmpty()) {
                    finalProducts = finalProducts.filter {
                        state.filterSelectedBrands.contains(it.brandEn) || state.filterSelectedBrands.contains(it.brandAr)
                    }
                }

                // 3. Filter by selected categories
                if (state.filterSelectedCategories.isNotEmpty()) {
                    finalProducts = finalProducts.filter {
                        state.filterSelectedCategories.contains(it.categoryEn) || state.filterSelectedCategories.contains(it.categoryAr)
                    }
                }

                // 4. Filter by price range
                finalProducts = finalProducts.filter {
                    it.price >= state.filterMinPrice && it.price <= state.filterMaxPrice
                }

                // 5. Filter discounts only
                if (state.filterDiscountsOnly) {
                    // Let's simulate: products with odd IDs or prices ending in 0/50 have discounts
                    finalProducts = finalProducts.filter {
                        it.id.toIntOrNull()?.let { idNum -> idNum % 2 == 1 } ?: true
                    }
                }

                // 6. Filter recommended only
                if (state.filterRecommendedOnly) {
                    finalProducts = finalProducts.filter {
                        it.rating >= 4.7
                    }
                }

                // 7. Filter skin types
                if (state.filterSelectedSkinTypes.isNotEmpty()) {
                    finalProducts = finalProducts.filter { prod ->
                        state.filterSelectedSkinTypes.any { skinType ->
                            prod.skinTypeEn.contains(skinType, ignoreCase = true) ||
                            prod.skinTypeAr.contains(skinType, ignoreCase = true) ||
                            skinType.contains(prod.skinTypeEn, ignoreCase = true) ||
                            prod.skinTypeEn.contains("All", ignoreCase = true)
                        }
                    }
                }

                // 8. Filter skin concerns
                if (state.filterSelectedConcerns.isNotEmpty()) {
                    finalProducts = finalProducts.filter { prod ->
                        state.filterSelectedConcerns.any { concern ->
                            prod.skinConcernEn.contains(concern, ignoreCase = true) ||
                            prod.skinConcernAr.contains(concern, ignoreCase = true) ||
                            concern.contains(prod.skinConcernEn, ignoreCase = true)
                        }
                    }
                }

                // Apply local skin matching logic if active
                if (state.isSkinMatchActive && state.userBeautyProfile.isComplete()) {
                    val profile = state.userBeautyProfile
                    finalProducts = finalProducts.filter { product ->
                        val matchesType = product.skinTypeEn.contains("All", ignoreCase = true) ||
                                product.skinTypeEn.contains(profile.skinType, ignoreCase = true) ||
                                profile.skinType.contains(product.skinTypeEn, ignoreCase = true)
                        matchesType
                    }
                }

                _uiState.value = _uiState.value.copy(
                    products = finalProducts,
                    isLoading = false
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = err.localizedMessage ?: "Failed to load products"
                )
            }
        }
    }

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
        val nextState = !_uiState.value.isSkinMatchActive
        _uiState.value = _uiState.value.copy(isSkinMatchActive = nextState)
        loadProducts()
    }

    fun selectProduct(productId: String?) {
        if (productId == null) {
            _uiState.value = _uiState.value.copy(selectedProduct = null)
        } else {
            _uiState.value = _uiState.value.copy(isLoading = true)
            viewModelScope.launch {
                getProductDetailsUseCase(productId).onSuccess { details ->
                    _uiState.value = _uiState.value.copy(
                        selectedProduct = details,
                        isLoading = false
                    )
                }.onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = err.localizedMessage
                    )
                }
            }
        }
    }

    fun toggleFavorite(product: Product) {
        viewModelScope.launch {
            val isFav = _uiState.value.favorites.any { it.id == product.id }
            if (isFav) {
                productRepository.removeFavorite(product.id)
            } else {
                productRepository.addFavorite(product)
            }
        }
    }

    fun isProductFavorite(productId: String): Boolean {
        return _uiState.value.favorites.any { it.id == productId }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SafsafahApplication
                ProductViewModel(
                    getProductsUseCase = application.container.getProductsUseCase,
                    getProductDetailsUseCase = application.container.getProductDetailsUseCase,
                    productRepository = application.container.productRepository,
                    beautyProfileRepository = application.container.beautyProfileRepository
                )
            }
        }
    }
}
