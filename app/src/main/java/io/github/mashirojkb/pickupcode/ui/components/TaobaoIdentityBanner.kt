package io.github.mashirojkb.pickupcode.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.CainiaoBlueEnd
import io.github.mashirojkb.pickupcode.ui.theme.CainiaoBlueStart
import io.github.mashirojkb.pickupcode.ui.theme.DouyinRedEnd
import io.github.mashirojkb.pickupcode.ui.theme.DouyinRedStart
import io.github.mashirojkb.pickupcode.ui.theme.JdRedEnd
import io.github.mashirojkb.pickupcode.ui.theme.JdRedStart
import io.github.mashirojkb.pickupcode.ui.theme.PinduoduoRedEnd
import io.github.mashirojkb.pickupcode.ui.theme.PinduoduoRedStart
import io.github.mashirojkb.pickupcode.ui.theme.TaobaoOrangeEnd
import io.github.mashirojkb.pickupcode.ui.theme.TaobaoOrangeStart
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass

enum class IdentityCodeType(
    val title: String,
    val subtitle: String,
    val badgeLabel: String,
    val primaryColor: Color,
    val secondaryColor: Color
) {
    CAINIAO_APP(
        title = "菜鸟APP",
        subtitle = "一键打开菜鸟客户端",
        badgeLabel = "快捷打开",
        primaryColor = CainiaoBlueStart,
        secondaryColor = CainiaoBlueEnd
    ),
    CAINIAO(
        title = "菜鸟身份码",
        subtitle = "一键直达菜鸟驿站身份码",
        badgeLabel = "扫码出库",
        primaryColor = CainiaoBlueStart,
        secondaryColor = CainiaoBlueEnd
    ),
    TAOBAO(
        title = "淘宝身份码",
        subtitle = "一键直达淘宝驿站身份码",
        badgeLabel = "扫码出库",
        primaryColor = TaobaoOrangeStart,
        secondaryColor = TaobaoOrangeEnd
    ),
    PINDUODUO(
        title = "拼多多取件码",
        subtitle = "一键直达拼多多驿站取件码",
        badgeLabel = "扫码出库",
        primaryColor = PinduoduoRedStart,
        secondaryColor = PinduoduoRedEnd
    ),
    JD(
        title = "京东身份码",
        subtitle = "一键直达京东驿站身份码",
        badgeLabel = "扫码出库",
        primaryColor = JdRedStart,
        secondaryColor = JdRedEnd
    ),
    JD_ORDER(
        title = "京东订单",
        subtitle = "一键直达京东我的订单",
        badgeLabel = "快捷直达",
        primaryColor = JdRedStart,
        secondaryColor = JdRedEnd
    ),
    DOUYIN(
        title = "抖音订单",
        subtitle = "一键直达抖音商城我的订单",
        badgeLabel = "快捷直达",
        primaryColor = DouyinRedStart,
        secondaryColor = DouyinRedEnd
    )
}

object TaobaoDeepLinkLauncher {
    const val CAINIAO_APP_PACKAGE = "com.cainiao.wireless"
    const val TAOBAO_PACKAGE = "com.taobao.taobao"
    const val PINDUODUO_PACKAGE = "com.xunmeng.pinduoduo"
    const val JD_PACKAGE = "com.jingdong.app.mall"
    const val DOUYIN_PACKAGE = "com.ss.android.ugc.aweme"

    // 菜鸟身份码 DeepLink
    const val CAINIAO_IDENTITY_DEEPLINK =
        "tbopen://m.taobao.com/tbopen/index.html?h5Url=https://market.m.taobao.com/app/cn-yz/multi-activity/authCode.html"

    // 淘宝身份码 DeepLink
    const val TAOBAO_IDENTITY_DEEPLINK =
        "taobao://m.taobao.com/tbopen/index.html?h5Url=https://pages-fast.m.taobao.com/wow/z/uniapp/1011717/last-mile-fe/end-collect-platform/identity-code"

    // 拼多多取件码 DeepLink
    const val PINDUODUO_IDENTITY_DEEPLINK =
        "pinduoduo://com.xunmeng.pinduoduo/mdkd/package"

    // 京东身份码 DeepLink
    const val JD_IDENTITY_DEEPLINK =
        "openapp.jdmobile://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22m%22%2C%22url%22%3A%22https%3A%2F%2Fconvenient-h5.jd.com%2FidentityCode%3Fchannel%3Dxueshengjirukou%22%7D"

    // 京东我的订单 DeepLink（原生订单列表页）
    const val JD_ORDER_DEEPLINK =
        "openapp.jdmobile://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22orderlist%22%7D"

