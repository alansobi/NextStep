package com.example

import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.backup.LocalBackupStorage
import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.AppPreferencesStore
import com.example.data.local.NextStepDatabase
import com.example.data.local.RecycleItemType
import com.example.data.repository.NextStepRepository
import com.example.ui.academics.AcademicsScreen
import com.example.ui.academics.AcademicsSegment
import com.example.ui.academics.AcademicsViewModel
import com.example.ui.ai.AiScreen
import com.example.ui.ai.AiViewModel
import com.example.ui.components.FrostedBottomDock
import com.example.ui.components.FrostedNavigationRail
import com.example.ui.fitness.FitnessScreen
import com.example.ui.fitness.FitnessSubTab
import com.example.ui.fitness.FitnessViewModel
import com.example.ui.navigation.AcademicsRoute
import com.example.ui.navigation.AiRoute
import com.example.ui.navigation.FitnessRoute
import com.example.ui.navigation.NextStepTab
import com.example.ui.navigation.PrivacyPolicyRoute
import com.example.ui.navigation.RecycleBinRoute
import com.example.ui.navigation.TodayRoute
import com.example.ui.navigation.VaultGoalsRoute
import com.example.ui.navigation.WishlistRoute
import com.example.ui.privacy.PrivacyPolicyGateScreen
import com.example.ui.privacy.PrivacyPolicyScreen
import com.example.ui.recycle.RecycleBinScreen
import com.example.ui.recycle.RecycleBinViewModel
import com.example.ui.theme.NextStepTheme
import com.example.ui.theme.ObsidianBackground
import com.example.ui.today.HomeDashboardDrawerSheet
import com.example.ui.today.TodayScreen
import com.example.ui.today.TodayViewModel
import com.example.ui.vault.VaultGoalsScreen
import com.example.ui.vault.VaultGoalsViewModel
import com.example.ui.wishlist.WishlistScreen
import com.example.ui.wishlist.WishlistViewModel
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : ComponentActivity() {
    private val repository: NextStepRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        val database = NextStepDatabase.getInstance(applicationContext)
        val preferencesStore = AppPreferencesStore(applicationContext)
        NextStepRepository(
            dao = database.nextStepDao(),
            preferencesStore = preferencesStore,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            NextStepTheme {
                NextStepApp(repositoryProvider = { repository })
            }
        }

        val shouldHoldSplash = savedInstanceState == null && !hasCompletedColdSplash
        if (shouldHoldSplash) {
            val canDrawFirstFrame = AtomicBoolean(false)
            val contentView = findViewById<View>(android.R.id.content)
            contentView.viewTreeObserver.addOnPreDrawListener(
                object : ViewTreeObserver.OnPreDrawListener {
                    override fun onPreDraw(): Boolean {
                        return if (canDrawFirstFrame.get()) {
                            contentView.viewTreeObserver.removeOnPreDrawListener(this)
                            true
                        } else {
                            false
                        }
                    }
                },
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                splashScreen.setOnExitAnimationListener { splashScreenView ->
                    splashScreenView.animate()
                        .alpha(0f)
                        .setDuration(260L)
                        .setInterpolator(AccelerateDecelerateInterpolator())
                        .withEndAction { splashScreenView.remove() }
                        .start()
                }
            }

            lifecycleScope.launch {
                val preloadJob = launch(Dispatchers.IO) {
                    repository.ensureSeededDefaults()
                }
                delay(SYSTEM_SPLASH_HOLD_MS)
                preloadJob.join()
                hasCompletedColdSplash = true
                canDrawFirstFrame.set(true)
                contentView.invalidate()
                contentView.requestLayout()
            }
        }
    }

    companion object {
        private const val SYSTEM_SPLASH_HOLD_MS = 2_500L

        @Volatile
        private var hasCompletedColdSplash = false
    }
}

