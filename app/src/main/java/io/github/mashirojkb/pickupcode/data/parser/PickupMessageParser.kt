package io.github.mashirojkb.pickupcode.data.parser

import io.github.mashirojkb.pickupcode.data.local.StationRule

/**
 * 单条解析出的取件记录结果
 */
data class ParsedPickupResult(
    val code: String,
    val stationNumber: Int,
    val stationRawName: String,
    val productName: String,
    val rawMessage: String
)

enum class ParseDiagnoseStatus {
    EMPTY_INPUT,
    TOO_SHORT,
    FILTERED_VERIFICATION,
    FILTERED_MARKETING_OR_DONE,
    MISSING_PICKUP_KEYWORD,
    NO_CODE_FOUND,
    MATCHED
}

/**
 * 识别规则模拟测试的只读诊断结果
 */
data class RuleTestDiagnostic(
    val status: ParseDiagnoseStatus,
    val codes: List<String> = emptyList(),
    val stationNumber: Int = 0,
    val stationDisplayName: String = "待分类快递房",
    val matchedKeyword: String = "",
    val matchedByBuiltinRegex: Boolean = false,
    val productName: String = "",
    val suggestedKeywords: List<String> = emptyList(),
    val reasonText: String = ""
)

/**
 * 智能取件码解析引擎
 *
 * 核心能力：
 * 1. 前置干扰过滤：剔除验证码、已签收、已出库、超时收费、营销退换货等非待取件消息。
 * 2. 强特征词校验：必须包含取件码/提货码/驿站/快递/号房等强特征词。
 * 3. 快递房映射：匹配用户配置的识别规则（支持自定义添加/删除快递房与关键词），未识别归为 0（？待分类）。
 * 4. 一信多码全局拆分：支持 "凭取件码 1-2-3045、1-2-3046 或 2-1-1008 到3号房取件" 拆分为多条独立记录。
 * 5. 不识别也不显示任何快递品牌/代收点别名（如“京东快递”、“多多代收点”等）。
 */
object PickupMessageParser {

    // 1. 排除干扰信息关键词（验证码类 + 已完成/营销提醒类）
    private val EXCLUDE_VERIFICATION_KEYWORDS = listOf(
        "验证码", "动态码", "校验码", "请勿泄露", "登录密码", "修改密码",
        "支付密码", "交易密码", "初始密码", "重置密码", "服务密码", "安全码", "身份验证"
    )

    private val EXCLUDE_MARKETING_OR_DONE_KEYWORDS = listOf(
        "已签收", "已出库", "已代收完成", "已取件", "已被取走", "超时收费", "退换货", "优惠券", "直播间", "直播中"
    )

    // 2. 取件强特征词
    private val STRONG_PICKUP_KEYWORDS = listOf(
        "取件码", "提货码", "取货码", "自提码", "提取码", "取件密码", "开箱密码", "提货密码", "取货密码", "自提密码",
        "取件编号", "取件号", "包裹码", "开箱码", "货架", "凭", "取件", "取货", "自提", "入库", "已放至", "已存放", "已到达",
        "快递", "驿站", "号房", "菜鸟", "丰巢", "兔喜", "妈妈驿站",
        "近邻宝", "熊猫快收", "速递易", "快递柜", "快递点", "快递超市", "快递中心",
        "到站", "待取", "代收点", "服务点", "服务站", "亮灯取货", "亮灯取件", "到店输入"
    )

    // 干扰数字掩码正则（时间、日期、手机号、隐私分机号、打码手机号、座机、客服热线、尾号、计件/金额、地址门牌）
    private val TIME_RANGE_REGEX = Regex("""(?<![A-Za-z0-9-])\d{1,2}:\d{2}(?:\s*[-~至到]\s*\d{1,2}:\d{2})?(?!\d)""")
    private val DATE_REGEX = Regex("""(?<![A-Za-z0-9-])(?:20\d{2}[-/.年]\d{1,2}[-/.月]\d{1,2}日?|\d{1,2}月\d{1,2}日)(?!\d)""")
    private val PRIVACY_EXT_PHONE_REGEX = Regex("""(?<![A-Za-z0-9-])(?:\+?86[-\s]?)?1[3-9]\d{9}[-转]\d{2,6}(?![A-Za-z0-9-])""")
    private val MASKED_PHONE_REGEX = Regex("""(?<![A-Za-z0-9-])(?:\+?86[-\s]?)?1[3-9]\d[\*＊]{2,6}\d{2,4}(?![A-Za-z0-9-])""")
    private val PHONE_REGEX = Regex("""(?<![A-Za-z0-9-])(?:(?:\+?86[-\s]?)?1[3-9]\d{9}|0\d{2,3}-?\d{7,8}|400-?\d{3}-?\d{4}|100\d{2})(?![A-Za-z0-9-])""")
    // 95xxx 客服热线需带电话/客服/致电等前缀，避免误杀 95 开头的 5 位取件尾号（如 95012）
    private val SERVICE_HOTLINE_95_REGEX = Regex(
        """(?:客服(?:电话|热线)?|热线|电话|致电|拨打|咨询|详询|投诉|联系|服务电话|官方电话)\s*[:：]?\s*95\d{3,5}(?![A-Za-z0-9-])"""
    )
    private val TAIL_NUMBER_REGEX = Regex("""(?:手机尾号|尾号|后四位)\s*[:：为是]?\s*\d{4}""")
    private val QUANTITY_REGEX = Regex("""(?<![A-Za-z0-9-])\d+(?:\.\d+)?\s*(?:元|kg(?![A-Za-z])|克|件|个|袋|箱|小时|天|折|号快递房|号快递点|号快递站|号快递超市|号快递中心|号菜鸟驿站|号菜鸟|号代收点|号服务点|号站点|号房|号驿站|号站|号柜|号窗口|号门|号店|号库|号楼|栋|层|室|单元)""")
    // 带横杠的地址门牌/商铺/楼栋号掩码（如 24-101号、24-101室、24-101商铺、XX路24-101、XX小区24-101）
    private val ADDRESS_HYPHEN_SUFFIX_REGEX = Regex(
        """(?<![A-Za-z0-9-])[A-Za-z]?\d{1,4}(?:-\d{1,4}){1,2}\s*(?:号铺|号店|号楼|号房|号院|号门|号网点|号驿站|号|室|铺|商铺|门面|门市|底商|单元|栋|幢|座|层|楼|驿站|快递|网点)"""
    )
    private val ADDRESS_HYPHEN_PREFIX_REGEX = Regex(
        """(?:地址\s*[:：]?\s*[\u4e00-\u9fa5]{0,12}|(?:路|街|巷|弄|道|小区|花园|家园|公寓|大厦|广场|商城|市场|商业街|步行街|苑|园|村|期|栋|幢|座|号楼|单元|门面|底商|商铺|铺面|南门|北门|东门|西门|门口|旁边|对面|楼下|院内)[\u4e00-\u9fa5]{0,4})\s*([A-Za-z]?\d{1,4}(?:-\d{1,4}){1,2})(?![A-Za-z0-9-])"""
    )
    private val ISO_DATE_TOKEN_REGEX = Regex("""^20[2-3]\d-\d{1,2}-\d{1,2}$""")

    // 货架-层-号 横杠格式取件码（如 1-2-3045, 102-2-5, J8-5-3012, A1-2048）
    private val HYPHENATED_CODE_REGEX = Regex(
        """(?<![A-Za-z0-9-])(?:[A-Za-z0-9]{1,5}-\d{1,4}-\d{1,6}|[A-Za-z]{1,3}\d{0,3}-\d{3,6}|\d{1,4}-\d{3,6})(?![A-Za-z0-9-])"""
    )

    // 紧跟在取件码/开箱密码关键词后的单码或多码片段（支持括号/引号包裹、分号/顿号多码并列及跨行排布）
    private val CONTEXTUAL_BLOCK_REGEX = Regex(
        """(?:取件码|提货码|取货码|自提码|提取码|取件编号|取件号|货架号|包裹码|开箱码|取件密码|开箱密码|提货密码|取货密码|自提密码|凭密码|密码|凭码|凭)\s*(?:为|是)?\s*[:：]?\s*[【「『"“（(\[]?\s*([A-Za-z0-9\-、,，;；/或及和与【】「」『』"“”（）()\[\] \t]{3,96})(?=[^A-Za-z0-9\-]|$)"""
    )

    // 拆分多码连接符与成对括号/引号分隔符
    private val MULTI_CODE_SPLIT_REGEX = Regex("""(?:\s*[、,，;；/【】「」『』"“”（）()\[\]]\s*|\s+(?:或|及|和|与)\s+|\s+)""")

