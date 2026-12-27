package com.udyneos.airftp.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.udyneos.airftp.ui.components.ConfirmPromptDialog
import com.udyneos.airftp.ui.components.FolderBrowserSheet
import com.udyneos.airftp.ui.components.FormatUtils
import com.udyneos.airftp.ui.components.ImagePreviewDialog
import com.udyneos.airftp.ui.components.PulsingDot
import com.udyneos.airftp.ui.components.TextPromptDialog
import com.udyneos.airftp.ui.components.TransferSheet
import com.udyneos.airftp.ui.icons.AppIcons
import com.udyneos.airftp.ui.screens.AppsScreen
import com.udyneos.airftp.ui.screens.FileBrowserScreen
import com.udyneos.airftp.ui.screens.HomeScreen
import com.udyneos.airftp.ui.screens.SettingsScreen
import com.udyneos.airftp.ui.theme.AirFtpTheme
import com.udyneos.airftp.ui.theme.MotionTokens
import com.udyneos.airftp.ui.theme.tabular

private data class NavTab(val index: Int, val label: String, val icon: ImageVector)

private val AirFtpTabs = listOf(
    NavTab(0, "Wi-Fi", AppIcons.WifiAir),
    NavTab(1, "File", AppIcons.Folder),
    NavTab(2, "APK", AppIcons.FileApk),
    NavTab(3, "Setelan", AppIcons.Settings)
)

@Composable
fun AirFtpApp(
    state: AirFtpUiState,
    actions: AirFtpActions
) {
    AirFtpTheme(darkTheme = state.dark, themeStyle = state.themeStyle, compactLayout = state.compactLayout, blurEnabled = state.blurEnabled) {
        val colors = AirFtpTheme.colors
        val layout = AirFtpTheme.layout
        val navIndicator = if (layout.navIndicatorVisible) colors.primarySoft else androidx.compose.ui.graphics.Color.Transparent
        val config = LocalConfiguration.current
        val useRail = config.screenWidthDp >= 600
        var showTransfers by remember { mutableStateOf(false) }
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(state.logTick) {
            if (state.logTick > 0 && state.latestLog.isNotBlank()) {
                snackbarHostState.showSnackbar(state.latestLog.removePrefix("ERR").trim())
            }
        }

        val activeList = state.activeTransfers

        if (showTransfers) {
            TransferSheet(
                state = state,
                actions = actions,
                onDismiss = { showTransfers = false }
            )
        }

        FolderBrowserSheet(browser = state.browser, actions = actions)
        ImagePreviewDialog(preview = state.preview, actions = actions)
        state.textPrompt?.let { TextPromptDialog(prompt = it, onDismiss = actions.dismissTextPrompt) }
        state.confirmPrompt?.let { ConfirmPromptDialog(prompt = it, onDismiss = actions.dismissConfirmPrompt) }

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
            containerColor = colors.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surface)
                            .border(layout.borderWidth, colors.border)
                            .navigationBarsPadding()
                    ) {
                        NavigationBar(
                            containerColor = colors.surface,
                            tonalElevation = 0.dp
                        ) {
                            AirFtpTabs.forEach { tab ->
                                val selected = state.selectedTab == tab.index
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { actions.selectTab(tab.index) },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = colors.primary,
                                        selectedTextColor = colors.primary,
                                        indicatorColor = navIndicator,
                                        unselectedIconColor = colors.textTertiary,
                                        unselectedTextColor = colors.textTertiary
                                    )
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
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                        containerColor = colors.surface
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        AirFtpTabs.forEach { tab ->
                            val selected = state.selectedTab == tab.index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { actions.selectTab(tab.index) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(21.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.primary,
                                    selectedTextColor = colors.primary,
                                    indicatorColor = navIndicator,
                                    unselectedIconColor = colors.textTertiary,
                                    unselectedTextColor = colors.textTertiary
                                )
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = state.selectedTab,
                        transitionSpec = {
                            fadeIn(MotionTokens.fastTween()) togetherWith fadeOut(MotionTokens.fastTween())
                        },
                        label = "tabSwitch"
                    ) { tab ->
                        when (tab) {
                            0 -> HomeScreen(
                                state = state,
                                actions = actions,
                                onOpenTransfers = { showTransfers = true }
                            )
                            1 -> FileBrowserScreen(state = state, actions = actions)
                            2 -> AppsScreen(state = state, actions = actions)
                            else -> SettingsScreen(state = state, actions = actions)
                        }
                    }

                    // Floating transfer pill when background transfer runs
                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeList.isNotEmpty(),
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        val first = activeList.first()
                        val pct = (first.fraction * 100f).toInt().coerceIn(0, 100)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceElevated)
                                .border(MotionTokens.BorderWidth, colors.primary.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .clickable { showTransfers = true }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PulsingDot(active = true, color = colors.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = first.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = first.currentFile.ifEmpty { "Memproses..." },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$pct% · ${FormatUtils.speed(first.speedBps)}",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
