package com.example.portableai.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.portableai.data.model.AiModelInfo
import com.example.portableai.ui.MainViewModel
import com.example.portableai.ui.components.ModelCard
import com.example.portableai.ui.theme.AppColors
import com.example.portableai.ui.theme.portableColors

private enum class ModelFilter(val label: String) {
    ALL("All"),
    DOWNLOADED("Downloaded"),
    UNCENSORED("Uncensored"),
    CUSTOM("Custom")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelLibraryScreen(
    viewModel: MainViewModel,
    embedded: Boolean = false,
    onBack: (() -> Unit)? = null
) {
    val palette = MaterialTheme.portableColors
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val downloaded by viewModel.downloadedModels.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val selectedFilename by viewModel.selectedModelFilename.collectAsStateWithLifecycle()
    val loadingFilename by viewModel.loadingModelFilename.collectAsStateWithLifecycle()
    val isLoaded by viewModel.isModelLoaded.collectAsStateWithLifecycle()
    val loadingMsg by viewModel.llmLoadingStatusMsg.collectAsStateWithLifecycle()
    val loadingProgress by viewModel.llmLoadingProgress.collectAsStateWithLifecycle()

    var filter by remember { mutableStateOf(ModelFilter.ALL) }
    var showImportSheet by remember { mutableStateOf(false) }
    var showAddUrlDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<AiModelInfo?>(null) }
    var pendingRemoveCustom by remember { mutableStateOf<AiModelInfo?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importModelFromUri(uri)
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) viewModel.importFromDirectoryUri(uri)
    }

    val filteredModels = remember(catalog, downloaded, filter, selectedFilename) {
        val base = when (filter) {
            ModelFilter.DOWNLOADED -> catalog.filter { downloaded.contains(it.filename) }
            ModelFilter.UNCENSORED -> catalog.filter { it.isUncensored }
            ModelFilter.CUSTOM -> catalog.filter { it.isCustom }
            ModelFilter.ALL -> catalog
        }
        if (selectedFilename != null) {
            base.sortedByDescending { it.filename == selectedFilename }
        } else base
    }

    val uncatalogedFiles = remember(catalog, downloaded, filter) {
        if (filter == ModelFilter.ALL || filter == ModelFilter.DOWNLOADED) {
            downloaded.filter { fname -> catalog.none { it.filename == fname } }
        } else emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        // Top bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.bg)
                .then(if (!embedded) Modifier.statusBarsPadding() else Modifier)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!embedded && onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.text
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Text(
                    text = "Models",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.text
                )
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = { showImportSheet = true },
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .testTag("import_model_button"),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Accent,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Import", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            HorizontalDivider(color = palette.border, thickness = 0.5.dp)
        }

        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModelFilter.entries.forEach { item ->
                val selected = filter == item
                FilterChip(
                    selected = selected,
                    onClick = { filter = item },
                    label = {
                        Text(
                            text = item.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AppColors.Accent,
                        selectedLabelColor = Color.White,
                        containerColor = palette.bgPanel,
                        labelColor = palette.textM
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (selected) AppColors.Accent else palette.border
                    ),
                    modifier = Modifier.testTag("model_filter_${item.name.lowercase()}")
                )
            }
        }

        // Body
        if (catalog.isEmpty()) {
            EmptyState(Icons.Outlined.Widgets, "No models in catalog.", palette.textD, Modifier.weight(1f))
        } else if (filteredModels.isEmpty() && uncatalogedFiles.isEmpty()) {
            EmptyState(Icons.Rounded.FilterListOff, "No models match this filter.", palette.textD, Modifier.weight(1f))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(fromStartEnd = 16.dp, top = 8.dp, bottom = 24.dp)
            ) {
                items(uncatalogedFiles, key = { "local_$it" }) { filename ->
                    LocalFileCard(
                        filename = filename,
                        onLoad = { viewModel.loadModel(filename) }
                    )
                }

                item {
                    val prefix = if (filter == ModelFilter.ALL) "Available" else filter.label
                    Text(
                        text = "$prefix Models (${filteredModels.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textM,
                        letterSpacing = 0.3.sp,
                        modifier = Modifier.padding(bottom = 12.dp, top = 4.dp)
                    )
                }

                items(filteredModels, key = { it.id }) { model ->
                    val dlState = activeDownloads[model.filename]
                    ModelCard(
                        model = model,
                        isDownloaded = downloaded.contains(model.filename),
                        isCurrentlyDownloading = dlState?.isActive == true,
                        downloadState = dlState,
                        isLoaded = selectedFilename == model.filename && isLoaded,
                        isLoadingModel = loadingFilename == model.filename,
                        loadingStatusMsg = loadingMsg,
                        loadingProgress = loadingProgress,
                        onDownload = { viewModel.downloadModel(model) },
                        onCancelDownload = { viewModel.cancelDownload(model.filename) },
                        onLoad = { viewModel.loadModel(model.filename) },
                        onDelete = { pendingDelete = model },
                        onRemoveCustom = if (model.isCustom) {
                            { pendingRemoveCustom = model }
                        } else null,
                        onCancelLoad = { viewModel.cancelLoadModel() },
                        onUnload = { viewModel.unloadCurrentModel() }
                    )
                }
            }
        }
    }

    if (showImportSheet) {
        ModalBottomSheet(
            onDismissRequest = { showImportSheet = false },
            containerColor = palette.bg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Import Model",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.text,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(modifier = Modifier.height(16.dp))
                ImportTile(
                    icon = Icons.Rounded.FileOpen,
                    color = AppColors.AccentHi,
                    title = "Import .gguf File",
                    subtitle = "Select a single model file",
                    onClick = {
                        showImportSheet = false
                        filePickerLauncher.launch(arrayOf("*/*"))
                    }
                )
                ImportTile(
                    icon = Icons.Rounded.FolderOpen,
                    color = AppColors.Green,
                    title = "Import from Folder",
                    subtitle = "Scan folder for .gguf files",
                    onClick = {
                        showImportSheet = false
                        folderPickerLauncher.launch(null)
                    }
                )
                ImportTile(
                    icon = Icons.Rounded.Link,
                    color = AppColors.Orange,
                    title = "Add from URL",
                    subtitle = "Download a .gguf model from a URL",
                    onClick = {
                        showImportSheet = false
                        showAddUrlDialog = true
                    }
                )
            }
        }
    }

    if (showAddUrlDialog) {
        AddUrlDialog(
            onDismiss = { showAddUrlDialog = false },
            onAdd = { name, url ->
                showAddUrlDialog = false
                viewModel.addCustomUrlModel(name, url)
            },
            onError = { msg -> viewModel.emitSnackbar(msg) }
        )
    }

    pendingDelete?.let { model ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = palette.bgPanel,
            title = { Text("Delete Model File", color = palette.text) },
            text = { Text("Delete ${model.name}? (${model.sizeGb} GB will be freed)", color = palette.textM) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteModel(model.filename)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Red)
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = palette.textD)
                }
            }
        )
    }

    pendingRemoveCustom?.let { model ->
        AlertDialog(
            onDismissRequest = { pendingRemoveCustom = null },
            containerColor = palette.bgPanel,
            title = { Text("Remove Custom Model", color = palette.text) },
            text = {
                Text(
                    "Remove \"${model.name}\" from your library?\nThis will also delete the downloaded file if any.",
                    color = palette.textM
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCustomModel(model)
                        pendingRemoveCustom = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Red)
                ) {
                    Text("Remove", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveCustom = null }) {
                    Text("Cancel", color = palette.textD)
                }
            }
        )
    }
}

