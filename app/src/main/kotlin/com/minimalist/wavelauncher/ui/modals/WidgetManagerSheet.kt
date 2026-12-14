package com.minimalist.wavelauncher.ui.modals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.model.WidgetContainerStyle
import com.minimalist.wavelauncher.domain.model.WidgetStackItem
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WidgetManagerSheet(
    item: WidgetStackItem,
    totalInStack: Int,
    canReconfigure: Boolean,
    settings: LauncherSettings,
    onResizeHeightLive: (Int) -> Unit,
    onUpdateStyle: (WidgetContainerStyle, Int, Int) -> Unit,
    onMoveInStack: (moveEarlier: Boolean) -> Unit,
    onReplaceWidget: () -> Unit,
    onReconfigureWidget: () -> Unit,
    onAddAnotherWidget: () -> Unit,
    onRemoveWidget: () -> Unit,
    onUpdateStackSettings: (autoRotate: Boolean, hideIndicator: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var heightSlider by remember(item.appWidgetId, item.heightDp) {
        mutableFloatStateOf(item.heightDp.toFloat())
    }
    var styleChoice by remember(item.appWidgetId, item.containerStyle) {
        mutableStateOf(item.containerStyle)
    }
    var cornerSlider by remember(item.appWidgetId, item.cornerRadiusDp) {
        mutableFloatStateOf(item.cornerRadiusDp.toFloat())
    }
    var paddingSlider by remember(item.appWidgetId, item.paddingDp) {
        mutableFloatStateOf(item.paddingDp.toFloat())
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Gerenciar Widget — ${item.label}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // 1. Live Height Resize Slider
            Text(
                text = "Altura do Widget: ${heightSlider.roundToInt()} dp",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = heightSlider,
                onValueChange = { v ->
                    heightSlider = v
                    onResizeHeightLive(v.roundToInt())
                },
                valueRange = 96f..380f
            )

            // 2. Container Background, Corner Radius & Padding
            Text(
                text = "Estilo do Container:",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    WidgetContainerStyle.TRANSPARENT to "Transparente",
                    WidgetContainerStyle.GLASS to "Translúcido / Glass",
                    WidgetContainerStyle.SOLID to "Card Sólido"
                ).forEach { (st, label) ->
                    FilterChip(
                        selected = styleChoice == st,
                        onClick = {
                            styleChoice = st
                            onUpdateStyle(st, cornerSlider.roundToInt(), paddingSlider.roundToInt())
                        },
                        label = { Text(label) }
                    )
                }
            }

            Text(
                text = "Arredondamento dos Cantos: ${cornerSlider.roundToInt()} dp",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = cornerSlider,
                onValueChange = { v ->
                    cornerSlider = v
                    onUpdateStyle(styleChoice, v.roundToInt(), paddingSlider.roundToInt())
                },
                valueRange = 0f..36f
            )

            Text(
                text = "Margem / Padding Interno: ${paddingSlider.roundToInt()} dp",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = paddingSlider,
                onValueChange = { v ->
                    paddingSlider = v
                    onUpdateStyle(styleChoice, cornerSlider.roundToInt(), v.roundToInt())
                },
                valueRange = 0f..20f
            )

            HorizontalDivider()

            // 3. Reorder, Replace, Reconfigure & Add
            if (totalInStack > 1) {
                Text(
                    text = "Ordem na Pilha de Widgets ($totalInStack ativos):",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onMoveInStack(true) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Mover Antes")
                    }
                    OutlinedButton(
                        onClick = { onMoveInStack(false) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Mover Depois")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onReplaceWidget()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.SwapHoriz, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Substituir")
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onAddAnotherWidget()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Novo na Pilha")
                }
            }

            if (canReconfigure) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onReconfigureWidget()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Abrir Configurações Internas do Widget")
                }
            }

            HorizontalDivider()

            // 4. Global Stack Options (Auto-rotate & Page Indicator)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Auto-rotação inteligente da Pilha", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = settings.widgetStackAutoRotate,
                    onCheckedChange = { v -> onUpdateStackSettings(v, settings.hideWidgetPageIndicator) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ocultar indicador de páginas", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = settings.hideWidgetPageIndicator,
                    onCheckedChange = { v -> onUpdateStackSettings(settings.widgetStackAutoRotate, v) }
                )
            }

            Button(
                onClick = {
                    onRemoveWidget()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Remover Widget")
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}
