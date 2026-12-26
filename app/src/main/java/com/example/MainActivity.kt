package com.example

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.remote.configureAppCheck
import com.example.domain.FitnessCalculations
import com.example.ui.auth.attemptSilentGoogleSignIn
import com.example.ui.components.FloorGainTopBar
import com.example.ui.components.RestTimerBar
import com.example.ui.screens.CoachScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NutritionScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.ProfileSyncSheet
import com.example.ui.screens.WorkoutScreen
import com.example.ui.theme.FloorGainTheme
import com.example.ui.theme.FloorGainTokens
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.FloorGainViewModel
import com.example.ui.viewmodel.NutritionSubTab
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI, ViewModel, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        val container = AppContainer(applicationContext)

        setContent {
            FloorGainTheme {
                val vm: FloorGainViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            FloorGainViewModel(
                                repository = container.repository,
                                cloudSync = container.cloudSyncRepository,
                                coachService = container.geminiCoachService
                            )
                        }
                    }
                )
                FloorGainApp(vm)
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(AppTab.TODAY, Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(AppTab.WORKOUT, Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter),
    NavDestination(AppTab.NUTRITION, Icons.Rounded.Restaurant, Icons.Outlined.Restaurant),
    NavDestination(AppTab.PLANNER, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavDestination(AppTab.COACH, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
)

@Composable
private fun FloorGainApp(vm: FloorGainViewModel) {
    val ext = FloorGainTokens.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val profile by vm.profile.collectAsStateWithLifecycle()
    val weightLogs by vm.weightLogs.collectAsStateWithLifecycle()
    val exercises by vm.allExercises.collectAsStateWithLifecycle()
    val setLogs by vm.allSetLogs.collectAsStateWithLifecycle()
    val todayFoodLogs by vm.todayFoodLogs.collectAsStateWithLifecycle()
    val recentFoodLogs by vm.recentFoodLogs.collectAsStateWithLifecycle()
    val localFoods by vm.localSearchResults.collectAsStateWithLifecycle()
    val customMeals by vm.customMeals.collectAsStateWithLifecycle()
    val groceries by vm.groceries.collectAsStateWithLifecycle()
    val activities by vm.activities.collectAsStateWithLifecycle()
    val coachMessages by vm.coachMessages.collectAsStateWithLifecycle()
    val foodSearchQuery by vm.foodSearchQuery.collectAsStateWithLifecycle()
    val foodSearchState by vm.foodSearchState.collectAsStateWithLifecycle()
    val barcodeState by vm.barcodeState.collectAsStateWithLifecycle()
    val coachState by vm.coachState.collectAsStateWithLifecycle()
    val syncState by vm.syncState.collectAsStateWithLifecycle()
    val timerState by vm.timerState.collectAsStateWithLifecycle()

    val todayMacros = remember(todayFoodLogs) { vm.summarizeMacros(todayFoodLogs) }

    var activeTab by remember { mutableStateOf(AppTab.TODAY) }
    var nutritionSubTab by remember { mutableStateOf(NutritionSubTab.LOG) }
    var showProfileSheet by remember { mutableStateOf(false) }

    // Firebase Auth observer for optional cloud backup
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        val cm = CredentialManager.create(context)
        attemptSilentGoogleSignIn(context, cm, scope) {
            currentUser = Firebase.auth.currentUser
        }
    }

    LaunchedEffect(Unit) {
        vm.toastEvent.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        vm.timerCompleteEvent.collect {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            playCompletionChime()
        }
    }

    BackHandler(enabled = activeTab != AppTab.TODAY) {
        activeTab = AppTab.TODAY
    }

    val subtitle = "${FitnessCalculations.formatHeightFeetInches(profile.heightInches)} · " +
        "${"%.0f".format(profile.startWeightLbs)} → ${"%.0f".format(profile.goalWeightLbs)} lbs"

    if (showProfileSheet) {
        ProfileSyncSheet(
            profile = profile,
            currentUser = currentUser,
            syncState = syncState,
            onSaveProfile = { vm.saveProfile(it) },
            onBackupNow = { vm.backupToCloud() },
            onRestoreNow = { vm.restoreFromCloud() },
            onAuthChanged = {
                currentUser = Firebase.auth.currentUser
                vm.resetSyncState()
            },
            onDismiss = { showProfileSheet = false }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!isExpanded) {
                    Column(
                        modifier = Modifier
                            .background(ext.navBar)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        NavigationBar(
                            containerColor = ext.navBar,
                            tonalElevation = 0.dp
                        ) {
                            NAV_DESTINATIONS.forEach { dest ->
                                val selected = activeTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = dest.tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.tab.label
                                        )
                                    },
                                    label = { Text(dest.tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ext.emeraldGlow,
                                        selectedTextColor = ext.emeraldGlow,
                                        indicatorColor = ext.emeraldSoft,
                                        unselectedIconColor = ext.textDim,
                                        unselectedTextColor = ext.textDim
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = ext.navBar,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = dest.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.tab.label
                                    )
                                },
                                label = { Text(dest.tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ext.emeraldGlow,
                                    selectedTextColor = ext.emeraldGlow,
                                    indicatorColor = ext.emeraldSoft,
                                    unselectedIconColor = ext.textDim,
                                    unselectedTextColor = ext.textDim
                                )
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    FloorGainTopBar(
                        subtitle = subtitle,
                        mode = profile.goalMode,
                        isSignedIn = currentUser != null,
                        onToggleMode = { vm.toggleBulkCutMode() },
                        onOpenProfile = { showProfileSheet = true }
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        when (activeTab) {
                            AppTab.TODAY -> DashboardScreen(
                                profile = profile,
                                weightLogs = weightLogs,
                                todayMacros = todayMacros,
                                recentFoodLogs = recentFoodLogs,
                                exercises = exercises,
                                setLogs = setLogs,
                                groceries = groceries,
                                activities = activities,
                                onLogWeight = { vm.logWeight(it) },
                                onDeleteWeight = { vm.deleteWeightLog(it) },
                                onToggleMode = { vm.toggleBulkCutMode() },
                                onJumpWorkout = { activeTab = AppTab.WORKOUT },
                                onJumpGroceries = {
                                    nutritionSubTab = NutritionSubTab.GROCERIES
                                    activeTab = AppTab.NUTRITION
                                },
                                onJumpCoach = { activeTab = AppTab.COACH },
                                onOpenProfile = { showProfileSheet = true }
                            )

                            AppTab.WORKOUT -> WorkoutScreen(
                                profile = profile,
                                exercises = exercises,
                                setLogs = setLogs,
                                onSelectWeek = { vm.selectWeek(it) },
                                onSelectSession = { vm.selectSession(it) },
                                onToggleSet = { ex, s, r, w, rpe, h ->
                                    vm.toggleWorkoutSet(ex, s, r, w, rpe, h)
                                },
                                onResetSession = { vm.resetCurrentSession() },
                                onHoldTimerComplete = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    playCompletionChime()
                                }
                            )

                            AppTab.NUTRITION -> NutritionScreen(
                                selectedSubTab = nutritionSubTab,
                                onSelectSubTab = { nutritionSubTab = it },
                                profile = profile,
                                todayLogs = todayFoodLogs,
                                todayMacros = todayMacros,
                                localFoods = localFoods,
                                customMeals = customMeals,
                                groceries = groceries,
                                foodSearchQuery = foodSearchQuery,
                                foodSearchState = foodSearchState,
                                barcodeState = barcodeState,
                                onToggleMeal = { vm.toggleMealCompleted(it) },
                                onDeleteFoodLog = { vm.deleteFoodLog(it) },
                                onAddBooster = { vm.addQuickBooster(it) },
                                onLogFoodItem = { item, srv, slot -> vm.logFoodItem(item, srv, slot) },
                                onLogCustomEntry = { n, c, p, cb, f, s, save ->
                                    vm.logCustomEntry(n, c, p, cb, f, s, save)
                                },
                                onLogCustomMeal = { vm.logSavedCustomMeal(it) },
                                onDeleteCustomMeal = { vm.deleteCustomMeal(it) },
                                onResetDay = { vm.resetTodayMeals() },
                                onSearchQueryChange = { vm.updateFoodSearchQuery(it) },
                                onSearchOnline = { vm.searchOpenFoodFactsOnline() },
                                onLookupBarcode = { vm.lookupBarcode(it) },
                                onResetBarcode = { vm.resetBarcodeState() },
                                onToggleGrocery = { vm.toggleGrocery(it) },
                                onAddGrocery = { n, q -> vm.addGrocery(n, q) },
                                onDeleteGrocery = { vm.deleteGrocery(it) },
                                onResetGroceries = { vm.resetGroceries() },
                                onShowToast = { msg -> vm.emitToast(msg) }
                            )

                            AppTab.PLANNER -> PlannerScreen(
                                activities = activities,
                                currentWeightLbs = weightLogs.lastOrNull()?.weightLbs ?: profile.startWeightLbs,
                                onAddActivity = { d, t, ty, dur, dist, n ->
                                    vm.addScheduledActivity(d, t, ty, dur, dist, n)
                                },
                                onToggleCompleted = { vm.toggleActivityCompleted(it) },
                                onDeleteActivity = { vm.deleteActivity(it) }
                            )

                            AppTab.COACH -> CoachScreen(
                                profile = profile,
                                todayMacros = todayMacros,
                                messages = coachMessages,
                                coachState = coachState,
                                onSendMessage = { vm.sendCoachMessage(it) },
                                onClearChat = { vm.clearCoachHistory() }
                            )
                        }

                        // Floating Rest Timer docked cleanly at bottom of Workout tab
                        androidx.compose.animation.AnimatedVisibility(
                            visible = activeTab == AppTab.WORKOUT,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        ) {
                            RestTimerBar(
                                timer = timerState,
                                onSelectPreset = { vm.setTimerPreset(it) },
                                onToggle = { vm.toggleTimer() },
                                onReset = { vm.resetTimer() }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun playCompletionChime() {
    try {
        val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
    } catch (_: Exception) {
        // Ignore audio unavailable errors in headless environments
    }
}
