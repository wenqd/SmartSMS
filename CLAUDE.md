# SmartSMS — Android SMS 关键词监控应用

## 项目概述

**应用:** SmartSMS — Android SMS 关键词监控应用，带强提醒通知  
**目标:** Android 12+ (minSdk 31)，compileSdk / targetSdk 35 (Android 15)  
**技术栈:** Kotlin 2.0.21, Jetpack Compose (Material 3), Room, DataStore, Coroutines/Flow, Navigation Compose, Accompanist Permissions  
**状态:** MVP 功能已完成并验证（纯本地运行，无网络请求）

---

## 架构原则

1. **前台服务优先** — `SmsMonitoringService`（`foregroundServiceType="dataSync"`）承载监控主逻辑，`START_STICKY` 保证被系统回收后自动重启
2. **双通道短信监听** — `SmsReceiver` 广播（priority 999，延迟最低）+ `ContentObserver`（Android 14+ 广播受限时的回退通道）并行监听，8 秒去重窗口 + 时间戳双重去重
3. **悬浮窗优先的强提醒** — FLASH / FLOATING 模式优先走 `FullScreenAlertOverlay` 覆盖层（SYSTEM_ALERT_WINDOW 是 Android 14+ 后台 Activity 启动限制（BAL）的官方永久豁免）；未授权时回退 `FullScreenAlertActivity` + fullScreenIntent
4. **权限先行** — 首页权限向导统一请求 READ_SMS / RECEIVE_SMS / POST_NOTIFICATIONS；悬浮窗与电池优化豁免在设置页单独引导
5. **Room 持久化** — 规则与提醒历史全部本地存储，无外部服务器
6. **检测与提醒解耦** — 服务只负责检测与分发，`AlertTrigger` 按规则配置的 `AlertMode` 分发到不同提醒通道
7. **手动 DI（MVP）** — `SmartSMSApp` 作为容器持有 database / repository / preferences，Hilt 可后续引入

---

## 项目结构

