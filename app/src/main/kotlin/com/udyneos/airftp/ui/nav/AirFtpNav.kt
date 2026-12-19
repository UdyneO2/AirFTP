package com.udyneos.airftp.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.udyneos.airftp.ui.UiState
import com.udyneos.airftp.ui.components.AirFtpBottomNav
import com.udyneos.airftp.ui.components.PreviewPager
import com.udyneos.airftp.ui.screens.ApkBackupScreen
import com.udyneos.airftp.ui.screens.FileBrowserScreen
import com.udyneos.airftp.ui.screens.FtpScreen
import com.udyneos.airftp.ui.screens.LocalScreen
import com.udyneos.airftp.ui.screens.SettingsScreen
import com.udyneos.airftp.ui.screens.WifiScreen

@Composable
fun AirFtpNav(
    selectedTab: Int,
    uiState: UiState,
    onTabSelected: (Int) -> Unit,
    onAction: (String) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val fullScreen = uiState.previewOpen || uiState.apkOpen || uiState.browserOpen
    Scaffold(
        bottomBar = {
            if (!fullScreen) {
                AirFtpBottomNav(selectedTab, onTabSelected)
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when {
                uiState.previewOpen -> PreviewPager(state = uiState, onAction = onAction, Modifier.fillMaxSize())
                uiState.apkOpen -> ApkBackupScreen(state = uiState, onAction = onAction, Modifier.fillMaxSize())
                uiState.browserOpen -> FileBrowserScreen(state = uiState, onAction = onAction, Modifier.fillMaxSize())
                else -> when (selectedTab) {
                    0 -> LocalScreen(state = uiState, onAction = onAction)
                    1 -> WifiScreen(state = uiState, onAction = onAction)
                    2 -> FtpScreen(state = uiState, onAction = onAction)
                    3 -> SettingsScreen(state = uiState, onAction = onAction)
                    else -> Text("Tab tidak dikenal")
                }
            }
        }
    }
}