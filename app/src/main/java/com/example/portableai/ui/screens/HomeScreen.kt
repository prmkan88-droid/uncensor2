package com.example.portableai.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.ViewSidebar
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Eject
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.portableai.data.model.ChatModel
import com.example.portableai.ui.MainViewModel
import com.example.portableai.ui.components.ChatBubble
import com.example.portableai.ui.components.ChatSidebar
import com.example.portableai.ui.components.TypingIndicator
import com.example.portableai.ui.theme.AppColors
import com.example.portableai.ui.theme.portableColors
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenModels: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenApiEndpoints: () -> Unit,
    onOpenLogs: () -> Unit
) {
    val palette = MaterialTheme.portableColors
    val chats by viewModel.chats.collectAsStateWithLifecycle()
    val activeChatId by viewModel.activeChatId.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val selectedFilename by viewModel.selectedModelFilename.collectAsStateWithLifecycle()
    val loadingFilename by viewModel.loadingModelFilename.collectAsStateWithLifecycle()
    val isLoaded by viewModel.isModelLoaded.collectAsStateWithLifecycle()
    val isLoadingModel by viewModel.isLoadingModel.collectAsStateWithLifecycle()
    val loadingProgress by viewModel.llmLoadingProgress.collectAsStateWithLifecycle()
    val loadingMsg by viewModel.llmLoadingStatusMsg.collectAsStateWithLifecycle()
    val tokensPerSecond by viewModel.tokensPerSecond.collectAsStateWithLifecycle()
    val lastSpeed by viewModel.lastGenerationSpeed.collectAsStateWithLifecycle()
    val downloaded by viewModel.downloadedModels.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()

    val activeChat = remember(chats, activeChatId) {
        activeChatId?.let { id -> chats.firstOrNull { it.id == id } }
    }

    var mobileTab by remember { mutableIntStateOf(0) }
    var desktopSidebarOpen by remember { mutableStateOf(true) }
    var showModelPicker by remember { mutableStateOf(false) }
    var inputText by remember { mutableStateOf("") }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        val isWide = maxWidth >= 768.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                AnimatedVisibility(visible = desktopSidebarOpen) {
                    Row {
                        ChatSidebar(
                            chats = chats,
                            activeChatId = activeChatId,
                            onNewChat = { viewModel.newChat() },
                            onSelectChat = { viewModel.switchChat(it) },
                            onDeleteChat = { viewModel.deleteChat(it) },
                            modifier = Modifier
                                .width(260.dp)
                                .fillMaxHeight()
                                .background(palette.bgSidebar)
                        )
                        VerticalDivider(color = palette.border, thickness = 0.5.dp)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .imePadding()
                ) {
                    DesktopTopBar(
                        sidebarOpen = desktopSidebarOpen,
                        onToggleSidebar = { desktopSidebarOpen = !desktopSidebarOpen },
                        modelLabel = resolveModelLabel(selectedFilename, isLoaded, isLoadingModel, viewModel),
                        isLoaded = isLoaded,
                        isLoadingModel = isLoadingModel,
                        loadingProgress = loadingProgress,
                        isGenerating = isGenerating,
                        tokensPerSecond = tokensPerSecond,
                        isDarkMode = isDarkMode,
                        onOpenModels = onOpenModels,
                        onUnload = { viewModel.unloadCurrentModel() },
                        onToggleTheme = { viewModel.toggleTheme() },
                        onOpenSettings = onOpenSettings
                    )

                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        ChatArea(
                            activeChat = activeChat,
                            isLoaded = isLoaded,
                            isGenerating = isGenerating,
                            speed = if (isGenerating) tokensPerSecond else lastSpeed,
                            inputText = inputText,
                            onInputChange = { inputText = it },
                            onSend = {
                                val text = inputText.trim()
                                if (text.isNotEmpty()) {
                                    inputText = ""
                                    viewModel.sendMessage(text)
                                }
                            },
                            onStop = { viewModel.stopGeneration() },
                            onCopied = { viewModel.emitSnackbar("Copied to clipboard") },
                            compact = false,
                            modifier = Modifier
                                .widthIn(max = 800.dp)
                                .fillMaxSize()
                        )
                    }
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = palette.bg,
                        drawerContentColor = palette.text
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 12.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AppColors.AccentGradient),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Chat History",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.text,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        viewModel.newChat()
                                        scope.launch { drawerState.close() }
                                    }
                                ) {
                                    Icon(Icons.Rounded.EditNote, contentDescription = "New Chat", tint = palette.textM)
                                }
                            }
                            HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                            ChatSidebar(
                                chats = chats,
                                activeChatId = activeChatId,
                                onNewChat = {
                                    viewModel.newChat()
                                    scope.launch { drawerState.close() }
                                },
                                onSelectChat = { id ->
                                    viewModel.switchChat(id)
                                    scope.launch { drawerState.close() }
                                },
                                onDeleteChat = { viewModel.deleteChat(it) },
                                showNewChatButton = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            ) {
                Scaffold(
                    containerColor = palette.bg,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.bg)
                        ) {
                            HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                            NavigationBar(
                                containerColor = palette.bg,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                NavigationBarItem(
                                    selected = mobileTab == 0,
                                    onClick = { mobileTab = 0 },
                                    icon = {
                                        Icon(
                                            if (mobileTab == 0) Icons.Rounded.Chat else Icons.Outlined.Chat,
                                            contentDescription = "Chat"
                                        )
                                    },
                                    label = { Text("Chat") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AppColors.Accent,
                                        selectedTextColor = AppColors.Accent,
                                        indicatorColor = AppColors.Accent.copy(alpha = 0.15f),
                                        unselectedIconColor = palette.textM,
                                        unselectedTextColor = palette.textM
                                    ),
                                    modifier = Modifier.testTag("nav_tab_chat")
                                )
                                NavigationBarItem(
                                    selected = mobileTab == 1,
                                    onClick = { mobileTab = 1 },
                                    icon = {
                                        Icon(
                                            if (mobileTab == 1) Icons.Rounded.Widgets else Icons.Outlined.Widgets,
                                            contentDescription = "Models"
                                        )
                                    },
                                    label = { Text("Models") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AppColors.Accent,
                                        selectedTextColor = AppColors.Accent,
                                        indicatorColor = AppColors.Accent.copy(alpha = 0.15f),
                                        unselectedIconColor = palette.textM,
                                        unselectedTextColor = palette.textM
                                    ),
                                    modifier = Modifier.testTag("nav_tab_models")
                                )
                                NavigationBarItem(
                                    selected = mobileTab == 2,
                                    onClick = { mobileTab = 2 },
                                    icon = {
                                        Icon(
                                            if (mobileTab == 2) Icons.Rounded.Settings else Icons.Outlined.Settings,
                                            contentDescription = "Settings"
                                        )
                                    },
                                    label = { Text("Settings") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AppColors.Accent,
                                        selectedTextColor = AppColors.Accent,
                                        indicatorColor = AppColors.Accent.copy(alpha = 0.15f),
                                        unselectedIconColor = palette.textM,
                                        unselectedTextColor = palette.textM
                                    ),
                                    modifier = Modifier.testTag("nav_tab_settings")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .statusBarsPadding()
                    ) {
                        when (mobileTab) {
                            0 -> Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .imePadding()
                            ) {
                                MobileTopBar(
                                    modelLabel = resolveModelLabel(selectedFilename, isLoaded, isLoadingModel, viewModel),
                                    isLoaded = isLoaded,
                                    isLoadingModel = isLoadingModel,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    onPickModel = {
                                        if (downloaded.isEmpty()) {
                                            mobileTab = 1
                                        } else {
                                            showModelPicker = true
                                        }
                                    },
                                    onNewChat = { viewModel.newChat() }
                                )

                                if (isLoadingModel) {
                                    val pct = (loadingProgress * 100f).toInt().coerceIn(0, 100)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(AppColors.Orange.copy(alpha = 0.1f))
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = AppColors.Orange
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = loadingMsg.ifEmpty { "Loading model..." },
                                                fontSize = 12.sp,
                                                color = palette.text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "$pct%",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AppColors.Orange
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { loadingProgress.coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                            color = AppColors.Orange,
                                            trackColor = palette.border
                                        )
                                    }
                                    HorizontalDivider(color = AppColors.Orange.copy(alpha = 0.3f), thickness = 1.dp)
                                }

                                ChatArea(
                                    activeChat = activeChat,
                                    isLoaded = isLoaded,
                                    isGenerating = isGenerating,
                                    speed = if (isGenerating) tokensPerSecond else lastSpeed,
                                    inputText = inputText,
                                    onInputChange = { inputText = it },
                                    onSend = {
                                        val text = inputText.trim()
                                        if (text.isNotEmpty()) {
                                            inputText = ""
                                            viewModel.sendMessage(text)
                                        }
                                    },
                                    onStop = { viewModel.stopGeneration() },
                                    onCopied = { viewModel.emitSnackbar("Copied to clipboard") },
                                    compact = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            1 -> ModelLibraryScreen(
                                viewModel = viewModel,
                                embedded = true
                            )
                            2 -> SettingsScreen(
                                viewModel = viewModel,
                                embedded = true,
                                onOpenApiEndpoints = onOpenApiEndpoints,
                                onOpenLogs = onOpenLogs
                            )
                        }
                    }
                }
            }
        }
    }

    if (showModelPicker) {
        ModalBottomSheet(
            onDismissRequest = { showModelPicker = false },
            containerColor = palette.bg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select Model",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.text,
                        modifier = Modifier.weight(1f)
                    )
                    if (isLoaded) {
                        TextButton(
                            onClick = {
                                viewModel.unloadCurrentModel()
                                showModelPicker = false
                            }
                        ) {
                            Icon(Icons.Rounded.Eject, contentDescription = null, tint = AppColors.Orange, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Unload", color = AppColors.Orange, fontSize = 13.sp)
                        }
                    }
                    TextButton(
                        onClick = {
                            showModelPicker = false
                            mobileTab = 1
                        }
                    ) {
                        Text("Browse All", color = AppColors.Accent, fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                downloaded.forEach { filename ->
                    val info = viewModel.getModelInfo(filename)
                    val isActive = selectedFilename == filename && isLoaded
                    val isItemLoading = loadingFilename == filename
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showModelPicker = false
                                if (!isActive && !isItemLoading) {
                                    viewModel.loadModel(filename)
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isActive -> AppColors.Green.copy(alpha = 0.15f)
                                        isItemLoading -> AppColors.Orange.copy(alpha = 0.15f)
                                        else -> palette.bgHover
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isItemLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = AppColors.Orange
                                )
                            } else {
                                Icon(
                                    imageVector = if (isActive) Icons.Rounded.Check else Icons.Outlined.SmartToy,
                                    contentDescription = null,
                                    tint = if (isActive) AppColors.Green else palette.textM,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = info?.name ?: filename,
                                fontSize = 14.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                color = palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (info != null) {
                                Text(
                                    text = "${info.sizeGb} GB • Min ${info.minRamGb} GB RAM",
                                    fontSize = 11.sp,
                                    color = palette.textD
                                )
                            }
                        }
                        if (isActive) {
                            Text("Active", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AppColors.Green)
                        } else if (isItemLoading) {
                            Text("Loading...", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AppColors.Orange)
                        }
                    }
                }
            }
        }
    }
}

