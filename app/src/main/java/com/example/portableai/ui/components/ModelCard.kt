package com.example.portableai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.Eject
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.portableai.data.model.AiModelInfo
import com.example.portableai.data.model.DownloadState
import com.example.portableai.ui.theme.AppColors
import com.example.portableai.ui.theme.portableColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelCard(
    model: AiModelInfo,
    isDownloaded: Boolean,
    isCurrentlyDownloading: Boolean,
    downloadState: DownloadState?,
    isLoaded: Boolean,
    isLoadingModel: Boolean,
    loadingStatusMsg: String,
    loadingProgress: Float,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onLoad: () -> Unit,
    onDelete: () -> Unit,
    onRemoveCustom: (() -> Unit)? = null,
    onCancelLoad: (() -> Unit)? = null,
    onUnload: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = MaterialTheme.portableColors
    val borderColor = when {
        isLoaded -> AppColors.Accent.copy(alpha = 0.5f)
        isLoadingModel -> AppColors.Orange.copy(alpha = 0.5f)
        isCurrentlyDownloading -> AppColors.Orange.copy(alpha = 0.4f)
        else -> palette.border
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isLoaded) AppColors.Accent.copy(alpha = 0.05f) else palette.bgPanel)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LabelBadge(model.label, model.isUncensored, model.isCustom)
            if (model.badge.isNotEmpty()) {
                AccentBadge(model.badge)
            }
            if (isLoaded) {
                StatusBadge("LOADED", AppColors.Green, Icons.Rounded.CheckCircle)
            }
            if (isLoadingModel) {
                StatusBadge("LOADING", AppColors.Orange, Icons.Rounded.HourglassTop)
            }
            if (isCurrentlyDownloading) {
                StatusBadge("DOWNLOADING", AppColors.Orange, Icons.Rounded.Downloading)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = model.name,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.text
        )

        Spacer(modifier = Modifier.height(6.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MetaItem(Icons.Rounded.Storage, "${model.sizeGb} GB", palette.textD, palette.textM)
            MetaItem(Icons.Rounded.Memory, "Min ${model.minRamGb} GB RAM", palette.textD, palette.textM)
            if (isDownloaded && !isCurrentlyDownloading) {
                MetaItem(Icons.Rounded.CheckCircle, "Downloaded", AppColors.Green, AppColors.Green)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoadingModel) {
            val pct = (loadingProgress * 100f).toInt().coerceIn(0, 100)
            LinearProgressIndicator(
                progress = { loadingProgress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = AppColors.Orange,
                trackColor = palette.border
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(AppColors.Orange.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "$pct%",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.Orange
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = loadingStatusMsg.ifEmpty { "Loading..." },
                    fontSize = 12.sp,
                    color = palette.textM,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onCancelLoad != null) {
                    TextButton(
                        onClick = onCancelLoad,
                        colors = ButtonDefaults.textButtonColors(contentColor = AppColors.Red)
                    ) {
                        Icon(Icons.Outlined.StopCircle, contentDescription = "Stop loading", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Stop", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else if (isCurrentlyDownloading && downloadState != null) {
            LinearProgressIndicator(
                progress = { downloadState.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = AppColors.Accent,
                trackColor = palette.border
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = String.format(Locale.US, "%.1f%%", downloadState.percent),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.AccentHi
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(AppColors.Accent.copy(alpha = 0.1f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = downloadState.speedStr,
                        fontSize = 11.sp,
                        color = AppColors.AccentHi
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = onCancelDownload,
                    colors = ButtonDefaults.textButtonColors(contentColor = AppColors.Red)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel download", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Cancel", fontSize = 11.sp)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${downloadState.downloadedStr} / ${downloadState.totalStr}",
                    fontSize = 11.sp,
                    color = palette.textM
                )
                Text(
                    text = "${downloadState.remainingStr} left",
                    fontSize = 11.sp,
                    color = palette.textD
                )
                if (downloadState.speedBytesPerSec > 0.0) {
                    Text(
                        text = "ETA: ${downloadState.etaStr}",
                        fontSize = 11.sp,
                        color = palette.textD
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isDownloaded) {
                    Button(
                        onClick = onDownload,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("download_model_${model.id}"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (palette.isDark) palette.text else AppColors.Accent,
                            contentColor = if (palette.isDark) palette.bg else Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download (${model.sizeGb} GB)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (model.isCustom && onRemoveCustom != null) {
                        IconButton(onClick = onRemoveCustom) {
                            Icon(
                                Icons.Outlined.RemoveCircleOutline,
                                contentDescription = "Remove from library",
                                tint = AppColors.Red
                            )
                        }
                    }
                } else if (!isLoaded) {
                    Button(
                        onClick = onLoad,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("load_model_${model.id}"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppColors.Green,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Load Model", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (model.isCustom && onRemoveCustom != null) {
                        IconButton(onClick = onRemoveCustom) {
                            Icon(
                                Icons.Outlined.RemoveCircleOutline,
                                contentDescription = "Remove from library",
                                tint = AppColors.Red
                            )
                        }
                    } else {
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete model file",
                                tint = palette.textD
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AppColors.Green)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AppColors.Green, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Active", color = AppColors.Green, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (onUnload != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = onUnload,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppColors.Orange.copy(alpha = 0.12f))
                        ) {
                            Icon(
                                Icons.Rounded.Eject,
                                contentDescription = "Unload model from memory",
                                tint = AppColors.Orange
                            )
                        }
                    }
                    if (model.isCustom && onRemoveCustom != null) {
                        IconButton(onClick = onRemoveCustom) {
                            Icon(
                                Icons.Outlined.RemoveCircleOutline,
                                contentDescription = "Remove from library",
                                tint = AppColors.Red
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaItem(icon: ImageVector, text: String, iconColor: Color, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = text, fontSize = 12.sp, color = textColor)
    }
}

@Composable
private fun LabelBadge(label: String, isUncensored: Boolean, isCustom: Boolean) {
    val color = when {
        isUncensored -> AppColors.Uncensored
        isCustom -> AppColors.Custom
        else -> AppColors.Standard
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
private fun AccentBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(AppColors.Accent.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.AccentHi
        )
    }
}

@Composable
private fun StatusBadge(text: String, color: Color, icon: ImageVector) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
