package io.github.mashirojkb.pickupcode.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.ui.components.CONTROL_POP_SPRING
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.materialFadeThrough
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleContinuousCornerShape
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.AppIconCategory
import io.github.mashirojkb.pickupcode.util.AppIconStyle
import io.github.mashirojkb.pickupcode.util.filterAppIcons
import io.github.mashirojkb.pickupcode.util.groupAppIconsByCategory
import io.github.mashirojkb.pickupcode.util.pickNextRandomAppIconStyle
import kotlinx.coroutines.launch

/**
 * 应用图标独立二级页面（方案 1 + 交互 ①）：
 * 顶部实时大图预览卡 + 横向 6 大艺术流派胶囊筛选 + 3 列圆角画廊；
 * 点击任意图标先在顶部预览，确认点击「应用此图标」后才触发系统桌面图标切换。
 */
@Composable
fun AppIconPickerScreen(
    activeStyle: AppIconStyle,
    dailyRandomEnabled: Boolean = false,
    onToggleDailyRandom: (Boolean) -> Unit = {},
    onApplyStyle: (AppIconStyle) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val greenAccent = if (isDark) AppleGreenDark else AppleGreenLight
    val orangeAccent = if (isDark) AppleOrangeDark else AppleOrangeLight

    var previewStyle by rememberSaveable(activeStyle) { mutableStateOf(activeStyle) }
    var selectedCategory by rememberSaveable { mutableStateOf<AppIconCategory?>(null) }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val galleryListState = rememberLazyListState()
    val filteredIcons = remember(selectedCategory, searchQuery) {
        filterAppIcons(selectedCategory = selectedCategory, query = searchQuery)
    }
    val groupedSections = remember(filteredIcons) {
        groupAppIconsByCategory(filteredIcons)
    }

    LaunchedEffect(selectedCategory) {
        galleryListState.scrollToItem(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = statusBarTop + 8.dp)
    ) {
        // 顶栏：左侧圆形返回键 + 标题与数量徽章 + 右侧搜索开关
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            val circleBg = if (isDark) Color(0xFF1C1C1E) else Color.White
            val circleBorder = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .background(color = circleBg, shape = CircleShape)
                    .border(width = 0.75.dp, color = circleBorder, shape = CircleShape)
                    .clip(CircleShape)
                    .appleBounceClick(pressedScale = 0.92f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBack()
                    }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "返回设置",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "应用图标",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .background(
                            color = blueAccent.copy(alpha = if (isDark) 0.20f else 0.11f),
                            shape = AppleContinuousCornerShape(AppleCorners.Pill)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${AppIconStyle.entries.size} 款",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = blueAccent,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }

            // 手气随机按钮：随机抽取一位大师到顶部实时预览
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .background(color = circleBg, shape = CircleShape)
                    .border(width = 0.75.dp, color = circleBorder, shape = CircleShape)
                    .clip(CircleShape)
                    .appleBounceClick(pressedScale = 0.92f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        previewStyle = pickNextRandomAppIconStyle(previewStyle)
                    }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "随机预览图标",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        color = if (showSearchBar) blueAccent.copy(alpha = if (isDark) 0.24f else 0.12f) else circleBg,
                        shape = CircleShape
                    )
                    .border(
                        width = 0.75.dp,
                        color = if (showSearchBar) blueAccent.copy(alpha = 0.4f) else circleBorder,
                        shape = CircleShape
                    )
                    .clip(CircleShape)
                    .appleBounceClick(pressedScale = 0.92f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showSearchBar = !showSearchBar
                        if (!showSearchBar) {
                            searchQuery = ""
                        }
                    }
            ) {
                Icon(
                    imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (showSearchBar) "关闭搜索" else "搜索图标",
                    tint = if (showSearchBar) blueAccent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 可选折叠搜索栏
        AnimatedVisibility(
            visible = showSearchBar,
            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            val searchShape = remember { AppleContinuousCornerShape(AppleCorners.InnerCard) }
            val searchBg = if (isDark) Color(0xFF1C1C1E) else Color.White
            val searchBorder = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .background(color = searchBg, shape = searchShape)
                    .border(width = 0.75.dp, color = searchBorder, shape = searchShape)
                    .clip(searchShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "搜索艺术家、风格或流派（如 梵高 / 极简 / 蓝）",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            softWrap = false,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(blueAccent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f))
                            .appleBounceClick(pressedScale = 0.9f) {
                                searchQuery = ""
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "清空搜索",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 顶部实时预览与确认应用卡片（交互 ①：先预览、确认后才切换系统图标）
        AppIconLivePreviewCard(
            previewStyle = previewStyle,
            activeStyle = activeStyle,
            isDark = isDark,
            blueAccent = blueAccent,
            greenAccent = greenAccent,
            orangeAccent = orangeAccent,
            onApply = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onApplyStyle(previewStyle)
            },
            onRestoreDefault = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                previewStyle = AppIconStyle.HARA
                onApplyStyle(AppIconStyle.HARA)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 横向 6 大艺术流派胶囊筛选条
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item(key = "cat_all") {
                IconCategoryFilterPill(
                    title = "全部",
                    count = AppIconStyle.entries.size,
                    selected = selectedCategory == null,
                    isDark = isDark,
                    accentColor = blueAccent,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedCategory = null
                    }
                )
            }
            items(items = AppIconCategory.entries, key = { it.name }) { category ->
                val count = remember(category) { category.styles().size }
                IconCategoryFilterPill(
                    title = category.title,
                    count = count,
                    selected = selectedCategory == category,
                    isDark = isDark,
                    accentColor = blueAccent,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedCategory = if (selectedCategory == category) null else category
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3 列苹果连续圆角画廊（全部模式下按 6 大流派分组展示）
        if (groupedSections.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 32.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "未找到匹配的图标",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "换个艺术家名称或风格关键词试试",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                state = galleryListState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 2.dp,
                    bottom = navBarBottom + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // 每日随机轮换开关卡片（仅未搜索时展示于画廊顶部，滚动即自动让出全屏视野）
                if (searchQuery.isBlank()) {
                    item(key = "daily_random_rotation_card") {
                        val cardShape = remember { AppleContinuousCornerShape(AppleCorners.OuterCard) }
                        val cardBg = if (isDark) Color(0xFF1C1C1E) else Color.White
                        val cardBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(color = cardBg, shape = cardShape)
                                .border(width = 0.75.dp, color = cardBorder, shape = cardShape)
                                .clip(cardShape)
                                .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.04f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleDailyRandom(!dailyRandomEnabled)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            color = Color(0xFF8E5AE8),
                                            shape = AppleContinuousCornerShape(8.dp)
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shuffle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "每日随机轮换",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    softWrap = false,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            LiquidSwitch(
                                checked = dailyRandomEnabled,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleDailyRandom(enabled)
                                }
                            )
                        }
                    }
                }

                groupedSections.forEachIndexed { sectionIndex, (category, styles) ->
                    // 仅在「全部」视图或有多个流派时显示流派分组小标题
                    if (selectedCategory == null || groupedSections.size > 1) {
                        item(key = "hdr_${category.name}") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 4.dp,
                                        end = 4.dp,
                                        top = if (sectionIndex == 0) 2.dp else 10.dp,
                                        bottom = 2.dp
                                    )
                            ) {
                                Text(
                                    text = category.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    softWrap = false,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${styles.size} 款",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    val rows = styles.chunked(3)
                    items(
                        items = rows,
                        key = { row -> "row_${category.name}_${row.first().name}" }
                    ) { rowStyles ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowStyles.forEach { style ->
                                AppIconGalleryTile(
                                    style = style,
                                    isActive = style == activeStyle,
                                    isPreviewed = style == previewStyle,
                                    isDark = isDark,
                                    blueAccent = blueAccent,
                                    greenAccent = greenAccent,
                                    onClick = {
                                        if (previewStyle != style) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            previewStyle = style
                                        } else if (style != activeStyle) {
                                            // 二次点击已预览项，轻触提示用户点击顶部「应用此图标」
                                            coroutineScope.launch {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - rowStyles.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIconLivePreviewCard(
    previewStyle: AppIconStyle,
    activeStyle: AppIconStyle,
    isDark: Boolean,
    blueAccent: Color,
    greenAccent: Color,
    orangeAccent: Color,
    onApply: () -> Unit,
    onRestoreDefault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCurrentActive = previewStyle == activeStyle

    Column(
        modifier = modifier
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = previewStyle,
                transitionSpec = { materialFadeThrough(durationMillis = 210) },
                label = "preview_icon_artwork"
            ) { target ->
                AppIconArtworkThumb(
                    style = target,
                    size = 68.dp,
                    cornerRadius = 17.dp,
                    isDark = isDark
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = previewStyle.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (previewStyle.isDefault) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(
                                    color = orangeAccent.copy(alpha = if (isDark) 0.22f else 0.13f),
                                    shape = AppleContinuousCornerShape(AppleCorners.Pill)
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "默认",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                color = orangeAccent,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                    if (isCurrentActive) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(
                                    color = greenAccent.copy(alpha = if (isDark) 0.22f else 0.13f),
                                    shape = AppleContinuousCornerShape(AppleCorners.Pill)
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "使用中",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                color = greenAccent,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${previewStyle.category.title} · ${previewStyle.subtitle}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (isCurrentActive) {
                        "点选下方任意图标即可实时预览"
                    } else {
                        "点击下方按钮切换，返回桌面稍候生效"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            val btnShape = remember { AppleContinuousCornerShape(AppleCorners.InnerCard) }
            val primaryBg by animateColorAsState(
                targetValue = if (isCurrentActive) {
                    if (isDark) Color(0xFF2C2C2E) else Color(0xFFEEEEF3)
                } else {
                    blueAccent
                },
                animationSpec = tween(200),
                label = "apply_btn_bg"
            )
            val primaryContent by animateColorAsState(
                targetValue = if (isCurrentActive) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    Color.White
                },
                animationSpec = tween(200),
                label = "apply_btn_fg"
            )

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .background(color = primaryBg, shape = btnShape)
                    .clip(btnShape)
                    .then(
                        if (!isCurrentActive) {
                            Modifier.appleBounceClick(pressedScale = 0.97f, onClick = onApply)
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (isCurrentActive) greenAccent else primaryContent,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isCurrentActive) "当前已启用" else "应用「${previewStyle.displayName}」",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    color = primaryContent,
                    softWrap = false,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (activeStyle != AppIconStyle.HARA) {
                val secondaryBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(42.dp)
                        .background(color = secondaryBg, shape = btnShape)
                        .clip(btnShape)
                        .appleBounceClick(pressedScale = 0.96f, onClick = onRestoreDefault)
                        .padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "恢复默认",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun IconCategoryFilterPill(
    title: String,
    count: Int,
    selected: Boolean,
    isDark: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val pillShape = remember { AppleContinuousCornerShape(AppleCorners.Pill) }
    val bg by animateColorAsState(
        targetValue = if (selected) {
            accentColor
        } else {
            if (isDark) Color(0xFF1C1C1E) else Color.White
        },
        animationSpec = tween(180),
        label = "cat_pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(180),
        label = "cat_pill_fg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) {
            accentColor
        } else {
            if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
        },
        animationSpec = tween(180),
        label = "cat_pill_border"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(color = bg, shape = pillShape)
            .border(width = 0.75.dp, color = border, shape = pillShape)
            .clip(pillShape)
            .appleBounceClick(pressedScale = 0.95f, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 13.sp
            ),
            color = fg,
            softWrap = false,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            ),
            color = if (selected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
            softWrap = false,
            maxLines = 1
        )
    }
}

@Composable
private fun AppIconGalleryTile(
    style: AppIconStyle,
    isActive: Boolean,
    isPreviewed: Boolean,
    isDark: Boolean,
    blueAccent: Color,
    greenAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tileShape = remember { AppleContinuousCornerShape(AppleCorners.InnerCard) }
    val bg by animateColorAsState(
        targetValue = when {
            isPreviewed -> blueAccent.copy(alpha = if (isDark) 0.18f else 0.09f)
            isActive -> greenAccent.copy(alpha = if (isDark) 0.12f else 0.06f)
            else -> if (isDark) Color(0xFF1C1C1E) else Color.White
        },
        animationSpec = tween(180),
        label = "tile_bg"
    )
    val border by animateColorAsState(
        targetValue = when {
            isPreviewed -> blueAccent
            isActive -> greenAccent.copy(alpha = 0.65f)
            else -> if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
        },
        animationSpec = tween(180),
        label = "tile_border"
    )

    Box(
        modifier = modifier
            .background(color = bg, shape = tileShape)
            .border(
                width = if (isPreviewed || isActive) 1.5.dp else 0.75.dp,
                color = border,
                shape = tileShape
            )
            .clip(tileShape)
            .appleBounceClick(pressedScale = 0.955f, highlightAlpha = 0.04f, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 11.dp)
    ) {
        // 右上角生效标记（桌面当前使用中为绿色对勾，仅预览中为蓝色圆点）
        AnimatedVisibility(
            visible = isActive || isPreviewed,
            enter = scaleIn(initialScale = 0.6f, animationSpec = CONTROL_POP_SPRING) + fadeIn(tween(140)),
            exit = scaleOut(targetScale = 0.6f, animationSpec = tween(110)) + fadeOut(tween(110)),
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            if (isActive) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(18.dp)
                        .background(color = greenAccent, shape = CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "使用中",
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp, end = 2.dp)
                        .size(8.dp)
                        .background(color = blueAccent, shape = CircleShape)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            AppIconArtworkThumb(
                style = style,
                size = 54.dp,
                cornerRadius = 13.5.dp,
                isDark = isDark
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = style.displayName,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = style.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun AppIconArtworkThumb(
    style: AppIconStyle,
    size: Dp,
    cornerRadius: Dp,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = remember(cornerRadius) { AppleContinuousCornerShape(cornerRadius) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .background(color = Color.White, shape = shape)
            .border(
                width = 0.5.dp,
                color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                shape = shape
            )
            .clip(shape)
    ) {
        Image(
            painter = painterResource(id = style.foregroundDrawableRes),
            contentDescription = style.displayName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = 1.44f,
                    scaleY = 1.44f
                )
        )
    }
}
