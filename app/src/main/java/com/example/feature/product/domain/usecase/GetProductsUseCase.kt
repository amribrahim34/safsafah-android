package com.example.feature.product.domain.usecase

import com.example.feature.product.domain.model.Product
import com.example.feature.product.domain.repository.ProductRepository

class GetProductsUseCase(private val productRepository: ProductRepository) {
    suspend operator fun invoke(
        page: Int = 1,
        limit: Int = 20,
        category: String? = null,
        brand: String? = null,
        search: String? = null
    ): Result<List<Product>> {
        return productRepository.getProducts(page, limit, category, brand, search)
    }
}
