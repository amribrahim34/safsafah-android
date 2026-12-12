package com.example.ui

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.feature.auth.presentation.AuthScreen
import com.example.feature.auth.presentation.AuthViewModel
import com.example.feature.beautyprofile.presentation.BeautyProfileScreen
import com.example.feature.beautyprofile.presentation.BeautyProfileViewModel
import com.example.feature.cart.presentation.CartDrawerContent
import com.example.feature.cart.presentation.CartViewModel
import com.example.feature.cart.presentation.CheckoutScreen
import com.example.feature.product.presentation.FavoritesScreen
import com.example.feature.product.presentation.ProductDetailsScreen
import com.example.feature.product.presentation.ProductGridScreen
import com.example.feature.product.presentation.ProductViewModel
import com.example.ui.theme.Accent
import com.example.ui.theme.Primary
import com.example.ui.theme.PrimaryLight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.Product
import com.example.feature.product.presentation.ProductUiState
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

sealed class Screen {
    object Home : Screen()
    object Products : Screen()
    object Favorites : Screen()
    object BeautyProfile : Screen()
    object Cart : Screen()
    object Checkout : Screen()
    object Auth : Screen()
}

// Helper to get localized string in-app dynamically
fun getBilingualString(context: Context, resId: Int, isArabic: Boolean): String {
    val locale = if (isArabic) java.util.Locale("ar") else java.util.Locale("en")
    val config = android.content.res.Configuration(context.resources.configuration)
    config.setLocale(locale)
    val localizedContext = context.createConfigurationContext(config)
    return localizedContext.resources.getString(resId)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    productViewModel: ProductViewModel = viewModel(factory = ProductViewModel.Factory),
    cartViewModel: CartViewModel = viewModel(factory = CartViewModel.Factory),
    beautyProfileViewModel: BeautyProfileViewModel = viewModel(factory = BeautyProfileViewModel.Factory),
    authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isArabic by remember { mutableStateOf(true) } // Default to Arabic

    val productUiState by productViewModel.uiState.collectAsState()
    val cartUiState by cartViewModel.uiState.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val authUiState by authViewModel.uiState.collectAsState()
    val isLoggedIn = authState.isLoggedIn

    var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }
    var activeProductId by remember { mutableStateOf<String?>(null) }

    // When authentication succeeds, leave the auth screen and return to Home.
    LaunchedEffect(authUiState.justAuthenticated) {
        if (authUiState.justAuthenticated) {
            authViewModel.consumeAuthenticatedEvent()
            currentScreen = Screen.Home
        }
    }
    // If the user logs out while on a logged-in-only tab, fall back to Home.
    LaunchedEffect(isLoggedIn) {
        if (!isLoggedIn && (currentScreen is Screen.Cart || currentScreen is Screen.BeautyProfile)) {
            currentScreen = Screen.Home
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    // Determine layout direction dynamically
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            drawerContent = {
                // ModalDrawerSheet contains the cart items list
                Box(
                    modifier = Modifier.fillMaxHeight(),
                    contentAlignment = if (isArabic) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    CartDrawerContent(
                        uiState = cartUiState,
                        isArabic = isArabic,
                        onCloseCart = { coroutineScope.launch { drawerState.close() } },
                        onIncrementQty = { id, qty -> cartViewModel.incrementQty(id, qty) },
                        onDecrementQty = { id, qty -> cartViewModel.decrementQty(id, qty) },
                        onRemoveItem = { id -> cartViewModel.removeFromCart(id) },
                        onCheckout = {
                            coroutineScope.launch {
                                drawerState.close()
                                currentScreen = Screen.Checkout
                            }
                        }
                    )
                }
            }
        ) {
            Scaffold(
                topBar = {
                    if (activeProductId == null && currentScreen != Screen.Checkout && currentScreen != Screen.Auth) {
                        TopAppBar(
                            title = {
                                Text(
                                    text = getBilingualString(context, R.string.app_name, isArabic),
                                    fontWeight = FontWeight.Bold,
                                    color = Primary,
                                    letterSpacing = 1.sp
                                )
                            },
                            actions = {
                                // Sign in (guest) / Logout (authenticated) action
                                TextButton(
                                    onClick = {
                                        if (isLoggedIn) {
                                            authViewModel.logout()
                                            currentScreen = Screen.Home
                                        } else {
                                            currentScreen = Screen.Auth
                                        }
                                    },
                                    modifier = Modifier.testTag("login_mode_btn")
                                ) {
                                    Text(
                                        text = if (isLoggedIn) {
                                            if (isArabic) "خروج" else "Logout"
                                        } else {
                                            if (isArabic) "دخول" else "Sign in"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        color = Accent
                                    )
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                // Language Switch Button
                                TextButton(
                                    onClick = { isArabic = !isArabic },
                                    modifier = Modifier.testTag("language_toggle_btn")
                                ) {
                                    Text(
                                        text = if (isArabic) "English" else "العربية",
                                        fontWeight = FontWeight.Bold,
                                        color = Primary
                                    )
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                // Shopping Cart Icon with Badge
                                Box(
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(48.dp)
                                        .clickable {
                                            coroutineScope.launch {
                                                if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                            }
                                        }
                                        .testTag("cart_badge_container"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ShoppingCart,
                                        contentDescription = "Cart",
                                        tint = Primary
                                    )
                                    val cartCount = cartUiState.cartItems.sumOf { it.qty }
                                    if (cartCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 4.dp, end = 4.dp)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(Accent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = cartCount.toString(),
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                        )
                    }
                },
                bottomBar = {
                    if (activeProductId == null && currentScreen != Screen.Checkout && currentScreen != Screen.Auth) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp
                        ) {
                            if (!isLoggedIn) {
                                // GUEST MODE (2 buttons)
                                NavigationBarItem(
                                    selected = currentScreen is Screen.Home,
                                    onClick = { currentScreen = Screen.Home },
                                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                    label = { Text(getBilingualString(context, R.string.nav_home, isArabic), fontWeight = FontWeight.Bold) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Primary,
                                        selectedTextColor = Primary,
                                        indicatorColor = PrimaryLight
                                    ),
                                    modifier = Modifier.testTag("nav_home_tab")
                                )

                                NavigationBarItem(
                                    selected = currentScreen is Screen.Products,
                                    onClick = { currentScreen = Screen.Products },
                                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                                    label = { Text(getBilingualString(context, R.string.nav_products, isArabic), fontWeight = FontWeight.Bold) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Primary,
                                        selectedTextColor = Primary,
                                        indicatorColor = PrimaryLight
                                    ),
                                    modifier = Modifier.testTag("nav_products_tab")
                                )
                            } else {
                                // LOGGED-IN MODE (4 buttons)
                                NavigationBarItem(
                                    selected = currentScreen is Screen.Home,
                                    onClick = { currentScreen = Screen.Home },
                                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                    label = { Text(getBilingualString(context, R.string.nav_home, isArabic), fontWeight = FontWeight.Bold) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Primary,
                                        selectedTextColor = Primary,
                                        indicatorColor = PrimaryLight
                                    ),
                                    modifier = Modifier.testTag("nav_home_tab")
                                )

                                NavigationBarItem(
                                    selected = currentScreen is Screen.Products,
                                    onClick = { currentScreen = Screen.Products },
                                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                                    label = { Text(getBilingualString(context, R.string.nav_products, isArabic), fontWeight = FontWeight.Bold) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Primary,
                                        selectedTextColor = Primary,
                                        indicatorColor = PrimaryLight
                                    ),
                                    modifier = Modifier.testTag("nav_products_tab")
                                )

                                NavigationBarItem(
                                    selected = currentScreen is Screen.Cart,
                                    onClick = { currentScreen = Screen.Cart },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                val cartCount = cartUiState.cartItems.sumOf { it.qty }
                                                if (cartCount > 0) {
                                                    Badge { Text(cartCount.toString()) }
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Default.ShoppingCart, contentDescription = null)
                                        }
                                    },
                                    label = { Text(getBilingualString(context, R.string.nav_cart, isArabic), fontWeight = FontWeight.Bold) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Primary,
                                        selectedTextColor = Primary,
                                        indicatorColor = PrimaryLight
                                    ),
                                    modifier = Modifier.testTag("nav_cart_tab")
                                )

                                NavigationBarItem(
                                    selected = currentScreen is Screen.BeautyProfile,
                                    onClick = { currentScreen = Screen.BeautyProfile },
                                    icon = { Icon(Icons.Default.Person, contentDescription = null) },
                                    label = { Text(getBilingualString(context, R.string.nav_my_account, isArabic), fontWeight = FontWeight.Bold) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Primary,
                                        selectedTextColor = Primary,
                                        indicatorColor = PrimaryLight
                                    ),
                                    modifier = Modifier.testTag("nav_profile_tab")
                                )
                            }
                        }
                    }
                },
                modifier = modifier
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    val currentProductId = activeProductId

                    if (currentProductId != null) {
                        // Product Details Fullscreen view
                        val product = productUiState.products.find { it.id == currentProductId }
                            ?: productUiState.favorites.find { it.id == currentProductId }

                        if (product != null) {
                            ProductDetailsScreen(
                                product = product,
                                isArabic = isArabic,
                                isFavorite = productViewModel.isProductFavorite(product.id),
                                onBack = { activeProductId = null },
                                onToggleFavorite = { productViewModel.toggleFavorite(product) },
                                onAddToCart = {
                                    cartViewModel.addToCart(
                                        productId = product.id,
                                        nameAr = product.nameAr,
                                        nameEn = product.nameEn,
                                        price = product.price,
                                        imageUrl = product.imageUrl,
                                        brandAr = product.brandAr,
                                        brandEn = product.brandEn
                                    )
                                    coroutineScope.launch {
                                        drawerState.open()
                                    }
                                }
                            )
                        } else {
                            // Fetch detail or fallback
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Primary)
                            }
                            LaunchedEffect(currentProductId) {
                                productViewModel.selectProduct(currentProductId)
                            }
                            val selectedDetail = productUiState.selectedProduct
                            if (selectedDetail != null && selectedDetail.id == currentProductId) {
                                ProductDetailsScreen(
                                    product = selectedDetail,
                                    isArabic = isArabic,
                                    isFavorite = productViewModel.isProductFavorite(selectedDetail.id),
                                    onBack = {
                                        productViewModel.selectProduct(null)
                                        activeProductId = null
                                    },
                                    onToggleFavorite = { productViewModel.toggleFavorite(selectedDetail) },
                                    onAddToCart = {
                                        cartViewModel.addToCart(
                                            productId = selectedDetail.id,
                                            nameAr = selectedDetail.nameAr,
                                            nameEn = selectedDetail.nameEn,
                                            price = selectedDetail.price,
                                            imageUrl = selectedDetail.imageUrl,
                                            brandAr = selectedDetail.brandAr,
                                            brandEn = selectedDetail.brandEn
                                        )
                                        coroutineScope.launch {
                                            drawerState.open()
                                        }
                                    }
                                )
                            }
                        }
                    } else if (currentScreen == Screen.Auth) {
                        AuthScreen(
                            uiState = authUiState,
                            isArabic = isArabic,
                            onLogin = { id, pw -> authViewModel.login(id, pw) },
                            onRegister = { name, email, phone, pw ->
                                authViewModel.register(name, email, phone, pw)
                            },
                            onSwitchMode = { authViewModel.switchMode(it) },
                            onContinueAsGuest = { currentScreen = Screen.Home }
                        )
                    } else if (currentScreen == Screen.Checkout) {
                        CheckoutScreen(
                            uiState = cartUiState,
                            isArabic = isArabic,
                            onBack = {
                                cartViewModel.resetCheckout()
                                currentScreen = Screen.Products
                            },
                            onPlaceOrder = { name, address, phone ->
                                cartViewModel.checkout(name, address, phone)
                            }
                        )
                    } else {
                        // Regular Screens based on selected tab
                        when (currentScreen) {
                            Screen.Home -> {
                                HomeScreen(
                                    uiState = productUiState,
                                    isArabic = isArabic,
                                    onNavigateToProducts = { currentScreen = Screen.Products },
                                    onProductSelected = { id -> activeProductId = id },
                                    onAddToCart = { prod ->
                                        cartViewModel.addToCart(
                                            productId = prod.id,
                                            nameAr = prod.nameAr,
                                            nameEn = prod.nameEn,
                                            price = prod.price,
                                            imageUrl = prod.imageUrl,
                                            brandAr = prod.brandAr,
                                            brandEn = prod.brandEn
                                        )
                                    }
                                )
                            }
                            Screen.Products -> {
                                ProductGridScreen(
                                    uiState = productUiState,
                                    isArabic = isArabic,
                                    onProductSelected = { id -> activeProductId = id },
                                    onCategorySelected = { cat -> productViewModel.selectCategory(cat) },
                                    onBrandSelected = { brand -> productViewModel.selectBrand(brand) },
                                    onSearchChanged = { query -> productViewModel.updateSearchQuery(query) },
                                    onToggleSkinMatch = { productViewModel.toggleSkinMatch() },
                                    onToggleFavorite = { prod -> productViewModel.toggleFavorite(prod) },
                                    onAddToCart = { prod ->
                                        cartViewModel.addToCart(
                                            productId = prod.id,
                                            nameAr = prod.nameAr,
                                            nameEn = prod.nameEn,
                                            price = prod.price,
                                            imageUrl = prod.imageUrl,
                                            brandAr = prod.brandAr,
                                            brandEn = prod.brandEn
                                        )
                                    },
                                    onNavigateToProfile = { currentScreen = Screen.BeautyProfile },
                                    onUpdateFilters = { s, b, c, minP, maxP, disc, rec, skin, conc ->
                                        productViewModel.updateFilters(s, b, c, minP, maxP, disc, rec, skin, conc)
                                    },
                                    onClearAllFilters = { productViewModel.clearAllFilters() },
                                    onRemoveDiscountFilter = { productViewModel.removeDiscountFilter() }
                                )
                            }
                            Screen.Favorites -> {
                                FavoritesScreen(
                                    uiState = productUiState,
                                    isArabic = isArabic,
                                    onProductSelected = { id -> activeProductId = id },
                                    onRemoveFavorite = { prod -> productViewModel.toggleFavorite(prod) },
                                    onAddToCart = { prod ->
                                        cartViewModel.addToCart(
                                            productId = prod.id,
                                            nameAr = prod.nameAr,
                                            nameEn = prod.nameEn,
                                            price = prod.price,
                                            imageUrl = prod.imageUrl,
                                            brandAr = prod.brandAr,
                                            brandEn = prod.brandEn
                                        )
                                    }
                                )
                            }
                            Screen.Cart -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background)
                                ) {
                                    CartDrawerContent(
                                        uiState = cartUiState,
                                        isArabic = isArabic,
                                        onCloseCart = { currentScreen = Screen.Products },
                                        onIncrementQty = { id, qty -> cartViewModel.incrementQty(id, qty) },
                                        onDecrementQty = { id, qty -> cartViewModel.decrementQty(id, qty) },
                                        onRemoveItem = { id -> cartViewModel.removeFromCart(id) },
                                        onCheckout = { currentScreen = Screen.Checkout }
                                    )
                                }
                            }
                            Screen.BeautyProfile -> {
                                BeautyProfileScreen(
                                    viewModel = beautyProfileViewModel,
                                    isArabic = isArabic
                                )
                            }
                            else -> {}
                        }
                    }
                }
            }
        }
    }
}

