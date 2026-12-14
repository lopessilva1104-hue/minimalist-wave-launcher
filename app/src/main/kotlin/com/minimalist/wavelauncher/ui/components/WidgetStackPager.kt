package com.minimalist.wavelauncher.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import com.minimalist.wavelauncher.data.system.AppWidgetHostManager
import com.minimalist.wavelauncher.domain.model.WidgetStackItem
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue

@Composable
fun EmbeddedAndroidWidgetView(
    appWidgetId: Int,
    widgetHostManager: AppWidgetHostManager,
    widthDp: Int = 320,
    heightDp: Int = 152,
    cornerRadiusDp: Int = 22,
    paddingDp: Int = 0,
    backgroundColor: Color = Color.White.copy(alpha = 0.08f),
    modifier: Modifier = Modifier
) {
    key(appWidgetId) {
        AndroidView(
            modifier = modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .clip(RoundedCornerShape(cornerRadiusDp.dp))
                .background(backgroundColor)
                .padding(paddingDp.dp),
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    val hostView = widgetHostManager.createOrUpdateHostView(
                        activityContext = ctx,
                        appWidgetId = appWidgetId,
                        widthDp = widthDp,
                        heightDp = heightDp
                    )
                    if (hostView != null) {
                        addView(
                            hostView,
                            FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                }
            },
            update = {
                widgetHostManager.updateWidgetOptions(appWidgetId, widthDp, heightDp)
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WidgetStackPager(
    stackItems: List<WidgetStackItem>,
    widgetHostManager: AppWidgetHostManager,
    autoRotate: Boolean = false,
    autoRotateSeconds: Int = 8,
    hidePageIndicator: Boolean = false,
    onAddWidgetToStack: () -> Unit,
    onResizeWidget: (appWidgetId: Int, newHeightDp: Int) -> Unit,
    onRemoveWidgetFromStack: (appWidgetId: Int) -> Unit,
    onManageWidget: ((WidgetStackItem) -> Unit)? = null,
    customRenderer: (@Composable (WidgetStackItem) -> Boolean)? = null,
    modifier: Modifier = Modifier
) {
    if (stackItems.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { stackItems.size })
    var menuForWidgetId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(autoRotate, autoRotateSeconds, stackItems.size) {
        if (autoRotate && stackItems.size > 1) {
            while (true) {
                delay(autoRotateSeconds.coerceAtLeast(4) * 1_000L)
                if (!pagerState.isScrollInProgress) {
                    val nextPage = (pagerState.currentPage + 1) % stackItems.size
                    runCatching { pagerState.animateScrollToPage(nextPage) }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val item = stackItems[page]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val pageOffset = (
                            (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        ).absoluteValue.coerceIn(0f, 1f)
                        val scale = lerp(start = 1f, stop = 0.92f, fraction = pageOffset)
                        scaleX = scale
                        scaleY = scale
                        alpha = lerp(start = 1f, stop = 0.65f, fraction = pageOffset)
                    }
                    .combinedClickable(
                        onClick = {},
                        onLongClick = {
                            if (onManageWidget != null) {
                                onManageWidget(item)
                            } else {
                                menuForWidgetId = item.appWidgetId
                            }
                        }
                    )
            ) {
                val handledByCustom = customRenderer?.invoke(item) ?: false
                if (!handledByCustom) {
                    val (bg, _) = resolveWidgetContainerColors(item.containerStyle)
                    EmbeddedAndroidWidgetView(
                        appWidgetId = item.appWidgetId,
                        widgetHostManager = widgetHostManager,
                        heightDp = item.heightDp,
                        cornerRadiusDp = item.cornerRadiusDp,
                        paddingDp = item.paddingDp,
                        backgroundColor = bg
                    )
                }

                DropdownMenu(
                    expanded = menuForWidgetId == item.appWidgetId,
                    onDismissRequest = { menuForWidgetId = null }
                ) {
                    DropdownMenuItem(
                        text = { Text("Adicionar widget à pilha") },
                        leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                        onClick = {
                            menuForWidgetId = null
                            onAddWidgetToStack()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Aumentar altura") },
                        leadingIcon = { Icon(Icons.Outlined.UnfoldMore, contentDescription = null) },
                        onClick = {
                            menuForWidgetId = null
                            onResizeWidget(item.appWidgetId, (item.heightDp + 36).coerceAtMost(360))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Reduzir altura") },
                        leadingIcon = { Icon(Icons.Outlined.UnfoldLess, contentDescription = null) },
                        onClick = {
                            menuForWidgetId = null
                            onResizeWidget(item.appWidgetId, (item.heightDp - 36).coerceAtLeast(96))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Remover widget") },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                        onClick = {
                            menuForWidgetId = null
                            onRemoveWidgetFromStack(item.appWidgetId)
                        }
                    )
                }
            }
        }

        if (!hidePageIndicator) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(stackItems.size) { index ->
                    val active = pagerState.currentPage == index
                    val indicatorWidth by animateDpAsState(
                        targetValue = if (active) 18.dp else 6.dp,
                        label = "WidgetPageDotWidth"
                    )
                    Box(
                        modifier = Modifier
                            .width(indicatorWidth)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.35f)
                            )
                    )
                }
                IconButton(
                    onClick = onAddWidgetToStack,
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Adicionar à pilha",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxSize(0.75f)
                    )
                }
            }
        }
    }
}
