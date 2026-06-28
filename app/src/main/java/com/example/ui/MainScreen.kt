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
import com.example.ui.theme.TextSecondary
import com.example.feature.product.presentation.ProductUiState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.launch

sealed class Screen {
    object Home : Screen()
    object Products : Screen()
    object Favorites : Screen()
    object BeautyProfile : Screen()
    object Cart : Screen()
    object Checkout : Screen()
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isArabic by remember { mutableStateOf(true) } // Default to Arabic
    var isLoggedIn by remember { mutableStateOf(false) } // Default to Guest

    val productUiState by productViewModel.uiState.collectAsState()
    val cartUiState by cartViewModel.uiState.collectAsState()

    var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }
    var activeProductId by remember { mutableStateOf<String?>(null) }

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
                    if (activeProductId == null && currentScreen != Screen.Checkout) {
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
                                // User login mode toggle button (Guest vs Logged-In)
                                TextButton(
                                    onClick = {
                                        isLoggedIn = !isLoggedIn
                                        // Reset current screen to Home when switching modes
                                        currentScreen = Screen.Home
                                    },
                                    modifier = Modifier.testTag("login_mode_btn")
                                ) {
                                    Text(
                                        text = if (isLoggedIn) {
                                            if (isArabic) "مسجل" else "Logged In"
                                        } else {
                                            if (isArabic) "زائر" else "Guest"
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
                    if (activeProductId == null && currentScreen != Screen.Checkout) {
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
                    } else if (currentScreen == Screen.Checkout) {
                        CheckoutScreen(
                            uiState = cartUiState,
                            isArabic = isArabic,
                            onBack = {
                                cartViewModel.resetCheckout()
                                currentScreen = Screen.Products
                            },
                            onPlaceOrder = { cartViewModel.checkout() }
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

@Composable
fun HomeScreen(
    uiState: ProductUiState,
    isArabic: Boolean,
    onNavigateToProducts: () -> Unit,
    onProductSelected: (String) -> Unit,
    onAddToCart: (com.example.feature.product.domain.model.Product) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Welcome and Header banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(Primary, Primary.copy(alpha = 0.8f))
                    )
                )
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isArabic) "مرحباً بكِ في صفصفة ✨" else "Welcome to Safsafah ✨",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isArabic) {
                        "سر جمالكِ الكوري وبشرتكِ المشرقة يبدأ من هنا!"
                    } else {
                        "Your glowing K-Beauty secrets start right here!"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onNavigateToProducts,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text(
                        text = if (isArabic) "تسوقي الآن" else "Shop Now",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Popular Brands list
        Text(
            text = if (isArabic) "ماركات كورية شهيرة" else "Popular Korean Brands",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val brands = listOf("COSRX", "Some By Mi", "Bioderma", "Drakon", "Lylac")
            brands.forEach { brand ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(PrimaryLight.copy(alpha = 0.3f))
                        .clickable { onNavigateToProducts() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = brand,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )
                }
            }
        }

        // Hero feature section
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = PrimaryLight.copy(alpha = 0.2f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) "تحليل البشرة الذكي (Skin Match)" else "Smart Skin Match Analytics",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isArabic) {
                            "أكملي ملفكِ الشخصي للحصول على مطابقة مخصصة لمنتجات كوزريكس ودراكون المناسبة لنوع بشرتكِ تماماً!"
                        } else {
                            "Complete your beauty profile to dynamically match authentic Korean skincare to your exact skin concerns!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Special Discounts Section
        Text(
            text = if (isArabic) "عروض وتخفيضات مميزة 🏷️" else "Special Deals & Discounts 🏷️",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        // Render horizontal scroll of promotional cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Find products that have discount or just show first few
            val dealProducts = uiState.products.take(3)
            for (product in dealProducts) {
                Card(
                    modifier = Modifier
                        .width(160.dp)
                        .clickable { onProductSelected(product.id) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PrimaryLight.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = product.brand(isArabic),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Primary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = product.name(isArabic),
                            maxLines = 1,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${product.price.toInt()} ج.م",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = Accent
                            )
                            IconButton(
                                onClick = { onAddToCart(product) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add to cart",
                                    tint = Primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
