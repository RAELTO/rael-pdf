package com.rael.pdfreadereditor.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.rael.pdfreadereditor.navigation.AppRoute

@Composable
fun AppBottomBar(
    currentRoute: String?,
    onLibraryClick: () -> Unit,
    onToolsClick: () -> Unit
) {
    NavigationBar {
        NavigationBarItem(
            selected = currentRoute == AppRoute.LIBRARY,
            onClick = onLibraryClick,
            icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
            label = { Text("Biblioteca") }
        )
        NavigationBarItem(
            selected = currentRoute == AppRoute.TOOLS,
            onClick = onToolsClick,
            icon = { Icon(Icons.Outlined.Tune, contentDescription = null) },
            label = { Text("Herramientas") }
        )
    }
}
