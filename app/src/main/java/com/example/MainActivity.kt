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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Sensors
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.StatusPillBadge
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ProtocolLabScreen
import com.example.ui.screens.ReceiveModeScreen
import com.example.ui.screens.SendModeScreen
import com.example.ui.theme.AcousticAmber
import com.example.ui.theme.EditorialBrandTitleStyle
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
import com.example.ui.theme.TelemetryTextMuted
import com.example.ui.theme.TelemetryTextPrimary
import com.example.ui.theme.TelemetryTextSecondary
import com.example.viewmodel.LumenTab
import com.example.viewmodel.LumenViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LumenLinkTheme {
                val context = LocalContext.current
                val viewModel: LumenViewModel = viewModel(
                    factory = LumenViewModel.provideFactory(context)
                )
                // Handle any file or text shared into Omnishare via Android OS Share Sheet (ACTION_SEND)
                LaunchedEffect(intent) {
                    viewModel.handleIncomingShareIntent(context, intent)
                }
                LumenLinkAppShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun LumenLinkAppShell(
    viewModel: LumenViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val historyRecords by viewModel.historyRecords.collectAsStateWithLifecycle()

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
                        isTransmitting = state.isTransmitting,
                        loopPass = state.txLoopCycleCount,
                        sweetSpotFps = state.sweetSpotFps,
                        rxSolvePercent = (state.rxSolveFraction * 100f).toInt(),
                        statusBannerMessage = state.statusBannerMessage,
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
                        shape = RoundedCornerShape(14.dp),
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
}

@Composable
private fun LumenTopTelemetryBar(
    isTransmitting: Boolean,
    loopPass: Int,
    sweetSpotFps: Int,
    rxSolvePercent: Int,
    statusBannerMessage: String?,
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
                .padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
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
                        style = MaterialTheme.typography.labelSmall,
                        color = TelemetryTextSecondary
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isTransmitting) {
                    StatusPillBadge("Loop #$loopPass", OpticalCyan)
                }
                StatusPillBadge("Sweet Spot ${sweetSpotFps} fps", MatrixEmerald)
                if (rxSolvePercent in 1..99) {
                    StatusPillBadge("RX $rxSolvePercent%", AcousticAmber)
                }
            }
        }

        AnimatedVisibility(visible = statusBannerMessage != null) {
            statusBannerMessage?.let { msg ->
                Surface(
                    color = ObsidianCard.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, OpticalCyan.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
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
        containerColor = ObsidianSurface.copy(alpha = 0.88f),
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
        containerColor = ObsidianSurface.copy(alpha = 0.88f),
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
