package com.minimalist.wavelauncher.ui.modals

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.data.system.UsageBreakerPrompt

@Composable
fun UsageBreakerDialog(
    prompt: UsageBreakerPrompt,
    hasUsageStatsPermission: Boolean,
    onContinueForFiveMinutes: () -> Unit,
    onStayFocused: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onStayFocused,
        icon = {
            Icon(
                imageVector = Icons.Outlined.SelfImprovement,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text("Pausa Consciente — ${prompt.app.displayName}")
        },
        text = {
            Column {
                val message = if (hasUsageStatsPermission) {
                    "Você já utilizou ${prompt.app.displayName} por ${prompt.usedMinutesToday} min hoje (meta configurada: ${prompt.configuredLimitMinutes} min)."
                } else {
                    "Este aplicativo está marcado para Pausa de Uso (Usage Breaker). Respire fundo antes de continuar."
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Deseja manter o foco na tela inicial ou abrir por mais 5 minutos?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        },
        confirmButton = {
            Button(onClick = onStayFocused) {
                Text("Manter o foco")
            }
        },
        dismissButton = {
            TextButton(onClick = onContinueForFiveMinutes) {
                Text("Abrir por 5 min")
            }
        }
    )
}
