package com.udyneos.airftp.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun AirFtpBottomNav(selectedTab: Int, onSelect: (Int) -> Unit) {
    val items = listOf("Lokal", "Wi-Fi", "FTP", "Pengaturan")
    val icons = listOf(Icons.Filled.Home, Icons.Filled.Share, Icons.Filled.Menu, Icons.Filled.Settings)
    NavigationBar {
        items.forEachIndexed { i, label ->
            NavigationBarItem(
                selected = selectedTab == i,
                onClick = { onSelect(i) },
                icon = { Icon(icons[i], contentDescription = label) },
                label = { Text(label) }
            )
        }
    }
}