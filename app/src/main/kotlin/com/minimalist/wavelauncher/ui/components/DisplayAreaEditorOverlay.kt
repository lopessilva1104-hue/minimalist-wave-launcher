package com.minimalist.wavelauncher.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.domain.model.DisplayAreaConstraints
import kotlin.math.roundToInt

@Immutable
data class DisplayAreaDraft(
    val topFraction: Float,
    val bottomFraction: Float,
    val startPaddingDp: Int,
    val endPaddingDp: Int,
    val syncSidebar: Boolean,
    val edgeFade: Boolean
)

/**
 * Interactive live overlay displayed directly over the Home screen for adjusting the app list
 * display area bounds (Top, Bottom, Left/Start, Right/End) via drag handles or fine sliders.
 * Writes to DataStore ONLY when releasing a drag handle (`onDragEnd`) or pressing Save / Reset.
 */
@Composable
fun DisplayAreaEditorOverlay(
    initialDraft: DisplayAreaDraft,
    baseStartSidebarReserveDp: Int,
    baseEndSidebarReserveDp: Int,
    accentColor: Color,
    onDraftChangedLive: (DisplayAreaDraft) -> Unit,
    onCommitToStore: (DisplayAreaDraft) -> Unit,
    onSaveAndClose: (DisplayAreaDraft) -> Unit,
    onCancel: () -> Unit
) {
    BackHandler {
        onSaveAndClose(initialDraft)
    }

    val density = LocalDensity.current

    var topFrac by remember { mutableFloatStateOf(initialDraft.topFraction) }
    var bottomFrac by remember { mutableFloatStateOf(initialDraft.bottomFraction) }
    var startDp by remember { mutableIntStateOf(initialDraft.startPaddingDp) }
    var endDp by remember { mutableIntStateOf(initialDraft.endPaddingDp) }
    var syncSidebar by remember { mutableStateOf(initialDraft.syncSidebar) }
    var edgeFade by remember { mutableStateOf(initialDraft.edgeFade) }
    var showFineSliders by remember { mutableStateOf(false) }

    fun currentDraft(): DisplayAreaDraft = DisplayAreaDraft(
        topFraction = topFrac,
        bottomFraction = bottomFrac,
        startPaddingDp = startDp,
        endPaddingDp = endDp,
        syncSidebar = syncSidebar,
        edgeFade = edgeFade
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.24f))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val totalHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val totalWidthDp = with(density) { totalWidthPx.toDp().value.roundToInt() }
        val usableWidthForExtraPadDp = (totalWidthDp - baseStartSidebarReserveDp - baseEndSidebarReserveDp)
            .coerceAtLeast(220)

        val baseLeftPx = with(density) { baseStartSidebarReserveDp.dp.toPx() }
        val baseRightPx = with(density) { baseEndSidebarReserveDp.dp.toPx() }
        val extraStartPx = with(density) { startDp.dp.toPx() }
        val extraEndPx = with(density) { endDp.dp.toPx() }

        val frameLeftPx = (baseLeftPx + extraStartPx).coerceIn(0f, totalWidthPx - 80f)
        val frameRightPx = (totalWidthPx - baseRightPx - extraEndPx).coerceIn(frameLeftPx + 80f, totalWidthPx)
        val frameTopPx = (totalHeightPx * topFrac).coerceIn(0f, totalHeightPx - 120f)
        val frameBottomPx = (totalHeightPx * (1f - bottomFrac)).coerceIn(frameTopPx + 120f, totalHeightPx)

        val frameCenterX = ((frameLeftPx + frameRightPx) * 0.5f).roundToInt()
        val frameCenterY = ((frameTopPx + frameBottomPx) * 0.5f).roundToInt()

        // Translucent dashed frame around the active usable display area
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rectTopLeft = Offset(frameLeftPx, frameTopPx)
            val rectSize = Size(
                width = (frameRightPx - frameLeftPx).coerceAtLeast(10f),
                height = (frameBottomPx - frameTopPx).coerceAtLeast(10f)
            )
            drawRoundRect(
                color = accentColor.copy(alpha = 0.10f),
                topLeft = rectTopLeft,
                size = rectSize,
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
            )
            drawRoundRect(
                color = accentColor.copy(alpha = 0.90f),
                topLeft = rectTopLeft,
                size = rectSize,
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                style = Stroke(
                    width = 2.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 14f), 0f)
                )
            )
        }

        // 1. TOP Drag Handle
        EdgePillHandle(
            isHorizontal = true,
            accentColor = accentColor,
            label = "Topo ${(topFrac * 100).roundToInt()}%",
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = frameCenterX - with(density) { 54.dp.roundToPx() },
                        y = (frameTopPx - with(density) { 16.dp.toPx() }).roundToInt()
                    )
                }
                .pointerInput(totalHeightPx) {
                    detectVerticalDragGestures(
                        onDragEnd = { onCommitToStore(currentDraft()) },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val candidate = topFrac + (dragAmount / totalHeightPx)
                            val (clampedTop, clampedBottom) = DisplayAreaConstraints.clampVerticalFractions(
                                topFraction = candidate,
                                bottomFraction = bottomFrac,
                                preferAdjustingTop = true
                            )
                            topFrac = clampedTop
                            bottomFrac = clampedBottom
                            onDraftChangedLive(currentDraft())
                        }
                    )
                }
        )

        // 2. BOTTOM Drag Handle
        EdgePillHandle(
            isHorizontal = true,
            accentColor = accentColor,
            label = "Base ${(bottomFrac * 100).roundToInt()}%",
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = frameCenterX - with(density) { 54.dp.roundToPx() },
                        y = (frameBottomPx - with(density) { 16.dp.toPx() }).roundToInt()
                    )
                }
                .pointerInput(totalHeightPx) {
                    detectVerticalDragGestures(
                        onDragEnd = { onCommitToStore(currentDraft()) },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val candidate = bottomFrac - (dragAmount / totalHeightPx)
                            val (clampedTop, clampedBottom) = DisplayAreaConstraints.clampVerticalFractions(
                                topFraction = topFrac,
                                bottomFraction = candidate,
                                preferAdjustingTop = false
                            )
                            topFrac = clampedTop
                            bottomFrac = clampedBottom
                            onDraftChangedLive(currentDraft())
                        }
                    )
                }
        )

        // 3. LEFT (START) Drag Handle
        EdgePillHandle(
            isHorizontal = false,
            accentColor = accentColor,
            label = "${startDp}dp",
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (frameLeftPx - with(density) { 18.dp.toPx() }).roundToInt(),
                        y = frameCenterY - with(density) { 36.dp.roundToPx() }
                    )
                }
                .pointerInput(usableWidthForExtraPadDp) {
                    var subPixelAccum = 0f
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            subPixelAccum = 0f
                            onCommitToStore(currentDraft())
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            subPixelAccum += dragAmount
                            val deltaDp = with(density) { subPixelAccum.toDp().value.roundToInt() }
                            if (deltaDp != 0) {
                                subPixelAccum -= with(density) { deltaDp.dp.toPx() }
                                val (clampedS, clampedE) = DisplayAreaConstraints.clampHorizontalPaddingDp(
                                    startDp = startDp + deltaDp,
                                    endDp = endDp,
                                    availableWidthDp = usableWidthForExtraPadDp,
                                    preferAdjustingStart = true
                                )
                                startDp = clampedS
                                endDp = clampedE
                                onDraftChangedLive(currentDraft())
                            }
                        }
                    )
                }
        )

        // 4. RIGHT (END) Drag Handle
        EdgePillHandle(
            isHorizontal = false,
            accentColor = accentColor,
            label = "${endDp}dp",
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (frameRightPx - with(density) { 18.dp.toPx() }).roundToInt(),
                        y = frameCenterY - with(density) { 36.dp.roundToPx() }
                    )
                }
                .pointerInput(usableWidthForExtraPadDp) {
                    var subPixelAccum = 0f
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            subPixelAccum = 0f
                            onCommitToStore(currentDraft())
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            subPixelAccum -= dragAmount
                            val deltaDp = with(density) { subPixelAccum.toDp().value.roundToInt() }
                            if (deltaDp != 0) {
                                subPixelAccum -= with(density) { deltaDp.dp.toPx() }
                                val (clampedS, clampedE) = DisplayAreaConstraints.clampHorizontalPaddingDp(
                                    startDp = startDp,
                                    endDp = endDp + deltaDp,
                                    availableWidthDp = usableWidthForExtraPadDp,
                                    preferAdjustingStart = false
                                )
                                startDp = clampedS
                                endDp = clampedE
                                onDraftChangedLive(currentDraft())
                            }
                        }
                    )
                }
        )

        // Compact floating control card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xEB0B1320)
            ),
            modifier = Modifier
                .align(if (bottomFrac > 0.25f) Alignment.BottomCenter else Alignment.TopCenter)
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .fillMaxWidth()
                .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ajustar Área de Exibição",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        Text(
                            text = "Arraste as alças na moldura tracejada",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentColor.copy(alpha = 0.16f))
                            .clickable { showFineSliders = !showFineSliders }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (showFineSliders) "Ocultar" else "Sliders",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor
                        )
                    }
                }

                if (showFineSliders) {
                    Text(
                        text = "Margem Superior: ${(topFrac * 100).roundToInt()}%  ·  Inferior: ${(bottomFrac * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Slider(
                        value = topFrac,
                        onValueChange = { v ->
                            val (t, b) = DisplayAreaConstraints.clampVerticalFractions(v, bottomFrac, true)
                            topFrac = t
                            bottomFrac = b
                            onDraftChangedLive(currentDraft())
                        },
                        onValueChangeFinished = { onCommitToStore(currentDraft()) },
                        valueRange = 0f..DisplayAreaConstraints.MAX_TOP_FRACTION
                    )
                    Slider(
                        value = bottomFrac,
                        onValueChange = { v ->
                            val (t, b) = DisplayAreaConstraints.clampVerticalFractions(topFrac, v, false)
                            topFrac = t
                            bottomFrac = b
                            onDraftChangedLive(currentDraft())
                        },
                        onValueChangeFinished = { onCommitToStore(currentDraft()) },
                        valueRange = 0f..DisplayAreaConstraints.MAX_BOTTOM_FRACTION
                    )
                    Text(
                        text = "Recuo Lateral Esq: ${startDp}dp  ·  Dir: ${endDp}dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Slider(
                            value = startDp.toFloat(),
                            onValueChange = { v ->
                                val (s, e) = DisplayAreaConstraints.clampHorizontalPaddingDp(
                                    v.roundToInt(), endDp, usableWidthForExtraPadDp, true
                                )
                                startDp = s
                                endDp = e
                                onDraftChangedLive(currentDraft())
                            },
                            onValueChangeFinished = { onCommitToStore(currentDraft()) },
                            valueRange = 0f..96f,
                            modifier = Modifier.weight(1f)
                        )
                        Slider(
                            value = endDp.toFloat(),
                            onValueChange = { v ->
                                val (s, e) = DisplayAreaConstraints.clampHorizontalPaddingDp(
                                    startDp, v.roundToInt(), usableWidthForExtraPadDp, false
                                )
                                startDp = s
                                endDp = e
                                onDraftChangedLive(currentDraft())
                            },
                            onValueChangeFinished = { onCommitToStore(currentDraft()) },
                            valueRange = 0f..96f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            syncSidebar = !syncSidebar
                            val next = currentDraft()
                            onDraftChangedLive(next)
                            onCommitToStore(next)
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ajustar barra lateral junto com a área",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = syncSidebar,
                        onCheckedChange = { checked ->
                            syncSidebar = checked
                            val next = currentDraft()
                            onDraftChangedLive(next)
                            onCommitToStore(next)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            topFrac = 0f
                            bottomFrac = 0f
                            startDp = 0
                            endDp = 0
                            syncSidebar = false
                            edgeFade = true
                            val reset = currentDraft()
                            onDraftChangedLive(reset)
                            onCommitToStore(reset)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Resetar Padrão")
                    }
                    Button(
                        onClick = { onSaveAndClose(currentDraft()) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Salvar")
                    }
                }
            }
        }
    }
}

