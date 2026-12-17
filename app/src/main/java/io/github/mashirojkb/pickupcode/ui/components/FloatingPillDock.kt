package io.github.mashirojkb.pickupcode.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenButtonDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.FloatingLiquidGlassSurface
import io.github.mashirojkb.pickupcode.ui.theme.LocalLiquidGlassBackdropState
import io.github.mashirojkb.pickupcode.ui.theme.createLiquidGlassRenderEffect
import io.github.mashirojkb.pickupcode.ui.theme.rememberLiquidGlassRuntimeShader
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled
import kotlinx.coroutines.channels.Channel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * 底部液态玻璃悬浮导航栏主标签页
 */
enum class AppTab {
    HOME,
    SETTINGS
}

private enum class BottomDockMode {
    NAV_DOCK,
    BATCH_PICKUP,
    HIDDEN
}

private val DOCK_WIDTH = 288.dp
private val DOCK_HEIGHT = 64.dp
private val DOCK_INNER_PADDING = 5.dp
private val TAB_SLOT_WIDTH = 107.dp
private val CENTER_ADD_SIZE = 50.dp
private val CENTER_ADD_GAP = 7.dp

// 严格对齐 FlClash（prism_ui/lib/navigation_dock.dart）核心物理常量并适配双标签 171dp 跨距
private const val LENS_GROWTH_DP = 7.5f
private const val LENS_MAGNIFY = 0.16f
private const val LIFT_SNAP = 0.975f
private const val LIFT_RELEASE = 0.04f
private const val JELLY_SPEED = 3.0f
private const val JELLY_STRETCH = 0.20f
private const val JELLY_BRAKE = 25.0f
private const val JELLY_SQUASH = 0.12f
private const val JELLY_ASPECT = 1.25f
private const val JELLY_REST = 3e-3f
private const val GLOW_REACH_DP = 28f
private const val GLOW_GROWTH = 3.0f
private const val GLOW_PEAK = 0.075f
private const val GLOW_WASH = 0.7f
private const val MAX_OVERDRAG_DP = 14f
private const val PULL_LIMIT_RATIO = 7f / 32f
private const val PULL_STRETCH = 0.5f
private const val PRESS_GROWTH_RATIO = 1f / 8f
private const val MAX_PRESS_GROWTH_DP = 16f
private const val FLING_PROJECTION_SEC = 0.10f

/**
 * 阻尼谐振弹簧参数（与 Flutter SpringDescription.withDurationAndBounce / withDampingRatio 完全同构）
 */
internal data class DockSpringSpec(
    val stiffness: Float,
    val dampingRatio: Float
) {
    val damping: Float = 2f * dampingRatio * sqrt(stiffness)

    companion object {
        fun fromDurationAndBounce(durationSec: Float, bounce: Float = 0f): DockSpringSpec {
            val omega = (2.0 * PI / durationSec.coerceAtLeast(0.01f)).toFloat()
            val ratio = (1f - bounce).coerceIn(0.05f, 2f)
            return DockSpringSpec(stiffness = omega * omega, dampingRatio = ratio)
        }
    }
}

internal val DOCK_TRAVEL_SPRING = DockSpringSpec.fromDurationAndBounce(0.38f, bounce = 0.10f)
internal val DOCK_FOLLOW_SPRING = DockSpringSpec(stiffness = 1024f, dampingRatio = 0.90f)
internal val DOCK_LIFT_UP_SPRING = DockSpringSpec.fromDurationAndBounce(0.25f, bounce = 0.12f)
internal val DOCK_LIFT_DROP_SPRING = DockSpringSpec.fromDurationAndBounce(0.36f, bounce = 0.22f)
internal val DOCK_JELLY_SPRING = DockSpringSpec(stiffness = 100f, dampingRatio = 0.40f)
internal val DOCK_PRESS_SPRING = DockSpringSpec(stiffness = 311f, dampingRatio = 0.593f)
internal val DOCK_RELEASE_SPRING = DockSpringSpec(stiffness = 311f, dampingRatio = 0.66f)
internal val DOCK_TRACK_SPRING = DockSpringSpec.fromDurationAndBounce(0.12f, bounce = 0f)
internal val DOCK_GLOW_IN_SPRING = DockSpringSpec.fromDurationAndBounce(0.10f, bounce = 0f)
internal val DOCK_GLOW_OUT_SPRING = DockSpringSpec.fromDurationAndBounce(0.50f, bounce = 0f)

/**
 * 锚点解析时间阻尼谐振弹簧（与 FlClash/Flutter SpringSimulation 完全同构）：
 * 每次 springTo 锁定当前位置与速度锚点 (anchorX, anchorV)，按累计时间 t 精确解析求值，
 * 零累积误差、支持任意 60/90/120Hz 刷新率无条件稳定。
 */
internal class PhysicsSpring(
    initialValue: Float,
    private val restTolerance: Float = 0.001f
) {
    var value: Float = initialValue
        private set
    var velocity: Float = 0f
        private set
    var acceleration: Float = 0f
        private set
    var target: Float = initialValue
        private set
    var isSettled: Boolean = true
        private set

    private var spec: DockSpringSpec = DOCK_TRAVEL_SPRING
    private var anchorX: Float = 0f
    private var anchorV: Float = 0f
    private var elapsedSec: Float = 0f

    fun springTo(newTarget: Float, newSpec: DockSpringSpec) {
        val omega = sqrt(newSpec.stiffness)
        target = newTarget
        spec = newSpec
        anchorX = value - newTarget
        anchorV = velocity
        elapsedSec = 0f
        if (abs(anchorX) <= restTolerance && abs(anchorV) <= restTolerance * omega) {
            value = target
            velocity = 0f
            acceleration = 0f
            isSettled = true
        } else {
            acceleration = spec.stiffness * (target - value) - spec.damping * velocity
            isSettled = false
        }
    }

    fun jumpTo(newValue: Float) {
        value = newValue
        target = newValue
        velocity = 0f
        acceleration = 0f
        anchorX = 0f
        anchorV = 0f
        elapsedSec = 0f
        isSettled = true
    }

    fun step(dtSec: Float): Boolean {
        if (isSettled) return false
        elapsedSec += dtSec.coerceIn(0.0005f, 0.05f)
        val t = elapsedSec
        val x0 = anchorX
        val v0 = anchorV
        val k = spec.stiffness
        val zeta = spec.dampingRatio
        val omega = sqrt(k)

        val nextX: Float
        val nextV: Float
        when {
            zeta < 0.9999f -> {
                val omegaD = omega * sqrt(1f - zeta * zeta)
                val decay = exp(-zeta * omega * t)
                val c1 = x0
                val c2 = (v0 + zeta * omega * x0) / omegaD
                val cosT = cos(omegaD * t)
                val sinT = sin(omegaD * t)
                nextX = decay * (c1 * cosT + c2 * sinT)
                nextV = decay * ((c2 * omegaD - c1 * zeta * omega) * cosT -
                    (c1 * omegaD + c2 * zeta * omega) * sinT)
            }

            zeta > 1.0001f -> {
                val root = omega * sqrt(zeta * zeta - 1f)
                val r1 = -zeta * omega + root
                val r2 = -zeta * omega - root
                val c2 = (r1 * x0 - v0) / (r1 - r2)
                val c1 = x0 - c2
                val e1 = exp(r1 * t)
                val e2 = exp(r2 * t)
                nextX = c1 * e1 + c2 * e2
                nextV = c1 * r1 * e1 + c2 * r2 * e2
            }

            else -> {
                val decay = exp(-omega * t)
                val c1 = x0
                val c2 = v0 + omega * x0
                nextX = decay * (c1 + c2 * t)
                nextV = decay * (c2 - omega * (c1 + c2 * t))
            }
        }

        value = target + nextX
        velocity = nextV
        acceleration = k * (target - value) - spec.damping * velocity

        if (abs(nextX) <= restTolerance && abs(nextV) <= restTolerance * omega) {
            value = target
            velocity = 0f
            acceleration = 0f
            isSettled = true
            return false
        }
        return true
    }
}

