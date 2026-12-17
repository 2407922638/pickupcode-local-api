package io.github.mashirojkb.pickupcode.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeBannersSection
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.RollingCounterText
import io.github.mashirojkb.pickupcode.ui.components.STATION_COLLAPSE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.STATION_EXPAND_SPRING
import io.github.mashirojkb.pickupcode.ui.components.STATION_TRIANGLE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.StationGroupCard
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.materialFadeThrough
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleIconSquircle
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class StationGroupSection(
    val stationNumber: Int,
    val badgeNumber: Int?,
    val displayName: String,
    val items: List<PickupItemEntity>
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    items: List<PickupItemEntity>,
    stationRules: List<StationRule>,
    pickupSortMode: PickupSortMode = PickupSortMode.NAME_ASC,
    enableStationCollapse: Boolean = true,
    enableStationMarkAll: Boolean = true,
    homeSectionOrder: List<HomeSectionType> = HomeSectionType.DEFAULT_ORDER,
    isDataReady: Boolean = true,
    selectedItemIds: Set<Long>,
    isShareSelectionMode: Boolean,
    shareSelectedIds: Set<Long>,
    showCainiaoAppIdentityBanner: Boolean,
    showCainiaoIdentityBanner: Boolean,
    showTaobaoIdentityBanner: Boolean,
    showPinduoduoIdentityBanner: Boolean,
    showJdIdentityBanner: Boolean,
    showJdOrderIdentityBanner: Boolean = false,
    showDouyinIdentityBanner: Boolean,
    useOriginalBrandIcons: Boolean = false,
    identityCodeOrder: List<IdentityCodeType> = IdentityCodeType.entries,
    isTabActive: Boolean = true,
    hasSmsPermission: Boolean,
    onEnterShareMode: () -> Unit,
    onConfirmShare: () -> Unit,
    onExitShareMode: () -> Unit,
    onToggleSelectAllForShare: () -> Unit,
    onToggleSelectAllForPickup: () -> Unit,
    onClearPickupSelection: () -> Unit,
    onToggleShareItem: (PickupItemEntity) -> Unit,
    onRequestSmsPermission: () -> Unit,
    onQuickAddClick: () -> Unit,
    onQuickAddToStation: (Int) -> Unit,
    onToggleSelectItem: (PickupItemEntity) -> Unit,
    onLongPressItem: (PickupItemEntity) -> Unit,
    onClickMoreActions: (PickupItemEntity) -> Unit,
    onClickProductRemark: (PickupItemEntity) -> Unit,
    onMarkStationAllPickedUp: (stationDisplayName: String, stationItems: List<PickupItemEntity>) -> Unit = { _, _ -> },
    onMoveUnclassifiedItems: (List<PickupItemEntity>) -> Unit = {},
    onOpenHistoryPackages: () -> Unit,
    onFeedbackMessage: (String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val pendingItems = remember(items) {
        items.filter { !it.isPickedUp }
    }
    val pickedUpCount = remember(items) {
        items.count { it.isPickedUp }
    }

    val activeStationCount = remember(pendingItems) {
        pendingItems.filter { it.stationNumber > 0 }.map { it.stationNumber }.distinct().size
    }

    val enabledIdentityTypes = remember(
        showCainiaoAppIdentityBanner,
        showCainiaoIdentityBanner,
        showTaobaoIdentityBanner,
        showPinduoduoIdentityBanner,
        showJdIdentityBanner,
        showJdOrderIdentityBanner,
        showDouyinIdentityBanner,
        identityCodeOrder
    ) {
        SettingsDataStore.normalizeIdentityCodeOrder(identityCodeOrder).filter { type ->
            when (type) {
                IdentityCodeType.CAINIAO_APP -> showCainiaoAppIdentityBanner
                IdentityCodeType.CAINIAO -> showCainiaoIdentityBanner
                IdentityCodeType.TAOBAO -> showTaobaoIdentityBanner
                IdentityCodeType.PINDUODUO -> showPinduoduoIdentityBanner
                IdentityCodeType.JD -> showJdIdentityBanner
                IdentityCodeType.JD_ORDER -> showJdOrderIdentityBanner
                IdentityCodeType.DOUYIN -> showDouyinIdentityBanner
            }
        }
    }

    var isSearchExpanded by remember { mutableStateOf(false) }
    var pendingSearchQuery by remember { mutableStateOf("") }
    LaunchedEffect(isTabActive) {
        if (!isTabActive && isSearchExpanded) {
            isSearchExpanded = false
            pendingSearchQuery = ""
        }
    }
    LaunchedEffect(isShareSelectionMode, pendingItems.isEmpty()) {
        if (isShareSelectionMode || pendingItems.isEmpty()) {
            if (isSearchExpanded) {
                isSearchExpanded = false
                pendingSearchQuery = ""
            }
        }
    }
    BackHandler(enabled = isTabActive && isSearchExpanded) {
        isSearchExpanded = false
        pendingSearchQuery = ""
    }

    val displayedPendingItems = remember(pendingItems, isSearchExpanded, pendingSearchQuery, stationRules) {
        if (isSearchExpanded && pendingSearchQuery.isNotBlank()) {
            filterPickedUpHistoryItems(pendingItems, pendingSearchQuery, stationRules)
        } else {
            pendingItems
        }
    }

    val groupedSections = remember(displayedPendingItems, stationRules, pickupSortMode) {
        val rulesByNum = stationRules.associateBy { it.stationNumber }
        val orderMap = stationRules.mapIndexed { index, rule -> rule.stationNumber to index }.toMap()

        displayedPendingItems
            .groupBy { it.stationNumber }
            .map { (stationNum, groupItems) ->
                val rule = rulesByNum[stationNum]
                val displayName = if (stationNum > 0) {
                    rule?.displayName ?: "${stationNum}号快递房"
                } else {
                    "待分类快递房"
                }
                StationGroupSection(
                    stationNumber = stationNum,
                    badgeNumber = null,
                    displayName = displayName,
                    items = PickupItemEntity.sortItems(
                        items = groupItems,
                        sortMode = pickupSortMode
                    )
                )
            }
            .sortedBy { section ->
                if (section.stationNumber == 0) -1
                else orderMap[section.stationNumber] ?: (1000 + section.stationNumber)
            }
    }

    // 始终基于完整待取包裹集合维护快递房编号，避免搜索过滤误清已收起状态
    val allStationNumbers = remember(pendingItems) {
        pendingItems.map { it.stationNumber }.toSet()
    }
    var collapsedStationNumbers by remember { mutableStateOf<Set<Int>>(emptySet()) }
    LaunchedEffect(enableStationCollapse) {
        if (!enableStationCollapse && collapsedStationNumbers.isNotEmpty()) {
            collapsedStationNumbers = emptySet()
        }
    }
    LaunchedEffect(isDataReady, allStationNumbers) {
        if (!isDataReady) return@LaunchedEffect
        if (collapsedStationNumbers.any { it !in allStationNumbers }) {
            collapsedStationNumbers = collapsedStationNumbers.intersect(allStationNumbers)
        }
    }
    val areAllStationsCollapsed = enableStationCollapse &&
        allStationNumbers.isNotEmpty() &&
        allStationNumbers.all { it in collapsedStationNumbers }
    val isSearchingNow = isSearchExpanded && pendingSearchQuery.isNotBlank()
    val effectiveCollapseEnabled = enableStationCollapse && !isSearchingNow

    // 在 LazyColumn 外部统一托管每个快递房的展开/收起物理弹簧动画状态：
    // 1. 一键收起/展开时，屏幕外的快递房也会同步启动同一弹簧轨迹，滚入视口时完整衔接动画；
    // 2. 彻底杜绝 LazyColumn 离屏回收/槽位复用导致局部快递房动画丢失或错乱；
    // 3. 每个快递房独立持有协程 Job，快速点按多个分组互不打断。
    val expandAnimScope = rememberCoroutineScope()
    val stationExpandAnims = remember { mutableMapOf<Int, Animatable<Float, AnimationVector1D>>() }
    val stationTriangleAnims = remember { mutableMapOf<Int, Animatable<Float, AnimationVector1D>>() }
    val stationExpandedTargets = remember { mutableMapOf<Int, Boolean>() }
    val stationExpandJobs = remember { mutableMapOf<Int, Job>() }

    fun getOrCreateExpandAnim(stationNumber: Int, initialExpanded: Boolean): Animatable<Float, AnimationVector1D> =
        stationExpandAnims.getOrPut(stationNumber) {
            Animatable(if (initialExpanded) 1f else 0f)
        }

    fun getOrCreateTriangleAnim(stationNumber: Int, initialExpanded: Boolean): Animatable<Float, AnimationVector1D> =
        stationTriangleAnims.getOrPut(stationNumber) {
            Animatable(if (initialExpanded) 180f else 270f)
        }

    LaunchedEffect(isDataReady, allStationNumbers, collapsedStationNumbers, isSearchingNow, enableStationCollapse) {
        if (!isDataReady) return@LaunchedEffect
        // 清理已清空的快递房动画状态
        val removed = stationExpandedTargets.keys.filter { it !in allStationNumbers }
        for (stationNum in removed) {
            stationExpandJobs.remove(stationNum)?.cancel()
            stationExpandedTargets.remove(stationNum)
            stationExpandAnims.remove(stationNum)
            stationTriangleAnims.remove(stationNum)
        }
        // 为全部现有快递房（含屏幕外分组）同步驱动一致的 Folme 展开/收起弹簧
        for (stationNum in allStationNumbers) {
            val targetExpanded = !enableStationCollapse || isSearchingNow || stationNum !in collapsedStationNumbers
            val expandAnim = getOrCreateExpandAnim(stationNum, targetExpanded)
            val triangleAnim = getOrCreateTriangleAnim(stationNum, targetExpanded)
            val previousTarget = stationExpandedTargets[stationNum]
            if (previousTarget == null) {
                stationExpandedTargets[stationNum] = targetExpanded
                expandAnim.snapTo(if (targetExpanded) 1f else 0f)
                triangleAnim.snapTo(if (targetExpanded) 180f else 270f)
            } else if (previousTarget != targetExpanded) {
                stationExpandedTargets[stationNum] = targetExpanded
                stationExpandJobs[stationNum]?.cancel()
                stationExpandJobs[stationNum] = expandAnimScope.launch {
                    launch {
                        expandAnim.animateTo(
                            targetValue = if (targetExpanded) 1f else 0f,
                            animationSpec = if (targetExpanded) STATION_EXPAND_SPRING else STATION_COLLAPSE_SPRING
                        )
                    }
                    launch {
                        triangleAnim.animateTo(
                            targetValue = if (targetExpanded) 180f else 270f,
                            animationSpec = STATION_TRIANGLE_SPRING
                        )
                    }
                }
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusBarTop + 14.dp,
            bottom = 116.dp + navBarBottom
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "home_header", contentType = "header") {
            val pendingCount = pendingItems.size
            val pendingIds = remember(pendingItems) {
                pendingItems.asSequence().map { it.id }.toSet()
            }
            val activePickupSelectedCount = remember(pendingIds, selectedItemIds) {
                selectedItemIds.count { it in pendingIds }
            }
            val activeShareSelectedCount = remember(pendingIds, shareSelectedIds) {
                shareSelectedIds.count { it in pendingIds }
            }
            HomeTopHeader(
                totalPending = pendingCount,
                activeStationCount = activeStationCount,
                hasSmsPermission = hasSmsPermission,
                hasStationGroups = isDataReady && pendingCount > 0,
                enableStationCollapse = effectiveCollapseEnabled,
                areAllStationsCollapsed = areAllStationsCollapsed,
                onToggleCollapseAllStations = {
                    collapsedStationNumbers = if (areAllStationsCollapsed) {
                        emptySet()
                    } else {
                        allStationNumbers
                    }
                },
                isSearchExpanded = isSearchExpanded,
                searchQuery = pendingSearchQuery,
                matchedPendingCount = displayedPendingItems.size,
                onToggleSearch = {
                    if (isSearchExpanded) {
                        isSearchExpanded = false
                        pendingSearchQuery = ""
                    } else {
                        isSearchExpanded = true
                    }
                },
                onSearchQueryChange = { pendingSearchQuery = it.take(36) },
                pickupSelectedCount = activePickupSelectedCount,
                allSelectedForPickup = pendingCount > 0 && activePickupSelectedCount == pendingCount,
                isShareSelectionMode = isShareSelectionMode,
                shareSelectedCount = activeShareSelectedCount,
                allSelectedForShare = pendingCount > 0 && activeShareSelectedCount == pendingCount,
                onEnterShareMode = onEnterShareMode,
                onConfirmShare = onConfirmShare,
                onExitShareMode = onExitShareMode,
                onToggleSelectAllForShare = onToggleSelectAllForShare,
                onToggleSelectAllForPickup = onToggleSelectAllForPickup,
                onClearPickupSelection = onClearPickupSelection,
                onRequestSmsPermission = onRequestSmsPermission,
                isDark = isDark
            )
        }

        if (isDataReady) {
            for (sectionType in homeSectionOrder) {
                when (sectionType) {
                    HomeSectionType.IDENTITY_CODES -> {
                        // 身份码入口：开启 1 个时显示完整 Banner；开启 2～7 个时平滑切换为对称图标模式
                        if (enabledIdentityTypes.isNotEmpty()) {
                            item(key = "identity_code_section", contentType = "banner") {
                                IdentityCodeBannersSection(
                                    enabledTypes = enabledIdentityTypes,
                                    useOriginalBrandIcons = useOriginalBrandIcons,
                                    onFeedbackMessage = onFeedbackMessage,
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                        placementSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                                        fadeOutSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                                    )
                                )
                            }
                        }
                    }

                    HomeSectionType.PICKUP_LIST -> {
                        if (groupedSections.isEmpty()) {
                            item(key = "empty_state", contentType = "empty") {
                                val isSearchEmpty = isSearchExpanded && pendingSearchQuery.isNotBlank() && pendingItems.isNotEmpty()
                                AnimatedContent(
                                    targetState = isSearchEmpty,
                                    transitionSpec = {
                                        materialFadeThrough(durationMillis = 200, initialScale = 0.96f)
                                    },
                                    label = "home_empty_state_transition",
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                        placementSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                                        fadeOutSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                                    )
                                ) { searchEmpty ->
                                    if (searchEmpty) {
                                        EmptySearchResultCard(
                                            query = pendingSearchQuery,
                                            onClearSearch = { pendingSearchQuery = "" }
                                        )
                                    } else {
                                        EmptyPickupStateCard(
                                            hasSmsPermission = hasSmsPermission,
                                            onRequestSmsPermission = onRequestSmsPermission,
                                            onQuickAddClick = onQuickAddClick
                                        )
                                    }
                                }
                            }
                        } else {
                            items(
                                items = groupedSections,
                                key = { section -> "station_group_${section.stationNumber}" },
                                contentType = { "station_group" }
                            ) { section ->
                                val isExpanded = !enableStationCollapse || isSearchingNow || section.stationNumber !in collapsedStationNumbers
                                val expandAnim = remember(section.stationNumber) {
                                    getOrCreateExpandAnim(section.stationNumber, isExpanded)
                                }
                                val triangleAnim = remember(section.stationNumber) {
                                    getOrCreateTriangleAnim(section.stationNumber, isExpanded)
                                }
                                StationGroupCard(
                                    stationNumber = section.stationNumber,
                                    badgeNumber = section.badgeNumber,
                                    stationDisplayName = section.displayName,
                                    items = section.items,
                                    selectedItemIds = if (isShareSelectionMode) shareSelectedIds else selectedItemIds,
                                    isShareSelectionMode = isShareSelectionMode,
                                    isExpanded = isExpanded,
                                    collapseEnabled = effectiveCollapseEnabled,
                                    showMarkAllAction = enableStationMarkAll,
                                    onToggleExpand = {
                                        if (effectiveCollapseEnabled) {
                                            collapsedStationNumbers = if (isExpanded) {
                                                collapsedStationNumbers + section.stationNumber
                                            } else {
                                                collapsedStationNumbers - section.stationNumber
                                            }
                                        }
                                    },
                                    onToggleSelectItem = if (isShareSelectionMode) onToggleShareItem else onToggleSelectItem,
                                    onLongPressItem = onLongPressItem,
                                    onClickMoreActions = onClickMoreActions,
                                    onClickProductRemark = onClickProductRemark,
                                    onQuickAddToStation = { onQuickAddToStation(section.stationNumber) },
                                    onMarkStationAllPickedUp = {
                                        onMarkStationAllPickedUp(section.displayName, section.items)
                                    },
                                    onMoveUnclassifiedItem = { targetItem ->
                                        onMoveUnclassifiedItems(listOf(targetItem))
                                    },
                                    externalExpandProgressState = expandAnim.asState(),
                                    externalTriangleRotationState = triangleAnim.asState(),
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                        placementSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                                        fadeOutSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                                    )
                                )
                            }
                        }
                    }

                    HomeSectionType.HISTORY_PACKAGES -> {
                        // 历史包裹入口卡片（永久保存取件记录，点击弹窗查看或恢复）
                        item(key = "history_packages_card", contentType = "history_banner") {
                            HistoryPackagesBannerCard(
                                pickedUpCount = pickedUpCount,
                                isDark = isDark,
                                onClick = onOpenHistoryPackages,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                    placementSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                                    fadeOutSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class HomeHeaderMode {
    NORMAL,
    PICKUP_SELECT,
    SHARE_SELECT
}

private enum class HomeSubtitleMode {
    SHARE_SELECT,
    PICKUP_SELECT,
    SEARCH_FILTER,
    PENDING_STATIONS,
    PENDING_UNCLASSIFIED,
    EMPTY
}

@Composable
private fun HomeTopHeader(
    totalPending: Int,
    activeStationCount: Int,
    hasSmsPermission: Boolean,
    hasStationGroups: Boolean,
    enableStationCollapse: Boolean,
    areAllStationsCollapsed: Boolean,
    onToggleCollapseAllStations: () -> Unit,
    isSearchExpanded: Boolean,
    searchQuery: String,
    matchedPendingCount: Int,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    pickupSelectedCount: Int,
    allSelectedForPickup: Boolean,
    isShareSelectionMode: Boolean,
    shareSelectedCount: Int,
    allSelectedForShare: Boolean,
    onEnterShareMode: () -> Unit,
    onConfirmShare: () -> Unit,
    onExitShareMode: () -> Unit,
    onToggleSelectAllForShare: () -> Unit,
    onToggleSelectAllForPickup: () -> Unit,
    onClearPickupSelection: () -> Unit,
    onRequestSmsPermission: () -> Unit,
    isDark: Boolean
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val primaryColor = MaterialTheme.colorScheme.primary
    val headerMode = when {
        isShareSelectionMode -> HomeHeaderMode.SHARE_SELECT
        pickupSelectedCount > 0 -> HomeHeaderMode.PICKUP_SELECT
        else -> HomeHeaderMode.NORMAL
    }
    val showSelectAllOnLeft = headerMode != HomeHeaderMode.NORMAL
    val isAllSelected = if (headerMode == HomeHeaderMode.SHARE_SELECT) {
        allSelectedForShare
    } else {
        allSelectedForPickup
    }
    // 退场期间保持「全选」最后一次选中配色，防止点击「取消」时从实心蓝闪烁变回浅蓝
    val lastAllSelectedHolder = remember { object { var value = false } }
    if (showSelectAllOnLeft) {
        lastAllSelectedHolder.value = isAllSelected
    }
    val displayedAllSelected = if (showSelectAllOnLeft) isAllSelected else lastAllSelectedHolder.value

    val showSearchField = isSearchExpanded && headerMode == HomeHeaderMode.NORMAL
    LaunchedEffect(showSearchField) {
        if (showSearchField) {
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        } else {
            focusManager.clearFocus(force = false)
            keyboardController?.hide()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val fontScale = LocalDensity.current.fontScale
            val showCollapseToggle = hasStationGroups && enableStationCollapse
            // 按实际可用宽度与系统字体缩放自适应分享按钮文案，彻底杜绝窄屏或大字号下「分享取件码」末字裁切
            val useCompactShareLabel = (showCollapseToggle && (maxWidth < 344.dp || fontScale > 1.06f)) ||
                (!hasSmsPermission && maxWidth < 380.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
            ) {
                AnimatedContent(
                    targetState = showSelectAllOnLeft,
                    transitionSpec = {
                        materialFadeThrough(
                            durationMillis = 220,
                            initialScale = 0.92f,
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        )
                    },
                    contentAlignment = Alignment.CenterStart,
                    label = "home_header_left_transition"
                ) { inSelectAllMode ->
                    if (inSelectAllMode) {
                        val selectAllBg by animateColorAsState(
                            targetValue = if (displayedAllSelected) primaryColor else primaryColor.copy(alpha = 0.14f),
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "select_all_pill_bg"
                        )
                        val selectAllFg by animateColorAsState(
                            targetValue = if (displayedAllSelected) Color.White else primaryColor,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "select_all_pill_fg"
                        )
                        val selectAllBorder by animateColorAsState(
                            targetValue = if (displayedAllSelected) {
                                Color.Transparent
                            } else {
                                primaryColor.copy(alpha = if (isDark) 0.28f else 0.20f)
                            },
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "select_all_pill_border"
                        )
                        LiquidGlassCapsuleButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (headerMode == HomeHeaderMode.SHARE_SELECT) {
                                    onToggleSelectAllForShare()
                                } else {
                                    onToggleSelectAllForPickup()
                                }
                            },
                            containerColor = selectAllBg,
                            borderColor = selectAllBorder,
                            horizontalPadding = 14.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = "全选",
                                tint = selectAllFg,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "全选",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = selectAllFg,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "取件码",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.semantics { heading() }
                            )
                            AnimatedVisibility(
                                visible = !hasSmsPermission,
                                enter = expandHorizontally(
                                    expandFrom = Alignment.Start,
                                    clip = true,
                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(durationMillis = 150, delayMillis = 50)),
                                exit = fadeOut(animationSpec = tween(durationMillis = 90)) +
                                    shrinkHorizontally(
                                        shrinkTowards = Alignment.Start,
                                        clip = true,
                                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                                    )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .background(statusAmber.copy(alpha = if (isDark) 0.18f else 0.14f), AppleCorners.PillShape)
                                            .clip(AppleCorners.PillShape)
                                            .appleBounceClick(pressedScale = 0.95f, onClick = onRequestSmsPermission)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(statusAmber)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "授权短信",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusAmber,
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // 顶栏右侧胶囊组：采用 MaterialFadeThrough 顺序淡换，普通态与选择态绝不同时占位，杜绝右侧越界或胶囊碰撞
                AnimatedContent(
                    targetState = headerMode == HomeHeaderMode.NORMAL,
                    transitionSpec = {
                        materialFadeThrough(
                            durationMillis = 220,
                            initialScale = 0.92f,
                            transformOrigin = TransformOrigin(1f, 0.5f)
                        )
                    },
                    contentAlignment = Alignment.CenterEnd,
                    label = "home_header_right_transition"
                ) { isNormalMode ->
                    val headerPillBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
                    val headerPillBorder = if (isDark) {
                        Color.White.copy(alpha = 0.10f)
                    } else {
                        Color(0xFF1C1C1E).copy(alpha = 0.06f)
                    }
                    val headerPillFg = MaterialTheme.colorScheme.onSurface
                    if (isNormalMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedVisibility(
                                visible = hasStationGroups,
                                enter = expandHorizontally(
                                    expandFrom = Alignment.End,
                                    clip = true,
                                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(durationMillis = 150, delayMillis = 50)),
                                exit = fadeOut(animationSpec = tween(durationMillis = 80)) +
                                    shrinkHorizontally(
                                        shrinkTowards = Alignment.End,
                                        clip = true,
                                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                                    )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val searchBg by animateColorAsState(
                                        targetValue = if (isSearchExpanded) primaryColor else headerPillBg,
                                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                        label = "home_search_btn_bg"
                                    )
                                    val searchFg by animateColorAsState(
                                        targetValue = if (isSearchExpanded) Color.White else headerPillFg,
                                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                        label = "home_search_btn_fg"
                                    )
                                    val searchBorder by animateColorAsState(
                                        targetValue = if (isSearchExpanded) Color.Transparent else headerPillBorder,
                                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                        label = "home_search_btn_border"
                                    )

                                    // 单色搜索圆形工具按钮（激活态切换系统强调蓝）
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(searchBg, CircleShape)
                                            .border(0.6.dp, searchBorder, CircleShape)
                                            .clip(CircleShape)
                                            .appleBounceClick(pressedScale = 0.92f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleSearch()
                                            }
                                    ) {
                                        AnimatedContent(
                                            targetState = isSearchExpanded,
                                            transitionSpec = {
                                                materialFadeThrough(durationMillis = 180, initialScale = 0.85f)
                                            },
                                            contentAlignment = Alignment.Center,
                                            label = "home_search_icon_morph"
                                        ) { expanded ->
                                            Icon(
                                                imageVector = if (expanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                                contentDescription = if (expanded) "关闭搜索" else "搜索待取快递",
                                                tint = searchFg,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = enableStationCollapse,
                                        enter = expandHorizontally(
                                            expandFrom = Alignment.End,
                                            clip = true,
                                            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                        ) + fadeIn(animationSpec = tween(durationMillis = 140, delayMillis = 50)),
                                        exit = fadeOut(animationSpec = tween(durationMillis = 80)) +
                                            shrinkHorizontally(
                                                shrinkTowards = Alignment.End,
                                                clip = true,
                                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                                            )
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            if (hasSmsPermission) {
                                                LiquidGlassCapsuleButton(
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onToggleCollapseAllStations()
                                                    },
                                                    containerColor = headerPillBg,
                                                    borderColor = headerPillBorder,
                                                    horizontalPadding = 10.dp
                                                ) {
                                                    AnimatedContent(
                                                        targetState = areAllStationsCollapsed,
                                                        transitionSpec = {
                                                            materialFadeThrough(durationMillis = 180, initialScale = 0.92f)
                                                        },
                                                        contentAlignment = Alignment.Center,
                                                        label = "collapse_all_button_content"
                                                    ) { collapsed ->
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(
                                                                imageVector = if (collapsed) {
                                                                    Icons.Rounded.UnfoldMore
                                                                } else {
                                                                    Icons.Rounded.UnfoldLess
                                                                },
                                                                contentDescription = if (collapsed) "一键展开" else "一键收起",
                                                                tint = headerPillFg,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text(
                                                                text = if (collapsed) "展开" else "收起",
                                                                style = MaterialTheme.typography.labelMedium.copy(
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    fontSize = 13.sp
                                                                ),
                                                                color = headerPillFg,
                                                                softWrap = false,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .background(headerPillBg, CircleShape)
                                                        .border(0.6.dp, headerPillBorder, CircleShape)
                                                        .clip(CircleShape)
                                                        .appleBounceClick(pressedScale = 0.93f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onToggleCollapseAllStations()
                                                        }
                                                ) {
                                                    AnimatedContent(
                                                        targetState = areAllStationsCollapsed,
                                                        transitionSpec = {
                                                            materialFadeThrough(durationMillis = 180, initialScale = 0.85f)
                                                        },
                                                        contentAlignment = Alignment.Center,
                                                        label = "collapse_all_icon_only_content"
                                                    ) { collapsed ->
                                                        Icon(
                                                            imageVector = if (collapsed) {
                                                                Icons.Rounded.UnfoldMore
                                                            } else {
                                                                Icons.Rounded.UnfoldLess
                                                            },
                                                            contentDescription = if (collapsed) "一键展开" else "一键收起",
                                                            tint = headerPillFg,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                            }

                            LiquidGlassCapsuleButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onEnterShareMode()
                                },
                                containerColor = headerPillBg,
                                borderColor = headerPillBorder,
                                horizontalPadding = if (useCompactShareLabel) 11.dp else 10.dp
                            ) {
                                ForwardArrowIcon(
                                    tint = headerPillFg,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (useCompactShareLabel) "分享" else "分享取件码",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    ),
                                    color = headerPillFg,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        val showShareSelectedButton = headerMode == HomeHeaderMode.PICKUP_SELECT || shareSelectedCount > 0
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            // 「取消」恒定锚定最右侧不动；「分享已选」在其左侧就地微缩淡入淡出，零横向推挤零抖动
                            AnimatedVisibility(
                                visible = showShareSelectedButton,
                                enter = fadeIn(
                                    animationSpec = tween(durationMillis = 150, easing = LinearOutSlowInEasing)
                                ) + scaleIn(
                                    initialScale = 0.92f,
                                    transformOrigin = TransformOrigin(1f, 0.5f),
                                    animationSpec = tween(durationMillis = 170, easing = LinearOutSlowInEasing)
                                ),
                                exit = fadeOut(
                                    animationSpec = tween(durationMillis = 90, easing = FastOutLinearInEasing)
                                ) + scaleOut(
                                    targetScale = 0.92f,
                                    transformOrigin = TransformOrigin(1f, 0.5f),
                                    animationSpec = tween(durationMillis = 90, easing = FastOutLinearInEasing)
                                )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    LiquidGlassCapsuleButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (headerMode == HomeHeaderMode.SHARE_SELECT) {
                                                onConfirmShare()
                                            } else {
                                                onEnterShareMode()
                                            }
                                        },
                                        containerColor = primaryColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                                        borderColor = Color.Transparent,
                                        horizontalPadding = 12.dp
                                    ) {
                                        ForwardArrowIcon(
                                            tint = primaryColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "分享已选",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            ),
                                            color = primaryColor,
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                            }

                            LiquidGlassCapsuleButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isShareSelectionMode) {
                                        onExitShareMode()
                                    } else {
                                        onClearPickupSelection()
                                    }
                                },
                                containerColor = headerPillBg,
                                borderColor = headerPillBorder,
                                horizontalPadding = 14.dp
                            ) {
                                Text(
                                    text = "取消",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    ),
                                    color = headerPillFg,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        val subtitleMode = when {
            isShareSelectionMode -> HomeSubtitleMode.SHARE_SELECT
            pickupSelectedCount > 0 -> HomeSubtitleMode.PICKUP_SELECT
            isSearchExpanded && searchQuery.isNotBlank() -> HomeSubtitleMode.SEARCH_FILTER
            totalPending > 0 && activeStationCount > 0 -> HomeSubtitleMode.PENDING_STATIONS
            totalPending > 0 -> HomeSubtitleMode.PENDING_UNCLASSIFIED
            else -> HomeSubtitleMode.EMPTY
        }
        val subtitleStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
        val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant

        AnimatedContent(
            targetState = subtitleMode,
            transitionSpec = { materialFadeThrough(durationMillis = 200) },
            label = "home_header_subtitle_transition",
            modifier = Modifier.padding(top = 4.dp)
        ) { mode ->
            when (mode) {
                HomeSubtitleMode.SHARE_SELECT -> Row(verticalAlignment = Alignment.CenterVertically) {
                    RollingCounterText(
                        count = shareSelectedCount,
                        prefix = "已选 ",
                        suffix = " / $totalPending 件 · 点击卡片或「全选」",
                        style = subtitleStyle,
                        color = subtitleColor
                    )
                }

                HomeSubtitleMode.PICKUP_SELECT -> Row(verticalAlignment = Alignment.CenterVertically) {
                    RollingCounterText(
                        count = pickupSelectedCount,
                        prefix = "已选 ",
                        suffix = " / $totalPending 件 · 可底部操作或直接分享",
                        style = subtitleStyle,
                        color = subtitleColor
                    )
                }

                HomeSubtitleMode.SEARCH_FILTER -> Row(verticalAlignment = Alignment.CenterVertically) {
                    RollingCounterText(
                        count = matchedPendingCount,
                        prefix = "匹配 ",
                        suffix = " / 共 $totalPending 件待取快递",
                        style = subtitleStyle,
                        color = subtitleColor
                    )
                }

                HomeSubtitleMode.PENDING_STATIONS -> Row(verticalAlignment = Alignment.CenterVertically) {
                    RollingCounterText(
                        count = totalPending,
                        prefix = "当前 ",
                        suffix = " 件待取 · 分布在 ",
                        style = subtitleStyle,
                        color = subtitleColor
                    )
                    RollingCounterText(
                        count = activeStationCount,
                        suffix = " 个快递房",
                        style = subtitleStyle,
                        color = subtitleColor
                    )
                }

                HomeSubtitleMode.PENDING_UNCLASSIFIED -> Row(verticalAlignment = Alignment.CenterVertically) {
                    RollingCounterText(
                        count = totalPending,
                        prefix = "当前 ",
                        suffix = " 件待取 · 待分类快递房",
                        style = subtitleStyle,
                        color = subtitleColor
                    )
                }

                HomeSubtitleMode.EMPTY -> Text(
                    text = "每次打开自动扫描最近 7 天取件短信",
                    style = subtitleStyle,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 首页液态玻璃待取快递搜索胶囊（参考 compose-miuix-ui/miuix InputField：严格裁切平滑展开、自动聚焦、关闭收键盘）
        AnimatedVisibility(
            visible = showSearchField,
            enter = expandVertically(
                expandFrom = Alignment.Top,
                clip = true,
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
            ) + fadeIn(
                animationSpec = tween(durationMillis = 160, delayMillis = 50, easing = LinearOutSlowInEasing)
            ),
            exit = fadeOut(
                animationSpec = tween(durationMillis = 85, easing = FastOutLinearInEasing)
            ) + shrinkVertically(
                shrinkTowards = Alignment.Top,
                clip = true,
                animationSpec = spring(dampingRatio = 0.92f, stiffness = 460f)
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            color = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF),
                            shape = AppleCorners.PillShape
                        )
                        .border(
                            width = 0.6.dp,
                            color = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1C1C1E).copy(alpha = 0.07f),
                            shape = AppleCorners.PillShape
                        )
                        .clip(AppleCorners.PillShape)
                        .padding(start = 14.dp, end = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "搜索取件码、商品备注或快递房",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(primaryColor),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                        )
                    }
                    AnimatedVisibility(
                        visible = searchQuery.isNotEmpty(),
                        enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.85f, animationSpec = tween(120)),
                        exit = fadeOut(tween(80)) + scaleOut(targetScale = 0.85f, animationSpec = tween(80))
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .appleBounceClick(pressedScale = 0.90f, role = Role.Button) {
                                    onSearchQueryChange("")
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.14f else 0.08f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "清除搜索词",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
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
private fun EmptySearchResultCard(
    query: String,
    onClearSearch: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = primaryColor.copy(alpha = 0.72f),
            modifier = Modifier.size(34.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "未找到「$query」相关待取快递",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(12.dp))
        LiquidGlassCapsuleButton(
            onClick = onClearSearch,
            containerColor = primaryColor.copy(alpha = 0.14f),
            borderColor = primaryColor.copy(alpha = 0.26f),
            horizontalPadding = 16.dp
        ) {
            Text(
                text = "清空搜索词",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = primaryColor,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ForwardArrowIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val tipX = w * 0.88f
        val tipY = h * 0.38f

        val stem = Path().apply {
            moveTo(w * 0.12f, h * 0.84f)
            cubicTo(
                w * 0.14f, h * 0.44f,
                w * 0.42f, tipY,
                tipX, tipY
            )
        }
        val head = Path().apply {
            moveTo(w * 0.58f, h * 0.14f)
            lineTo(tipX, tipY)
            lineTo(w * 0.58f, h * 0.62f)
        }
        val stroke = Stroke(
            width = 1.9.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        drawPath(path = stem, color = tint, style = stroke)
        drawPath(path = head, color = tint, style = stroke)
    }
}

@Composable
private fun EmptyPickupStateCard(
    hasSmsPermission: Boolean,
    onRequestSmsPermission: () -> Unit,
    onQuickAddClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(54.dp)
                .clipAppleIconSquircle()
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
        ) {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "暂无待取快递",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            softWrap = false,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (hasSmsPermission) {
                "每次打开自动扫描最近 7 天取件短信\n也可点击底部「+」手动添加"
            } else {
                "授予短信读取权限后\n每次打开将自动扫描最近 7 天取件短信"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        LiquidGlassCapsuleButton(
            onClick = if (hasSmsPermission) onQuickAddClick else onRequestSmsPermission,
            containerColor = MaterialTheme.colorScheme.primary,
            borderColor = Color.Transparent,
            height = 42.dp,
            horizontalPadding = 20.dp
        ) {
            Icon(
                imageVector = if (hasSmsPermission) Icons.Rounded.Add else Icons.Rounded.Security,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (hasSmsPermission) "添加取件码" else "授权短信读取",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HistoryPackagesBannerCard(
    pickedUpCount: Int,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .appleBounceClick(pressedScale = 0.982f, highlightAlpha = 0.06f) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clipAppleIconSquircle()
                    .background(statusGreen)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "历史包裹",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "取件记录永久保存 · 点击查看",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            RollingCounterText(
                count = pickedUpCount,
                suffix = " 件",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = "查看历史包裹",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}
