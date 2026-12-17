package io.github.mashirojkb.pickupcode.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.accessibleOnAccentColor
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 全局统一的液态玻璃胶囊动效体系（源自 fornewid/material-motion-compose MaterialFadeThrough）：
 * - 前 35% 时长旧元素以 FastOutLinearInEasing 干净退场至零不透明，后 65% 新元素以 LinearOutSlowInEasing 配合微缩绽放进场；
 * - 禁用同时占位的 SizeTransform，从根源杜绝顶栏胶囊碰撞越界、底栏双层玻璃重影及阴影叠加发灰。
 */
internal const val FADE_THROUGH_OUTGOING_RATIO = 0.35f

internal fun materialFadeThrough(
    durationMillis: Int = 240,
    initialScale: Float = 0.92f,
    transformOrigin: TransformOrigin = TransformOrigin.Center
): ContentTransform {
    val outgoingMs = (durationMillis * FADE_THROUGH_OUTGOING_RATIO).toInt().coerceAtLeast(1)
    val incomingMs = (durationMillis - outgoingMs).coerceAtLeast(1)
    return ContentTransform(
        targetContentEnter = fadeIn(
            animationSpec = tween(
                durationMillis = incomingMs,
                delayMillis = outgoingMs,
                easing = LinearOutSlowInEasing
            )
        ) + scaleIn(
            initialScale = initialScale,
            transformOrigin = transformOrigin,
            animationSpec = tween(
                durationMillis = incomingMs,
                delayMillis = outgoingMs,
                easing = LinearOutSlowInEasing
            )
        ),
        initialContentExit = fadeOut(
            animationSpec = tween(
                durationMillis = outgoingMs,
                delayMillis = 0,
                easing = FastOutLinearInEasing
            )
        ),
        sizeTransform = null
    )
}

/**
 * 源自 Kyant0/AndroidLiquidGlass（LiquidButton）与 Miuix 的弹性按压微交互：
 * - 基于标准 MutableInteractionSource，天然兼容 LazyColumn 滑动取消，绝不抢占滚动手势；
 * - 仅在 graphicsLayer / drawWithContent 阶段读取缩放与按压白光进度，120Hz 零重组且无硬件阴影白框。
 */
fun Modifier.appleBounceClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
    highlightAlpha: Float = 0.12f,
    role: Role? = null,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = rememberReducedMotionEnabled()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 520f
        ),
        label = "apple_bounce_scale"
    )
    val glowState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 1 else 120, easing = FastOutSlowInEasing),
        label = "apple_bounce_glow"
    )

    this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .drawWithContent {
            drawContent()
            val glow = glowState.value
            if (glow > 0.01f && highlightAlpha > 0f) {
                drawRect(color = Color.White.copy(alpha = highlightAlpha * glow))
            }
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick
        )
}

/**
 * 统一的高通透液态玻璃胶囊按钮（用于首页顶栏、设置页操作按钮等）：
 * 带有柔和主题色底色 + 45° 玻璃顶光细描边 + 弹性微缩按压反馈。
 */
@Composable
fun LiquidGlassCapsuleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color,
    borderColor: Color,
    shape: Shape = AppleCorners.PillShape,
    horizontalPadding: Dp = 12.dp,
    height: Dp = 36.dp,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(height)
            .background(color = containerColor, shape = shape)
            .border(width = 0.8.dp, color = borderColor, shape = shape)
            .clip(shape)
            .appleBounceClick(
                enabled = enabled,
                pressedScale = 0.955f,
                highlightAlpha = 0.14f,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding),
        content = content
    )
}

/**
 * 计算滑动分段选择器滑块的目标宽度与水平偏移量（像素），供绘制与单元测试共用。
 */
internal fun computeSegmentedIndicatorGeometry(
    trackWidthPx: Float,
    itemCount: Int,
    selectedIndex: Float,
    gapPx: Float
): Pair<Float, Float> {
    if (itemCount <= 0 || trackWidthPx <= 0f) return 0f to 0f
    val totalGap = gapPx * (itemCount - 1).coerceAtLeast(0)
    val segmentWidth = ((trackWidthPx - totalGap) / itemCount).coerceAtLeast(0f)
    val clampedIndex = selectedIndex.coerceIn(0f, (itemCount - 1).toFloat())
    val offsetX = clampedIndex * (segmentWidth + gapPx)
    return segmentWidth to offsetX
}

