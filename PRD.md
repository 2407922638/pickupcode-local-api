# 「取件码」（`PickupCode`）Android 原生应用完整产品与技术规范文档（PRD）

> **目标版本**：`3.6.3`（`versionCode = 106`）  
> **文档定位**：本文档为面向 AI 编码引擎与原生 Android 工程师的**1:1 复现级完整工程规格说明书**，完整沉淀了产品定位、视觉规范、交互细节、动画参数、解析引擎、桌面生态及全部已知避坑约束，阅读本文档即可从零完整重构出一模一样的应用程序。

---

## 1. 产品定位与核心原则

**「取件码」** 是一款极简、高颜值的 Android 本地取件码管理工具。纯本地离线运行，整合最近 7 天短信自动扫描、可选白名单通知合并与内嵌 RapidOCR（PP-OCRv4）离线截图识别，按快递房顺序与货架号/到站时间排序整理，同时提供 7 路平台快捷入口直达、批量勾选核销、隐私脱敏图片分享清单、63 款艺术大师纯矢量应用图标画廊（支持每日首次打开随机轮换）与 7 款固定尺寸桌面小组件。

### 1.1 绝对隐私与离线约束
1. **严格零联网权限**：`AndroidManifest.xml` 中**绝不声明** `INTERNET`、`ACCESS_NETWORK_STATE` 或任何网络通信权限；不声明 `POST_NOTIFICATIONS` 或任何桌面图标角标权限；同样不声明任何相册/外部存储读写权限（仅使用 `FileProvider` 在分享图片时授权单次临时只读 URI，保存支持海报使用 Android 10+ `MediaStore` 分区存储）。
2. **仅使用短信必需权限**：
   - `android.permission.READ_SMS`
   - `android.permission.RECEIVE_SMS`
   - 声明 `<uses-feature android:name="android.hardware.telephony" android:required="false" />`。
   - 声明 `<queries>` 包可见性：`com.cainiao.wireless`、`com.taobao.taobao`、`com.xunmeng.pinduoduo`、`com.jingdong.app.mall`、`com.ss.android.ugc.aweme` 及对应 DeepLink scheme（`tbopen` / `taobao` / `pinduoduo` / `openapp.jdmobile` / `snssdk1128`）。
3. **禁止展示或识别快递品牌/代收点别名**：不识别、不存储、不显示任何快递品牌（如“中通快递”、“京东快递”）或代收点名称；数据库预留字段 `expressCompany` 始终置空 `""`。

### 1.2 明确排除项（禁止擅自添加）
- **不要**接入任何云端 OCR 接口或申请相册/外部存储权限；离线截图识别必须基于纯本地开源引擎（RapidOCR PP-OCRv4 + ONNX Runtime），严格走系统零权限 `PickVisualMedia` 与 `ACTION_SEND` `image/*`，删除原图仅通过 `MediaStore.createDeleteRequest`。
- **不要**在取件码卡片、弹窗或分享图片中计算并展示「已到 N 天 / 滞留天数」标签。
- **不要**保留「以文本分享」或「仅复制文本」的分享入口；分享弹窗仅保留**「以图片分享」**。
- **不要**监听白名单之外的聊天/系统通知；可选的 `PickupNotificationListenerService` 必须严格受「系统通知使用权 + 内置快递/电商白名单」双重约束，首次打开与应用短信权限在同一弹窗分步引导，授权后在设置页自动隐藏，并纯本地复用短信规则与去重合并逻辑。
- **不要**在首页顶部「设置」按钮展示「设置」两字，右上角设置入口在正常模式下只保留简洁的圆形齿轮图标；设置页顶部「设置」二字仅作静态展示，不可点击返回，返回仅保留左上角圆圈内的 `<` 按钮。
- **不要**在应用内任何底部、弹窗或页签保留不优雅的孤儿文字折行（所有短标签、胶囊按钮与次要单行文本均需防折行保护）。

---

## 2. 技术栈、构建配置与工程结构

### 2.1 SDK 与核心依赖版本
- **包名（`applicationId` / `namespace`）**：`io.github.mashirojkb.pickupcode`
- **版本配置**：`versionCode = 106`，`versionName = "3.6.3"`
- **SDK 配置**：`minSdk = 29`（Android 10）、`targetSdk = 35`、`compileSdk = 37`、`buildToolsVersion = "36.0.0"`、`JavaVersion.VERSION_17`
- **Gradle 与插件版本**（`gradle/libs.versions.toml`）：
  - AGP：`9.5.1`（`com.android.application`）
  - Kotlin：`2.3.20`（`kotlin-compose`）
  - KSP：`2.3.6`
  - Compose BOM：`2024.11.00`（`ui`, `ui-graphics`, `material3`, `material-icons-extended`）
  - AndroidX Core KTX：`1.15.0`
  - Activity Compose：`1.9.3`
  - Lifecycle Runtime KTX / Runtime Compose / ViewModel Compose：`2.8.7`
  - Room Runtime / Room KTX / Room Compiler (KSP)：`2.7.2`
  - DataStore Preferences：`1.1.7`
  - Kotlinx Coroutines Android：`1.9.0`
  - RapidOCR Android（PP-OCRv4）：`1.0.0`（底层强制升级 `onnxruntime-android:1.22.0` + `opencv:4.12.0` 全面支持 Android 16 KB 内存页对齐）
  - JUnit：`4.13.2`
- **Release 构建与优化配置**（`app/build.gradle.kts`）：
  - 开启 `isMinifyEnabled = true` 与 `isShrinkResources = true`，使用 `proguard-android-optimize.txt` + `proguard-rules.pro`（保留 `io.github.mashirojkb.pickupcode.data.**` 实体类防 R8 混淆）。
  - Release 使用 `signingConfigs.getByName("debug")` 以保持覆盖升级签名一致。
  - `MainActivity` 开启 `enableEdgeToEdge()`（状态栏/导航栏全透明并随系统深/浅色模式自动切换图标颜色）以及 `enableHighRefreshRate()`（优先选择同分辨率下最高 `refreshRate` 的 `Display.Mode`，如 120Hz）。

### 2.2 完整工程目录结构

