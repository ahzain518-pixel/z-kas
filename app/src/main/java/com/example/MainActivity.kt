package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WorkspacePremium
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.GeminiSupportService
import com.example.data.local.AppPreferences
import com.example.data.local.LabaProDatabase
import com.example.data.local.PreferencesManager
import com.example.data.remote.LabaProRepository
import com.example.data.remote.NetworkConnectivityObserver
import com.example.security.E2eeCryptoManager
import com.example.security.configureAppCheck
import com.example.ui.LabaProViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.CashierScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MarketAnalysisScreen
import com.example.ui.screens.MonetizationScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.theme.LabaProTheme
import com.example.util.NotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_CASHIER = "cashier"
const val ROUTE_CATALOG = "catalog"
const val ROUTE_REPORTS = "reports"
const val ROUTE_SUPPORT = "support"
const val ROUTE_PLANS = "plans"
const val ROUTE_MARKET = "market_analysis"
const val ROUTE_SETTINGS = "settings"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTab(ROUTE_CASHIER, R.string.nav_cashier, Icons.Filled.PointOfSale, Icons.Outlined.PointOfSale),
    NavTab(ROUTE_CATALOG, R.string.nav_catalog, Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    NavTab(ROUTE_REPORTS, R.string.nav_analytics, Icons.Filled.Analytics, Icons.Outlined.Analytics),
    NavTab(ROUTE_SUPPORT, R.string.nav_support, Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
    NavTab(ROUTE_PLANS, R.string.nav_owner, Icons.Filled.WorkspacePremium, Icons.Outlined.WorkspacePremium)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)
        NotificationHelper.ensureChannels(this)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val prefsManager = remember(context) { PreferencesManager(context) }
            val appPrefs by prefsManager.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = AppPreferences()
            )

            LabaProTheme(themeMode = appPrefs.themeMode) {
                KasSakuRoot(prefsManager = prefsManager)
            }
        }
    }
}

