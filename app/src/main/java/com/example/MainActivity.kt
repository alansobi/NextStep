package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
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
import com.example.ui.navigation.RecycleBinRoute
import com.example.ui.navigation.TodayRoute
import com.example.ui.navigation.VaultGoalsRoute
import com.example.ui.navigation.WishlistRoute
import com.example.ui.recycle.RecycleBinScreen
import com.example.ui.recycle.RecycleBinViewModel
import com.example.ui.theme.NextStepTheme
import com.example.ui.theme.ObsidianBackground
import com.example.ui.today.TodayScreen
import com.example.ui.today.TodayViewModel
import com.example.ui.vault.VaultGoalsScreen
import com.example.ui.vault.VaultGoalsViewModel
import com.example.ui.wishlist.WishlistScreen
import com.example.ui.wishlist.WishlistViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val database = NextStepDatabase.getInstance(applicationContext)
        val preferencesStore = AppPreferencesStore(applicationContext)
        val repository = NextStepRepository(
            dao = database.nextStepDao(),
            preferencesStore = preferencesStore,
        )

        setContent {
            NextStepTheme {
                NextStepApp(repository = repository)
            }
        }
    }
}

@Composable
fun NextStepApp(
    repository: NextStepRepository,
) {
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

    val todayViewModel: TodayViewModel = viewModel(
        factory = TodayViewModel.factory(repository),
    )
    val academicsViewModel: AcademicsViewModel = viewModel(
        factory = AcademicsViewModel.factory(repository),
    )
    val fitnessViewModel: FitnessViewModel = viewModel(
        factory = FitnessViewModel.factory(repository),
    )
    val vaultGoalsViewModel: VaultGoalsViewModel = viewModel(
        factory = VaultGoalsViewModel.factory(repository),
    )
    val wishlistViewModel: WishlistViewModel = viewModel(
        factory = WishlistViewModel.factory(repository),
    )
    val recycleBinViewModel: RecycleBinViewModel = viewModel(
        factory = RecycleBinViewModel.factory(repository),
    )
    val aiViewModel: AiViewModel = viewModel(
        factory = AiViewModel.factory(repository),
    )

    val closeTransientHomeOverlays: () -> Unit = {
        if (navController.currentDestination?.hasRoute<WishlistRoute>() == true) {
            navController.popBackStack(WishlistRoute, inclusive = true)
        }
        if (navController.currentDestination?.hasRoute<RecycleBinRoute>() == true) {
            navController.popBackStack(RecycleBinRoute, inclusive = true)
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
        navController.navigate(RecycleBinRoute) {
            launchSingleTop = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
    ) {
        val useNavigationRail = maxWidth >= 600.dp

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
                                onOpenFitness = {
                                    fitnessViewModel.selectSubTab(FitnessSubTab.WORKOUT)
                                    navigateToTab(NextStepTab.FITNESS)
                                },
                                onOpenSleep = {
                                    fitnessViewModel.selectSubTab(FitnessSubTab.SLEEP)
                                    navigateToTab(NextStepTab.FITNESS)
                                },
                                onOpenAcademics = {
                                    academicsViewModel.selectSegment(AcademicsSegment.STRICT_DEADLINES)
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
                            FitnessScreen(
                                viewModel = fitnessViewModel,
                                contentPadding = innerPadding,
                                onOpenRecycleBin = openRecycleBin,
                            )
                        }
                        composable<VaultGoalsRoute> {
                            VaultGoalsScreen(
                                viewModel = vaultGoalsViewModel,
                                contentPadding = innerPadding,
                                onOpenRecycleBin = openRecycleBin,
                            )
                        }
                        composable<AiRoute> {
                            AiScreen(
                                viewModel = aiViewModel,
                                contentPadding = innerPadding,
                            )
                        }
                        composable<WishlistRoute> {
                            WishlistScreen(
                                viewModel = wishlistViewModel,
                                contentPadding = innerPadding,
                                onBack = { navController.popBackStack() },
                                onOpenToday = { navigateToTab(NextStepTab.TODAY) },
                                onOpenAcademicsVelocity = {
                                    academicsViewModel.selectSegment(AcademicsSegment.SELF_PACED_VELOCITY)
                                    navigateToTab(NextStepTab.ACADEMICS)
                                },
                                onOpenAcademicsDeadlines = {
                                    academicsViewModel.selectSegment(AcademicsSegment.STRICT_DEADLINES)
                                    navigateToTab(NextStepTab.ACADEMICS)
                                },
                                onOpenRecycleBin = openRecycleBin,
                            )
                        }
                        composable<RecycleBinRoute> {
                            RecycleBinScreen(
                                viewModel = recycleBinViewModel,
                                contentPadding = innerPadding,
                                onBack = { navController.popBackStack() },
                                onNavigateToRestoredItem = { itemType ->
                                    when (itemType) {
                                        RecycleItemType.TASK -> navigateToTab(NextStepTab.TODAY)
                                        RecycleItemType.DEADLINE -> {
                                            academicsViewModel.selectSegment(AcademicsSegment.STRICT_DEADLINES)
                                            navigateToTab(NextStepTab.ACADEMICS)
                                        }
                                        RecycleItemType.COURSE -> {
                                            academicsViewModel.selectSegment(AcademicsSegment.SELF_PACED_VELOCITY)
                                            navigateToTab(NextStepTab.ACADEMICS)
                                        }
                                        RecycleItemType.WORKOUT_SPLIT,
                                        RecycleItemType.WORKOUT_EXERCISE -> {
                                            fitnessViewModel.selectSubTab(FitnessSubTab.WORKOUT)
                                            navigateToTab(NextStepTab.FITNESS)
                                        }
                                        RecycleItemType.PHYSIQUE_ENTRY -> {
                                            fitnessViewModel.selectSubTab(FitnessSubTab.PHYSIQUE_VAULT)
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
                    }
                }
            }
        }

        NextStepSplashOverlay()
    }
}

@Composable
private fun NextStepSplashOverlay() {
    var showSplash by rememberSaveable { mutableStateOf(true) }
    if (!showSplash) return

    val backdropAlpha = remember { Animatable(1f) }
    val iconAlpha = remember { Animatable(0f) }
    val iconScale = remember { Animatable(0.93f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch {
                iconAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                )
            }
            launch {
                iconScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing),
                )
            }
        }
        delay(900L)
        coroutineScope {
            launch {
                iconScale.animateTo(
                    targetValue = 1.07f,
                    animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                )
            }
            launch {
                iconAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
                )
            }
            launch {
                delay(90L)
                backdropAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 540, easing = FastOutSlowInEasing),
                )
            }
        }
        showSplash = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = backdropAlpha.value }
            .background(ObsidianBackground)
            .pointerInput(Unit) {},
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.next_step_icon_dark),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(184.dp)
                .graphicsLayer {
                    alpha = iconAlpha.value
                    scaleX = iconScale.value
                    scaleY = iconScale.value
                }
                .testTag("splash_icon"),
        )
    }
}