internal fun dockSaturate(value: Float): Float = 1f - 2f / (exp(2f * value) + 1f)

/**
 * 完整复刻 FlClash _wobble 的速度拉伸 + 刹车挤压目标形变：
 * - 高速移动时返回正值（横向拉伸、纵向按 1.4 比例压扁）；
 * - 接近目标急停刹车（-acc * sign(v) > 0）时反转为负值（横向压扁、纵向微鼓），产生真实液滴惯性。
 */
internal fun computeWobbleTarget(velocity: Float, acceleration: Float): Float {
    val braking = max(0f, -acceleration * sign(velocity))
    return JELLY_STRETCH * dockSaturate(abs(velocity) / JELLY_SPEED) -
        JELLY_SQUASH * dockSaturate(braking / JELLY_BRAKE)
}

/**
 * 复刻 FlClash _DockLayout.lensRect：
 * 抬起时四周各向外膨胀 8dp（总计 +16dp），同时叠加速度拉伸/刹车挤压果冻形变（1.4 倍纵向体积守恒反变形）。
 */
internal fun computeLensRectPx(
    position: Float,
    stretch: Float,
    lift: Float,
    tabWidthPx: Float,
    innerHeightPx: Float,
    maxLensOffsetPx: Float,
    lensGrowthPx: Float
): Rect {
    // 允许长按回弹末端出现极轻微的负向压缩缓冲（-0.18..1.15），让液滴落回托盘具有真实液体惯性
    val safeLift = lift.coerceIn(-0.18f, 1.15f)
    val growth = lensGrowthPx * 2f * safeLift
    val width = ((tabWidthPx + growth) * (1f + stretch)).coerceAtLeast(tabWidthPx * 0.6f)
    val height = ((innerHeightPx + growth) * (1f - stretch * JELLY_ASPECT)).coerceAtLeast(innerHeightPx * 0.6f)
    val centerX = tabWidthPx * 0.5f + position * maxLensOffsetPx
    val centerY = innerHeightPx * 0.5f
    return Rect(
        left = centerX - width * 0.5f,
        top = centerY - height * 0.5f,
        right = centerX + width * 0.5f,
        bottom = centerY + height * 0.5f
    )
}

/**
 * 复刻 FlClash 橡皮筋越界阻尼曲线
 */
internal fun rubberBandDragOffset(overshootPx: Float, limitPx: Float): Float {
    if (limitPx <= 0f || overshootPx == 0f) return 0f
    val absOver = abs(overshootPx)
    val pull = 1f - 1f / (absOver * 0.55f / limitPx + 1f)
    return limitPx * pull * if (overshootPx >= 0f) 1f else -1f
}

/**
 * 导航底栏 7 弹簧协同物理状态机（仅在运动期唤醒 120Hz 帧循环，静止后零帧耗电）
 */
@Stable
internal class DockPhysicsController(initialPosition: Float) {
    val lens = PhysicsSpring(initialPosition, restTolerance = 0.0008f)
    val lift = PhysicsSpring(0f, restTolerance = 0.001f)
    val jelly = PhysicsSpring(0f, restTolerance = JELLY_REST)
    val swell = PhysicsSpring(0f, restTolerance = 0.001f)
    val stretch = PhysicsSpring(0f, restTolerance = 0.05f)
    val glow = PhysicsSpring(0f, restTolerance = 0.002f)
    val glowSpread = PhysicsSpring(0f, restTolerance = 0.002f)

    var pointerActive: Boolean = false
    var dropping: Boolean = false
    var reducedMotion: Boolean = false
    var glowCenter by mutableStateOf(Offset.Unspecified)
    var frameTick by mutableLongStateOf(0L)
        private set

    private val wakeChannel = Channel<Unit>(Channel.CONFLATED)

    fun wake() {
        wakeChannel.trySend(Unit)
    }

    suspend fun awaitWake() {
        wakeChannel.receive()
    }

    fun hasActiveSprings(): Boolean =
        !lens.isSettled ||
            !lift.isSettled ||
            !jelly.isSettled ||
            !swell.isSettled ||
            !stretch.isSettled ||
            !glow.isSettled ||
            !glowSpread.isSettled ||
            dropping

    fun onExternalTabChanged(targetPos: Float) {
        if (!pointerActive && abs(lens.target - targetPos) > 0.001f) {
            if (reducedMotion) {
                dropping = false
                lift.jumpTo(0f)
                jelly.jumpTo(0f)
                lens.jumpTo(targetPos)
                frameTick++
                return
            }
            dropping = true
            lift.springTo(1f, DOCK_LIFT_UP_SPRING)
            lens.springTo(targetPos, DOCK_TRAVEL_SPRING)
            wake()
        }
    }

    fun onPointerDown(targetPos: Float, localPos: Offset) {
        pointerActive = true
        dropping = false
        glowCenter = localPos
        if (reducedMotion) {
            lens.jumpTo(targetPos)
            lift.jumpTo(0f)
            jelly.jumpTo(0f)
            swell.jumpTo(0f)
            stretch.jumpTo(0f)
            frameTick++
            return
        }
        glowSpread.jumpTo(0f)
        glow.springTo(1f, DOCK_GLOW_IN_SPRING)
        swell.springTo(1f, DOCK_PRESS_SPRING)
        lift.springTo(1f, DOCK_LIFT_UP_SPRING)
        lens.springTo(targetPos, DOCK_TRAVEL_SPRING)
        wake()
    }

    fun onPointerDrag(
        dragPosition: Float,
        localPos: Offset,
        rubberStretchPx: Float
    ) {
        glowCenter = localPos
        if (reducedMotion) {
            lens.jumpTo(dragPosition.coerceIn(0f, 1f))
            frameTick++
            return
        }
        stretch.springTo(rubberStretchPx, DOCK_TRACK_SPRING)
        lens.springTo(dragPosition, DOCK_FOLLOW_SPRING)
        wake()
    }

    fun onPointerRelease(finalTargetPos: Float) {
        pointerActive = false
        if (reducedMotion) {
            dropping = false
            lens.jumpTo(finalTargetPos)
            lift.jumpTo(0f)
            jelly.jumpTo(0f)
            swell.jumpTo(0f)
            stretch.jumpTo(0f)
            glow.jumpTo(0f)
            glowSpread.jumpTo(0f)
            frameTick++
            return
        }
        dropping = true
        lens.springTo(finalTargetPos, DOCK_TRAVEL_SPRING)
        swell.springTo(0f, DOCK_RELEASE_SPRING)
        stretch.springTo(0f, DOCK_RELEASE_SPRING)
        glow.springTo(0f, DOCK_GLOW_OUT_SPRING)
        glowSpread.springTo(1f, DOCK_GLOW_OUT_SPRING)
        maybeDropLift()
        wake()
    }

