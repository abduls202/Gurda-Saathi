package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.ChimePlayer
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.local.GurdaSaathiDatabase
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SettingsPreferences
import com.example.data.remote.FirestoreCloudRepository
import com.example.data.repository.GurdaRepository
import com.example.notifications.NotificationHelper
import com.example.security.BiometricAvailability
import com.example.security.BiometricHelper
import com.example.ui.GurdaViewModel
import com.example.ui.UiEvent
import com.example.ui.components.AdMobAdaptiveBanner
import com.example.ui.components.AdMobInterstitialManager
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BiometricLockScreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.CareHubScreen
import com.example.ui.screens.ComfortScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OcrScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StartupSplashScreen
import com.example.ui.theme.GurdaSaathiTheme
import com.google.android.gms.ads.MobileAds
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private enum class MainTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    CARE("care", R.string.nav_care, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    SCAN("scan", R.string.nav_scan, Icons.Filled.DocumentScanner, Icons.Outlined.DocumentScanner),
    COMFORT("comfort", R.string.nav_comfort, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    BUDGET("budget", R.string.nav_budget, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
}

class MainActivity : FragmentActivity() {
    private var interceptVolumeDownForOcr by mutableStateOf(false)
    private var ocrVolumeCaptureSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.createChannels(this)

        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                MobileAds.initialize(applicationContext) {
                    AdMobInterstitialManager.preload(applicationContext)
                }
            }
        }

        val initialCareTab = if (intent?.getStringExtra("navigate_tab") == "care_medicines") 1 else 0
        val startOnCare = intent?.getStringExtra("navigate_tab") == "care_medicines"

        setContent {
            val prefs = remember(applicationContext) { SettingsPreferences(applicationContext) }
            val settingsFromPrefs by prefs.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings(),
            )
            val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
                initialValue = Firebase.auth.currentUser,
            )
            var showSplash by rememberSaveable { mutableStateOf(true) }
            var startupChimePlayed by rememberSaveable { mutableStateOf(false) }

            val credentialManager = remember(this) { CredentialManager.create(this) }
            val rootScope = rememberCoroutineScope()

            LaunchedEffect(showSplash, settingsFromPrefs.startupChimeEnabled) {
                if (showSplash && !startupChimePlayed) {
                    startupChimePlayed = true
                    if (settingsFromPrefs.startupChimeEnabled) {
                        ChimePlayer.playStartupChime(this@MainActivity, settingsFromPrefs.chimeVolume)
                    }
                }
            }

            GurdaSaathiTheme(themeMode = settingsFromPrefs.themeMode) {
                if (showSplash) {
                    LaunchedEffect(Unit) { interceptVolumeDownForOcr = false }
                    StartupSplashScreen(onFinished = { showSplash = false })
                } else {
                    val user = currentUser
                    if (user == null) {
                        LaunchedEffect(Unit) { interceptVolumeDownForOcr = false }
                        AuthScreen(onAuthSuccess = {})
                    } else {
                        key(user.uid) {
                            val vm: GurdaViewModel = viewModel(
                                key = user.uid,
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(
                                            this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                                        )
                                        val db = FirebaseFirestore.getInstance(
                                            app.getString(R.string.firestore_database_id)
                                        )
                                        val localRepo = GurdaRepository(GurdaSaathiDatabase.getInstance(app))
                                        val userPrefs = SettingsPreferences(app)
                                        GurdaViewModel(
                                            app = app,
                                            cloudRepo = FirestoreCloudRepository(db, localRepo, userPrefs),
                                            prefs = userPrefs,
                                            currentUserId = user.uid,
                                            currentUserEmail = user.email,
                                        )
                                    }
                                },
                            )
                            GurdaSaathiRoot(
                                activity = this@MainActivity,
                                viewModel = vm,
                                userEmail = user.email,
                                onSignOut = {
                                    interceptVolumeDownForOcr = false
                                    signOut(credentialManager, rootScope) {}
                                },
                                startOnCare = startOnCare,
                                initialCareTab = initialCareTab,
                                ocrCaptureSignal = ocrVolumeCaptureSignal,
                                onUpdateInterceptVolumeDown = { interceptVolumeDownForOcr = it },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN &&
            (event?.repeatCount ?: 0) == 0 &&
            interceptVolumeDownForOcr
        ) {
            ocrVolumeCaptureSignal++
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        ChimePlayer.release()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GurdaSaathiRoot(
    activity: FragmentActivity,
    viewModel: GurdaViewModel,
    userEmail: String?,
    onSignOut: () -> Unit,
    startOnCare: Boolean,
    initialCareTab: Int,
    ocrCaptureSignal: Int,
    onUpdateInterceptVolumeDown: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val todayFluids by viewModel.todayFluids.collectAsStateWithLifecycle()
    val allFluids by viewModel.allFluids.collectAsStateWithLifecycle()
    val medicines by viewModel.medicines.collectAsStateWithLifecycle()
    val labs by viewModel.labs.collectAsStateWithLifecycle()
    val sessions by viewModel.dialysisSessions.collectAsStateWithLifecycle()
    val history by viewModel.medicalHistory.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val savingsEntries by viewModel.savingsEntries.collectAsStateWithLifecycle()
    val cloudSyncError by viewModel.cloudSyncError.collectAsStateWithLifecycle()

    var lockEvaluated by rememberSaveable(viewModel.currentUserId) { mutableStateOf(false) }
    var isUnlocked by rememberSaveable(viewModel.currentUserId) { mutableStateOf(false) }
    var biometricError by remember { mutableStateOf<String?>(null) }

    var activeTab by rememberSaveable {
        mutableStateOf(if (startOnCare) MainTab.CARE else MainTab.HOME)
    }
    var careTabIndex by rememberSaveable { mutableIntStateOf(initialCareTab) }
    var showingSettings by rememberSaveable { mutableStateOf(false) }
    var isOcrCameraActive by remember { mutableStateOf(false) }

    val mainPagerState = rememberPagerState(initialPage = activeTab.ordinal) { MainTab.entries.size }
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    // Request POST_NOTIFICATIONS cleanly after sign-in
    LaunchedEffect(viewModel.currentUserId) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Collect ViewModel one-shot UI events (Snackbars & PDF sharing)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.SharePdf -> {
                    val launchShare = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, event.uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Gurda Saathi Clinical Report")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Clinical PDF Report"))
                    }
                    AdMobInterstitialManager.showIfReady(activity) {
                        launchShare()
                    }
                }
            }
        }
    }

    val hasPinLock = settings.pinLockEnabled && settings.hasPinConfigured
    val hasBioLock = settings.fingerprintLockEnabled &&
        BiometricHelper.checkAvailability(context) == BiometricAvailability.AVAILABLE

    LaunchedEffect(hasPinLock, hasBioLock) {
        if (!lockEvaluated) {
            lockEvaluated = true
            if (!hasPinLock && !hasBioLock) {
                isUnlocked = true
            }
        }
    }

    val requiresLock = !isUnlocked && (hasPinLock || hasBioLock)

    if (requiresLock) {
        LaunchedEffect(Unit) { onUpdateInterceptVolumeDown(false) }
        val triggerPrompt = {
            if (hasBioLock) {
                biometricError = null
                BiometricHelper.authenticate(
                    activity = activity,
                    title = context.getString(R.string.biometric_prompt_title),
                    subtitle = context.getString(R.string.biometric_prompt_subtitle),
                    hasCustomPinFallback = hasPinLock,
                    onSuccess = { isUnlocked = true },
                    onError = { err -> biometricError = err },
                )
            }
        }
        LaunchedEffect(hasBioLock) {
            if (hasBioLock) triggerPrompt()
        }
        BiometricLockScreen(
            hasPinConfigured = hasPinLock,
            pinLength = settings.pinLength,
            hasBiometricAvailable = hasBioLock,
            errorMessage = biometricError,
            onVerifyPin = { pin ->
                val ok = viewModel.verifyPin(pin)
                if (ok) {
                    biometricError = null
                    isUnlocked = true
                }
                ok
            },
            onRequestFingerprint = triggerPrompt,
        )
        return
    }

    LaunchedEffect(activeTab) {
        if (mainPagerState.currentPage != activeTab.ordinal) {
            mainPagerState.animateScrollToPage(activeTab.ordinal)
        }
    }

    LaunchedEffect(mainPagerState) {
        snapshotFlow { mainPagerState.settledPage }
            .distinctUntilChanged()
            .drop(1)
            .collect { settled ->
                val target = MainTab.entries.getOrNull(settled)
                if (target != null && target != activeTab) {
                    activeTab = target
                }
            }
    }

    LaunchedEffect(showingSettings, activeTab, isOcrCameraActive) {
        onUpdateInterceptVolumeDown(!showingSettings && activeTab == MainTab.SCAN && isOcrCameraActive)
    }

    DisposableEffect(Unit) {
        onDispose { onUpdateInterceptVolumeDown(false) }
    }

    if (showingSettings) {
        BackHandler { showingSettings = false }
    } else if (activeTab != MainTab.HOME) {
        BackHandler { activeTab = MainTab.HOME }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val isCompactHeight = maxHeight < 480.dp
        val scrollBehavior = if (isCompactHeight) {
            TopAppBarDefaults.enterAlwaysScrollBehavior()
        } else {
            TopAppBarDefaults.pinnedScrollBehavior()
        }

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    scrollBehavior = scrollBehavior,
                    expandedHeight = if (isCompactHeight) 48.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    ),
                    title = {
                        Text(
                            text = if (showingSettings) stringResource(R.string.action_settings)
                            else stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        if (showingSettings) {
                            IconButton(
                                onClick = { showingSettings = false },
                                modifier = Modifier.testTag("settings_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                )
                            }
                        }
                    },
                    actions = {
                        if (!showingSettings) {
                            IconButton(
                                onClick = { viewModel.exportClinicalPdf() },
                                modifier = Modifier.testTag("topbar_export_pdf_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = stringResource(R.string.action_export_pdf),
                                )
                            }
                            IconButton(
                                onClick = { showingSettings = true },
                                modifier = Modifier.testTag("topbar_settings_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = stringResource(R.string.action_settings),
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                if (!showingSettings) {
                    val showBanner = activeTab == MainTab.HOME ||
                        activeTab == MainTab.CARE ||
                        activeTab == MainTab.BUDGET
                    if (!useRail) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (showBanner) {
                                AdMobAdaptiveBanner()
                            }
                            NavigationBar(
                                windowInsets = WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                                ),
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            activeTab = tab
                                            coroutineScope.launch {
                                                mainPagerState.animateScrollToPage(tab.ordinal)
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        modifier = Modifier.testTag("bottom_nav_${tab.route}"),
                                    )
                                }
                            }
                        }
                    } else if (showBanner) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(
                                    WindowInsets.safeDrawing.only(
                                        WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                                    )
                                )
                        ) {
                            AdMobAdaptiveBanner()
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && !showingSettings) {
                    NavigationRail(
                        windowInsets = WindowInsets(0, 0, 0, 0),
                    ) {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        activeTab = tab
                                        coroutineScope.launch {
                                            mainPagerState.animateScrollToPage(tab.ordinal)
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                    modifier = Modifier.testTag("rail_nav_${tab.route}"),
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    cloudSyncError?.let { errMsg ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = errMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TextButton(onClick = viewModel::dismissCloudError) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        if (showingSettings) {
                            SettingsScreen(
                                settings = settings,
                                userEmail = userEmail,
                                onSignOut = onSignOut,
                                onSetFingerprintLock = viewModel::setFingerprintLockEnabled,
                                onSetPinCode = viewModel::setPinCode,
                                onSetPinLockEnabled = viewModel::setPinLockEnabled,
                                onClearPinCode = viewModel::clearPinCode,
                                onLockNow = {
                                    biometricError = null
                                    isUnlocked = false
                                    showingSettings = false
                                },
                                onSetStartupChime = viewModel::setStartupChimeEnabled,
                                onSetNotificationChime = viewModel::setNotificationChimeEnabled,
                                onSetChimeVolume = viewModel::setChimeVolume,
                                onTestStartupChime = viewModel::testStartupChime,
                                onTestNotificationChime = viewModel::testNotificationChime,
                                onSetFluidLimit = viewModel::setDailyFluidLimit,
                                onSetHydrationReminder = viewModel::setHydrationReminder,
                                onSetMonthlyBudget = viewModel::setMonthlyBudget,
                                onSetCurrency = viewModel::setCurrencyCode,
                                onSetThemeMode = viewModel::setThemeMode,
                                onExportPdf = viewModel::exportClinicalPdf,
                                onExportBackup = viewModel::writeBackupToUri,
                                onRestoreBackup = viewModel::restoreBackupFromUri,
                            )
                        } else {
                            HorizontalPager(
                                state = mainPagerState,
                                beyondViewportPageCount = 1,
                                modifier = Modifier.fillMaxSize(),
                            ) { page ->
                                when (MainTab.entries[page]) {
                                    MainTab.HOME -> HomeScreen(
                                        settings = settings,
                                        todayFluids = todayFluids,
                                        medicines = medicines,
                                        labs = labs,
                                        sessions = sessions,
                                        history = history,
                                        expenses = expenses,
                                        onQuickAddFluid = { ml, type -> viewModel.addFluid(ml, type) },
                                        onMarkMedicineTaken = viewModel::markMedicineTakenToday,
                                        onOpenFluids = {
                                            careTabIndex = 0
                                            activeTab = MainTab.CARE
                                        },
                                        onOpenMedicines = {
                                            careTabIndex = 1
                                            activeTab = MainTab.CARE
                                        },
                                        onOpenLabs = {
                                            careTabIndex = 2
                                            activeTab = MainTab.CARE
                                        },
                                        onOpenScanner = { activeTab = MainTab.SCAN },
                                        onOpenComfort = { activeTab = MainTab.COMFORT },
                                        onOpenBudget = { activeTab = MainTab.BUDGET },
                                        onExportPdf = viewModel::exportClinicalPdf,
                                    )

                                    MainTab.CARE -> CareHubScreen(
                                        selectedTab = careTabIndex,
                                        onSelectTab = { careTabIndex = it },
                                        settings = settings,
                                        todayFluids = todayFluids,
                                        allFluids = allFluids,
                                        medicines = medicines,
                                        labs = labs,
                                        history = history,
                                        onAddFluid = viewModel::addFluid,
                                        onDeleteFluid = viewModel::deleteFluid,
                                        onSaveMedicine = viewModel::saveMedicine,
                                        onMarkMedicineTaken = viewModel::markMedicineTakenToday,
                                        onToggleMedicineReminder = viewModel::toggleMedicineReminder,
                                        onDeleteMedicine = viewModel::deleteMedicine,
                                        onTestChime = viewModel::testNotificationChime,
                                        onAddLabResult = viewModel::addLabResult,
                                        onDeleteLabResult = viewModel::deleteLabResult,
                                        onSaveMedicalHistory = viewModel::saveMedicalHistory,
                                        onExportPdf = viewModel::exportClinicalPdf,
                                    )

                                    MainTab.SCAN -> OcrScannerScreen(
                                        sessions = sessions,
                                        chimeVolume = settings.chimeVolume,
                                        onSaveSession = viewModel::addDialysisSession,
                                        onUpdateSession = viewModel::updateDialysisSession,
                                        onDeleteSession = viewModel::deleteDialysisSession,
                                        isScreenVisible = !showingSettings &&
                                            mainPagerState.currentPage == MainTab.SCAN.ordinal,
                                        captureSignal = ocrCaptureSignal,
                                        onCameraActiveChanged = { isOcrCameraActive = it },
                                    )

                                    MainTab.COMFORT -> ComfortScreen()

                                    MainTab.BUDGET -> BudgetScreen(
                                        expenses = expenses,
                                        savings = savingsEntries,
                                        settings = settings,
                                        onAddExpense = viewModel::addExpense,
                                        onDeleteExpense = viewModel::deleteExpense,
                                        onAddSaving = viewModel::addSavingsEntry,
                                        onDeleteSaving = viewModel::deleteSavingsEntry,
                                        onSaveAllowanceConfig = viewModel::setAllowanceConfig,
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