private fun resolveModelLabel(
    selectedFilename: String?,
    isLoaded: Boolean,
    isLoadingModel: Boolean,
    viewModel: MainViewModel
): String {
    if (isLoadingModel) return "Loading..."
    if (!isLoaded) return "No model selected"
    val info = selectedFilename?.let { viewModel.getModelInfo(it) }
    return info?.name ?: selectedFilename ?: "Model"
}

@Composable
private fun MobileTopBar(
    modelLabel: String,
    isLoaded: Boolean,
    isLoadingModel: Boolean,
    onOpenDrawer: () -> Unit,
    onPickModel: () -> Unit,
    onNewChat: () -> Unit
) {
    val palette = MaterialTheme.portableColors
    Column(modifier = Modifier.fillMaxWidth().background(palette.bg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier.testTag("open_drawer_button")
            ) {
                Icon(Icons.Rounded.Menu, contentDescription = "Chat History", tint = palette.textM)
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onPickModel)
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("model_selector_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isLoadingModel -> AppColors.Orange
                                    isLoaded -> AppColors.Green
                                    else -> AppColors.Red
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = modelLabel,
                        fontSize = 14.sp,
                        fontWeight = if (isLoaded) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isLoaded) palette.text else palette.textD,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 200.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Select model",
                        tint = palette.textM,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = onNewChat,
                modifier = Modifier.testTag("mobile_new_chat_button")
            ) {
                Icon(Icons.Rounded.EditNote, contentDescription = "New Chat", tint = palette.textM)
            }
        }
        HorizontalDivider(color = palette.border, thickness = 0.5.dp)
    }
}

