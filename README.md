# 数字华容道（安卓版）

一个面向儿童的数字华容道安卓小游戏。原生 WebView 封装 + 单页 HTML 实现，带**教学模式**（高亮目标块 + 方向箭头 + 单步/自动演示）和**通关撒花庆祝**，内置永不卡死的确定性求解器。

| 主界面（教学模式） | 退出指引按钮 | 通关庆祝 |
|---|---|---|
| ![教学模式](docs/screenshot-teaching.png) | ![退出指引](docs/screenshot-exit.png) | ![胜利庆祝](docs/screenshot-victory.png) |

应用图标：![应用图标](docs/icon-preview.png)

## 🌐 在线试玩（无需安装）

**👉 https://msonit.github.io/NumberSlidePuzzle/**

手机/电脑浏览器直接打开即可游玩（由 GitHub Pages 自动部署自 `docs/` 目录），功能与安卓版完全一致：三档难度、教学模式、胜利庆祝全都有。语音功能在手机浏览器上同样可用。

---

## 功能特性

### 基础玩法

- 🎮 **三档难度**：初级 3×3、中级 4×5、高级 5×6（点底部「初级/中级/高级」切换）
- 📱 **手势操作**：点按相邻块或**滑动**移动方块，触屏/鼠标通吃（Pointer Events 实现）
- 🔢 **步数统计**：右上角实时显示当前步数
- 🗣 **语音鼓励**：每归位一块语音表扬（Android 系统语音合成，无需联网）
- 🔊 **音效**：移动方块的"嗒"声由 Web Audio 实时合成，无音频文件

### 教学模式（点「指引」按钮激活，平时完全不出现）

- 🎯 **橙色发光**：高亮当前要归位的目标块，信息条显示「已归位 X 个 · 目标：归位 N」
- 🔵 **方向箭头**：蓝色圆形箭头指示下一步该滑动哪块、往哪边滑
- ⏯ **两种走法**：「下一步」单步走，或「自动走完本段」连续演示
- 🐢 **三档速度**：慢（1.2 秒/步）、中（0.6 秒/步）、快（0.32 秒/步）
- ✋ **可随时接管**：自己滑动也行，系统会自动重新规划后续路径
- ❌ **随时退出**：点红色「✕ 退出指引」立即恢复普通模式，**棋盘保持当前局面**，之后可随时重新进入

### 通关庆祝（解出整盘后触发）

- 🎉 **全屏撒花**：130 片彩色纸屑飘落
- 🏆 **奖杯 + 星级**：1~3 颗星星弹出动画，星级 = 你的步数与求解器参考步数的比值（≤1.45 倍三星、≤2.1 倍两星、其余一星）
- ⏱ **成绩展示**：本局用时 + 步数
- 🔈 **胜利音效**：上行琶音「叮咚~」
- 🔁 **两个按钮**：「再来一局」直接开新局 /「继续看看」回棋盘欣赏

### 核心技术：确定性求解器（永不卡死）

旧版指引用全局广度优先搜索，4×5 以上搜索空间爆炸会卡死界面。本版改为**逐块归位 + 成对归位**的确定性算法：

- 按 1、2、3……顺序逐块归位，已归位格全部锁定不再碰
- 行末/列底两格用成对 BFS 处理「口袋死锁」问题（有数学正确性保证）
- 每步搜索状态数 ≤ 数万，**毫秒级出解**，任何关卡不卡顿（9000 局回归测试通过）

---

## 下载安装

本仓库不含安装包。两种方式获得 APK：

1. **自行构建**（见下节）
2. 联系项目作者获取打包好的 APK（v1.3，versionCode 4，直接覆盖安装旧版本）

系统要求：Android 7.0（API 24）及以上。

## 从源码构建

### 方式一：Android Studio（推荐新手）

