# EKA2L1 原生库补丁说明

`symbian/src/main/jniLibs/<abi>/libnative-lib.so` 由 [EKA2L1](https://github.com/EKA2L1/EKA2L1)
源码（master `d63807028`）配合 NDK 29 + CMake 3.22.1 构建。除下面列出的改动外，
没有修改其他源码。

## 1. 主仓库内的修改

见 `eka2l1-android-core.patch`（可直接 `git apply`）：

| 文件 | 修改 |
| --- | --- |
| `src/emu/services/src/window/classes/gctx.cpp` / `gctx.h` | 补齐缺失的图形上下文 opcode 25 `draw_round_rect`（用多边形填充圆角矩形），并在 u139 / u151m2 / curr 三张指令表注册。修复 `360宝盒` 左软键菜单背景透明。 |
| `src/emu/vfs/src/vfs.cpp` | `info->name` / `info->full_path` 为空时不再 `erase`，避免下载的文件名含中文时抛出 `std::out_of_range` 直接 abort。 |
| `src/external/CMakeLists.txt` | 新增 `EKA2L1_ENABLE_FFMPEG` 开关；FFmpeg / opencore-amr 缺失时跳过；`EKA2L1_CPU_DYNCOM_ONLY=ON` 时不再构建 Dynarmic。 |
| `src/emu/android/app/src/main/cpp/src/launcher.cpp` / `include/android/launcher.h` / `src/native-lib.cpp` | `launchApp` 返回启动是否成功（进程是否真的创建）。用于识别「安装包只注册了软件、主程序缺失」的下载器/在线安装包，直接提示而不是黑屏。 |
| `src/emu/package/src/sis_script_interpreter.cpp` | SIS 中 `op=run`（安装后运行）的文件原来被完全跳过，导致 `UC浏览器 8.09`、`安全管家 3.71` 的主程序不会被写入 `\sys\bin`，安装后启动黑屏。现在 run 类型文件与普通安装文件一样解包到目标路径（并保留 stub/越界检查日志）。 |
| `src/emu/services/src/msv/msv.cpp` | 未实现的 MsvServer opcode 现在以“不支持”完成请求，而不是让客户端永远等待。修复 `UC浏览器 8.09` 卡在启动初始化（它调用 opcode 0x22）。 |
| `src/emu/services/src/etel/line.cpp` / `common.h` / `subsess.h` | 实现 `RLine::GetCaps`（opcode 40），返回线路能力位。`安全管家 3.71` 启动服务时会反复查询线路能力，原来一直报未实现。 |
| `src/emu/services/src/sisregistry/sisregistry.cpp` + `src/emu/package/include/package/manager.h` / `src/manager.cpp` | 记录每个进程最近打开的 SIS 注册表条目。`安全管家 3.71` 的「软件管理 → 强力卸载」通过 AppArc 启动系统卸载器 `SWInstSvrUI.exe`，但该 UI 在 EKA2L1 中只显示空白窗口，卸载不会执行。 |
| `src/emu/services/src/loader/loader.cpp` | 当 `SWInstSvrUI.exe` 被启动且调用方刚查询过某个包的 SIS 注册表条目时，直接调用 `packages::uninstall_package` 完成卸载，并让这个空壳 UI 进程立即退出。这样 `安全管家` 的「强力卸载」可以真正删除软件（列表 9→8），不再卡在空白画面。 |
| `src/emu/android/app/src/main/cpp/src/state.cpp` | Android 默认日志级别由 `*:trace` 降为 `*:info`（保留各服务的单独设置），避免每一帧/每次绘制都写 logcat，减少手机上的 I/O 与格式化开销。 |
| `src/emu/services/src/fbs/font_atlas.cpp` / `include/services/fbs/font_atlas.h` + `src/emu/services/src/window/classes/gstore.cpp` | 字体图集原来按「字号 × 50」取宽度并上传整张图集，1080p 高缩放下会达到 5120×5120（约 100MB），而且每遇到一个新汉字就把整张图集复制进命令队列；32 位 x86 构建（API 25 模拟器）因此 `std::bad_alloc` 崩溃。现在图集宽度上限 2048（16MB），预打包字符从 Latin-1 缩减为可打印 ASCII，新增字符只上传刚光栅化的字形矩形，不再复制整张图集。 |

## 2. 子模块内的修改

这些目录在 EKA2L1 中是独立子模块，需要手动修改：

### `src/external/ffmpeg/CMakeLists.txt`

- 两处 `if(WIN32)` 改为 `if(CMAKE_HOST_WIN32)`：
  交叉编译 Android 时 `WIN32` 表示目标平台，导致 Windows 宿主上的
  `find_program(make)` 与 `export PATH="/usr/bin:$PATH"` 均不生效。
- x86 / x86_64 的 Android 构建追加
  `--disable-inline-asm --disable-x86asm`：lld 拒绝 FFmpeg 内联汇编为
  `ff_h264_cabac_tables` 等全局符号生成的 `R_X86_64_PC32` 重定位。

### `src/external/libuv/src/unix/fs.c`

- Android API < 24 时 `HAVE_PREADV` 强制为 0（bionic 到 API 24 才导出
  `preadv` / `pwritev`），并让 `__linux__` 的回退分支排除 Android。

### `src/external/libuv/src/unix/core.c`

- Android API < 24 时 `uv_os_get_group` 退回使用 `getgrgid`（`getgrgid_r`
  同样是 API 24 才导出）。

### `miniBAE` (`src/external/miniBAE/minibae/BAE_Source/...`)

- `Platform/BAEBuildOptions_Android.h`：`CPU_TYPE` 按
  `__arm__` / `__aarch64__` 与 x86 区分。
- `Common` 侧实际使用的
  `src/emu/drivers/include/drivers/audio/backend/minibae/machine/types.h`：
  增加 `EKA2L1_ARCH(X86)` → `kx86_64` 分支，否则 32 位 x86 构建报
  `CPU_TYPE not defined!`。

## 3. 构建参数

```text
-DANDROID_ABI=<arm64-v8a | armeabi-v7a | x86_64 | x86>
-DANDROID_PLATFORM=android-22
-DEKA2L1_BUILD_TOOLS=OFF -DEKA2L1_BUILD_TESTS=OFF
-DEKA2L1_BUILD_VULKAN_BACKEND=OFF
-DEKA2L1_ENABLE_FFMPEG=ON
-DEKA2L1_FFMPEG_BASH=<git-bash 路径>/usr/bin/bash.exe
-DEKA2L1_FFMPEG_MAKE=<make 路径>/make.exe
-DEKA2L1_FFMPEG_JOBS=8
-DEKA2L1_CPU_DYNCOM_ONLY=ON -DEKA2L1_ENABLE_SCRIPTING_ABILITY=OFF   # 仅 x86
-DFETCHCONTENT_SOURCE_DIR_LIBUV=<EKA2L1>/src/external/libuv
```

x86（32 位）使用 Dyncom 解释器：Dynarmic 不支持 32 位 x86 宿主，且仓库内没有
x86 版的 Luajit 预编译库，因此关闭脚本能力（不影响 SIS 安装与运行）。

构建完成后用 `llvm-strip --strip-unneeded` 处理 `libnative-lib.so` 再放入
`symbian/src/main/jniLibs/<abi>/`。