    // 单个候选取件码合法性校验
    private val SINGLE_CODE_TOKEN_REGEX = Regex(
        """^(?:[A-Za-z0-9]{1,5}(?:-[A-Za-z0-9]{1,6})+|[A-Za-z]{1,4}\d{3,8}|\d{3,8}[A-Za-z]{1,3}|\d{4,8})$"""
    )

    // 拼多多驿站 / 智能灯条服务站：非传统货架码的「到店输入 / 亮灯取货」数字码提取（仅常规取件码未命中时兜底）
    private val SMART_LIGHT_INPUT_CODE_REGEX = Regex(
        """(?:到店输入|输入尾号|凭尾号|输入取货号|输入取件号|输入)\s*[:：]?\s*([A-Za-z0-9]{4,8})(?=\s*(?:或|/|扫码|亮灯|取货|取件|自提|领取|即可|，|,|。|$))"""
    )
    private val SMART_LIGHT_STATION_CONTEXT_REGEX = Regex(
        """(?:亮灯取货|亮灯取件|扫码亮灯|拼多多服务站|多多代收点|多多买菜)"""
    )
    private val SMART_LIGHT_TAIL_CODE_REGEX = Regex(
        """尾号\s*[:：为是]?\s*(\d{4,6})\s*(?:的)?(?:包裹|快件|快递)"""
    )

    // 内置快递房号兜底正则（支持 1~20 及中文数字一~二十，且仅匹配当前已启用的快递房编号）
    private val STATION_NUMBER_TOKEN = """(?:(?<!\d)(?:20|1\d|[1-9])(?!\d)|(?<![一二三四五六七八九十])(?:二十|十[一二三四五六七八九]|[一二三四五六七八九十]))"""
    private val BUILTIN_STATION_REGEX_LIST = listOf(
        Regex("""($STATION_NUMBER_TOKEN)\s*(?:号|#)\s*(?:快递房|快递站|快递点|快递超市|快递中心|菜鸟驿站|妈妈驿站|兔喜驿站|兔喜超市|兔喜生活|驿站|快递柜|丰巢柜|丰巢|近邻宝|熊猫快收|速递易|代收点|服务点|服务站|站点|菜鸟|兔喜|窗口|库房|超市|房|站|柜|点|门|店|库)"""),
        Regex("""(?:快递房|快递站|快递点|快递超市|快递中心|菜鸟驿站|妈妈驿站|驿站|快递柜|货架房|服务站)\s*#?($STATION_NUMBER_TOKEN)\s*号?""")
    )

    // 商品名称提取正则（仅提取明确带有“您购买的【...】”等商品描述的文本，绝不提取快递或站点名）
    private val PRODUCT_NAME_PATTERNS = listOf(
        Regex("""(?:您购买的|购买的|选购的|订单商品)\s*[【「"“（(]([^】」"”）)\n]{2,30})[】」"”）)]"""),
        Regex("""(?:商品名称|商品名|物品名称)\s*[:：]\s*([^\n，,。；;【】]{2,26})""")
    )

    // 供「归类并记住关键词」与「规则模拟测试」使用的驿站位置关键词候选提取正则
    private val SUGGEST_LOCATION_REGEX = Regex(
        """(?:已到达|已到|已放至|已存放至|已存放|存放于|暂存至|送至|地址\s*[:：]?|请到|请至|到|至|在)\s*([\u4e00-\u9fa5A-Za-z0-9#\-]{2,18}?(?:快递房|快递站|快递点|快递超市|快递中心|菜鸟驿站|妈妈驿站|兔喜驿站|兔喜超市|兔喜生活|驿站|快递柜|丰巢柜|近邻宝|熊猫快收|速递易|代收点|服务点|服务站|自提点|自提柜|站点|号房|号柜|超市))"""
    )
    private val SUGGEST_BRACKET_SIGNATURE_REGEX = Regex("""【([^】\n]{2,16})】""")
    private val SUGGEST_GENERIC_STOPWORDS = setOf(
        "取件码", "提货码", "取货码", "自提码", "快递", "包裹", "驿站", "快递柜", "快递房",
        "快递点", "快递站", "代收点", "服务点", "服务站", "通知", "提醒", "温馨提示", "物流通知", "短信提醒"
    )

    // App 物流截图专用：快递运单号（10~22 位长单号，如 JT0000111122223 / SF1234567890123 / 75892341234567）
    private val WAYBILL_NUMBER_REGEX = Regex("""(?<![A-Za-z0-9-])[A-Za-z]{0,4}\d{10,22}(?![A-Za-z0-9-])""")

    // App 物流截图专用：历史已取 / 未到站分区标题（遇到后截断下方，避免误抓历史已取或运输中列表）
    private val SCREENSHOT_HISTORY_DIVIDER_REGEX = Regex(
        """(?:近[一二三四五六七两\d]+(?:周|天|个月)|近期|历史|全部)\s*(?:已取出|已取件|已取|已签收|已完成)|^(?:已取出快递|已取件记录|历史包裹|历史取件|已签收包裹|已完成订单)$|^(?:运输中|派送中|待发货)\s*[·•・:：]\s*\d+$"""
    )

    // App 物流截图专用：包裹卡片底部按钮/下一卡片分界行（遇到后截断当前包裹窗口，防止跨卡片串备注）
    private val SCREENSHOT_PACKAGE_CARD_END_REGEX = Regex(
        """^(?:身份码取件|去取件|扫码取件|找人代取|通知站长取件|联系驿站|一键取件|代收点(?:\s+代收点)?\s*[>›»]?)$"""
    )

    // App 物流截图专用：电商平台图标水印/来源前缀（如菜鸟卡片蓝箱上的「拼多多」或「天猫 | 示例品牌...」）
    private val SCREENSHOT_PLATFORM_ONLY_REGEX = Regex(
        """^(?:拼多多|淘宝|天猫|京东|抖音|抖音电商|唯品会|闲鱼|小红书|得物|苏宁|苏宁易购|快手|美团|考拉|亚马逊|1688|微信)$""",
        RegexOption.IGNORE_CASE
    )
    private val SCREENSHOT_PLATFORM_PREFIX_REGEX = Regex(
        """^(?:拼多多|淘宝|天猫|京东|抖音|抖音电商|唯品会|闲鱼|小红书|得物|苏宁|苏宁易购|快手|美团)\s*[|｜/·•・:\s]+"""
    )

    // App 物流截图专用：允许紧邻取件码行下方的单字包裹备注（如「茶」「书」「鞋」），但排除常见 UI 单字噪声
    private val SCREENSHOT_SINGLE_CHAR_UI_STOPWORDS = setOf(
        '收', '寄', '取', '件', '查', '全', '去', '看', '点', '号', '房', '站', '码',
        '新', '旧', '热', '多', '少', '无', '有', '是', '否', '开', '关', '在', '到',
        '已', '未', '待', '中', '共', '第', '个', '条', '元', '天', '我', '你', '他',
        '的', '了', '和', '或', '与', '及', '请', '可', '按', '扫', '查', '寄', '发'
    )

    // App 物流截图专用：独立取件码标签行（下一行常为大号裸码，如 "取件码\n382910"）
    private val SCREENSHOT_CODE_LABEL_ONLY_REGEX = Regex(
        """^(?:取件码|提货码|取货码|自提码|提取码|取件编号|开箱密码|取件密码|提货密码|货架号)\s*[:：]?$"""
    )

    // App 物流截图专用：状态栏与系统 UI 噪声行
    private val SCREENSHOT_STATUS_BAR_REGEX = Regex(
        """^(?:\d{1,2}:\d{2}(?::\d{2})?|\d+(?:\.\d+)?\s*[KMGT]?B/s|[45]G|VPN|HD|Wi-?Fi|\d{1,3}%?|[•·….\-_/\s]+)$""",
        RegexOption.IGNORE_CASE
    )