```text
app/src/main/
├── AndroidManifest.xml
├── res/
│   ├── drawable/
│   │   ├── ic_launcher_foreground.xml          # 单色主题图标（monochrome）矢量层
│   │   ├── ic_launcher_foreground_hara.xml     # 默认图标前景：原研哉原生瓦楞牛皮纯矢量
│   │   ├── ic_launcher_foreground_*.xml        # 其余 62 款艺术大师等距纯矢量图标前景（共 63 款）
│   │   ├── widget_btn_done.xml                 # 小组件「已取」胶囊按钮背景
│   │   ├── widget_glass_bg.xml                 # 小组件外框 24dp 液态玻璃渐变背景
│   │   └── widget_row_bg*.xml                  # 小组件内卡单卡与合并组（single/top/middle/bottom）背景
│   ├── drawable-nodpi/
│   │   ├── ic_brand_cainiao_app.png            # 菜鸟应用图标（菜鸟APP / 菜鸟身份码共用 + 角标区分）
│   │   ├── ic_brand_taobao.png                 # 淘宝应用图标
│   │   ├── ic_brand_pinduoduo.png              # 拼多多应用图标
│   │   ├── ic_brand_jd.png                     # 京东应用图标（京东身份码 / 京东订单共用 + 角标区分）
│   │   ├── ic_brand_douyin.png                 # 抖音应用图标
│   │   └── img_support_alipay.jpg              # 设置页「支持」支付宝扫码领红包海报
│   ├── layout/
│   │   ├── widget_pickup_code.xml              # 4×4 全能双列小组件主布局
│   │   ├── widget_pickup_code_compact.xml      # 4×3 / 4×2 / 3×3 / 3×2 纯净列表小组件主布局
│   │   ├── widget_pickup_item_two_col.xml      # 宽度 4 双列独立卡片列表行布局
│   │   ├── widget_pickup_item_compact_*.xml    # 宽度 3 单列合并卡片列表行布局（single/top/middle/bottom）
│   │   ├── widget_pickup_shortcut_bar*.xml     # 4×1 / 3×1 固定大图标快捷栏布局
│   │   └── widget_pickup_*_preview.xml         # 全部 7 款小组件 1:1 扁平无 <include> 系统选择器预览图
│   ├── mipmap-anydpi-v26/
│   │   ├── ic_launcher.xml & ic_launcher_round.xml     # 默认自适应图标（原研哉）
│   │   └── ic_launcher_*.xml & ic_launcher_*_round.xml # 其余 62 款艺术大师自适应图标（共 63 套）
│   ├── values/colors.xml & themes.xml & strings.xml
│   ├── values-night/colors.xml & themes.xml
│   └── xml/
│       ├── file_paths.xml                      # cache-path: shared_images/ 供图片分享
│       └── pickup_widget*_info.xml             # 7 款固定尺寸（resizeMode=none）小组件元数据（4×4/4×3/4×2/3×3/3×2/4×1/3×1）
└── java/io/github/mashirojkb/pickupcode/
    ├── PickupApplication.kt                    # 初始化 Room/Settings/Repository，注册 SmsContentObserver
    ├── MainActivity.kt                         # 120Hz 刷新率设置、系统深浅色自适应、受限设置与短信权限流水线、全局 BackHandler、主页与设置页切换、弹窗调度
    ├── data/
    │   ├── local/
    │   │   ├── PickupItemEntity.kt             # Room 表 `pickup_items`、圆圈数字符号映射、NaturalCodeComparator 自然排序与排序模式
    │   │   ├── PickupDao.kt                    # 查询、批量更新、历史包裹查询
    │   │   ├── PickupDatabase.kt               # `pickup_code_local.db` 单例（严格保持 version = 1）
    │   │   └── SettingsDataStore.kt            # DataStore 偏好设置、`StationRule`、默认 1~8 号规则、口令导入导出与排序偏好
    │   ├── parser/
    │   │   └── PickupMessageParser.kt          # 前置拦截、干扰数字掩码、双策略多码拆分、站房匹配、商品备注提取
    │   └── repository/
    │       └── PickupRepository.kt             # 互斥锁防重入、跨来源合并、7天短信全量扫库、`reapplyStationRules`
    ├── service/
    │   ├── SmsReceiver.kt                      # 短信广播 `SMS_RECEIVED`（支持长短信按发件人拼接）+ `SmsContentObserver`
    │   └── PickupNotificationListenerService.kt # 可选纯本地通知读取服务（白名单过滤拼多多/菜鸟/淘宝/京东/顺丰/丰巢/主流快递，与短信自动合并）
    ├── util/
    │   ├── AppIconManager.kt                   # 63 款艺术大师图标分类元数据、alias 安全切换与每日随机轮换判定
    │   ├── PickupShareHelper.kt                # 1080px 浅/深色自适应分组清单长图绘制与 FileProvider 分享
    │   ├── RestrictedSettingsHelper.kt         # Android 15/16 受限设置状态检测与多 ROM 解除指引
    │   └── ScreenshotOcrHelper.kt              # 内嵌 RapidOCR（PP-OCRv4）离线识图引擎、2D 坐标分行重组与后台预热
    ├── ui/
    │   ├── PickupViewModel.kt                  # 主 UI 状态管理、勾选全选/清除、系统 Toast 反馈、规则增删改排导入导出
    │   ├── components/
    │   │   ├── AppBrandIcons.kt                # `AppleIconSquircleShape`、菜鸟/京东角标区分、小组件 192px 高清 Bitmap 缓存
    │   │   ├── TaobaoIdentityBanner.kt         # 7 路「身份码/取件码」入口渲染与统一 DeepLink 启动器
    │   │   ├── StationGroupCard.kt             # 分组外卡、一键已取、折叠展开、快捷「+」、勾选与长按卡片
    │   │   └── FloatingPillDock.kt             # 底部悬浮操作栏（单加号 / 对称三按钮 / 分享确认）
    │   ├── home/
    │   │   ├── HomeScreen.kt                   # 主页面、`HomeTopHeader` 三态平滑过渡、空状态卡片
    │   │   └── HomeDialogs.kt                  # `SpringGlassDialog` 与全部交互弹窗
    │   ├── settings/
    │   │   ├── SettingsScreen.kt               # 排序方式、显示与操作（含删图开关与应用图标入口）、7 路身份码拖拽排序、首页区块排序、识别规则、历史包裹、关于与支持
    │   │   └── AppIconPickerScreen.kt          # 63 款艺术大师图标独立全屏分类画廊（6 大流派筛选、搜索、实时大图预览、手气随机与每日随机轮换开关）
    │   └── theme/
    │       ├── Color.kt                        # Apple HIG 浅/深色调色板 & 7色循环快递房主题色
    │       ├── LiquidGlass.kt                  # 120Hz 高帧率预缓存 `liquidGlass`、`AppleContinuousCornerShape`、`LiquidGlassBackdrop`
    │       ├── Type.kt                         # 全系统字体排版 `PickupCodeMonospaceStyle` & `AppTypography`
    │       └── Theme.kt                        # `PickupCodeTheme(darkTheme)` Light/Dark ColorScheme
    └── widget/
        ├── PickupWidgetProvider.kt             # 4×4 全能双列 Provider、7 路跳转与核销广播、全量 7 款小组件原子同步
        ├── PickupWidgetCompactProvider.kt      # 4×3 / 4×2 / 3×3 / 3×2 纯净列表小组件 Providers
        ├── PickupWidgetShortcutProvider.kt     # 4×1 / 3×1 固定大图标快捷栏 Providers
        └── PickupWidgetService.kt              # `RemoteViewsService`、双列配对与单列分组行构造器
```

