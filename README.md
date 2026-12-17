# 取件码 · 本地接口版（CLI / MCP）

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.svg" />
    <source media="(prefers-color-scheme: light)" srcset="docs/logo-light.svg" />
    <img src="docs/logo-light.svg" alt="PickupCode" width="132" />
  </picture>
</p>

<p align="center">
  <b>原「取件码」完整界面与功能 · 新增仅限本机的 CLI / MCP 接口 · 本地优先 · MIT 开源</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-10%2B-3DDC84?style=flat-square" alt="Android 10+" />
  <img src="https://img.shields.io/badge/Local%20API-127.0.0.1%3A18765-0A84FF?style=flat-square" alt="Local API 127.0.0.1:18765" />
  <img src="https://img.shields.io/badge/MCP-stdio%20%2F%20JSON--RPC-FF6A00?style=flat-square" alt="MCP stdio / JSON-RPC" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-64748B?style=flat-square" alt="MIT License" /></a>
</p>

本仓库：https://github.com/2407922638/pickupcode-local-api

> 本项目基于 [MashiroJKB/pickupcode](https://github.com/MashiroJKB/pickupcode) v3.7.0（MIT）保留其全部界面与功能，并移植、适配 [Halo0sama/ExpressAssistant](https://github.com/Halo0sama/ExpressAssistant)（MIT）的本地接口（CLI / MCP）设计，数据模型改为围绕「取件码」工作。来源与许可证全文见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

<p align="center">
  <a href="#新增本地接口cli--mcp">本地接口</a> · <a href="#核心功能">原项目功能</a> · <a href="docs/LOCAL_API.md">接口文档</a> · <a href="#安装说明">安装说明</a>
</p>

<p align="center">
  <img src="docs/screenshots/cover.png" alt="取件码界面预览" width="100%" />
</p>

平时买快递，取件码散落在短信、App 通知和各家物流页里，走到货架前打开官方客户端还得先看开屏广告。「取件码」只专注做好“管取件码”这一件事：支持自定义快递房规则（校园、小区、写字楼通用），本地整合短信、通知与离线截图取件码，桌面小组件一眼看码核销，不接入任何广告或统计 SDK。

## 新增：本地接口（CLI / MCP）

在保留第一项目全部功能的基础上，设置页新增「**本地接口（CLI / MCP）**」分组，默认关闭，可在手机上手动开启：

- **仅本机可访问**：服务只绑定 `127.0.0.1:18765`，通过 `adb forward tcp:18765 tcp:18765` 暴露给电脑上的 CLI / AI 客户端；不监听局域网或公网。使用独立端口以避开 ExpressAssistant 默认占用的 `8765`。
- **HTTP JSON API**：读取取件码列表与详情、扫描短信同步、解析短信文本、手动新增、改备注、移动快递房、标记已取/恢复、删除记录、清空历史。
- **CLI**：`tools/pickup-cli.py` 提供 `health`、`list`、`detail`、`sync`、`add`、`picked`、`remark`、`move`、`update`、`delete`、`ingest`、`export`、`mcp`、`mcp-tools`、`mcp-server`。
- **MCP 兼容**：`POST /mcp` 支持 JSON-RPC 2.0 的 `initialize`、`ping`、`tools/list`、`tools/call` 与通知；`pickup-cli.py mcp-server` 将 MCP stdio 消息转发到手机上的 App。内置 `summarize`、`list_pickups`、`get_pickup`、`sync`、`ingest_message`、`add_pickup`、`update_pickup`、`set_picked`、`delete_pickup`、`clear_history` 共 10 个工具。
- **启动方式**：手机保持连接并打开 App → 设置 → 本地接口 → 开启 → 电脑执行 `python tools/pickup-cli.py health`。

```powershell
adb forward tcp:18765 tcp:18765
python tools/pickup-cli.py health
python tools/pickup-cli.py list
python tools/pickup-cli.py add 1-2-3045 --station 1 --remark 洗衣液
python tools/pickup-cli.py picked 12 on
python tools/pickup-cli.py mcp summarize
```

完整接口、MCP 客户端配置示例与安全说明见 **[docs/LOCAL_API.md](docs/LOCAL_API.md)**。

<p align="center">
  <img src="docs/screenshots/local-api-help.png" alt="设置页本地接口（CLI / MCP）真机界面" width="46%" />
</p>

## 为什么选择「取件码」？

| 维度 | 取件码 · 本地接口版 | 官方快递客户端 |
| :--- | :--- | :--- |
| **联网与隐私** | 数据只存手机；不发起外网请求；本地接口默认关闭，开启后仅监听 `127.0.0.1` | 需登录账号、云端同步、收集设备信息 |
| **开屏广告与推送** | 零广告、零开屏、零推送打扰 | 开屏广告、营销弹窗与种草信息流 |
| **多源取件码聚合** | 短信 + 白名单通知 + 离线 RapidOCR 截图三路合一 | 仅限自家平台包裹，跨平台割裂 |
| **桌面小组件体验** | 7 款固定尺寸（双列/单列/快捷栏），免疫国产 ROM 变形 | 样式固定，多以推广入口为主 |
| **自动化与 AI 接入** | 原项目功能之外新增本地 CLI / MCP 接口 | 不提供本机自动化接口 |

## 隐私与权限说明

- **本地优先**：所有取件码、备注和历史记录仅保存在手机本地 Room 数据库，不接入广告或统计 SDK，不上传云端。可选的白名单通知读取与内嵌 RapidOCR（PP-OCRv4）离线截图识别均 100% 在本机运行。
- **关于 `INTERNET` 权限**：Android 要求监听本地端口也声明 `INTERNET` 权限。本版本仅为默认关闭的 `127.0.0.1:18765` 本地接口申请该权限；应用代码不发起任何外网请求，不包含云端同步、埋点或远程配置。
- **本地接口安全边界**：默认关闭；手动开启后仅绑定回环地址，不监听局域网；拒绝带浏览器 `Origin` 请求头的跨站请求与非回环 `Host`；请求体上限 1 MiB；接口没有云端账号体系，能访问手机 ADB 端口转发的本机程序即可调用，请仅在受信任的电脑上使用。
- **当前版本**：`v3.8.0`（versionCode 109），基于上游 `v3.7.0`，包含 Android 16 灵动岛/实况通知、锁屏常驻、RapidOCR 截图识别与 63 款矢量图标等全部原有功能，并适配 Android 16 KB 内存页。

## 核心功能

### 1. 三路自动解析（短信 + 通知合并 + 离线截图识码）与快递房分组
- **短信自动扫描**：自动扫描最近 7 天快递短信，过滤验证码、营销信息与带 `-` 的驿站门牌号，支持拆分一信多码、兼容拼多多亮灯取货服务站短信并按快递房自动归类。
- **可选通知读取与合并**：首次打开与应用短信授权在同一引导弹窗内按需开启，仅按内置白名单纯本地读取主流快递/电商 App 通知，直接复用现有规则并与短信取件码自动合并去重；授权后设置页自动隐藏，零额外打扰。
- **离线截图识别（RapidOCR PP-OCRv4）**：支持在「+ 添加取件码 → 截图识别」中零相册权限选择截图，或截完图直接「分享 → 取件码」本地识码：
  - 采用版面强锚点引擎，自动屏蔽隐私小号分机与带区号打码手机号，消除重复取件码与误识假码；
  - 支持单字备注、电商平台前缀剥离及单包裹多行完整商品标题拼接，二次截图识别自动覆写更新旧的自动备注（手动编辑过的备注严格保护不覆盖）；
  - 支持在设置页开启「**识别后自动删除原图**」。
- **完整备注展示与高效管理**：首页取件码卡片、编辑弹窗与历史包裹均自然换行完整展示商品备注；「待分类快递房」每条取件码下方直接提供可点击的「**点击移动到指定快递房 ›**」入口，支持逐条快速归类；支持按名称或到站时间排序、快递房「**一键已取**」、批量勾选核销与长按快捷操作。

<p align="center">
  <img src="docs/screenshots/home-light-dark.png" alt="首页主界面浅色与深色模式对比" width="92%" />
</p>

### 2. 7 款固定尺寸桌面小组件（双列 / 单列 / 快捷栏全覆盖）
- 全面取消容易触发国产系统拉伸变形的缩放模式，提供 **7 款固定尺寸小组件** 并配备 1:1 真实系统选择器预览：
  - **宽度 4 双列卡片**：**4×4 全能双列**（顶栏快捷入口 + 左右等宽双列独立卡片）、**4×3 纯净双列**、**4×2 纯净双列**；
  - **宽度 3 单列卡片**：**3×3 纯净单列**、**3×2 纯净单列**（同快递房无缝合并）；
  - **固定大图标快捷栏**：**4×1 快捷栏**、**3×1 快捷栏**（仅保留平台直达大图标）。
- 在桌面直接点击「**已取**」即可核销并实时双向同步；深浅色自动跟随系统，且支持在设置里一键关闭桌面小组件的商品备注保护隐私。

<p align="center">
  <img src="docs/screenshots/widgets-4x4-4x2.png" alt="多尺寸桌面小组件预览" width="92%" />
</p>

### 3. 七大平台快捷入口直达
- 首页与桌面小组件内置 **菜鸟APP / 菜鸟身份码 / 淘宝身份码 / 拼多多取件码 / 京东身份码 / 京东订单 / 抖音订单** 7 路直达入口，支持在设置页自由开关与长按拖动排序，全端顺序实时同步。
- 菜鸟与京东入口默认采用极简角标区分，同时支持在设置页开启「**共用原图标**」一键隐藏角标。

<p align="center">
  <img src="docs/screenshots/shortcuts.png" alt="平台快捷入口与自定义排序" width="92%" />
</p>

### 4. 63 款艺术大师纯矢量应用图标与每日随机轮换
- 全系 **63 款** 原生 Android 纯 XML `VectorDrawable` 桌面图标（默认「原研哉 · 原生牛皮纸箱」），按 **平面与工业、几何与错视、色域与超现实、波普与涂鸦、建筑与空间、东方与经典** 6 大艺术流派收纳于独立分类画廊中，支持流派筛选、关键词搜索、顶部大图预览与「手气随机」抽选。
- 支持开启「**每日随机轮换**」开关，每天首次打开应用时自动更换一位新大师图标（零后台常驻、不连续重复）。

<p align="center">
  <img src="docs/screenshots/app-icons.png" alt="63 款艺术大师纯矢量应用图标全览" width="100%" />
</p>

### 5. Android 16 灵动岛 / 实况通知、锁屏常驻与后台运行控制
- **定时提醒、锁屏常驻与后台静默刷新**：支持上岛的系统自动呈现「**灵动岛**」，未开放上岛的系统自动呈现「**实况通知**」并明确标注当前系统支持状态；默认开启「**每日定时**（默认 `17:30 ～ 22:00`，可自定义起止与跨午夜时段）」与「**锁屏常驻显示**」，也可切换「**有件常驻**」或在设置页一键手动预览/收起。状态栏胶囊显示 `N件待取`，展开卡片极简汇总为「`X个快递房 · Y个待取`」（单快递房或全在同一快递房时仅显示 `Y个待取`），点击直达 App 查看取件码，不放核销按钮防误触；后台收到新短信/通知自动静默刷新，全部取完自动消失。
- **后台防杀配套**：平时不占用后台内存，仅在收到新短信或到点时触发刷新；设置页内置「**在最近任务中隐藏**」（开启前引导先在多任务界面加锁后台）、「**允许后台高耗电**」（忽略电池优化一键直达）以及「**允许自启动**」（国产 ROM 专属跳转）。
- **各系统实况上岛兼容性说明**：

| 系统 / ROM | 实况上岛表现 | 说明 |
| :--- | :--- | :--- |
| **原生 / 类原生 Android 16+**（Pixel、Nothing OS 等） | **原生支持上岛** | 通过 Android 16 标准 `POST_PROMOTED_NOTIFICATIONS` 接口直出状态栏胶囊与锁屏实况卡片 |
| **三星 One UI 8+**（Android 16+） | **支持上岛** | 标准 Live Updates 接入状态栏胶囊与锁屏 Now Bar |
| **OPPO ColorOS 16+ / 一加 OxygenOS 16+ / 真我** | **支持上岛** | 映射至流体云 / 通知岛（需在系统应用通知中允许实况更新） |
| **小米澎湃 OS 3+**（Android 16+） | **国际版支持 / 国行部分受限** | 国际版兼容标准 Live Updates；国行「超级岛」存在厂商场景白名单，未放行机型自动降级为置顶常驻通知 |
| **vivo OriginOS 6 / 7**（国行 Android 16/17） | **降级为置顶常驻通知** | 实机验证国行系统默认屏蔽第三方 `POST_PROMOTED_NOTIFICATIONS`（原子岛仅限 vivo 私有白名单）；定时唤醒与后台自动刷新仍正常可用 |
| **Android 10–15 及其他未开放 ROM** | **降级为置顶常驻通知** | 自动降级为静音置顶常驻通知，下班定时提醒与取完自动收起同样可用 |

### 6. 高度可定制设置与规则口令分享
- 「**显示与操作**」分区支持独立开关「快递房收起功能」「快递房一键已取」「桌面组件显示商品备注」「共用原图标」与「识别后自动删除原图」，并支持自由拖动调整首页三大区块顺序。
- **识别规则**支持自定义关键词、屏蔽误识别内容、规则模拟测试与增删排序；无论小区、校园还是写字楼，配好快递房规则后均可一键导出文本口令分享给家人、朋友或同事直接导入。

<p align="center">
  <img src="docs/screenshots/settings-rules.png" alt="设置页显示与操作及自定义识别规则" width="92%" />
</p>

<details>
<summary>示例规则口令格式（点击展开）</summary>

```text
【取件码识别规则】[{"stationNumber":1,"displayName":"1号快递房","badgeNumber":1,"keywords":["1号快递房","1号房","1号驿站"]}]
```

</details>

### 7. 隐私脱敏代取长图与历史包裹
- 勾选需要代拿的取件码即可一键生成清爽分组长图（自动匹配当前浅色/深色系统风格）发给家人、朋友或同事，默认勾选「**不分享商品备注**」隐藏备注防社死（所选包裹均无备注时自动隐藏该选项）。
- 已取包裹永久保存在本地「**历史包裹**」中，完整展示商品备注，支持按取件码、商品备注或快递房搜索，并可随时一键恢复或清空。

<p align="center">
  <img src="docs/screenshots/share-poster.png" alt="隐私脱敏代取分享长图" width="92%" />
</p>

## 安装说明

- **安装包**：本项目构建产物为 `v3.8.0` 原生 Android APK，包含完整离线 OCR、实况通知、63 款矢量图标及新增本地接口。
- **系统要求**：Android 10（API 29）及以上。
- **Android 15+ 侧载提示**：首次授予短信或通知权限时，需先在系统「应用信息」右上角点击「允许受限制的设置」，App 内置分步引导。
- **本地接口**：首次使用请先在 App 设置页手动开启，默认不会监听端口。

## 免责声明

**本项目遵循 [MIT License](/LICENSE) 开源，仅供学习交流与日常便捷使用。本地接口会读取并修改 App 内的取件码数据，仅绑定 `127.0.0.1` 且默认关闭，请自行决定是否开启并妥善保管设备。**

## 开发

- [产品与技术规范](PRD.md)
- [本地接口文档](docs/LOCAL_API.md)
- [第三方来源与许可证](THIRD_PARTY_NOTICES.md)
- 构建 Release 安装包：`./gradlew assembleRelease`
- 构建 Debug 安装包：`./gradlew :app:assembleDebug`
- 运行单元测试：`./gradlew testDebugUnitTest`
- 运行 CLI / MCP 测试：`python -m unittest discover -s tools -p "test_*.py" -v`