    // App 物流截图专用：物流公司 / 驿站 UI 按钮与提示噪声词（不作为商品名称备注）
    private val SCREENSHOT_NON_PRODUCT_KEYWORDS = listOf(
        "取快递", "投诉反馈", "未展示", "添加快递", "支持退换货", "退换货", "导航", "电话",
        "全选", "找人代取", "通知站长", "身份码", "个人中心", "我的快递", "待取快递", "待取包裹",
        "个快递待取", "件待取", "尾号", "的快递", "已到站", "已入库", "今日入站", "昨日入站", "已入站", "已放至", "已存放",
        "已到达", "营业时间", "扫码取件", "身份码取件", "去取件", "一键取件", "一键核销", "查看物流",
        "物流详情", "复制单号", "复制取件码", "联系驿站", "联系快递", "联系客服", "打电话",
        "到站包裹", "查包裹", "寄退包裹", "包裹管理", "去寄件", "叫闪送", "扫一扫", "取包裹", "寄包裹",
        "裹酱", "笔笔返", "同城闪送", "可能是大重件", "大重件", "待发货", "菜鸟速递",
        "快递柜", "代收点", "服务点", "服务站", "亮灯取货", "亮灯取件", "扫码亮灯", "到店输入", "驿站", "号房", "快递房", "菜鸟裹裹", "菜鸟APP",
        "多多买菜", "极兔速递", "极兔快递", "中通快递", "圆通速递", "圆通快递", "申通快递",
        "韵达快递", "顺丰速运", "顺丰快递", "京东快递", "京东物流", "中国邮政", "邮政EMS",
        "德邦快递", "百世快递", "兔喜生活", "兔喜快递", "丰巢", "近邻宝", "妈妈驿站",
        "熊猫快收", "速递易", "取件码", "提货码", "取货码", "自提码", "运单号", "快递单号",
        "单号", "请凭", "请及时", "温馨提示", "查看更多", "点击查看", "已取出", "已签收",
        "已出库", "已取件", "派送中", "运输中", "揽收", "签收", "核销", "预计", "免费保管",
        "超时", "滞留", "代收", "自提", "货架", "实付款", "合计", "下单时间", "付款时间",
        "准时送达", "按预计时间", "如有疑问", "物流电话", "号码保护", "虚拟号码", "隐私号", "隐私小号", "取件出示虚拟号",
        "无理由退货", "无理由退换", "退货包运费", "退货宝", "极速退款", "运费险", "假一赔", "先用后付",
        "坏果包赔", "晚发赔", "晚必赔", "晚到必赔", "破损包退", "价保", "您的快件", "您的包裹", "联系快递员", "去评价",
        "再来一单", "申请售后", "确认收货", "延长收货", "我要催单", "催促配送", "加入购物车", "猜你喜欢",
        "为你推荐", "看了又看", "更多推荐", "热销推荐", "精选推荐", "相关推荐",
        "还剩", "自动确认", "小时自动", "仓库已发货", "卖家已发货", "承诺", "今天送达", "明日送达",
        "好评率", "小时退款", "实付价", "价格明细", "商品总价", "平台优惠", "红包已抵", "优惠解析",
        "订单信息", "订单保障", "交易快照", "旧物回收", "超时享", "服务已结束", "保障中", "实景找件",
        "畅通", "周一至周日", "查看商品", "查看订单", "商品详情", "续费", "直播中", "送至", "地图", "管家"
    )

    // App 物流截图专用：商品标题行尾可能粘连的价格/折叠箭头/盖章水印清洗（如 "示例品牌/泰式... ^ ¥23.89"、"超时享 保障中"、"管家"）
    private val SCREENSHOT_INLINE_SUFFIX_NOISE_REGEX = Regex(
        """(?:\s*(?:[\^∧∨v>›»]\s*)?[¥￥]\s*\d+(?:\.\d{1,2})?|\s+(?:超时享|保障中|管家|直播中|查看商品|去取件|身份码取件).*|\s*[\^∧∨]\s*)$"""
    )

    // App 物流截图专用：商品标题常见营销前缀清洗（兼容前面混入的商品缩略图短水印碎片）
    private val SCREENSHOT_PRODUCT_PREFIX_REGEX = Regex(
        """^(?:\s*(?:【[^】]{1,8}】|\[[^\]]{1,8}\]|百亿补贴|官方补贴|官方立减|品牌直降|旗舰店|官方旗舰|天猫超市|京东自营|小时达|次日达|包邮|新品|热销|爆款|秒杀|立减|满减|买一送一|顺丰包邮|假一赔十|自营)\s*)+"""
    )
    private val SCREENSHOT_INLINE_BADGE_REGEX = Regex(
        """【(?:自营|包邮|百亿补贴|官方|正品|旗舰|京东自营|天猫超市|小时达|次日达|新品|热销|爆款|秒杀|品牌|严选|精选|特惠)】"""
    )

    // App 物流详情页专用：商品卡片定位强锚点（借鉴开源 Layout-Aware OCR 规则管道思路）
    private val SCREENSHOT_VIEW_PRODUCT_ANCHOR_REGEX = Regex(
        """(?:查看商品|查看订单|商品详情)"""
    )
    private val SCREENSHOT_STORE_HEADER_REGEX = Regex(
        """^[\u4e00-\u9fa5A-Za-z0-9·()（）\s]{2,26}(?:自营店|旗舰店|专卖店|专营店|官方店|官方旗舰|专柜店|折扣店|生活馆|优选店|小店|商行|百货|旗舰|超市)(?:\s+直播中)?\s*[>›»]?$"""
    )
    private val SCREENSHOT_QUANTITY_MARKER_REGEX = Regex(
        """(?:(?<![A-Za-z0-9])[x×X]\s*[1-9]\d{0,2}\b|共\s*[1-9]\d{0,2}\s*件|数量\s*[:：]?\s*[1-9]\d{0,2})"""
    )
    private val SCREENSHOT_SERVICE_TAG_REGEX = Regex(
        """(?:7天无理由|七天无理由|无理由退换?货?|退货包运费|退货宝|极速退款|运费险|假一赔[四十]|坏果包赔|先用后付|破损包退|15天价保)"""
    )
    private val SCREENSHOT_PRICE_MARKER_REGEX = Regex("""[¥￥]\s*\d+(?:\.\d{1,2})?""")
    private val SCREENSHOT_RECOMMENDATION_DIVIDER_REGEX = Regex(
        """^(?:猜你喜欢|为你推荐|看了又看|更多推荐|热销推荐|精选推荐|相关推荐|好物推荐|商品总价|订单信息|订单保障)$"""
    )
    private val SCREENSHOT_RECIPIENT_MASKED_PHONE_REGEX = Regex(
        """(?:(?:\+?86[-\s]?)?1[3-9]\d[\*＊]{2,6}\d{2,4}|(?:\+?86[-\s]?)?1[3-9]\d{9}[-转]\d{2,6}|\d{3}[\*＊]{3,6}\d{2,4}|号码保护|虚拟号码|隐私号|隐私小号|取件出示虚拟号)"""
    )
    private val SCREENSHOT_ADDRESS_LINE_REGEX = Regex(
        """^(?:(?:收|送至)\s+)?[\u4e00-\u9fa5A-Za-z0-9#\-（）()\s]{4,44}(?:省|市|区|县|镇|街道|大道|路|巷|弄|小区|花园|家园|公寓|大厦|广场|校区|大学|学院|宿舍|寝室|教学楼|实验楼|家属院|园区|梅园|兰园|竹园|菊园|桃园|杏园|松园|枫园|桂园|号楼|栋|幢|单元|室)[\u4e00-\u9fa5A-Za-z0-9#\-（）()\s]{0,16}$"""
    )
    private val SCREENSHOT_PURE_SPEC_LINE_REGEX = Regex(
        """^(?:颜色|尺码|规格|款式|型号|版本|套餐|口味|容量)\s*[:：]"""
    )

    /**
     * 判断文本是否通过前置过滤（不含干扰词且包含取件强特征）
     */
    fun passesPreFilter(rawText: String): Boolean {
        val text = rawText.trim()
        if (text.length < 6) return false

        if (EXCLUDE_VERIFICATION_KEYWORDS.any { text.contains(it, ignoreCase = true) }) {
            return false
        }

        if (EXCLUDE_MARKETING_OR_DONE_KEYWORDS.any { text.contains(it, ignoreCase = true) }) {
            return false
        }

        return STRONG_PICKUP_KEYWORDS.any { text.contains(it, ignoreCase = true) }
    }

    /**
     * 解析原始短信文本，返回 0 ~ N 条拆分后的取件记录
     */
    fun parse(
        rawText: String,
        stationRules: List<StationRule>,
        excludedCodeTokens: List<String> = emptyList()
    ): List<ParsedPickupResult> {
        val text = rawText.trim()
        if (!passesPreFilter(text)) {
            return emptyList()
        }

        val combinedExclusions = buildEffectiveExclusions(stationRules, excludedCodeTokens)
        val codes = extractPickupCodes(text, combinedExclusions)
        if (codes.isEmpty()) {
            return emptyList()
        }

        val (stationNumber, stationRawName) = matchStation(text, stationRules)
        val productName = extractProductName(text)

        return codes.map { code ->
            ParsedPickupResult(
                code = code,
                stationNumber = stationNumber,
                stationRawName = stationRawName,
                productName = productName,
                rawMessage = text
            )
        }
    }

