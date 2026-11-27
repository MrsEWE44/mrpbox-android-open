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
[![EKA2L1](https://img.shields.io/badge/EKA2L1-S60v3_Core-6E4AFF?style=flat)](#塞班-s60-运行时eka2l1)
[![ABI](https://img.shields.io/badge/ABI-arm64--v8a_%7C_armeabi--v7a_%7C_x86__64_%7C_x86-3DDC84?style=flat&logo=android&logoColor=white)](#支持环境)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue)](LICENSE)
[![Version](https://img.shields.io/badge/Version-1.0.5-green)](#更新日志)

[![Stars](https://img.shields.io/github/stars/MrsEWE44/mrpbox-android-open?style=social)](https://github.com/MrsEWE44/mrpbox-android-open/stargazers)
[![Forks](https://img.shields.io/github/forks/MrsEWE44/mrpbox-android-open?style=social)](https://github.com/MrsEWE44/mrpbox-android-open/network/members)
[![Issues](https://img.shields.io/github/issues/MrsEWE44/mrpbox-android-open)](https://github.com/MrsEWE44/mrpbox-android-open/issues)
[![Pull Requests](https://img.shields.io/github/issues-pr/MrsEWE44/mrpbox-android-open)](https://github.com/MrsEWE44/mrpbox-android-open/pulls)
[![Views](https://hits.dwyl.com/MrsEWE44/mrpbox-android-open.svg?style=flat-square)](https://hits.dwyl.com/MrsEWE44/mrpbox-android-open)
[![Downloads](https://img.shields.io/github/downloads/MrsEWE44/mrpbox-android-open/total?style=social)](https://github.com/MrsEWE44/mrpbox-android-open/releases)
[![Release](https://img.shields.io/github/v/release/MrsEWE44/mrpbox-android-open)](https://github.com/MrsEWE44/mrpbox-android-open/releases)
[![Last Commit](https://img.shields.io/github/last-commit/MrsEWE44/mrpbox-android-open)](https://github.com/MrsEWE44/mrpbox-android-open/commits)
[![Contributors](https://img.shields.io/github/contributors/MrsEWE44/mrpbox-android-open)](https://github.com/MrsEWE44/mrpbox-android-open/graphs/contributors)

**在 Android 手机上同时运行经典冒泡（MRP / Mythroad）、Java（J2ME / JAR）与塞班 S60v3（SIS / SISX）游戏的多运行时模拟器。**

双界模拟器把多类老游戏放进同一个游戏库：MRP 游戏由 Unicorn Engine 做 ARM 指令级模拟，J2ME 游戏通过内置 J2ME 运行时启动，塞班 S60v3 软件和游戏由内置的 EKA2L1 核心运行。应用提供统一的导入、图标、搜索、排序、历史、按键、画面、声音、截图、备份与恢复功能。

- **当前版本：** 1.0.5（versionCode 8）
- **仓库：** <https://github.com/MrsEWE44/mrpbox-android-open>
- **联系 QQ：** 2835219651
- **构建 Release：** 配置好 `keystore.properties` 后执行 `gradlew :app:assembleRelease`，会按 ABI 拆分并额外生成通用包。
- **应用包名：** `com.mrpbox.emulator`
- **最低系统：** Android 5.1（API 22）
- **目标系统：** Android 16 / 17（targetSdk 37）
- **支持 ABI：** `arm64-v8a`、`armeabi-v7a`、`x86_64`、`x86`
  - 塞班（EKA2L1）核心四种 ABI 均已内置（`arm64-v8a` / `armeabi-v7a` / `x86_64` / `x86`），x86 模拟器上也可以运行 SIS 软件。

> 本项目只提供模拟器，不包含任何商业游戏。游戏版权归原作者和发行商所有。

---

## 界面预览

### 游戏库与整理（MRP / JAR / 塞班）

| 游戏库 | 历史记录 |
| --- | --- |
| <img src="docs/screenshots/01-main.png" width="320" alt="游戏库（冒泡 / JAVA / S60）" /> | <img src="docs/screenshots/02-history.png" width="320" alt="历史记录" /> |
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

### 塞班（S60v3）软件与游戏

| 塞班系统设置 | SISX 软件管理 |
| --- | --- |
| <img src="docs/screenshots/26-symbian-settings.png" width="320" alt="设置-塞班系统" /> | <img src="docs/screenshots/29-symbian-software.png" width="320" alt="SISX 软件管理" /> |
| **SIS / SISX 游戏画面** | **塞班游戏菜单** |
| <img src="docs/screenshots/27-symbian-game.png" width="320" alt="SIS / SISX 游戏画面" /> | <img src="docs/screenshots/28-symbian-game-menu.png" width="320" alt="塞班游戏菜单" /> |

---

## 主要功能

### 统一的游戏库

- MRP、JAR 与塞班软件在同一个列表中显示，用「冒泡」「JAVA」「S60」标签区分。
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
- 导入单个或多个 `.sis` / `.sisx` 塞班软件与游戏（需要先安装 5320 固件）。
- 递归导入整个文件夹，包括所有子文件夹：
  - `.mrp`
  - `.jar`
  - `.sis` / `.sisx`
  - `.zip` 资源包（与同名 / 同前缀 MRP 配套）
- 直接运行：从任意目录选择 MRP 或 JAR 立即运行，不复制到游戏库。
- 导入前会检查文件：
  - MRP 必须包含有效的 `MRPG` 文件头；
  - JAR 必须是有效 ZIP，并包含 J2ME 清单和 MIDlet 信息；
  - SIS / SISX 必须是有效的塞班安装包；
  - 资源包必须是未加密的普通 ZIP。
- 导入完成后会显示 MRP、JAR、塞班 SIS、资源包的成功数量和失败文件清单，不再出现含糊的「导入 0 个文件」。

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
- 兼容 `MANIFEST.MF` 带 UTF-8 BOM 的 JAR（例如「风月情侠」），不会再被误判为无效文件。
- 长按 Java 游戏可删除整个转换目录并清理数据库记录，存档与参数保留。
- 游戏内「退出游戏」会销毁 MIDlet 并结束运行进程，退出模拟器后也不会遗留 Java 游戏进程。
- 「重新运行」会在新进程中重新启动游戏，旧运行线程不会残留。
- 长按 Java 游戏选择「游戏参数」，可直接编辑当前游戏的分辨率、方向、显示方式、背景色、图形模式、FPS、字体、按键映射等，不需要先启动游戏。
- 修复部分老游戏读取 `os.name` 后按 Windows 长度截取字符串导致的崩溃（例如「天龙八部-杀神无双」）。
- 音频通过 Android `MediaPlayer` 播放，支持 IMA ADPCM WAV 软解码。
- 每个 JAR 使用独立配置，设置页修改会同步到已安装的 Java 游戏。
- J2ME 模块已精简：移除 J2ME-Loader 自带的游戏库、配置、备份、按键映射、文件选择器等未使用界面，只保留 MicroActivity 运行时、配置管理和 JAR 安装转换；游戏参数统一使用本应用的参数页。
- 已打包 JSR-184 M3G 原生 3D 库（`libjavam3g` + `libc++_shared`），支持《Galaxy on Fire 2》等 M3G 3D 游戏；Mascot Capsule 原生库仍未打包。

### 塞班 S60 运行时（EKA2L1）

- 内置 EKA2L1 塞班模拟核心（`libnative-lib.so`），支持安装标准 `.sis` / `.sisx` 软件和游戏。
- 塞班游戏画面与 MRP / J2ME 使用同一套界面：右上角「≡」菜单和「键」按钮、自动隐藏、同一套虚拟按键（左软键 / 右软键 / OK / 接听 / 挂机 / 方向 / 数字）。
- 游戏内菜单提供：截图、画面设置（拉伸 / 适应 / 原始）、画面缩放、屏幕方向、按键布局、按键振动、重新运行、退出游戏。
- 设置页新增「塞班系统」分组：
  - 设备固件（当前为诺基亚 5320）
  - 画面设置、画面缩放、屏幕方向
  - 按键布局（与 MRP / J2ME 共用）
  - 按键振动、触摸屏输入
  - **显示固件自带的软件和游戏**：打开后 5320 内置的 Zip 管理器、Quickoffice、内置游戏等也会出现在游戏库
  - 恢复塞班默认参数
- 内置中文回退字体（`DroidSansFallback.ttf`，Apache 2.0），首次运行自动安装到 `data/fonts/`，修复部分 S60v3 固件字体缺少汉字时标题、软键出现的「口口」方块。
- 导入入口：「导入游戏 → 安装塞班 SIS / SISX 软件或游戏」，可一次选择多个安装包。
- 也支持在文件管理器中用「打开方式 → 双界模拟器」直接安装 `.sis` / `.sisx`。
- 安装完成后，软件会以 **S60** 徽章出现在游戏库中，和 MRP、J2ME 游戏一起搜索、排序、查看详情。
- 塞班系统只在启动时读取软件列表，因此每次安装 SIS 后应用会自动提示重启一次；重启后新软件会出现在游戏库，之前选择的安装包会自动继续安装（多个安装包会合并处理）。
- 首次安装固件后同样需要重启一次，应用会自动继续安装刚才选择的 SIS 软件。
- 长按塞班软件可卸载，安装包和数据会一并移除；点击即可启动塞班模拟器。
- 首次运行需要 5320 固件（`5320.ROM` + `5320.RPKG`）。应用会自动在以下位置查找：
  - `Android/data/com.mrpbox.emulator/files/firmware/`
  - `sisrom/5320/`
  - `Download/sisrom/5320/`
  - `sisrom/`、`Download/sisrom/`、`Download/firmware/`、`EKA2L1/firmware/`、`Download/`
- 找不到固件时，安装界面会提示并允许直接选择存放固件的文件夹，应用会自动复制并安装。
- 设备型号固定为诺基亚 5320（S60v3 FP2），固件只安装一次，之后安装 SIS 会自动复用。
- 塞班软件列表与 UID 缓存在 `files/symbian_apps.json`，扫描游戏库时不需要启动原生核心，启动速度不受影响。
- 由于 EKA2L1 的兼容性限制，个别依赖内核驱动（LDD）的实时保护服务无法启动（例如安全管家的「实时保护」会显示“服务暂停中”）；但软件管理、通讯卫士、系统优化、一键体检等界面和「强力卸载」都可以正常使用。S60 原生游戏（塔防陷阱、LoL 等）和天天动听、X-plore、360 宝盒、UC 浏览器等软件可正常运行。
- 安全管家、UC 浏览器这类老软件在首次启动时可能停留在空白页或向导，应用会在约 20 秒后弹出「没有检测到画面」提示，可直接重新运行或退出，不再只显示黑屏。
- 切换 32 位 / 64 位 APK 时，塞班核心的 MTM 注册表格式不同，应用会自动清理一次旧文件，避免核心启动崩溃。

### 处理器架构支持

| ABI | MRP | J2ME | 塞班 S60 |
| --- | --- | --- | --- |
| `arm64-v8a` | ✅ | ✅ | ✅ 完整支持 |
| `armeabi-v7a` | ✅ | ✅ | ✅ 完整支持（32 位核心） |
| `x86_64` | ✅ | ✅ | ✅ 完整支持（Dynarmic） |
| `x86` | ✅ | ✅ | ✅ 完整支持（Dyncom 解释器，无脚本；已在 API 25 x86 镜像验证） |

- 塞班核心（EKA2L1）四种 ABI 均已内置；x86 使用 Dyncom 解释器（不启用 JIT 与 Lua 脚本），速度低于 ARM 设备但功能完整。
- 在 Android 16 等 64 位系统上安装 32 位 APK 时，系统可能额外弹出“此应用与最新版 Android 不兼容”的警告，这是系统对 32 位应用的限制，忽略即可。
- 已在小米 6（arm64/armv7）、x86_64 模拟器（API 31，OpenGL ES 3.0）上验证：MRP 的 `helloworld`、J2ME 手机 QQ 均可运行；塞班固件安装、SIS 安装以及 `360宝盒` 中文界面在 x86_64 下均正常。
- 塞班核心需要 OpenGL ES 3.0。API 25 x86 镜像默认只暴露 ES 2.0，需要让模拟器打开动态 GLES 版本：在模拟器的用户目录（本机为 `E:\devel\androidstudio\avd\.android\advancedFeatures.ini`）写入 `GLESDynamicVersion = on`，或在启动参数中加 `-feature GLESDynamicVersion`。这样模拟器会按宿主 GPU 暴露 ES 3.x（本机 NVIDIA 显卡为 ES 3.1）。应用也会直接创建临时 ES3 上下文检测真实驱动，不再只依赖系统属性。
- x86（32 位）在 API 25 镜像上已验证：塞班固件安装、SIS 安装、安全管家功能网格与「软件管理」列表均可正常运行；字体图集已针对 32 位进程做了上限和增量上传，不再出现 `std::bad_alloc`。
- 性能建议：`config.yml` 的 `screen-buffer-sync` 在 EKA2 上保持 `off`/`preferred`（默认值）。设为 `on` 会每帧从 GPU 回读整屏（`glReadPixels`），明显拖慢塞班软件；只有在需要读取访客帧缓冲的少数场景才需要打开。
- `360宝盒 v3 2.9.81` 在 5320 固件上中文显示正常（软件 / 游戏 / 管理 / 下载 / 新品推荐等均无乱码）。
- EKA2L1 采用 GPLv3 许可证，详见 `symbian/` 目录与上游项目说明。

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
   - 选择「导入 MRP 文件」、「导入 JAR 游戏」或「导入塞班 SIS / SISX」；
   - 或选择「导入文件夹」，递归导入整个游戏目录（MRP、JAR、SIS/SISX 和资源包 ZIP）。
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

### 环境

- Android Studio（支持 AGP **9.1.0**）
- Android Gradle Plugin **9.1.0**
- Gradle **9.3.1**
- JDK **21** 或更高（推荐 Android Studio JBR 21 或 JDK 25）
- Android SDK Platform 37
- Android NDK **29.0.14033849**（由根项目 `ext.NDK_VERSION` 统一管理，app / j2me 共用）
- CMake **3.22.1**

### 用 Android Studio 打开

1. 直接用 Android Studio 打开 `mrpbox-android-open` 目录。
2. Gradle JDK 选择 Android Studio 自带的 JBR 21，或本机 JDK 21+。
3. Sync 完成后应看到 `app`、`j2me`、`dexlib`、`symbian` 四个模块。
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

生成目录（按 ABI 拆分并附带通用包）：

```text
app/build/outputs/apk/debug/mrpBox_<versionName>_debug_arm64-v8a.apk
app/build/outputs/apk/debug/mrpBox_<versionName>_debug_armeabi-v7a.apk
app/build/outputs/apk/debug/mrpBox_<versionName>_debug_x86_64.apk
app/build/outputs/apk/debug/mrpBox_<versionName>_debug_x86.apk
app/build/outputs/apk/debug/mrpBox_<versionName>_debug_universal.apk
app/build/outputs/apk/release/mrpBox_<versionName>_release_arm64-v8a.apk
app/build/outputs/apk/release/mrpBox_<versionName>_release_armeabi-v7a.apk
app/build/outputs/apk/release/mrpBox_<versionName>_release_x86_64.apk
app/build/outputs/apk/release/mrpBox_<versionName>_release_x86.apk
app/build/outputs/apk/release/mrpBox_<versionName>_release_universal.apk
```

> 原生库（`.so`）在 APK 内压缩存放，安装时由系统解压，因此单个 ABI 的安装包约 20MB，通用包约 53MB。

> **View 徽章：** 使用 hits.dwyl.com 统计 README 访问量，无需额外配置。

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
├── LICENSE
├── .gitignore
├── docs/
│   └── screenshots/            # 本 README 使用的手机截图
├── build.gradle
├── settings.gradle
├── gradle/
├── j2me/                       # J2ME / JAR 运行时
├── dexlib/                     # JAR -> DEX 转换
├── symbian/                    # 塞班 S60v3 / EKA2L1 运行时
│   └── src/main/jniLibs/       # 四个 ABI 的 libnative-lib.so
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

J2ME 与塞班运行时分别通过 `j2me/`、`symbian/` 两个模块接入：J2ME 模块负责 DEX 转换与 MicroActivity，塞班模块打包 EKA2L1 的 `libnative-lib.so` 和 Java 层，由 `MainActivity` 统一调度。

### 主要模块

| 模块 | 作用 |
| --- | --- |
| `MainActivity` | 游戏库、搜索、排序、历史、导入、直接运行、设置入口 |
| `EmulatorActivity` | MRP 画面、游戏菜单、参数应用、按键与 FPS |
| `J2meGameActivity` | J2ME 画面、游戏菜单、更多设置、实时分辨率 |
| `J2meConfigActivity` | J2ME 游戏独立参数页：分辨率、方向、显示、字体、按键、图形模式 |
| `SymbianManager` | EKA2L1 初始化、5320 固件安装、SIS 安装、图标与启动 |
| `SymbianGameActivity` | 塞班游戏画面、浮动菜单、共用虚拟按键、截图与退出 |
| `SymbianSettings` | 塞班画面 / 方向 / 按键 / 固件 / 内置软件开关 |
| `SymbianStore` | 已安装塞班软件列表缓存（UID / 名称 / 导入文件） |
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
├── symbian_apps.json          # 已安装塞班软件列表（UID / 名称 / 图标）
└── game_history.json          # 游戏历史记录
```

塞班运行时的数据位于应用外部目录（无需存储权限）：

```text
Android/data/com.mrpbox.emulator/files/
├── firmware/                  # 5320.ROM / 5320.RPKG
└── ...                        # EKA2L1 设备、已安装软件、补丁与脚本、每应用配置
```

MRP、J2ME 与塞班的数据、配置和核心文件分别存放，互不覆盖。

---

## 更新日志

### 1.0.5（versionCode 8）

- 合并 EKA2L1 塞班模拟核心，新增塞班 S60v3 运行时：支持安装并运行 `.sis` / `.sisx` 软件和游戏。
- 游戏库新增 **S60** 徽章，塞班软件与 MRP、J2ME 游戏统一显示、搜索、排序和查看详情。
- 塞班游戏画面改为与 MRP / J2ME 相同的样式：右上角「≡」/「键」浮动按钮、同一套虚拟按键、滑出式游戏菜单，并支持画面设置、缩放、方向、按键布局、截图、重新运行和退出。
- 设置页新增「塞班系统」分组，可设置设备固件、画面方式、缩放、方向、按键、振动、触摸输入，并可将这些参数恢复默认。
- 新增「显示固件自带的软件和游戏」开关；打开后 5320 固件内置的应用和游戏也会出现在游戏库。
- 内置中文回退字体，修复部分固件字体缺少汉字时出现的「口口」方块。
- 新增空白画面检测：塞班软件长时间不绘制内容时弹出提示，可重新运行或退出，不再停留在纯黑屏。
- 兼容 32 位 / 64 位切换：自动清理架构相关的 MTM 注册表，避免 EKA2L1 核心启动崩溃。
- 塞班核心改为从 EKA2L1 源码构建，并修复两个上游问题：`360宝盒` 左软键弹出的菜单背景透明（补上缺失的 `draw_round_rect` 绘图指令），以及下载文件名含中文时 VFS 抛 `std::out_of_range` 导致崩溃。
- 塞班核心重新启用 FFmpeg（MP3 / AAC / AMR / WMA 等解码），恢复音乐与游戏音效。
- 验证 ABI：`arm64-v8a`、`armeabi-v7a`、`x86_64` 均可运行完整塞班；`x86` 使用 Dyncom 解释器（无 JIT / 脚本），并新增 OpenGL ES 3.0 检测，只有 ES 2.0 的设备或模拟器会给出提示而不是崩溃。
- 新增「安装塞班 SIS / SISX」导入入口，支持多选；也可从文件管理器用「打开方式」直接安装。
- 设置页「游戏与文件」分组同步新增「导入塞班 SIS / SISX」入口；「导入文件夹」现在也会递归导入文件夹里的 `.sis` / `.sisx`。
- 切换数据目录时会把 J2ME（`j2me/`）和塞班（`symbian/`）数据一起移动到新目录，并在重启后生效；备份与恢复同样包含 J2ME 和塞班数据。
- 塞班画面改为顶部对齐（与 MRP / J2ME 默认显示方式一致），修复在 x86_64 / x86 等高分屏上画面上下留黑边的问题。
- 启动塞班软件时先检查安装包是否包含主程序：如果安装包只注册了软件、实际没有可执行文件，会立即提示「该安装包没有包含可执行的主程序」，不再停留在纯黑屏。
- 修复 SIS/SISX 安装遗漏 “run” 类型文件的问题：`UC浏览器 8.09`、`安全管家 3.71` 的主程序在安装包中标记为安装后运行（`op=run`），旧逻辑会直接跳过，导致安装后缺少 exe、启动黑屏；现在这类文件也会解包到目标路径，两个软件均可在 arm64 / armv7 / x86_64 上正常启动。
- 修复 UC 浏览器卡在“初始化中”：其启动阶段调用了未实现的 MsvServer opcode 0x22，旧实现不回复请求导致界面卡死；现在未实现的 opcode 统一返回“不支持”，UC 可继续进入向导，选择接入点 **Host network** 后可正常打开浏览器主界面。
- 实现 `RLine::GetCaps`（ETel 线路能力查询），安全管家启动保护服务时不再反复报 “Unimplemented etel subsession opcode 40”。
- 修复安全管家「软件管理」中无法卸载软件：它的「强力卸载」会启动系统卸载器 `SWInstSvrUI.exe`，而该界面在 EKA2L1 中只显示空白窗口、软件不会被删除。现在核心会记录应用刚查询过的 SIS 注册表条目，在 `SWInstSvrUI` 启动时直接完成卸载并让空壳进程退出；卸载后软件列表会从 9 个减少到 8 个，返回游戏库时也会自动移除已卸载的软件。
- Android 端默认日志级别由 `*:trace` 降为 `*:info`（保留各服务的单独级别），减少绘制/运行过程中写 logcat 的开销，提升塞班软件运行流畅度。
- 修复 API 25 x86 镜像无法启动塞班核心：该镜像默认只暴露 OpenGL ES 2.0，而 EKA2L1 需要 ES3 上下文。现在应用会先读 `ro.opengles.version`，再直接创建一个临时 ES3 上下文来检测真实驱动；同时模拟器配置中已打开 `GLESDynamicVersion = on`（见下文「在 API 25 模拟器上运行」），API 25 x86 镜像可借用宿主 GPU 暴露 ES3.1。
- 修复 32 位 x86 上安全管家打开「软件管理」时 `std::bad_alloc` 崩溃：高缩放下字体图集会达到 5120×5120（约 100MB），且每个新汉字都会把整张图集复制进命令队列。现在图集上限 2048×2048，新增字形只上传对应矩形，32 位进程不再耗尽地址空间。
- 已用本机模拟服务器验证塞班访客联网：通过 `config.yml` 的 `hosts` 覆盖把 `boxv2.m.360.cn` 指向电脑上的 HTTP 服务，360宝盒刷新时可正常解析、连接并发出真实 HTTP 请求（带 Range/User-Agent 等 EA 平台请求头）。
- 塞班游戏界面启动时会申请摄像头、麦克风权限（旧版塞班软件拍照 / 录音需要），并支持在运行时按需申请定位权限；权限被拒绝时对应功能不可用，但模拟器本身不受影响。
- 内置 5320 固件安装引导：自动扫描常见固件目录，或直接选择固件文件夹；固件只需安装一次。
- 长按塞班软件可卸载，同时移除 EKA2L1 中的安装数据。
- 安装或卸载后自动重启一次以刷新塞班软件列表，之前选择的安装包会自动继续安装。
- 塞班软件列表缓存到本地，正常启动游戏库时不会启动原生核心，不影响原有启动速度。
- 版本号更新为 1.0.5（versionCode 8）。

---

## 兼容性与注意事项

- 本项目只提供模拟器，不附带任何游戏。MRP / J2ME 游戏的版权归原作者和发行商所有。
- MRP 兼容性取决于游戏包本身。部分二次打包、修改过入口或使用固定内部堆的
  320×480 游戏，可能需要调高模拟器内存或在对应分辨率目录下运行。
- 同名 MIDlet 的多个 JAR 在导入时会按 J2ME 应用名合并/替换，建议保留需要的分辨率版本。
- J2ME M3G（JSR-184）3D 已支持；Mascot Capsule 3D 库未打包，使用 Mascot Capsule 的游戏无法渲染。
- 资源包必须是未加密 ZIP；如果提示已存在，请选择「覆盖」重新解压。
- 修改 MRP 分辨率后需要重启游戏才能生效；J2ME 分辨率可实时生效。
- Android 11 及以上建议使用系统文件选择器授权目录；应用专属目录也可直接放置文件。

---

## 许可证与致谢

- 本项目使用 **GNU General Public License v3.0**，见 [LICENSE](LICENSE)。
- ARM 模拟基于 [Unicorn Engine](https://www.unicorn-engine.org/)。
- MRP / Mythroad 运行时与字体、插件资源来自 Mythroad 兼容运行时。
- J2ME 运行时基于 J2ME-Loader / MicroEmulator 等开源项目。
- 感谢所有为 MRP 模拟、Unicorn 和 Android 原生开发做出贡献的开源项目。

> 本项目与任何商业游戏厂商无关；游戏名称、商标和版权归各自权利人所有。