---

## 3. 视觉设计系统（120Hz Liquid Glass & Apple HIG）

应用整体支持跟随系统深/浅色模式自动切换（Compose 入口读取 `isSystemInDarkTheme()` 切换 `PickupCodeTheme`，`themes.xml` 设 `forceDarkAllowed="false"` 与透明状态栏/导航栏）；桌面应用图标采用 `mipmap-anydpi-v26` 纯原生 XML 自适应矢量图标，内置 63 款艺术大师风格（默认原研哉），可在独立分类画廊中预览切换或开启每日首次打开随机轮换。

### 3.1 调色板（`Color.kt` & `Theme.kt`）
- **主功能色（Light / Dark）**：
  - Blue：`#007AFF` / `#0A84FF`（Scheme `primary`）
  - Green：`#34C759` / `#30D158`（Scheme `secondary`：勾选「确认已取」与成功态）
  - Orange：`#FF9500` / `#FF9F0A`（Scheme `tertiary`：3 秒「撤销已取」与未授权警告）
  - Red：`#FF3B30` / `#FF453A`（Scheme `error`：「删除」按钮与危险操作）
  - Background / Surface：`#EEF2F9` / `#0B0D13`（背景），`#FFFFFF` / `#1A1D27`（表面）
  - OnBackground / OnSurfaceVariant：`#0F172A` / `#F5F7FA`，`#64748B` / `#94A3B8`
- **品牌色**：
  - 淘宝橙渐变：`TaobaoOrangeStart = #FF6A00` -> `TaobaoOrangeEnd = #FF2E00`
  - 菜鸟蓝渐变：`CainiaoBlueStart = #006EFF` -> `CainiaoBlueEnd = #0055D4`
  - 拼多多红渐变：`PinduoduoRedStart = #E12A1F` -> `PinduoduoRedEnd = #C8161D`
- **快递房循环主题色（`stationAccentColor(stationNumber, isDark)`）**：
  - `<= 0`（？ 待分类）：琥珀黄（Light `#D97706` / Dark `#FFD60A`）
  - 按 `(stationNumber - 1) % 7 + 1` 循环映射 7 种高辨识度 Apple 色：
    1. 科技蓝：`#007AFF` / `#0A84FF`
    2. 翡翠绿：`#28B446` / `#30D158`
    3. 活力橙：`#FF8800` / `#FF9F0A`
    4. 靛青紫：`#5856D6` / `#5E5CE6`
    5. 冰川青：`#0099B8` / `#40C8E0`
    6. 霓虹紫：`#9B38D0` / `#BF5AF2`
    7. 珊瑚红：`#E8254D` / `#FF375F`

### 3.2 圆角与 Apple 连续圆角图标（`LiquidGlass.kt` & `AppBrandIcons.kt`）
- **同心嵌套圆角规范（`AppleCorners`）**：
  - `OuterCard = 24.dp`（外部主卡片、弹窗容器、紧凑栏）
  - `InnerCard = 16.dp`（取件码内卡片、输入框、普通按钮、紧凑格内嵌卡）
  - `SmallElement = 12.dp`（标签、Tab 选中滑块、小元素）
  - `Pill = 999.dp`（悬浮胶囊按钮、计数角标、状态标签）
- **应用图标与卡片的严格抗锯齿 Apple 连续圆角（`AppleIconSquircleShape` & `AppleContinuousCornerShape`）**：
  - **严禁**在菜鸟APP/菜鸟/淘宝/拼多多/京东应用图标外围叠加任何额外白框、圆环、投影底衬或背景边框，直接保持原生全出血正方形图标并按 **iOS `CALayerCornerCurve.continuous` 三段三次贝塞尔连续曲率**（`r = 0.2237 * s`、`p = 1.52866483 * r`、与真机 App Store 图标误差 `< 0.001`）通过 `CompositingStrategy.Offscreen` + `EvenOdd` 矢量抗锯齿遮罩（`clipAppleIconSquircle`）裁剪，杜绝移动端 GPU `clipPath` 模板锯齿。
  - 全局卡片（`OuterCardShape`）、内嵌子卡（`InnerCardShape`）、按钮与标签（`SmallElementShape` / `MicroElementShape`）以及分享清单长图卡片均统一采用三段 `AppleContinuousCornerShape` / `buildAndroidAppleContinuousRectPath`，且 `liquidGlass` 与 `liquidGlassInnerCard` 在 `drawWithCache` `onDrawBehind` 中直接绘制抗锯齿填充与内缩全宽同心折射描边，再执行内容 `.clip(shape)`（`OutlinedTextField` 保留 `RoundedCornerShape` 以确保 Material 3 标签缺口描边无异常）。
  - 桌面小组件同样调用 `loadAppleRoundedIconBitmapForWidget` 对五枚全出血品牌图标按 `inSampleSize` 降采样后使用 `BitmapShader` + `ANTI_ALIAS_FLAG` 三段 Apple Squircle 路径渲染为高清无锯齿 `Bitmap`（`144px`）。