1. 克隆仓库：`git clone https://github.com/MSONIT/NumberSlidePuzzle.git`
2. Android Studio → Open 选择项目根目录，等待 Gradle 同步完成
3. 菜单 Build → Build Bundle(s)/APK(s) → Build APK(s)
4. APK 输出在 `app/build/outputs/apk/debug/app-debug.apk`

### 方式二：命令行

```bash
git clone https://github.com/MSONIT/NumberSlidePuzzle.git
cd NumberSlidePuzzle
echo "sdk.dir=/你的/Android/Sdk/路径" > local.properties
./gradlew assembleRelease        # Linux/macOS（Windows 用 gradlew.bat）
```

> Gradle 版本由 wrapper 自动管理（8.6），AGP 8.4.0 / Kotlin 1.9.24 / minSdk 24 / targetSdk 34 / JDK 17。

## 项目结构详解

```
NumberSlidePuzzle/
├── README.md                  # 本说明文件
├── docs/                      # README 用的界面截图
├── .gitignore                 # 忽略构建产物、.gradle 缓存、local.properties
├── build.gradle               # 根构建脚本：声明 AGP 8.4.0 / Kotlin 1.9.24 插件
├── settings.gradle            # Gradle 设置：项目名 NumberSlidePuzzle、包含 app 模块
├── gradle.properties          # Gradle 参数：JVM 内存、AndroidX 开关等
├── gradlew / gradlew.bat      # Gradle 包装器脚本（Linux/macOS 与 Windows 各一）
├── gradle/wrapper/            # 包装器本体：gradle-wrapper.jar + 版本配置（8.6）
└── app/
    ├── build.gradle           # 应用模块配置：包名/版本号/SDK 版本/依赖（见下表）
    ├── proguard-rules.pro     # 混淆规则（当前 release 未开启混淆）
    └── src/main/
        ├── AndroidManifest.xml    # 应用清单：包名 com.example.huarongdao、入口 Activity
        ├── assets/index.html      # ★ 游戏主体！全部游戏逻辑都在这一个文件里（见下）
        ├── java/com/example/huarongdao/
        │   └── MainActivity.kt    # WebView 壳：全屏加载 index.html、返回键处理
        └── res/
            ├── mipmap-*/          # 应用图标（mdpi~xxxhdpi 五档分辨率 + 自适应图标）
            └── values/            # 应用名（数字华容道）、图标背景色、主题
```

### app/build.gradle 关键参数

| 参数 | 值 | 说明 |
|------|-----|------|
| applicationId | com.example.huarongdao | 应用包名 |
| versionCode | 4 | 覆盖安装以此为准，每次更新必须递增 |
| versionName | 1.3 | 显示给用户看的版本号 |
| minSdk | 24 | Android 7.0 起可安装 |
| targetSdk | 34 | 目标 Android 14 |

### assets/index.html 内部结构（游戏核心）

| 代码区块 | 位置标记 | 职责 |
|----------|----------|------|
| 求解器 | `/*SOLVER-START*/` ~ `/*SOLVER-END*/` | 确定性求解算法，指引功能的大脑 |
| 教学模式 | `teachingStart / teachingStop / teachingCompute` 等函数 | 高亮、箭头、单步/自动演示 |
| 胜利庆祝 | `showVictory / startConfetti / calcStars` 等函数 | 撒花画布、星级、音效 |
| 原版游戏 | 其余部分 | 打乱、滑动、计步、语音（保持原作不动） |

## 版本历史

| 版本 | versionCode | 说明 |
|------|-------------|------|
| 1.0 | 1 | 首版：WebView 封装 + 三档难度 + 图标 |
| 1.1 | 2 | 指引算法重写为确定性求解器，修复 4×5 以上卡死 |
| 1.2 | 3 | 教学模式：单步+高亮+方向箭头+三档速度，滑动操作 |
| 1.3 | 4 | 指引随时退出（醒目红色按钮）+ 全屏胜利庆祝（撒花/星级/音效） |
