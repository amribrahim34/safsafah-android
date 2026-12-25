package com.example.feature.cart.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.feature.cart.domain.model.CartItem

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: String,
    val productNameAr: String,
    val productNameEn: String,
    val price: Double,
    val qty: Int,
    val imageUrl: String,
    val brandAr: String,
    val brandEn: String,
    @ColumnInfo(defaultValue = "") val sku: String = ""
) {
    fun toDomain(): CartItem = CartItem(
        id = id,
        productId = productId,
        productNameAr = productNameAr,
        productNameEn = productNameEn,
        price = price,
        qty = qty,
        imageUrl = imageUrl,
        brandAr = brandAr,
        brandEn = brandEn,
        sku = sku
    )

    companion object {
        fun fromDomain(item: CartItem): CartItemEntity = CartItemEntity(
            id = item.id,
            productId = item.productId,
            productNameAr = item.productNameAr,
            productNameEn = item.productNameEn,
            price = item.price,
            qty = item.qty,
            imageUrl = item.imageUrl,
            brandAr = item.brandAr,
            brandEn = item.brandEn,
            sku = item.sku
        )
    }
}
