package com.udyneos.airftp.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.udyneos.airftp.ui.UiState
import com.udyneos.airftp.ui.components.AirFtpBottomNav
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
    Scaffold(bottomBar = { AirFtpBottomNav(selectedTab, onTabSelected) }) { padding ->
        Box(Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> LocalScreen(state = uiState, onAction = onAction)
                1 -> WifiScreen(state = uiState, onAction = onAction)
                2 -> FtpScreen(state = uiState, onAction = onAction)
                3 -> SettingsScreen(state = uiState, onAction = onAction)
            }
        }
    }
}