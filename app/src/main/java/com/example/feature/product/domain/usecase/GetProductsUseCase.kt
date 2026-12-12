package com.example.feature.product.domain.usecase

import com.example.feature.product.domain.model.ProductPage
import com.example.feature.product.domain.model.ProductQuery
import com.example.feature.product.domain.repository.ProductRepository

class GetProductsUseCase(private val productRepository: ProductRepository) {
    suspend operator fun invoke(query: ProductQuery): Result<ProductPage> =
        productRepository.getProducts(query)
}