    /**
     * 面向 App 物流截图（拼多多「取快递」、菜鸟、淘宝、京东、抖音、微信聊天等）的专用多包裹解析器：
     * 1. 不受 App 界面标签（如「支持退换货」「投诉反馈」）误杀，遇到「近一周已取出快递」等历史分区行时自动截断下方；
     * 2. 自上而下按驿站组头动态分段，同一张长截图含多个驿站与多个取件码时各自精准归类；
     * 3. 在每个包裹的局部行窗口内独立提取商品名称并自动备注（严格过滤物流公司/运单号/按钮提示文案）。
     */
    fun parseScreenshot(
        rawText: String,
        stationRules: List<StationRule>,
        excludedCodeTokens: List<String> = emptyList()
    ): List<ParsedPickupResult> {
        val trimmed = rawText.trim()
        if (trimmed.length < 4) return emptyList()

        val combinedExclusions = buildEffectiveExclusions(stationRules, excludedCodeTokens)
        val rawLines = trimmed.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        // 1. 截断底部「已取出/历史包裹」分区，并剔除状态栏与验证码行
        val activeLines = mutableListOf<String>()
        for (line in rawLines) {
            if (SCREENSHOT_HISTORY_DIVIDER_REGEX.containsMatchIn(line)) {
                break
            }
            if (SCREENSHOT_STATUS_BAR_REGEX.matches(line)) continue
            if (EXCLUDE_VERIFICATION_KEYWORDS.any { line.contains(it, ignoreCase = true) }) continue
            activeLines.add(line)
        }
        if (activeLines.isEmpty()) return emptyList()

        // 2. 预计算每行的驿站匹配与取件码命中（兼容「取件码」标签与码值分两行排布）
        val lineStations = activeLines.map { line -> matchStation(line, stationRules) }
        val lineCodes = MutableList<List<String>>(activeLines.size) { emptyList() }
        val consumedAsCrossLineCode = BooleanArray(activeLines.size)

        for (i in activeLines.indices) {
            if (consumedAsCrossLineCode[i]) continue
            val line = activeLines[i]
            val extracted = extractPickupCodesFromScreenshotLine(line, combinedExclusions)
            if (extracted.isNotEmpty()) {
                lineCodes[i] = extracted
                continue
            }
            if (SCREENSHOT_CODE_LABEL_ONLY_REGEX.matches(line) && i + 1 < activeLines.size) {
                val mergedPair = "$line ${activeLines[i + 1]}"
                val crossExtracted = extractPickupCodesFromScreenshotLine(mergedPair, combinedExclusions)
                if (crossExtracted.isNotEmpty()) {
                    lineCodes[i + 1] = crossExtracted
                    consumedAsCrossLineCode[i + 1] = true
                }
            }
        }

        val codeLineIndices = lineCodes.indices.filter { lineCodes[it].isNotEmpty() }
        if (codeLineIndices.isEmpty()) {
            // 兜底：若截图本身是纯聊天/短信截图但无行内命中，做去标签后的通用解析兜底
            val cleanedWhole = activeLines.joinToString("\n")
            val fallbackCodes = extractPickupCodes(
                WAYBILL_NUMBER_REGEX.replace(cleanedWhole, " "),
                combinedExclusions
            )
            if (fallbackCodes.isEmpty()) return emptyList()
            val (fallbackStation, fallbackRaw) = matchStation(cleanedWhole, stationRules)
            val fallbackProduct = extractProductName(cleanedWhole)
            return fallbackCodes.map { code ->
                ParsedPickupResult(
                    code = code,
                    stationNumber = fallbackStation,
                    stationRawName = fallbackRaw,
                    productName = fallbackProduct,
                    rawMessage = cleanedWhole
                )
            }
        }

        val cleanedFullText = activeLines.joinToString("\n")
        val allFoundCodesUpper = codeLineIndices.flatMap { lineCodes[it] }.map { it.uppercase() }.toSet()
        val isSinglePackagePage = allFoundCodesUpper.size == 1
        // 单包裹详情页（如菜鸟地图找件详情、淘宝/抖音/拼多多订单详情页）：
        // 优先跑「全页五重强锚点商品卡片引擎」（顶置查看商品栏 / 店铺名 / 同行价格 / x1 数量 / 售后标签），
        // 避免局部紧邻窗口先把「还剩8天0小时自动确认」「晚到必赔」等状态文案抢跑误抓！
        val anchoredSinglePackageProduct = if (isSinglePackagePage) {
            extractAnchoredOrderCardProduct(
                activeLines = activeLines,
                lineStations = lineStations,
                allCodesUpper = allFoundCodesUpper
            )
        } else {
            ""
        }
        val usedProductLines = mutableSetOf<Int>()
        val resultsByCode = linkedMapOf<String, ParsedPickupResult>()

        // 3. 为每个取件码行确定归属驿站与独立商品备注（同码在图内重复出现时按码合并，优先保留已识别驿站与非空商品名）
        for (posIdx in codeLineIndices.indices) {
            val lineIdx = codeLineIndices[posIdx]
            val prevCodeLineIdx = if (posIdx > 0) codeLineIndices[posIdx - 1] else -1
            val nextCodeLineIdx = if (posIdx + 1 < codeLineIndices.size) codeLineIndices[posIdx + 1] else activeLines.size

            // 驿站归属：优先本行 -> 向上最近驿站组头 -> 向下至下一个码行之前的驿站行（适配码在上/驿站在下的卡片）
            val (stationNum, stationRaw) = resolveScreenshotStationForLine(
                lineIdx = lineIdx,
                nextCodeLineIdx = nextCodeLineIdx,
                lineStations = lineStations
            )

            // 确定该包裹的局部文本窗口（不跨越上一个/下一个取件码行，且不跨越新的驿站组头）
            val windowStart = findPackageWindowStart(
                lineIdx = lineIdx,
                prevCodeLineIdx = prevCodeLineIdx,
                lineStations = lineStations
            )
            val windowEnd = findPackageWindowEnd(
                activeLines = activeLines,
                lineIdx = lineIdx,
                nextCodeLineIdx = nextCodeLineIdx,
                lineStations = lineStations
            )

            val packageProduct = anchoredSinglePackageProduct.ifBlank {
                extractScreenshotProductInWindow(
                    activeLines = activeLines,
                    windowStart = windowStart,
                    windowEnd = windowEnd,
                    codeLineIdx = lineIdx,
                    lineStations = lineStations,
                    allCodesUpper = allFoundCodesUpper,
                    usedProductLines = usedProductLines
                )
            }

            for (code in lineCodes[lineIdx]) {
                val codeKey = code.uppercase()
                val existing = resultsByCode[codeKey]
                if (existing == null) {
                    resultsByCode[codeKey] = ParsedPickupResult(
                        code = code,
                        stationNumber = stationNum,
                        stationRawName = stationRaw,
                        productName = packageProduct,
                        rawMessage = cleanedFullText
                    )
                } else {
                    val bestStationNum = if (existing.stationNumber > 0) existing.stationNumber else stationNum
                    val bestStationRaw = if (existing.stationNumber > 0) existing.stationRawName else stationRaw
                    val bestProduct = existing.productName.ifBlank { packageProduct }
                    resultsByCode[codeKey] = existing.copy(
                        stationNumber = bestStationNum,
                        stationRawName = bestStationRaw,
                        productName = bestProduct
                    )
                }
            }
        }

        return resultsByCode.values.toList()
    }

    private fun extractPickupCodesFromScreenshotLine(
        line: String,
        excludedCodeTokens: List<String>
    ): List<String> {
        // 收件人隐私电话/打码手机号行（如 "张三 86-138****0001 号码保护中"、"13800001111-2345 隐私小号"）整行排除
        val hasExplicitCodeWord = line.contains("取件码") || line.contains("提货码") || line.contains("取货码")
        if (!hasExplicitCodeWord && SCREENSHOT_RECIPIENT_MASKED_PHONE_REGEX.containsMatchIn(line)) {
            return emptyList()
        }
        val withoutWaybills = WAYBILL_NUMBER_REGEX.replace(line, " ")
        return extractPickupCodes(withoutWaybills, excludedCodeTokens)
    }

    private fun resolveScreenshotStationForLine(
        lineIdx: Int,
        nextCodeLineIdx: Int,
        lineStations: List<Pair<Int, String>>
    ): Pair<Int, String> {
        if (lineStations[lineIdx].first > 0) {
            return lineStations[lineIdx]
        }
        for (i in lineIdx - 1 downTo 0) {
            if (lineStations[i].first > 0) {
                return lineStations[i]
            }
        }
        val forwardLimit = minOf(nextCodeLineIdx, lineIdx + 3)
        for (i in lineIdx + 1 until forwardLimit) {
            if (lineStations[i].first > 0) {
                return lineStations[i]
            }
        }
        return 0 to ""
    }

