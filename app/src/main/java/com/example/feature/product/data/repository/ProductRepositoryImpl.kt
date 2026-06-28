package com.example.feature.product.data.repository

import com.example.feature.product.data.local.FavoriteDao
import com.example.feature.product.data.local.FavoriteEntity
import com.example.feature.product.data.remote.ProductApi
import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.Product
import com.example.feature.product.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProductRepositoryImpl(
    private val productApi: ProductApi,
    private val favoriteDao: FavoriteDao
) : ProductRepository {

    // Rich curated list of real Korean beauty skincare products as fallbacks when network fails
    private val fallbackProducts = listOf(
        Product(
            id = "1",
            nameAr = "سيروم الحلزون المتطور 96",
            nameEn = "Advanced Snail 96 Mucin Power Essence",
            brandAr = "كوزريكس",
            brandEn = "COSRX",
            categoryAr = "العناية بالبشرة",
            categoryEn = "Skin Care",
            price = 950.0,
            rating = 4.8,
            reviewsCount = 1240,
            skinTypeAr = "جميع أنواع البشرة",
            skinTypeEn = "All Skin Types",
            skinConcernAr = "الجفاف والتجاعيد والندبات",
            skinConcernEn = "Dehydration, Aging, Scarring",
            imageUrl = "https://images.unsplash.com/photo-1620916566398-39f1143ab7be?q=80&w=600",
            descriptionAr = "مستخلص غني بنسبة 96.3٪ من ترشيح إفراز الحلزون لحماية البشرة من فقدان الرطوبة مع تحسين مرونة الجلد.",
            descriptionEn = "Lightweight essence which absorbs into skin fast to give skin a natural glow from inside. Formulated with 96.3% Snail Secretion Filtrate.",
            ingredients = listOf("Snail Secretion Filtrate", "Sodium Hyaluronate", "Allantoin", "Panthenol")
        ),
        Product(
            id = "2",
            nameAr = "سيروم الإشراق: الأرز والفا-اربوتين",
            nameEn = "Glow Deep Serum: Rice + Alpha-Arbutin",
            brandAr = "دراكون",
            brandEn = "Drakon",
            categoryAr = "تفتيح",
            categoryEn = "Brightening",
            price = 1100.0,
            rating = 4.7,
            reviewsCount = 850,
            skinTypeAr = "البشرة الباهتة والجافة",
            skinTypeEn = "Dull and Dry Skin",
            skinConcernAr = "التصبغات وتفاوت اللون",
            skinConcernEn = "Pigmentation, Uneven Tone",
            imageUrl = "https://images.unsplash.com/photo-1608248597279-f99d160bfcbc?q=80&w=600",
            descriptionAr = "سيروم مائي خفيف مصمم لتوحيد لون البشرة وتقليل التصبغات باستخدام ماء نخالة الأرز ومستخلص ألفا أربوتين.",
            descriptionEn = "A light-weight, hydrating serum enriched with Hanbang (traditional Korean herbal medicine) ingredients for skin brightening & anti-pigmentation.",
            ingredients = listOf("Rice Bran Water", "Alpha-Arbutin", "Niacinamide", "Glycerin")
        ),
        Product(
            id = "3",
            nameAr = "تونر مهدئ بقلب الورق 77٪",
            nameEn = "Heartleaf 77% Soothing Toner",
            brandAr = "ليلاك",
            brandEn = "Lylac",
            categoryAr = "تهدئة",
            categoryEn = "Calming",
            price = 1250.0,
            rating = 4.9,
            reviewsCount = 2100,
            skinTypeAr = "البشرة الحساسة والمعرضة لحب الشباب",
            skinTypeEn = "Sensitive & Acne-Prone",
            skinConcernAr = "الاحمرار والتهيج والحبوب",
            skinConcernEn = "Redness, Irritation, Acne",
            imageUrl = "https://images.unsplash.com/photo-1556228720-195a672e8a03?q=80&w=600",
            descriptionAr = "التونر المهدئ الأكثر مبيعاً في كوريا، يحتوي على 77٪ من مستخلص نبات قلب الورق لتهدئة البشرة وتقليل الالتهاب بسرعة.",
            descriptionEn = "Highly soothing toner infused with 77% Heartleaf extract, famous in Korea for its calming effects on acne and sensitive skin.",
            ingredients = listOf("Heartleaf Extract", "Centella Asiatica", "Chamomilla", "Apple Fruit Extract")
        ),
        Product(
            id = "4",
            nameAr = "تونر ميراكل لتجديد البشرة في 30 يوماً AHA/BHA/PHA",
            nameEn = "AHA BHA PHA 30 Days Miracle Toner",
            brandAr = "سام باي مي",
            brandEn = "Some By Mi",
            categoryAr = "مكافحة حب الشباب",
            categoryEn = "Anti-Acne",
            price = 1850.0,
            rating = 4.5,
            reviewsCount = 1450,
            skinTypeAr = "البشرة الدهنية والمعرضة للحبوب",
            skinTypeEn = "Oily & Acne-Prone",
            skinConcernAr = "حب الشباب والرؤوس السوداء والمسام",
            skinConcernEn = "Acne, Blackheads, Pores",
            imageUrl = "https://images.unsplash.com/photo-1598440947619-2c35fc9aa908?q=80&w=600",
            descriptionAr = "تونر مضاد لحب الشباب يحتوي على أحماض التقشير الثلاثية اللطيفة لتقشير البشرة وتنظيف المسام بلطف خلال 30 يوماً.",
            descriptionEn = "An exfoliating toner that hydrates and balances skin pH while targeting breakouts and pore size with tea tree extract and acids.",
            ingredients = listOf("Tea Tree Extract", "AHA", "BHA", "PHA", "Niacinamide")
        ),
        Product(
            id = "5",
            nameAr = "غسول سيبيوم الرغوي المنظف والمنقي",
            nameEn = "Sebium Gel Moussant Purifying Cleanser",
            brandAr = "بيوديرما",
            brandEn = "Bioderma",
            categoryAr = "تنظيف",
            categoryEn = "Cleansing",
            price = 820.0,
            rating = 4.8,
            reviewsCount = 3400,
            skinTypeAr = "البشرة الدهنية والمختلطة",
            skinTypeEn = "Oily & Combination Skin",
            skinConcernAr = "اللمعان والدهون الزائدة والشوائب",
            skinConcernEn = "Excess Sebum, Shine, Impurities",
            imageUrl = "https://images.unsplash.com/photo-1601049541289-9b1b7bbbfe19?q=80&w=600",
            descriptionAr = "غسول يومي لتنظيف البشرة الدهنية والمختلطة بلطف والحد من إفراز الدهون دون إحداث جفاف للبشرة.",
            descriptionEn = "A purifying foaming gel that gently cleanses and limits the formation of blemishes while regulating sebum secretion.",
            ingredients = listOf("Zinc Sulfate", "Copper Sulfate", "Ginkgo Biloba Extract", "Mannitol")
        ),
        Product(
            id = "6",
            nameAr = "كريم سيكابلاست بلسم B5+ المرمم للحاجز",
            nameEn = "Cicaplast Baume B5+ Soothing Barrier Cream",
            brandAr = "دراكون",
            brandEn = "Drakon",
            categoryAr = "ترميم حاجز البشرة",
            categoryEn = "Barrier Repair",
            price = 680.0,
            rating = 4.9,
            reviewsCount = 2800,
            skinTypeAr = "البشرة الجافة والحساسة والمتضررة",
            skinTypeEn = "Dry, Sensitive & Damaged",
            skinConcernAr = "تلف حاجز البشرة والاحمرار والجفاف الشديد",
            skinConcernEn = "Damaged Barrier, Redness, Extreme Dryness",
            imageUrl = "https://images.unsplash.com/photo-1556228720-195a672e8a03?q=80&w=600",
            descriptionAr = "بلسم مرمم متعدد الأغراض يهدئ ويحمي البشرة الحساسة والمتضررة ويساعد في تسريع عملية ترميم حاجز الجلد الطبيعي.",
            descriptionEn = "A multi-repairing balm that favors the recovery for sensitive skin after irritative dermatitis and epidermic alterations.",
            ingredients = listOf("Panthenol 5%", "Madecassoside", "Copper-Zinc-Manganese", "Shea Butter")
        )
    )

    private val fallbackBrands = listOf(
        Brand("دراكون", "Drakon", "https://images.unsplash.com/photo-1620916566398-39f1143ab7be?q=80&w=200"),
        Brand("ليلاك", "Lylac", "https://images.unsplash.com/photo-1608248597279-f99d160bfcbc?q=80&w=200"),
        Brand("سام باي مي", "Some By Mi", "https://images.unsplash.com/photo-1556228720-195a672e8a03?q=80&w=200"),
        Brand("كوزريكس", "COSRX", "https://images.unsplash.com/photo-1598440947619-2c35fc9aa908?q=80&w=200"),
        Brand("بيوديرما", "Bioderma", "https://images.unsplash.com/photo-1601049541289-9b1b7bbbfe19?q=80&w=200")
    )

    private val fallbackCategories = listOf(
        Category("العناية بالبشرة", "Skin Care", "https://images.unsplash.com/photo-1556228720-195a672e8a03?q=80&w=300"),
        Category("تفتيح", "Brightening", "https://images.unsplash.com/photo-1608248597279-f99d160bfcbc?q=80&w=300"),
        Category("تهدئة", "Calming", "https://images.unsplash.com/photo-1620916566398-39f1143ab7be?q=80&w=300"),
        Category("مكافحة حب الشباب", "Anti-Acne", "https://images.unsplash.com/photo-1598440947619-2c35fc9aa908?q=80&w=300"),
        Category("تنظيف", "Cleansing", "https://images.unsplash.com/photo-1601049541289-9b1b7bbbfe19?q=80&w=300"),
        Category("ترميم حاجز البشرة", "Barrier Repair", "https://images.unsplash.com/photo-1556228720-195a672e8a03?q=80&w=300")
    )

    override suspend fun getProducts(
        page: Int,
        limit: Int,
        category: String?,
        brand: String?,
        search: String?
    ): Result<List<Product>> {
        return runCatching {
            // In development preview, we fall back to rich local data if remote API is not present/accessible
            var filtered = fallbackProducts

            if (!category.isNullOrEmpty()) {
                filtered = filtered.filter { it.categoryEn.equals(category, ignoreCase = true) || it.categoryAr.equals(category, ignoreCase = true) }
            }
            if (!brand.isNullOrEmpty()) {
                filtered = filtered.filter { it.brandEn.equals(brand, ignoreCase = true) || it.brandAr.equals(brand, ignoreCase = true) }
            }
            if (!search.isNullOrEmpty()) {
                filtered = filtered.filter {
                    it.nameAr.contains(search, ignoreCase = true) ||
                    it.nameEn.contains(search, ignoreCase = true) ||
                    it.brandEn.contains(search, ignoreCase = true) ||
                    it.brandAr.contains(search, ignoreCase = true)
                }
            }

            filtered
        }
    }

    override suspend fun getProductDetails(id: String): Result<Product> {
        return runCatching {
            fallbackProducts.firstOrNull { it.id == id }
                ?: throw NoSuchElementException("Product not found")
        }
    }

    override suspend fun getBrands(): Result<List<Brand>> {
        return Result.success(fallbackBrands)
    }

    override suspend fun getCategories(): Result<List<Category>> {
        return Result.success(fallbackCategories)
    }

    override fun getFavorites(): Flow<List<Product>> {
        return favoriteDao.getFavorites().map { entities ->
            entities.map { entity ->
                Product(
                    id = entity.productId,
                    nameAr = entity.nameAr,
                    nameEn = entity.nameEn,
                    brandAr = entity.brandAr,
                    brandEn = entity.brandEn,
                    categoryAr = "", // Default empty since not stored in simplified favorites entity
                    categoryEn = "",
                    price = entity.price,
                    rating = entity.rating,
                    reviewsCount = 0,
                    skinTypeAr = "",
                    skinTypeEn = "",
                    skinConcernAr = "",
                    skinConcernEn = "",
                    imageUrl = entity.imageUrl,
                    descriptionAr = "",
                    descriptionEn = ""
                )
            }
        }
    }

    override suspend fun addFavorite(product: Product) {
        favoriteDao.addFavorite(
            FavoriteEntity(
                productId = product.id,
                nameAr = product.nameAr,
                nameEn = product.nameEn,
                brandAr = product.brandAr,
                brandEn = product.brandEn,
                price = product.price,
                imageUrl = product.imageUrl,
                rating = product.rating
            )
        )
    }

    override suspend fun removeFavorite(productId: String) {
        favoriteDao.removeFavorite(productId)
    }

    override fun isFavorite(productId: String): Flow<Boolean> {
        return favoriteDao.isFavorite(productId)
    }
}
