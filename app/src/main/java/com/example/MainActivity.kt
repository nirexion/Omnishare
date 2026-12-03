package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.StatusPillBadge
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ProtocolLabScreen
import com.example.ui.screens.ReceiveModeScreen
import com.example.ui.screens.SendModeScreen
import com.example.ui.screens.signOut
import com.example.ui.theme.AcousticAmber
import com.example.ui.theme.EditorialBrandTitleStyle
import com.example.ui.theme.EditorialCardTitleStyle
import com.example.ui.theme.EditorialHeroTitleStyle
import com.example.ui.theme.LiquidGlassFillBottom
import com.example.ui.theme.LiquidGlassFillTop
import com.example.ui.theme.LiquidGlassSpecularMid
import com.example.ui.theme.LumenLinkTheme
import com.example.ui.theme.MatrixEmerald
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetryTextMuted
import com.example.ui.theme.TelemetryTextPrimary
import com.example.ui.theme.TelemetryTextSecondary
import com.example.viewmodel.LumenTab
import com.example.viewmodel.LumenViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LumenLinkTheme {
                val context = LocalContext.current
                val credentialManager = remember { CredentialManager.create(context) }
                val coroutineScope = rememberCoroutineScope()
                var currentUser by remember {
                    mutableStateOf(
                        try {
                            FirebaseAuth.getInstance().currentUser
                        } catch (_: Throwable) {
                            null
                        }
                    )
                }

                DisposableEffect(Unit) {
                    val auth = try {
                        FirebaseAuth.getInstance()
                    } catch (_: Throwable) {
                        null
                    }
                    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                        currentUser = firebaseAuth.currentUser
                    }
                    auth?.addAuthStateListener(listener)
                    onDispose {
                        auth?.removeAuthStateListener(listener)
                    }
                }

                var showOptionalCloudSignInModal by rememberSaveable { mutableStateOf(false) }
                val uid = currentUser?.uid
                val vmKey = uid ?: "airgapped_local_mode"

                key(vmKey) {
                    val viewModel: LumenViewModel = viewModel(
                        key = vmKey,
                        factory = LumenViewModel.provideFactory(context, uid)
                    )
                    // Handle any file or text shared into Omnishare via Android OS Share Sheet (ACTION_SEND)
                    LaunchedEffect(intent, vmKey) {
                        viewModel.handleIncomingShareIntent(context, intent)
                    }
                    LumenLinkAppShell(
                        viewModel = viewModel,
                        isCloudSignedIn = currentUser != null,
                        onOpenCloudSyncSignIn = { showOptionalCloudSignInModal = true },
                        onSignOut = {
                            coroutineScope.launch {
                                signOut(context, credentialManager)
                            }
                        }
                    )
                }

                if (showOptionalCloudSignInModal && currentUser == null) {
                    AlertDialog(
                        onDismissRequest = { showOptionalCloudSignInModal = false },
                        containerColor = ObsidianCard,
                        title = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Optional Cloud Ledger Sync",
                                    style = EditorialHeroTitleStyle,
                                    color = OpticalCyan
                                )
                                IconButton(
                                    onClick = { showOptionalCloudSignInModal = false },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = TelemetryTextSecondary
                                    )
                                }
                            }
                        },
                        text = {
                            Box(modifier = Modifier.height(460.dp)) {
                                AuthScreen()
                            }
                        },
                        confirmButton = {}
                    )
                }
            }
        }
    }
}