@Composable
fun NextStepApp(
    repositoryProvider: () -> NextStepRepository,
) {
    val rootStoreOwner = checkNotNull(LocalViewModelStoreOwner.current)
    var loadedRepository by remember { mutableStateOf<NextStepRepository?>(null) }
    var initialPrefs by remember { mutableStateOf<AppPreferencesSnapshot?>(null) }
    var isShellMounted by rememberSaveable { mutableStateOf(false) }
    var wasDataJustErased by rememberSaveable { mutableStateOf(false) }

    var pendingFitnessSubTab by remember { mutableStateOf<FitnessSubTab?>(null) }
    var pendingAcademicsSegment by remember { mutableStateOf<AcademicsSegment?>(null) }
    val appScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val (resolvedRepo, resolvedPrefs) = withContext(Dispatchers.IO) {
            val repo = repositoryProvider()
            repo.ensureSeededDefaults()
            val prefs = repo.preferences.first()
            repo to prefs
        }
        loadedRepository = resolvedRepo
        initialPrefs = resolvedPrefs
        isShellMounted = true
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
    ) {
        val useNavigationRail = maxWidth >= 600.dp
        val activeRepository = loadedRepository
        val resolvedInitialPrefs = initialPrefs

        if (isShellMounted && activeRepository != null && resolvedInitialPrefs != null) {
            val prefsSnapshot by activeRepository.preferences.collectAsStateWithLifecycle(
                initialValue = resolvedInitialPrefs,
            )

            if (!prefsSnapshot.hasAcceptedPrivacyPolicy) {
                PrivacyPolicyGateScreen(
                    wasDataJustErased = wasDataJustErased,
                    onAgreeAndContinue = {
                        wasDataJustErased = false
                        appScope.launch {
                            activeRepository.acceptPrivacyPolicy()
                        }
                    },
                )
            } else {
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = backStackEntry?.destination

            val selectedTab = remember(currentDestination) {
                when {
                    currentDestination?.hasRoute<AcademicsRoute>() == true -> NextStepTab.ACADEMICS
                    currentDestination?.hasRoute<FitnessRoute>() == true -> NextStepTab.FITNESS
                    currentDestination?.hasRoute<VaultGoalsRoute>() == true -> NextStepTab.VAULT_GOALS
                    currentDestination?.hasRoute<AiRoute>() == true -> NextStepTab.AI
                    else -> NextStepTab.TODAY
                }
            }

            val closeTransientHomeOverlays: () -> Unit = {
                if (navController.currentDestination?.hasRoute<WishlistRoute>() == true) {
                    navController.popBackStack(WishlistRoute, inclusive = true)
                }
                if (navController.currentDestination?.hasRoute<RecycleBinRoute>() == true) {
                    navController.popBackStack(RecycleBinRoute, inclusive = true)
                }
                if (navController.currentDestination?.hasRoute<PrivacyPolicyRoute>() == true) {
                    navController.popBackStack(PrivacyPolicyRoute, inclusive = true)
                }
            }

            val navigateToTab: (NextStepTab) -> Unit = { tab ->
                closeTransientHomeOverlays()
                navController.navigate(tab.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            val openRecycleBin: () -> Unit = {
                if (navController.currentDestination?.hasRoute<WishlistRoute>() == true) {
                    navController.popBackStack(WishlistRoute, inclusive = true)
                }
                if (navController.currentDestination?.hasRoute<PrivacyPolicyRoute>() == true) {
                    navController.popBackStack(PrivacyPolicyRoute, inclusive = true)
                }
                navController.navigate(RecycleBinRoute) {
                    launchSingleTop = true
                }
            }

            val todayViewModel: TodayViewModel = viewModel(
                viewModelStoreOwner = rootStoreOwner,
                factory = TodayViewModel.factory(activeRepository),
            )
            val todayUiState by todayViewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            val drawerScope = rememberCoroutineScope()
            val isOnHomeRoute = currentDestination?.hasRoute<TodayRoute>() == true

            var isLaunchingBackupPicker by remember { mutableStateOf(false) }

            val exportBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json"),
            ) { uri ->
                isLaunchingBackupPicker = false
                if (uri != null) {
                    todayViewModel.exportBackupToUri(context, uri)
                }
            }
            val importBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri ->
                isLaunchingBackupPicker = false
                if (uri != null) {
                    todayViewModel.prepareBackupImportFromUri(context, uri)
                }
            }

            LaunchedEffect(isOnHomeRoute) {
                if (!isOnHomeRoute && drawerState.isOpen) {
                    drawerState.close()
                }
            }

            BackHandler(enabled = drawerState.isOpen) {
                drawerScope.launch { drawerState.close() }
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = isOnHomeRoute || drawerState.isOpen,
                scrimColor = Color.Black.copy(alpha = 0.65f),
                drawerContent = {
                    HomeDashboardDrawerSheet(
                        wishlistCount = todayUiState.wishlistCount,
                        recycleBinCount = todayUiState.recycleBinCount,
                        isWaterTrackerEnabled = todayUiState.isWaterTrackerEnabled,
                        backupOperation = todayUiState.backupOperation,
                        onCloseDrawer = {
                            drawerScope.launch { drawerState.close() }
                        },
                        onOpenSaved = {
                            drawerScope.launch {
                                drawerState.close()
                                navController.navigate(WishlistRoute) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onOpenBin = {
                            drawerScope.launch {
                                drawerState.close()
                                openRecycleBin()
                            }
                        },
                        onToggleWaterTracker = todayViewModel::setWaterTrackerEnabled,
                        onBackupExport = {
                            if (!todayUiState.isBackupBusy && !isLaunchingBackupPicker) {
                                isLaunchingBackupPicker = true
                                drawerScope.launch {
                                    var launched = false
                                    try {
                                        drawerState.close()
                                        exportBackupLauncher.launch(LocalBackupStorage.defaultBackupFilename())
                                        launched = true
                                    } finally {
                                        if (!launched) isLaunchingBackupPicker = false
                                    }
                                }
                            }
                        },
                        onBackupImport = {
                            if (!todayUiState.isBackupBusy && !isLaunchingBackupPicker) {
                                isLaunchingBackupPicker = true
                                drawerScope.launch {
                                    var launched = false
                                    try {
                                        drawerState.close()
                                        importBackupLauncher.launch(
                                            arrayOf("application/json", "application/octet-stream", "text/plain", "*/*"),
                                        )
                                        launched = true
                                    } finally {
                                        if (!launched) isLaunchingBackupPicker = false
                                    }
                                }
                            }
                        },
                        onOpenPrivacyPolicy = {
                            drawerScope.launch {
                                drawerState.close()
                                navController.navigate(PrivacyPolicyRoute) {
                                    launchSingleTop = true
                                }
                            }
                        },
                    )
                },
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavigationRail) {
                        FrostedNavigationRail(
                            selectedTab = selectedTab,
                            onTabSelected = navigateToTab,
                        )
                    }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Scaffold(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (useNavigationRail) {
                                    Modifier.widthIn(max = 1120.dp)
                                } else {
                                    Modifier
                                },
                            ),
                        containerColor = Color.Transparent,
                        contentWindowInsets = if (useNavigationRail) {
                            WindowInsets.statusBars.union(WindowInsets.navigationBars)
                        } else {
                            WindowInsets.statusBars
                        },
                        bottomBar = {
                            if (!useNavigationRail) {
                                FrostedBottomDock(
                                    selectedTab = selectedTab,
                                    onTabSelected = navigateToTab,
                                )
                            }
                        },
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = TodayRoute,
                            enterTransition = {
                                fadeIn(
                                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                ) + scaleIn(
                                    initialScale = 0.985f,
                                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                )
                            },
                            exitTransition = {
                                fadeOut(
                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                )
                            },
                            popEnterTransition = {
                                fadeIn(
                                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                ) + scaleIn(
                                    initialScale = 0.985f,
                                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                )
                            },
                            popExitTransition = {
                                fadeOut(
                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                ) + scaleOut(
                                    targetScale = 0.985f,
                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            composable<TodayRoute> {
                                TodayScreen(
                                    viewModel = todayViewModel,
                                    contentPadding = innerPadding,
                                    onOpenMenu = {
                                        drawerScope.launch { drawerState.open() }
                                    },
                                    onOpenFitness = {
                                        pendingFitnessSubTab = FitnessSubTab.WORKOUT
                                        navigateToTab(NextStepTab.FITNESS)
                                    },
                                    onOpenSleep = {
                                        pendingFitnessSubTab = FitnessSubTab.SLEEP
                                        navigateToTab(NextStepTab.FITNESS)
                                    },
                                    onOpenAcademics = {
                                        pendingAcademicsSegment = AcademicsSegment.STRICT_DEADLINES
                                        navigateToTab(NextStepTab.ACADEMICS)
                                    },
                                    onOpenRecycleBin = openRecycleBin,
                                    onOpenWishlist = {
                                        navController.navigate(WishlistRoute) {
                                            launchSingleTop = true
                                        }
                                    },
                                )
                            }
                            composable<AcademicsRoute> {
                                val academicsViewModel: AcademicsViewModel = viewModel(
                                    viewModelStoreOwner = rootStoreOwner,
                                    factory = AcademicsViewModel.factory(activeRepository),
                                )
                                LaunchedEffect(pendingAcademicsSegment) {
                                    pendingAcademicsSegment?.let { segment ->
                                        academicsViewModel.selectSegment(segment)
                                        pendingAcademicsSegment = null
                                    }
                                }
                                AcademicsScreen(
                                    viewModel = academicsViewModel,
                                    contentPadding = innerPadding,
                                    onOpenVault = {
                                        navigateToTab(NextStepTab.VAULT_GOALS)
                                    },
                                    onOpenRecycleBin = openRecycleBin,
                                )
                            }
                            composable<FitnessRoute> {
                                val fitnessViewModel: FitnessViewModel = viewModel(
                                    viewModelStoreOwner = rootStoreOwner,
                                    factory = FitnessViewModel.factory(activeRepository),
                                )
                                LaunchedEffect(pendingFitnessSubTab) {
                                    pendingFitnessSubTab?.let { subTab ->
                                        fitnessViewModel.selectSubTab(subTab)
                                        pendingFitnessSubTab = null
                                    }
                                }
                                FitnessScreen(
                                    viewModel = fitnessViewModel,
                                    contentPadding = innerPadding,
                                    onOpenRecycleBin = openRecycleBin,
                                )
                            }
                            composable<VaultGoalsRoute> {
                                val vaultGoalsViewModel: VaultGoalsViewModel = viewModel(
                                    viewModelStoreOwner = rootStoreOwner,
                                    factory = VaultGoalsViewModel.factory(activeRepository),
                                )
                                VaultGoalsScreen(
                                    viewModel = vaultGoalsViewModel,
                                    contentPadding = innerPadding,
                                    onOpenRecycleBin = openRecycleBin,
                                )
                            }
                            composable<AiRoute> {
                                val aiViewModel: AiViewModel = viewModel(
                                    viewModelStoreOwner = rootStoreOwner,
                                    factory = AiViewModel.factory(activeRepository),
                                )
                                AiScreen(
                                    viewModel = aiViewModel,
                                    contentPadding = innerPadding,
                                )
                            }
                            composable<WishlistRoute> {
                                val wishlistViewModel: WishlistViewModel = viewModel(
                                    viewModelStoreOwner = rootStoreOwner,
                                    factory = WishlistViewModel.factory(activeRepository),
                                )
                                WishlistScreen(
                                    viewModel = wishlistViewModel,
                                    contentPadding = innerPadding,
                                    onBack = { navController.popBackStack() },
                                    onOpenToday = { navigateToTab(NextStepTab.TODAY) },
                                    onOpenAcademicsVelocity = {
                                        pendingAcademicsSegment = AcademicsSegment.SELF_PACED_VELOCITY
                                        navigateToTab(NextStepTab.ACADEMICS)
                                    },
                                    onOpenAcademicsDeadlines = {
                                        pendingAcademicsSegment = AcademicsSegment.STRICT_DEADLINES
                                        navigateToTab(NextStepTab.ACADEMICS)
                                    },
                                    onOpenRecycleBin = openRecycleBin,
                                )
                            }
                            composable<RecycleBinRoute> {
                                val recycleBinViewModel: RecycleBinViewModel = viewModel(
                                    viewModelStoreOwner = rootStoreOwner,
                                    factory = RecycleBinViewModel.factory(activeRepository),
                                )
                                RecycleBinScreen(
                                    viewModel = recycleBinViewModel,
                                    contentPadding = innerPadding,
                                    onBack = { navController.popBackStack() },
                                    onNavigateToRestoredItem = { itemType ->
                                        when (itemType) {
                                            RecycleItemType.TASK -> navigateToTab(NextStepTab.TODAY)
                                            RecycleItemType.DEADLINE -> {
                                                pendingAcademicsSegment = AcademicsSegment.STRICT_DEADLINES
                                                navigateToTab(NextStepTab.ACADEMICS)
                                            }
                                            RecycleItemType.COURSE -> {
                                                pendingAcademicsSegment = AcademicsSegment.SELF_PACED_VELOCITY
                                                navigateToTab(NextStepTab.ACADEMICS)
                                            }
                                            RecycleItemType.WORKOUT_SPLIT,
                                            RecycleItemType.WORKOUT_EXERCISE -> {
                                                pendingFitnessSubTab = FitnessSubTab.WORKOUT
                                                navigateToTab(NextStepTab.FITNESS)
                                            }
                                            RecycleItemType.TROPHY -> {
                                                navigateToTab(NextStepTab.VAULT_GOALS)
                                            }
                                            RecycleItemType.WISHLIST_ITEM -> {
                                                navController.popBackStack(RecycleBinRoute, inclusive = true)
                                                navController.navigate(WishlistRoute) {
                                                    launchSingleTop = true
                                                }
                                            }
                                        }
                                    },
                                )
                            }
                            composable<PrivacyPolicyRoute> {
                                val savedKeyCount = prefsSnapshot.providerApiKeys.values.count { it.isNotBlank() }
                                PrivacyPolicyScreen(
                                    contentPadding = innerPadding,
                                    savedApiKeyCount = savedKeyCount,
                                    onBack = { navController.popBackStack() },
                                    onClearSavedApiKeys = {
                                        appScope.launch {
                                            activeRepository.clearSavedApiKeys()
                                        }
                                    },
                                    onEraseAllLocalData = {
                                        appScope.launch {
                                            activeRepository.eraseAllLocalData()
                                            pendingFitnessSubTab = null
                                            pendingAcademicsSegment = null
                                            wasDataJustErased = true
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
            }
            }
        }
    }
}