/**
 * 源自 Miuix TabRow 与 iOS UISegmentedControl 的物理弹簧滑动液态分段控件：
 * - 选中滑块通过 Folme 物理弹簧在各选项间连续横滑（零重组 draw 阶段位移）；
 * - 滑块带顶部晶莹微高光边，绝不使用硬件 shadowElevation，零白框、零裁切。
 */
@Composable
fun LiquidSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    height: Dp = 42.dp
) {
    if (options.isEmpty()) return
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    @Suppress("UNUSED_VARIABLE")
    val ignoredAccent = accentColor
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)

    val animatedIndexState = animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = folmeSpringSpec(damping = 0.74f, response = 0.28f),
        label = "liquid_segmented_indicator_index"
    )
    val thumbPressScale = remember { Animatable(1f) }
    var initializedSeg by remember { mutableStateOf(false) }
    LaunchedEffect(safeIndex) {
        if (!initializedSeg) {
            initializedSeg = true
            return@LaunchedEffect
        }
        thumbPressScale.animateTo(0.955f, animationSpec = tween(durationMillis = 55, easing = FastOutLinearInEasing))
        thumbPressScale.animateTo(1f, animationSpec = CONTROL_POP_SPRING)
    }

    val innerPad = 3.dp
    val gapDp = 2.dp
    val gapPx = with(density) { gapDp.toPx() }

    // Apple iOS 26 原生全胶囊 UISegmentedControl：中性胶囊轨道 + 抬升纯白/高级灰同心胶囊滑块
    val trackBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFE3E3E8)
    val trackBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF1C1C1E).copy(alpha = 0.05f)
    val thumbFill = if (isDark) Color(0xFF3A3A3C) else Color(0xFFFFFFFF)
    val thumbBorder = if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF1C1C1E).copy(alpha = 0.06f)
    val thumbShadow = if (isDark) Color.Black.copy(alpha = 0.30f) else Color(0xFF1C1C1E).copy(alpha = 0.09f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(color = trackBg, shape = AppleCorners.PillShape)
            .border(width = 0.6.dp, color = trackBorder, shape = AppleCorners.PillShape)
            .clip(AppleCorners.PillShape)
            .padding(innerPad)
    ) {
        // 滑动高对比同心胶囊滑块（Folme 物理弹簧 + 滑行中段轻微液态伸缩 + 点击微弹，120Hz 零重组）
        Canvas(modifier = Modifier.matchParentSize()) {
            val animIdx = animatedIndexState.value
            val (segW, offsetX) = computeSegmentedIndicatorGeometry(
                trackWidthPx = size.width,
                itemCount = options.size,
                selectedIndex = animIdx,
                gapPx = gapPx
            )
            if (segW > 0f) {
                val frac = abs(animIdx - animIdx.toInt()).coerceIn(0f, 1f)
                val flightStretch = sin(PI * frac.toDouble()).toFloat().coerceIn(0f, 1f)
                val pulseScale = thumbPressScale.value
                val drawW = (segW * (1f + 0.045f * flightStretch) * pulseScale).coerceAtMost(size.width)
                val drawH = (size.height * (1f - 0.03f * flightStretch) * pulseScale).coerceAtLeast(1f)
                val centerX = (offsetX + segW * 0.5f)
                    .coerceIn(drawW * 0.5f, (size.width - drawW * 0.5f).coerceAtLeast(drawW * 0.5f))
                val drawLeft = centerX - drawW * 0.5f
                val drawTop = (size.height - drawH) * 0.5f
                val thumbRadius = drawH * 0.5f
                val cr = CornerRadius(thumbRadius, thumbRadius)
                drawRoundRect(
                    color = thumbShadow,
                    topLeft = Offset(drawLeft, drawTop + 1.dp.toPx()),
                    size = Size(drawW, drawH),
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = thumbFill,
                    topLeft = Offset(drawLeft, drawTop),
                    size = Size(drawW, drawH),
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = thumbBorder,
                    topLeft = Offset(drawLeft + 0.5f, drawTop + 0.5f),
                    size = Size((drawW - 1f).coerceAtLeast(0f), (drawH - 1f).coerceAtLeast(0f)),
                    cornerRadius = cr,
                    style = Stroke(width = 0.6.dp.toPx())
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(gapDp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.matchParentSize()
        ) {
            options.forEachIndexed { index, label ->
                val isSelected = index == safeIndex
                val segInteraction = remember { MutableInteractionSource() }
                val isSegPressed by segInteraction.collectIsPressedAsState()
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "segmented_label_color_$index"
                )
                val labelScale by animateFloatAsState(
                    targetValue = when {
                        isSegPressed -> 0.94f
                        isSelected -> 1.02f
                        else -> 0.98f
                    },
                    animationSpec = CONTROL_SETTLE_SPRING,
                    label = "segmented_label_scale_$index"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(height - innerPad * 2)
                        .clip(AppleCorners.PillShape)
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = segInteraction,
                            indication = null,
                            role = Role.Tab
                        ) {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectIndex(index)
                            }
                        }
                        .padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = textColor,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            scaleX = labelScale
                            scaleY = labelScale
                        }
                    )
                }
            }
        }
    }
}

