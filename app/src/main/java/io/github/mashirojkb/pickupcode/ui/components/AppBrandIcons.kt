package io.github.mashirojkb.pickupcode.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.ui.theme.buildAndroidAppleContinuousRectPath
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleIconSquircle
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled

internal enum class BrandCornerBadge {
    NONE,
    QR_CODE,
    ORDER_LIST
}

/**
 * 方案 A 极简右下角功能角标规则：
 * - 开启「共用原图标」后一律隐藏角标（NONE）；
 * - 菜鸟APP与菜鸟身份码共用菜鸟APP图标，菜鸟身份码叠加二维码角标区分；
 * - 京东身份码与京东订单共用京东图标，分别叠加二维码角标与订单清单角标区分。
 */
internal fun resolveBrandCornerBadge(
    type: IdentityCodeType,
    useOriginalBrandIcons: Boolean
): BrandCornerBadge {
    if (useOriginalBrandIcons) return BrandCornerBadge.NONE
    return when (type) {
        IdentityCodeType.CAINIAO, IdentityCodeType.JD -> BrandCornerBadge.QR_CODE
        IdentityCodeType.JD_ORDER -> BrandCornerBadge.ORDER_LIST
        else -> BrandCornerBadge.NONE
    }
}

private fun buildAndroidAppleSquirclePath(sizePx: Float): AndroidPath {
    return buildAndroidAppleContinuousRectPath(
        left = 0f,
        top = 0f,
        right = sizePx,
        bottom = sizePx,
        cornerRadiusPx = sizePx * 0.2237f
    )
}

private fun brandDrawableRes(type: IdentityCodeType): Int = when (type) {
    IdentityCodeType.CAINIAO_APP, IdentityCodeType.CAINIAO -> R.drawable.ic_brand_cainiao_app
    IdentityCodeType.TAOBAO -> R.drawable.ic_brand_taobao
    IdentityCodeType.PINDUODUO -> R.drawable.ic_brand_pinduoduo
    IdentityCodeType.JD, IdentityCodeType.JD_ORDER -> R.drawable.ic_brand_jd
    IdentityCodeType.DOUYIN -> R.drawable.ic_brand_douyin
}

private fun DrawScope.drawComposeBrandCornerBadge(
    badge: BrandCornerBadge,
    progress: Float
) {
    if (badge == BrandCornerBadge.NONE || progress <= 0.005f) return
    val s = minOf(size.width, size.height)
    if (s <= 0f) return
    val clampedAlpha = progress.coerceIn(0f, 1f)
    val badgeScale = 0.45f + 0.55f * progress.coerceAtLeast(0f)
    val radius = s * 0.205f
    val inset = s * 0.032f
    val cx = size.width - radius - inset
    val cy = size.height - radius - inset

    scale(scale = badgeScale, pivot = Offset(cx, cy)) {
        drawCircle(
            color = Color.Black.copy(alpha = 0.16f * clampedAlpha),
            radius = radius + s * 0.016f,
            center = Offset(cx, cy + s * 0.008f)
        )
        drawCircle(
            color = Color.White.copy(alpha = clampedAlpha),
            radius = radius,
            center = Offset(cx, cy)
        )

        val glyphColor = Color(0xFF1C1C1E).copy(alpha = clampedAlpha)
        val g = radius * 1.06f
        val left = cx - g * 0.5f
        val top = cy - g * 0.5f

        when (badge) {
            BrandCornerBadge.QR_CODE -> {
                val boxSize = g * 0.38f
                val strokeW = (g * 0.135f).coerceAtLeast(1f)
                val corner = CornerRadius(g * 0.07f, g * 0.07f)
                drawRoundRect(
                    color = glyphColor,
                    topLeft = Offset(left, top),
                    size = Size(boxSize, boxSize),
                    cornerRadius = corner,
                    style = Stroke(width = strokeW)
                )
                drawRoundRect(
                    color = glyphColor,
                    topLeft = Offset(left + g - boxSize, top),
                    size = Size(boxSize, boxSize),
                    cornerRadius = corner,
                    style = Stroke(width = strokeW)
                )
                drawRoundRect(
                    color = glyphColor,
                    topLeft = Offset(left, top + g - boxSize),
                    size = Size(boxSize, boxSize),
                    cornerRadius = corner,
                    style = Stroke(width = strokeW)
                )
                val dotSize = g * 0.17f
                val brLeft = left + g - boxSize
                val brTop = top + g - boxSize
                drawRoundRect(
                    color = glyphColor,
                    topLeft = Offset(brLeft, brTop),
                    size = Size(dotSize, dotSize),
                    cornerRadius = CornerRadius(dotSize * 0.25f, dotSize * 0.25f)
                )
                drawRoundRect(
                    color = glyphColor,
                    topLeft = Offset(brLeft + boxSize - dotSize, brTop + boxSize - dotSize),
                    size = Size(dotSize, dotSize),
                    cornerRadius = CornerRadius(dotSize * 0.25f, dotSize * 0.25f)
                )
            }

            BrandCornerBadge.ORDER_LIST -> {
                val lineStroke = (g * 0.155f).coerceAtLeast(1.1f)
                val dotRadius = lineStroke * 0.52f
                val dotX = left + dotRadius + g * 0.02f
                val lineStartX = left + g * 0.34f
                val lineEndX = left + g * 0.96f
                val ys = listOf(top + g * 0.20f, cy, top + g * 0.80f)
                for (y in ys) {
                    drawCircle(
                        color = glyphColor,
                        radius = dotRadius,
                        center = Offset(dotX, y)
                    )
                    drawLine(
                        color = glyphColor,
                        start = Offset(lineStartX, y),
                        end = Offset(lineEndX, y),
                        strokeWidth = lineStroke,
                        cap = StrokeCap.Round
                    )
                }
            }

            BrandCornerBadge.NONE -> Unit
        }
    }
}

