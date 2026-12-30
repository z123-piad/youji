# 油迹 YOUJI

面向 **纯油、混动、纯电** 三种车型的离线优先能耗记录应用。当前已实现 **原生 Android 版本**（Kotlin + Jetpack Compose + Room），并保留高保真交互原型作为设计基线。

## 直接安装体验

- Debug APK：[`artifacts/youji-debug.apk`](./artifacts/youji-debug.apk)
- 模拟器实机截图：[`artifacts/screenshots/`](./artifacts/screenshots/)

```powershell
adb install -r artifacts/youji-debug.apk
```

应用包名 `com.youji.fuellog`，最低支持 Android 8.0（API 26）。

## 已实现功能

- **三种车型**：纯油 / 混动 / 纯电，可在顶栏或「我的」切换；不同车型的记录与示例数据相互隔离
- **混动双能源**：每条记录可选「加油」或「充电」，同时统计平均油耗与平均电耗
- **纯电补能**：充电量 kWh、电价 元/kWh、充电方式（快充 / 慢充 / 家充）
- **满箱法计算**：单次能耗 = 补能量 ÷ 里程差 × 100；首条记录作为起点，不参与能耗计算；平均值按有效区间加权
- **核心页面**：概览（仪表盘 / 趋势）、记录（搜索 / 月份筛选）、记一笔 / 编辑、详情、统计、我的
- **发票**：拍照（FileProvider）或相册选择（PickVisualMedia），压缩至最长边 1600px JPEG，应用私有目录存储；支持预览、替换、移除、详情大图缩放
- **统计**：平均能耗、每公里成本、最省 / 最费一次、月度趋势（电耗 / 电费切换）、常用站点
- **主题**：纸张 / 夜路 / 跟随系统
- **在线更新预留**：`UpdateService` 提供版本清单解析、语义化版本比较与下载地址返回；未配置 `manifestUrl` 时返回 `NotConfigured`，不发起网络请求。当前版本清单未申请 `INTERNET` 权限

## 工程结构

```text
app/src/main/java/com/youji/fuellog/
├── domain/          纯 Kotlin 领域层：Models、Calculator、Validator（含单元测试）
├── data/            Room 实体与 DAO、Repository 接口与本地实现、DataStore 偏好、
│                    发票文件存储、图片压缩、示例数据、更新服务、同步适配器预留
├── ui/
│   ├── theme/       纸张 / 夜路主题与设计令牌
│   ├── components/  顶栏、车型选择、底部导航、记录行、发票缩略图、能耗仪表、趋势图
│   └── screens/     概览、记录、记一笔、详情、统计、我的
├── YoujiApplication.kt  AppContainer 手动依赖注入
└── MainActivity.kt
```

- 数据层通过 `FuelRepository` 接口隔离，`LocalFuelRepository` 基于 Room + 应用私有文件目录；`Sync.kt` 预留 `FuelSyncAdapter`，后续可替换为云端同步实现
- 记录表 `fuel_records` 以 `vehicleType + fueledAt` 建索引，按车型隔离查询
- 首次进入某车型时自动写入该车型示例数据

## 构建与测试

前置条件：JDK 17+、Android SDK（compileSdk 36）、Android Studio 或命令行 Gradle。

1. 在项目根目录创建 `local.properties`（或由 Android Studio 自动生成）：

```properties
sdk.dir=C:/Users/<you>/AppData/Local/Android/Sdk
```

2. 构建 Debug APK：

```powershell
.\gradlew.bat :app:assembleDebug
```

产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

3. 运行单元测试：

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

说明：
- 项目启用了 `android.overridePathCheck=true`，以兼容中文目录路径
- 若在 Windows 中文路径下单元测试出现测试类找不到，可追加构建目录重定向参数：
  `.\gradlew.bat :app:testDebugUnitTest -PyoujiBuildDir=D:/project-workspace/youji-build/app`
- `gradle.properties` 中的 `android.builtInKotlin=false`、`android.newDsl=false` 用于固定 AGP 9 下的 Kotlin 测试类输出路径，升级 AGP 10 前需移除
- 本机如依赖代理访问 Maven Central，请把代理配置写入用户级 `~/.gradle/gradle.properties`，不要提交到项目

技术栈：AGP 9.0.1、Gradle 9.1.0、Kotlin 2.2.10、Jetpack Compose（BOM 2026.05.01）、Room 2.8.4、DataStore Preferences、Navigation Compose。

## 高保真原型

原型位于 `prototypes/youji/`，可在浏览器中查看设计基线：

```powershell
npx serve prototypes/youji
```

原型说明见 [`prototypes/youji/README.md`](./prototypes/youji/README.md)。

## 设计方向

**精密仪表 × 编辑排版**：纸白底色 `#F3F3F0`、墨黑文字 `#171A18`、细描边与留白；低饱和松绿 `#1F5A47` 只用于能耗数据、图表与关键状态，陶红 `#B54532` 用于警示；数字使用 Instrument Sans，整体克制、清晰、易读。