    internal fun maybeDropLift() {
        if (!dropping || pointerActive || lift.value < LIFT_SNAP) return
        if (abs(lens.target - lens.value) > LIFT_RELEASE) return
        dropping = false
        lift.springTo(0f, DOCK_LIFT_DROP_SPRING)
    }

    fun step(dtSec: Float) {
        lens.step(dtSec)
        val wobbleTarget = computeWobbleTarget(lens.velocity, lens.acceleration)
        if (abs(wobbleTarget - jelly.target) > 0.0005f) {
            jelly.springTo(wobbleTarget, DOCK_JELLY_SPRING)
        }
        jelly.step(dtSec)
        lift.step(dtSec)
        maybeDropLift()
        swell.step(dtSec)
        stretch.step(dtSec)
        glow.step(dtSec)
        glowSpread.step(dtSec)
        frameTick++
    }
}

/**
 * 全局底部液态玻璃悬浮交互中枢：
 * 1. 普通模式下展示三段式实时折射液态玻璃底栏（左「首页」· 中圆形「+」· 右「设置」齿轮），
 *    完整复刻 FlClash 7 弹簧液滴物理（抬起水滴透镜、速度拉伸/刹车挤压果冻惯性、双层 EvenOdd 剪裁放大、指尖漫射光晕与松手扩散）；
 * 2. 首页勾选待取件时，平滑淡换为同高度液态玻璃批量操作胶囊（红删除圆钮 + 绿「确认已取 (N)」）；
 * 3. 分享选择模式下隐藏底栏，由顶栏「全选」「分享已选」「取消」统一承接，瞬态提示均通过系统 Toast 呈现。
 */
@Composable
fun HomeBottomFloatingBar(
    currentTab: AppTab,
    selectedCount: Int,
    isShareSelectionMode: Boolean,
    onSelectTab: (AppTab) -> Unit,
    onReselectTab: (AppTab) -> Unit,
    onQuickAddClick: () -> Unit,
    onConfirmPickedUp: () -> Unit,
    onDeleteSelected: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val confirmGreen = if (isDark) AppleGreenButtonDark else AppleGreenLight
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight

    val dockMode = when {
        currentTab == AppTab.HOME && isShareSelectionMode -> BottomDockMode.HIDDEN
        currentTab == AppTab.HOME && selectedCount > 0 -> BottomDockMode.BATCH_PICKUP
        else -> BottomDockMode.NAV_DOCK
    }

    val lastSelectedCountHolder = remember {
        object {
            var count: Int = 1
        }
    }
    if (selectedCount > 0) {
        lastSelectedCountHolder.count = selectedCount
    }
    val displayedSelectedCount = if (selectedCount > 0) selectedCount else lastSelectedCountHolder.count

    // 主底栏全模式统一采用 MaterialFadeThrough 顺序淡换，所有模式锁定 DOCK_HEIGHT = 64.dp
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
    ) {
        AnimatedContent(
            targetState = dockMode,
            transitionSpec = {
                materialFadeThrough(
                    durationMillis = 240,
                    initialScale = 0.92f,
                    transformOrigin = TransformOrigin(0.5f, 0.7f)
                )
            },
            contentAlignment = Alignment.Center,
            label = "bottom_dock_mode_transition"
        ) { mode ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.height(DOCK_HEIGHT)
            ) {
                when (mode) {
                    BottomDockMode.NAV_DOCK -> {
                        LiquidGlassNavigationDock(
                            currentTab = currentTab,
                            onSelectTab = onSelectTab,
                            onReselectTab = onReselectTab,
                            onQuickAddClick = onQuickAddClick
                        )
                    }

                    BottomDockMode.BATCH_PICKUP -> {
                        LiquidGlassBatchActionDock(
                            selectedCount = displayedSelectedCount,
                            deleteRed = deleteRed,
                            confirmGreen = confirmGreen,
                            onDeleteSelected = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDeleteSelected()
                            },
                            onConfirmPickedUp = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onConfirmPickedUp()
                            }
                        )
                    }

                    BottomDockMode.HIDDEN -> {
                        Spacer(modifier = Modifier.height(DOCK_HEIGHT))
                    }
                }
            }
        }
    }
}

/**
 * 完整复刻 FlClash（prism_ui/lib/navigation_dock.dart）液态动力学与双层透镜的三段式悬浮底栏：
 * - 7 弹簧协同：lens（旅行/拖拽跟踪）+ lift（水滴抬起与到站缓落）+ jelly（速度拉伸/刹车挤压）+
 *   swell（按压整栏微胀）+ stretch（越界橡皮筋拉动）+ glow/glowSpread（指尖漫射光晕与松手 4 倍扩散）；
 * - 双层 EvenOdd 剪裁渲染：透镜外原色 1.0×，透镜内强调色 1.16× 实时放大 + AGSL 棱边色散外折水滴。
 */
