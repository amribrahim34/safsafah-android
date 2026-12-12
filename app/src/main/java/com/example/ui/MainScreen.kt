package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.Analytics
import com.example.core.AppLanguage
import com.example.feature.auth.presentation.AuthScreen
import com.example.feature.auth.presentation.AuthViewModel
import com.example.feature.cart.presentation.CartDrawerContent
import com.example.feature.cart.presentation.CartViewModel
import com.example.feature.cart.presentation.CheckoutScreen
import com.example.feature.collaborator.CollaboratorScreen
import com.example.feature.collaborator.CollaboratorViewModel
import com.example.feature.giftwheel.GiftWheelDialog
import com.example.feature.giftwheel.GiftWheelViewModel
import com.example.feature.product.domain.model.CatalogFilters
import com.example.feature.product.domain.model.Product
import com.example.feature.product.presentation.CatalogScreen
import com.example.feature.product.presentation.FavoritesScreen
import com.example.feature.product.presentation.ProductDetailsScreen
import com.example.feature.product.presentation.ProductViewModel
import com.example.feature.quiz.QuizScreen
import com.example.feature.quiz.QuizViewModel
import com.example.ui.components.CardActions
import com.example.ui.home.HomeScreen
import com.example.ui.theme.Primary
import com.example.ui.theme.PrimaryDark
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

sealed class Screen {
    object Home : Screen()
    object Products : Screen()
    object Favorites : Screen()
    object Quiz : Screen()
    object Account : Screen()
    object Collaborate : Screen()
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
    quizViewModel: QuizViewModel = viewModel(factory = QuizViewModel.Factory),
    collaboratorViewModel: CollaboratorViewModel = viewModel(factory = CollaboratorViewModel.Factory),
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
    val snackbar = remember { SnackbarHostState() }

    // Where signing in returns to, and whether the drawer shows the menu or the cart.
    var afterAuth by remember { mutableStateOf<Screen>(Screen.Home) }
    var drawerShowsCart by remember { mutableStateOf(false) }