### 3.2.1 63 款艺术大师自适应矢量桌面图标、独立画廊与每日随机轮换规范
1. **63 套原生 `VectorDrawable` 自适应图标**：
   - 背景统一为纯白 `@color/launcher_icon_bg`（浅/深色均为 `#FFFFFFFF`），`<monochrome>` 统一指向极简线稿 `@drawable/ic_launcher_foreground` 以完美兼容 Android 13+ 主题单色图标。
   - 全部 63 款大师图标（默认「原研哉 · 原生瓦楞牛皮」与其余 62 款艺术大师极简等距矢量盒）按 **平面与工业、几何与错视、波普与涂鸦、色域与超现实、建筑与空间、东方与经典** 6 大艺术流派分组归类。
   - **独立全屏分类画廊（`AppIconPickerScreen.kt`）**：由设置页「显示与操作 → 应用图标」单行入口进入，包含顶部实时大图预览与「应用此图标 / 恢复默认」防误触确认区、6 大流派筛选胶囊、顶栏关键词搜索与「手气随机」抽选按钮，以及精简单行「每日随机轮换」开关卡片。
   - **动态切换与每日随机轮换（`AppIconManager.kt` & `MainActivity.kt`）**：`MainActivity` 常驻 `enabled="true"`（保障所有桌面小组件点击跳转永不失效），63 套桌面入口分别挂载于对应 `<activity-alias>`（仅原研哉默认 `enabled="true"`）；切换时严格遵循「先 `ENABLE` 目标 alias，再 `DISABLE` 其余 alias + `PackageManager.DONT_KILL_APP`」。开启「每日随机轮换」后，在每天首次打开应用（`LaunchedEffect` + `ON_RESUME`，按本地日期防同日重复触发）时立即切换至与当前不同的随机大师图标，零后台保活、零新增权限。
2. **自定义 Canvas 矢量图标坐标**：
   - 首页转发图标 `ForwardArrowIcon(15.dp)`：`tipX = 0.88w`、`tipY = 0.38h`；曲线主干从 `(0.12w, 0.84h)` 经控制点 `(0.14w, 0.44h)`、`(0.42w, tipY)` 至 `(tipX, tipY)`；箭头 `(0.58w, 0.14h) -> (tipX, tipY) -> (0.58w, 0.62h)`，圆角线宽 `1.9.dp`。
   - 设置页返回图标（`16.dp` 居中于 `36.dp` 圆圈）：以几何中心 `(0.5w, 0.5h)` 对称绘制 `<`：`(0.68w, 0.16h) -> (0.32w, 0.50h) -> (0.68w, 0.84h)`，圆角线宽 `2.3.dp`。

### 3.3 120Hz 高帧率 Liquid Glass 实现原理
为了保证低/中端及高刷屏上 `LazyColumn` 满帧 120Hz 零卡顿，**禁止**在滑动列表项中使用耗费 GPU 离屏渲染的 `Modifier.blur` 或动态模糊：
1. **`Modifier.liquidGlass(...)`**：使用 `remember(cornerRadius)` 缓存 `RoundedCornerShape`，使用 `remember(isDark, tintColor, surfaceAlphaMultiplier)` 缓存垂直渐变填色 `Brush`（可选从顶部注入 `0.12f/0.18f` 透明度主色调）与 `0.85.dp` 垂直渐变折射边框（顶部高光白、底部柔和暗边框）。
2. **`Modifier.liquidGlassInnerCard(...)`**：采用水平渐变填色 + `0.75.dp` 微弱边框，适配子卡片与待取包裹条。
3. **`LiquidGlassBackdrop`**：使用 `Modifier.drawWithCache` 缓存 4 个静态大半径 `RadialGradient` 光晕画刷，绘制在 `#EEF2F9`（浅） / `#0B0D13`（深）底色之上，零重绘帧率损耗。

### 3.4 排版与防孤儿行规范（`Type.kt`）
- 取件码数字样式 `PickupCodeMonospaceStyle`：`FontFamily.Default`（系统字体）+ `FontWeight.ExtraBold` + `21.sp` + `letterSpacing = 0.6.sp` + `fontFeatureSettings = "tnum"`。卡片展示时依据码长自动调节字号：`>= 14` 字符用 `18.sp`，`>= 11` 用 `20.sp`，其余用 `22.sp`。
- 全应用所有按钮文字、状态徽章、Tab 标签统一添加 `softWrap = false, maxLines = 1`；长标题、备注、副标题统一 `maxLines = 1, overflow = TextOverflow.Ellipsis`（允许 2 行的引导说明除外），彻底避免出现单字或单标点换行产生的“孤儿行”。

---

## 4. 首页完整界面、交互与动画规范

主页由 `LiquidGlassBackdrop` 包裹，含顶部栏 `HomeTopHeader`、可选身份码入口区、按快递房分组的待取件列表（只展示 `!isPickedUp` 的待取件）与底部悬浮操作栏 `HomeBottomFloatingBar`。

### 4.1 顶部栏 `HomeTopHeader`（三态设计与无 Bug 动画细节）
顶部主行固定高度 `40.dp`，内部所有胶囊按钮高度均为 `36.dp`，包含三种状态 `HomeHeaderMode`：

| 状态 | 触发条件 | 左上角控件 | 右上角控件 | 下方第二行副标题 |
| :--- | :--- | :--- | :--- | :--- |
| **`NORMAL`** | `!isShareSelectionMode && pickupSelectedCount == 0` | 大标题 `取件码`（`28.sp` Bold）+ 未授短信权限时黄色圆点胶囊 `授权短信` | `[转发矢量图标 + 分享取件码]` 胶囊 + `36.dp` 圆形 `⚙` 设置图标按钮（**不显示「设置」二字**） | 待取 > 0：`当前 N 件待取 · 分布在 M 个快递房`（全为未分类则写 `待分类快递房`）；待取 = 0：`每次打开自动扫描最近 7 天取件短信` |
| **`PICKUP_SELECT`**（普通勾选状态） | `!isShareSelectionMode && pickupSelectedCount > 0` | 变为 **`全选`** 胶囊（含 `DoneAll` 图标；全选后变为主题蓝实底白字，未全选为浅蓝底蓝字；点击一键全选或清空待取勾选） | `[分享取件码]` 胶囊（**点击直接打开图片分享弹窗**，沿用当前已勾选条目）+ 最右侧设置齿轮变为 **`取消`** 胶囊（点击清空勾选退出普通勾选态） | `已选 X / Y 件 · 可底部操作或直接分享` |
| **`SHARE_SELECT`**（专门分享选码模式） | 空勾选态下点击 `分享取件码` 进入 | **`全选`** 胶囊（点击一键全选或清空 `shareSelectedIds`） | `[分享取件码]` 平滑水平收起隐藏，最右侧仅保留 **`取消`** 胶囊（点击退出分享选择模式） | `已选 X / Y 件 · 点击卡片或「全选」` |