@Composable
private fun LiquidGlassNavigationDock(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onReselectTab: (AppTab) -> Unit,
    onQuickAddClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotionEnabled()
    val backdropState = LocalLiquidGlassBackdropState.current

    val latestCurrentTab by rememberUpdatedState(currentTab)
    val latestOnSelectTab by rememberUpdatedState(onSelectTab)
    val latestOnReselectTab by rememberUpdatedState(onReselectTab)

    val dockWidthPx = with(density) { DOCK_WIDTH.toPx() }
    val dockHeightPx = with(density) { DOCK_HEIGHT.toPx() }
    val innerPadPx = with(density) { DOCK_INNER_PADDING.toPx() }
    val tabWidthPx = with(density) { TAB_SLOT_WIDTH.toPx() }
    val innerWidthPx = dockWidthPx - innerPadPx * 2f
    val innerHeightPx = dockHeightPx - innerPadPx * 2f
    val maxLensOffsetPx = (innerWidthPx - tabWidthPx).coerceAtLeast(1f)
    val lensGrowthPx = with(density) { LENS_GROWTH_DP.dp.toPx() }
    val overdragLimitPos = with(density) { MAX_OVERDRAG_DP.dp.toPx() } / maxLensOffsetPx
    val pullLimitPx = dockHeightPx * PULL_LIMIT_RATIO
    val dragSlopPx = with(density) { 10.dp.toPx() }
    val maxPressGrowthPx = with(density) { MAX_PRESS_GROWTH_DP.dp.toPx() }
    val dockMaxSwell = min(PRESS_GROWTH_RATIO * 2f, maxPressGrowthPx / dockWidthPx)
    val glowBaseReachPx = with(density) { GLOW_REACH_DP.dp.toPx() }

    // 静态固定测量尺寸（静止托盘 = 107x54dp；抬起水晶水滴 = 122x69dp），动画全程零布局零重组，仅在 GPU graphicsLayer 内亚像素缩放平移
    val restWidthPx = tabWidthPx.roundToInt().coerceAtLeast(1)
    val restHeightPx = innerHeightPx.roundToInt().coerceAtLeast(1)
    val raisedWidthPx = (tabWidthPx + lensGrowthPx * 2f).roundToInt().coerceAtLeast(1)
    val raisedHeightPx = (innerHeightPx + lensGrowthPx * 2f).roundToInt().coerceAtLeast(1)
    val raisedBaseLeftPx = ((tabWidthPx - raisedWidthPx) * 0.5f).roundToInt()
    val raisedBaseTopPx = ((innerHeightPx - raisedHeightPx) * 0.5f).roundToInt()
    val restStaticCenterX = restWidthPx * 0.5f
    val restStaticCenterY = restHeightPx * 0.5f
    val raisedStaticCenterX = raisedBaseLeftPx + raisedWidthPx * 0.5f
    val raisedStaticCenterY = raisedBaseTopPx + raisedHeightPx * 0.5f

    val physics = remember {
        DockPhysicsController(initialPosition = if (currentTab == AppTab.HOME) 0f else 1f)
    }
    physics.reducedMotion = reducedMotion

    LaunchedEffect(currentTab) {
        physics.onExternalTabChanged(if (currentTab == AppTab.HOME) 0f else 1f)
    }

    // 120Hz 按需帧物理引擎（仅弹簧活跃期步进，静止自动挂起零耗电）
    LaunchedEffect(physics) {
        while (true) {
            if (!physics.hasActiveSprings()) {
                physics.awaitWake()
            }
            var lastNanos = 0L
            while (physics.hasActiveSprings()) {
                withFrameNanos { frameNanos ->
                    val dt = if (lastNanos == 0L) {
                        1f / 120f
                    } else {
                        ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
                    }
                    lastNanos = frameNanos
                    physics.step(dt)
                }
            }
        }
    }

    // 仅在跨过 0.5 边界时触发一次齿轮旋转状态切换（避免每帧重组）
    val visualSettingsActive by remember(physics) {
        derivedStateOf {
            @Suppress("UNUSED_VARIABLE")
            val ignored = physics.frameTick
            physics.lens.value >= 0.5f
        }
    }
    val gearRotationState = animateFloatAsState(
        targetValue = if (visualSettingsActive) 45f else 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 340f
        ),
        label = "dock_gear_rotation"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val inactiveColor = if (isDark) {
        Color(0xFFE2E8F0).copy(alpha = 0.84f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.88f)
    }
    val platterBaseColor = remember(isDark) {
        if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF0F172A).copy(alpha = 0.085f)
    }
    val lensFallBackFillBrush = remember(isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.18f else 0.42f),
                Color.Transparent,
                Color.White.copy(alpha = if (isDark) 0.10f else 0.22f)
            )
        )
    }
    val lensFallBackRimBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.06f),
                    Color.White.copy(alpha = 0.26f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color(0xFF007AFF).copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.65f)
                )
            )
        }
    }

    // 录制底栏自身磨砂玻璃表面与透镜内放大图标层，供抬起水滴透镜实现真实二次外折与 3.6dp 色散弯曲
    val dockGlassLayer = rememberGraphicsLayer()
    val magnifiedItemsLayer = rememberGraphicsLayer()
    val lensShader = rememberLiquidGlassRuntimeShader()
    val lensContentShader = rememberLiquidGlassRuntimeShader()
    var dockRootOrigin by remember { mutableStateOf(Offset.Zero) }

    // 预分配复用剪裁路径，动画全程零堆内存分配
    val outsideClipPath = remember { Path() }
    val insideClipPath = remember { Path() }

    val lensBevelPx = with(density) { 6.5.dp.toPx() }
    val lensRefractionPx = with(density) { (-4.5f).dp.toPx() }
    val lensDispersionPx = with(density) { 6.5.dp.toPx() }
    val lensRimWidthPx = with(density) { 1.4.dp.toPx() }
    val lensLineWidthPx = with(density) { 0.67.dp.toPx() }

    // 静态缓存水滴透镜 AGSL RenderEffect（仅随尺寸与主题构建一次，120Hz 交互全程零重建零卡顿）
    val cachedRaisedLensEffect = remember(lensShader, raisedWidthPx, raisedHeightPx, isDark) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensShader != null) {
            createLiquidGlassRenderEffect(
                shader = lensShader,
                blurEffect = null,
                widthPx = raisedWidthPx.toFloat(),
                heightPx = raisedHeightPx.toFloat(),
                radiusPx = raisedHeightPx * 0.5f,
                bevelPx = lensBevelPx,
                refractionPx = lensRefractionPx,
                dispersionPx = lensDispersionPx,
                saturation = 1.04f,
                brightness = if (isDark) 1.22f else 1.04f,
                tint = Color.Transparent,
                contrast = 0f,
                rimStrength = if (isDark) 0.40f else 0.70f,
                rimWidthPx = lensRimWidthPx,
                rimTail = 0.18f,
                rimFocus = 0f,
                rimAdded = 0.36f,
                endShade = 0.03f,
                lineWidthPx = lensLineWidthPx,
                hairline = if (isDark) 0.22f else 0.14f,
                hairlineSide = if (isDark) 0.22f else 0.16f
            )
        } else {
            null
        }
    }

    val lensContentBevelPx = with(density) { 11.2.dp.toPx() }
    val lensContentRefractionPx = with(density) { 14f.dp.toPx() }
    val lensContentDispersionPx = with(density) { 3.6.dp.toPx() }
    val cachedLensContentEffect = remember(lensContentShader, raisedWidthPx, raisedHeightPx, isDark) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensContentShader != null) {
            createLiquidGlassRenderEffect(
                shader = lensContentShader,
                blurEffect = null,
                widthPx = raisedWidthPx.toFloat(),
                heightPx = raisedHeightPx.toFloat(),
                radiusPx = raisedHeightPx * 0.5f,
                bevelPx = lensContentBevelPx,
                refractionPx = lensContentRefractionPx,
                dispersionPx = lensContentDispersionPx,
                saturation = 1.0f,
                brightness = if (isDark) 1.24f else 1.0f,
                tint = Color.Transparent,
                contrast = 0f,
                rimStrength = 0f,
                rimWidthPx = lensRimWidthPx,
                rimTail = 0f,
                rimFocus = 0f,
                rimAdded = 0f,
                endShade = 0f,
                lineWidthPx = lensLineWidthPx,
                hairline = 0f,
                hairlineSide = 0f
            )
        } else {
            null
        }
    }

    // 抽离纯绘制阶段读取的实时几何/光学辅助闭包（零重组触发）
    fun currentLensRect(): Rect = computeLensRectPx(
        position = physics.lens.value,
        stretch = physics.jelly.value,
        lift = physics.lift.value.coerceIn(-0.18f, 1.15f),
        tabWidthPx = tabWidthPx,
        innerHeightPx = innerHeightPx,
        maxLensOffsetPx = maxLensOffsetPx,
        lensGrowthPx = lensGrowthPx
    )

    fun currentOpticalLift(): Float {
        val c = physics.lift.value.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    val shadowBaseAlpha = if (isDark) 0.20f else 0.06f

    FloatingLiquidGlassSurface(
        cornerRadius = AppleCorners.Pill,
        glowOverlay = {
            @Suppress("UNUSED_VARIABLE")
            val ignored = physics.frameTick
            val gv = physics.glow.value.coerceIn(0f, 1f)
            val strength = GLOW_PEAK * gv * gv
            if (strength > 0.0005f) {
                val spread = physics.glowSpread.value.coerceIn(0f, 1.2f)
                val radiusPx = (glowBaseReachPx * (1f + GLOW_GROWTH * spread) * 1.85f).coerceAtLeast(1f)
                val center = physics.glowCenter.let {
                    if (it == Offset.Unspecified) Offset(size.width * 0.5f, size.height * 0.5f) else it
                }
                drawRect(
                    color = Color.White.copy(alpha = (strength * GLOW_WASH).coerceIn(0f, 0.22f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (strength * (1f - GLOW_WASH) * 2.2f).coerceIn(0f, 0.28f)),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radiusPx
                    ),
                    center = center,
                    radius = radiusPx
                )
            }
        },
        elevation = 16.dp,
        clipContent = false,
        backdropRecorder = dockGlassLayer,
        modifier = Modifier
            .width(DOCK_WIDTH)
            .height(DOCK_HEIGHT)
            .onGloballyPositioned { coords ->
                dockRootOrigin = coords.positionInRoot()
            }
            .graphicsLayer {
                @Suppress("UNUSED_VARIABLE")
                val ignored = physics.frameTick
                val swellValue = physics.swell.value
                val stretchValue = physics.stretch.value
                val dockScaleBase = 1f + swellValue * dockMaxSwell
                scaleX = dockScaleBase * (1f + abs(stretchValue) / dockWidthPx * PULL_STRETCH)
                scaleY = dockScaleBase
                translationX = stretchValue
            }
            .pointerInput(dockWidthPx, maxLensOffsetPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downX = down.position.x
                    // 中央圆形加号区域由 ElasticPress 圆形按钮独立接管
                    val centerMinX = innerPadPx + tabWidthPx
                    val centerMaxX = dockWidthPx - innerPadPx - tabWidthPx
                    if (downX in centerMinX..centerMaxX) {
                        return@awaitEachGesture
                    }

                    val initialTab = if (downX < dockWidthPx * 0.5f) AppTab.HOME else AppTab.SETTINGS
                    var trackedTab = initialTab
                    val startX = downX
                    val activeTabCenterX = innerPadPx + tabWidthPx * 0.5f +
                        (if (latestCurrentTab == AppTab.HOME) 0f else maxLensOffsetPx)
                    // 在已选标签偏边缘按下微动时保留抓取偏置并在跨栏滑移中自然消解，杜绝水滴骤然左/右跳移
                    val initialGrabOffsetPx = if (initialTab == latestCurrentTab) {
                        (downX - activeTabCenterX).coerceIn(-tabWidthPx * 0.35f, tabWidthPx * 0.35f)
                    } else {
                        0f
                    }
                    var lastPosition = down.position
                    var isDragging = false
                    var releasedCleanly = false
                    val tapVerticalMarginPx = with(density) { 26.dp.toPx() }
                    val velocityTracker = VelocityTracker().apply {
                        addPosition(down.uptimeMillis, down.position)
                    }

                    physics.onPointerDown(
                        targetPos = if (initialTab == AppTab.HOME) 0f else 1f,
                        localPos = down.position
                    )

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        lastPosition = change.position
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        if (!change.pressed) {
                            releasedCleanly = !change.isConsumed
                            break
                        }
                        physics.glowCenter = change.position
                        val deltaX = change.position.x - startX
                        if (!isDragging && abs(deltaX) > dragSlopPx) {
                            isDragging = true
                        }
                        if (isDragging) {
                            change.consume()
                            val grabFade = (1f - abs(deltaX) / (tabWidthPx * 0.75f)).coerceIn(0f, 1f)
                            val effectiveX = change.position.x - initialGrabOffsetPx * grabFade
                            val localX = effectiveX - innerPadPx - tabWidthPx * 0.5f
                            val rawPos = localX / maxLensOffsetPx
                            val bandedPos = when {
                                rawPos < 0f -> rubberBandDragOffset(rawPos, overdragLimitPos)
                                rawPos > 1f -> 1f + rubberBandDragOffset(rawPos - 1f, overdragLimitPos)
                                else -> rawPos
                            }
                            val edgeOvershoot = change.position.x - change.position.x.coerceIn(0f, dockWidthPx)
                            val rubberStretch = rubberBandDragOffset(edgeOvershoot, pullLimitPx)
                            physics.onPointerDrag(
                                dragPosition = bandedPos,
                                localPos = change.position,
                                rubberStretchPx = rubberStretch
                            )
                            val crossedTab = if (bandedPos < 0.5f) AppTab.HOME else AppTab.SETTINGS
                            if (crossedTab != trackedTab) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                trackedTab = crossedTab
                            }
                        }
                    }

                    // 复刻 FlClash _fling：轻甩 100ms 速度前瞻投射至目标标签
                    val committedTab: AppTab? = if (isDragging) {
                        val vx = velocityTracker.calculateVelocity().x
                        val lead = (vx / maxLensOffsetPx) * FLING_PROJECTION_SEC
                        val projected = (physics.lens.target + lead).coerceIn(0f, 1f)
                        val flingTab = if (projected < 0.5f) AppTab.HOME else AppTab.SETTINGS
                        if (flingTab != trackedTab) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        flingTab
                    } else if (releasedCleanly &&
                        lastPosition.y in -tapVerticalMarginPx..(dockHeightPx + tapVerticalMarginPx)
                    ) {
                        initialTab
                    } else {
                        null
                    }

                    val finalTab = committedTab ?: latestCurrentTab
                    physics.onPointerRelease(if (finalTab == AppTab.HOME) 0f else 1f)

                    if (committedTab != null) {
                        if (committedTab != latestCurrentTab) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnSelectTab(committedTab)
                        } else if (!isDragging) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnReselectTab(committedTab)
                        }
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(DOCK_INNER_PADDING)
        ) {
            // 层 1：静止期选中磨砂托盘（静态 107x54dp 测量，120Hz 全程在 GPU graphicsLayer 亚像素缩放平移）
            Box(
                modifier = Modifier
                    .placeUnboundedRect(
                        leftPx = 0,
                        topPx = 0,
                        widthPx = restWidthPx,
                        heightPx = restHeightPx
                    )
                    .graphicsLayer {
                        @Suppress("UNUSED_VARIABLE")
                        val ignored = physics.frameTick
                        val rect = currentLensRect()
                        val optical = currentOpticalLift()
                        translationX = rect.center.x - restStaticCenterX
                        translationY = rect.center.y - restStaticCenterY
                        scaleX = (rect.width / restWidthPx).coerceAtLeast(0.2f)
                        scaleY = (rect.height / restHeightPx).coerceAtLeast(0.2f)
                        alpha = 1f - optical
                    }
                    .background(color = platterBaseColor, shape = AppleCorners.PillShape)
            )

            // 层 2：抬起的 3D 水晶水滴透镜（静态 122x69dp 测量 + 静态缓存 AGSL 管线，零布局零重组 120Hz 丝滑回弹）
            Box(
                modifier = Modifier
                    .placeUnboundedRect(
                        leftPx = raisedBaseLeftPx,
                        topPx = raisedBaseTopPx,
                        widthPx = raisedWidthPx,
                        heightPx = raisedHeightPx
                    )
                    .graphicsLayer {
                        @Suppress("UNUSED_VARIABLE")
                        val ignored = physics.frameTick
                        val rect = currentLensRect()
                        val optical = currentOpticalLift()
                        translationX = rect.center.x - raisedStaticCenterX
                        translationY = rect.center.y - raisedStaticCenterY
                        scaleX = (rect.width / raisedWidthPx).coerceAtLeast(0.2f)
                        scaleY = (rect.height / raisedHeightPx).coerceAtLeast(0.2f)
                        alpha = optical
                        shadowElevation = if (optical > 0.002f) (5f * optical).dp.toPx() else 0f
                        shape = AppleCorners.PillShape
                        clip = false
                        val shadowTint = Color.Black.copy(alpha = shadowBaseAlpha * optical)
                        ambientShadowColor = shadowTint
                        spotShadowColor = shadowTint
                    }
            ) {
                if (cachedRaisedLensEffect != null) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                clip = true
                                shape = AppleCorners.PillShape
                                renderEffect = cachedRaisedLensEffect
                            }
                            .drawBehind {
                                @Suppress("UNUSED_VARIABLE")
                                val ignored = physics.frameTick
                                val optical = currentOpticalLift()
                                if (optical <= 0.001f) return@drawBehind

                                val rect = currentLensRect()
                                val lensScaleX = (rect.width / raisedWidthPx).coerceAtLeast(0.2f)
                                val lensScaleY = (rect.height / raisedHeightPx).coerceAtLeast(0.2f)
                                val swellVal = physics.swell.value
                                val stretchVal = physics.stretch.value
                                val dockScaleBase = 1f + swellVal * dockMaxSwell
                                val dockScaleX = dockScaleBase * (1f + abs(stretchVal) / dockWidthPx * PULL_STRETCH)
                                val dockScaleY = dockScaleBase
                                val centerLocalX = raisedWidthPx * 0.5f
                                val centerLocalY = raisedHeightPx * 0.5f

                                // 先画页面真实背景（精确逆缩放对齐水滴上下溢出底栏 2.5dp 区域），再叠底栏磨砂玻璃
                                if (backdropState != null) {
                                    backdropState.drawInvalidationProvider()
                                    val totalScaleX = (lensScaleX * dockScaleX).coerceAtLeast(0.2f)
                                    val totalScaleY = (lensScaleY * dockScaleY).coerceAtLeast(0.2f)
                                    val centerInRootX = dockRootOrigin.x + dockWidthPx * 0.5f +
                                        ((innerPadPx + rect.center.x) - dockWidthPx * 0.5f) * dockScaleX +
                                        stretchVal
                                    val centerInRootY = dockRootOrigin.y + dockHeightPx * 0.5f +
                                        ((innerPadPx + rect.center.y) - dockHeightPx * 0.5f) * dockScaleY
                                    translate(left = centerLocalX, top = centerLocalY) {
                                        scale(
                                            scaleX = 1f / totalScaleX,
                                            scaleY = 1f / totalScaleY,
                                            pivot = Offset.Zero
                                        ) {
                                            translate(
                                                left = -(centerInRootX - backdropState.hostRootOrigin.x),
                                                top = -(centerInRootY - backdropState.hostRootOrigin.y)
                                            ) {
                                                drawLayer(backdropState.layer)
                                            }
                                        }
                                    }
                                }
                                translate(left = centerLocalX, top = centerLocalY) {
                                    scale(
                                        scaleX = 1f / lensScaleX,
                                        scaleY = 1f / lensScaleY,
                                        pivot = Offset.Zero
                                    ) {
                                        translate(
                                            left = -(innerPadPx + rect.center.x),
                                            top = -(innerPadPx + rect.center.y)
                                        ) {
                                            drawLayer(dockGlassLayer)
                                        }
                                    }
                                }
                            }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(AppleCorners.PillShape)
                            .background(brush = lensFallBackFillBrush)
                            .border(
                                width = 1.dp,
                                brush = lensFallBackRimBrush,
                                shape = AppleCorners.PillShape
                            )
                    )
                }
            }

            // 层 3A：透镜外侧剪裁（ClipOp.Difference）— 原色 1.0× 图标与文字（纯绘制阶段更新剪裁路径；承载无障碍语义）
            DockTabItemsRow(
                iconAndLabelColor = inactiveColor,
                magnificationProvider = { 1f },
                gearRotationProvider = { gearRotationState.value },
                enableAccessibility = true,
                currentTab = currentTab,
                onTabActivate = { targetTab ->
                    if (targetTab != latestCurrentTab) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnSelectTab(targetTab)
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnReselectTab(targetTab)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        @Suppress("UNUSED_VARIABLE")
                        val ignored = physics.frameTick
                        val rect = currentLensRect()
                        val r = rect.height * 0.5f
                        outsideClipPath.rewind()
                        outsideClipPath.addRoundRect(
                            RoundRect(
                                left = rect.left,
                                top = rect.top,
                                right = rect.right,
                                bottom = rect.bottom,
                                cornerRadius = CornerRadius(r, r)
                            )
                        )
                        clipPath(path = outsideClipPath, clipOp = ClipOp.Difference) {
                            this@drawWithContent.drawContent()
                        }
                    }
            )

            // 层 3B：透镜内侧剪裁（ClipOp.Intersect）— 强调色 + 1.16× 实时放大 + 静态缓存 AGSL 棱边色散无损过渡
            DockTabItemsRow(
                iconAndLabelColor = primaryColor,
                magnificationProvider = {
                    @Suppress("UNUSED_VARIABLE")
                    val ignored = physics.frameTick
                    1f + LENS_MAGNIFY * physics.lift.value.coerceIn(-0.12f, 1.15f)
                },
                gearRotationProvider = { gearRotationState.value },
                modifier = Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics {}
                    .drawWithContent {
                        @Suppress("UNUSED_VARIABLE")
                        val ignored = physics.frameTick
                        val rect = currentLensRect()
                        val optical = currentOpticalLift()
                        if (cachedLensContentEffect != null && optical > 0.001f) {
                            magnifiedItemsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                        }
                        if (cachedLensContentEffect == null || optical <= 0.001f) {
                            val r = rect.height * 0.5f
                            insideClipPath.rewind()
                            insideClipPath.addRoundRect(
                                RoundRect(
                                    left = rect.left,
                                    top = rect.top,
                                    right = rect.right,
                                    bottom = rect.bottom,
                                    cornerRadius = CornerRadius(r, r)
                                )
                            )
                            clipPath(path = insideClipPath, clipOp = ClipOp.Intersect) {
                                this@drawWithContent.drawContent()
                            }
                        }
                    }
            )

            if (cachedLensContentEffect != null) {
                // 未弯曲清晰内层（1 - opticalLift）与棱边色散弯曲层（opticalLift）互补混合，总不透明度恒为 1.0，零跳变零重影
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            @Suppress("UNUSED_VARIABLE")
                            val ignored = physics.frameTick
                            val optical = currentOpticalLift()
                            alpha = if (optical > 0.001f) 1f - optical else 0f
                        }
                        .drawBehind {
                            @Suppress("UNUSED_VARIABLE")
                            val ignored = physics.frameTick
                            val optical = currentOpticalLift()
                            if (optical <= 0.001f || optical >= 0.999f) return@drawBehind
                            val rect = currentLensRect()
                            val r = rect.height * 0.5f
                            insideClipPath.rewind()
                            insideClipPath.addRoundRect(
                                RoundRect(
                                    left = rect.left,
                                    top = rect.top,
                                    right = rect.right,
                                    bottom = rect.bottom,
                                    cornerRadius = CornerRadius(r, r)
                                )
                            )
                            clipPath(path = insideClipPath, clipOp = ClipOp.Intersect) {
                                drawLayer(magnifiedItemsLayer)
                            }
                        }
                )

                Box(
                    modifier = Modifier
                        .placeUnboundedRect(
                            leftPx = raisedBaseLeftPx,
                            topPx = raisedBaseTopPx,
                            widthPx = raisedWidthPx,
                            heightPx = raisedHeightPx
                        )
                        .graphicsLayer {
                            @Suppress("UNUSED_VARIABLE")
                            val ignored = physics.frameTick
                            val rect = currentLensRect()
                            val optical = currentOpticalLift()
                            translationX = rect.center.x - raisedStaticCenterX
                            translationY = rect.center.y - raisedStaticCenterY
                            scaleX = (rect.width / raisedWidthPx).coerceAtLeast(0.2f)
                            scaleY = (rect.height / raisedHeightPx).coerceAtLeast(0.2f)
                            alpha = optical
                            clip = true
                            shape = AppleCorners.PillShape
                            renderEffect = cachedLensContentEffect
                        }
                        .drawBehind {
                            @Suppress("UNUSED_VARIABLE")
                            val ignored = physics.frameTick
                            val optical = currentOpticalLift()
                            if (optical <= 0.001f) return@drawBehind
                            val rect = currentLensRect()
                            val lensScaleX = (rect.width / raisedWidthPx).coerceAtLeast(0.2f)
                            val lensScaleY = (rect.height / raisedHeightPx).coerceAtLeast(0.2f)
                            translate(left = raisedWidthPx * 0.5f, top = raisedHeightPx * 0.5f) {
                                scale(
                                    scaleX = 1f / lensScaleX,
                                    scaleY = 1f / lensScaleY,
                                    pivot = Offset.Zero
                                ) {
                                    translate(left = -rect.center.x, top = -rect.center.y) {
                                        drawLayer(magnifiedItemsLayer)
                                    }
                                }
                            }
                        }
                )
            }

            // 层 4：正中独立圆形加号按钮（ElasticPress 弹簧膨胀 + 拖拽拉伸，永不被透镜遮挡）
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                CenterAddCircleButton(
                    isDark = isDark,
                    reducedMotion = reducedMotion,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onQuickAddClick()
                    }
                )
            }
        }
    }
}