    // 抖音商城我的订单 DeepLink
    const val DOUYIN_ORDER_DEEPLINK =
        "snssdk1128://ecom_order_list"

    /**
     * DeepLink 跨应用跳转标准 Flag：
     * - FLAG_ACTIVITY_NEW_TASK：跨任务栈 / 桌面小组件 PendingIntent 拉起必需；
     * - FLAG_ACTIVITY_CLEAR_TOP：当淘宝/拼多多/京东已在后台存在任务栈时，强制将 DeepLink 路由页压栈或重新派发，
     *   避免 AOSP ActivityStarter 仅把旧任务栈切回前台（START_TASK_TO_FRONT）而丢弃目标身份码/取件码路由。
     */
    const val DEEPLINK_INTENT_FLAGS: Int =
        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP

    fun buildDeepLinkIntent(
        uriString: String,
        targetPackage: String?
    ): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
        if (!targetPackage.isNullOrBlank()) {
            setPackage(targetPackage)
        }
        addFlags(DEEPLINK_INTENT_FLAGS)
    }

    fun launchIdentityCode(
        context: Context,
        type: IdentityCodeType,
        onFeedbackMessage: (String) -> Unit
    ) {
        when (type) {
            IdentityCodeType.CAINIAO_APP -> {
                if (tryStartAppPackage(context, CAINIAO_APP_PACKAGE)) return
                onFeedbackMessage("未检测到菜鸟客户端，请先安装后再试")
            }

            IdentityCodeType.CAINIAO -> {
                if (tryStartAppUri(context, CAINIAO_IDENTITY_DEEPLINK, TAOBAO_PACKAGE)) return
                if (tryStartAppUri(context, TAOBAO_IDENTITY_DEEPLINK, TAOBAO_PACKAGE)) return
                onFeedbackMessage("未检测到淘宝客户端，请先安装后再试")
            }

            IdentityCodeType.TAOBAO -> {
                if (tryStartAppUri(context, TAOBAO_IDENTITY_DEEPLINK, TAOBAO_PACKAGE)) return
                if (tryStartAppUri(context, CAINIAO_IDENTITY_DEEPLINK, TAOBAO_PACKAGE)) return
                onFeedbackMessage("未检测到淘宝客户端，请先安装后再试")
            }

            IdentityCodeType.PINDUODUO -> {
                if (tryStartAppUri(context, PINDUODUO_IDENTITY_DEEPLINK, PINDUODUO_PACKAGE)) return
                if (tryStartAppUri(context, PINDUODUO_IDENTITY_DEEPLINK, null)) return
                onFeedbackMessage("未检测到拼多多客户端，请先安装后再试")
            }

            IdentityCodeType.JD -> {
                if (tryStartAppUri(context, JD_IDENTITY_DEEPLINK, JD_PACKAGE)) return
                if (tryStartAppUri(context, JD_IDENTITY_DEEPLINK, null)) return
                onFeedbackMessage("未检测到京东客户端，请先安装后再试")
            }

            IdentityCodeType.JD_ORDER -> {
                if (tryStartAppUri(context, JD_ORDER_DEEPLINK, JD_PACKAGE)) return
                if (tryStartAppUri(context, JD_ORDER_DEEPLINK, null)) return
                onFeedbackMessage("未检测到京东客户端，请先安装后再试")
            }

            IdentityCodeType.DOUYIN -> {
                if (tryStartAppUri(context, DOUYIN_ORDER_DEEPLINK, DOUYIN_PACKAGE)) return
                if (tryStartAppUri(context, DOUYIN_ORDER_DEEPLINK, null)) return
                onFeedbackMessage("未检测到抖音客户端，请先安装后再试")
            }
        }
    }

    private fun tryStartAppPackage(
        context: Context,
        packageName: String
    ): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun tryStartAppUri(
        context: Context,
        uriString: String,
        targetPackage: String?
    ): Boolean {
        return try {
            val intent = buildDeepLinkIntent(
                uriString = uriString,
                targetPackage = targetPackage
            )
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * 首页顶部身份码/取件码入口容器：
 * - 当仅开启 1 个开关时，展示完整单栏液态玻璃 Banner
 * - 当同时开启 2～5 个开关时，平滑切换为标题为「身份码/取件码」的对称无框图标模式（均匀排布原生 Apple 连续圆角应用图标）
 */
@Composable
fun IdentityCodeBannersSection(
    enabledTypes: List<IdentityCodeType>,
    useOriginalBrandIcons: Boolean = false,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (enabledTypes.isEmpty()) return

    val singleBannerType = if (enabledTypes.size == 1) enabledTypes.first() else null

    AnimatedContent(
        targetState = singleBannerType,
        transitionSpec = {
            fadeIn(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)) using
                SizeTransform(clip = false) { _, _ ->
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                }
        },
        label = "identity_banner_mode_transition",
        modifier = modifier
    ) { singleType ->
        if (singleType != null) {
            IdentityCodeBanner(
                type = singleType,
                useOriginalBrandIcons = useOriginalBrandIcons,
                onFeedbackMessage = onFeedbackMessage
            )
        } else {
            CompactIdentityCodeBar(
                enabledTypes = enabledTypes,
                useOriginalBrandIcons = useOriginalBrandIcons,
                onFeedbackMessage = onFeedbackMessage
            )
        }
    }
}

/**
 * 多个身份码/取件码对称图标模式：
 * 仅保留外层液态玻璃卡片与统一层级标题「身份码/取件码」，去除图标外层小框，
 * 2～7 枚统一 Apple 连续圆角应用图标等距对称排布，兼顾美观与舒适点按。
 */
@Composable
fun CompactIdentityCodeBar(
    enabledTypes: List<IdentityCodeType>,
    useOriginalBrandIcons: Boolean = false,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val latestFeedback by rememberUpdatedState(onFeedbackMessage)
    val targetIconSize = when {
        enabledTypes.size >= 7 -> 38.dp
        enabledTypes.size == 6 -> 42.dp
        enabledTypes.size == 5 -> 46.dp
        enabledTypes.size == 4 -> 50.dp
        else -> 54.dp
    }
    val targetHorizontalPad = when {
        enabledTypes.size >= 7 -> 0.dp
        enabledTypes.size == 6 -> 1.dp
        enabledTypes.size == 5 -> 2.dp
        enabledTypes.size == 4 -> 4.dp
        else -> 8.dp
    }
    val iconSize by animateDpAsState(
        targetValue = targetIconSize,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 520f),
        label = "compact_identity_icon_size"
    )
    val iconHorizontalPad by animateDpAsState(
        targetValue = targetHorizontalPad,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 520f),
        label = "compact_identity_icon_pad"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .animateContentSize(
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = "身份码/取件码",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            softWrap = false,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
        ) {
            enabledTypes.forEach { type ->
                key(type) {
                    var isPressed by remember { mutableStateOf(false) }
                    val scale by animateFloatAsState(
                        targetValue = if (isPressed) 0.90f else 1f,
                        animationSpec = CONTROL_SETTLE_SPRING,
                        label = "compact_icon_scale"
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .pointerInput(type) {
                                detectTapGestures(
                                    onPress = {
                                        isPressed = true
                                        tryAwaitRelease()
                                        isPressed = false
                                    },
                                    onTap = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        TaobaoDeepLinkLauncher.launchIdentityCode(
                                            context = context,
                                            type = type,
                                            onFeedbackMessage = latestFeedback
                                        )
                                    }
                                )
                            }
                            .padding(horizontal = iconHorizontalPad, vertical = 2.dp)
                    ) {
                        AppBrandIcon(
                            type = type,
                            size = iconSize,
                            useOriginalBrandIcons = useOriginalBrandIcons
                        )
                    }
                }
            }
        }
    }
}

