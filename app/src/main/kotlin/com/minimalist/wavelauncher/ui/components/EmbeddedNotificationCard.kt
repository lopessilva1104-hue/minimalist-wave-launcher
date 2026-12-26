package com.minimalist.wavelauncher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.domain.model.InlineAppNotification
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EmbeddedNotificationCard(
    notification: InlineAppNotification,
    startIndentDp: Int,
    foregroundColor: Color,
    accentColor: Color,
    onOpenNotification: () -> Unit,
    onDismissNotification: () -> Unit,
    onSendInlineReply: (String) -> Unit
) {
    var expanded by remember(notification.key) { mutableStateOf(false) }
    var replyDraft by remember(notification.key) { mutableStateOf("") }
    var swipeOffsetX by remember(notification.key) { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 88.dp.toPx() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startIndentDp.dp, top = 2.dp, end = 8.dp)
            .offset { IntOffset(swipeOffsetX.roundToInt(), 0) }
            .pointerInput(notification.key) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (abs(swipeOffsetX) >= dismissThresholdPx) {
                            onDismissNotification()
                        }
                        swipeOffsetX = 0f
                    },
                    onDragCancel = { swipeOffsetX = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        swipeOffsetX += dragAmount
                        change.consume()
                    }
                )
            }
            .clip(RoundedCornerShape(14.dp))
            .background(if (expanded) Color(0xCC101824) else Color.Transparent)
            .clickable { expanded = !expanded }
            .padding(horizontal = if (expanded) 12.dp else 0.dp, vertical = if (expanded) 8.dp else 2.dp)
    ) {
        val compactLine = buildString {
            if (notification.title.isNotBlank()) {
                append(notification.title)
                if (notification.text.isNotBlank()) append(" · ")
            }
            append(notification.text)
            if (notification.count > 1) {
                append(" (+${notification.count - 1})")
            }
        }

        if (!expanded) {
            Text(
                text = compactLine,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    shadow = CrispWallpaperShadow
                ),
                color = foregroundColor.copy(alpha = 0.86f)
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = notification.title.ifBlank { "Notificação" },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismissNotification,
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Dispensar",
                        tint = foregroundColor.copy(alpha = 0.7f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            if (notification.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = notification.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = foregroundColor.copy(alpha = 0.92f),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedVisibility(visible = notification.directReply != null) {
                val replyInfo = notification.directReply
                if (replyInfo != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = replyDraft,
                            onValueChange = { replyDraft = it },
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = replyInfo.placeholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = foregroundColor.copy(alpha = 0.5f)
                                )
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (replyDraft.isNotBlank()) {
                                        onSendInlineReply(replyDraft)
                                        replyDraft = ""
                                        expanded = false
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = foregroundColor,
                                unfocusedTextColor = foregroundColor,
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = foregroundColor.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                if (replyDraft.isNotBlank()) {
                                    onSendInlineReply(replyDraft)
                                    replyDraft = ""
                                    expanded = false
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Send,
                                contentDescription = "Responder",
                                tint = accentColor
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = {
                    onOpenNotification()
                    expanded = false
                }) {
                    Text("Abrir", color = accentColor)
                }
                TextButton(onClick = onDismissNotification) {
                    Text("Dispensar", color = foregroundColor.copy(alpha = 0.7f))
                }
            }
        }
    }
}
