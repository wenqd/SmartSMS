# SmartSMS — Android SMS 关键词监控应用

## 项目概述

**应用:** SmartSMS — Android SMS 关键词监控应用，带强提醒通知  
**目标:** Android 12+ (API 31)  
**技术栈:** Kotlin, Jetpack Compose, Room, Coroutines/Flow  
**类型:** 新项目（无现有代码）  
**MVP 范围:** 关键词规则管理 + 强提醒系统

---

## 架构原则

1. **前台服务优先** — 使用 ForegroundServiceType 确保 SMS 监控进程不被 Android 12+ 后台限制杀死
2. **权限先行** — 在功能运行前请求所有必需权限（READ_SMS, POST_NOTIFICATIONS, FOREGROUND_SERVICE）
3. **Room 持久化** — 使用 Room 数据库存储关键词规则和提醒历史，无需外部服务器
4. **Compose Material 3** — 使用 Material 3 和鲜艳配色方案实现"生动、活泼"的 UI
5. **检测与提醒解耦** — SMS BroadcastReceiver 检测关键词，但实际提醒 UI 解耦以支持不同预设模式

---

## 项目结构

```
SmartSMS/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/smartsms/
│       │   ├── SmartSMSApp.kt                    # Application 类
│       │   ├── MainActivity.kt                   # 单 Activity 宿主
│       │   ├── data/
│       │   │   ├── database/
│       │   │   │   ├── SmartSMSDatabase.kt       # Room 数据库定义
│       │   │   │   ├── KeywordRuleDao.kt         # 关键词规则 DAO
│       │   │   │   └── AlertHistoryDao.kt        # 提醒历史 DAO
│       │   │   ├── model/
│       │   │   │   ├── KeywordRule.kt            # 实体：关键词规则
│       │   │   │   └── AlertHistory.kt           # 实体：提醒历史
│       │   │   ├── preferences/
│       │   │   │   └── AppPreferences.kt         # DataStore 存储应用设置
│       │   │   └── repository/
│       │   │       └── SmartSMSRepository.kt     # Repository 模式
│       │   ├── domain/
│       │   │   ├── model/
│       │   │   │   ├── AlertMode.kt              # 枚举：预设提醒模式
│       │   │   │   └── MatchResult.kt            # 数据类：匹配信息
│       │   │   └── usecase/
│       │   │       ├── ManageKeywordRules.kt     # 添加/编辑/删除规则
│       │   │       ├── MonitorSmsUseCase.kt      # SMS 监控逻辑
│       │   │       └── TriggerAlertUseCase.kt    # 提醒触发逻辑
│       │   ├── receiver/
│       │   │   ├── SmsReceiver.kt                # SMS 广播接收器
│       │   │   └── BootReceiver.kt               # 开机自启
│       │   ├── service/
│       │   │   └── SmsMonitoringService.kt       # 前台服务
│       │   ├── notification/
│       │   │   ├── NotificationManager.kt        # 通知渠道 & 构建器
│       │   │   └── AlertTrigger.kt               # 强提醒分发器
│       │   ├── util/
│       │   │   ├── KeywordMatcher.kt             # 模糊匹配逻辑
│       │   │   ├── PermissionHelper.kt           # 权限工具类
│       │   │   └── Constants.kt                  # 全局常量
│       │   └── ui/
│       │       ├── theme/
│       │       │   ├── Color.kt                  # 鲜艳配色方案
│       │       │   ├── Theme.kt                  # Material 3 主题
│       │       │   └── Type.kt                   # 字体排版
│       │       ├── navigation/
│       │       │   └── NavGraph.kt               # Compose 导航图
│       │       ├── components/
│       │       │   ├── KeywordRuleCard.kt        # 规则列表卡片
│       │       │   ├── AlertModeSelector.kt      # 提醒模式选择器
│       │       │   ├── PermissionGate.kt         # 权限请求 UI
│       │       │   └── CommonComponents.kt       # 共享 UI 组件
│       │       ├── screens/
│       │       │   ├── RuleListScreen.kt         # 主规则列表
│       │       │   ├── RuleEditorScreen.kt       # 添加/编辑规则
│       │       │   ├── AlertHistoryScreen.kt     # 提醒历史记录
│       │       │   ├── SettingsScreen.kt         # 应用设置
│       │       │   └── FullScreenAlertActivity.kt # 全屏提醒
│       │       └── viewmodel/
│       │           ├── RuleListViewModel.kt
│       │           ├── RuleEditorViewModel.kt
│       │           ├── AlertHistoryViewModel.kt
│       │           └── SettingsViewModel.kt
│       └── res/
│           ├── drawable/
│           ├── mipmap-*/
│           └── values/
├── gradle/libs.versions.toml
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

---

## 关键架构决策

| 决策 | 选项 | 选择 | 原因 |
|------|------|------|------|
| SMS 接收机制 | BroadcastReceiver + 前台服务 | A | 唯一满足 ≤5 秒延迟要求的方案 |
| 状态管理 | ViewModel + StateFlow + Room | A | 标准 Jetpack 模式，无需额外依赖 |
| 导航 | Navigation Compose | A | 完全 Compose 应用的最佳选择 |
| DI | 手动 DI（MVP） | 手动 | 轻量，Hilt 可后续添加 |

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
USE_FULL_SCREEN_INTENT, VIBRATE, WAKE_LOCK, USE_EXACT_ALARM
```