/**
 * 单个身份码液态玻璃快捷 Banner（使用对应菜鸟/淘宝/拼多多/京东应用图标）
 */
@Composable
fun IdentityCodeBanner(
    type: IdentityCodeType,
    useOriginalBrandIcons: Boolean = false,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val latestFeedback by rememberUpdatedState(onFeedbackMessage)
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = CONTROL_SETTLE_SPRING,
        label = "banner_press_scale"
    )

    val brandGradient = remember(type) {
        Brush.linearGradient(colors = listOf(type.primaryColor, type.secondaryColor))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .pointerInput(type) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        TaobaoDeepLinkLauncher.launchIdentityCode(
                            context = context,
                            type = type,
                            onFeedbackMessage = latestFeedback
                        )
                    }
                )
            }
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                AppBrandIcon(
                    type = type,
                    size = 46.dp,
                    useOriginalBrandIcons = useOriginalBrandIcons
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = type.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(AppleCorners.PillShape)
                                .background(type.primaryColor.copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = type.badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = type.primaryColor,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    Text(
                        text = type.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(brush = brandGradient, shape = AppleCorners.PillShape)
                    .clip(AppleCorners.PillShape)
                    .appleBounceClick(pressedScale = 0.94f, highlightAlpha = 0.16f) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        TaobaoDeepLinkLauncher.launchIdentityCode(
                            context = context,
                            type = type,
                            onFeedbackMessage = latestFeedback
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "打开",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = Color.White,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}