@Composable
private fun DesktopTopBar(
    sidebarOpen: Boolean,
    onToggleSidebar: () -> Unit,
    modelLabel: String,
    isLoaded: Boolean,
    isLoadingModel: Boolean,
    loadingProgress: Float,
    isGenerating: Boolean,
    tokensPerSecond: Double,
    isDarkMode: Boolean,
    onOpenModels: () -> Unit,
    onUnload: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = MaterialTheme.portableColors
    Column(modifier = Modifier.fillMaxWidth().background(palette.bg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleSidebar) {
                Icon(
                    imageVector = if (sidebarOpen) Icons.Rounded.ViewSidebar else Icons.Outlined.ViewSidebar,
                    contentDescription = "Toggle sidebar",
                    tint = palette.textM
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.bgHover.copy(alpha = 0.5f))
                    .clickable(onClick = onOpenModels)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (modelLabel == "No model selected") "Select Model" else modelLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.text
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = palette.textM, modifier = Modifier.size(18.dp))
            }

            Spacer(modifier = Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isLoadingModel -> AppColors.Orange
                            isLoaded -> AppColors.Green
                            else -> AppColors.Red
                        }
                    )
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = when {
                    isLoadingModel -> "Loading... ${(loadingProgress * 100f).toInt()}%"
                    isLoaded -> "Ready"
                    else -> "No Model"
                },
                fontSize = 12.sp,
                color = palette.textD
            )
            if (isLoaded && !isLoadingModel) {
                TextButton(onClick = onUnload) {
                    Icon(Icons.Rounded.Eject, contentDescription = "Unload", tint = AppColors.Orange, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Unload", fontSize = 11.sp, color = palette.textD)
                }
            }
            if (isGenerating) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = String.format(Locale.US, "%.1f t/s", tokensPerSecond),
                    fontSize = 12.sp,
                    color = palette.textM
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = onToggleTheme) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = "Toggle theme",
                    tint = palette.textM
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = palette.textM)
            }
        }
        HorizontalDivider(color = palette.border, thickness = 0.5.dp)
    }
}