private fun drawAndroidBrandCornerBadge(
    canvas: AndroidCanvas,
    sizePx: Float,
    badge: BrandCornerBadge
) {
    if (badge == BrandCornerBadge.NONE || sizePx <= 0f) return
    val radius = sizePx * 0.205f
    val inset = sizePx * 0.032f
    val cx = sizePx - radius - inset
    val cy = sizePx - radius - inset

    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(41, 0, 0, 0)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy + sizePx * 0.008f, radius + sizePx * 0.016f, shadowPaint)

    val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, radius, circlePaint)

    val g = radius * 1.06f
    val left = cx - g * 0.5f
    val top = cy - g * 0.5f
    val glyphColor = AndroidColor.rgb(0x1C, 0x1C, 0x1E)

    when (badge) {
        BrandCornerBadge.QR_CODE -> {
            val boxSize = g * 0.38f
            val strokeW = (g * 0.135f).coerceAtLeast(1f)
            val corner = g * 0.07f
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = glyphColor
                style = Paint.Style.STROKE
                strokeWidth = strokeW
            }
            canvas.drawRoundRect(RectF(left, top, left + boxSize, top + boxSize), corner, corner, strokePaint)
            canvas.drawRoundRect(RectF(left + g - boxSize, top, left + g, top + boxSize), corner, corner, strokePaint)
            canvas.drawRoundRect(RectF(left, top + g - boxSize, left + boxSize, top + g), corner, corner, strokePaint)

            val dotSize = g * 0.17f
            val brLeft = left + g - boxSize
            val brTop = top + g - boxSize
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = glyphColor
                style = Paint.Style.FILL
            }
            val dotCorner = dotSize * 0.25f
            canvas.drawRoundRect(RectF(brLeft, brTop, brLeft + dotSize, brTop + dotSize), dotCorner, dotCorner, fillPaint)
            canvas.drawRoundRect(
                RectF(brLeft + boxSize - dotSize, brTop + boxSize - dotSize, brLeft + boxSize, brTop + boxSize),
                dotCorner,
                dotCorner,
                fillPaint
            )
        }

        BrandCornerBadge.ORDER_LIST -> {
            val lineStroke = (g * 0.155f).coerceAtLeast(1.1f)
            val dotRadius = lineStroke * 0.52f
            val dotX = left + dotRadius + g * 0.02f
            val lineStartX = left + g * 0.34f
            val lineEndX = left + g * 0.96f
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = glyphColor
                style = Paint.Style.FILL
            }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = glyphColor
                style = Paint.Style.STROKE
                strokeWidth = lineStroke
                strokeCap = Paint.Cap.ROUND
            }
            val ys = floatArrayOf(top + g * 0.20f, cy, top + g * 0.80f)
            for (y in ys) {
                canvas.drawCircle(dotX, y, dotRadius, fillPaint)
                canvas.drawLine(lineStartX, y, lineEndX, y, linePaint)
            }
        }

        BrandCornerBadge.NONE -> Unit
    }
}