**右上角「取消」按钮防抖动动画核心要点（v2.3.2 修复点）**：
- 右侧容器使用普通 `Row(verticalAlignment = Alignment.CenterVertically)`，**禁止**在外层 `Row` 叠加 `Modifier.animateContentSize` 或 `Arrangement.spacedBy(8.dp)`，防止同时触发多重宽/间距竞争动画导致「取消」按钮跳动。
- `[分享取件码] + Spacer(8.dp)` 整体包裹在 `AnimatedVisibility(visible = headerMode != SHARE_SELECT)` 中：入场 `fadeIn(180ms) + expandHorizontally(expandFrom = Alignment.End, 200ms, FastOutSlowInEasing)`；退场 **`fadeOut(100ms)` 先于 `shrinkHorizontally(shrinkTowards = Alignment.End, 200ms, FastOutSlowInEasing)`** 完成，避免文字被水平裁剪。
- 最右侧的 `⚙ / 取消` 使用独立的 `AnimatedContent(targetState = headerMode == NORMAL, contentAlignment = Alignment.CenterEnd)`，配合 `SizeTransform(clip = false, 200ms)` 与 `fadeIn(180ms, delay=20ms) + scaleIn(0.88f)` / `fadeOut(110ms) + scaleOut(0.88f)`，保证右边缘全程牢牢锚定在屏幕右上角原地切换。
- 点击顶栏任何操作按钮或切换模式时，自动将首页当前左滑展开卡片状态 `activeSwipedItemId` 置为 `null`。
- `BackHandler` 优先级：处于设置页时按返回退出设置页；处于 `SHARE_SELECT` 时按返回退出分享模式；处于 `PICKUP_SELECT` 时按返回清空当前普通勾选。

### 4.2 身份码 / 取件码快捷入口（`IdentityCodeBannersSection`）
设置页中有 7 个独立开关，默认按 **菜鸟APP → 菜鸟身份码 → 淘宝身份码 → 拼多多取件码 → 京东身份码 → 京东订单 → 抖音订单** 顺序排列（支持长按拖动自定义排序，全端实时同步）；默认开启菜鸟APP、淘宝身份码、拼多多取件码、京东身份码与抖音订单，菜鸟身份码与京东订单默认关闭。菜鸟与京东入口共用原版应用图标并通过右下角极简角标区分，同时支持在「显示与操作」中开启「共用原图标」隐藏角标。
1. **开启 0 个**：隐藏入口区块。
2. **开启 1 个（完整单栏 Banner）**：
   - `liquidGlass(OuterCard, tintColor = brandPrimary)`，水平内边距 `18.dp`、垂直 `14.dp`，按压缩放 `0.97f`。
   - 左侧 `AppBrandIcon(46.dp)` + 标题 + 浅底标签 + 副标题 + 右侧品牌渐变 `打开 >` 按钮。
3. **开启 2～7 个（无框对称图标模式 `CompactIdentityCodeBar`）**：
   - 整个外框 `liquidGlass(OuterCard)`，左上角统一显示小标题 **`身份码/取件码`**（`titleMedium`）。
   - 下方直接以 `Arrangement.SpaceEvenly` 等距对称排布无外框的原生 Apple 连续圆角 `AppBrandIcon`（随数量自动收敛图标尺寸保证 360dp 屏幕宽敞留白），按压缩放 `0.91f`。
4. **Exact 启动 / DeepLink 跳转与容错逻辑**：
   - 全部 DeepLink 跳转（应用内与桌面小组件共用 `TaobaoDeepLinkLauncher.buildDeepLinkIntent`）统一附加 `Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP`，确保客户端已在后台运行时仍能正常触发路由页直达对应界面。
   - 菜鸟APP：通过 `PackageManager.getLaunchIntentForPackage("com.cainiao.wireless")` 唤起菜鸟客户端。
   - 菜鸟身份码：优先 `tbopen://m.taobao.com/tbopen/index.html?h5Url=https://market.m.taobao.com/app/cn-yz/multi-activity/authCode.html`，指定包名 `com.taobao.taobao`。
   - 淘宝身份码：优先 `taobao://m.taobao.com/tbopen/index.html?h5Url=https://pages-fast.m.taobao.com/wow/z/uniapp/1011717/last-mile-fe/end-collect-platform/identity-code`，指定包名 `com.taobao.taobao`。
   - 拼多多取件码：`pinduoduo://com.xunmeng.pinduoduo/mdkd/package`，指定包名 `com.xunmeng.pinduoduo`（异常回退无包名调起）。
   - 京东身份码：`openapp.jdmobile://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22m%22%2C%22url%22%3A%22https%3A%2F%2Fconvenient-h5.jd.com%2FidentityCode%3Fchannel%3Dxueshengjirukou%22%7D`，指定包名 `com.jingdong.app.mall`（异常回退无包名调起）。
   - 京东订单：`openapp.jdmobile://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22orderlist%22%7D`，指定包名 `com.jingdong.app.mall`（异常回退无包名调起）。
   - 抖音订单：`snssdk1128://ecom_order_list`，指定包名 `com.ss.android.ugc.aweme`（异常回退无包名调起）。

### 4.3 快递房分组卡片与快捷 `+` 添加（`StationGroupCard`）
- **列表分组排序**：所有 `stationNumber == 0` 的待分类记录作为第一组；其余快递房严格遵循用户在设置页调整后的 `stationRules` 顺序排列。空列表时展示 `EmptyPickupStateCard`（有短信权限提示点击 `+` 添加，无权限引导授权短信）。
- **分组头部布局**：
  - 左侧：纵置快递房色标胶囊 + 快递房名称（待分类组标题保持简洁，不放整组移动提示）。
  - 右侧：`Arrangement.spacedBy(6.dp)` 横排 **`[N 件]`** 胶囊、可选「一键已取」与 **`28.dp` 圆形 `+` 按钮**（及可选展开/收起三角按钮）。
  - **快捷直达添加交互**：点击任意快递房卡片右上角的 `+` 按钮，立即打开「添加取件码」弹窗并传入该卡片对应的 `stationNumber` 作为 `initialStationNumber`：
    - 弹窗标题旁展示当前目标快递房彩色小徽章；
    - 「手动输入取件码」页签水平条用 `LazyRow` 自动滚动定位并高亮选中该快递房；
    - 切换至「粘贴短信解析」页签粘贴短信并入库时，通过 `preferredStationNumber` 强制将该次解析出的记录直接归入当前快递房。