private fun PaddingValues(
    fromStartEnd: androidx.compose.ui.unit.Dp,
    top: androidx.compose.ui.unit.Dp,
    bottom: androidx.compose.ui.unit.Dp
) = PaddingValues(start = fromStartEnd, end = fromStartEnd, top = top, bottom = bottom)

@Composable
private fun EmptyState(icon: ImageVector, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(44.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = label, color = color, fontSize = 14.sp)
    }
}

@Composable
private fun LocalFileCard(filename: String, onLoad: () -> Unit) {
    val palette = MaterialTheme.portableColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bgPanel)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Description, contentDescription = null, tint = palette.textM, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = filename,
            fontSize = 13.sp,
            color = palette.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Button(
            onClick = onLoad,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Green, contentColor = Color.White),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text("Load", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ImportTile(
    icon: ImageVector,
    color: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = MaterialTheme.portableColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = palette.textD, fontSize = 12.sp)
        }
    }
}

@Composable
private fun AddUrlDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit,
    onError: (String) -> Unit
) {
    val palette = MaterialTheme.portableColors
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgPanel,
        title = { Text("Add Model from URL", color = palette.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Model Name") },
                    placeholder = { Text("e.g. Mistral 7B Uncensored") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.Accent,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.bgInput,
                        unfocusedContainerColor = palette.bgInput,
                        focusedTextColor = palette.text,
                        unfocusedTextColor = palette.text
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_model_name_input")
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Download URL") },
                    placeholder = { Text("https://huggingface.co/.../model.gguf") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.Accent,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.bgInput,
                        unfocusedContainerColor = palette.bgInput,
                        focusedTextColor = palette.text,
                        unfocusedTextColor = palette.text
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_model_url_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedUrl = url.trim()
                    when {
                        trimmedName.isEmpty() || trimmedUrl.isEmpty() ->
                            onError("Please enter both name and URL.")
                        !trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://") ->
                            onError("URL must start with http:// or https://")
                        else -> onAdd(trimmedName, trimmedUrl)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent)
            ) {
                Text("Add Model", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textD)
            }
        }
    )
}
