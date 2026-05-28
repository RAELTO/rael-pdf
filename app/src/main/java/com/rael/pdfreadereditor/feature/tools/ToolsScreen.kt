package com.rael.pdfreadereditor.feature.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CallMerge
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.rael.pdfreadereditor.navigation.AppRoute
import com.rael.pdfreadereditor.ui.components.AppBottomBar

private data class ToolItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(
    onNavigateToLibrary: () -> Unit,
    onMerge: () -> Unit,
    onOrganize: () -> Unit,
    onSplit: () -> Unit,
    onWatermark: () -> Unit,
    onPageNumber: () -> Unit,
    onProtect: () -> Unit,
    onExtractText: () -> Unit,
    onPdfToImage: () -> Unit,
    onImageToPdf: () -> Unit,
    onCompress: () -> Unit,
    onSignature: () -> Unit,
    onHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tools = listOf(
        ToolItem("Unir PDFs", "Combina varios PDFs en uno", Icons.Outlined.CallMerge, onMerge),
        ToolItem("Organizar páginas", "Reordena, rota y elimina páginas", Icons.Outlined.ViewList, onOrganize),
        ToolItem("Extraer páginas", "Guarda un rango de páginas", Icons.Outlined.ContentCut, onSplit),
        ToolItem("Marca de agua", "Añade texto sobre cada página", Icons.Outlined.WaterDrop, onWatermark),
        ToolItem("Numerar páginas", "Inserta número en cada página", Icons.Outlined.Numbers, onPageNumber),
        ToolItem("Proteger / Desbloquear", "Cifra o descifra con contraseña", Icons.Outlined.Lock, onProtect),
        ToolItem("Extraer texto", "Copia el texto del PDF", Icons.Outlined.Description, onExtractText),
        ToolItem("PDF a imágenes", "Exporta páginas como JPEG en ZIP", Icons.Outlined.Image, onPdfToImage),
        ToolItem("Imágenes a PDF", "Convierte fotos en un PDF", Icons.Outlined.FileOpen, onImageToPdf),
        ToolItem("Comprimir PDF", "Reduce el tamaño del archivo", Icons.Outlined.Compress, onCompress),
        ToolItem("Firma simple", "Añade una firma dibujada al PDF", Icons.Outlined.Draw, onSignature),
    )

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Herramientas") },
                actions = {
                    IconButton(onClick = onHistory) {
                        Icon(Icons.Outlined.History, contentDescription = "Historial")
                    }
                }
            )
        },
        bottomBar = {
            AppBottomBar(
                currentRoute = AppRoute.TOOLS,
                onLibraryClick = onNavigateToLibrary,
                onToolsClick = {}
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
                start = 16.dp,
                end = 16.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(tools) { tool ->
                ToolCard(tool)
            }
        }
    }
}

@Composable
private fun ToolCard(tool: ToolItem) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = tool.onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = tool.icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            Text(tool.title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                text = tool.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
