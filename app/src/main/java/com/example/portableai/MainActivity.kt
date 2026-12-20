package com.example.portableai

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.portableai.ui.MainViewModel
import com.example.portableai.ui.screens.ApiEndpointsScreen
import com.example.portableai.ui.screens.HomeScreen
import com.example.portableai.ui.screens.LogsScreen
import com.example.portableai.ui.screens.ModelLibraryScreen
import com.example.portableai.ui.screens.SettingsScreen
import com.example.portableai.ui.screens.SplashScreen
import com.example.portableai.ui.theme.AppColors
import com.example.portableai.ui.theme.PortableAiTheme
import com.example.portableai.ui.theme.portableColors
import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable data object RouteSplash
@Serializable data object RouteHome
@Serializable data object RouteModels
@Serializable data object RouteSettings
@Serializable data object RouteApiEndpoints
@Serializable data object RouteLogs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as PortableAiApp
        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app.container))
            val isDark by vm.isDarkMode.collectAsStateWithLifecycle()
            PortableAiTheme(darkTheme = isDark) {
                PortableAiRoot(viewModel = vm)
            }
        }
    }
}

@Composable
private fun PortableAiRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isImporting by viewModel.isImportingModel.collectAsStateWithLifecycle()
    val importProgress by viewModel.importProgress.collectAsStateWithLifecycle()
    val importStatus by viewModel.importStatusMsg.collectAsStateWithLifecycle()
    val importFilename by viewModel.importFilename.collectAsStateWithLifecycle()
    val largeWarning by viewModel.largeModelWarning.collectAsStateWithLifecycle()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.portableColors.bg,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = RouteSplash
            ) {
                composable<RouteSplash> {
                    SplashScreen(
                        viewModel = viewModel,
                        onReady = {
                            navController.navigate(RouteHome) {
                                popUpTo(RouteSplash) { inclusive = true }
                            }
                        }
                    )
                }
                composable<RouteHome> {
                    HomeScreen(
                        viewModel = viewModel,
                        onOpenModels = { navController.navigate(RouteModels) },
                        onOpenSettings = { navController.navigate(RouteSettings) },
                        onOpenApiEndpoints = { navController.navigate(RouteApiEndpoints) },
                        onOpenLogs = { navController.navigate(RouteLogs) }
                    )
                }
                composable<RouteModels> {
                    ModelLibraryScreen(
                        viewModel = viewModel,
                        embedded = false,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<RouteSettings> {
                    SettingsScreen(
                        viewModel = viewModel,
                        embedded = false,
                        onBack = { navController.popBackStack() },
                        onOpenApiEndpoints = { navController.navigate(RouteApiEndpoints) },
                        onOpenLogs = { navController.navigate(RouteLogs) }
                    )
                }
                composable<RouteApiEndpoints> {
                    ApiEndpointsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<RouteLogs> {
                    LogsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            if (isImporting) {
                GlobalImportOverlay(
                    filename = importFilename ?: "Model",
                    progress = importProgress,
                    statusMessage = importStatus,
                    onCancel = { viewModel.cancelImport() }
                )
            }
        }
    }

    largeWarning?.let { warning ->
        val palette = MaterialTheme.portableColors
        AlertDialog(
            onDismissRequest = { viewModel.dismissLargeModelWarning() },
            containerColor = palette.bgPanel,
            title = { Text("Large Model Warning", color = palette.text) },
            text = {
                Text(
                    text = String.format(
                        Locale.US,
                        "This model is %.1f GB.\n\nDevices with less than 8GB of RAM may crash or run out of storage while processing this model.\n\nAre you sure you want to proceed?",
                        warning.sizeGb
                    ),
                    color = palette.textM
                )
            },
            confirmButton = {
                Button(
                    onClick = warning.onConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Orange)
                ) {
                    Text("Proceed", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissLargeModelWarning() }) {
                    Text("Cancel", color = AppColors.Orange)
                }
            }
        )
    }
}

@Composable
private fun GlobalImportOverlay(
    filename: String,
    progress: Float,
    statusMessage: String,
    onCancel: () -> Unit
) {
    val palette = MaterialTheme.portableColors
    val percent = (progress * 100f).toInt().coerceIn(0, 100)
    val displayName = filename.removeSuffix(".gguf")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(palette.bgPanel)
                .border(1.dp, AppColors.Accent.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(80.dp),
                contentAlignment = Alignment.Center
            ) {
                if (progress <= 0f) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(80.dp),
                        strokeWidth = 5.dp,
                        trackColor = palette.border,
                        color = AppColors.Accent
                    )
                    Icon(
                        imageVector = Icons.Rounded.HourglassEmpty,
                        contentDescription = null,
                        tint = palette.textD,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    CircularProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.size(80.dp),
                        strokeWidth = 5.dp,
                        trackColor = palette.border,
                        color = AppColors.Accent
                    )
                    Text(
                        text = "$percent%",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.text
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = displayName,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.text,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = statusMessage.ifEmpty { "Importing file..." },
                fontSize = 12.sp,
                color = palette.textM,
                textAlign = TextAlign.Center
            )
            if (progress <= 0f) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Large models (5GB+) take about 30-50 seconds for Android to process. Please wait.",
                    fontSize = 10.sp,
                    fontStyle = FontStyle.Italic,
                    color = palette.textD,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AppColors.Red.copy(alpha = 0.4f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Red)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cancel")
            }
        }
    }
}
