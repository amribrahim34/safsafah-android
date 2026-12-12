package com.example.ui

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
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import com.example.BuildConfig
import com.example.core.Analytics
import com.example.core.AppLanguage
import com.example.feature.giftwheel.GiftWheelDialog
import com.example.feature.giftwheel.GiftWheelViewModel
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.example.feature.cart.presentation.CartEvent
import com.example.ui.components.AddToCartIconButton
import com.example.ui.components.CartSnapshot
import com.example.ui.components.CartStepperControl
import com.example.ui.components.TopToastHost
import com.example.ui.components.TopToastType
import com.example.ui.components.rememberTopToastState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items

sealed class Screen {
    object Home : Screen()
    object Products : Screen()
    object Favorites : Screen()
    object BeautyProfile : Screen()
    object Cart : Screen()
    object Checkout : Screen()
    object Auth : Screen()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    productViewModel: ProductViewModel = viewModel(factory = ProductViewModel.Factory),
    cartViewModel: CartViewModel = viewModel(factory = CartViewModel.Factory),
    beautyProfileViewModel: BeautyProfileViewModel = viewModel(factory = BeautyProfileViewModel.Factory),
    authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory),
    giftWheelViewModel: GiftWheelViewModel = viewModel(factory = GiftWheelViewModel.Factory)
) {
    val context = LocalContext.current
    val isArabic = AppLanguage.isArabic

    val productUiState by productViewModel.uiState.collectAsState()
    val cartUiState by cartViewModel.uiState.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val authUiState by authViewModel.uiState.collectAsState()
    val wheelState by giftWheelViewModel.uiState.collectAsState()
    val isLoggedIn = authState.isLoggedIn

    var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }
    var activeProductId by remember { mutableStateOf<String?>(null) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val toast = rememberTopToastState()
    // Set when the shopper leaves checkout to sign in (e.g. to use a promo code), to come back after.
    var returnToCheckout by remember { mutableStateOf(false) }

    // Cart results become a SweetAlert-style toast at the top of the screen.
    LaunchedEffect(cartViewModel) {
        cartViewModel.events.collect { event ->
            when (event) {
                is CartEvent.Added -> toast.show(
                    AppLanguage.text("تمت إضافة ${event.nameAr} إلى السلة", "${event.nameEn.ifBlank { "Item" }} added to cart"),
                    TopToastType.Success
                )
                CartEvent.AddFailed -> toast.show(
                    AppLanguage.text("تعذّرت الإضافة إلى السلة، حاولي مرة أخرى", "Couldn't add to cart. Please try again."),
                    TopToastType.Error
                )
            }
        }
    }
    val cartSnapshot = remember(cartUiState.quantities, cartUiState.addingIds) {
        CartSnapshot(cartUiState.quantities, cartUiState.addingIds)
    }
    val onChangeQty: (Product, Int) -> Unit = remember(cartViewModel) { { p: Product, qty: Int -> cartViewModel.setQty(p.id, qty) } }

    var privacyAvailable by remember { mutableStateOf(false) }
    val privacyUrl = "${BuildConfig.SITE_URL}/${AppLanguage.code}/privacy-policy"
    LaunchedEffect(privacyUrl) { privacyAvailable = pageExists(privacyUrl) }

    // When authentication succeeds, leave the auth screen and return to Home.
    LaunchedEffect(authUiState.justAuthenticated) {
        if (authUiState.justAuthenticated) {
            authViewModel.consumeAuthenticatedEvent()
            currentScreen = if (returnToCheckout && cartUiState.cartItems.isNotEmpty()) Screen.Checkout else Screen.Home
            returnToCheckout = false
        }
    }
    // If the user logs out while on a logged-in-only tab, fall back to Home.
    LaunchedEffect(isLoggedIn) {
        if (!isLoggedIn && (currentScreen is Screen.Cart || currentScreen is Screen.BeautyProfile)) {
            currentScreen = Screen.Home
        }
    }
    LaunchedEffect(currentScreen) { Analytics.screen(currentScreen.javaClass.simpleName) }

    BackHandler(enabled = drawerState.isOpen || activeProductId != null || currentScreen != Screen.Home) {
        when {
            drawerState.isOpen -> coroutineScope.launch { drawerState.close() }
            activeProductId != null -> activeProductId = null
            else -> currentScreen = Screen.Home
        }
    }

    fun addToCart(product: Product) {
        if (!product.inStock) {
            toast.show(AppLanguage.text("المنتج غير متوفر حالياً", "This product is out of stock"), TopToastType.Error)
            return
        }
        cartViewModel.addToCart(
            productId = product.id,
            nameAr = product.nameAr,
            nameEn = product.nameEn,
            price = product.price,
            imageUrl = product.imageUrl,
            brandAr = product.brandAr,
            brandEn = product.brandEn
        )
        Analytics.addToCart(product.toAnalyticsItem())
        // Feedback comes from CartEvent (top toast) and the button switching to its "in cart" state.
    }

    fun startCheckout() {
        cartViewModel.beginCheckout()
        // An open product page covers every screen, so close it first.
        activeProductId = null
        currentScreen = Screen.Checkout
    }

    fun openCatalog(category: String? = null, brand: String? = null, saleOnly: Boolean = false) {
        productViewModel.showOnly(category, brand, saleOnly)
        currentScreen = Screen.Products
    }

    Localized {
      Box(Modifier.fillMaxSize()) {
        val showChrome = activeProductId == null &&
            currentScreen != Screen.Checkout && currentScreen != Screen.Auth

        if (wheelState.isOpen) {
            GiftWheelDialog(
                state = wheelState,
                needsEmail = giftWheelViewModel.needsEmail(),
                isLoggedIn = isLoggedIn,
                onSpin = giftWheelViewModel::spin,
                onClose = giftWheelViewModel::close
            )
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerState.isOpen,
            drawerContent = {
                ModalDrawerSheet {
                CartDrawerContent(
                    uiState = cartUiState,
                    isArabic = isArabic,
                    onCloseCart = { coroutineScope.launch { drawerState.close() } },
                    onIncrementQty = { id, qty -> cartViewModel.incrementQty(id, qty) },
                    onDecrementQty = { id, qty -> cartViewModel.decrementQty(id, qty) },
                    onRemoveItem = { id -> cartViewModel.removeFromCart(id) },
                    onCheckout = {
                        startCheckout()
                        coroutineScope.launch { drawerState.close() }
                    }
                )
                }
            }
        ) {
            Scaffold(
                topBar = {
                    if (showChrome) {
                        SafsafahTopBar(
                            cartCount = cartUiState.cartItems.sumOf { it.qty },
                            isLoggedIn = isLoggedIn,
                            privacyUrl = privacyUrl.takeIf { privacyAvailable },
                            onCart = { coroutineScope.launch { drawerState.open() } },
                            onFavorites = { currentScreen = Screen.Favorites },
                            onSignInOrOut = {
                                if (isLoggedIn) {
                                    authViewModel.logout()
                                    currentScreen = Screen.Home
                                } else {
                                    currentScreen = Screen.Auth
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    if (showChrome) {
                        SafsafahBottomBar(
                            current = currentScreen,
                            isLoggedIn = isLoggedIn,
                            cartCount = cartUiState.cartItems.sumOf { it.qty },
                            onSelect = { currentScreen = it }
                        )
                    }
                },
                floatingActionButton = {
                    if (showChrome && wheelState.isAvailable &&
                        (currentScreen == Screen.Home || currentScreen == Screen.Products)
                    ) {
                        FloatingActionButton(
                            onClick = giftWheelViewModel::open,
                            containerColor = Accent,
                            modifier = Modifier.testTag("gift_wheel_button")
                        ) {
                            Text("🎁", fontSize = 24.sp)
                        }
                    }
                },
                modifier = modifier
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .consumeWindowInsets(paddingValues)
                ) {
                    val productId = activeProductId
                    if (productId != null) {
                        val listed = remember(productId, productUiState.products, productUiState.newArrivals,
                            productUiState.bestSellers, productUiState.offers, productUiState.spotlight,
                            productUiState.sunCare) {
                            with(productUiState) {
                                sequenceOf(products, newArrivals, bestSellers, offers, spotlight, sunCare)
                                    .flatMap { it.asSequence() }
                                    .firstOrNull { it.id == productId && it.descriptionAr.isNotEmpty() }
                            }
                        }
                        // Always fetch the full details (all media, video); show the listed copy meanwhile.
                        LaunchedEffect(productId) { productViewModel.selectProduct(productId) }
                        val product = productUiState.selectedProduct?.takeIf { it.id == productId } ?: listed
                        if (product == null) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                val error = productUiState.detailError
                                if (error == null) {
                                    CircularProgressIndicator(color = Primary)
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(error, color = TextSecondary, textAlign = TextAlign.Center)
                                        TextButton(onClick = { productViewModel.selectProduct(productId) }) {
                                            Text(AppLanguage.text("إعادة المحاولة", "Retry"), color = Primary)
                                        }
                                    }
                                }
                            }
                        } else {
                            LaunchedEffect(productId) { Analytics.viewItem(product.toAnalyticsItem()) }
                            ProductDetailsScreen(
                                product = product,
                                isArabic = isArabic,
                                isFavorite = productViewModel.isProductFavorite(product.id),
                                onBack = { activeProductId = null },
                                onToggleFavorite = { productViewModel.toggleFavorite(product) },
                                onAddToCart = { addToCart(product) },
                                cartQty = cartSnapshot.qty(product.id),
                                isAddingToCart = cartSnapshot.isAdding(product.id),
                                onChangeQty = { qty -> onChangeQty(product, qty) },
                                onViewCart = { coroutineScope.launch { drawerState.open() } }
                            )
                        }
                    } else {
                        when (currentScreen) {
                            Screen.Auth -> AuthScreen(
                                uiState = authUiState,
                                isArabic = isArabic,
                                onLogin = { id, pw -> authViewModel.login(id, pw) },
                                onRegister = { name, email, phone, pw ->
                                    authViewModel.register(name, email, phone, pw)
                                },
                                onSwitchMode = { authViewModel.switchMode(it) },
                                onContinueAsGuest = {
                                    currentScreen = if (returnToCheckout) Screen.Checkout else Screen.Home
                                    returnToCheckout = false
                                },
                                onGoogleToken = authViewModel::loginWithGoogle,
                                onGoogleError = authViewModel::showError
                            )
                            Screen.Checkout -> CheckoutScreen(
                                uiState = cartUiState,
                                isArabic = isArabic,
                                onBack = {
                                    cartViewModel.resetCheckout()
                                    currentScreen = Screen.Home
                                },
                                onPlaceOrder = cartViewModel::checkout,
                                isLoggedIn = isLoggedIn,
                                initialName = authState.user?.name.orEmpty(),
                                initialPhone = authState.user?.mobile.orEmpty(),
                                initialCode = cartViewModel.savedCode(),
                                onApplyPromo = cartViewModel::applyPromo,
                                onDone = {
                                    cartViewModel.resetCheckout()
                                    currentScreen = Screen.Home
                                },
                                onSignIn = {
                                    returnToCheckout = true
                                    currentScreen = Screen.Auth
                                }
                            )
                            Screen.Home -> HomeScreen(
                                uiState = productUiState,
                                isArabic = isArabic,
                                onProductSelected = { id -> activeProductId = id },
                                onAddToCart = { addToCart(it) },
                                cart = cartSnapshot,
                                onChangeQty = onChangeQty,
                                onShowAll = { openCatalog() },
                                onShowOffers = { openCatalog(saleOnly = true) },
                                onShowCategory = { openCatalog(category = it) },
                                onShowBrand = { openCatalog(brand = it) },
                                onRetry = productViewModel::refresh
                            )
                            Screen.Products -> ProductGridScreen(
                                uiState = productUiState,
                                isArabic = isArabic,
                                onProductSelected = { id -> activeProductId = id },
                                onCategorySelected = { cat -> productViewModel.selectCategory(cat) },
                                onBrandSelected = { brand -> productViewModel.selectBrand(brand) },
                                onSearchChanged = { query -> productViewModel.updateSearchQuery(query) },
                                onToggleSkinMatch = { productViewModel.toggleSkinMatch() },
                                onToggleFavorite = { prod -> productViewModel.toggleFavorite(prod) },
                                onAddToCart = { addToCart(it) },
                                onNavigateToProfile = {
                                    currentScreen = if (isLoggedIn) Screen.BeautyProfile else Screen.Auth
                                },
                                onUpdateFilters = { s, b, c, minP, maxP, disc, rec, skin, conc, hair, hairConc ->
                                    productViewModel.updateFilters(s, b, c, minP, maxP, disc, rec, skin, conc, hair, hairConc)
                                },
                                onClearAllFilters = { productViewModel.clearAllFilters() },
                                onRemoveDiscountFilter = { productViewModel.removeDiscountFilter() },
                                onLoadMore = productViewModel::loadMore,
                                onRetry = productViewModel::refresh,
                                cart = cartSnapshot,
                                onChangeQty = onChangeQty
                            )
                            Screen.Favorites -> FavoritesScreen(
                                uiState = productUiState,
                                isArabic = isArabic,
                                onProductSelected = { id -> activeProductId = id },
                                onRemoveFavorite = { prod -> productViewModel.toggleFavorite(prod) },
                                onAddToCart = { addToCart(it) },
                                cart = cartSnapshot,
                                onChangeQty = onChangeQty
                            )
                            Screen.Cart -> CartDrawerContent(
                                uiState = cartUiState,
                                isArabic = isArabic,
                                onCloseCart = { currentScreen = Screen.Products },
                                onIncrementQty = { id, qty -> cartViewModel.incrementQty(id, qty) },
                                onDecrementQty = { id, qty -> cartViewModel.decrementQty(id, qty) },
                                onRemoveItem = { id -> cartViewModel.removeFromCart(id) },
                                onCheckout = { startCheckout() },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Screen.BeautyProfile -> BeautyProfileScreen(
                                viewModel = beautyProfileViewModel,
                                isArabic = isArabic
                            )
                        }
                    }
                }
            }
        }
        // Drawn last so it floats above screens, dialogs' scrim-less content and the cart drawer.
        TopToastHost(toast, Modifier.align(Alignment.TopCenter))
      }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SafsafahTopBar(
    cartCount: Int,
    isLoggedIn: Boolean,
    privacyUrl: String?,
    onCart: () -> Unit,
    onFavorites: () -> Unit,
    onSignInOrOut: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    TopAppBar(
        title = { Text("SAFSAFAH", fontWeight = FontWeight.Bold, color = Primary, letterSpacing = 1.sp) },
        actions = {
            IconButton(onClick = onFavorites, modifier = Modifier.testTag("favorites_btn")) {
                Icon(Icons.Outlined.FavoriteBorder, AppLanguage.text("المفضلة", "Favorites"), tint = Primary)
            }
            IconButton(onClick = onCart, modifier = Modifier.testTag("cart_badge_container")) {
                BadgedBox(badge = { if (cartCount > 0) Badge(containerColor = Accent) { Text(cartCount.toString()) } }) {
                    Icon(Icons.Default.ShoppingCart, AppLanguage.text("السلة", "Cart"), tint = Primary)
                }
            }
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("menu_btn")) {
                    Icon(Icons.Default.MoreVert, AppLanguage.text("القائمة", "Menu"), tint = Primary)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (isLoggedIn) AppLanguage.text("تسجيل الخروج", "Log out")
                                else AppLanguage.text("تسجيل الدخول", "Sign in")
                            )
                        },
                        onClick = { menuOpen = false; onSignInOrOut() },
                        modifier = Modifier.testTag("login_mode_btn")
                    )
                    DropdownMenuItem(
                        text = { Text(AppLanguage.text("English", "العربية")) },
                        onClick = { menuOpen = false; AppLanguage.isArabic = !AppLanguage.isArabic },
                        modifier = Modifier.testTag("language_toggle_btn")
                    )
                    if (privacyUrl != null) {
                        DropdownMenuItem(
                            text = { Text(AppLanguage.text("سياسة الخصوصية", "Privacy Policy")) },
                            onClick = { menuOpen = false; uriHandler.openUri(privacyUrl) },
                            modifier = Modifier.testTag("privacy_btn")
                        )
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
    )
}

@Composable
private fun SafsafahBottomBar(
    current: Screen,
    isLoggedIn: Boolean,
    cartCount: Int,
    onSelect: (Screen) -> Unit
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 8.dp) {
        @Composable
        fun RowScope.item(screen: Screen, label: Int, tag: String, icon: @Composable () -> Unit) {
            NavigationBarItem(
                selected = current == screen,
                onClick = { onSelect(screen) },
                icon = icon,
                label = { Text(stringResource(label), fontWeight = FontWeight.Bold) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Primary,
                    selectedTextColor = Primary,
                    indicatorColor = PrimaryLight
                ),
                modifier = Modifier.testTag(tag)
            )
        }
        item(Screen.Home, R.string.nav_home, "nav_home_tab") { Icon(Icons.Default.Home, null) }
        item(Screen.Products, R.string.nav_products, "nav_products_tab") { Icon(Icons.Default.List, null) }
        if (isLoggedIn) {
            item(Screen.Cart, R.string.nav_cart, "nav_cart_tab") {
                BadgedBox(badge = { if (cartCount > 0) Badge { Text(cartCount.toString()) } }) {
                    Icon(Icons.Default.ShoppingCart, null)
                }
            }
            item(Screen.BeautyProfile, R.string.nav_my_account, "nav_profile_tab") { Icon(Icons.Default.Person, null) }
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
    onProductSelected: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    onShowAll: () -> Unit,
    onShowOffers: () -> Unit,
    onShowCategory: (String) -> Unit,
    onShowBrand: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    cart: CartSnapshot = CartSnapshot(),
    onChangeQty: (Product, Int) -> Unit = { _, _ -> }
) {
    // A LazyColumn (not Column + verticalScroll): only the sections on screen are composed and
    // laid out, and each product row is a LazyRow, so scrolling no longer measures ~60 cards and
    // their images at once.
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("home_list")
    ) {
        item(key = "announcement", contentType = "announcement") { HomeAnnouncementBar(isArabic) }
        item(key = "search", contentType = "search") { HomeSearchBar(isArabic, onShowAll) }
        item(key = "hero", contentType = "banner") { HomeHeroBanner(isArabic, onShowAll) }

        if (uiState.isHomeLoading) {
            item(key = "loading", contentType = "loading") {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Primary)
                }
            }
        }
        uiState.homeError?.let { message ->
            item(key = "error", contentType = "error") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(message, color = TextSecondary, textAlign = TextAlign.Center)
                    TextButton(onClick = onRetry) {
                        Text(if (isArabic) "إعادة المحاولة" else "Retry", color = Primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        fun section(key: String, title: String, products: List<Product>, onMore: () -> Unit) {
            if (products.isEmpty()) return
            item(key = "${key}_header", contentType = "header") {
                HomeSectionHeader(title, if (isArabic) "المزيد" else "More", onMore)
            }
            item(key = "${key}_row", contentType = "product_row") {
                HomeProductRow(products, isArabic, cart, onProductSelected, onAddToCart, onChangeQty)
            }
        }

        section("offers", if (isArabic) "عروض وتخفيضات" else "Offers & Discounts", uiState.offers, onShowOffers)

        item(key = "trust", contentType = "trust") {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                HomeTrustBadges(isArabic, uiState.offers.maxOfOrNull { it.discountPercentage ?: 0 } ?: 0)
            }
        }

        section("new", if (isArabic) "وصل حديثاً" else "New Arrivals", uiState.newArrivals, onShowAll)

        if (uiState.categories.isNotEmpty()) {
            item(key = "categories_header", contentType = "header") {
                HomeSectionHeader(
                    title = if (isArabic) "تسوق حسب الفئة" else "Shop by Category",
                    actionLabel = if (isArabic) "الكل" else "All",
                    onAction = onShowAll
                )
            }
            item(key = "categories_row", contentType = "category_row") {
                HomeCategoryRow(uiState.categories, isArabic, onShowCategory)
            }
        }

        section("spotlight", if (isArabic) "تسوق Some By Mi" else "Shop Some By Mi", uiState.spotlight) {
            onShowBrand("Some By Mi")
        }

        item(key = "promo", contentType = "banner") {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                HomePromoBanner(isArabic, onShowAll)
            }
        }

        section("sun", if (isArabic) "منتجات الحماية من الشمس" else "Sun Protection", uiState.sunCare) {
            onShowCategory("Sunscreen")
        }

        if (uiState.brands.isNotEmpty()) {
            item(key = "brands_header", contentType = "header") {
                HomeSectionHeader(
                    title = if (isArabic) "تسوق حسب العلامة التجارية" else "Shop by Brand",
                    actionLabel = if (isArabic) "الكل" else "All",
                    onAction = onShowAll
                )
            }
            item(key = "brands_row", contentType = "brand_row") { HomeBrandGrid(uiState.brands, onShowBrand) }
        }

        section("best", if (isArabic) "الأكثر مبيعاً" else "Best Sellers", uiState.bestSellers, onShowAll)

        item(key = "footer", contentType = "footer") {
            Column {
                Spacer(modifier = Modifier.height(24.dp))
                HomeFooter(isArabic)
            }
        }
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
    cart: CartSnapshot,
    onProductSelected: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    onChangeQty: (Product, Int) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // No item keys: home lists come straight from the API and a duplicate id would crash.
        items(products, contentType = { "product" }) { product ->
            HomeProductCard(
                product = product,
                isArabic = isArabic,
                cartQty = cart.qty(product.id),
                isAdding = cart.isAdding(product.id),
                onClick = { onProductSelected(product.id) },
                onAddToCart = { onAddToCart(product) },
                onChangeQty = { qty -> onChangeQty(product, qty) }
            )
        }
    }
}

@Composable
private fun HomeProductCard(
    product: Product,
    isArabic: Boolean,
    cartQty: Int,
    isAdding: Boolean,
    onClick: () -> Unit,
    onAddToCart: () -> Unit,
    onChangeQty: (Int) -> Unit
) {
    val hasDiscount = product.hasDiscount
    val discountText = "\u200E-${product.discountPercentage ?: 0}%"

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
                    // "+" button -> spinner while adding -> "- qty +" stepper once in the cart.
                    CartStepperControl(
                        qty = cartQty,
                        isAdding = isAdding,
                        onChangeQty = onChangeQty,
                        color = Primary,
                        height = 30.dp,
                        testTag = "home_cart_${product.id}"
                    ) {
                        AddToCartIconButton(
                            onClick = onAddToCart,
                            color = Primary,
                            size = 30.dp,
                            icon = Icons.Default.Add
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTrustBadges(isArabic: Boolean, maxDiscount: Int) {
    data class TrustBadge(val line1: String, val line2: String, val color: Color)
    val badges = listOf(
        TrustBadge(if (isArabic) "أصلي" else "Original", "100%", Primary),
        TrustBadge(if (isArabic) "الدفع عند" else "Cash on", if (isArabic) "الاستلام" else "Delivery", Accent),
        if (maxDiscount > 0) {
            TrustBadge(if (isArabic) "خصم حتى" else "Up to", "$maxDiscount%", HomeCoral)
        } else {
            TrustBadge(if (isArabic) "توصيل" else "Delivery", if (isArabic) "لكل مصر" else "All Egypt", HomeCoral)
        }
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
    onCategory: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(categories) { category ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(76.dp)
                    .clickable { onCategory(category.nameEn) }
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
    onBrand: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(brands) { brand ->
            Box(
                modifier = Modifier
                    .size(width = 110.dp, height = 64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, PrimaryLight, RoundedCornerShape(12.dp))
                    .clickable { onBrand(brand.nameEn) },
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