/**
 * 菜鸟 / 淘宝 / 拼多多 / 京东 / 抖音 原生应用图标组件：
 * - 统一使用硬件抗锯齿 Apple iOS 连续圆角（clipAppleIconSquircle）裁剪；
 * - 未开启「共用原图标」时，自动为菜鸟身份码/京东身份码/京东订单叠加右下角极简功能角标。
 */
@Composable
fun AppBrandIcon(
    type: IdentityCodeType,
    size: Dp = 46.dp,
    useOriginalBrandIcons: Boolean = false,
    modifier: Modifier = Modifier
) {
    val badge = resolveBrandCornerBadge(type, useOriginalBrandIcons)
    val reducedMotion = rememberReducedMotionEnabled()
    var lastVisibleBadge by remember(type) { mutableStateOf(badge) }
    if (badge != BrandCornerBadge.NONE) {
        lastVisibleBadge = badge
    }
    val showBadge = badge != BrandCornerBadge.NONE
    val animatedBadgeProgress by animateFloatAsState(
        targetValue = if (showBadge) 1f else 0f,
        animationSpec = if (showBadge) CONTROL_POP_SPRING else CONTROL_SETTLE_SPRING,
        label = "brand_corner_badge_progress"
    )
    val effectiveProgress = if (reducedMotion) (if (showBadge) 1f else 0f) else animatedBadgeProgress

    Box(
        modifier = modifier
            .size(size)
            .clipAppleIconSquircle()
    ) {
        Image(
            painter = painterResource(id = brandDrawableRes(type)),
            contentDescription = type.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (lastVisibleBadge != BrandCornerBadge.NONE && effectiveProgress > 0.005f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawComposeBrandCornerBadge(lastVisibleBadge, effectiveProgress)
            }
        }
    }
}

/**
 * 为桌面液态玻璃小组件生成统一 Apple 连续圆角抗锯齿裁剪的高清应用图标 Bitmap：
 * 采用 BitmapShader + ANTI_ALIAS_FLAG 路径着色渲染，并与 App 主界面同步绘制方案 A 极简角标。
 */
fun loadAppleRoundedIconBitmapForWidget(
    context: Context,
    type: IdentityCodeType,
    sizePx: Int = 144,
    useOriginalBrandIcons: Boolean = false
): Bitmap {
    val drawableRes = brandDrawableRes(type)
    val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(output)
    val squirclePath = buildAndroidAppleSquirclePath(sizePx.toFloat())

    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(context.resources, drawableRes, boundsOpts)
    val decoded = if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
        var sampleSize = 1
        while (boundsOpts.outWidth / (sampleSize * 2) >= sizePx &&
            boundsOpts.outHeight / (sampleSize * 2) >= sizePx
        ) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeResource(context.resources, drawableRes, decodeOpts)
    } else {
        null
    }

    val sourceBitmap = decoded ?: run {
        val drawable = ContextCompat.getDrawable(context, drawableRes)
        if (drawable != null) {
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).also { bmp ->
                val bmpCanvas = AndroidCanvas(bmp)
                drawable.setBounds(0, 0, sizePx, sizePx)
                drawable.draw(bmpCanvas)
            }
        } else {
            null
        }
    }

    if (sourceBitmap != null) {
        val bw = sourceBitmap.width.toFloat().coerceAtLeast(1f)
        val bh = sourceBitmap.height.toFloat().coerceAtLeast(1f)
        val target = sizePx.toFloat()
        val scale = maxOf(target / bw, target / bh)
        val dx = (target - bw * scale) * 0.5f
        val dy = (target - bh * scale) * 0.5f

        val shader = BitmapShader(sourceBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(
                Matrix().apply {
                    setScale(scale, scale)
                    postTranslate(dx, dy)
                }
            )
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.shader = shader
        }
        canvas.drawPath(squirclePath, paint)
        sourceBitmap.recycle()
    } else {
        val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.GRAY
        }
        canvas.drawPath(squirclePath, fallbackPaint)
    }
    val badge = resolveBrandCornerBadge(type, useOriginalBrandIcons)
    if (badge != BrandCornerBadge.NONE) {
        drawAndroidBrandCornerBadge(canvas, sizePx.toFloat(), badge)
    }
    return output
}
