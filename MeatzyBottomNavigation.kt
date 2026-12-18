package com.app.meatzy.components.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.meatzy.components.R
import com.app.meatzy.components.theme.MeatzyBackgroundCream
import com.app.meatzy.components.theme.MeatzyHeaderRed
import ir.kaaveh.sdpcompose.sdp
import ir.kaaveh.sdpcompose.ssp

enum class HomeTab(val label: Int, val icon: Int?) {
    Meatzy(R.string.tab_meatzy, R.drawable.ic_home_flame),
    Categories(R.string.tab_categories, R.drawable.ic_home_grid),
    Bites(R.string.tab_bites, null),
    Orders(R.string.tab_orders, R.drawable.ic_home_bag),
    Profile(R.string.tab_profile, R.drawable.ic_home_person)
}

private val TabRed = Color(0xFFB53235)
private val TabInk = Color(0xFF171616)

@Composable
fun MeatzyBottomNavigation(
    selected: HomeTab,
    onSelect: (HomeTab) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: GraphicsLayer? = null,
    backdropOrigin: Offset = Offset.Zero,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val selectTab by rememberUpdatedState(onSelect)
    var dragIndex by remember(selected) { mutableStateOf<Float?>(null) }
    val preview = dragIndex?.let { HomeTab.entries[it.roundToInt()] } ?: selected
    val lift by animateFloatAsState(
        targetValue = if (dragIndex != null) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "TabLift",
    )
    val safeMargin = WindowInsets.navigationBars.union(WindowInsets(bottom = 14.sdp))
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Soft bottom fade scrim so scrolling content recedes cleanly under the floating bar
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(92.sdp)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to MeatzyBackgroundCream.copy(alpha = .60f),
                        1f to MeatzyBackgroundCream.copy(alpha = .94f),
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .windowInsetsPadding(safeMargin.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(horizontal = 8.sdp)
                .fillMaxWidth()
                .height(72.sdp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            // Liquid Indicator Position Animation
            val animatedIndex by animateFloatAsState(
                targetValue = dragIndex ?: selected.ordinal.toFloat(),
                animationSpec = spring(
                    stiffness = if (dragIndex != null) Spring.StiffnessHigh else Spring.StiffnessMediumLow,
                    dampingRatio = if (dragIndex != null) Spring.DampingRatioNoBouncy else Spring.DampingRatioLowBouncy
                ),
                label = "LiquidIndicatorPos"
            )
            val inset = 4.sdp
            val tabWidth = (maxWidth - inset * 2) / HomeTab.entries.size
            val pillWidth = tabWidth * 1.10f
            val pillOffset = (tabWidth * animatedIndex) - ((pillWidth - tabWidth) / 2)

            val pillModifier = Modifier
                .offset(x = pillOffset)
                .width(pillWidth)
                .fillMaxHeight()
                .padding(vertical = 3.sdp)
                .graphicsLayer {
                    scaleX = 1f + .12f * lift
                    scaleY = 1f + .22f * lift
                }

            // Floating Glassmorphic Base Pill
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(56.sdp)
                    .shadow(
                        elevation = 16.sdp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = .16f),
                        spotColor = Color.Black.copy(alpha = .28f)
                    )
                    .clip(CircleShape)
            ) {
                if (backdrop != null) {
                    var origin by remember { mutableStateOf(Offset.Zero) }
                    Spacer(
                        Modifier
                            .matchParentSize()
                            .onGloballyPositioned { origin = it.positionInRoot() }
                            .blur(14.sdp)
                            .drawBehind {
                                val delta = backdropOrigin - origin
                                scale(scaleX = 1.12f, scaleY = 1.45f) {
                                    translate(delta.x, delta.y) { drawLayer(backdrop) }
                                }
                            }
                    )
                }
                Spacer(
                    Modifier
                        .matchParentSize()
                        .border(
                            width = 0.1.dp,
                            color = Color.LightGray,
                            shape = CircleShape
                        )
                        .background(
                            Brush.verticalGradient(
                                0f to Color.White.copy(alpha = .82f),
                                .18f to Color.White.copy(alpha = .46f),
                                .65f to Color.White.copy(alpha = .34f),
                                1f to Color.White.copy(alpha = .64f),
                            )
                        )
                )
            }

        // Glassmorphic Nav Bar Items Layout
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.sdp)
                .padding(horizontal = inset)
                .pointerInput(selected, rtl) {
                    awaitEachGesture {
                        // Leave taps on other tabs to their existing click handlers.
                        val down = awaitFirstDown(pass = PointerEventPass.Initial)
                        val tabs = HomeTab.entries
                        fun indexAt(x: Float): Float {
                            val localX = if (rtl) size.width - x else x
                            return (localX * tabs.size / size.width - .5f)
                                .coerceIn(0f, tabs.lastIndex.toFloat())
                        }
                        if (indexAt(down.position.x).roundToInt() != selected.ordinal) {
                            return@awaitEachGesture
                        }
                        down.consume()
                        dragIndex = selected.ordinal.toFloat()
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.singleOrNull() ?: break
                                val pos = change.position
                                if (change.id != down.id || change.isConsumed ||
                                    pos.y < -size.height || pos.y > 2 * size.height
                                ) break
                                val index = indexAt(pos.x)
                                if (change.changedToUp()) {
                                    change.consume()
                                    selectTab(tabs[index.roundToInt()])
                                    break
                                }
                                if (!change.pressed) break
                                change.consume()
                                dragIndex = index
                            }
                        } finally {
                            dragIndex = null
                        }
                    }
                }
        ) {
            // Liquid Sliding Glass Pill for active standard tab (10% increased width & greyish-shadowish style)
            if (selected != HomeTab.Bites || dragIndex != null) {
                Box(
                    pillModifier
                        .shadow(
                            elevation = 3.sdp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = .22f),
                            spotColor = Color.Black.copy(alpha = .30f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF2A2A2A).copy(alpha = .08f * (1f - lift)),
                                    Color(0xFF141414).copy(alpha = .05f * (1f - lift))
                                )
                            )
                        )
                        .border(
                            width = 1.sdp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = .75f),
                                    Color.Black.copy(alpha = .12f)
                                )
                            ),
                            shape = CircleShape
                        )
                ) {
                    // Clip the lens to the expanded indicator, not the shorter base bar.
                    if (lift > 0f && backdrop != null) {
                        var lensCenter by remember { mutableStateOf(Offset.Zero) }
                        Spacer(
                            Modifier.matchParentSize()
                                .onGloballyPositioned {
                                    lensCenter = it.localToRoot(
                                        Offset(it.size.width / 2f, it.size.height / 2f)
                                    )
                                }
                                .graphicsLayer { alpha = lift.coerceIn(0f, 1f) }
                                .blur(14.sdp)
                                .drawBehind {
                                    val delta = backdropOrigin - lensCenter + center
                                    scale(1.8f) {
                                        translate(delta.x, delta.y) { drawLayer(backdrop) }
                                    }
                                }
                        )
                    }
                }
            }

            // Tab Items Row
            Row(
                Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeTab.entries.forEach { tab ->
                    val active = tab == preview
                    val interactionSource = remember { MutableInteractionSource() }

                    if (tab == HomeTab.Bites) {
                        val offsetY = Dp(-15f)
                        ReadyBitesTab(
                            selected = active,
                            onClick = { onSelect(tab) },
                            modifier = Modifier
                                .weight(1f)
                                .align(Alignment.Top)
                                .offset(y = offsetY)
                                .graphicsLayer {
                                    val zoom = if (active) 1f + .12f * lift else 1f
                                    scaleX = zoom
                                    scaleY = zoom
                                }
                        )
                    } else {
                        val tint = if (active) TabRed else TabInk
                        val scale by animateFloatAsState(
                            targetValue = if (active) 1.08f else 1.0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "IconScale"
                        )

                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = { onSelect(tab) }
                                ),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier
                                    .height(23.sdp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    },
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                val iconSize = when (tab) {
                                    HomeTab.Meatzy -> 24.sdp
                                    HomeTab.Orders -> 23.sdp
                                    else -> 23.sdp
                                }
                                Icon(
                                    painter = painterResource(requireNotNull(tab.icon)),
                                    contentDescription = null,
                                    modifier = Modifier.size(iconSize),
                                    tint = tint
                                )
                            }
                            Spacer(Modifier.height(1.sdp))
                            Text(
                                text = stringResource(tab.label),
                                color = tint,
                                fontSize = 10.ssp,
                                lineHeight = 11.ssp,
                                letterSpacing = 0.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ReadyBitesTab(selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(12.sdp)
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.05f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "BitesScale"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "ReadyBitesEffects")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "BitesPulseScale",
    )
    val starAlpha by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "BitesStarAlpha",
    )
    val starScale by infiniteTransition.animateFloat(
        initialValue = 1.08f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "BitesStarScale",
    )
    val totalScale = scale * pulseScale
    val interactionSource = remember { MutableInteractionSource() }
    val shadowColor = MeatzyHeaderRed

    Box(modifier, contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .graphicsLayer {
                    scaleX = totalScale
                    scaleY = totalScale
                }
                .size(width = 56.sdp, height = 51.sdp)
                .shadow(
                    elevation = 10.sdp,
                    shape = shape,
                    ambientColor = shadowColor.copy(alpha = 0.50f),
                    spotColor = shadowColor.copy(alpha = 0.80f),
                )
                .clip(shape)
                .background(
                    if (selected) {
                        Brush.verticalGradient(listOf(Color(0xFFB5282D), Color(0xFF8B1E22)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFFC7363A), TabRed))
                    }
                )
                .border(
                    width = 2.sdp,
                    color = Color.White,
                    shape = shape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.star),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 3.sdp, top = 3.sdp)
                    .size(13.sdp)
                    .graphicsLayer {
                        alpha = starAlpha
                        scaleX = starScale
                        scaleY = starScale
                    }
            )
            Text(
                text = stringResource(R.string.tab_bites),
                color = Color.White,
                fontSize = 11.ssp,
                lineHeight = 13.ssp,
                letterSpacing = 0.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
