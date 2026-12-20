package com.example.portableai.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.portableai.ui.MainViewModel
import com.example.portableai.ui.theme.AppColors
import com.example.portableai.ui.theme.JetBrainsMonoFontFamily
import com.example.portableai.ui.theme.portableColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

@Composable
fun ApiEndpointsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val palette = MaterialTheme.portableColors
    val running by viewModel.apiIsRunning.collectAsStateWithLifecycle()
    val port by viewModel.apiPort.collectAsStateWithLifecycle()
    val allInterfaces by viewModel.apiAllInterfaces.collectAsStateWithLifecycle()
    val baseUrl = if (allInterfaces) "http://<device-ip>:$port/v1" else "http://127.0.0.1:$port/v1"

    val scope = rememberCoroutineScope()
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf("") }

    val prettyJson = remember { Json { prettyPrint = true } }

    fun testEndpoint(path: String) {
        if (!running) {
            viewModel.emitSnackbar("API server is not running")
            return
        }
        scope.launch {
            testing = true
            testResult = "Fetching..."
            val result = withContext(Dispatchers.IO) {
                try {
                    val conn = (URL("http://127.0.0.1:$port$path").openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 5000
                        readTimeout = 5000
                    }
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
                    conn.disconnect()
                    if (code == 200) {
                        val formatted = try {
                            prettyJson.encodeToString(Json.parseToJsonElement(body))
                        } catch (_: Exception) {
                            body
                        }
                        "Status: 200 OK\n\n$formatted"
                    } else {
                        "Error: $code\n$body"
                    }
                } catch (e: Exception) {
                    "Request failed:\n${e.message}"
                }
            }
            testResult = result
            testing = false
        }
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
                .background(palette.bgPanel)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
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
                    text = "Sample Endpoints",
                    fontSize = 16.sp,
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Status banner
            val statusColor = if (running) AppColors.Green else AppColors.Red
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(statusColor.copy(alpha = 0.1f))
                    .border(1.dp, statusColor.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (running) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                    contentDescription = null,
                    tint = statusColor
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Server Status: ${if (running) "Running" else "Stopped"}",
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (running) {
                        Text(
                            text = "Base URL: $baseUrl",
                            color = palette.textD,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "How to Access",
                    color = palette.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "The app runs a local HTTP server compatible with the OpenAI API format. You can point any app, script, or tool (like LangChain or AutoGPT) to this Base URL.",
                    color = palette.textM,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }

            EndpointCard(
                method = "GET",
                path = "/healthz",
                description = "Check server health, active model ID, and busy status.",
                testing = testing,
                onTest = { testEndpoint("/healthz") }
            )

            EndpointCard(
                method = "GET",
                path = "/v1/models",
                description = "List available models (currently loaded model).",
                testing = testing,
                onTest = { testEndpoint("/v1/models") }
            )

            EndpointCard(
                method = "POST",
                path = "/v1/chat/completions",
                description = "Generate a chat completion. Accepts messages array in standard OpenAI format.",
                testing = false,
                onTest = null
            )

            if (testResult.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Test Output",
                        color = palette.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (palette.isDark) Color.Black.copy(alpha = 0.25f) else Color(0xFFEAECEF))
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        SelectionContainer {
                            Text(
                                text = testResult,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = AppColors.AccentHi,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EndpointCard(
    method: String,
    path: String,
    description: String,
    testing: Boolean,
    onTest: (() -> Unit)?
) {
    val palette = MaterialTheme.portableColors
    val methodColor = if (method == "GET") AppColors.Green else AppColors.Orange

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bgPanel)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(methodColor.copy(alpha = 0.15f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = method,
                    color = methodColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = path,
                color = palette.text,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            if (onTest != null) {
                Button(
                    onClick = onTest,
                    enabled = !testing,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("test_endpoint_${path.replace('/', '_')}")
                ) {
                    Text("Test", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        HorizontalDivider(color = palette.border, thickness = 0.5.dp)
        Text(
            text = description,
            color = palette.textM,
            fontSize = 13.sp,
            modifier = Modifier.padding(16.dp)
        )
    }
}