    private fun findPackageWindowStart(
        lineIdx: Int,
        prevCodeLineIdx: Int,
        lineStations: List<Pair<Int, String>>
    ): Int {
        val minStart = maxOf(prevCodeLineIdx + 1, lineIdx - 2)
        var start = lineIdx
        for (i in lineIdx - 1 downTo minStart) {
            if (lineStations[i].first > 0) break
            start = i
        }
        return start
    }

    private fun findPackageWindowEnd(
        activeLines: List<String>,
        lineIdx: Int,
        nextCodeLineIdx: Int,
        lineStations: List<Pair<Int, String>>
    ): Int {
        val maxEnd = minOf(nextCodeLineIdx, lineIdx + 4)
        var end = lineIdx + 1
        for (i in lineIdx + 1 until maxEnd) {
            if (lineStations[i].first > 0 && i > lineIdx + 1) break
            if (SCREENSHOT_PACKAGE_CARD_END_REGEX.matches(activeLines[i])) break
            end = i + 1
        }
        return end
    }

    private fun extractScreenshotProductInWindow(
        activeLines: List<String>,
        windowStart: Int,
        windowEnd: Int,
        codeLineIdx: Int,
        lineStations: List<Pair<Int, String>>,
        allCodesUpper: Set<String>,
        usedProductLines: MutableSet<Int>
    ): String {
        val windowText = activeLines.subList(windowStart, windowEnd).joinToString("\n")
        val explicit = extractProductName(windowText)
        if (explicit.isNotBlank()) return explicit

        // 按距离当前取件码行由近到远搜索（优先取件码下方紧邻行，其次上方紧邻行）
        val candidateIndices = buildList {
            for (i in (codeLineIdx + 1) until windowEnd) add(i)
            for (i in (codeLineIdx - 1) downTo windowStart) add(i)
        }
        for (idx in candidateIndices) {
            if (idx in usedProductLines) continue
            if (lineStations[idx].first > 0) continue
            // 紧邻取件码行下方 1~2 行允许单字汉字备注（如菜鸟卡片里的「茶」「书」「鞋」）
            val allowSingleCjk = idx in (codeLineIdx + 1)..(codeLineIdx + 2)
            val candidate = extractCleanScreenshotProductLine(
                rawLine = activeLines[idx],
                allCodesUpper = allCodesUpper,
                isRecipientAddressLine = isLikelyRecipientAddressLine(activeLines, idx),
                allowSingleCjkChar = allowSingleCjk
            )
            if (candidate.isNotBlank()) {
                usedProductLines.add(idx)
                return candidate
            }
        }
        return ""
    }

    /**
     * 针对单包裹物流详情页（抖音商城 / 淘宝 / 拼多多 / 京东等）的商品卡片强锚点提取：
     * - 锚点：店铺名行（下方第 1 行）、规格数量行 x1 / ×1（上方 1~2 行）、价格行（上方 1~2 行）、售后保障标签（上方 1~2 行）；
     * - 严格屏蔽收件地址、打码手机号、店铺名、SKU 规格行以及底部「猜你喜欢」推荐流。
     */
    private fun extractAnchoredOrderCardProduct(
        activeLines: List<String>,
        lineStations: List<Pair<Int, String>>,
        allCodesUpper: Set<String>
    ): String {
        val searchLimit = activeLines.indexOfFirst { SCREENSHOT_RECOMMENDATION_DIVIDER_REGEX.matches(it) }
            .takeIf { it >= 0 } ?: activeLines.size

        // 找到订单商品卡片的底界：在见过店铺/价格/数量或查看商品锚点之后，遇到售后标签才作为底界截断推荐流广告
        var cardBottomLimit = searchLimit
        var seenCardUpperAnchor = false
        for (i in 0 until searchLimit) {
            val line = activeLines[i]
            if (SCREENSHOT_STORE_HEADER_REGEX.matches(line) ||
                SCREENSHOT_PRICE_MARKER_REGEX.containsMatchIn(line) ||
                SCREENSHOT_QUANTITY_MARKER_REGEX.containsMatchIn(line) ||
                SCREENSHOT_VIEW_PRODUCT_ANCHOR_REGEX.containsMatchIn(line)
            ) {
                seenCardUpperAnchor = true
            }
            if (seenCardUpperAnchor && SCREENSHOT_SERVICE_TAG_REGEX.containsMatchIn(line)) {
                cardBottomLimit = minOf(searchLimit, i + 1)
                break
            }
        }

        // 记录所有强锚点行号，用于给对应紧邻的商品标题行打分
        val viewProductAnchorIndices = mutableSetOf<Int>()
        val storeHeaderIndices = mutableSetOf<Int>()
        val quantityLineIndices = mutableSetOf<Int>()
        val serviceTagIndices = mutableSetOf<Int>()
        val priceLineIndices = mutableSetOf<Int>()

        for (i in 0 until cardBottomLimit) {
            val line = activeLines[i]
            if (SCREENSHOT_VIEW_PRODUCT_ANCHOR_REGEX.containsMatchIn(line)) viewProductAnchorIndices.add(i)
            if (SCREENSHOT_STORE_HEADER_REGEX.matches(line)) storeHeaderIndices.add(i)
            if (SCREENSHOT_QUANTITY_MARKER_REGEX.containsMatchIn(line)) quantityLineIndices.add(i)
            if (SCREENSHOT_SERVICE_TAG_REGEX.containsMatchIn(line)) serviceTagIndices.add(i)
            if (SCREENSHOT_PRICE_MARKER_REGEX.containsMatchIn(line)) priceLineIndices.add(i)
        }

        if (viewProductAnchorIndices.isEmpty() &&
            storeHeaderIndices.isEmpty() &&
            quantityLineIndices.isEmpty() &&
            serviceTagIndices.isEmpty() &&
            priceLineIndices.isEmpty()
        ) {
            return ""
        }

        var bestCandidate = ""
        var bestScore = 0
        var bestIndex = -1

        for (i in 0 until cardBottomLimit) {
            if (lineStations[i].first > 0) continue
            if (i in storeHeaderIndices || i in serviceTagIndices || i in viewProductAnchorIndices) continue
            val rawLine = activeLines[i]
            if (isLikelyRecipientAddressLine(activeLines, i)) continue

            val cleaned = extractCleanScreenshotProductLine(
                rawLine = rawLine,
                allCodesUpper = allCodesUpper,
                isRecipientAddressLine = false,
                allowInlineQuantityStrip = true
            )
            if (cleaned.isBlank()) continue

            var score = 0
            // 1. 菜鸟/物流地图详情页顶置商品栏（如「示例品牌/泰式进口酸辣汤…」下方紧邻「天猫 查看商品 >」）
            if ((i + 1) in viewProductAnchorIndices) score += 95

            // 2. 紧贴店铺名下方 1~3 行（兼容淘宝店铺名下隔一行「88VIP好评率98%…」口碑行）
            if ((i - 1) in storeHeaderIndices) score += 65
            else if ((i - 2) in storeHeaderIndices) score += 50
            else if ((i - 3) in storeHeaderIndices) score += 30

            // 3. 价格锚点：同行右侧带价格（如淘宝「示例品牌/泰式进口酸辣汤面 ^ ¥23.89」）或紧邻下方 1~2 行
            if (i in priceLineIndices) score += 70
            else if ((i + 1) in priceLineIndices) score += 35
            else if ((i + 2) in priceLineIndices) score += 20

            // 4. 紧贴规格/数量行（x1 / ×1）上方 1~3 行（适配淘宝 2~3 行换行商品标题 + SKU 规格行）
            if ((i + 1) in quantityLineIndices) score += 60
            else if ((i + 2) in quantityLineIndices) score += 45
            else if ((i + 3) in quantityLineIndices) score += 30

            // 5. 紧贴售后标签（如「7天无理由退换」「15天价保」）上方 1~4 行
            if ((i + 2) in serviceTagIndices) score += 40
            else if ((i + 1) in serviceTagIndices) score += 25
            else if ((i + 3) in serviceTagIndices) score += 35
            else if ((i + 4) in serviceTagIndices) score += 25

            // 若该行本身带有商品角标（如【自营】【百亿补贴】【包邮】）且非纯规格行，额外加分
            if (SCREENSHOT_INLINE_BADGE_REGEX.containsMatchIn(rawLine)) score += 25
            // 若该行本身带有 x1 数量标记或为纯 SKU 规格行，降低权重让位给上方商品主标题行
            if (i in quantityLineIndices) score -= 35
            if (SCREENSHOT_PURE_SPEC_LINE_REGEX.containsMatchIn(rawLine)) score -= 40
            if (rawLine.startsWith("【") && i in quantityLineIndices) score -= 20

            // 至少命中一个强锚点（score >= 30）才采信，杜绝误抓普通界面提示语
            if (score >= 30 && score > bestScore) {
                bestScore = score
                bestCandidate = cleaned
                bestIndex = i
            }
        }

        // 若命中商品主标题首行，连续检查下方最多 2 行纯标题续行并自动拼接完整商品名（最多 48 字）；
        // 遇到查看商品锚点、店铺名、SKU（【...】）、价格、件数、保障标签、驿站或收件地址立即截断，
        // 并自动剔除左侧商品缩略图误识粘连在续行行首的包装英文（如 "LogoText 酸辣虾浓汤面..."）
        if (bestIndex >= 0 && bestCandidate.length in 2..44) {
            for (offset in 1..2) {
                val nextIdx = bestIndex + offset
                if (nextIdx >= cardBottomLimit) break
                val nextRaw = activeLines[nextIdx]
                if (nextIdx in viewProductAnchorIndices ||
                    nextIdx in storeHeaderIndices ||
                    nextIdx in quantityLineIndices ||
                    nextIdx in serviceTagIndices ||
                    nextIdx in priceLineIndices ||
                    lineStations[nextIdx].first > 0 ||
                    nextRaw.startsWith("【") ||
                    nextRaw.startsWith("[") ||
                    isLikelyRecipientAddressLine(activeLines, nextIdx)
                ) {
                    break
                }
                val strippedNextRaw = nextRaw.replace(Regex("""^[A-Za-z0-9]{3,14}\s+(?=[\u4e00-\u9fa5])"""), "")
                val nextClean = extractCleanScreenshotProductLine(
                    rawLine = strippedNextRaw,
                    allCodesUpper = allCodesUpper,
                    isRecipientAddressLine = false,
                    allowInlineQuantityStrip = false
                )
                if (nextClean.isBlank()) break
                if (!bestCandidate.endsWith(nextClean)) {
                    bestCandidate = (bestCandidate + nextClean).take(48).trimEnd('.', '…', ' ', '，', ',')
                }
                if (bestCandidate.length >= 44) break
            }
        }

        return bestCandidate
    }