```
SmartSMS/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/smartsms/
│       │   │   ├── SmartSMSApp.kt                    # Application：手动 DI 容器 + 开机自启 + 历史清理
│       │   │   ├── MainActivity.kt                   # 单 Activity 宿主：权限请求 + 启动监控服务
│       │   │   ├── data/
│       │   │   │   ├── database/                     # Room：SmartSMSDatabase + KeywordRuleDao + AlertHistoryDao
│       │   │   │   ├── model/                        # 实体：KeywordRule / AlertHistory / RuleHitCount
│       │   │   │   ├── preferences/AppPreferences.kt # DataStore：默认提醒模式 / 开机自启 / 历史保留期
│       │   │   │   └── repository/SmartSMSRepository.kt
│       │   │   ├── domain/model/AlertMode.kt         # 枚举：FLASH / FLOATING / NOTIFICATION / SILENT
│       │   │   ├── notification/
│       │   │   │   ├── AlertTrigger.kt               # 强提醒分发器（按模式路由）
│       │   │   │   ├── FullScreenAlertOverlay.kt     # 悬浮窗覆盖层（BAL 豁免路径）
│       │   │   │   └── NotificationHelper.kt         # 通知渠道 & 通知构建器
│       │   │   ├── receiver/
│       │   │   │   ├── SmsReceiver.kt                # SMS_RECEIVED 广播（priority 999）
│       │   │   │   └── BootReceiver.kt               # 开机自启
│       │   │   ├── service/SmsMonitoringService.kt   # 前台服务：双通道监听 + 匹配 + 分发 + 入库
│       │   │   ├── ui/
│       │   │   │   ├── components/                   # RuleCard / AlertModeSelector / SmsDetailDialog /
│       │   │   │   │                                 # AppIcons / CommonComponents（含 ConfirmationDialog 等）
│       │   │   │   ├── navigation/NavGraph.kt        # 底部导航：监控台 / 历史 / 设置
│       │   │   │   ├── screens/
│       │   │   │   │   ├── HomeScreen.kt             # 权限向导 or 主框架（含 MainTabs 底部导航）
│       │   │   │   │   ├── DashboardScreen.kt        # 监控台：Hero 状态卡（雷达环）/ 实时命中流 / 规则列表
│       │   │   │   │   ├── RuleEditorSheet.kt        # 规则编辑器（底部弹窗，渐变顶栏 + 卡片表单）
│       │   │   │   │   ├── AlertHistoryScreen.kt     # 提醒历史
│       │   │   │   │   ├── SettingsScreen.kt         # 设置（卡片分组）
│       │   │   │   │   └── FullScreenAlertActivity.kt # 全屏提醒 Activity（回退路径）
│       │   │   │   ├── theme/                        # 电光蓝（ElectricBlue）暗色主题：Color / Theme / Type
│       │   │   │   └── viewmodel/                    # DashboardViewModel / AlertHistoryViewModel / SettingsViewModel
│       │   │   └── util/                             # KeywordMatcher / PermissionHelper / UiFormatters / Constants
│       │   └── res/
│       └── test/java/com/smartsms/util/              # KeywordMatcherTest
├── gradle/libs.versions.toml                         # 版本目录（AGP 8.8.0 / Kotlin 2.0.21 / Compose BOM 2024.12.01）
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

---

## 关键架构决策

| 决策 | 选项 | 选择 | 原因 |
|------|------|------|------|
| SMS 接收机制 | BroadcastReceiver / ContentObserver / 双通道 | 双通道 | 广播延迟最低但 Android 14+ 受限；ContentObserver 回退兜底，8s 窗口去重防重复 |
| 后台强提醒 | 悬浮窗覆盖层 / 全屏 Activity / 仅通知 | 覆盖层优先 | SYSTEM_ALERT_WINDOW 是 BAL 官方永久豁免，后台亮屏也能全屏强提醒 |
| 状态管理 | ViewModel + Flow（Room + DataStore） | A | 标准 Jetpack 模式，无额外依赖 |
| 导航 | Navigation Compose + 底部导航 | A | 完全 Compose 应用的最佳选择 |
| DI | 手动 DI（Application 容器） | 手动 | 轻量，Hilt 可后续添加 |

---

## 提醒模式

| 模式 | 描述 |
|------|------|
| FLASH（闪屏提醒） | 全屏闪烁 + 震动 + 铃声，最强提醒 |
| FLOATING（悬浮窗提醒） | 屏幕顶部弹出全屏提醒，需手动关闭 |
| NOTIFICATION（强化通知） | 高优先级通知 + 持续响铃 + 震动 |
| SILENT（静默记录） | 仅记录到历史，不触发提醒 |

---

## 必需权限

```xml
READ_SMS, RECEIVE_SMS, POST_NOTIFICATIONS, FOREGROUND_SERVICE,
FOREGROUND_SERVICE_DATA_SYNC, RECEIVE_BOOT_COMPLETED,
USE_FULL_SCREEN_INTENT, VIBRATE, WAKE_LOCK, USE_EXACT_ALARM,
SYSTEM_ALERT_WINDOW（悬浮窗，设置页引导）, REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
```

---

## 已解决的关键问题

| 问题 | 方案 |
|------|------|
| Android 14+ 后台强提醒被系统拦截（BAL，result code=102） | 悬浮窗覆盖层方案（BAL 官方豁免），通知栏保留入口 |
| 广播与 ContentObserver 对同一条短信重复触发 | (sender\|body) 哈希 8 秒去重窗口 + 时间戳比对 |
| Android 14+ 对 SMS_RECEIVED 广播的收紧 | ContentObserver 监听 inbox URI 作为回退通道 |
| RuleEditor 保存无反应 | LaunchedEffect 依赖改为 collectAsState()，去掉重复 repository 调用 |

---

## 当前进度

### 已完成（MVP）
- [x] 项目设置 & Gradle 配置（版本目录、KSP、Java 17）
- [x] 数据层 — Room 数据库（规则 / 历史 / 命中统计）+ DataStore + Repository
- [x] 监控链路 — SmsReceiver 广播 + 前台服务 + ContentObserver 双通道 + 去重
- [x] 通知 & 强提醒 — 4 种模式、悬浮窗覆盖层、全屏 Activity、通知渠道
- [x] UI — 首页权限向导、监控台（雷达环 Hero 卡）、规则编辑器（底部弹窗）、提醒历史、设置、全屏提醒
- [x] 权限处理 — 向导流程 + 悬浮窗 / 电池优化引导
- [x] 开机自启（BootReceiver + SmartSMSApp 自动启动服务）
- [x] 单元测试 — KeywordMatcherTest（大小写不敏感匹配）
- [x] 编译验证通过（`./gradlew compileDebugKotlin` BUILD SUCCESS）

### 后续规划（V2 候选）
- [ ] 智能学习 / 基于时间的规则
- [ ] Hilt DI
- [ ] 云同步 / 多设备
- [ ] 自定义提醒铃声与震动模式（SOS 风格）

---

## 构建命令

```bash
./gradlew assembleDebug          # 构建 Debug APK（输出 app/build/outputs/apk/debug/）
./gradlew compileDebugKotlin     # 快速编译验证
./gradlew test                   # 运行单元测试
./gradlew connectedAndroidTest   # 运行仪器测试
```