internal data class LiquidSwitchThumbGeometry(
    val thumbLeftPx: Float,
    val thumbWidthPx: Float,
    val thumbHeightPx: Float
)

/**
 * 计算液态开关圆润拨块在不同进度与按压拉伸态下的精确像素几何位置（确保永不越出轨道边界）。
 */
internal fun computeLiquidSwitchThumbGeometry(
    trackWidthPx: Float,
    trackHeightPx: Float,
    paddingPx: Float,
    progress: Float,
    pressStretchFraction: Float
): LiquidSwitchThumbGeometry {
    val safeProgress = progress.coerceIn(0f, 1f)
    val safeStretch = pressStretchFraction.coerceIn(0f, 1f)
    val thumbHeight = (trackHeightPx - paddingPx * 2f).coerceAtLeast(1f)
    val maxStretch = (thumbHeight * 0.22f).coerceAtMost((trackWidthPx - paddingPx * 2f - thumbHeight).coerceAtLeast(0f))
    val thumbWidth = thumbHeight + maxStretch * safeStretch
    val travel = (trackWidthPx - paddingPx * 2f - thumbWidth).coerceAtLeast(0f)
    val left = paddingPx + travel * safeProgress
    return LiquidSwitchThumbGeometry(
        thumbLeftPx = left,
        thumbWidthPx = thumbWidth,
        thumbHeightPx = thumbHeight
    )
}

/**
 * 全应用勾选框与开关共享的 Apple iOS 26 / Folme 物理弹簧规范：
 * 保证主界面勾选、分享弹窗勾选与设置/弹窗液态开关具备一致的轻压微缩与弹性回正节奏。
 */
internal val CONTROL_POP_SPRING = folmeSpringSpec(damping = 0.62f, response = 0.30f)
internal val CONTROL_SETTLE_SPRING = folmeSpringSpec(damping = 0.80f, response = 0.26f)
internal val CONTROL_STRETCH_SPRING = folmeSpringSpec(damping = 0.72f, response = 0.24f)

internal fun computeCheckmarkStrokeFraction(rawProgress: Float): Float =
    rawProgress.coerceIn(0f, 1f)

/**
 * 计算滚动数字计数器单步滚变方向：增大返回 +1（向上滚入），减小返回 -1（向下滚出），不变返回 0。
 */
internal fun computeRollingDigitDirection(previousCount: Int, currentCount: Int): Int = when {
    currentCount > previousCount -> 1
    currentCount < previousCount -> -1
    else -> 0
}

/**
 * 参考 NadeemIqbal/number-flow 与 philipplackner/AnimatedCounterCompose 的逐位滚动数字计数器：
 * - 仅对发生变化的数位做纵轴滚入/滚出（增大上滚、减小下滚），配合 tnum 等宽数字零横向抖动；
 * - 位数增减（如 9 -> 10）通过 animateContentSize 平滑微扩，不产生生硬跳动。
 */