    private fun isLikelyRecipientAddressLine(activeLines: List<String>, index: Int): Boolean {
        val line = activeLines[index]
        if (SCREENSHOT_RECIPIENT_MASKED_PHONE_REGEX.containsMatchIn(line)) return true
        if (SCREENSHOT_ADDRESS_LINE_REGEX.matches(line)) return true
        // 紧邻打码手机号/虚拟号上方 1 行的文本大概率是收件地址（如「某某大学示范校区A栋」）
        val nextLine = activeLines.getOrNull(index + 1).orEmpty()
        if (nextLine.isNotEmpty() && SCREENSHOT_RECIPIENT_MASKED_PHONE_REGEX.containsMatchIn(nextLine)) {
            return true
        }
        return false
    }

    private fun extractCleanScreenshotProductLine(
        rawLine: String,
        allCodesUpper: Set<String>,
        isRecipientAddressLine: Boolean = false,
        allowInlineQuantityStrip: Boolean = false,
        allowSingleCjkChar: Boolean = false
    ): String {
        val trimmed = rawLine.trim()
        val minLength = if (allowSingleCjkChar) 1 else 2
        if (trimmed.length < minLength) return ""
        if (isRecipientAddressLine) return ""
        if (SCREENSHOT_STATUS_BAR_REGEX.matches(trimmed)) return ""
        if (SCREENSHOT_PLATFORM_ONLY_REGEX.matches(trimmed)) return ""
        if (SCREENSHOT_STORE_HEADER_REGEX.matches(trimmed)) return ""
        if (SCREENSHOT_RECIPIENT_MASKED_PHONE_REGEX.containsMatchIn(trimmed)) return ""
        if (WAYBILL_NUMBER_REGEX.containsMatchIn(trimmed)) return ""
        if (TIME_RANGE_REGEX.containsMatchIn(trimmed) || PHONE_REGEX.containsMatchIn(trimmed)) return ""
        if (TAIL_NUMBER_REGEX.containsMatchIn(trimmed)) return ""
        // 若商品行内出现【自营】/【百亿补贴】/【包邮】等角标，先剥离角标前可能混入的商品缩略图水印短字（如 "官方补贴 【自营】iQOO..."）
        var working = trimmed
        val badgeMatch = SCREENSHOT_INLINE_BADGE_REGEX.find(working)
        if (badgeMatch != null && badgeMatch.range.first in 1..12) {
            working = working.substring(badgeMatch.range.last + 1).trim()
        }
        // 剥离菜鸟等 App 卡片内的电商平台前缀（如「拼多多 茶」「天猫 | 示例品牌...」）及行尾粘连的价格/盖章水印
        working = SCREENSHOT_PLATFORM_PREFIX_REGEX.replace(working, "").trim()
        working = SCREENSHOT_INLINE_SUFFIX_NOISE_REGEX.replace(working, "").trim()
        if (working.length < minLength || SCREENSHOT_PLATFORM_ONLY_REGEX.matches(working)) return ""
        if (allCodesUpper.any { working.contains(it, ignoreCase = true) }) return ""
        if (SCREENSHOT_NON_PRODUCT_KEYWORDS.any { working.contains(it, ignoreCase = true) }) return ""
        if (allowInlineQuantityStrip) {
            working = SCREENSHOT_QUANTITY_MARKER_REGEX.replace(working, " ").trim()
        }

        // 清洗电商角标与前后标点/省略号
        var cleaned = SCREENSHOT_PRODUCT_PREFIX_REGEX.replace(working, "")
            .trim()
            .trim('·', '•', '|', '｜', '/', '-', '—', ':', '：', '(', ')', '（', '）', '[', ']', '【', '】', '>', '›')
            .trimEnd('.', '…', '。', ' ', '\t')
            .trim()

        if (cleaned.length < minLength) return ""
        val cjkCount = cleaned.count { ch -> ch in '\u4e00'..'\u9fff' }
        if (allowSingleCjkChar && cleaned.length == 1) {
            val ch = cleaned[0]
            if (ch !in '\u4e00'..'\u9fff' || ch in SCREENSHOT_SINGLE_CHAR_UI_STOPWORDS) return ""
            return cleaned
        }
        if (cleaned.length < 2 || cjkCount < 2) return ""
        // 排除纯价格/件数行（如 "￥29.9"、"共2件"）
        if (cleaned.startsWith("￥") || cleaned.startsWith("¥")) return ""
        if (Regex("""^(?:共\s*)?\d+(?:\.\d+)?\s*(?:元|件|个|袋|盒|包|瓶|斤|克|kg)$""", RegexOption.IGNORE_CASE).matches(cleaned)) {
            return ""
        }

        if (cleaned.length > 48) {
            cleaned = cleaned.take(48).trimEnd('.', '…', ' ', '，', ',')
        }
        return cleaned
    }

    private fun buildEffectiveExclusions(
        stationRules: List<StationRule>,
        excludedCodeTokens: List<String>
    ): List<String> {
        val merged = linkedSetOf<String>()
        excludedCodeTokens.forEach { raw ->
            val cleaned = normalizeFullWidthCodeChars(raw.trim())
            if (cleaned.isNotEmpty()) merged.add(cleaned)
        }
        // 自动将用户快递房规则中含横杠的地址关键词（如 "24-101驿站"、"24-101"）排除出取件码候选
        stationRules.forEach { rule ->
            rule.keywords.forEach { kw ->
                val cleaned = normalizeFullWidthCodeChars(kw.trim())
                if (cleaned.contains('-') && cleaned.any { it.isDigit() }) {
                    merged.add(cleaned)
                }
            }
        }
        return merged.toList()
    }

