package com.example.portableai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.portableai.data.model.LogEntry
import com.example.portableai.data.model.LogLevel
import com.example.portableai.ui.MainViewModel
import com.example.portableai.ui.theme.AppColors
import com.example.portableai.ui.theme.JetBrainsMonoFontFamily
import com.example.portableai.ui.theme.portableColors

private enum class LogFilter(val label: String, val level: LogLevel?) {
    ALL("All", null),
    INFO("Info", LogLevel.INFO),
    WARN("Warnings", LogLevel.WARN),
    ERROR("Errors", LogLevel.ERROR)
}

@Composable
fun LogsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val palette = MaterialTheme.portableColors
    val clipboard = LocalClipboardManager.current
    val allLogs by viewModel.logs.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf(LogFilter.ALL) }

    val filtered = remember(allLogs, filter) {
        val reversed = allLogs.asReversed()
        if (filter.level == null) reversed else reversed.filter { it.level == filter.level }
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
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.text
                    )
                }
                Text(
                    text = "App Logs",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.text
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(viewModel.exportLogs()))
                        viewModel.emitSnackbar("All logs copied to clipboard.")
                    },
                    modifier = Modifier.testTag("copy_logs_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy all logs",
                        tint = palette.textM
                    )
                }
                IconButton(
                    onClick = { viewModel.clearLogs() },
                    modifier = Modifier.testTag("clear_logs_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Clear logs",
                        tint = palette.textD
                    )
                }
            }
            HorizontalDivider(color = palette.border, thickness = 0.5.dp)
        }

        // Filter bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogFilter.entries.forEach { item ->
                val selected = filter == item
                val chipColor = when (item) {
                    LogFilter.ERROR -> AppColors.Red
                    LogFilter.WARN -> AppColors.Orange
                    LogFilter.INFO -> AppColors.Green
                    LogFilter.ALL -> AppColors.Accent
                }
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
                        selectedContainerColor = chipColor,
                        selectedLabelColor = Color.White,
                        containerColor = palette.bgPanel,
                        labelColor = palette.textM
                    ),
                    border = BorderStroke(1.dp, if (selected) chipColor else palette.border)
                )
            }
        }

        // Log list
        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.Article,
                    contentDescription = null,
                    tint = palette.textD,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "No logs yet.", color = palette.textD, fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered) { entry ->
                    LogTile(entry)
                }
            }
        }

        // Bottom share banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.bgPanel)
                .navigationBarsPadding()
        ) {
            HorizontalDivider(color = palette.border, thickness = 0.5.dp)
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(viewModel.exportLogs()))
                        viewModel.emitSnackbar("Logs copied! Paste in Telegram or GitHub Issues to share.")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_logs_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Accent,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy Logs to Share", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun LogTile(entry: LogEntry) {
    val palette = MaterialTheme.portableColors
    val (levelColor, icon) = when (entry.level) {
        LogLevel.ERROR -> AppColors.Red to Icons.Rounded.ErrorOutline
        LogLevel.WARN -> AppColors.Orange to Icons.Rounded.WarningAmber
        LogLevel.INFO -> AppColors.Green to Icons.Outlined.Info
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(levelColor.copy(alpha = 0.05f))
            .border(1.dp, levelColor.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = entry.level.name, tint = levelColor, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.formattedTime(),
                    fontSize = 10.sp,
                    color = palette.textD,
                    fontFamily = JetBrainsMonoFontFamily
                )
                if (entry.source != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(levelColor.copy(alpha = 0.12f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = entry.source,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = levelColor
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = entry.message,
                fontSize = 12.sp,
                color = palette.text,
                lineHeight = 16.sp
            )
        }
    }
}
