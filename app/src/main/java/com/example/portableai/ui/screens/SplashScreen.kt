package com.example.portableai.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.portableai.service.BackgroundOptimizerService
import com.example.portableai.ui.MainViewModel
import com.example.portableai.ui.theme.AppColors
import com.example.portableai.ui.theme.portableColors

@Composable
fun SplashScreen(
    viewModel: MainViewModel,
    onReady: () -> Unit
) {
    val context = LocalContext.current
    val palette = MaterialTheme.portableColors
    val status by viewModel.splashStatus.collectAsStateWithLifecycle()
    val initialized by viewModel.isInitialized.collectAsStateWithLifecycle()

    var showBatteryDialog by remember { mutableStateOf(false) }

    val logoScale = remember { Animatable(0.8f) }
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        viewModel.initializeApp()
        logoScale.animateTo(1f, animationSpec = tween(550))
        contentAlpha.animateTo(1f, animationSpec = tween(500))
    }

    LaunchedEffect(initialized) {
        if (initialized) {
            val optDisabled = BackgroundOptimizerService.isOptimizationDisabled(context)
            if (!optDisabled && viewModel.shouldPromptBatteryOpt()) {
                viewModel.markBatteryOptPrompted()
                showBatteryDialog = true
            } else {
                onReady()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .scale(logoScale.value)
                    .clip(RoundedCornerShape(20.dp))
                    .background(AppColors.AccentGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Uncensored Local AI logo",
                    tint = Color.White,
                    modifier = Modifier.size(42.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Uncensored Local AI",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = palette.text,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.alpha(contentAlpha.value)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Run uncensored LLMs natively on any device",
                fontSize = 13.sp,
                color = palette.textM,
                modifier = Modifier.alpha(contentAlpha.value)
            )

            Spacer(modifier = Modifier.height(40.dp))

            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.5.dp,
                color = AppColors.Accent
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = status,
                fontSize = 12.sp,
                color = palette.textD
            )
        }
    }

    if (showBatteryDialog) {
        AlertDialog(
            onDismissRequest = { },
            containerColor = palette.bgPanel,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryAlert,
                        contentDescription = null,
                        tint = AppColors.Orange,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Background Permission",
                        color = palette.text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "This app needs to run in the background to:",
                        color = palette.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    BulletPoint("Continue model downloads when the screen is off", palette.textM)
                    BulletPoint("Keep AI inference running without interruption", palette.textM)
                    BulletPoint("Serve the local API to other apps", palette.textM)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Please disable battery optimization for this app on the next screen.",
                        color = palette.textD,
                        fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBatteryDialog = false
                        BackgroundOptimizerService.openBatterySettings(context)
                        onReady()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Orange)
                ) {
                    Text("Open Settings", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showBatteryDialog = false
                        onReady()
                    }
                ) {
                    Text("Later", color = palette.textD)
                }
            }
        )
    }
}

@Composable
private fun BulletPoint(text: String, textColor: Color) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = AppColors.Green,
            modifier = Modifier
                .padding(top = 2.dp, end = 8.dp)
                .size(16.dp)
        )
        Text(text = text, fontSize = 13.sp, color = textColor)
    }
}