    /**
     * 全局提取短信中的所有取件码（支持全角归一化、地址门牌掩码、自定义屏蔽词、上下文优先及横杠兜底）
     */
    fun extractPickupCodes(
        rawText: String,
        excludedCodeTokens: List<String> = emptyList()
    ): List<String> {
        var sanitized = normalizeFullWidthCodeChars(rawText)
        val normalizedExclusions = excludedCodeTokens
            .map { normalizeFullWidthCodeChars(it.trim()) }
            .filter { it.isNotEmpty() }
            .sortedByDescending { it.length }
        val exactExcludedUpper = normalizedExclusions.map { it.uppercase() }.toSet()

        // 优先屏蔽用户自定义排除词与含横杠驿站地址关键词
        for (excluded in normalizedExclusions) {
            sanitized = maskLiteralSafely(sanitized, excluded)
        }

        sanitized = TIME_RANGE_REGEX.replace(sanitized, " ")
        sanitized = DATE_REGEX.replace(sanitized, " ")
        sanitized = PRIVACY_EXT_PHONE_REGEX.replace(sanitized, " ")
        sanitized = MASKED_PHONE_REGEX.replace(sanitized, " ")
        sanitized = PHONE_REGEX.replace(sanitized, " ")
        sanitized = SERVICE_HOTLINE_95_REGEX.replace(sanitized, " ")
        val sanitizedBeforeTailMask = sanitized
        sanitized = TAIL_NUMBER_REGEX.replace(sanitized, " ")
        sanitized = ADDRESS_HYPHEN_SUFFIX_REGEX.replace(sanitized, " ")
        sanitized = maskAddressPrefixedHyphenCodes(sanitized)
        sanitized = QUANTITY_REGEX.replace(sanitized, " ")

        val extractedCodes = linkedSetOf<String>()

        // 策略 A（主策略）：优先从“取件码/提货码/凭...”上下文语句块中拆分单码与多码
        for (blockMatch in CONTEXTUAL_BLOCK_REGEX.findAll(sanitized)) {
            val blockText = blockMatch.groupValues[1].trim()
            val candidateTokens = blockText.split(MULTI_CODE_SPLIT_REGEX)
            for (rawToken in candidateTokens) {
                val cleaned = rawToken.trim().trim(
                    ':', '：', '.', '。', ',', '，', '、', ';', '；',
                    '[', ']', '【', '】', '「', '」', '『', '』', '(', ')', '（', '）', '"', '“', '”'
                )
                val upper = cleaned.uppercase()
                if (upper !in exactExcludedUpper && isValidPickupCodeToken(cleaned)) {
                    extractedCodes.add(upper)
                }
            }
        }

        // 策略 B（兜底策略）：仅当策略 A 未提取到任何取件码时，才全局扫描标准货架横杠格式，
        // 避免短信中已明确给出「取件码」时仍误抓驿站地址里的带横杠门牌号（如 24-101）
        if (extractedCodes.isEmpty()) {
            for (hyphenMatch in HYPHENATED_CODE_REGEX.findAll(sanitized)) {
                val candidate = hyphenMatch.value.trim()
                val upper = candidate.uppercase()
                if (upper !in exactExcludedUpper && isValidPickupCodeToken(candidate)) {
                    extractedCodes.add(upper)
                }
            }
        }

        // 策略 C（拼多多服务站 / 亮灯取货驿站专用兜底）：
        // 仅当常规取件码与货架横杠码均未命中时，识别「到店输入 95012 或扫码亮灯取货」及拼多多驿站包裹尾号，
        // 绝不干扰已有传统取件码短信中的“尾号xxxx的快递”。
        if (extractedCodes.isEmpty()) {
            for (inputMatch in SMART_LIGHT_INPUT_CODE_REGEX.findAll(sanitized)) {
                val candidate = inputMatch.groupValues[1].trim()
                val upper = candidate.uppercase()
                if (upper !in exactExcludedUpper && isValidPickupCodeToken(candidate)) {
                    extractedCodes.add(upper)
                }
            }
        }
        if (extractedCodes.isEmpty() && SMART_LIGHT_STATION_CONTEXT_REGEX.containsMatchIn(sanitizedBeforeTailMask)) {
            for (tailMatch in SMART_LIGHT_TAIL_CODE_REGEX.findAll(sanitizedBeforeTailMask)) {
                val candidate = tailMatch.groupValues[1].trim()
                val upper = candidate.uppercase()
                if (upper !in exactExcludedUpper && isValidPickupCodeToken(candidate)) {
                    extractedCodes.add(upper)
                }
            }
        }

        return extractedCodes.toList()
    }

    /**
     * 安全屏蔽自定义排除词：若排除词以字母/数字起止，要求两侧不与同类码字符粘连，防止误截断合法更长取件码。
     */
    private fun maskLiteralSafely(text: String, excluded: String): String {
        if (excluded.isEmpty()) return text
        val escaped = Regex.escape(excluded)
        val prefixBoundary = if (excluded.first().isLetterOrDigit()) "(?<![A-Za-z0-9-])" else ""
        val suffixBoundary = if (excluded.last().isLetterOrDigit()) "(?![A-Za-z0-9-])" else ""
        return Regex(prefixBoundary + escaped + suffixBoundary, RegexOption.IGNORE_CASE).replace(text, " ")
    }

    /**
     * 仅抹除地址前缀之后紧跟的带横杠门牌号（保留前面的地址关键词本身，确保后续驿站归类不受影响）。
     */
    private fun maskAddressPrefixedHyphenCodes(text: String): String {
        return ADDRESS_HYPHEN_PREFIX_REGEX.replace(text) { match ->
            val whole = match.value
            val codeGroup = match.groups[1] ?: return@replace whole
            val relStart = codeGroup.range.first - match.range.first
            val relEnd = codeGroup.range.last - match.range.first + 1
            if (relStart in 0..whole.length && relEnd in relStart..whole.length) {
                whole.substring(0, relStart) + " " + whole.substring(relEnd)
            } else {
                whole
            }
        }
    }

