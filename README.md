# SmartSMS

SmartSMS 是一款面向 Android 12+ 的**短信关键词监控应用**：为关键词规则设定提醒模式，当短信命中关键词时，以闪屏、悬浮窗或强化通知的方式第一时间提醒你，绝不漏掉重要短信。

> 纯本地运行：短信、规则、历史记录全部保存在设备上，不发起任何网络请求，无需账号。

## ✨ 功能特性

- **关键词规则管理** — 添加 / 编辑 / 删除 / 启停规则，每条规则可配置多个关键词（逗号分隔），大小写不敏感
- **4 种提醒模式** — 闪屏提醒、悬浮窗提醒、强化通知、静默记录，可逐规则独立配置
- **毫秒级检测** — 广播接收器 + ContentObserver 双通道监听，8 秒去重窗口避免重复提醒
- **后台持续运行** — 前台服务 + 开机自启，应用退出后依然监控
- **Android 14+ 强提醒** — 悬浮窗覆盖层方案绕过后台 Activity 启动限制（BAL），后台亮屏也能全屏强提醒
- **提醒历史** — 记录命中短信全文，支持已处理标记、详情查看、按保留期自动清理
- **精细设置** — 默认提醒模式、开机自启开关、历史保留期（7 / 30 / 90 天或永久）
- **精致 UI** — Material 3 电光蓝暗色主题，渐变卡片、雷达环状态动画、流畅交互

## 📱 提醒模式

| 模式 | 说明 |
|------|------|
| ⚡ 闪屏提醒（FLASH） | 全屏闪烁 + 震动 + 铃声，最强提醒 |
| 🔔 悬浮窗提醒（FLOATING） | 屏幕顶部弹出全屏提醒，需手动关闭 |
| 📩 强化通知（NOTIFICATION） | 高优先级通知 + 持续响铃 + 震动 |
| 🔕 静默记录（SILENT） | 仅记录到历史，不触发提醒 |

## ⚙️ 权限说明

| 权限 | 用途 |
|------|------|
| 读取 / 接收短信（READ_SMS, RECEIVE_SMS） | 监听短信内容并匹配关键词（系统级短信权限） |
| 通知（POST_NOTIFICATIONS） | 发送提醒通知 |
| 显示悬浮窗（SYSTEM_ALERT_WINDOW） | 后台全屏强提醒（Android 14+ 必须，需在系统设置中手动开启） |
| 开机启动（RECEIVE_BOOT_COMPLETED） | 设备重启后自动恢复监控 |
| 忽略电池优化 | 防止后台监控被系统休眠（可选，设置页引导） |

首次启动时应用内会引导完成短信与通知授权；悬浮窗与电池优化豁免可在设置页打开对应引导。

## 🚀 快速开始

### 环境要求

- Android Studio（Ladybug 或更新版本）
- JDK 17
- 设备或模拟器：Android 12+（API 31+）

### 构建

```bash
./gradlew assembleDebug          # 构建 Debug APK
./gradlew test                   # 运行单元测试
```

APK 输出位置：`app/build/outputs/apk/debug/app-debug.apk`

### 使用流程

1. 安装并打开应用，按引导授予短信与通知权限
2. 在监控台点击「+」添加规则：输入规则名称与关键词（如 `验证码,余额`），选择提醒模式
3. 在设置页开启「开机自启」与「悬浮窗权限」（推荐，保证后台强提醒可用）
4. 收到命中关键词的短信后，应用会按规则模式触发提醒，并记录到提醒历史

## 🧱 技术栈

| 分类 | 选型 |
|------|------|
| 语言 / 构建 | Kotlin 2.0.21 · AGP 8.8.0 · Gradle Kotlin DSL · KSP |
| UI | Jetpack Compose（Material 3）· Navigation Compose · Accompanist Permissions |
| 数据 | Room 2.6.1 · DataStore Preferences · Coroutines / Flow |
| 系统能力 | 前台服务（dataSync）· BroadcastReceiver · ContentObserver · 悬浮窗覆盖层 |
| 架构 | 手动 DI（Application 容器）· MVVM（ViewModel + Flow）· Repository 模式 |

## 📂 项目结构

```
app/src/main/java/com/smartsms/
├── SmartSMSApp.kt                # Application：DI 容器 + 开机自启 + 历史自动清理
├── MainActivity.kt               # 单 Activity 宿主：权限请求 + 启动监控
├── data/                         # Room 数据库、DataStore 偏好、Repository
├── domain/model/                 # AlertMode 枚举（4 种提醒模式）
├── notification/                 # AlertTrigger 分发器、悬浮窗覆盖层、通知构建
├── receiver/                     # SmsReceiver 广播、BootReceiver 开机自启
├── service/                      # SmsMonitoringService 前台监控服务
├── ui/                           # Compose 界面：导航、屏幕、组件、主题、ViewModel
└── util/                         # KeywordMatcher、PermissionHelper、格式化工具
```

## 🧪 测试

- `KeywordMatcherTest` — 关键词匹配逻辑（大小写不敏感、多关键词）单元测试

## 📄 License

本项目尚未指定开源许可证。