@Composable
private fun EdgePillHandle(
    isHorizontal: Boolean,
    accentColor: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .then(
                if (isHorizontal) {
                    Modifier
                        .width(108.dp)
                        .height(32.dp)
                } else {
                    Modifier
                        .width(36.dp)
                        .height(72.dp)
                }
            )
            .clip(CircleShape)
            .background(Color(0xF0101C2E))
            .border(1.5.dp, accentColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (isHorizontal) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DragIndicator,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.DragIndicator,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
            }
        }
    }
}

/**
 * Interactive overlay for dragging the Clock/Weather Island freely over the Home screen.
 * Clamps offsets dynamically using the actual measured Island dimensions (`onSizeChanged`)
 * and persists coordinates only on drag release or Save.
 */
@Composable
fun ClockIslandDragOverlay(
    initialOffsetXDp: Float,
    initialOffsetYDp: Float,
    minOffsetXDp: Float = -24f,
    maxOffsetXDp: Float = 180f,
    minOffsetYDp: Float = -120f,
    maxOffsetYDp: Float = 360f,
    accentColor: Color,
    onOffsetChangedLive: (Float, Float) -> Unit,
    onCommitToStore: (Float, Float) -> Unit,
    onSaveAndClose: (Float, Float) -> Unit
) {
    BackHandler {
        onSaveAndClose(initialOffsetXDp, initialOffsetYDp)
    }

    val safeMinX = minOf(minOffsetXDp, maxOffsetXDp)
    val safeMaxX = maxOf(minOffsetXDp, maxOffsetXDp)
    val safeMinY = minOf(minOffsetYDp, maxOffsetYDp)
    val safeMaxY = maxOf(minOffsetYDp, maxOffsetYDp)

    val density = LocalDensity.current
    var offsetX by remember(safeMinX, safeMaxX) {
        mutableFloatStateOf(initialOffsetXDp.coerceIn(safeMinX, safeMaxX))
    }
    var offsetY by remember(safeMinY, safeMaxY) {
        mutableFloatStateOf(initialOffsetYDp.coerceIn(safeMinY, safeMaxY))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.22f))
            .pointerInput(safeMinX, safeMaxX, safeMinY, safeMaxY) {
                detectDragGestures(
                    onDragEnd = { onCommitToStore(offsetX, offsetY) },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val dxDp = with(density) { dragAmount.x.toDp().value }
                        val dyDp = with(density) { dragAmount.y.toDp().value }
                        offsetX = (offsetX + dxDp).coerceIn(safeMinX, safeMaxX)
                        offsetY = (offsetY + dyDp).coerceIn(safeMinY, safeMaxY)
                        onOffsetChangedLive(offsetX, offsetY)
                    }
                )
            }
            .navigationBarsPadding()
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xEB0B1320)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .fillMaxWidth()
                .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Posicionar Ilha de Relógio & Clima",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                Text(
                    text = "Arraste em qualquer lugar da tela para mover a Ilha (X: ${offsetX.roundToInt()}dp, Y: ${offsetY.roundToInt()}dp).",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            offsetX = 0f
                            offsetY = 0f
                            onOffsetChangedLive(0f, 0f)
                            onCommitToStore(0f, 0f)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Resetar Padrão")
                    }
                    Button(
                        onClick = { onSaveAndClose(offsetX, offsetY) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Salvar")
                    }
                }
            }
        }
    }
}