// Coral red used for discounts / prices throughout the home page
private val HomeCoral = Color(0xFFD35E4E)
private val HomeTeal = Color(0xFF1A8077)

private fun homeFormatPrice(price: Double, isArabic: Boolean): String {
    val intStr = price.toInt().toString()
    return if (isArabic) {
        val ar = intStr.map { c ->
            if (c in '0'..'9') "٠١٢٣٤٥٦٧٨٩"[c - '0'] else c
        }.joinToString("")
        "$ar ج.م"
    } else {
        "EGP ${price.toInt()}"
    }
}

@Composable
fun HomeScreen(
    uiState: ProductUiState,
    isArabic: Boolean,
    onNavigateToProducts: () -> Unit,
    onProductSelected: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    val products = uiState.products

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. Top announcement strip
        HomeAnnouncementBar(isArabic)

        // 2. Search bar
        HomeSearchBar(isArabic, onNavigateToProducts)

        // 3. Hero banner
        HomeHeroBanner(isArabic, onNavigateToProducts)

        // 4. Offers & Discounts
        HomeSectionHeader(
            title = if (isArabic) "عروض وتخفيضات" else "Offers & Discounts",
            actionLabel = if (isArabic) "المزيد" else "More",
            onAction = onNavigateToProducts
        )
        HomeProductRow(
            products = products.filter { it.id == "1" || it.id == "3" || it.id == "5" }.ifEmpty { products },
            isArabic = isArabic,
            onProductSelected = onProductSelected,
            onAddToCart = onAddToCart
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 5. Trust badges
        HomeTrustBadges(isArabic)

        // 6. New arrivals
        HomeSectionHeader(
            title = if (isArabic) "وصل حديثاً" else "New Arrivals",
            actionLabel = if (isArabic) "المزيد" else "More",
            onAction = onNavigateToProducts
        )
        HomeProductRow(products, isArabic, onProductSelected, onAddToCart)

        // 7. Shop by category
        HomeSectionHeader(
            title = if (isArabic) "تسوق حسب الفئة" else "Shop by Category",
            actionLabel = if (isArabic) "الكل" else "All",
            onAction = onNavigateToProducts
        )
        HomeCategoryRow(uiState.categories, isArabic, onNavigateToProducts)

        // 8. Some By Mi brand section
        HomeSectionHeader(
            title = if (isArabic) "تسوق Some By Mi" else "Shop Some By Mi",
            actionLabel = if (isArabic) "المزيد" else "More",
            onAction = onNavigateToProducts
        )
        HomeProductRow(
            products = products.filter { it.brandEn == "Some By Mi" }.ifEmpty { products.reversed() },
            isArabic = isArabic,
            onProductSelected = onProductSelected,
            onAddToCart = onAddToCart
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 9. Promotional face banner
        HomePromoBanner(isArabic, onNavigateToProducts)

        // 10. Sun protection
        HomeSectionHeader(
            title = if (isArabic) "منتجات الحماية من الشمس" else "Sun Protection",
            actionLabel = if (isArabic) "المزيد" else "More",
            onAction = onNavigateToProducts
        )
        HomeProductRow(products.reversed(), isArabic, onProductSelected, onAddToCart)

        // 11. Shop by brand
        HomeSectionHeader(
            title = if (isArabic) "تسوق حسب العلامة التجارية" else "Shop by Brand",
            actionLabel = if (isArabic) "الكل" else "All",
            onAction = onNavigateToProducts
        )
        HomeBrandGrid(uiState.brands, onNavigateToProducts)

        // 12. Best sellers
        HomeSectionHeader(
            title = if (isArabic) "الأكثر مبيعاً" else "Best Sellers",
            actionLabel = if (isArabic) "المزيد" else "More",
            onAction = onNavigateToProducts
        )
        HomeProductRow(
            products = products.sortedByDescending { it.rating },
            isArabic = isArabic,
            onProductSelected = onProductSelected,
            onAddToCart = onAddToCart
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 13. Footer
        HomeFooter(isArabic)
    }
}

@Composable
private fun HomeAnnouncementBar(isArabic: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Primary)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.ShoppingCart,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (isArabic) {
                "توصيل لكل أنحاء الجمهورية · الدفع عند الاستلام"
            } else {
                "Nationwide delivery · Cash on delivery available"
            },
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeSearchBar(isArabic: Boolean, onNavigateToProducts: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable { onNavigateToProducts() },
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryLight),
        shape = RoundedCornerShape(24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = Primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = if (isArabic) "ابحثي عن منتج، ماركة، أو فئة..." else "Search for a product, brand, or category...",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeHeroBanner(isArabic: Boolean, onNavigateToProducts: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(170.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onNavigateToProducts() }
    ) {
        AsyncImage(
            model = "https://images.unsplash.com/photo-1556228578-8c89e6adf883?q=80&w=900",
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .background(PrimaryLight),
            contentScale = ContentScale.Crop
        )
        // Dark gradient scrim for text legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(Primary.copy(alpha = 0.85f), Color.Transparent)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isArabic) "توصيل لكل أنحاء مصر" else "Delivery across Egypt",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isArabic) "منتجات كورية أصلية بأفضل الأسعار" else "Authentic Korean beauty at the best prices",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.95f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onNavigateToProducts,
                colors = ButtonDefaults.buttonColors(containerColor = Accent),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (isArabic) "تسوقي الآن" else "Shop Now",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = Primary,
            modifier = Modifier.clickable { onAction() }
        )
    }
}

@Composable
private fun HomeProductRow(
    products: List<Product>,
    isArabic: Boolean,
    onProductSelected: (String) -> Unit,
    onAddToCart: (Product) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        products.forEach { product ->
            HomeProductCard(
                product = product,
                isArabic = isArabic,
                onClick = { onProductSelected(product.id) },
                onAddToCart = { onAddToCart(product) }
            )
        }
    }
}