/**
 * 突破父容器高度/宽度约束（如底栏 54dp 内区），以精确像素尺寸与偏移定位抬起的水滴透镜，
 * 避免 Compose Modifier.size 被父约束截断导致水滴上浮偏移或底部裁切。
 */
private fun Modifier.placeUnboundedRect(
    leftPx: Int,
    topPx: Int,
    widthPx: Int,
    heightPx: Int
): Modifier = this.layout { measurable, _ ->
    val w = widthPx.coerceAtLeast(1)
    val h = heightPx.coerceAtLeast(1)
    val placeable = measurable.measure(Constraints.fixed(w, h))
    layout(0, 0) {
        placeable.place(x = leftPx, y = topPx)
    }
}

/**
 * 仅渲染左右两枚导航标签（左首页 · 中间预留圆形加号空槽 · 右设置齿轮），供内外双层剪裁精准对齐
 */
@Composable
private fun DockTabItemsRow(
    iconAndLabelColor: Color,
    magnificationProvider: () -> Float,
    gearRotationProvider: () -> Float,
    modifier: Modifier = Modifier,
    enableAccessibility: Boolean = false,
    currentTab: AppTab = AppTab.HOME,
    onTabActivate: ((AppTab) -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        // 左：首页
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .width(TAB_SLOT_WIDTH)
                .fillMaxHeight()
                .then(
                    if (enableAccessibility) {
                        Modifier.semantics(mergeDescendants = true) {
                            role = Role.Tab
                            selected = currentTab == AppTab.HOME
                            contentDescription = "首页"
                            onClick(label = "切换到首页") {
                                onTabActivate?.invoke(AppTab.HOME)
                                true
                            }
                        }
                    } else {
                        Modifier
                    }
                )
                .graphicsLayer {
                    val mag = magnificationProvider()
                    scaleX = mag
                    scaleY = mag
                }
        ) {
            HomeHouseIcon(
                color = iconAndLabelColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "首页",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 14.sp
                ),
                color = iconAndLabelColor,
                softWrap = false,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(CENTER_ADD_GAP + CENTER_ADD_SIZE + CENTER_ADD_GAP))

        // 右：设置（齿轮）
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .width(TAB_SLOT_WIDTH)
                .fillMaxHeight()
                .then(
                    if (enableAccessibility) {
                        Modifier.semantics(mergeDescendants = true) {
                            role = Role.Tab
                            selected = currentTab == AppTab.SETTINGS
                            contentDescription = "设置"
                            onClick(label = "切换到设置") {
                                onTabActivate?.invoke(AppTab.SETTINGS)
                                true
                            }
                        }
                    } else {
                        Modifier
                    }
                )
                .graphicsLayer {
                    val mag = magnificationProvider()
                    scaleX = mag
                    scaleY = mag
                }
        ) {
            SettingsGearIcon(
                color = iconAndLabelColor,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        rotationZ = gearRotationProvider()
                    }
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "设置",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 14.sp
                ),
                color = iconAndLabelColor,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}

