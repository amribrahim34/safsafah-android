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
import com.example.core.push.PushDestination
import com.example.core.push.PushLinks
import com.example.feature.auth.presentation.AuthScreen
import com.example.feature.auth.presentation.AuthViewModel
import com.example.feature.cart.presentation.CartDrawerContent
import com.example.feature.cart.presentation.CartEvent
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
import com.example.ui.components.CartSnapshot
import com.example.ui.components.TopToastHost
import com.example.ui.components.TopToastType
import com.example.ui.components.rememberTopToastState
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
    val toast = rememberTopToastState()
    // Set when the shopper leaves checkout to sign in (e.g. to use a promo code), to come back after.
    var returnToCheckout by remember { mutableStateOf(false) }

    // Cart results drop in as a toast at the top of the screen.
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
    val onChangeQty: (Product, Int) -> Unit =
        remember(cartViewModel) { { p: Product, qty: Int -> cartViewModel.setQty(p.id, qty) } }

    // Where signing in returns to, and whether the drawer shows the menu or the cart.
    var afterAuth by remember { mutableStateOf<Screen>(Screen.Home) }
    var drawerShowsCart by remember { mutableStateOf(false) }

    // When authentication succeeds, leave the auth screen and return to Home.
    LaunchedEffect(authUiState.justAuthenticated) {
        if (authUiState.justAuthenticated) {
            authViewModel.consumeAuthenticatedEvent()
            currentScreen = if (returnToCheckout && cartUiState.cartItems.isNotEmpty()) Screen.Checkout else afterAuth
            returnToCheckout = false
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

    var focusSearch by remember { mutableStateOf(false) }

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
        returnToCheckout = false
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

    // A tapped push notification: go where its link points.
    val pushDestination by PushLinks.pending.collectAsState()
    LaunchedEffect(pushDestination) {
        val destination = pushDestination ?: return@LaunchedEffect
        PushLinks.consume()
        if (drawerState.isOpen) drawerState.close()
        when (destination) {
            is PushDestination.Product -> productViewModel.openFromLink(destination.selector) { id ->
                activeProductId = id
            }
            PushDestination.Products -> openCatalog()
            PushDestination.Cart -> navigate(Screen.Cart)
            PushDestination.Quiz -> navigate(Screen.Quiz)
            PushDestination.Account -> navigate(Screen.Account)
            PushDestination.Favorites -> navigate(Screen.Favorites)
            PushDestination.Home -> navigate(Screen.Home)
            is PushDestination.External -> runCatching {
                context.startActivity(
                    android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(destination.url))
                )
            }
        }
    }

    val cartCount = cartUiState.cartItems.sumOf { it.qty }
    val favoriteIds = productUiState.favorites.map { it.id }.toSet()
    val actions = CardActions(
        onOpen = { activeProductId = it.id },
        onToggleFavorite = productViewModel::toggleFavorite,
        onAddToCart = { addToCart(it) },
        // Guests can order straight from the card, as on the website.
        onOrderNow = if (isLoggedIn) null else { product ->
            addToCart(product)
            if (product.inStock) startCheckout()
        },
        cart = cartSnapshot,
        onChangeQty = onChangeQty
    )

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
                            onSearch = {
                                activeProductId = null
                                focusSearch = true
                                currentScreen = Screen.Products
                            },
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
                            sequenceOf(products, newArrivals, bestSellers, offers, spotlight, sunCare, makeup, favorites)
                                .flatMap { it.asSequence() }
                                .firstOrNull { it.id == productId && it.descriptionAr.isNotEmpty() }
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
                                isFavorite = product.id in favoriteIds,
                                onBack = { activeProductId = null },
                                onToggleFavorite = { productViewModel.toggleFavorite(product) },
                                onAddToCart = { addToCart(product) },
                                cartQty = cartSnapshot.qty(product.id),
                                isAddingToCart = cartSnapshot.isAdding(product.id),
                                onChangeQty = { qty -> onChangeQty(product, qty) },
                                onViewCart = { openDrawer(cart = true) }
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
                                onRemovePromo = cartViewModel::removePromo,
                                onUsePointsChange = cartViewModel::setUsePoints,
                                onSignIn = {
                                    returnToCheckout = true
                                    currentScreen = Screen.Auth
                                },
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
                                onRetry = productViewModel::refresh,
                                focusSearch = focusSearch,
                                onSearchFocused = { focusSearch = false }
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
        // Drawn last so it floats above the screens and the cart drawer.
        TopToastHost(toast, Modifier.align(Alignment.TopCenter))
      }
    }
}