    // When authentication succeeds, leave the auth screen and return to Home.
    LaunchedEffect(authUiState.justAuthenticated) {
        if (authUiState.justAuthenticated) {
            authViewModel.consumeAuthenticatedEvent()
            currentScreen = afterAuth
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

    fun addToCart(product: Product, openCart: Boolean) {
        if (!product.inStock) {
            coroutineScope.launch {
                snackbar.showSnackbar(AppLanguage.text("المنتج غير متوفر حالياً", "This product is out of stock"))
            }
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
        coroutineScope.launch {
            if (openCart) {
                drawerShowsCart = true
                drawerState.open()
            } else {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(AppLanguage.text("تمت الإضافة إلى السلة", "Added to cart"))
            }
        }
    }

    fun startCheckout() {
        cartViewModel.beginCheckout()
        // An open product page covers every screen, so close it first.
        activeProductId = null
        currentScreen = Screen.Checkout
    }

    fun openCatalog(filters: CatalogFilters = CatalogFilters()) {
        productViewModel.showOnly(filters)
        currentScreen = Screen.Products
    }

    fun navigate(screen: Screen) {
        activeProductId = null
        if (screen == Screen.Auth) afterAuth = currentScreen.takeIf { it != Screen.Auth } ?: Screen.Home
        currentScreen = screen
    }

    fun signOut() {
        authViewModel.logout()
        collaboratorViewModel.reset()
        currentScreen = Screen.Home
    }

    fun openDrawer(cart: Boolean) {
        drawerShowsCart = cart
        coroutineScope.launch { drawerState.open() }
    }

    val cartCount = cartUiState.cartItems.sumOf { it.qty }
    val favoriteIds = productUiState.favorites.map { it.id }.toSet()
    val actions = CardActions(
        onOpen = { activeProductId = it.id },
        onToggleFavorite = productViewModel::toggleFavorite,
        onAddToCart = { addToCart(it, openCart = false) },
        // Guests can order straight from the card, as on the website.
        onOrderNow = if (isLoggedIn) null else { product ->
            addToCart(product, openCart = false)
            if (product.inStock) startCheckout()
        }
    )

    Localized {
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
                    if (drawerShowsCart) {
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
                    } else {
                        MenuContent(
                            current = currentScreen,
                            isLoggedIn = isLoggedIn,
                            onNavigate = {
                                if (it == Screen.Products) openCatalog() else navigate(it)
                                coroutineScope.launch { drawerState.close() }
                            },
                            onSignOut = {
                                signOut()
                                coroutineScope.launch { drawerState.close() }
                            },
                            onClose = { coroutineScope.launch { drawerState.close() } }
                        )
                    }
                }
            }
        ) {
            Scaffold(
                topBar = {
                    if (showChrome) {
                        SafsafahTopBar(
                            cartCount = cartCount,
                            onMenu = { openDrawer(cart = false) },
                            onHome = { currentScreen = Screen.Home },
                            onSearch = { currentScreen = Screen.Products },
                            onCart = { openDrawer(cart = true) }
                        )
                    }
                },
                bottomBar = {
                    if (showChrome) {
                        SafsafahBottomBar(current = currentScreen, cartCount = cartCount, onSelect = ::navigate)
                    }
                },
                floatingActionButton = {
                    if (showChrome && wheelState.isAvailable &&
                        (currentScreen == Screen.Home || currentScreen == Screen.Products)
                    ) {
                        SmallFloatingActionButton(
                            onClick = giftWheelViewModel::open,
                            containerColor = PrimaryDark,
                            modifier = Modifier.testTag("gift_wheel_button")
                        ) {
                            Text("🎁", fontSize = 24.sp)
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbar) },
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
                        val listed = with(productUiState) {
                            (products + newArrivals + bestSellers + offers + spotlight + sunCare + makeup + favorites)
                                .firstOrNull { it.id == productId && it.descriptionAr.isNotEmpty() }
                        }
                        val product = listed ?: productUiState.selectedProduct?.takeIf { it.id == productId }
                        if (product == null) {
                            LaunchedEffect(productId) { productViewModel.selectProduct(productId) }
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
                                isFavorite = product.id in favoriteIds,
                                onBack = { activeProductId = null },
                                onToggleFavorite = { productViewModel.toggleFavorite(product) },
                                onAddToCart = { addToCart(product, openCart = true) }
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
                                onContinueAsGuest = { currentScreen = Screen.Home },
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
                                onUsePointsChange = cartViewModel::setUsePoints,
                                onDone = {
                                    cartViewModel.resetCheckout()
                                    currentScreen = Screen.Home
                                }
                            )
                            Screen.Home -> HomeScreen(
                                uiState = productUiState,
                                actions = actions,
                                onShowCatalog = ::openCatalog,
                                onOpenQuiz = { navigate(Screen.Quiz) },
                                onRetry = productViewModel::refresh,
                                onOpenCollaborate = { navigate(Screen.Collaborate) }
                            )
                            Screen.Products -> CatalogScreen(
                                uiState = productUiState,
                                isLoggedIn = isLoggedIn,
                                actions = actions,
                                onSearchChanged = productViewModel::updateSearchQuery,
                                onFiltersChanged = productViewModel::updateFilters,
                                onOpenQuiz = { navigate(Screen.Quiz) },
                                onLoadMore = productViewModel::loadMore,
                                onRetry = productViewModel::refresh
                            )
                            Screen.Favorites -> FavoritesScreen(uiState = productUiState, actions = actions)
                            Screen.Quiz -> QuizScreen(
                                viewModel = quizViewModel,
                                isLoggedIn = isLoggedIn,
                                favoriteIds = favoriteIds,
                                actions = actions,
                                onSeeAll = ::openCatalog,
                                onSignIn = { navigate(Screen.Auth) }
                            )
                            Screen.Collaborate -> CollaboratorScreen(
                                viewModel = collaboratorViewModel,
                                isLoggedIn = isLoggedIn,
                                onSignIn = { navigate(Screen.Auth) }
                            )
                            Screen.Account -> AccountScreen(
                                isLoggedIn = isLoggedIn,
                                name = authState.user?.name.orEmpty(),
                                email = authState.user?.email.orEmpty(),
                                points = cartUiState.points,
                                onLoadPoints = cartViewModel::loadPoints,
                                onNavigate = ::navigate,
                                onSignOut = ::signOut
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
                        }
                    }
                }
            }
        }
    }
}