/**
 * 底栏正中独立圆形液态玻璃加号按钮（完整复刻 FlClash ElasticPress 弹簧膨胀 + 指尖牵拉物理）
 */
@Composable
private fun CenterAddCircleButton(
    isDark: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit
) {
    val density = LocalDensity.current
    val latestOnClick by rememberUpdatedState(onClick)
    val buttonSizePx = with(density) { CENTER_ADD_SIZE.toPx() }
    val pullLimitPx = buttonSizePx * PULL_LIMIT_RATIO
    val maxSwellRatio = min(PRESS_GROWTH_RATIO * 2f, with(density) { 10.dp.toPx() } / buttonSizePx)

    val liftSpring = remember { PhysicsSpring(0f, restTolerance = 0.001f) }
    val pullXSpring = remember { PhysicsSpring(0f, restTolerance = 0.05f) }
    val pullYSpring = remember { PhysicsSpring(0f, restTolerance = 0.05f) }
    val wakeChannel = remember { Channel<Unit>(Channel.CONFLATED) }
    var releasing by remember { mutableStateOf(false) }
    var buttonTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(liftSpring, pullXSpring, pullYSpring) {
        while (true) {
            if (liftSpring.isSettled && pullXSpring.isSettled && pullYSpring.isSettled && !releasing) {
                wakeChannel.receive()
            }
            var lastNanos = 0L
            while (!liftSpring.isSettled || !pullXSpring.isSettled || !pullYSpring.isSettled || releasing) {
                withFrameNanos { frameNanos ->
                    val dt = if (lastNanos == 0L) {
                        1f / 120f
                    } else {
                        ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
                    }
                    lastNanos = frameNanos
                    liftSpring.step(dt)
                    pullXSpring.step(dt)
                    pullYSpring.step(dt)
                    // 快点时先弹升至峰值再以柔和同步回弹曲线落回
                    if (releasing && liftSpring.value >= LIFT_SNAP) {
                        releasing = false
                        liftSpring.springTo(0f, DOCK_RELEASE_SPRING)
                    }
                    buttonTick++
                }
            }
        }
    }

    val topColor = if (isDark) AppleBlueDark else AppleBlueLight
    val bottomColor = if (isDark) Color(0xFF0064E0) else Color(0xFF005ED1)
    val buttonBrush = remember(isDark) {
        Brush.verticalGradient(listOf(topColor, bottomColor))
    }
    val rimBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.56f),
                Color.White.copy(alpha = 0.14f)
            )
        )
    }
    val buttonShadowColor = remember(topColor) { topColor.copy(alpha = 0.44f) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(CENTER_ADD_SIZE)
            .semantics {
                role = Role.Button
                contentDescription = "添加取件码"
                onClick(label = "添加取件码") {
                    latestOnClick()
                    true
                }
            }
            .graphicsLayer {
                // 纯绘制阶段读取物理帧刻（复刻 FlClash _RenderPressTransform，120Hz 零重组零布局）
                @Suppress("UNUSED_VARIABLE")
                val ignored = buttonTick
                val swell = if (reducedMotion) 1f else 1f + liftSpring.value * maxSwellRatio
                scaleX = if (reducedMotion) 1f else swell * (1f + abs(pullXSpring.value) / buttonSizePx * PULL_STRETCH)
                scaleY = if (reducedMotion) 1f else swell * (1f + abs(pullYSpring.value) / buttonSizePx * PULL_STRETCH)
                translationX = if (reducedMotion) 0f else pullXSpring.value
                translationY = if (reducedMotion) 0f else pullYSpring.value
                shadowElevation = (8f + if (reducedMotion) 0f else 4f * liftSpring.value.coerceIn(0f, 1f)).dp.toPx()
                shape = CircleShape
                clip = false
                ambientShadowColor = buttonShadowColor
                spotShadowColor = buttonShadowColor
            }
            .clip(CircleShape)
            .background(brush = buttonBrush)
            .border(
                width = 1.dp,
                brush = rimBrush,
                shape = CircleShape
            )
            .pointerInput(buttonSizePx, reducedMotion) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val origin = down.position
                    var lastPos = origin
                    releasing = false
                    if (!reducedMotion) {
                        liftSpring.springTo(1f, DOCK_PRESS_SPRING)
                        wakeChannel.trySend(Unit)
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        lastPos = change.position
                        if (!change.pressed) {
                            break
                        }
                        change.consume()
                        if (!reducedMotion) {
                            val pull = change.position - origin
                            pullXSpring.springTo(rubberBandDragOffset(pull.x, pullLimitPx), DOCK_TRACK_SPRING)
                            pullYSpring.springTo(rubberBandDragOffset(pull.y, pullLimitPx), DOCK_TRACK_SPRING)
                            wakeChannel.trySend(Unit)
                        }
                    }

                    if (!reducedMotion) {
                        pullXSpring.springTo(0f, DOCK_RELEASE_SPRING)
                        pullYSpring.springTo(0f, DOCK_RELEASE_SPRING)
                        releasing = true
                        if (liftSpring.value >= LIFT_SNAP) {
                            releasing = false
                            liftSpring.springTo(0f, DOCK_RELEASE_SPRING)
                        }
                        wakeChannel.trySend(Unit)
                    }

                    val slop = buttonSizePx * 0.45f
                    if (lastPos.x in -slop..(buttonSizePx + slop) &&
                        lastPos.y in -slop..(buttonSizePx + slop)
                    ) {
                        latestOnClick()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.18f),
                    radius = w * 0.52f
                ),
                radius = w * 0.5f
            )
            val arm = w * 0.21f
            val strokePx = 2.9.dp.toPx()
            val cx = w * 0.5f
            val cy = h * 0.5f
            drawLine(
                color = Color.White,
                start = Offset(cx - arm, cy),
                end = Offset(cx + arm, cy),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(cx, cy - arm),
                end = Offset(cx, cy + arm),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * 多选勾选态液态玻璃操作底栏（与导航底栏保持同高 64dp 与同一实时折射玻璃材质）
 */
@Composable
private fun LiquidGlassBatchActionDock(
    selectedCount: Int,
    deleteRed: Color,
    confirmGreen: Color,
    onDeleteSelected: () -> Unit,
    onConfirmPickedUp: () -> Unit
) {
    FloatingLiquidGlassSurface(
        cornerRadius = AppleCorners.Pill,
        elevation = 16.dp,
        modifier = Modifier.height(DOCK_HEIGHT)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(deleteRed, deleteRed.copy(alpha = 0.88f))
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        color = Color.White.copy(alpha = 0.36f),
                        shape = CircleShape
                    )
                    .appleBounceClick(pressedScale = 0.92f, onClick = onDeleteSelected)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "删除选中取件码",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(48.dp)
                    .clip(AppleCorners.PillShape)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(confirmGreen, confirmGreen.copy(alpha = 0.88f))
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        color = Color.White.copy(alpha = 0.36f),
                        shape = AppleCorners.PillShape
                    )
                    .appleBounceClick(pressedScale = 0.95f, onClick = onConfirmPickedUp)
                    .padding(horizontal = 22.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "确认已取",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                RollingCounterText(
                    count = selectedCount,
                    prefix = "确认已取 (",
                    suffix = ")",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = Color.White
                )
            }
        }
    }
}