---

## MVP 必须有

- [x] 前台服务 + 可见通知（Android 12+ 要求）
- [x] 4 种提醒模式全部可用
- [x] READ_SMS 和 POST_NOTIFICATIONS 权限处理
- [x] 关键词匹配不区分大小写
- [x] Room 数据库 + 正确的 DAO
- [x] 开机自启
- [x] 鲜艳、带动画的 Compose UI

## MVP 不要有

- 无网络请求（全部本地）
- 无分析/追踪
- 无用户账号/认证
- 无云同步
- 无智能学习或基于时间的规则（V2 功能）

---

## 成功标准

1. 用户可以添加、编辑、删除关键词规则，设置不同提醒模式
2. 应用在 5 秒内检测到含关键词的 SMS
3. 4 种预设提醒模式（闪屏、悬浮、通知、静默）正常工作
4. 服务在应用后台化和设备重启后持续运行
5. 鲜艳配色、流畅动画、精致的 Compose UI
6. 清晰的权限请求流程和正确的回退处理
7. 不区分大小写的关键词匹配正常工作

---

## 当前进度

### 已完成
- [x] Step 1: 项目设置 & Gradle 配置
- [x] Step 3: 数据层 — Room 数据库 & DataStore
- [x] Step 4: 领域层 — Use Cases & 模型
- [x] Step 7: UI 层 — 部分 Compose 屏幕（AlertHistoryScreen, SettingsScreen）

### 待完成
- [ ] Step 2: AndroidManifest.xml & 权限声明
- [ ] Step 5: SMS 监控 — BroadcastReceiver + 前台服务
- [ ] Step 6: 通知 & 提醒系统
- [ ] Step 7: UI 层 — 完成剩余屏幕（RuleListScreen, RuleEditorScreen, Navigation, FullScreenAlertActivity）
- [ ] Step 8: 权限处理流程
- [ ] Step 9: Application 类 & DI 集成
- [ ] 测试 & 打磨

### 待决问题（见 `.omc/plans/open-questions.md`）
- DI 框架选择：手动 DI 还是 Hilt？
- 目标 SDK：API 34 还是 API 35（Android 15）？
- 提醒声音：设备默认闹钟声还是内置音频？
- 历史记录保留期：7 天 / 30 天 / 永久？
- 震动模式强度：最强还是自定义（SOS 风格）？

---

## 构建命令

```bash
./gradlew assembleDebug          # 构建 Debug APK
./gradlew test                   # 运行单元测试
./gradlew connectedAndroidTest   # 运行仪器测试
```