### 4.4 取件码卡片与多选/长按交互（`PickupItemCard`）
- **组内排序**：使用 `PickupItemEntity.NaturalCodeComparator` 将取件码内全部连续数字提取为 `Long` 逐段比对（例如 `1-4-10` < `2-1-5` < `30-3-2` < `100-1-1`），确保货架顺序符合线下实际取货路线。
- **卡片内部元素（从左到右，无「已到 N 天」角标）**：
  1. 左侧 `28.dp` 圆形勾选框（普通选中平滑过渡绿色 + `checkScale = 1.08f` 弹簧缩放与对勾弹性显隐；分享模式填充主题蓝；点击即切换选中状态）。
  2. 中部纵向 `Column`：上方为等宽特粗单行 `item.code`；下方为可点击商品备注栏（未备注单行显示「添加商品备注 + 编辑图标」，已备注自然换行全量显示完整商品名，行高 `18.sp`，不截断省略）；当该条目属于 `stationNumber == 0`（待分类快递房）且处于非分享态时，备注下方额外显示可点击胶囊 **`点击移动到指定快递房 ›`**，点击弹出 `MoveUnclassifiedStationDialog` 单独将该条取件码移入目标快递房并加 `[MANUAL_STATION]` 锁定。
  3. 右侧 `36.dp` 圆形 `⋮` 竖点按钮（点击弹出 `RawMessageDetailDialog` 查看完整短信与修改归属快递房，手动指定的快递房通过 `[MANUAL_STATION]` 标记锁定，后续修改规则或重扫短信绝不误覆盖）。
  - 长按卡片（`onLongClick`）弹出 `LongPressQuickActionDialog` 快捷选择「复制」「编辑」或「删除」（点「编辑」直接打开详情编辑弹窗）；在分享模式下点击卡片任意非菜单区域即可直接切换勾选状态。

### 4.5 底部悬浮交互栏（`HomeBottomFloatingBar`）
悬浮于主页底端（距底导航栏 `16.dp`），左右内边距 `20.dp`，圆形按钮统一 `60.dp`，带 `12.dp` 同色投影与 `1.dp` 半透明白边：
- **默认 / 无勾选且无撤销**：仅右下角展示主题蓝 `+` 圆形按钮。
- **普通勾选状态（`!isShareSelectionMode && selectedCount > 0`）**：严格呈现**左右对称三按钮布局**：
  - 左：红色垃圾桶 `60.dp` 圆形按钮（批量删除当前勾选待取记录）。
  - 中：预留 `72.dp` 左右安全边距避免与圆形按钮重叠，显示绿色「确认已取 (N)」胶囊按钮。
  - 右：主题蓝 `+` `60.dp` 圆形按钮（全局快速添加）。
- **3 秒「撤销已取」态**：无论通过勾选点底部「确认已取」、左滑点绿色「已取」还是长按弹窗点「已取」，已取包裹立即从待取列表移除，同时底部中央同位切换为橙色「撤销已取」胶囊按钮并启动 **3000ms 计时器**，3 秒内点击即可恢复该批包裹并弹出胶囊提示。
- **分享选择模式（`isShareSelectionMode`）**：隐藏左右圆形按钮；中央未选码时展示液态玻璃提示胶囊 `请勾选要分享的取件码`，已选 ≥ 1 件时展示主题蓝 `分享已选 (N)` 胶囊按钮。

### 4.6 中心弹性弹窗（`HomeDialogs.kt`）
全部弹窗外层统一采用 `SpringGlassDialog`：屏幕正中心 `TransformOrigin.Center` 从 `0.90f -> 1f` 无过冲弹簧放大（`DampingRatioNoBouncy, StiffnessMedium`）+ `140ms` 淡入，支持 `imePadding()`。

1. **`RawMessageDetailDialog`**：顶部显示快递房徽章、创建时间与关闭 `×`；正文提供可编辑取件码输入框、横向滚动的「归属快递房」快速切换胶囊（始终保持圆点占位防宽度跳变）、内联多行自适应「商品备注」输入框（最多 60 字、展示最多 3 行），以及仅在存在真实短信原文时展示的「原始短信全文」文本框（手动录入无原始短信不展示）；底部左侧红色「删除」，右侧「保存」。
2. **`EditProductRemarkDialog`**：多行自适应输入商品备注（限 60 字、最多展示 3 行，屏蔽换行符），输入框非空时底部提供「清空」按钮——**点击「清空」仅清空输入栏并停留在编辑弹窗内**，不直接退回首页；用户手动保存空备注或自定义备注均标记 `isCustomRemark = true`，后续短信或截图重扫绝不误覆写。
3. **`MoveUnclassifiedStationDialog`**：点击待分类取件码项内的「点击移动到指定快递房 ›」弹出，展示当前所有快递房列表，点选后单独将该条（或批量）待分类记录移至目标快递房并校验同码冲突去重。
4. **`AddOrPastePickupDialog`**：固定最小高度，含三个页签 **`手动输入取件码`**、**`粘贴短信解析`** 与 **`截图识别`**，支持从特定快递房 `+` 打开时传入 `initialStationNumber`：
   - 页签 1：输入取件码（限 20 字）、`LazyRow` 选择快递房、选填商品备注；
   - 页签 2：输入/粘贴短信全文；入库时若有 `preferredStationNumber`，直接覆盖归入该快递房；
   - 页签 3（`截图识别`）：进入即后台静默预热 RapidOCR 引擎，点击「选择截图」调用系统零权限 `PickVisualMedia`（同时支持外部相册/社交软件 `ACTION_SEND` `image/*` 直达识图），识别完成直接解析入库不污染粘贴短信输入框；若开启「识别后自动删除原图」，入库成功后调用 `MediaStore.createDeleteRequest` 征求系统删除确认。
4. **`LongPressQuickActionDialog`**：居中大字展示取件码与备注（如有），下方并排等宽「复制」「编辑」「删除」按钮。
5. **`SmsOnboardingPermissionDialog`**：首次打开分步权限引导弹窗。Android 15/16 侧载触发受限设置时，先根据当前系统 ROM（OriginOS / HyperOS / ColorOS / MagicOS / HarmonyOS / One UI / Flyme / Android）展示清晰操作步骤并一键跳转系统应用信息页；返回检测到解除后通过 `AnimatedContent` 丝滑过渡到第 2 步小白友好短信读取权限说明并触发授权；若已授予短信权限则永不再弹出。
6. **`SharePickupMethodDialog`**：
   - **仅保留「以图片分享」卡片**，标题为 `以图片分享`（加载时显示 `正在准备清单图片...`）。
   - 仅当已勾选包裹中至少有一件含商品备注时，卡片下方显示可勾选开关「**不分享商品备注**」（默认勾选隐藏备注）；若所选包裹均无备注则自动隐藏该选项。
   - 点击「以图片分享」后在 `Dispatchers.IO` 调用 `PickupShareHelper.launchImageShare` 绘制 `1080px` 宽高清浅/深色自适应分组长图（严格匹配当前系统主题与主界面配色），清理旧缓存并存入 `cacheDir/shared_images/`，通过 `FileProvider` 调起系统分享弹窗。分享成功后自动退出分享模式或清空普通勾选态。

