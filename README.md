# 双界模拟器（MRPBox）

<!-- 徽章仓库：MrsEWE44/mrpbox-android-open -->
[![Android](https://img.shields.io/badge/Android-5.1%2B-3DDC84?style=flat&logo=android&logoColor=white)](#支持环境)
[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat&logo=openjdk&logoColor=white)](#构建)
[![Gradle](https://img.shields.io/badge/Gradle-9.3.1-02303A?style=flat&logo=gradle&logoColor=white)](#构建)
[![AGP](https://img.shields.io/badge/AGP-9.1.0-3DDC84?style=flat&logo=androidstudio&logoColor=white)](#构建)
[![NDK](https://img.shields.io/badge/NDK-29.0.14033849-3DDC84?style=flat&logo=android&logoColor=white)](#构建)
[![CMake](https://img.shields.io/badge/CMake-3.22.1-064F8C?style=flat&logo=cmake&logoColor=white)](#构建)
[![C](https://img.shields.io/badge/C-Native_Core-00599C?style=flat&logo=c&logoColor=white)](#技术架构)
[![Unicorn Engine](https://img.shields.io/badge/Unicorn_Engine-ARM_Emulation-6E4AFF?style=flat)](#mrp-运行时)
[![J2ME](https://img.shields.io/badge/J2ME-MIDP_2.0-FF6F00?style=flat&logo=openjdk&logoColor=white)](#j2me-运行时)
[![ABI](https://img.shields.io/badge/ABI-arm64--v8a_%7C_armeabi--v7a_%7C_x86__64_%7C_x86-3DDC84?style=flat&logo=android&logoColor=white)](#支持环境)
[![License](https://img.shields.io/badge/License-GPL--2.0-blue)](LICENSE)
[![Version](https://img.shields.io/badge/Version-1.0.1-green)](#更新日志)

[![Stars](https://img.shields.io/github/stars/MrsEWE44/mrpbox-android-open?style=social)](https://github.com/MrsEWE44/mrpbox-android-open/stargazers)
[![Forks](https://img.shields.io/github/forks/MrsEWE44/mrpbox-android-open?style=social)](https://github.com/MrsEWE44/mrpbox-android-open/network/members)
[![Issues](https://img.shields.io/github/issues/MrsEWE44/mrpbox-android-open)](https://github.com/MrsEWE44/mrpbox-android-open/issues)
[![Pull Requests](https://img.shields.io/github/issues-pr/MrsEWE44/mrpbox-android-open)](https://github.com/MrsEWE44/mrpbox-android-open/pulls)
[![Downloads](https://img.shields.io/github/downloads/MrsEWE44/mrpbox-android-open/total?style=social)](https://github.com/MrsEWE44/mrpbox-android-open/releases)
[![Release](https://img.shields.io/github/v/release/MrsEWE44/mrpbox-android-open)](https://github.com/MrsEWE44/mrpbox-android-open/releases)
[![Last Commit](https://img.shields.io/github/last-commit/MrsEWE44/mrpbox-android-open)](https://github.com/MrsEWE44/mrpbox-android-open/commits)
[![Contributors](https://img.shields.io/github/contributors/MrsEWE44/mrpbox-android-open)](https://github.com/MrsEWE44/mrpbox-android-open/graphs/contributors)

**在 Android 手机上同时运行经典冒泡（MRP / Mythroad）与 Java（J2ME / JAR）游戏的双运行时模拟器。**

双界模拟器把两类老游戏放进同一个游戏库：MRP 游戏由 Unicorn Engine 做 ARM 指令级模拟，J2ME 游戏通过内置 J2ME 运行时启动。应用提供统一的导入、图标、搜索、排序、历史、按键、画面、声音、截图、备份与恢复功能。

- **当前版本：** 1.0.1（versionCode 2）
- **应用包名：** `com.mrpbox.emulator`
- **最低系统：** Android 5.1（API 22）
- **目标系统：** Android 16 / 17（targetSdk 37）
- **支持 ABI：** `arm64-v8a`、`armeabi-v7a`、`x86_64`、`x86`
- **仓库：** <https://github.com/MrsEWE44/mrpbox-android-open>
- **联系 QQ：** 2835219651

> **授权提示：** 本项目采用 **GPL-2.0**，与 Unicorn Engine 使用的主许可证保持一致。分发修改后的版本时，必须按 GPL-2.0 公开**完整对应源码**。详见 [许可证与致谢](#许可证与致谢)。

> 本项目只提供模拟器，不包含任何商业游戏。游戏版权归原作者和发行商所有。

---

## 界面预览

### 游戏库与整理

| 游戏库 | 历史记录 |
| --- | --- |
| <img src="docs/screenshots/01-main.png" width="320" alt="游戏库" /> | <img src="docs/screenshots/02-history.png" width="320" alt="历史记录" /> |
| **游戏排序** | **游戏参数** |
| <img src="docs/screenshots/03-sort.png" width="320" alt="游戏排序" /> | <img src="docs/screenshots/06-game-config.png" width="320" alt="游戏参数" /> |

### 导入与资源包

| 导入游戏 | 导入资源包 |
| --- | --- |
| <img src="docs/screenshots/04-import-menu.png" width="320" alt="导入游戏" /> | <img src="docs/screenshots/05-resource-pack.png" width="320" alt="导入资源包" /> |

### 设置

| 游戏与文件 | 冒泡 / Java 参数 |
| --- | --- |
| <img src="docs/screenshots/07-settings-general.png" width="320" alt="设置-游戏与文件" /> | <img src="docs/screenshots/07b-settings-mrp-java.png" width="320" alt="设置-冒泡与Java" /> |
| **虚拟按键** | **备份与恢复** |
| <img src="docs/screenshots/07c-settings-keypad.png" width="320" alt="设置-虚拟按键" /> | <img src="docs/screenshots/07d-settings-backup.png" width="320" alt="设置-备份与恢复" /> |

### 游戏控制与实体按键

| 游戏控制 | 实体按键映射 |
| --- | --- |
| <img src="docs/screenshots/19-settings-control.png" width="320" alt="设置-游戏控制" /> | <img src="docs/screenshots/20-keymap.png" width="320" alt="实体按键映射" /> |

| 按下实体按键录入 |
| --- |
| <img src="docs/screenshots/21-keymap-capture.png" width="320" alt="按键映射录入提示" /> |

### 画面与分辨率

| J2ME 独立游戏参数 | 分辨率预设 |
| --- | --- |
| <img src="docs/screenshots/22-j2me-config.png" width="320" alt="J2ME 独立游戏参数" /> | <img src="docs/screenshots/23-resolutions.png" width="320" alt="分辨率预设" /> |

### 游戏内悬浮按钮

| 按钮显示 | 3 秒未点击后自动隐藏 |
| --- | --- |
| <img src="docs/screenshots/24-buttons-visible.png" width="320" alt="游戏内按钮显示" /> | <img src="docs/screenshots/25-buttons-hidden.png" width="320" alt="游戏内按钮自动隐藏" /> |

### 深色主题

| 深色游戏库 | 深色设置 |
| --- | --- |
| <img src="docs/screenshots/16-dark-main.png" width="320" alt="深色游戏库" /> | <img src="docs/screenshots/17-dark-settings.png" width="320" alt="深色设置" /> |

| 主题颜色（浅色 / 深色 / 跟随系统） |
| --- |
| <img src="docs/screenshots/18-theme-options.png" width="320" alt="主题颜色选项" /> |

### 冒泡（MRP）游戏

| 游戏画面 | 游戏菜单 |
| --- | --- |
| <img src="docs/screenshots/08-game-mrp.png" width="320" alt="MRP 游戏画面" /> | <img src="docs/screenshots/09-game-menu-mrp.png" width="320" alt="MRP 游戏菜单" /> |
| **按键设置** | **选择按键布局** |
| <img src="docs/screenshots/10-keypad-settings.png" width="320" alt="按键设置" /> | <img src="docs/screenshots/11-keypad-layouts.png" width="320" alt="选择按键布局" /> |

### Java（J2ME）游戏

| 游戏画面 | 游戏菜单 |
| --- | --- |
| <img src="docs/screenshots/13-game-java.png" width="320" alt="J2ME 游戏画面" /> | <img src="docs/screenshots/14-game-menu-java.png" width="320" alt="J2ME 游戏菜单" /> |
| **J2ME 专属参数** | **关于** |
| <img src="docs/screenshots/15-j2me-settings.png" width="320" alt="J2ME 专属参数" /> | <img src="docs/screenshots/12-about.png" width="320" alt="关于" /> |

---

## 主要功能

### 统一的游戏库

- MRP 与 JAR 游戏在同一个列表中显示，用「冒泡」和「JAVA」标签区分。
- 自动读取每个游戏的图标：
  - JAR 读取安装目录中的 `icon.png`；
  - MRP 优先使用包内图标图片，其次使用首次运行截图，最后回退到文字图标。
- 搜索支持游戏名称、文件名，以及 JAR 的原始文件名。
- 排序支持游戏名称、最近运行、文件大小。
- 历史记录显示运行次数、累计时长和最后运行时间。
- 文件被移动或删除后，历史记录可提示清理。
- 顶部刷新按钮可重新扫描游戏目录并刷新图标。

### 主题与外观

- 设置页可切换「浅色主题 / 深色主题 / 跟随系统」。
- 「跟随系统」在 Android 10 及以上会根据系统深色模式自动切换；系统切换深色/浅色时，应用界面会自动重建并同步变化。
- 自绘主题实现，不依赖 Android 10 的系统深色模式，Android 5.1 起也可使用浅色 / 深色手动切换。
- 主界面、游戏库卡片、设置页、文件管理器、游戏内菜单、排序/按键/错误弹窗、系统状态栏和导航栏会同步切换。
- 深色主题使用深色卡片、浅色文字和高对比强调色；浅色主题保持原有蓝白风格。
- 主题选择会保存，下次启动继续使用。

### 导入游戏

- 导入单个或多个 `.mrp` 文件。
- 导入单个或多个 `.jar` 文件。
- 递归导入整个文件夹，包括所有子文件夹：
  - `.mrp`
  - `.jar`
  - `.zip` 资源包（与同名 / 同前缀 MRP 配套）
- 直接运行：从任意目录选择 MRP 或 JAR 立即运行，不复制到游戏库。
- 导入前会检查文件：
  - MRP 必须包含有效的 `MRPG` 文件头；
  - JAR 必须是有效 ZIP，并包含 J2ME 清单和 MIDlet 信息；
  - 资源包必须是未加密的普通 ZIP。
- 导入完成后会显示 MRP、JAR、资源包的成功数量和失败文件清单，不再出现含糊的「导入 0 个文件」。

### 资源包（ZIP）

- 支持「导入资源包」双栏文件管理器：
  - 左侧选择 ZIP 或浏览目录；
  - 右侧为 `mythroad` 资源目录；
  - 可选择「合并（跳过已存在）」或「覆盖」；
  - 显示实际导入、跳过和失败的文件数量。
- 新增「返回主页」按钮，文件管理界面与软件整体风格一致。
- 支持带数据描述符（data descriptor）的 STORE ZIP，兼容植物大战僵尸等资源包。
- 文件夹导入时会把 ZIP 复制到 MRP 旁边，启动游戏时自动解压到 `mythroad/`。
- 自动为 PvZ 资源包创建 `999453 / 999455 / 999456` 运行槽位别名。

### MRP 运行时

- 每个 MRP 都有独立的 JSON 参数文件，互不影响。
- 分辨率预设：`128×128`、`128×160`、`132×176`、`176×220`、`240×320`、`240×400`、`320×480`、`360×640`、`480×640`、`480×800`，以及对应的横屏尺寸和自定义尺寸。
- 新游戏默认分辨率为 `240×320`，MRP 与 Java 游戏一致；个别游戏需要更大画面时可在「游戏参数」中单独调整。
- 屏幕方向：竖屏、横屏、跟随系统。
- 显示方式：适应屏幕（顶部对齐）、适应屏幕（居中）、拉伸填满、裁剪填满。
- 模拟器内存：4 MB – 128 MB 可选，大型游戏可适当调高。
- 游戏加速：25% – 2000%，支持自定义倍数。
- 平滑缩放、FPS 显示、保持屏幕常亮、退出确认。
- 运行中修改 MRP 分辨率会先保存配置，并提示「立即重启 / 稍后」，避免原生缓冲尺寸不一致导致崩溃。
- 游戏内菜单提供截图、画面设置、分辨率、方向、按键设置、声音、加速、FPS、重新运行和退出。
- 截图保存到应用外部目录的 `Pictures/screenshots/`。

### J2ME 运行时

- 支持标准 J2ME `.jar`，导入时自动转换为 DEX 并启动内置运行时。
- 支持实时修改分辨率、屏幕方向和显示方式，无需重新进入游戏。
- J2ME 专属参数：
  - 背景颜色
  - 字体大小与抗锯齿
  - 触摸输入
  - FPS 限制
  - 按键映射
  - 恢复默认设置
- 小分辨率 JAR 会自动调整字体大小，128×160、176×220 等老游戏也能正常阅读。
- 长按 Java 游戏选择「游戏参数」，可直接编辑当前游戏的分辨率、方向、显示方式、背景色、图形模式、FPS、字体、按键映射等，不需要先启动游戏。
- 修复部分老游戏读取 `os.name` 后按 Windows 长度截取字符串导致的崩溃（例如「天龙八部-杀神无双」）。
- 音频通过 Android `MediaPlayer` 播放，支持 IMA ADPCM WAV 软解码。
- 每个 JAR 使用独立配置，设置页修改会同步到已安装的 Java 游戏。
- J2ME 模块已精简：移除 J2ME-Loader 自带的游戏库、配置、备份、按键映射、文件选择器等未使用界面，只保留 MicroActivity 运行时、配置管理和 JAR 安装转换；游戏参数统一使用本应用的参数页。
- 未打包 M3G / Mascot Capsule 原生 3D 库，2D 游戏可正常运行。

### 游戏控制与实体按键

- 游戏画面右上角提供「≡」菜单按钮和「键」键盘按钮。
- 超过设定时间未点击这两个按钮，它们会自动变为 100% 透明并禁用，避免遮挡游戏画面。
- 默认 3 秒，可在设置 → 游戏控制中改为 5 / 10 / 15 / 30 秒或关闭。
- 隐藏后只有按返回键才会重新显示；打开菜单、更多菜单或按键编辑时不会倒计时。
- 设置 → 游戏控制 → 实体按键映射支持为以下动作绑定手机实体按键或手柄按键：
  - 左软键、右软键
  - 接听、挂机
  - 方向上、下、左、右
  - OK / 确认
  - 数字 0–9、`*`、`#`
- 点击一项后按下实体按键即可保存；返回键只取消当前录入。
- 映射为全局设置，对所有 MRP 和 Java 游戏生效，并支持恢复默认映射。

### 虚拟按键

- 内置布局：
  - 隐藏
  - 全键盘
  - 全键盘（数字在左）
  - 精简（PSP 风格）
  - T9 键盘
- 支持多个命名自定义布局，可新建、重命名、删除。
- 新建自定义布局时可选择模板：全键盘、全键盘（数字在左）、精简（PSP）、T9。
- 自定义编辑支持：
  - 拖动按键位置
  - 拖到红色区域隐藏按键
  - 调整整体大小（50% – 180%）
  - 调整键盘透明度
  - 调整单个按键大小（40% – 220%）
  - 重置当前布局
  - 撤回上一步操作
  - 应用并保存
- 设置页与游戏内菜单共用同一套布局定义，修改后保持同步。
- 设置页「重置按键布局」会同时清除各 MRP 游戏的独立布局覆盖。

### 画面与性能

- MRP 使用 RGB565 原生帧缓冲，按行拷贝到 Bitmap，减少逐像素转换。
- 原生双帧缓冲，模拟线程和渲染线程只在交换指针时短暂加锁。
- 只在整帧绘制完成后发布，避免截到半帧。
- 连续触摸移动会合并后送入 guest，减少事件队列压力。
- 模拟线程和音频线程使用更高优先级，降低卡顿和爆音。
- 游戏画面只在新帧到达时重绘，静止画面不反复拷贝整屏。
- FPS 显示为可选功能，默认关闭。
- Release 构建会移除应用自身的调试日志，并通过 R8 删除 `Log.v/d/i/w/e/wtf`、`System.out` 和 `System.err` 输出，运行更干净。

### 数据与备份

- 每个 MRP 使用独立的 `.mrpbox.json` 参数文件，以路径 SHA-1 命名，中文路径和长文件名不会冲突。
- 完整备份包含：
  - 应用内部 `files/`
  - 外部游戏目录
  - SharedPreferences 设置
- 备份为 ZIP，支持 UTF-8 中文条目名和 ZIP64。
- 恢复后提示重启应用。
- 支持中文路径、中文文件名和 SAF 文件选择器，适配 Android 11+ 分区存储。

---

## 快速使用

1. 安装 APK，打开「双界模拟器」。
2. 点击「导入游戏」：
   - 选择「导入 MRP 文件」或「导入 JAR 游戏」；
   - 或选择「导入文件夹」，递归导入整个游戏目录。
3. 如果游戏需要外部资源包，点击「导入资源包」，把 ZIP 解压到 `mythroad`：
   - 首次导入选择「覆盖」；
   - 重复导入可选择「合并」跳过已有文件。
4. 点击游戏右侧的播放按钮启动。
5. 长按游戏条目可打开菜单：
   - 运行
   - 游戏参数（MRP 和 Java 游戏都打开独立参数页，不需要先启动游戏）
   - 查看详情
   - 删除文件
6. 游戏内点击右上角「≡」打开菜单；点击「键」快速切换按键布局。
7. 进入「设置」可以修改默认画面、冒泡参数、Java 参数、虚拟按键、备份与恢复。

> Android 11 及以上建议通过系统文件选择器授权目录。应用专属目录
> `Android/data/com.mrpbox.emulator/files` 也可以直接放置游戏和资源。

---

## 设置项一览

| 设置 | 说明 |
| --- | --- |
| 主题颜色 | 浅色 / 深色 / 跟随系统；跟随系统在 Android 10+ 自动切换 |
| 游戏内按钮自动隐藏 | 3 / 5 / 10 / 15 / 30 秒未点击这两个按钮后变透明并禁用，按返回键恢复；可关闭 |
| 实体按键映射 | 把实体方向键、功能键和数字键映射到游戏按键，对所有游戏生效 |
| 默认分辨率 | 新建 MRP / Java 游戏使用的默认画面尺寸 |
| 屏幕方向 | 竖屏 / 横屏 / 跟随系统 |
| 显示方式 | 顶部对齐 / 居中 / 拉伸 / 裁剪 |
| 游戏加速 | 25% – 2000% |
| 模拟器内存 | 4 – 128 MB，MRP 下次启动生效 |
| 平滑缩放 | 双线性过滤 |
| 声音总开关 | 关闭后所有游戏静音 |
| 退出确认 | 避免误触退出游戏 |
| 图形模式 | Java 软件渲染 / OpenGL |
| 字体大小 | Java 游戏字体尺寸 |
| 字体抗锯齿 | Java 字体平滑 |
| 触摸输入 | Java 游戏触摸事件 |
| FPS 限制 | Java 游戏帧率上限 |
| 虚拟键盘显示 | 隐藏 / 全键盘 / 全键盘（数字在左）/ 精简 / T9 / 自定义 |
| 键盘透明度 | 调整虚拟按键透明度 |
| 自定义按键大小 | 仅对自定义布局生效 |
| 重置按键布局 | 恢复所有按键默认位置 |
| 清除使用历史 | 删除历史记录，不影响游戏文件 |
| 备份数据 / 恢复数据 | 完整 ZIP 备份与恢复 |

---

## 支持环境

| 项目 | 说明 |
| --- | --- |
| 最低 Android | 5.1（API 22） |
| 目标 Android | 16 / 17（targetSdk 37） |
| ABI | `arm64-v8a`、`armeabi-v7a`、`x86_64`、`x86` |
| 应用包名 | `com.mrpbox.emulator` |
| MRP 核心 | Unicorn Engine（ARM / Thumb） |
| J2ME 核心 | 内置 J2ME-Loader 精简运行时 |
| 渲染 | 原生帧缓冲 + Android Canvas 缩放 |
| 数据存储 | 应用私有目录 + 外部 `Android/data` 目录 |
| 文件访问 | SAF / 系统文件选择器 |

---

## 构建

### 获取源码

```bat
git clone https://github.com/MrsEWE44/mrpbox-android-open.git
cd mrpbox-android-open
```

### 环境

- Android Studio（支持 AGP **9.1.0**）
- Android Gradle Plugin **9.1.0**
- Gradle **9.3.1**
- JDK **21** 或更高（推荐 Android Studio JBR 21 或 JDK 25）
- Android SDK Platform 37
- Android NDK **29.0.14033849**
- CMake **3.22.1**

### 用 Android Studio 打开

1. 直接用 Android Studio 打开 `mrpbox-android-open` 目录。
2. Gradle JDK 选择 Android Studio 自带的 JBR 21，或本机 JDK 21+。
3. Sync 完成后应看到 `app`、`j2me`、`dexlib` 三个模块。
4. 首次同步会自动下载 Gradle 9.3.1 和 AGP 9.1.0。
5. `local.properties` 中的 SDK 路径如果换电脑，删除该文件后由 Android Studio 重新生成。
6. 已移除未参与构建的 `wavtest` 测试工程和旧构建产物，项目可直接导入。
7. 已使用 JBR 21 执行过 `clean`、`assembleDebug` 和 `assembleRelease`，均可正常编译。

### 命令行

```bat
set JAVA_HOME=<JDK 21+ 路径>
set ANDROID_HOME=<Android SDK 路径>

cd mrpbox-android-open
gradlew.bat :app:assembleDebug
gradlew.bat :app:assembleRelease
```

生成目录：

```text
app/build/outputs/apk/debug/mrpBox_<versionName>_debug.apk
app/build/outputs/apk/release/mrpBox_<versionName>_release.apk
```

Release 包包含四种 ABI。Unicorn 预编译库位于
`app/src/main/jni/unicorn/lib/<abi>/`。

### 签名

在 `mrpbox-android-open/` 下创建 `keystore.properties`：

```properties
storeFile=your-release.jks
storePassword=你的密码
keyAlias=你的别名
keyPassword=你的密码
```

把 `.jks` 和 `keystore.properties` 放在 `mrpbox-android-open/` 内。它们已被
`.gitignore` 排除。没有配置签名时，Release 构建会生成未签名 APK，避免误用测试签名。

---

## 项目结构

```text
mrpbox-android-open/
├── README.md
├── LICENSE                     # GPL-2.0（与 Unicorn Engine 一致）
├── .gitignore
├── docs/
│   └── screenshots/            # 本 README 使用的手机截图
├── build.gradle
├── settings.gradle
├── gradle/
├── j2me/                       # J2ME / JAR 运行时
├── dexlib/                     # JAR -> DEX 转换
└── app/
    ├── build.gradle
    └── src/main/
        ├── AndroidManifest.xml
        ├── assets/fs/          # cfunction.ext、字体、插件
        ├── java/com/mrpbox/emulator/   # Activity、统一 UI 组件与 JNI 桥接
        └── jni/
            ├── android_platform.c
            ├── CMakeLists.txt
            ├── core/           # 模拟器核心
            └── unicorn/        # Unicorn 头文件与各 ABI 静态库
```

### 统一基础组件

| 类 | 职责 |
| --- | --- |
| `AppText` | 统一文字：通用、主界面、导入、文件、设置、参数、按键、菜单、加速、错误 |
| `AppDimens` | 统一尺寸：dp、间距、圆角、字号、按钮高度 |
| `AppTheme` | 浅色 / 深色 / 跟随系统调色板与系统栏 |
| `UiKit` | 圆角背景、文字、按钮、分割线、容器工厂 |
| `AppDialog` | 统一圆角弹窗：消息、确认、单选、输入、滑杆 |
| `SettingsUi` | 设置 / 参数页的头部、卡片、行、开关和说明 |
| `GameMenuUi` | 游戏内菜单的标题、行和分割线 |
| `KeypadSettingsDialog` | MRP / J2ME 共用的按键设置入口 |

---

## 技术架构

```text
┌─────────────────────────────────────────────────────────────┐
│                        Android Java UI                      │
│  MainActivity / EmulatorActivity / J2meGameActivity         │
│  GameView / KeypadView / SoundPlayer / AppDialog / UiKit   │
└───────────────────────────┬─────────────────────────────────┘
                            │ JNI
┌───────────────────────────▼─────────────────────────────────┐
│                  android_platform.c                         │
│  事件队列 · 定时器 · 帧缓冲 · 音频/对话框回调 · JNI 入口     │
└───────────────────────────┬─────────────────────────────────┘
                            │ C bridge
┌───────────────────────────▼─────────────────────────────────┐
│                     core/emulator.c                         │
│  Unicorn 初始化 · guest 内存映射 · 代码加载 · DSM 启动       │
│                     core/bridge.c                           │
│  mr_table / dsm_require_funcs 宿主函数桥接                  │
└───────────────────────────┬─────────────────────────────────┘
                            │ Unicorn ARM 模拟
┌───────────────────────────▼─────────────────────────────────┐
│              guest：MRP / Mythroad DSM 运行时                │
│  assets/fs/cfunction.ext · mythroad 字体与插件 · MRP 游戏    │
└─────────────────────────────────────────────────────────────┘
```

### 主要模块

| 模块 | 作用 |
| --- | --- |
| `MainActivity` | 游戏库、搜索、排序、历史、导入、直接运行、设置入口 |
| `EmulatorActivity` | MRP 画面、游戏菜单、参数应用、按键与 FPS |
| `J2meGameActivity` | J2ME 画面、游戏菜单、更多设置、实时分辨率 |
| `J2meConfigActivity` | J2ME 游戏独立参数页：分辨率、方向、显示、字体、按键、图形模式 |
| `KeyMapActivity` | 实体按键映射页面：方向键、OK、软键、接听 / 挂机、数字键 |
| `OverlayButtonAutoHide` | 游戏内菜单 / 键盘按钮未点击自动隐藏与返回键恢复 |
| `GameView` | MRP 帧缓冲显示、缩放、触摸坐标、FPS |
| `KeypadView` | 虚拟键盘布局、拖动、隐藏、单键大小、重置/撤回/应用 |
| `KeypadProfiles` | 命名自定义布局、模板、激活配置持久化 |
| `KeypadLayoutDialog` | 设置页 / 游戏内共用的布局选择与管理 |
| `FileManagerActivity` | 双栏资源包管理、合并/覆盖、返回主页 |
| `ResourcePack` / `ZipValidator` | 资源包校验与解压 |
| `SoundPlayer` | MRP 音频播放与 IMA ADPCM 解码 |
| `GameConfig` / `GameConfigStore` | 每个 MRP 的 JSON 参数 |
| `MrpInfoReader` | MRP 头、文件表、游戏元数据 |
| `GameIconStore` | JAR / MRP 图标提取与缓存 |
| `BackupManager` | 完整数据备份与恢复 |
| `core/emulator.c` | Unicorn 引擎、内存布局、启动/暂停/恢复 |
| `core/bridge.c` | guest 与 Android 的平台函数桥 |
| `core/fileLib.c` | guest 文件 API |
| `core/memory.c` | guest 堆管理器 |
| `core/network.c` | guest 网络 API |

### 线程模型

- **UI 线程：** Activity、游戏库、设置、按键视图。
- **模拟线程：** Unicorn 执行 guest 代码，处理事件队列和定时器。
- **声音线程：** 独立播放音频。
- **渲染：** 模拟线程写入帧缓冲，`GameView` 在下一帧拷贝并绘制。

---

## 文件与参数

```text
files/
├── cfunction.ext              # MRP / Mythroad 运行时
├── mythroad/                  # MRP 字体、插件、资源包
├── mrp/                       # MRP 游戏（外部目录）
├── game_configs/              # 每个 MRP 的 .mrpbox.json
├── jar/                       # J2ME 游戏
├── j2me/
│   ├── configs/               # 每个 JAR 的运行参数
│   ├── data/                  # RMS 存档
│   ├── templates/             # 配置模板
│   └── J2ME-apps.db           # J2ME 应用索引
├── direct/                    # 直接运行的缓存副本
└── game_history.json          # 游戏历史记录
```

MRP 与 J2ME 的游戏、配置和核心文件分别存放，互不覆盖。

---

## 更新日志

### 1.0.1（versionCode 2）

- 新增统一的双运行时游戏库：MRP 与 JAR 混合显示、搜索、排序、历史。
- 新增浅色 / 深色自绘主题，设置页一键切换；不依赖 Android 10，兼容 Android 5.1+。
- 新增「跟随系统」主题：Android 10+ 根据系统深色模式自动切换，系统切换时应用自动同步。
- 新增统一错误弹窗和独立崩溃错误页，支持查看完整堆栈和一键复制。
- 重构界面基础组件：新增 `AppText` 统一文案、`AppDimens` 统一尺寸、`UiKit` 统一圆角/按钮/分割线、`GameMenuUi` 和 `KeypadSettingsDialog` 共享游戏内组件。
- 精简 J2ME 模块：移除 J2ME-Loader 自带的 MainActivity、配置页、设置页、备份页、按键映射页、文件选择器和未使用资源，只保留运行时和配置管理，APK 体积进一步减小。
- 合并重复的单选弹窗实现，删除旧 `Dialogs` 包装、未使用的兼容代码和导入。
- 主界面排序、右上角菜单、游戏内菜单、「键」按键设置及子界面统一美化。
- 新增递归导入文件夹，支持 MRP、JAR 和资源包 ZIP。
- 修复资源包 ZIP 中 STORE + 数据描述符条目无法导入的问题。
- 资源包导入增加合并 / 覆盖、导入 / 跳过 / 失败统计。
- 重做「导入资源包」双栏界面，与软件整体风格统一，并增加「返回主页」。
- 新增多个命名自定义按键布局、模板选择、重命名和删除。
- 新增「全键盘（数字在左）」内置布局：数字、`*`、`#` 在左，方向键和软键在右。
- 新增按键拖动、隐藏、整体大小、透明度、单个按键大小。
- 新增编辑栏「重置 / 撤回 / 应用」。
- 设置页与游戏内按键布局、透明度、重置操作保持同步。
- MRP 分辨率改为保存后提示重启游戏，避免运行中切换崩溃。
- J2ME 支持实时修改分辨率、方向和显示方式。
- J2ME 小分辨率字体自适应。
- 新增 J2ME 独立游戏参数页：长按 Java 游戏即可编辑分辨率、方向、显示方式、背景色、图形模式、FPS、字体、按键映射，无需启动游戏。
- 新增 128×128、128×160、132×176、176×220 分辨率预设（与 J2ME Loader 一致）。
- 修复老游戏读取 `os.name` 后按 Windows 长度截取字符串导致的崩溃（「天龙八部-杀神无双」）。
- 新增游戏内菜单 / 键盘按钮自动隐藏，默认 3 秒未点击这两个按钮后透明并禁用，按返回键恢复，可在设置中调整或关闭。
- 新增实体按键映射页面，支持方向键、OK、软键、接听 / 挂机、数字键和 * / #，映射对所有 MRP / Java 游戏生效。
- 新增 JAR 原始文件名搜索。
- 新增 JAR / MRP 真实图标解析与缓存。
- 新增完整备份 / 恢复。
- 关于页版本更新为 1.0.1。
- Release 移除应用自身调试日志，并由 R8 删除全部日志级别和 PrintStream 输出。

### 1.0.0（versionCode 1）

- 正式版发布。
- 全新品牌「双界模拟器」，包名 `com.mrpbox.emulator`。
- Unicorn ARM 指令级模拟，原生 JNI。
- 支持 Android 5.1 – Android 16/17。
- 四种 ABI。
- 每游戏独立参数：分辨率、方向、显示、加速、内存、按键、声音。
- MIDI / WAV / MP3 / AMR / M4A / FLAC / PCM 音频，IMA ADPCM 软解码。
- 游戏库、历史、直接运行、ZIP 备份恢复。
- PvZ 资源包导入与运行槽位映射。
- RGB565 帧缓冲、双缓冲、非阻塞取帧。
- 中文路径、长文件名、SAF 导入。

---

## 兼容性与注意事项

- 本项目只提供模拟器，不附带任何游戏。MRP / J2ME 游戏的版权归原作者和发行商所有。
- MRP 兼容性取决于游戏包本身。部分二次打包、修改过入口或使用固定内部堆的
  320×480 游戏，可能需要调高模拟器内存或在对应分辨率目录下运行。
- 同名 MIDlet 的多个 JAR 在导入时会按 J2ME 应用名合并/替换，建议保留需要的分辨率版本。
- J2ME M3G / Mascot Capsule 3D 库未打包，3D 游戏无法渲染。
- 资源包必须是未加密 ZIP；如果提示已存在，请选择「覆盖」重新解压。
- 修改 MRP 分辨率后需要重启游戏才能生效；J2ME 分辨率可实时生效。
- Android 11 及以上建议使用系统文件选择器授权目录；应用专属目录也可直接放置文件。

---

## 许可证与致谢

本项目使用 [Unicorn Engine](https://www.unicorn-engine.org/) 做 ARM 指令级模拟，并静态链接其 `libunicorn.a`，因此整体按 Unicorn Engine 的 **GNU General Public License v2.0（GPL-2.0）** 发布。完整协议见 [LICENSE](LICENSE)。

### 二次开发要求

> **二次开发即开源：** 分发或预装基于本项目的修改版时，必须以 GPL-2.0 公开**完整对应源码**，包括修改后的 Java / C / CMake / Gradle 代码、构建脚本、安装脚本和第三方声明。分发时只提供二进制、只公开部分代码、把核心逻辑封装成闭源库或插件，均不符合 GPL-2.0。

- 分发修改后的版本时，必须提供完整对应源码，或提供 GPL-2.0 允许的书面源码要约。
- 必须保留版权声明、许可证文本和免责声明，不得删除或隐藏。
- 修改过的文件必须显著标注修改内容与修改日期。
- 衍生作品必须整体按 GPL-2.0 授权，不得附加额外限制。
- 第三方组件（Unicorn Engine、J2ME-Loader、MicroEmulator、AndroidX 等）继续适用其各自许可证。
- 本项目不包含任何游戏；游戏版权归原作者和发行商所有。

> GPL-2.0 允许商业使用和收费分发，但分发二进制时必须提供完整对应源码，不能闭源分发修改版。GPL-2.0 不包含 AGPL 式的网络服务条款，SaaS 场景请自行评估。

### 联系方式

- **仓库：** <https://github.com/MrsEWE44/mrpbox-android-open>
- **QQ：** 2835219651

### 致谢

| 项目 | 远程仓库 | 说明 |
| --- | --- | --- |
| **Unicorn Engine** | [unicorn-engine/unicorn](https://github.com/unicorn-engine/unicorn) | ARM / Thumb 指令级模拟，GPL-2.0 |
| **vmrp / Mythroad** | [zengming00/vmrp](https://github.com/zengming00/vmrp) | MRP / Mythroad 运行时、字体与插件资源 |
| **J2ME-Loader** | [nikita36078/J2ME-Loader](https://github.com/nikita36078/J2ME-Loader) | J2ME 运行时 |
| **MicroEmulator** | [tisoft/microemu](https://github.com/tisoft/microemu) | J2ME API / 类库 |

- 感谢所有为 MRP 模拟、Unicorn 和 Android 原生开发做出贡献的开源项目。

> 本项目与任何商业游戏厂商无关；游戏名称、商标和版权归各自权利人所有。