@Composable
private fun ChatArea(
    activeChat: ChatModel?,
    isLoaded: Boolean,
    isGenerating: Boolean,
    speed: Double,
    inputText: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onCopied: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = MaterialTheme.portableColors
    val listState = rememberLazyListState()

    val messages = activeChat?.messages.orEmpty()
    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (messages.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(AppColors.AccentGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "How can I help you?",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isLoaded) {
                        "Type a message below to get started."
                    } else {
                        "Select a model first to begin chatting."
                    },
                    fontSize = 14.sp,
                    color = palette.textM,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                itemsIndexed(messages, key = { idx, msg -> "${activeChat?.id}_${idx}_${msg.timestampMillis}" }) { idx, msg ->
                    val isLastAi = msg.isAssistant && idx == messages.lastIndex
                    ChatBubble(
                        message = msg,
                        showSpeed = isLastAi,
                        speedTokensPerSec = speed,
                        compact = compact,
                        onCopied = onCopied
                    )
                }
                if (isGenerating) {
                    item(key = "typing_indicator") {
                        TypingIndicator()
                    }
                }
            }
        }

        // Input area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.bgInput)
                    .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                    .padding(start = 20.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp)
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = "Ask anything...",
                            color = palette.textD,
                            fontSize = 15.sp
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputChange,
                        textStyle = TextStyle(
                            color = palette.text,
                            fontSize = 15.sp,
                            lineHeight = 21.sp
                        ),
                        maxLines = 5,
                        cursorBrush = SolidColor(AppColors.Accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_input_field")
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                    onClick = if (isGenerating) onStop else onSend,
                    modifier = Modifier.testTag(if (isGenerating) "stop_button" else "send_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isGenerating) AppColors.Red else AppColors.Accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isGenerating) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward,
                            contentDescription = if (isGenerating) "Stop" else "Send",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