/**
 * 实心圆角屋顶首页图标（带居中竖向胶囊门洞镂空，严格对齐参考图极简几何风格）
 */
@Composable
private fun HomeHouseIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val housePath = Path().apply {
                fillType = PathFillType.EvenOdd
                moveTo(w * 0.44f, h * 0.12f)
                quadraticTo(w * 0.50f, h * 0.07f, w * 0.56f, h * 0.12f)
                lineTo(w * 0.87f, h * 0.36f)
                quadraticTo(w * 0.91f, h * 0.39f, w * 0.91f, h * 0.45f)
                lineTo(w * 0.91f, h * 0.80f)
                quadraticTo(w * 0.91f, h * 0.91f, w * 0.80f, h * 0.91f)
                lineTo(w * 0.20f, h * 0.91f)
                quadraticTo(w * 0.09f, h * 0.91f, w * 0.09f, h * 0.80f)
                lineTo(w * 0.09f, h * 0.45f)
                quadraticTo(w * 0.09f, h * 0.39f, w * 0.13f, h * 0.36f)
                close()

                val doorHalfW = w * 0.068f
                addRoundRect(
                    RoundRect(
                        left = w * 0.50f - doorHalfW,
                        top = h * 0.47f,
                        right = w * 0.50f + doorHalfW,
                        bottom = h * 0.77f,
                        cornerRadius = CornerRadius(doorHalfW, doorHalfW)
                    )
                )
            }
            onDrawBehind {
                drawPath(path = housePath, color = color)
            }
        }
    )
}

/**
 * 实心圆润八齿齿轮设置图标（带居中圆形轴孔镂空，与首页屋形图标保持一致的实心量感）
 */
@Composable
private fun SettingsGearIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val s = minOf(w, h)
            val rMid = s * 0.405f
            val rAmp = s * 0.062f
            val rHole = s * 0.165f
            val steps = 96

            val gearPath = Path().apply {
                fillType = PathFillType.EvenOdd
                for (i in 0 until steps) {
                    val theta = (2.0 * PI * i) / steps
                    val r = rMid + rAmp * tanh(2.55 * cos(8.0 * theta)).toFloat()
                    val x = cx + r * cos(theta).toFloat()
                    val y = cy + r * sin(theta).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
                addOval(
                    Rect(
                        left = cx - rHole,
                        top = cy - rHole,
                        right = cx + rHole,
                        bottom = cy + rHole
                    )
                )
            }
            onDrawBehind {
                drawPath(path = gearPath, color = color)
            }
        }
    )
}