    private fun normalizeFullWidthCodeChars(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val mapped = when (ch) {
                in '０'..'９' -> ('0'.code + (ch.code - '０'.code)).toChar()
                in 'Ａ'..'Ｚ' -> ('A'.code + (ch.code - 'Ａ'.code)).toChar()
                in 'ａ'..'ｚ' -> ('a'.code + (ch.code - 'ａ'.code)).toChar()
                '－' -> '-'
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }

    private fun isValidPickupCodeToken(token: String): Boolean {
        if (token.length < 4 || token.length > 18) return false
        if (!SINGLE_CODE_TOKEN_REGEX.matches(token)) return false
        val digitCount = token.count { it.isDigit() }
        if (digitCount < 2) return false
        if (token.length == 11 && token.startsWith("1") && token.all { it.isDigit() }) return false
        if (ISO_DATE_TOKEN_REGEX.matches(token)) return false
        return true
    }

    /**
     * 匹配快递房编号：优先匹配用户配置的识别规则关键词（按词长降序），再走内置号房正则（仅限已存在的快递房）
     */
    fun matchStation(
        text: String,
        stationRules: List<StationRule>
    ): Pair<Int, String> {
        val normalizedText = normalizeFullWidthCodeChars(text)
        val activeNumbers = stationRules.map { it.stationNumber }.toSet()

        val keywordPairs = stationRules
            .filter { it.stationNumber in 1..100 }
            .flatMap { rule ->
                rule.keywords
                    .map { normalizeFullWidthCodeChars(it.trim()) }
                    .filter { it.isNotEmpty() }
                    .map { kw -> kw to rule.stationNumber }
            }
            .sortedByDescending { it.first.length }

        for ((keyword, stationNum) in keywordPairs) {
            if (containsKeywordSafely(normalizedText, keyword)) {
                return stationNum to keyword
            }
        }

        for (regex in BUILTIN_STATION_REGEX_LIST) {
            val match = regex.find(normalizedText)
            if (match != null) {
                val numToken = match.groupValues[1]
                val parsedNum = parseStationDigit(numToken)
                val targetStation = stationRules.firstOrNull { it.badgeNumber == parsedNum }?.stationNumber
                    ?: parsedNum.takeIf { it in activeNumbers }
                if (targetStation != null) {
                    return targetStation to match.value
                }
            }
        }

        return 0 to ""
    }

    /**
     * 安全关键词匹配：
     * 1. 若关键词以数字开头（如 "2号房"），要求前一位不能是数字，避免 "12号房" 误匹配 "2号房"；
     * 2. 若关键词以数字结尾（如 "快递房1"），要求后一位不能是数字，避免 "快递房12" 误匹配 "快递房1"；
     * 3. 若关键词以中文数字一~九开头（如 "二号房"），要求前一位不能是"十"，避免 "十二号房" 误匹配 "二号房"。
     */
    private fun containsKeywordSafely(text: String, keyword: String): Boolean {
        if (keyword.isEmpty()) return false
        val startsWithDigit = keyword.first().isDigit()
        val endsWithDigit = keyword.last().isDigit()
        val startsWithSmallChineseDigit = keyword.first() in "一二三四五六七八九"
        var startIndex = 0
        while (startIndex <= text.length - keyword.length) {
            val idx = text.indexOf(keyword, startIndex = startIndex, ignoreCase = true)
            if (idx < 0) return false
            val endIdx = idx + keyword.length
            val prefixOk = when {
                startsWithDigit -> idx == 0 || !text[idx - 1].isDigit()
                startsWithSmallChineseDigit -> idx == 0 || text[idx - 1] != '十'
                else -> true
            }
            val suffixOk = !endsWithDigit || endIdx >= text.length || !text[endIdx].isDigit()
            if (prefixOk && suffixOk) {
                return true
            }
            startIndex = idx + 1
        }
        return false
    }

    private fun parseStationDigit(token: String): Int {
        val trimmed = token.trim()
        trimmed.toIntOrNull()?.let { return it }
        return when (trimmed) {
            "一" -> 1
            "二" -> 2
            "三" -> 3
            "四" -> 4
            "五" -> 5
            "六" -> 6
            "七" -> 7
            "八" -> 8
            "九" -> 9
            "十" -> 10
            "十一" -> 11
            "十二" -> 12
            "十三" -> 13
            "十四" -> 14
            "十五" -> 15
            "十六" -> 16
            "十七" -> 17
            "十八" -> 18
            "十九" -> 19
            "二十" -> 20
            else -> 0
        }
    }

    /**
     * 提取明确的商品名称（不提取任何快递公司或代收点名称）
     */
    fun extractProductName(fullText: String): String {
        for (pattern in PRODUCT_NAME_PATTERNS) {
            val match = pattern.find(fullText)
            if (match != null) {
                val candidate = match.groupValues[1].trim()
                if (candidate.length >= 2 && !candidate.contains("取件码") && !candidate.contains("提货码")) {
                    return candidate.take(24)
                }
            }
        }
        return ""
    }

    /**
     * 从短信文本中提取候选驿站位置关键词（供待分类取件码「归类并记住关键词」和模拟测试推荐，最多返回 4 个）
     */
    fun suggestStationKeywords(rawText: String): List<String> {
        val text = normalizeFullWidthCodeChars(rawText.trim())
        if (text.isEmpty()) return emptyList()
        val extractedCodes = extractPickupCodes(text).map { it.uppercase() }.toSet()
        val candidates = linkedSetOf<String>()

        fun addCandidate(raw: String) {
            val cleaned = raw.trim().trim(
                '，', ',', '。', '.', '；', ';', '：', ':', '、', '！', '!',
                '【', '】', '（', '）', '(', ')', '「', '」', '"', '“', '”'
            )
            if (cleaned.length !in 2..16) return
            if (cleaned in SUGGEST_GENERIC_STOPWORDS) return
            if (cleaned.uppercase() in extractedCodes) return
            if (cleaned.all { it.isDigit() || it == '-' }) return
            if (PHONE_REGEX.matches(cleaned)) return
            candidates.add(cleaned)
        }

        // 1. 优先提取“已到/放至/地址：XXX驿站/号房/快递柜”等具体位置词
        for (match in SUGGEST_LOCATION_REGEX.findAll(text)) {
            val phrase = match.groupValues[1].trim()
            addCandidate(phrase)
            // 同时补充较短的尾部核心站点词（如“东门快递服务点2号房” -> “2号房”）
            for (builtin in BUILTIN_STATION_REGEX_LIST) {
                builtin.find(phrase)?.value?.let { addCandidate(it) }
            }
        }

        // 2. 提取内置号房/柜号短语
        for (builtin in BUILTIN_STATION_REGEX_LIST) {
            for (match in builtin.findAll(text)) {
                addCandidate(match.value)
            }
        }

        // 3. 提取短信头部签名【...】作为备选关键词
        for (match in SUGGEST_BRACKET_SIGNATURE_REGEX.findAll(text)) {
            addCandidate(match.groupValues[1])
        }

        return candidates.take(4)
    }

    /**
     * 只读识别规则模拟测试：逐层返回过滤原因、提取出的取件码列表、命中的快递房及具体关键词
     */
    fun diagnose(
        rawText: String,
        stationRules: List<StationRule>,
        excludedCodeTokens: List<String> = emptyList()
    ): RuleTestDiagnostic {
        val text = rawText.trim()
        if (text.isEmpty()) {
            return RuleTestDiagnostic(
                status = ParseDiagnoseStatus.EMPTY_INPUT,
                reasonText = "粘贴或输入一条短信以查看实时识别结果"
            )
        }
        if (text.length < 6) {
            return RuleTestDiagnostic(
                status = ParseDiagnoseStatus.TOO_SHORT,
                reasonText = "文本过短（至少需要 6 个字符）"
            )
        }
        val verificationHit = EXCLUDE_VERIFICATION_KEYWORDS.firstOrNull { text.contains(it, ignoreCase = true) }
        if (verificationHit != null) {
            return RuleTestDiagnostic(
                status = ParseDiagnoseStatus.FILTERED_VERIFICATION,
                reasonText = "命中验证码/安全过滤词「$verificationHit」，已自动忽略"
            )
        }
        val doneHit = EXCLUDE_MARKETING_OR_DONE_KEYWORDS.firstOrNull { text.contains(it, ignoreCase = true) }
        if (doneHit != null) {
            return RuleTestDiagnostic(
                status = ParseDiagnoseStatus.FILTERED_MARKETING_OR_DONE,
                reasonText = "命中已签收/营销过滤词「$doneHit」，已自动忽略"
            )
        }
        if (STRONG_PICKUP_KEYWORDS.none { text.contains(it, ignoreCase = true) }) {
            return RuleTestDiagnostic(
                status = ParseDiagnoseStatus.MISSING_PICKUP_KEYWORD,
                reasonText = "未包含取件码、驿站、快递、号房等强特征词"
            )
        }
        val combinedExclusions = buildEffectiveExclusions(stationRules, excludedCodeTokens)
        val codes = extractPickupCodes(text, combinedExclusions)
        if (codes.isEmpty()) {
            return RuleTestDiagnostic(
                status = ParseDiagnoseStatus.NO_CODE_FOUND,
                reasonText = "已通过特征词校验，但未提取到合法取件码格式"
            )
        }

        val normalizedText = normalizeFullWidthCodeChars(text)
        val activeNumbers = stationRules.map { it.stationNumber }.toSet()
        val rulesByNum = stationRules.associateBy { it.stationNumber }

        val customHit = stationRules
            .filter { it.stationNumber in 1..100 }
            .flatMap { rule ->
                rule.keywords
                    .map { normalizeFullWidthCodeChars(it.trim()) }
                    .filter { it.isNotEmpty() }
                    .map { kw -> kw to rule.stationNumber }
            }
            .sortedByDescending { it.first.length }
            .firstOrNull { (keyword, _) -> containsKeywordSafely(normalizedText, keyword) }

        var stationNumber = 0
        var matchedKeyword = ""
        var matchedByBuiltin = false

        if (customHit != null) {
            stationNumber = customHit.second
            matchedKeyword = customHit.first
        } else {
            for (regex in BUILTIN_STATION_REGEX_LIST) {
                val match = regex.find(normalizedText)
                if (match != null) {
                    val parsedNum = parseStationDigit(match.groupValues[1])
                    val targetStation = stationRules.firstOrNull { it.badgeNumber == parsedNum }?.stationNumber
                        ?: parsedNum.takeIf { it in activeNumbers }
                    if (targetStation != null) {
                        stationNumber = targetStation
                        matchedKeyword = match.value
                        matchedByBuiltin = true
                        break
                    }
                }
            }
        }

        val stationDisplayName = if (stationNumber > 0) {
            rulesByNum[stationNumber]?.displayName ?: "${stationNumber}号快递房"
        } else {
            "待分类快递房"
        }
        val productName = extractProductName(text)
        val suggested = if (stationNumber == 0) suggestStationKeywords(text) else emptyList()
        val reason = when {
            stationNumber > 0 && !matchedByBuiltin ->
                "命中「$stationDisplayName」自定义关键词「$matchedKeyword」"
            stationNumber > 0 && matchedByBuiltin ->
                "命中「$stationDisplayName」内置号房规则「$matchedKeyword」"
            else ->
                "未命中任何关键词，将归入「待分类快递房」"
        }

        return RuleTestDiagnostic(
            status = ParseDiagnoseStatus.MATCHED,
            codes = codes,
            stationNumber = stationNumber,
            stationDisplayName = stationDisplayName,
            matchedKeyword = matchedKeyword,
            matchedByBuiltinRegex = matchedByBuiltin,
            productName = productName,
            suggestedKeywords = suggested,
            reasonText = reason
        )
    }
}
