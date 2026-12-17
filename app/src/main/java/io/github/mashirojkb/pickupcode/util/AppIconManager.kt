package io.github.mashirojkb.pickupcode.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import io.github.mashirojkb.pickupcode.R
import java.time.LocalDate
import kotlin.random.Random

enum class AppIconCategory(val title: String) {
    GRAPHIC_INDUSTRIAL("平面与工业"),
    GEOMETRIC_OP("几何与错视"),
    POP_STREET("波普与涂鸦"),
    COLOR_SURREAL("色域与超现实"),
    ARCHITECTURE("建筑与空间"),
    EASTERN_CLASSIC("东方与经典");

    fun styles(): List<AppIconStyle> = AppIconStyle.entries.filter { it.category == this }
}

enum class AppIconStyle(
    val aliasClassName: String,
    val displayName: String,
    val subtitle: String,
    @get:DrawableRes val foregroundDrawableRes: Int,
    val category: AppIconCategory
) {
    // 1. 平面与工业（15 款，原研哉默认首位）
    HARA(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityHaraAlias",
        displayName = "原研哉",
        subtitle = "原生牛皮纸箱",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_hara,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    RAMS(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityRamsAlias",
        displayName = "迪特·拉姆斯",
        subtitle = "博朗 ET66 工业极简",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_rams,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    RAND(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityRandAlias",
        displayName = "保罗·兰德",
        subtitle = "IBM 负空间条纹",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_rand,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    TANAKA(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityTanakaAlias",
        displayName = "田中一光",
        subtitle = "日本舞踊几何平涂",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_tanaka,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    FUKUDA(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityFukudaAlias",
        displayName = "福田繁雄",
        subtitle = "正负形反转错觉",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_fukuda,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    SATO(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivitySatoAlias",
        displayName = "佐藤可士和",
        subtitle = "红白极简模数格",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_sato,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    BASS(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityBassAlias",
        displayName = "索尔·巴斯",
        subtitle = "迷魂记锐利剪纸",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_bass,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    VIGNELLI(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityVignelliAlias",
        displayName = "马西莫·维涅里",
        subtitle = "纽约地铁彩线网格",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_vignelli,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    BROCKMANN(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityBrockmannAlias",
        displayName = "米勒-布罗克曼",
        subtitle = "瑞士网格等比阵列",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_brockmann,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    AICHER(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityAicherAlias",
        displayName = "奥托·艾舍",
        subtitle = "慕尼黑奥运模数线",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_aicher,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    SOTTSASS(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivitySottsassAlias",
        displayName = "埃托雷·索特萨斯",
        subtitle = "孟菲斯撞色与颗粒",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_sottsass,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    KARE(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityKareAlias",
        displayName = "苏珊·凯尔",
        subtitle = "初代 Mac 1-bit 像素",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_kare,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    GLASER(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityGlaserAlias",
        displayName = "米尔顿·格拉泽",
        subtitle = "彩虹波浪黑剪影",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_glaser,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    HARPER(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityHarperAlias",
        displayName = "查理·哈珀",
        subtitle = "复古硬边几何自然",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_harper,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    CROUWEL(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityCrouwelAlias",
        displayName = "维姆·克劳威尔",
        subtitle = "新字母表网格切槽",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_crouwel,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),

    // 2. 几何与错视（16 款，蒙德里安首位）
    MONDRIAN(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityMondrianAlias",
        displayName = "蒙德里安",
        subtitle = "经典三原色构图",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_mondrian,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    ALBERS(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityAlbersAlias",
        displayName = "约瑟夫·阿尔伯斯",
        subtitle = "向正方形致敬嵌套",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_albers,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    MALEVICH(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityMalevichAlias",
        displayName = "马列维奇",
        subtitle = "至上主义悬浮色块",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_malevich,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    KANDINSKY(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityKandinskyAlias",
        displayName = "瓦西里·康定斯基",
        subtitle = "构图八号点线交响",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_kandinsky,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    LISSITZKY(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityLissitzkyAlias",
        displayName = "埃尔·利西茨基",
        subtitle = "红楔子构成主义",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_lissitzky,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    LEWITT(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityLeWittAlias",
        displayName = "索尔·勒维特",
        subtitle = "不完整开放立方体",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_lewitt,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    ESCHER(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityEscherAlias",
        displayName = "M. C. 埃舍尔",
        subtitle = "彭罗斯不可能立方",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_escher,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    VASARELY(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityVasarelyAlias",
        displayName = "维克多·瓦萨雷里",
        subtitle = "Vega-Nor 光学鼓包",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_vasarely,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    RILEY(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityRileyAlias",
        displayName = "布里奇特·莱利",
        subtitle = "黑白压缩棋盘错视",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_riley,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    STELLA(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityStellaAlias",
        displayName = "弗兰克·斯特拉",
        subtitle = "量角器荧光彩虹弧",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_stella,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    KELLY(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityKellyAlias",
        displayName = "埃尔斯沃斯·凯利",
        subtitle = "红蓝绿无边纯平涂",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_kelly,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    BUREN(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityBurenAlias",
        displayName = "丹尼尔·布伦",
        subtitle = "等宽黑白竖条纹",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_buren,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    KLEE(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityKleeAlias",
        displayName = "保罗·克利",
        subtitle = "塞内西奥低饱拼布",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_klee,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    BAYER(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityBayerAlias",
        displayName = "赫伯特·拜耶",
        subtitle = "包豪斯原色几何块",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_bayer,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    DELAUNAY(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityDelaunayAlias",
        displayName = "索尼娅·德劳内",
        subtitle = "电棱镜同心彩弧",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_delaunay,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    NOLAND(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityNolandAlias",
        displayName = "肯尼斯·诺兰",
        subtitle = "靶心与 V 形色带",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_noland,
        category = AppIconCategory.GEOMETRIC_OP
    ),

    // 3. 波普与涂鸦（10 款）
    WARHOL(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityWarholAlias",
        displayName = "安迪·沃霍尔",
        subtitle = "布里洛商业盒子",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_warhol,
        category = AppIconCategory.POP_STREET
    ),
    LICHTENSTEIN(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityLichtensteinAlias",
        displayName = "罗伊·利希滕斯坦",
        subtitle = "本戴网点漫画冲击",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_lichtenstein,
        category = AppIconCategory.POP_STREET
    ),
    HARING(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityHaringAlias",
        displayName = "基思·哈林",
        subtitle = "放射短线荧光波普",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_haring,
        category = AppIconCategory.POP_STREET
    ),
    BASQUIAT(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityBasquiatAlias",
        displayName = "巴斯奎特",
        subtitle = "涂鸦叠色三尖皇冠",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_basquiat,
        category = AppIconCategory.POP_STREET
    ),
    KUSAMA(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityKusamaAlias",
        displayName = "草间弥生",
        subtitle = "明黄透视黑波点",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_kusama,
        category = AppIconCategory.POP_STREET
    ),
    MURAKAMI(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityMurakamiAlias",
        displayName = "村上隆",
        subtitle = "超扁平彩虹太阳花",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_murakami,
        category = AppIconCategory.POP_STREET
    ),
    OPIE(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityOpieAlias",
        displayName = "朱利安·奥培",
        subtitle = "粗黑轮廓高明平涂",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_opie,
        category = AppIconCategory.POP_STREET
    ),
    FAIREY(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityFaireyAlias",
        displayName = "谢泼德·费尔雷",
        subtitle = "Hope 四色硬边套印",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_fairey,
        category = AppIconCategory.POP_STREET
    ),
    BANKSY(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityBanksyAlias",
        displayName = "班克西",
        subtitle = "黑白模版与红气球",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_banksy,
        category = AppIconCategory.POP_STREET
    ),
    HOCKNEY(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityHockneyAlias",
        displayName = "大卫·霍克尼",
        subtitle = "加州泳池白色水花",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_hockney,
        category = AppIconCategory.POP_STREET
    ),

    // 4. 色域与超现实（12 款）
    MATISSE(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityMatisseAlias",
        displayName = "亨利·马蒂斯",
        subtitle = "蜗牛剪纸螺旋拼贴",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_matisse,
        category = AppIconCategory.COLOR_SURREAL
    ),
    ROTHKO(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityRothkoAlias",
        displayName = "马克·罗斯科",
        subtitle = "橙红黄羽化色域",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_rothko,
        category = AppIconCategory.COLOR_SURREAL
    ),
    KLEIN(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityKleinAlias",
        displayName = "伊夫·克莱因",
        subtitle = "纯正国际克莱因蓝",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_klein,
        category = AppIconCategory.COLOR_SURREAL
    ),
    MORANDI(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityMorandiAlias",
        displayName = "乔治·莫兰迪",
        subtitle = "灰绿燕麦低饱静物",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_morandi,
        category = AppIconCategory.COLOR_SURREAL
    ),
    PICASSO(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityPicassoAlias",
        displayName = "巴勃罗·毕加索",
        subtitle = "三乐师立体主义拼贴",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_picasso,
        category = AppIconCategory.COLOR_SURREAL
    ),
    MAGRITTE(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityMagritteAlias",
        displayName = "勒内·马格里特",
        subtitle = "蓝天白云与青苹果",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_magritte,
        category = AppIconCategory.COLOR_SURREAL
    ),
    HOPPER(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityHopperAlias",
        displayName = "爱德华·霍普",
        subtitle = "夜鹰冷暗暖光切角",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_hopper,
        category = AppIconCategory.COLOR_SURREAL
    ),
    MIRO(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityMiroAlias",
        displayName = "胡安·米罗",
        subtitle = "极简蓝底诗意点线",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_miro,
        category = AppIconCategory.COLOR_SURREAL
    ),
    DALI(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityDaliAlias",
        displayName = "萨尔瓦多·达利",
        subtitle = "软化熔融垂坠箱体",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_dali,
        category = AppIconCategory.COLOR_SURREAL
    ),
    CHRISTO(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityChristoAlias",
        displayName = "克里斯托夫妇",
        subtitle = "银蓝包裹红十字绳",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_christo,
        category = AppIconCategory.COLOR_SURREAL
    ),
    TURRELL(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityTurrellAlias",
        displayName = "詹姆斯·特瑞尔",
        subtitle = "天空空间发光天窗",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_turrell,
        category = AppIconCategory.COLOR_SURREAL
    ),
    KOONS(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityKoonsAlias",
        displayName = "杰夫·昆斯",
        subtitle = "气球狗电镀镜面",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_koons,
        category = AppIconCategory.COLOR_SURREAL
    ),

    // 5. 建筑与空间（5 款）
    BOFILL(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityBofillAlias",
        displayName = "里卡多·波菲",
        subtitle = "红墙纪念碑谷阶梯",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_bofill,
        category = AppIconCategory.ARCHITECTURE
    ),
    BARRAGAN(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityBarraganAlias",
        displayName = "路易斯·巴拉甘",
        subtitle = "吉拉迪洋红暖黄影",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_barragan,
        category = AppIconCategory.ARCHITECTURE
    ),
    ANDO(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityAndoAlias",
        displayName = "安藤忠雄",
        subtitle = "清水混凝土光十字",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_ando,
        category = AppIconCategory.ARCHITECTURE
    ),
    CORBUSIER(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityCorbusierAlias",
        displayName = "勒·柯布西耶",
        subtitle = "萨伏伊白盒长条窗",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_corbusier,
        category = AppIconCategory.ARCHITECTURE
    ),
    HUNDERTWASSER(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityHundertwasserAlias",
        displayName = "百水先生",
        subtitle = "波浪彩块金色圆顶",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_hundertwasser,
        category = AppIconCategory.ARCHITECTURE
    ),

    // 6. 东方与经典（5 款）
    HOKUSAI(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityHokusaiAlias",
        displayName = "葛饰北斋",
        subtitle = "神奈川普鲁士蓝浪",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_hokusai,
        category = AppIconCategory.EASTERN_CLASSIC
    ),
    WUGUANZHONG(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityWuGuanzhongAlias",
        displayName = "吴冠中",
        subtitle = "双燕留白水墨朱印",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_wuguanzhong,
        category = AppIconCategory.EASTERN_CLASSIC
    ),
    KLIMT(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityKlimtAlias",
        displayName = "古斯塔夫·克里姆特",
        subtitle = "黑金几何马赛克",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_klimt,
        category = AppIconCategory.EASTERN_CLASSIC
    ),
    MUCHA(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityMuchaAlias",
        displayName = "阿尔丰斯·穆夏",
        subtitle = "新艺术粉彩金光环",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_mucha,
        category = AppIconCategory.EASTERN_CLASSIC
    ),
    VANGOGH(
        aliasClassName = "io.github.mashirojkb.pickupcode.MainActivityVanGoghAlias",
        displayName = "文森特·梵高",
        subtitle = "星月夜钴蓝漩涡",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_vangogh,
        category = AppIconCategory.EASTERN_CLASSIC
    );

    val isDefault: Boolean
        get() = this == HARA
}

internal fun filterAppIcons(
    selectedCategory: AppIconCategory?,
    query: String
): List<AppIconStyle> {
    val keyword = query.trim()
    return AppIconStyle.entries.filter { style ->
        val matchesCategory = selectedCategory == null || style.category == selectedCategory
        val matchesQuery = keyword.isEmpty() ||
            style.displayName.contains(keyword, ignoreCase = true) ||
            style.subtitle.contains(keyword, ignoreCase = true) ||
            style.category.title.contains(keyword, ignoreCase = true) ||
            style.name.contains(keyword, ignoreCase = true)
        matchesCategory && matchesQuery
    }
}

internal fun groupAppIconsByCategory(
    icons: List<AppIconStyle>
): List<Pair<AppIconCategory, List<AppIconStyle>>> {
    if (icons.isEmpty()) return emptyList()
    val grouped = icons.groupBy { it.category }
    return AppIconCategory.entries.mapNotNull { category ->
        val items = grouped[category]
        if (items.isNullOrEmpty()) null else category to items
    }
}

internal fun shouldRotateDailyAppIcon(
    enabled: Boolean,
    lastRotateDate: String,
    todayDate: String
): Boolean {
    if (!enabled) return false
    val today = todayDate.trim()
    if (today.isEmpty()) return false
    return lastRotateDate.trim() != today
}

internal fun pickNextRandomAppIconStyle(
    current: AppIconStyle,
    random: Random = Random.Default
): AppIconStyle {
    val candidates = AppIconStyle.entries.filter { it != current }
    if (candidates.isEmpty()) return current
    return candidates[random.nextInt(candidates.size)]
}

internal fun resolveAppIconStyleFromStates(states: Map<AppIconStyle, Int>): AppIconStyle {
    AppIconStyle.entries.firstOrNull { style ->
        states[style] == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }?.let { return it }

    // 首次安装时各组件状态为 COMPONENT_ENABLED_STATE_DEFAULT，由 Manifest 默认启用 HARA
    val defaultState = states[AppIconStyle.HARA]
    if (defaultState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
        return AppIconStyle.HARA
    }
    return AppIconStyle.entries.firstOrNull { style ->
        states[style] != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    } ?: AppIconStyle.HARA
}

/**
 * 严格遵循「先启用目标 alias，再禁用其余 alias」顺序，避免国产 ROM 桌面瞬间失去 Launcher 入口。
 */
internal fun buildIconAliasSwitchPlan(target: AppIconStyle): List<Pair<AppIconStyle, Int>> {
    val plan = ArrayList<Pair<AppIconStyle, Int>>(AppIconStyle.entries.size)
    plan.add(target to PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
    AppIconStyle.entries.forEach { style ->
        if (style != target) {
            plan.add(style to PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
        }
    }
    return plan
}

object AppIconManager {

    fun currentLocalDateKey(): String = LocalDate.now().toString()

    fun getActiveIconStyle(context: Context): AppIconStyle {
        val pm = context.packageManager
        val pkg = context.packageName
        val states = AppIconStyle.entries.associateWith { style ->
            runCatching {
                pm.getComponentEnabledSetting(ComponentName(pkg, style.aliasClassName))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        }
        return resolveAppIconStyleFromStates(states)
    }

    /**
     * 切换桌面图标。若目标风格已是当前生效态则幂等返回 false；实际切换返回 true。
     * 针对 64 个 alias 做了最小化 IPC 优化：仅对需要变更状态的 alias 调用 setComponentEnabledSetting，
     * 同时严格维持「先启用目标，再禁用其他已启用项」的安全顺序。
     */
    fun switchAppIcon(context: Context, target: AppIconStyle): Boolean {
        val pm = context.packageManager
        val pkg = context.packageName
        val states = AppIconStyle.entries.associateWith { style ->
            runCatching {
                pm.getComponentEnabledSetting(ComponentName(pkg, style.aliasClassName))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        }
        val current = resolveAppIconStyleFromStates(states)
        val targetState = states[target] ?: PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        val hasOtherEnabled = AppIconStyle.entries.any { style ->
            style != target && (
                states[style] == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    (style == AppIconStyle.HARA && states[style] == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
                )
        }
        if (current == target && !hasOtherEnabled &&
            (targetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (target == AppIconStyle.HARA && targetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT))
        ) {
            return false
        }

        buildIconAliasSwitchPlan(target).forEach { (style, desiredState) ->
            val currentState = states[style] ?: PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            val needsUpdate = if (desiredState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                currentState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                // 其余 alias 在 Manifest 中默认 enabled="false"，仅当其为 ENABLED（或默认启用的 HARA 为 DEFAULT）时才需显式禁用
                currentState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    (style == AppIconStyle.HARA && currentState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            }
            if (needsUpdate) {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, style.aliasClassName),
                    desiredState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
        return true
    }
}