@Composable
private fun KasSakuRoot(prefsManager: PreferencesManager) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedKasSakuShell(
                currentUserId = uid,
                displayName = user.displayName.orEmpty(),
                email = user.email.orEmpty(),
                prefsManager = prefsManager
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedKasSakuShell(
    currentUserId: String,
    displayName: String,
    email: String,
    prefsManager: PreferencesManager
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: LabaProViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val roomDb = LabaProDatabase.getInstance(app)
                val crypto = E2eeCryptoManager()
                val repository = LabaProRepository(
                    db = firestore,
                    dao = roomDb.labaProDao(),
                    crypto = crypto,
                    prefs = prefsManager,
                    auth = Firebase.auth
                )
                LabaProViewModel(
                    currentUserId = currentUserId,
                    userDisplayName = displayName,
                    userEmail = email,
                    repository = repository,
                    prefs = prefsManager,
                    networkObserver = NetworkConnectivityObserver(app),
                    crypto = crypto,
                    aiService = GeminiSupportService()
                )
            }
        }
    )

    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val ledgerSummary by viewModel.ledgerSummary.collectAsStateWithLifecycle()
    val ledgerEntries by viewModel.ledgerEntries.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val campaigns by viewModel.adCampaigns.collectAsStateWithLifecycle()
    val analyticsEvents by viewModel.analyticsEvents.collectAsStateWithLifecycle()
    val supportMessages by viewModel.supportMessages.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val aiMarketState by viewModel.aiMarketState.collectAsStateWithLifecycle()
    val supportChatState by viewModel.supportChatState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.syncStatusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    val isSecondaryScreen = currentRoute == ROUTE_MARKET || currentRoute == ROUTE_SETTINGS
    val effectivePlan = if (appPrefs.pendingSettingsSync) {
        appPrefs.cachedActivePlan
    } else {
        userProfile?.activePlan ?: appPrefs.cachedActivePlan
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedWidth = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            when (currentRoute) {
                                ROUTE_MARKET -> "Analisis Pasar 2 Jt"
                                ROUTE_SETTINGS -> "Setelan & Keamanan"
                                else -> stringResource(R.string.app_name)
                            }
                        )
                    },
                    navigationIcon = {
                        if (isSecondaryScreen) {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.testTag("top_bar_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Kembali"
                                )
                            }
                        }
                    },
                    actions = {
                        if (currentRoute != ROUTE_MARKET) {
                            IconButton(
                                onClick = {
                                    navController.navigate(ROUTE_MARKET) {
                                        launchSingleTop = true
                                    }
                                },
                                modifier = Modifier.testTag("top_bar_market_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Insights,
                                    contentDescription = "Analisis Pasar & Simulator 2 Jt"
                                )
                            }
                        }
                        if (currentRoute != ROUTE_SETTINGS) {
                            IconButton(
                                onClick = {
                                    navController.navigate(ROUTE_SETTINGS) {
                                        launchSingleTop = true
                                    }
                                },
                                modifier = Modifier.testTag("top_bar_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "Setelan & Enkripsi E2E"
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!isExpandedWidth && !isSecondaryScreen) {
                    NavigationBar {
                        NAV_TABS.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) }
                            )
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
                if (isExpandedWidth && !isSecondaryScreen) {
                    NavigationRail {
                        NAV_TABS.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_CASHIER
                ) {
                    composable(ROUTE_CASHIER) {
                        CashierScreen(
                            summary = ledgerSummary,
                            entries = ledgerEntries,
                            products = products,
                            activePlan = effectivePlan,
                            isOnline = isOnline,
                            pendingSyncCount = pendingSyncCount,
                            onManualSync = viewModel::triggerManualSync,
                            onAddLedgerEntry = { title, cat, type, method, amount, cost, note ->
                                viewModel.addLedgerEntry(
                                    context = context,
                                    title = title,
                                    category = cat,
                                    entryType = type,
                                    paymentMethod = method,
                                    amountIdr = amount,
                                    costIdr = cost,
                                    plainNote = note
                                )
                            },
                            onQuickSellProduct = { product, method ->
                                viewModel.sellFromProduct(context, product, method)
                            },
                            onSettleDebt = viewModel::settleDebt,
                            onAdClick = viewModel::recordTargetedAdClick,
                            onNavigateToUpgrade = {
                                navController.navigate(ROUTE_PLANS) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onRecordScreenView = {
                                viewModel.recordScreenAnalytics("Kasir", "IMPRESSION", 1400L)
                            }
                        )
                    }

                    composable(ROUTE_CATALOG) {
                        CatalogScreen(
                            products = products,
                            onSaveProduct = viewModel::saveProduct,
                            onSellProduct = { product, method ->
                                viewModel.sellFromProduct(context, product, method)
                            },
                            onRecordScreenView = {
                                viewModel.recordScreenAnalytics("Produk", "IMPRESSION", 1300L)
                            }
                        )
                    }

                    composable(ROUTE_REPORTS) {
                        DashboardScreen(
                            ledgerSummary = ledgerSummary,
                            ledgerEntries = ledgerEntries,
                            metrics = metrics,
                            transactions = transactions,
                            analyticsEvents = analyticsEvents,
                            isOnline = isOnline,
                            pendingSyncCount = pendingSyncCount,
                            onManualSync = viewModel::triggerManualSync,
                            onExportCsv = { viewModel.exportCsv(context) },
                            onExportPdf = { viewModel.exportPdf(context) },
                            onNavigateToMonetize = {
                                navController.navigate(ROUTE_PLANS) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onNavigateToMarket = {
                                navController.navigate(ROUTE_MARKET) {
                                    launchSingleTop = true
                                }
                            },
                            onRecordScreenView = {
                                viewModel.recordScreenAnalytics("Laporan", "IMPRESSION", 1500L)
                            }
                        )
                    }

                    composable(ROUTE_SUPPORT) {
                        SupportScreen(
                            messages = supportMessages,
                            chatState = supportChatState,
                            e2eFingerprint = viewModel.e2eFingerprint,
                            isOnline = isOnline,
                            onSendMessage = viewModel::sendSupportMessage,
                            onRecordScreenView = {
                                viewModel.recordScreenAnalytics("AI_CS", "RETENTION", 1500L)
                            }
                        )
                    }

                    composable(ROUTE_PLANS) {
                        MonetizationScreen(
                            activePlan = effectivePlan,
                            campaigns = campaigns,
                            onProcessPayment = { customer, type, tier, method, amount, note ->
                                viewModel.processLocalPayment(
                                    context = context,
                                    customerName = customer,
                                    type = type,
                                    planTier = tier,
                                    paymentMethod = method,
                                    amountIdr = amount,
                                    note = note
                                )
                            },
                            onSwitchToFreeTier = {
                                viewModel.updateBusinessSettings(
                                    monthlyTargetIdr = metrics.monthlyTargetIdr,
                                    activePlan = "GRATIS_IKLAN",
                                    adTargetingEnabled = true
                                )
                            },
                            onSaveCampaign = { id, name, seg, imp, clicks, conv, rev, active ->
                                viewModel.createOrUpdateAdCampaign(
                                    existingId = id,
                                    name = name,
                                    segment = seg,
                                    impressions = imp,
                                    clicks = clicks,
                                    conversions = conv,
                                    revenueIdr = rev,
                                    active = active
                                )
                            },
                            onNavigateToMarket = {
                                navController.navigate(ROUTE_MARKET) {
                                    launchSingleTop = true
                                }
                            },
                            onRecordScreenView = {
                                viewModel.recordScreenAnalytics("Paket", "CHECKOUT", 1800L)
                            }
                        )
                    }

                    composable(ROUTE_MARKET) {
                        MarketAnalysisScreen(
                            monthlyTargetIdr = metrics.monthlyTargetIdr,
                            isOnline = isOnline,
                            aiMarketState = aiMarketState,
                            onRunAiMarketAnalysis = viewModel::runAiMarketAnalysis,
                            onUpdateMonthlyTarget = { newTarget ->
                                viewModel.updateBusinessSettings(
                                    monthlyTargetIdr = newTarget,
                                    activePlan = effectivePlan,
                                    adTargetingEnabled = true
                                )
                            },
                            onRecordScreenView = {
                                viewModel.recordScreenAnalytics("AnalisisPasar", "IMPRESSION", 1600L)
                            }
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            userDisplayName = displayName,
                            userEmail = email,
                            preferences = appPrefs,
                            isOnline = isOnline,
                            pendingSyncCount = pendingSyncCount,
                            e2eFingerprint = viewModel.e2eFingerprint,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetTxNotifications = viewModel::setTxNotifications,
                            onSetRetentionNotifications = viewModel::setRetentionNotifications,
                            onSetUpdateNotifications = viewModel::setUpdateNotifications,
                            onSetAutoSync = viewModel::setAutoSync,
                            onManualSync = viewModel::triggerManualSync,
                            onTestRetentionNotification = {
                                viewModel.sendTestRetentionNotification(context)
                            },
                            onTestUpdateNotification = {
                                viewModel.sendUpdateNotification(context)
                            },
                            onExportCsv = { viewModel.exportCsv(context) },
                            onExportPdf = { viewModel.exportPdf(context) },
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            },
                            onRecordScreenView = {
                                viewModel.recordScreenAnalytics("Setelan", "RETENTION", 1100L)
                            }
                        )
                    }
                }
            }
        }
    }
    }
}