---

## 5. 设置页与功能细节（`SettingsScreen.kt`）

主页与设置页通过底栏或顶栏点击平滑淡入淡出切换（不启用手势横向滑动切换页面，避免与列表及开关手势冲突）。

1. **顶部栏与未授权提示**：顶部展示「设置」标题；仅当短信读取权限或通知读取权限未开启时置顶显示引导卡片，对应权限开启后立即自动隐藏（无需在设置页手动开关）。
2. **取件码排序方式**：Segmented 分段控件支持按「名称」（自然货架号升序）或「到站时间」排序。
3. **显示与操作**：Apple Inset Grouped 卡片内含「快递房收起功能」「快递房一键已取」「桌面组件显示商品备注」「共用原图标」「识别后自动删除原图」5 项开关，以及单行入口「**应用图标**」（显示当前图标与是否开启每日随机轮换，点击跳转 `AppIconPickerScreen` 63 款大师图标独立画廊）。
4. **身份码/取件码**：按可拖拽排序列表独立控制 7 路平台入口的显隐与全端顺序，与桌面小组件实时联动（按住开关区域不触发拖拽）。
5. **首页布局顺序 & 识别规则**：支持调整首页区块顺序；识别规则支持默认 1～8 号、模拟测试、屏蔽误识别内容（手动排除含“-”的驿站门牌或固定编号，并自动清理当前误识别待取件）、长按拖拽排序、自定义关键词与剪贴板口令导入导出。
6. **历史包裹 / 检查更新 / 关于与支持**：永久本地历史包裹搜索与一键恢复；提供 GitHub Release 与蓝奏云（自动复制提取码 `43tf`）双更新入口及支付宝支持海报保存。

---

## 6. 智能短信解析、数据持久化与去重引擎

### 6.1 数据模型与默认 1～8 号识别规则（`PickupItemEntity.kt` & `SettingsDataStore.kt`）
- **Room 数据库（`pickup_code_local.db`, `version = 1`）**：表名 `pickup_items`，建索引 `(code, station_number, created_at)` 与 `(is_picked_up, created_at)`，字段包括 `id`、`code`、`station_number`（`0` 为待分类，`1..100` 为站点编号）、`station_raw_name`、`express_company`（始终为空 `""`）、`product_name`、`is_custom_remark`、`raw_message`、`source`（`"SMS"` | `"NOTIFICATION"` | `"MANUAL"`）、`sender_or_package`、`is_picked_up`、`picked_up_at`、`created_at`、`updated_at`。
- **DataStore 偏好键（`pickup_settings`）**：
  - `station_count_prompted`（默认 `false`）
  - `show_taobao_identity_banner`（默认 `true`）
  - `show_cainiao_identity_banner`（默认 `false`）
  - `show_pinduoduo_identity_banner`（默认 `false`）
  - `station_rules_json_v4`（JSON 数组，每项字段：`stationNumber`、`displayName`、`badgeNumber`（可为 `null`）、`keywords` 数组）
- **`defaultStationRules()`**：默认生成编号 **`1..8`** 共 8 个快递房，名称固定为 **`1号快递房` ~ `8号快递房`**，`badgeNumber = 1..8`，并自动预置匹配关键词（以 `num` 为例）：
  `["${num}号快递房", "${num}号房", "${num}号驿站", "${num}号快递站", "${num}号菜鸟"]` + 中文数字（一～十）`["${cn}号快递房", "${cn}号房", "${cn}号驿站"]`。

### 6.2 短信解析流程（`PickupMessageParser.kt`）
1. **前置过滤（`passesPreFilter`）**：
   - 长度 `< 6` 直接丢弃。
   - 命中验证码黑名单（`验证码`、`动态码`、`校验码`、`请勿泄露`、`登录密码`、`修改密码`、`安全码`、`身份验证`）或已完成/营销黑名单（`已签收`、`已出库`、`已代收完成`、`已取件`、`已被取走`、`超时收费`、`退换货`、`优惠券`、`直播间`、`直播中`）直接丢弃。
   - 必须包含取件强特征词之一（`取件码`、`提货码`、`取货码`、`取件编号`、`包裹码`、`开箱码`、`凭`、`快递`、`驿站`、`号房`、`菜鸟`、`丰巢`、`兔喜`、`妈妈驿站`、`近邻宝`、`熊猫快收`、`速递易`、`快递柜`、`到站`、`待取`、`代收点`）。
2. **干扰数字掩码**：提取编码前先依次用空格替换时间段、日期、隐私小号分机号（`1[3-9]\d{9}[-转]\d{2,6}`）、带区号/打码手机号（`(?:\+?86[-\s]?)?1[3-9]\d[\*＊]{2,6}\d{2,4}`）、普通手机号/座机/带前缀 `95xxx` 客服热线、手机尾号、带横杠地址门牌号及数量词。
3. **三策略全局取码（`extractPickupCodes`）**：
   - **策略 A**：`CONTEXTUAL_BLOCK_REGEX` 匹配 `取件码/提货码/取货码/包裹码/开箱码/凭码/凭` 后的连续编码片段（支持换行后紧接取件码及多码拆分）。
   - **策略 B**：仅当策略 A 未命中时，`HYPHENATED_CODE_REGEX` 全局扫描标准货架横杠格式。
   - **策略 C（亮灯取货服务站兜底）**：仅当策略 A/B 均未命中时，识别到店输入码或亮灯取货服务站尾号，绝不干扰已有传统取件码短信中的手机尾号。
   - 统一经 `isValidPickupCodeToken` 校验（总长 `4~18`、至少含 2 个数字、剔除手机号与日期串），转大写按原序去重。
4. **版面强锚点离线截图解析（`parseScreenshot`）**：
   - 整行排除打码/隐私手机号行，按取件码去重单图重复码（优先保留带驿站与备注的结果），自动截断历史已取/未到站分区与卡片底界按钮；
   - 单包裹详情页优先运行 **5 锚点商品卡片加权引擎**（`查看商品/商品详情` 上方行、店铺名下方 1~3 行、行内价格剥离、数量 `×N` 上方行、售后保障标签底界截断），支持连续拼接最多 3 行完整商品标题（上限 48 字）并自动剔除缩略图包装误识杂字；
   - 多包裹列表页采用紧邻取件码行窗口提取，支持单字汉字备注（过滤常见 UI 单字噪声）与电商平台水印前缀剥离。
