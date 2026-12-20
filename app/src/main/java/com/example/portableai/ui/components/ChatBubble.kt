package com.example.portableai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.portableai.data.model.MessageModel
import com.example.portableai.ui.theme.AppColors
import com.example.portableai.ui.theme.portableColors
import java.util.Locale

@Composable
fun ChatBubble(
    message: MessageModel,
    showSpeed: Boolean,
    speedTokensPerSec: Double,
    compact: Boolean,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MaterialTheme.portableColors
    val clipboard = LocalClipboardManager.current
    val isUser = message.isUser
    val hPad = if (compact) 16.dp else 24.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (isUser) Color.Transparent else palette.bgMsgAi)
            .padding(horizontal = hPad, vertical = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isUser) palette.textM else AppColors.Accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isUser) Icons.Rounded.Person else Icons.Rounded.Bolt,
                contentDescription = if (isUser) "User avatar" else "Assistant avatar",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            if (isUser) {
                Text(
                    text = message.content,
                    color = palette.text,
                    fontSize = 15.sp,
                    lineHeight = 24.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )
            } else {
                MarkdownText(
                    markdown = message.content,
                    modifier = Modifier.padding(top = 3.dp)
                )

                if (message.content.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    clipboard.setText(AnnotatedString(message.content))
                                    onCopied()
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("copy_message_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy response",
                                tint = palette.textD,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Copy",
                                fontSize = 12.sp,
                                color = palette.textD
                            )
                        }

                        if (showSpeed && speedTokensPerSec > 0.0) {
                            Spacer(modifier = Modifier.width(12.dp))
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Generation speed",
                                tint = palette.textD,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f t/s", speedTokensPerSec),
                                fontSize = 12.sp,
                                color = palette.textD
                            )
                        }
                    }
                }
            }
        }
    }
}
