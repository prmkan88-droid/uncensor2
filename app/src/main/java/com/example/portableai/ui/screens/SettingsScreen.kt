package com.example.portableai.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.portableai.service.BackgroundOptimizerService
import com.example.portableai.ui.MainViewModel
import com.example.portableai.ui.theme.AppColors
import com.example.portableai.ui.theme.portableColors
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    embedded: Boolean = false,
    onBack: (() -> Unit)? = null,
    onOpenApiEndpoints: () -> Unit,
    onOpenLogs: () -> Unit
) {
    val context = LocalContext.current
    val palette = MaterialTheme.portableColors
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val systemPrompt by viewModel.systemPrompt.collectAsStateWithLifecycle()
    val temperature by viewModel.temperature.collectAsStateWithLifecycle()
    val backendType by viewModel.backendType.collectAsStateWithLifecycle()
    val gpuLayers by viewModel.gpuLayers.collectAsStateWithLifecycle()
    val apiRunning by viewModel.apiIsRunning.collectAsStateWithLifecycle()
    val apiStarting by viewModel.apiIsStarting.collectAsStateWithLifecycle()
    val apiPort by viewModel.apiPort.collectAsStateWithLifecycle()
    val apiAllInterfaces by viewModel.apiAllInterfaces.collectAsStateWithLifecycle()
    val apiError by viewModel.apiErrorMessage.collectAsStateWithLifecycle()
    val isModelLoaded by viewModel.isModelLoaded.collectAsStateWithLifecycle()
    val isGenerating by viewModel.llmIsGenerating.collectAsStateWithLifecycle()

    var showManualHardware by remember { mutableStateOf(false) }
    var showDeleteAllChatsDialog by remember { mutableStateOf(false) }
    var portInput by remember(apiPort) { mutableStateOf(apiPort.toString()) }
    var deviceIp by remember { mutableStateOf<String?>(null) }

    val batteryOptDisabled = remember { BackgroundOptimizerService.isOptimizationDisabled(context) }

    LaunchedEffect(apiAllInterfaces, apiRunning) {
        deviceIp = if (apiAllInterfaces) viewModel.getDeviceIp() else null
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
                    text = "Settings",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.text
                )
            }
            HorizontalDivider(color = palette.border, thickness = 0.5.dp)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── Appearance ───────────────────────────────────────
            SectionHeader("Appearance")
            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.toggleTheme() }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        contentDescription = null,
                        tint = palette.textM
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dark Mode", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            if (isDarkMode) "Using dark theme" else "Using light theme",
                            color = palette.textD,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = { viewModel.toggleTheme() },
                        colors = SwitchDefaults.colors(checkedTrackColor = AppColors.Accent),
                        modifier = Modifier.testTag("dark_mode_switch")
                    )
                }
            }

            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { BackgroundOptimizerService.openBatterySettings(context) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Battery Optimization", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Disable to prevent background killing", color = palette.textD, fontSize = 12.sp)
                    }
                    if (batteryOptDisabled) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Disabled", tint = AppColors.Green, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Open settings", tint = AppColors.Orange, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Global System Prompt ─────────────────────────────
            SectionHeader("Global System Prompt")
            Text(
                text = "Applied to all new chats. Existing chats keep their own prompt.",
                fontSize = 12.sp,
                color = palette.textD
            )
            OutlinedTextField(
                value = systemPrompt,
                onValueChange = { viewModel.setGlobalSystemPrompt(it) },
                placeholder = { Text("e.g. You are a helpful assistant...", color = palette.textD) },
                minLines = 3,
                maxLines = 5,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppColors.Accent,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.bgInput,
                    unfocusedContainerColor = palette.bgInput,
                    focusedTextColor = palette.text,
                    unfocusedTextColor = palette.text
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_system_prompt_input")
            )
            TextButton(
                onClick = { viewModel.clearGlobalSystemPrompt() },
                colors = ButtonDefaults.textButtonColors(contentColor = AppColors.Red)
            ) {
                Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Clear Prompt", fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Temperature ──────────────────────────────────────
            SectionHeader("Temperature")
            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Thermostat, contentDescription = null, tint = palette.textM, modifier = Modifier.size(20.dp))
                    Slider(
                        value = temperature,
                        onValueChange = { viewModel.updateTemperature(it) },
                        valueRange = 0f..2f,
                        steps = 19,
                        colors = SliderDefaults.colors(
                            thumbColor = AppColors.Accent,
                            activeTrackColor = AppColors.Accent,
                            inactiveTrackColor = palette.border
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .testTag("temperature_slider")
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f", temperature),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Hardware Configuration ───────────────────────────
            SectionHeader("Hardware Configuration")
            val autoConfig = remember { viewModel.detectBestHardwareConfig() }
            val currentLabel = when (backendType) {
                "vulkan" -> "GPU (Vulkan) • $gpuLayers layers"
                "opencl" -> "GPU (OpenCL) • $gpuLayers layers"
                else -> "CPU Only"
            }

            SettingsCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AppColors.Accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Compute Device", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text("Current: $currentLabel", color = palette.textM, fontSize = 12.sp)
                    Button(
                        onClick = { viewModel.applyAutoHardwareConfig() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_recommended_hw_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = Color.White),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Apply Recommended Settings", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppColors.Accent.copy(alpha = 0.08f))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = AppColors.Accent, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(autoConfig.third, color = palette.textM, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showManualHardware = !showManualHardware }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (showManualHardware) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = palette.textM,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Manual Override", color = palette.textM, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }

                    AnimatedVisibility(visible = showManualHardware) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("CPU" to "cpu", "Vulkan" to "vulkan", "OpenCL" to "opencl").forEach { (label, value) ->
                                    val selected = backendType == value
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) AppColors.Accent else palette.bgInput)
                                            .border(1.dp, if (selected) AppColors.Accent else palette.border, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.setBackendType(value) }
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) Color.White else palette.text,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("GPU Layers", color = palette.text, fontSize = 14.sp)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.bgInput)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(gpuLayers.toString(), color = palette.text, fontWeight = FontWeight.Bold)
                                }
                            }
                            Slider(
                                value = gpuLayers.toFloat(),
                                onValueChange = { viewModel.setGpuLayers(it.toInt()) },
                                valueRange = 0f..99f,
                                enabled = backendType != "cpu",
                                colors = SliderDefaults.colors(
                                    thumbColor = AppColors.Accent,
                                    activeTrackColor = AppColors.Accent,
                                    inactiveTrackColor = palette.border
                                )
                            )
                            Text(
                                text = "If the app crashes when loading a model, reduce GPU layers or switch to CPU. Reload the model after changing settings.",
                                color = palette.textD,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Local API Server ─────────────────────────────────
            SectionHeader("Local API Server")
            Text(
                text = "Expose the loaded model to OpenAI-compatible local clients.",
                fontSize = 12.sp,
                color = palette.textD
            )
            val statusText = when {
                apiStarting -> "Starting"
                apiRunning && isModelLoaded && isGenerating -> "Busy"
                apiRunning && isModelLoaded -> "Running"
                apiRunning -> "No model loaded"
                else -> "Stopped"
            }
            val statusColor = when {
                apiRunning && isModelLoaded -> AppColors.Green
                apiRunning -> AppColors.Orange
                else -> palette.textD
            }
            val displayedBaseUrl = when {
                apiAllInterfaces && !deviceIp.isNullOrBlank() -> "http://$deviceIp:$apiPort/v1"
                apiAllInterfaces -> "http://<device-ip>:$apiPort/v1"
                else -> "http://127.0.0.1:$apiPort/v1"
            }

            SettingsCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Api,
                            contentDescription = null,
                            tint = if (apiRunning) AppColors.Accent else palette.textM
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Local API server", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("OpenAI base URL: $displayedBaseUrl", color = palette.textD, fontSize = 12.sp)
                        }
                        Switch(
                            checked = apiRunning,
                            enabled = !apiStarting,
                            onCheckedChange = { viewModel.toggleApiServer(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = AppColors.Accent),
                            modifier = Modifier.testTag("local_api_switch")
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow External Connections", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Listen on 0.0.0.0 instead of localhost", color = palette.textD, fontSize = 12.sp)
                        }
                        Switch(
                            checked = apiAllInterfaces,
                            enabled = !apiStarting,
                            onCheckedChange = { viewModel.setApiAllInterfaces(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = AppColors.Orange)
                        )
                    }

                    if (apiAllInterfaces) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppColors.Orange.copy(alpha = 0.1f))
                                .border(1.dp, AppColors.Orange.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AppColors.Orange, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Anyone on your network can access your loaded model.",
                                color = palette.text,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(statusColor.copy(alpha = 0.12f))
                                .border(1.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(statusText, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        SelectionContainer(modifier = Modifier.weight(1f)) {
                            Text(displayedBaseUrl, color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = portInput,
                            onValueChange = { portInput = it.filter(Char::isDigit).take(5) },
                            label = { Text("Port") },
                            supportingText = { Text("Use API key \"local\" in clients that require one.") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    portInput.toIntOrNull()?.let { viewModel.setApiPort(it) }
                                        ?: viewModel.emitSnackbar("Choose a port from 1024 to 65535.")
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AppColors.Accent,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.bgInput,
                                unfocusedContainerColor = palette.bgInput,
                                focusedTextColor = palette.text,
                                unfocusedTextColor = palette.text
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                portInput.toIntOrNull()?.let { viewModel.setApiPort(it) }
                                    ?: viewModel.emitSnackbar("Choose a port from 1024 to 65535.")
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = Color.White)
                        ) {
                            Text("Save")
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenApiEndpoints,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_api_endpoints_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.border),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.text)
                    ) {
                        Icon(Icons.Rounded.Api, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sample Endpoints & Testing")
                    }

                    if (apiError.isNotEmpty()) {
                        Text(apiError, color = AppColors.Red, fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Storage ──────────────────────────────────────────
            SectionHeader("Storage")
            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = palette.textM, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = viewModel.container.modelManager.modelsDir,
                        fontSize = 13.sp,
                        color = palette.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Danger Zone ──────────────────────────────────────
            SectionHeader("Danger Zone")
            OutlinedButton(
                onClick = { showDeleteAllChatsDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delete_all_chats_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AppColors.Red),
                contentPadding = PaddingValues(vertical = 14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Red)
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete All Chats", fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }

            OutlinedButton(
                onClick = { viewModel.clearCache() },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clear_cache_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.border),
                contentPadding = PaddingValues(vertical = 14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.text)
            ) {
                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Clear Temporary Cache", fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── About ────────────────────────────────────────────
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Uncensored Local AI v2.0.0",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textM
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Kotlin + Jetpack Compose · Ready for llama.cpp JNI",
                    fontSize = 11.sp,
                    color = palette.textD
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Debugging ────────────────────────────────────────
            SectionHeader("Debugging")
            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenLogs)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("open_logs_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppColors.Orange.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Article, contentDescription = null, tint = AppColors.Orange, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("App Logs", color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("View logs, errors & copy to share", color = palette.textD, fontSize = 12.sp)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = palette.textD, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDeleteAllChatsDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllChatsDialog = false },
            containerColor = palette.bgPanel,
            title = { Text("Delete All Chats?", color = palette.text) },
            text = { Text("This cannot be undone.", color = palette.textM) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAllChats()
                        showDeleteAllChatsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Red)
                ) {
                    Text("Delete All", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllChatsDialog = false }) {
                    Text("Cancel", color = palette.textD)
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(text: String) {
    val palette = MaterialTheme.portableColors
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.textM,
        letterSpacing = 0.3.sp,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val palette = MaterialTheme.portableColors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bgPanel)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
    ) {
        content()
    }
}