@Composable
fun LumenLinkAppShell(
    viewModel: LumenViewModel,
    isCloudSignedIn: Boolean = false,
    onOpenCloudSyncSignIn: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val historyRecords by viewModel.historyRecords.collectAsStateWithLifecycle()
    var showHowItWorksDialog by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = state.currentTab != LumenTab.SEND) {
        viewModel.selectTab(LumenTab.SEND)
    }

    LiquidGlassBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedScreen = maxWidth >= 720.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    LumenTopTelemetryBar(
                        currentTab = state.currentTab,
                        isTransmitting = state.isTransmitting,
                        sweetSpotFps = state.targetFps,
                        effectiveGbps = state.txEffectiveGbps,
                        rxSolvePercent = (state.rxSolveFraction * 100f).toInt(),
                        statusBannerMessage = state.statusBannerMessage,
                        isCloudSignedIn = isCloudSignedIn,
                        onSelectTab = { viewModel.selectTab(it) },
                        onOpenHelp = { showHowItWorksDialog = true },
                        onOpenCloudSyncSignIn = onOpenCloudSyncSignIn,
                        onSignOut = onSignOut,
                        onDismissBanner = { viewModel.dismissStatusBanner() }
                    )
                },
                floatingActionButton = {
                    ExtendedFloatingActionButton(
                        onClick = {
                            viewModel.selectTab(LumenTab.SEND)
                            viewModel.setAddFileHubOpen(true)
                        },
                        containerColor = OpticalCyan,
                        contentColor = ObsidianVoid,
                        shape = RoundedCornerShape(16.dp),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Share Any File Device to Device"
                            )
                        },
                        text = {
                            Text(
                                text = "Share File",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = OutfitFamily,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier.testTag("omnishare_add_file_fab")
                    )
                },
                bottomBar = {
                    if (!isExpandedScreen) {
                        LumenBottomNavigationBar(
                            currentTab = state.currentTab,
                            onSelectTab = { viewModel.selectTab(it) }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isExpandedScreen) {
                        LumenSideNavigationRail(
                            currentTab = state.currentTab,
                            onSelectTab = { viewModel.selectTab(it) }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        when (state.currentTab) {
                            LumenTab.SEND -> SendModeScreen(
                                state = state,
                                viewModel = viewModel
                            )
                            LumenTab.RECEIVE -> ReceiveModeScreen(
                                state = state,
                                viewModel = viewModel
                            )
                            LumenTab.LAB -> ProtocolLabScreen(
                                state = state,
                                viewModel = viewModel
                            )
                            LumenTab.HISTORY -> HistoryScreen(
                                state = state,
                                records = historyRecords,
                                viewModel = viewModel
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHowItWorksDialog) {
        AlertDialog(
            onDismissRequest = { showHowItWorksDialog = false },
            containerColor = ObsidianCard,
            title = {
                Text(
                    text = "How Omnishare Works",
                    style = EditorialHeroTitleStyle,
                    color = OpticalCyan
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FriendlyGuideStep(
                        stepNumber = "1",
                        title = "Pick Any File or Write Text",
                        description = "Tap '+ Share File' to select a photo, document, audio clip, or custom note from your device.",
                        accentColor = OpticalCyan
                    )
                    FriendlyGuideStep(
                        stepNumber = "2",
                        title = "Keep the Animated QR Loop Running",
                        description = "Omnishare turns your file into an endless stream of QR droplets. It automatically adjusts speed to the optimal Sweet Spot.",
                        accentColor = MatrixEmerald
                    )
                    FriendlyGuideStep(
                        stepNumber = "3",
                        title = "Scan & Save on the Other Phone",
                        description = "On the receiving phone, switch to Receive → tap 'Scan with Camera' (or 'Listen with Mic' for sound mode). Once 100% complete, tap 'Save File'.",
                        accentColor = AcousticAmber
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showHowItWorksDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OpticalCyan,
                        contentColor = ObsidianVoid
                    )
                ) {
                    Text(
                        text = "Got It",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        )
    }
}

@Composable
private fun FriendlyGuideStep(
    stepNumber: String,
    title: String,
    description: String,
    accentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianVoid.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.2f))
                    .border(1.dp, accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = EditorialCardTitleStyle,
                    color = TelemetryTextPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TelemetryTextSecondary
                )
            }
        }
    }
}

@Composable
private fun LumenTopTelemetryBar(
    currentTab: LumenTab,
    isTransmitting: Boolean,
    sweetSpotFps: Int,
    effectiveGbps: Float,
    rxSolvePercent: Int,
    statusBannerMessage: String?,
    isCloudSignedIn: Boolean,
    onSelectTab: (LumenTab) -> Unit,
    onOpenHelp: () -> Unit,
    onOpenCloudSyncSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val glassHeaderBrush = Brush.verticalGradient(
        colors = listOf(LiquidGlassFillTop, LiquidGlassFillBottom)
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(glassHeaderBrush)
            .border(
                width = 0.8.dp,
                color = LiquidGlassSpecularMid
            )
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isTransmitting) MatrixEmerald else OpticalCyan)
                )
                Column {
                    Text(
                        text = stringResource(id = R.string.app_name),
                        style = EditorialBrandTitleStyle,
                        color = TelemetryTextPrimary
                    )
                    Text(
                        text = stringResource(id = R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = TelemetryTextSecondary
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPillBadge(
                    text = when {
                        isTransmitting && effectiveGbps >= 85f -> "Audible • ${"%.0f".format(effectiveGbps)} GB/s ↑↓"
                        isTransmitting -> "${sweetSpotFps}fps • ${"%.1f".format(effectiveGbps)}GB/s"
                        else -> "Standby • Share File"
                    },
                    color = if (isTransmitting) MatrixEmerald else TelemetryTextMuted
                )
                if (rxSolvePercent in 1..99) {
                    StatusPillBadge("$rxSolvePercent% Received", AcousticAmber)
                }
                IconButton(
                    onClick = onOpenHelp,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("how_it_works_help_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "How Omnishare Works",
                        tint = OpticalCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (isCloudSignedIn) {
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = "Cloud Sync Active (Tap to Sign Out)",
                            tint = MatrixEmerald,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onOpenCloudSyncSignIn,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("optional_cloud_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = "Air-Gapped Local Mode (Tap for Optional Cloud Sync)",
                            tint = TelemetryTextMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // User-Friendly Segmented Send / Receive Mode Switcher Pill Bar
        if (currentTab == LumenTab.SEND || currentTab == LumenTab.RECEIVE) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianVoid.copy(alpha = 0.55f))
                    .border(1.dp, TelemetryBorder, RoundedCornerShape(12.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                QuickModePillItem(
                    title = "1. Send File (Show QR)",
                    selected = currentTab == LumenTab.SEND,
                    accentColor = OpticalCyan,
                    onClick = { onSelectTab(LumenTab.SEND) },
                    modifier = Modifier.weight(1f)
                )
                QuickModePillItem(
                    title = "2. Receive File (Scan QR)",
                    selected = currentTab == LumenTab.RECEIVE,
                    accentColor = MatrixEmerald,
                    onClick = { onSelectTab(LumenTab.RECEIVE) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        AnimatedVisibility(visible = statusBannerMessage != null) {
            statusBannerMessage?.let { msg ->
                Surface(
                    color = ObsidianCard.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, OpticalCyan.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = OpticalCyan,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = onDismissBanner,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss Notification",
                                tint = TelemetryTextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickModePillItem(
    title: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) accentColor.copy(alpha = 0.2f) else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accentColor else Color.Transparent,
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = OutfitFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accentColor else TelemetryTextSecondary
        )
    }
}

private data class NavTabSpec(
    val tab: LumenTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_SPECS = listOf(
    NavTabSpec(LumenTab.SEND, Icons.Filled.Sensors, Icons.Outlined.Sensors, "nav_tab_send"),
    NavTabSpec(LumenTab.RECEIVE, Icons.Filled.QrCodeScanner, Icons.Outlined.QrCodeScanner, "nav_tab_receive"),
    NavTabSpec(LumenTab.LAB, Icons.Filled.Science, Icons.Outlined.Science, "nav_tab_lab"),
    NavTabSpec(LumenTab.HISTORY, Icons.Filled.History, Icons.Outlined.History, "nav_tab_history")
)

@Composable
private fun LumenBottomNavigationBar(
    currentTab: LumenTab,
    onSelectTab: (LumenTab) -> Unit
) {
    NavigationBar(
        containerColor = ObsidianSurface.copy(alpha = 0.92f),
        tonalElevation = 0.dp
    ) {
        NAV_SPECS.forEach { spec ->
            val selected = currentTab == spec.tab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(spec.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                        contentDescription = spec.tab.label
                    )
                },
                label = {
                    Text(
                        text = spec.tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = OutfitFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = ObsidianVoid,
                    selectedTextColor = OpticalCyan,
                    indicatorColor = OpticalCyan,
                    unselectedIconColor = TelemetryTextMuted,
                    unselectedTextColor = TelemetryTextMuted
                ),
                modifier = Modifier.testTag(spec.testTag)
            )
        }
    }
}

@Composable
private fun LumenSideNavigationRail(
    currentTab: LumenTab,
    onSelectTab: (LumenTab) -> Unit
) {
    NavigationRail(
        containerColor = ObsidianSurface.copy(alpha = 0.92f),
        modifier = Modifier.fillMaxHeight()
    ) {
        NAV_SPECS.forEach { spec ->
            val selected = currentTab == spec.tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(spec.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                        contentDescription = spec.tab.label
                    )
                },
                label = {
                    Text(
                        text = spec.tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = OutfitFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = ObsidianVoid,
                    selectedTextColor = OpticalCyan,
                    indicatorColor = OpticalCyan,
                    unselectedIconColor = TelemetryTextMuted,
                    unselectedTextColor = TelemetryTextMuted
                ),
                modifier = Modifier
                    .padding(vertical = 6.dp)
                    .testTag(spec.testTag)
            )
        }
    }
}
