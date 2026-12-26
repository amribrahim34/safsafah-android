package com.example.ui

import com.example.core.push.AskForNotificationsAfterOrder
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.SafsafahApplication
import com.example.feature.product.data.remote.stockAlertDto
import com.example.core.AnalyticsTracker
import com.example.core.AppLanguage
import com.example.core.Site
import com.example.core.push.PushDestination
import com.example.core.push.PushLinks
import com.example.feature.auth.presentation.AuthReason
import com.example.feature.auth.presentation.AuthSheet
import com.example.feature.auth.presentation.AuthViewModel
import com.example.feature.cart.presentation.CartDrawerContent
import com.example.feature.cart.presentation.CartEvent
import com.example.feature.cart.presentation.CartViewModel
import com.example.feature.cart.presentation.CheckoutScreen
import com.example.feature.collaborator.CollaboratorScreen
import com.example.feature.collaborator.CollaboratorViewModel
import com.example.feature.giftwheel.GiftWheelDialog
import com.example.feature.giftwheel.GiftWheelViewModel
import com.example.feature.giftbox.GiftBoxDetailScreen
import com.example.feature.giftbox.GiftBoxViewModel
import com.example.feature.giftbox.GiftBoxesScreen
import com.example.feature.product.presentation.FilterSection
import com.example.feature.product.presentation.SimilarProducts
import com.example.feature.product.domain.model.CatalogFilters
import com.example.feature.product.domain.model.Product
import com.example.feature.product.presentation.CatalogScreen
import com.example.feature.product.presentation.FavoritesScreen
import com.example.feature.product.presentation.ProductDetailsScreen
import com.example.feature.product.presentation.ProductViewModel
import com.example.feature.quiz.QuizScreen
import com.example.feature.quiz.QuizViewModel
import com.example.feature.routine.presentation.RoutineDetailScreen
import com.example.feature.routine.presentation.RoutineViewModel
import com.example.feature.routine.presentation.RoutinesScreen
import com.example.ui.components.CardActions
import com.example.ui.components.CartSnapshot
import com.example.ui.components.ShareSheet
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
    object Routines : Screen()
    object Cart : Screen()
    object Checkout : Screen()
    object GiftBoxes : Screen()
    object Orders : Screen()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    startScreen: Screen = Screen.Home,
    productViewModel: ProductViewModel = viewModel(factory = ProductViewModel.Factory),
    cartViewModel: CartViewModel = viewModel(factory = CartViewModel.Factory),
    quizViewModel: QuizViewModel = viewModel(factory = QuizViewModel.Factory),
    collaboratorViewModel: CollaboratorViewModel = viewModel(factory = CollaboratorViewModel.Factory),
    authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory),
    giftWheelViewModel: GiftWheelViewModel = viewModel(factory = GiftWheelViewModel.Factory),
    routineViewModel: RoutineViewModel = viewModel(factory = RoutineViewModel.Factory),
    giftBoxViewModel: GiftBoxViewModel = viewModel(factory = GiftBoxViewModel.Factory)
) {
    val context = LocalContext.current
    val isArabic = AppLanguage.isArabic

    val productUiState by productViewModel.uiState.collectAsState()
    val cartUiState by cartViewModel.uiState.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val authUiState by authViewModel.uiState.collectAsState()
    val wheelState by giftWheelViewModel.uiState.collectAsState()
    val routineList by routineViewModel.list.collectAsState()
    val routineDetail by routineViewModel.detail.collectAsState()
    val giftState by giftBoxViewModel.state.collectAsState()
    val isLoggedIn = authState.isLoggedIn

    var currentScreen by remember { mutableStateOf(startScreen) }
    var activeProductId by remember { mutableStateOf<String?>(null) }
    // A routine's page opens over the screen it was opened from; back returns there.
    var activeRoutineSlug by remember { mutableStateOf<String?>(null) }
    // A gift box opens the same way; the key is set while a box already in the cart is being changed.
    var activeBoxSlug by remember { mutableStateOf<String?>(null) }
    var editingGiftKey by remember { mutableStateOf<String?>(null) }
    var catalogSection by remember { mutableStateOf<FilterSection?>(null) }
    // Signing in is a sheet over whatever the shopper is doing; the reason says why it opened.
    var authReason by remember { mutableStateOf<AuthReason?>(null) }
    // The share sheet (a product's or routine's page) opens over any screen.
    var shareTarget by remember { mutableStateOf<ShareTarget?>(null) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val toast = rememberTopToastState()

    // Cart results drop in as a toast at the top of the screen.
    LaunchedEffect(cartViewModel) {
        cartViewModel.events.collect { event ->
            when (event) {
                is CartEvent.Added -> toast.show(
                    AppLanguage.text("تمت إضافة ${event.nameAr} إلى السلة", "${event.nameEn.ifBlank { "Item" }} added to cart"),
                    TopToastType.Success
                )
                is CartEvent.RoutineAdded -> toast.show(routineAddedMessage(event), TopToastType.Success, durationMs = 2_800)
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

    // The header slides away while scrolling; each new screen starts with it showing.
    val topBarScroll = TopAppBarDefaults.enterAlwaysScrollBehavior()
    LaunchedEffect(currentScreen, activeProductId) { topBarScroll.state.heightOffset = 0f }

    // When authentication succeeds the sheet closes and the shopper is right where they were.
    LaunchedEffect(authUiState.justAuthenticated) {
        if (authUiState.justAuthenticated) {
            authViewModel.consumeAuthenticatedEvent()
            val savedQuiz = authReason == AuthReason.SaveQuiz
            authReason = null
            toast.show(
                if (savedQuiz) AppLanguage.text("تم تسجيل الدخول، وجارٍ حفظ ملف بشرتك", "Signed in, saving your skin profile")
                else AppLanguage.text("تم تسجيل الدخول", "Signed in"),
                TopToastType.Success
            )
        }
    }
    // Product and routine pages open over the current screen, so they count as screens too.
    val screenName = when {
        activeProductId != null -> "Product"
        activeBoxSlug != null -> "GiftBox"
        activeRoutineSlug != null -> "Routine"
        else -> currentScreen.javaClass.simpleName
    }
    val screenKey = activeProductId ?: activeBoxSlug ?: activeRoutineSlug.orEmpty()
    LaunchedEffect(screenName, screenKey) { AnalyticsTracker.screen(screenName, screenKey) }
    val cartOpen = drawerState.targetValue == DrawerValue.Open || screenName == "Cart"
    LaunchedEffect(cartOpen) { if (cartOpen) cartViewModel.viewCart() }

    BackHandler(
        enabled = drawerState.isOpen || activeProductId != null || activeBoxSlug != null || activeRoutineSlug != null ||
            currentScreen != Screen.Home
    ) {
        when {
            drawerState.isOpen -> coroutineScope.launch { drawerState.close() }
            activeProductId != null -> activeProductId = null
            activeBoxSlug != null -> activeBoxSlug = null
            activeRoutineSlug != null -> activeRoutineSlug = null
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
            brandEn = product.brandEn,
            sku = product.sku
        )
        // Feedback comes from CartEvent (top toast) and the button switching to its "in cart" state.
    }

    var focusSearch by remember { mutableStateOf(false) }

    fun startCheckout() {
        cartViewModel.beginCheckout()
        // An open product page covers every screen, so close it first.
        activeProductId = null
        activeBoxSlug = null
        currentScreen = Screen.Checkout
    }

    fun openCatalog(filters: CatalogFilters = CatalogFilters()) {
        productViewModel.showOnly(filters)
        currentScreen = Screen.Products
    }

    fun navigate(screen: Screen) {
        activeProductId = null
        activeRoutineSlug = null
        activeBoxSlug = null
        currentScreen = screen
    }

    fun openBox(slug: String, editKey: String? = null) {
        activeProductId = null
        editingGiftKey = editKey
        activeBoxSlug = slug
    }

    /** Asks the shopper to sign in, in a sheet over the current screen, saying why. */
    fun requestSignIn(reason: AuthReason) {
        authViewModel.clearError()
        authReason = reason
    }

    fun openRoutine(slug: String) {
        if (slug.isBlank()) return
        activeProductId = null
        activeRoutineSlug = slug
    }

    fun signOut() {
        authViewModel.logout()
        collaboratorViewModel.reset()
        quizViewModel.reset()
        currentScreen = Screen.Home
    }

    fun openCartDrawer() {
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
            PushDestination.Routines -> navigate(Screen.Routines)
            is PushDestination.Routine -> {
                navigate(Screen.Routines)
                openRoutine(destination.slug)
            }
            PushDestination.GiftBoxes -> navigate(Screen.GiftBoxes)
            is PushDestination.GiftBox -> {
                navigate(Screen.GiftBoxes)
                openBox(destination.slug)
            }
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

    val cartCount = cartUiState.cartItems.sumOf { it.qty } + cartUiState.gifts.size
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

    AskForNotificationsAfterOrder(cartUiState.checkoutSuccess)

    Localized {
      Box(Modifier.fillMaxSize()) {
        val showChrome = activeProductId == null && activeBoxSlug == null && currentScreen != Screen.Checkout
        // A routine's page has its own back row, but keeps the bottom bar.
        val showTopBar = showChrome && activeRoutineSlug == null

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
                        },
                        onEditGift = { line ->
                            openBox(line.box.slug, line.key)
                            coroutineScope.launch { drawerState.close() }
                        },
                        onRemoveGift = cartViewModel::removeGift
                    )
                }
            }
        ) {
            Scaffold(
                topBar = {
                    if (showTopBar) {
                        val home = { navigate(Screen.Home) }
                        val account = { navigate(Screen.Account) }
                        when (currentScreen) {
                            Screen.Home -> SafsafahTopBar(
                                onHome = home,
                                onSearch = {
                                    focusSearch = true
                                    currentScreen = Screen.Products
                                },
                                onFavorites = { navigate(Screen.Favorites) },
                                favoriteCount = favoriteIds.size,
                                scrollBehavior = topBarScroll
                            )
                            // The catalog, routines and the cart head their own pages.
                            Screen.Products, Screen.Routines, Screen.Cart, Screen.Checkout -> {}
                            Screen.Account -> SafsafahTitleBar(AppLanguage.text("حسابي", "Account"))
                            Screen.Favorites -> SafsafahTitleBar(AppLanguage.text("المفضلة", "Favorites"), home)
                            Screen.Quiz -> SafsafahTitleBar(AppLanguage.text("اختبار البشرة", "Skin quiz"), home)
                            Screen.GiftBoxes -> SafsafahTitleBar(AppLanguage.text("بوكسات الهدايا", "Gift boxes"), home)
                            Screen.Orders -> SafsafahTitleBar(AppLanguage.text("طلباتي", "My orders"), account)
                            Screen.Collaborate -> SafsafahTitleBar(AppLanguage.text("برنامج التعاون", "Collaborate"), account)
                        }
                    }
                },
                bottomBar = {
                    if (showChrome) {
                        SafsafahBottomBar(current = currentScreen, cartCount = cartCount, onSelect = ::navigate)
                    }
                },
                floatingActionButton = {
                    // Pages with their own bar along the bottom lift the button clear of it.
                    val showWheel = showChrome && wheelState.isAvailable &&
                        (currentScreen == Screen.Home || currentScreen == Screen.Products)
                    if (showWheel) {
                        val ownBottomBar = activeProductId != null || activeRoutineSlug != null || currentScreen == Screen.Cart
                        Column(
                            Modifier.padding(bottom = if (ownBottomBar) 80.dp else 0.dp),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SmallFloatingActionButton(
                                onClick = giftWheelViewModel::open,
                                containerColor = PrimaryDark,
                                modifier = Modifier.testTag("gift_wheel_button")
                            ) {
                                Text("🎁", fontSize = 24.sp)
                            }
                        }
                    }
                },
                // Only while that header is on screen: hidden, it would still swallow the first swipe.
                modifier = if (showTopBar && currentScreen == Screen.Home) {
                    modifier.nestedScroll(topBarScroll.nestedScrollConnection)
                } else modifier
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
                            (sequenceOf(products, newArrivals, bestSellers, favorites) + homeSections.asSequence().map { it.products })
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
                            LaunchedEffect(productId) { AnalyticsTracker.viewItem(product.toAnalyticsItem()) }
                            // Keyed, so a similar product opens at the top of its page.
                            key(productId) { ProductDetailsScreen(
                                product = product,
                                isArabic = isArabic,
                                isFavorite = product.id in favoriteIds,
                                onBack = { activeProductId = null },
                                onToggleFavorite = { productViewModel.toggleFavorite(product) },
                                onAddToCart = { addToCart(product) },
                                onOrderNow = {
                                    // Already in the cart: go to checkout without adding a second one.
                                    if (cartSnapshot.qty(product.id) == 0 && !cartSnapshot.isAdding(product.id)) addToCart(product)
                                    startCheckout()
                                },
                                cartQty = cartSnapshot.qty(product.id),
                                isAddingToCart = cartSnapshot.isAdding(product.id),
                                onChangeQty = { qty -> onChangeQty(product, qty) },
                                onViewCart = { openCartDrawer() },
                                signedIn = isLoggedIn,
                                onNotifyMe = { email, mobile ->
                                    val container = (context.applicationContext as SafsafahApplication).container
                                    try {
                                        container.stockAlertApi.request(
                                            product.id,
                                            stockAlertDto(email, mobile, container.pushRegistrar.currentToken)
                                        ).code()
                                    } catch (e: java.io.IOException) {
                                        null
                                    }
                                },
                                onShare = {
                                    shareTarget = ShareTarget(
                                        product.name(isArabic),
                                        Site.productUrl(product.slug(isArabic))
                                    )
                                },
                                footer = {
                                    SimilarProducts(
                                        productId = product.id,
                                        load = { id ->
                                            val container = (context.applicationContext as SafsafahApplication).container
                                            container.productRepository.getSimilarProducts(id).getOrDefault(emptyList())
                                        },
                                        favoriteIds = favoriteIds,
                                        actions = actions
                                    )
                                }
                            ) }
                        }
                    } else if (activeBoxSlug != null) {
                        val slug = activeBoxSlug.orEmpty()
                        val editing = cartUiState.gifts.firstOrNull { it.key == editingGiftKey }
                        val box = giftState.boxes.firstOrNull { it.slug == slug } ?: editing?.box
                        LaunchedEffect(box?.id) { box?.let { AnalyticsTracker.viewItems(it.analyticsItems()) } }
                        GiftBoxDetailScreen(
                            box = box,
                            meta = giftState.meta,
                            isLoading = giftState.isLoading,
                            editing = editing,
                            onBack = { activeBoxSlug = null },
                            onSave = { saved, card ->
                                if (editing != null) cartViewModel.updateGift(editing.key, card)
                                else cartViewModel.addGift(saved, card)
                                activeBoxSlug = null
                                openCartDrawer()
                            },
                            onShare = { shareTarget = ShareTarget(it.name(isArabic), Site.boxUrl(it.slug)) },
                            onOpenProduct = { activeProductId = it }
                        )
                    } else if (activeRoutineSlug != null) {
                        val slug = activeRoutineSlug.orEmpty()
                        LaunchedEffect(slug) { routineViewModel.openDetail(slug) }
                        RoutineDetailScreen(
                            state = routineDetail,
                            actions = actions,
                            onBack = { activeRoutineSlug = null },
                            onRetry = { routineViewModel.openDetail(slug) },
                            onAddAll = { products, soldOut ->
                                cartViewModel.addProducts(products, soldOut)
                            },
                            onViewCart = { openCartDrawer() },
                            onShare = { title -> shareTarget = ShareTarget(title, Site.routineUrl(slug)) }
                        )
                    } else {
                        when (currentScreen) {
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
                                prepayDetails = giftState.meta.prepayDetails,
                                onSignIn = { requestSignIn(AuthReason.Promo) },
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
                                onOpenRoutines = { navigate(Screen.Routines) },
                                onRetry = {
                                    productViewModel.refresh()
                                    giftBoxViewModel.load()
                                },
                                gifts = giftState,
                                onOpenGifts = { navigate(Screen.GiftBoxes) },
                                onChooseConcern = {
                                    openCatalog()
                                    catalogSection = FilterSection.Concern
                                }
                            )
                            Screen.GiftBoxes -> GiftBoxesScreen(
                                state = giftState,
                                onOpen = { openBox(it.slug) },
                                onRetry = giftBoxViewModel::load
                            )
                            Screen.Orders -> OrdersScreen(
                                load = {
                                    (context.applicationContext as SafsafahApplication).container.getOrdersUseCase()
                                },
                                onShop = { openCatalog() }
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
                                onSearchFocused = { focusSearch = false },
                                openSection = catalogSection,
                                onSectionOpened = { catalogSection = null }
                            )
                            Screen.Favorites -> FavoritesScreen(uiState = productUiState, actions = actions)
                            Screen.Quiz -> QuizScreen(
                                viewModel = quizViewModel,
                                isLoggedIn = isLoggedIn,
                                favoriteIds = favoriteIds,
                                actions = actions,
                                onSeeAll = ::openCatalog,
                                onSignIn = { requestSignIn(AuthReason.SaveQuiz) },
                                onOpenRoutine = { openRoutine(it.slug(isArabic)) },
                                onSeeRoutines = { navigate(Screen.Routines) }
                            )
                            Screen.Routines -> {
                                LaunchedEffect(Unit) { routineViewModel.loadList() }
                                RoutinesScreen(
                                    state = routineList,
                                    onSelectTarget = routineViewModel::selectTarget,
                                    onOpen = { openRoutine(it.slug(isArabic)) },
                                    onRetry = { routineViewModel.loadList(force = true) }
                                )
                            }
                            Screen.Collaborate -> CollaboratorScreen(
                                viewModel = collaboratorViewModel,
                                isLoggedIn = isLoggedIn,
                                onSignIn = { requestSignIn(AuthReason.Collaborate) }
                            )
                            Screen.Account -> AccountScreen(
                                isLoggedIn = isLoggedIn,
                                name = authState.user?.name.orEmpty(),
                                email = authState.user?.email.orEmpty(),
                                points = cartUiState.points,
                                onLoadPoints = cartViewModel::loadPoints,
                                onNavigate = ::navigate,
                                onSignIn = { requestSignIn(AuthReason.General) },
                                onSignOut = ::signOut,
                                onDeleteAccount = {
                                    authViewModel.deleteAccount { error ->
                                        if (error != null) toast.show(error, TopToastType.Error)
                                        else {
                                            signOut()
                                            toast.show(AppLanguage.text("تم حذف حسابك", "Your account was deleted"), TopToastType.Success)
                                        }
                                    }
                                }
                            )
                            Screen.Cart -> CartDrawerContent(
                                uiState = cartUiState,
                                isArabic = isArabic,
                                onCloseCart = { currentScreen = Screen.Products },
                                onIncrementQty = { id, qty -> cartViewModel.incrementQty(id, qty) },
                                onDecrementQty = { id, qty -> cartViewModel.decrementQty(id, qty) },
                                onRemoveItem = { id -> cartViewModel.removeFromCart(id) },
                                onCheckout = { startCheckout() },
                                modifier = Modifier.fillMaxWidth(),
                                onEditGift = { openBox(it.box.slug, it.key) },
                                onRemoveGift = cartViewModel::removeGift
                            )
                        }
                    }
                }
            }
        }
        // Drawn last so it floats above the screens and the cart drawer.
        TopToastHost(toast, Modifier.align(Alignment.TopCenter))

        shareTarget?.let { target ->
            ShareSheet(
                title = target.title,
                url = target.url,
                onDismiss = { shareTarget = null },
                onCopied = { toast.show(AppLanguage.text("تم نسخ الرابط", "Link copied"), TopToastType.Success) }
            )
        }

        authReason?.let { reason ->
            AuthSheet(
                reason = reason,
                uiState = authUiState,
                onLogin = authViewModel::login,
                onRegister = authViewModel::register,
                onSwitchMode = authViewModel::switchMode,
                onGoogleToken = authViewModel::loginWithGoogle,
                onGoogleError = authViewModel::showError,
                onDismiss = {
                    authViewModel.clearError()
                    authReason = null
                }
            )
        }
      }
    }
}

/** What the share sheet shares: a name and the page's address on the website. */
private data class ShareTarget(val title: String, val url: String)

/** "Routine added", with what was already there or left out. */
private fun routineAddedMessage(event: CartEvent.RoutineAdded): String {
    val extra = buildList {
        if (event.alreadyThere > 0) add(AppLanguage.text("${event.alreadyThere} كانت في السلة", "${event.alreadyThere} already in your cart"))
        if (event.soldOut > 0) add(AppLanguage.text("${event.soldOut} غير متوفرة", "${event.soldOut} out of stock"))
    }.joinToString(AppLanguage.text("، ", ", "))
    val head = when {
        event.added > 0 -> AppLanguage.text("تمت إضافة ${event.added} منتجات من الروتين إلى السلة", "${event.added} routine ${if (event.added == 1) "product" else "products"} added to your cart")
        else -> AppLanguage.text("منتجات الروتين في سلتك بالفعل", "The routine's products are already in your cart")
    }
    return if (extra.isEmpty() || event.added == 0) head else "$head ($extra)"
}