@Composable
private fun HomeProductCard(
    product: Product,
    isArabic: Boolean,
    onClick: () -> Unit,
    onAddToCart: () -> Unit
) {
    val hasDiscount = product.id == "1" || product.id == "3" || product.id == "5"
    val discountText = if (product.id == "3") "-20%" else "-15%"

    Card(
        modifier = Modifier
            .width(150.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box {
                AsyncImage(
                    model = product.imageUrl,
                    contentDescription = product.name(isArabic),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(PrimaryLight),
                    contentScale = ContentScale.Crop
                )
                if (hasDiscount) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(HomeCoral)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = discountText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = product.brand(isArabic),
                    style = MaterialTheme.typography.labelSmall,
                    color = HomeTeal,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = if (isArabic) TextAlign.End else TextAlign.Start
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = product.name(isArabic),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = TextPrimary,
                    modifier = Modifier
                        .height(34.dp)
                        .fillMaxWidth(),
                    textAlign = if (isArabic) TextAlign.End else TextAlign.Start
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = homeFormatPrice(product.price, isArabic),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = HomeCoral
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Primary)
                            .clickable { onAddToCart() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add to cart",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTrustBadges(isArabic: Boolean) {
    data class Badge(val line1: String, val line2: String, val color: Color)
    val badges = listOf(
        Badge(if (isArabic) "أصلي" else "Original", "100%", Primary),
        Badge(if (isArabic) "الدفع عند" else "Cash on", if (isArabic) "الاستلام" else "Delivery", Accent),
        Badge(if (isArabic) "خصم حتى" else "Up to", "20%", HomeCoral)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        badges.forEach { badge ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(badge.color),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = badge.line1,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = badge.line2,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCategoryRow(
    categories: List<Category>,
    isArabic: Boolean,
    onNavigateToProducts: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        categories.forEach { category ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(76.dp)
                    .clickable { onNavigateToProducts() }
            ) {
                AsyncImage(
                    model = category.imageUrl,
                    contentDescription = category.name(isArabic),
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(PrimaryLight)
                        .border(1.dp, PrimaryLight, CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = category.name(isArabic),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun HomePromoBanner(isArabic: Boolean, onNavigateToProducts: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .height(140.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Primary)
            .clickable { onNavigateToProducts() }
    ) {
        // Face image on one side
        AsyncImage(
            model = "https://images.unsplash.com/photo-1570172619644-dfd03ed5d881?q=80&w=600",
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(140.dp),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(Primary, Primary.copy(alpha = 0.6f), Color.Transparent)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(20.dp)
                .fillMaxWidth(0.65f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isArabic) "اكتشفي مجموعة العناية المناسبة لبشرتك" else "Discover the right routine for your skin",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = onNavigateToProducts,
                colors = ButtonDefaults.buttonColors(containerColor = Accent),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (isArabic) "ابدئي الآن" else "Start now",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun HomeBrandGrid(
    brands: List<Brand>,
    onNavigateToProducts: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        brands.forEach { brand ->
            Box(
                modifier = Modifier
                    .size(width = 110.dp, height = 64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, PrimaryLight, RoundedCornerShape(12.dp))
                    .clickable { onNavigateToProducts() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = brand.nameEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeFooter(isArabic: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Primary)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "SAFSAFAH",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )
        Text(
            text = if (isArabic) {
                "وجهتكِ الأولى للعناية بالبشرة الكورية الأصلية في مصر"
            } else {
                "Your destination for authentic Korean skincare in Egypt"
            },
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center
        )
        Divider(color = Color.White.copy(alpha = 0.2f))
        Text(
            text = if (isArabic) "© SAFSAFAH 2026 · جميع الحقوق محفوظة" else "© SAFSAFAH 2026 · All rights reserved",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )
    }
}