5. **站房匹配与商品备注提取（`matchStation` / `extractProductName`）**：
   - 优先遍历用户配置的关键词列表（按**关键词字符长度降序**最长匹配），未命中则走内置号房兜底正则且仅匹配当前规则中已启用的编号；短信商品备注仅提取明确标注的商品描述，绝不提取快递品牌或站点名。

### 6.3 仓储去重、永久历史包裹与并发安全（`PickupRepository.kt`）
- **历史扫描与永久归档**：每次冷/热启动主页 `ON_RESUME` 时，若有短信权限即查询 `Telephony.Sms.Inbox.CONTENT_URI` 最近 7 天短信（`DEFAULT_SMS_SCAN_DAYS = 7`），同时清理早期遗留示例数据（`deleteLegacyDemoItems`）；所有确认已取的包裹永久保存在本地历史包裹中供随时查阅或恢复。
- **并发与幂等去重**：`ingestRawMessage` 全程包裹在 `Mutex`（`ingestMutex.withLock`）中执行，以 `code` 不区分大小写查询近 7 天（加 24 小时边界缓冲）已有记录：
  - 若已有同号房记录、或任一方为待分类 `0` 号：
    - 若已有记录 **已被标记为已取（`isPickedUp == true`）**，则**直接跳过绝不重新恢复为待取**（避免确认已取的快递再次因扫描 7 天短信复活）。
    - 若未取，则合并补全更确定的站房号（若用户曾手动指定过快递房 `[MANUAL_STATION]` 则严格保留用户选择）、商品备注与更完整原文；当来源为 `screenshot_ocr` 且原有记录备注为自动识别（`isCustomRemark == false`）时，允许新截图的更准确商品备注自动覆写更新旧备注，若用户曾手动编辑过备注（`isCustomRemark == true`）则严格保护绝不覆盖。
  - 提供 `moveItemsToStation(itemIds, targetStationNumber)` 支持待分类取件码逐条或批量移动至指定快递房（内置同站同码冲突检测并写入 `[MANUAL_STATION]`）。
  - 若外部传入 `preferredStationNumber != null`（例如用户从首页某个快递房卡片右上角 `+` 粘贴短信），则直接将本次全部解析结果的站房覆写为 `preferredStationNumber`。

---

## 7. 首次启动权限流水线与桌面小组件

### 7.1 受限设置与短信权限引导流水线（`MainActivity.kt` & `RestrictedSettingsHelper.kt`）
1. 等待 `SettingsDataStore` 加载完成（`isSettingsLoaded == true`）后仅触发一次：
2. 若已拥有 `READ_SMS` 权限：绝不弹出权限引导弹窗；仅在 `!settings.stationCountPrompted` 时弹出 `StationCountSetupDialog`。
3. 若尚未拥有 `READ_SMS` 权限：通过 `RestrictedSettingsHelper.checkRestrictedSettingsState(context)`（查询 `AppOpsManager` 的 `android:access_restricted_settings` 并结合 Android 15+ 安装来源判断）判定当前是否受系统受限设置保护：
   - **受限状态**：展示 `SmsOnboardingPermissionDialog` 第 1 步「先解除设置限制」，根据当前系统 ROM 给出具体操作路径，点击「前往应用信息」跳转 `Settings.ACTION_APPLICATION_DETAILS_SETTINGS`；
   - **返回检测（`ON_RESUME`）**：若用户已在应用信息页直接授予短信权限，则立即关闭弹窗并扫描短信；若检测到受限设置已解除（`MODE_ALLOWED`），则原弹窗内通过水平平滑过渡动画衔接第 2 步「授权短信读取权限」；若暂未检测到解除，则展开友好提示并提供「直接授权」与「再次前往」避免死路；
   - **非受限状态（Android 10~14 或已解除）**：直接展示单步小白友好的「授权短信读取权限」引导弹窗。
4. 完成授权或点击「暂不设置」后，若 `!settings.stationCountPrompted`，自动衔接展示 `StationCountSetupDialog`。

### 7.2 7 款固定尺寸桌面小组件（`PickupWidget*Provider` & `PickupWidgetService`）
为彻底免疫国产安卓桌面因缩放引发的拉伸变形与尺寸错报，全部 **7 款小组件** 均严格锁定 `resizeMode="none"`，采用 XML `<shape>` 圆角液态玻璃渐变外框（支持浅/深色 `values` / `values-night` 资源）与 Android 12+ `RemoteCollectionItems` 原子刷新，并配备 1:1 扁平无 `<include>` 系统选择器预览图：

1. **4×4 全能双列（`PickupWidgetProvider` / `pickup_widget_info.xml`）**：`296×296dp`；顶栏含计数标题与 7 路自适应平台大图标（`192px` Apple 连续圆角 Bitmap 缓存，优先 `PendingIntent.getActivity` 直达），下方为左右等宽双列独立取件码卡片（`widget_pickup_item_two_col.xml`）配「已取」一键核销按钮。
2. **4×3 纯净双列（`PickupWidget4x3Provider` / `pickup_widget_4x3_info.xml`）** & **4×2 纯净双列（`PickupWidgetCompactProvider` / `pickup_widget_compact_info.xml`）**：隐藏快捷图标，仅保留简洁标题栏与全宽左右双列独立取件码卡片。
3. **3×3 纯净单列（`PickupWidget3x3Provider` / `pickup_widget_3x3_info.xml`）** & **3×2 纯净单列（`PickupWidget3x2Provider` / `pickup_widget_3x2_info.xml`）**：专为 3 格宽度桌面设计，采用同快递房无缝合并单列卡片与「已取」胶囊按钮。
4. **4×1 快捷栏（`PickupWidgetShortcutProvider` / `pickup_widget_shortcut_info.xml`）** & **3×1 快捷栏（`PickupWidgetShortcut3x1Provider` / `pickup_widget_shortcut_3x1_info.xml`）**：仅保留平台直达大图标，按启用数量使用固定防裁切大图标阶梯（4×1：`54/52/46/40dp`；3×1：`52/46/38/32/27dp`）。
5. **双向实时联动**：点击小组件空白/标题区打开 `MainActivity`（独立常驻，不受动态图标切换影响）；点击任意卡片「已取」在 `goAsync()` 后台核销并原子刷新全部 7 款小组件。
