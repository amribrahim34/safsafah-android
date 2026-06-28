package com.example.feature.product.domain.usecase

import com.example.feature.product.domain.model.Product
import com.example.feature.product.domain.repository.ProductRepository

class GetProductDetailsUseCase(private val productRepository: ProductRepository) {
    suspend operator fun invoke(id: String): Result<Product> {
        return productRepository.getProductDetails(id)
    }
}