@Composable
fun RollingCounterText(
    count: Int,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = ""
) {
    val reducedMotion = rememberReducedMotionEnabled()
    var oldCount by remember { mutableStateOf(count) }
    val direction = computeRollingDigitDirection(oldCount, count)
    SideEffect {
        oldCount = count
    }

    val effectiveStyle = style.copy(fontFeatureSettings = "tnum")
    val countText = count.toString()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.animateContentSize(
            animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f)
        )
    ) {
        if (prefix.isNotEmpty()) {
            Text(
                text = prefix,
                style = effectiveStyle,
                color = color,
                softWrap = false,
                maxLines = 1
            )
        }
        if (reducedMotion) {
            Text(
                text = countText,
                style = effectiveStyle,
                color = color,
                softWrap = false,
                maxLines = 1
            )
        } else {
            val slideUp = direction >= 0
            for (i in countText.indices) {
                val digitChar = countText[i]
                AnimatedContent(
                    targetState = digitChar,
                    transitionSpec = {
                        val enter = if (slideUp) {
                            slideInVertically(
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                initialOffsetY = { it }
                            ) + fadeIn(tween(durationMillis = 160))
                        } else {
                            slideInVertically(
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                initialOffsetY = { -it }
                            ) + fadeIn(tween(durationMillis = 160))
                        }
                        val exit = if (slideUp) {
                            slideOutVertically(
                                animationSpec = tween(durationMillis = 160, easing = FastOutLinearInEasing),
                                targetOffsetY = { -it }
                            ) + fadeOut(tween(durationMillis = 120))
                        } else {
                            slideOutVertically(
                                animationSpec = tween(durationMillis = 160, easing = FastOutLinearInEasing),
                                targetOffsetY = { it }
                            ) + fadeOut(tween(durationMillis = 120))
                        }
                        (enter togetherWith exit).using(SizeTransform(clip = true))
                    },
                    label = "rolling_digit_$i"
                ) { ch ->
                    Text(
                        text = ch.toString(),
                        style = effectiveStyle,
                        color = color,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
        if (suffix.isNotEmpty()) {
            Text(
                text = suffix,
                style = effectiveStyle,
                color = color,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}

/**
 * 全应用统一的 Apple Cupertino / Reminders 圆形笔触勾选控件（首页与分享弹窗共用）：
 * - 选中时轻压收缩再由 CONTROL_POP_SPRING 弹回 1.0f，实心圆平滑充满；
 * - 对勾由 PathMeasure 沿短斜边→长斜边一笔画出，复用 Path 零 GC 抖动。
 */
@Composable
fun AppleAnimatedCheckCircle(
    isSelected: Boolean,
    activeColor: Color,
    unselectedBorderColor: Color,
    contentDescriptionText: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    enabled: Boolean = true
) {
    val popScale = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(isSelected) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        if (isSelected) {
            popScale.animateTo(0.85f, animationSpec = tween(durationMillis = 55, easing = FastOutLinearInEasing))
            popScale.animateTo(1f, animationSpec = CONTROL_POP_SPRING)
        } else {
            popScale.animateTo(0.92f, animationSpec = tween(durationMillis = 50, easing = FastOutLinearInEasing))
            popScale.animateTo(1f, animationSpec = CONTROL_SETTLE_SPRING)
        }
    }

    val fillProgress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = CONTROL_SETTLE_SPRING,
        label = "check_circle_fill_progress"
    )
    val checkProgress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = if (isSelected) {
            tween(durationMillis = 220, delayMillis = 45, easing = FastOutSlowInEasing)
        } else {
            tween(durationMillis = 100, easing = FastOutLinearInEasing)
        },
        label = "check_mark_stroke_progress"
    )
    val ringColor by animateColorAsState(
        targetValue = if (isSelected) activeColor else unselectedBorderColor,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "check_circle_ring_color"
    )

    val checkTint = accessibleOnAccentColor(activeColor)
    val fullCheckPath = remember { Path() }
    val drawnCheckPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .clip(CircleShape)
            .semantics {
                role = Role.Checkbox
                stateDescription = if (isSelected) "已勾选" else "未勾选"
                contentDescription = contentDescriptionText
            }
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val radius = this.size.minDimension * 0.5f
            val strokePx = (this.size.minDimension * 0.075f).coerceIn(1.5.dp.toPx(), 2.dp.toPx())

            drawCircle(
                color = ringColor,
                radius = radius - strokePx * 0.5f,
                style = Stroke(width = strokePx)
            )

            val fillFrac = fillProgress.coerceIn(0f, 1f)
            if (fillFrac > 0.005f) {
                drawCircle(
                    color = activeColor.copy(alpha = fillFrac),
                    radius = radius * (0.45f + 0.55f * fillFrac)
                )
            }

            val strokeFrac = computeCheckmarkStrokeFraction(checkProgress)
            if (strokeFrac > 0.01f) {
                val w = this.size.width
                val h = this.size.height
                fullCheckPath.rewind()
                fullCheckPath.moveTo(w * 0.28f, h * 0.52f)
                fullCheckPath.lineTo(w * 0.43f, h * 0.67f)
                fullCheckPath.lineTo(w * 0.73f, h * 0.35f)
                pathMeasure.setPath(fullCheckPath, false)
                drawnCheckPath.rewind()
                pathMeasure.getSegment(
                    startDistance = 0f,
                    stopDistance = pathMeasure.length * strokeFrac,
                    destination = drawnCheckPath,
                    startWithMoveTo = true
                )
                drawPath(
                    path = drawnCheckPath,
                    color = checkTint.copy(alpha = (strokeFrac * 1.4f).coerceIn(0f, 1f)),
                    style = Stroke(
                        width = (this.size.minDimension * 0.086f).coerceIn(1.8.dp.toPx(), 2.3.dp.toPx()),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

/**
 * 源自 alexzhirkevich/compose-cupertino（CupertinoSwitch）的纯正 Apple iOS 原生开关：
 * - 经典 51×31dp 比例 + 纯白不透明正圆滑块（27dp，绝不发灰发脏、绝不溢出轨道）；
 * - 基于标准 MutableInteractionSource toggleable，绝不抢占 HorizontalPager 左右翻页或 LazyColumn 上下滚动；
 * - 按压或轻点切换时滑块呈 iOS 原生克制的单侧微拉长（~15%），并沿干脆阻尼弹簧平滑滑移落位。
 */
@Composable
fun LiquidSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    checkedTrackColor: Color? = null,
    enabled: Boolean = true
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val activeTrackColor = checkedTrackColor ?: if (isDark) AppleGreenDark else AppleGreenLight
    val inactiveTrackColor = if (isDark) Color(0xFF39393D) else Color(0xFFE5E5EA)

    val progressState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = folmeSpringSpec(damping = 0.82f, response = 0.27f),
        label = "cupertino_switch_progress"
    )
    val pressStretchState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = CONTROL_STRETCH_SPRING,
        label = "cupertino_switch_press_stretch"
    )

    // 轻点切换时同样触发一次极克制的 ~15% 单侧拉长微脉动，让点按与长按具备一致的 Apple 原生阻尼质感
    val tapStretchAnim = remember { Animatable(0f) }
    var initialized by remember { mutableStateOf(false) }
    LaunchedEffect(checked) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        tapStretchAnim.animateTo(0.70f, animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing))
        tapStretchAnim.animateTo(0f, animationSpec = CONTROL_SETTLE_SPRING)
    }

    Canvas(
        modifier = modifier
            .size(width = 51.dp, height = 31.dp)
            .graphicsLayer {
                alpha = if (enabled) 1f else 0.45f
            }
            .clip(AppleCorners.PillShape)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { next ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(next)
                }
            )
    ) {
        val progress = progressState.value.coerceIn(0f, 1f)
        val radius = size.height * 0.5f
        val trackColor = lerp(inactiveTrackColor, activeTrackColor, progress)

        // 1. 纯正 Apple 胶囊轨道
        drawRoundRect(
            color = trackColor,
            cornerRadius = CornerRadius(radius, radius)
        )

        // 2. 纯白不透明正圆滑块（按压/切换时仅在轨道内做克制微拉长，严格不越界、零发灰脏色）
        val padPx = 2.dp.toPx()
        val combinedStretch = maxOf(pressStretchState.value, tapStretchAnim.value).coerceIn(0f, 1f) * 0.72f
        val geom = computeLiquidSwitchThumbGeometry(
            trackWidthPx = size.width,
            trackHeightPx = size.height,
            paddingPx = padPx,
            progress = progress,
            pressStretchFraction = combinedStretch
        )
        val thumbRadius = geom.thumbHeightPx * 0.5f

        // Apple 原生双层细腻接触微影（纯 Canvas 绘制，零硬件白框）
        drawRoundRect(
            color = Color.Black.copy(alpha = if (isDark) 0.24f else 0.08f),
            topLeft = Offset(geom.thumbLeftPx, padPx + 1.4.dp.toPx()),
            size = Size(geom.thumbWidthPx, geom.thumbHeightPx),
            cornerRadius = CornerRadius(thumbRadius, thumbRadius)
        )
        drawRoundRect(
            color = Color.Black.copy(alpha = if (isDark) 0.18f else 0.11f),
            topLeft = Offset(geom.thumbLeftPx, padPx + 0.6.dp.toPx()),
            size = Size(geom.thumbWidthPx, geom.thumbHeightPx),
            cornerRadius = CornerRadius(thumbRadius, thumbRadius)
        )
        // 纯净不透明瓷白滑块本体
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(geom.thumbLeftPx, padPx),
            size = Size(geom.thumbWidthPx, geom.thumbHeightPx),
            cornerRadius = CornerRadius(thumbRadius, thumbRadius)
        )
    }
}
