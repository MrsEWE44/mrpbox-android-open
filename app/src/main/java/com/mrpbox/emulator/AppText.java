package com.mrpbox.emulator;

/**
 * 统一文字管理类。
 *
 * <p>界面上出现的完整文案集中在这里，按功能分组，修改文案时只需要改这一处。
 * 由多段文字拼接的“胶水”片段（例如冒号、单位、引号）仍保留在调用处。</p>
 */
public final class AppText {
    private AppText() {
    }

    // ---------------------------------------------------------------- 通用

    public static final String OK = "确定";
    public static final String CANCEL = "取消";
    public static final String CLOSE = "关闭";
    public static final String RESET = "重置";
    public static final String DELETE = "删除";
    public static final String APPLY = "应用";
    public static final String GOT_IT = "知道了";
    public static final String LATER = "稍后";
    public static final String RESTART_NOW = "立即重启";
    public static final String RESTORE_DEFAULT = "恢复默认";
    public static final String COPY_ERROR = "复制错误信息";
    public static final String ON = "开";
    public static final String OFF = "关";
    public static final String NONE = "无";
    public static final String MORE = "更多";
    public static final String BACK = "返回";
    public static final String CUSTOM = "自定义";
    public static final String UNKNOWN = "未知";
    public static final String UNKNOWN_ERROR = "未知错误";
    public static final String EXIT = "退出";
    public static final String RUN = "运行";
    public static final String REFRESH = "刷新";
    public static final String SORT = "排序";
    public static final String DETAILS = "详情";
    public static final String CLEAR = "清除";
    public static final String RESTORE = "恢复";
    public static final String NOT_PROVIDED = "未提供";

    // 供各共享组件直接引用的常用文案
    public static final String GAME_MENU = "游戏菜单";
    public static final String KEYPAD_SETTINGS = "按键设置";
    public static final String KEYPAD_SUBTITLE = "调整虚拟按键的布局、大小和透明度";
    public static final String CHOOSE_LAYOUT = "选择按键布局";
    public static final String EDIT_CUSTOM_LAYOUT = "编辑自定义布局";
    public static final String KEYPAD_SCALE = "按键大小（自定义）";
    public static final String KEYPAD_OPACITY = "键盘透明度";
    public static final String SAVE_LAYOUT = "保存当前布局";
    public static final String RESET_LAYOUT = "重置当前布局";
    public static final String SINGLE_KEY_SCALE = "单个按键大小";
    public static final String SINGLE_KEY_SCALE_NOTE = "只会改变这一个按键，其他按键保持不变。";
    public static final String ERROR_TITLE = "应用出现异常";
    public static final String ERROR_SUBTITLE = "复制完整错误信息后反馈给开发者";
    public static final String ERROR_HINT = "完整错误信息如下，可截图或复制后反馈";
    public static final String ERROR_COPIED = "已复制到剪贴板";
    public static final String SCREENSHOT = "截图";
    public static final String GAME_RUNTIME_ERROR = "游戏运行错误";
    public static final String IMPORT_RESOURCE = "导入资源包";
    public static final String IMPORT_FAILED = "导入失败";
    public static final String OPERATION_FAILED = "操作失败";
    public static final String IMPORT_MRP = "导入 MRP 文件";
    public static final String IMPORT_JAR = "导入 JAR 游戏";
    public static final String IMPORT_GAME = "导入游戏";
    public static final String SETTINGS = "设置";
    public static final String RUN_GAME = "运行游戏";
    public static final String GAME_PARAMS = "游戏参数";
    public static final String HIDDEN = "隐藏";
    public static final String FULL_KEYBOARD = "全键盘";
    public static final String FULL_KEYBOARD_SWAPPED = "全键盘（数字在左）";
    public static final String SIMPLE_KEYBOARD = "精简（PSP 风格）";
    public static final String T9_KEYBOARD = "T9 键盘";
    public static final String CUSTOM_LAYOUT = "自定义布局";
    public static final String NEW_CUSTOM_LAYOUT = "＋ 新建自定义布局…";
    public static final String MANAGE_CUSTOM_LAYOUT = "管理自定义布局…";
    public static final String LAYOUT_NAME = "布局名称";
    public static final String CHOOSE_TEMPLATE = "选择按键模板";
    public static final String TEMPLATE_FULL = "全键盘模板";
    public static final String TEMPLATE_FULL_SWAPPED = "全键盘（数字在左）模板";
    public static final String TEMPLATE_SIMPLE = "精简（PSP 风格）模板";
    public static final String TEMPLATE_T9 = "T9 键盘模板";
    public static final String LAYOUT_NOTE = "内置布局和命名自定义布局可在设置页和游戏内共用";

    // ---------------------------------------------------------------- 拼接片段

    /** 由多段文字拼接时使用的固定片段。 */
    public static final class Glue {
        private Glue() {
        }

        public static final String CREATE_DIR_FAILED = "无法创建目录: ";
        public static final String CUSTOM_PREFIX = "自定义：";
        public static final String DISPLAY_PREFIX = "画面：";
        public static final String ORIENTATION_PREFIX = "屏幕方向：";
        public static final String SPEED_PREFIX = "游戏速度：";
        public static final String COUNT_SUFFIX = " 个";
        public static final String PARAM_PREFIX = "参数 ";
        public static final String MINUTE_SUFFIX = " 分钟";
        public static final String HOUR_SUFFIX = " 小时";
        public static final String HOUR_SPACE_SUFFIX = " 小时 ";
        public static final String MRP_PARSE_FAILED_PREFIX = "无法解析 MRP 信息 · ";
        public static final String TIMES_SUFFIX = " 次";
        public static final String NOT_FOUND_PREFIX = "找不到 “";
        public static final String CONFIRM_DELETE_PREFIX = "确定删除 “";
        public static final String READ_FAILED_PREFIX = "（读取失败：";
        public static final String FILES_COUNT_PREFIX = " 个文件，";
        public static final String WIDTH_RANGE_PREFIX = "宽度和高度范围为 ";
        public static final String PIXEL_SUFFIX = " 像素";
        public static final String MEMORY_SET_PREFIX = "内存已设为 ";
        public static final String IMPORT_FOLDER = "导入文件夹（MRP + JAR + SIS + ZIP）";
        public static final String DIRECT_RUN_GAME = "直接运行游戏";
    }

    // ---------------------------------------------------------------- 选项标签

    public static final class Options {
        private Options() {
        }

        public static final String FIT_TOP = "适应屏幕（顶部对齐）";
        public static final String FIT_CENTER = "适应屏幕（居中）";
        public static final String STRETCH = "拉伸填满";
        public static final String CROP = "裁剪填满";
        public static final String PORTRAIT = "竖屏";
        public static final String LANDSCAPE = "横屏";
        public static final String AUTO_ROTATE = "自动旋转";
        public static final String SMALL = "小";
        public static final String LARGE = "大";
        public static final String UNLIMITED = "无限制";
        public static final String AUTO_FONT = "自动（按分辨率）";
        public static final String DEFAULT_PARAMS = "默认参数";
        public static final String MRP = "冒泡";
        public static final String DEVICE_NOKIA_E62 = "诺基亚 E62";
        public static final String DEVICE_SIEMENS = "西门子";
        public static final String DEVICE_MOTOROLA = "摩托罗拉";
        public static final String SCANNING_GAMES = "正在扫描游戏…";
        public static final String IMPORT_GAME_ACTION = "＋ 导入游戏";
        public static final String DIRECT_RUN_ACTION = "▶ 直接运行";
        public static final String GO_AUTH = "去授权";
        public static final String VIEW_DETAILS = "查看详情";
        public static final String REMOVE_FROM_HISTORY = "从历史记录移除";
        public static final String DISPLAY = "画面";
        public static final String SHOW_FPS = "显示 FPS";
        public static final String RESET_KEYPAD_LAYOUT = "重置当前按键布局";
        public static final String SCALE_WHOLE_LAYOUT = "整体缩放当前自定义布局";
        public static final String JAR_START_FAILED = "无法启动 JAR 游戏：";
        public static final String IMPORT_CACHE_FAILED = "无法创建导入缓存目录";
        public static final String WIDTH = "宽度";
        public static final String HEIGHT = "高度";
        public static final String CUSTOM_RESOLUTION = "自定义分辨率";
        public static final String RESOLUTION_INPUT_HINT = "输入宽度和高度后应用";
        public static final String RESOLUTION_OUT_OF_RANGE = "分辨率超出允许范围";
        public static final String RESOLUTION_HINT = "选择游戏原生渲染尺寸；大画面游戏请选择对应预设";
        public static final String CLEAR_HISTORY = "清除使用历史";
        public static final String ABOUT_APP = "关于 双界模拟器";
        public static final String SETTINGS_SUBTITLE = "让模拟器更符合你的习惯";
        public static final String SECTION_GAMES_FILES = "游戏与文件";
        public static final String IMPORT_MRP_DESC = "从系统文件选择器选择一个或多个 .mrp";
        public static final String IMPORT_JAR_DESC = "从系统文件选择器选择一个或多个 .jar";
        public static final String IMPORT_FOLDER_DESC =
                "递归扫描文件夹及所有子文件夹，导入其中的 MRP、JAR、塞班 SIS / SISX 和同名资源包 ZIP";
        public static final String DIRECT_RUN_DESC = "选择 MRP 或 JAR 文件直接运行，不复制到游戏库";
        public static final String NO_PERMISSION = "未获得文件访问权限";
        public static final String DIR_UNAVAILABLE = "目录不可用";
        public static final String MRP_MOVED = "MRP 文件不存在，可能已被移动或删除";
        public static final String BACK_TWICE = "再按一次返回键退出模拟器";
        public static final String RESTORE_DEFAULT_PARAMS = "恢复默认参数";
    }

    // ---------------------------------------------------------------- 主题

    public static final String THEME = "主题颜色";
    public static final String THEME_LIGHT = "浅色主题";
    public static final String THEME_DARK = "深色主题";
    public static final String THEME_SYSTEM = "跟随系统";
    public static final String THEME_LIGHT_SHORT = "浅色";
    public static final String THEME_DARK_SHORT = "深色";
    public static final String THEME_DIALOG_SUBTITLE =
            "“跟随系统”会在 Android 10 及以上根据系统深色模式自动切换；旧版本系统使用浅色";

    // ---------------------------------------------------------------- 主界面 / 游戏库

    public static final class Main {
        private Main() {
        }

        public static final String APP_NAME = "双界模拟器";
        public static final String APP_TAGLINE = "MRP + J2ME + 塞班 游戏盒";
        public static final String GAME_LIBRARY = "游戏库";
        public static final String HISTORY = "历史记录";
        public static final String SEARCH_GAME = "搜索游戏";
        public static final String SEARCH_HINT = "搜索游戏名或文件名";
        public static final String REFRESHING_LIBRARY = "正在刷新游戏库…";
        public static final String REFRESHING = "正在刷新游戏库";
        public static final String NO_MATCH = "没有找到匹配的游戏";
        public static final String NO_MATCH_HINT = "换个关键词试试，可以搜索游戏名或文件名。";
        public static final String EMPTY_LIBRARY = "游戏库是空的";
        public static final String EMPTY_LIBRARY_HINT = "导入 MRP 或 JAR 游戏，开始你的经典游戏之旅。";
        public static final String NO_HISTORY = "还没有运行记录";
        public static final String NO_HISTORY_HINT =
                "运行任意 MRP 或 Java 游戏后，这里会显示游戏信息、运行次数和累计时长。";
        public static final String GO_LIBRARY = "去游戏库";
        public static final String RECENT = "最近运行";
        public static final String EXTERNAL = "外部";
        public static final String INTERNAL = "内部";
        public static final String LIBRARY_ACTIONS = "游戏库操作";
        public static final String RUN_FROM_FILE = "从文件直接运行…";
        public static final String CHOOSE_GAME = "选择要启动的游戏";
        public static final String DATA_PERMISSION_TITLE = "数据目录需要权限";
        public static final String DATA_PERMISSION_MSG = "否则游戏将无法读取运行数据。";
        public static final String USE_INTERNAL_STORAGE = "使用内部存储";
        public static final String SORT_TITLE = "游戏排序";
        public static final String REFRESH_LIBRARY = "刷新游戏库";
        public static final String CLEAR_SEARCH = "清除搜索";
        public static final String REMOVED_FROM_HISTORY = "已从历史记录移除";
        public static final String VERSION = "版本";
        public static final String VENDOR = "厂商";
        public static final String AUTHOR = "作者";
        public static final String PARAM_RESOLUTION = "参数分辨率";
        public static final String PARAM_ORIENTATION = "参数方向";
        public static final String PARAM_KEYPAD = "参数按键";
        public static final String NOT_CREATED_YET = "尚未创建（首次运行时自动生成）";
        public static final String MODIFIED_TIME = "修改时间";
        public static final String FILE_PATH = "文件路径";
        public static final String LAST_RUN = "上次运行";
        public static final String RUN_COUNT = "运行次数";
        public static final String TOTAL_TIME = "累计时长";
        public static final String GAME_INTRO = "游戏简介";
        public static final String GAME_DETAILS = "游戏详情";
        public static final String FILE_MISSING = "文件不存在";
        public static final String DELETE_RECORD = "删除记录";
        public static final String HISTORY_DELETED = "已删除历史记录";
        public static final String DELETE_MRP = "删除 MRP";
        public static final String DELETE_GAME = "删除游戏";
        public static final String SAVES_KEPT = "游戏存档不会被删除。";
        public static final String DELETE_FAILED = "删除失败";
        public static final String EXIT_APP_CONFIRM = "确定退出双界模拟器吗？";
        public static final String MRP_NOT_FOUND = "MRP 文件不存在";
        public static final String PREPARE_MRP_FAILED = "无法准备 MRP 文件";
        public static final String INVALID_HISTORY_RECORD =
                "该记录不是有效的 MRP 游戏，已从历史中移除";
        public static final String GAME_NAME = "游戏名称";
        public static final String FILE_SIZE = "文件大小";
        public static final String UNNAMED_MRP = "未命名 MRP";
        public static final String MENU = "更多菜单";
        public static final String J2ME_GAME = "J2ME 游戏";
        public static final String GAME_SAVED_PREFIX = " · 上次运行 ";
        public static final String GAME_LOST = " · 文件已丢失";
        public static final String GAME_TOTAL_PREFIX = " · 共 ";
        public static final String LIBRARY_TOTAL_PREFIX = "共 ";
        public static final String LIBRARY_RESULT_PREFIX = "找到 ";
        public static final String LIBRARY_SORT_SUFFIX = " 款游戏 · 按";
        public static final String LIBRARY_RESULT_SUFFIX = " 个结果 · ";
        public static final String LIBRARY_TAB_SUFFIX = "游戏库 ";
        public static final String HISTORY_TAB_SUFFIX = "历史 ";
        public static final String LESS_THAN_MINUTE = "不到 1 分钟";
    }

    // ---------------------------------------------------------------- 导入

    public static final class Import {
        private Import() {
        }

        public static final String FOLDER_RECURSIVE =
                "导入文件夹（含子文件夹的 MRP + JAR + 资源包 ZIP）";
        public static final String OPEN_PICKER_FAILED = "无法打开文件选择器：";
        public static final String DIRECT_RUN_CACHE_FAILED = "无法创建直接运行缓存目录";
        public static final String READ_FILE_FAILED = "无法读取所选文件：";
        public static final String JAR_MANIFEST_MISSING = "缺少 META-INF/MANIFEST.MF 或 MIDlet 信息";
        public static final String INVALID_MRPG = "文件头不是有效的 MRPG 格式";
        public static final String PREPARING_JAR = "正在准备 Java 游戏…";
        public static final String INSTALL_FAILED = "无法安装";
        public static final String UNSUPPORTED_TYPE = "不支持的文件类型";
        public static final String TYPE_JAR = "• .jar Java 游戏";
        public static final String FILE_UNRUNNABLE = "文件无法运行";
        public static final String NOT_VALID_CONTENT = "，但内容不是有效的 ";
        public static final String FILE_ACCESS_PERMISSION = "文件访问权限";
        public static final String FOLDER_PICKER_HINT =
                "也可以使用“导入文件夹”，它通过系统文件选择器读取，不需要额外权限。";
        public static final String OPEN_ACCESS_SETTINGS_FAILED = "无法打开文件访问设置";
        public static final String NO_STORAGE_PERMISSION = "未授予存储权限，仍可使用系统文件选择器导入";
        public static final String ACCESS_GRANTED = "已获得文件访问权限";
        public static final String ACCESS_MISSING_GAME = "未获得文件访问权限，游戏数据可能无法读取";
        public static final String ACCESS_MISSING_BROWSE = "未获得文件访问权限，可能无法浏览内部存储";
        public static final String STILL_NO_ACCESS = "仍未获得文件访问权限";
        public static final String IMPORTING = "正在导入游戏…";
        public static final String CREATE_MRP_DIR_FAILED = "无法创建 mrp 目录";
        public static final String NOT_JAR = "（不是 JAR 文件）";
        public static final String UNSUPPORTED_FORMAT = "（不支持的格式）";
        public static final String RESOURCE_PACK = "资源包：";
        public static final String FAILED = "失败：";
        public static final String NO_INSTALLABLE = "没有可安装的游戏";
        public static final String DONE = "导入完成";
        public static final String DONE_PARTIAL = "导入完成（部分文件被跳过）";
        public static final String SCANNING_FOLDER = "正在扫描文件夹并导入 MRP / JAR / 资源包…";
        public static final String CREATE_MRP_DIR_FAILED2 = "无法创建 MRP 目录";
        public static final String READ_FOLDER_FAILED = "读取文件夹失败：";
        public static final String NO_DIRECT_ACCESS = "无法直接访问";
        public static final String FOLDER_ALTERNATIVE =
                "可以改用“导入文件夹”把 MRP 与 JAR 游戏复制到应用目录。";
        public static final String IMPORT_THIS_FOLDER = "导入此文件夹";
        public static final String NO_MRP_IN_FOLDER = "该文件夹及其子文件夹中没有 .mrp 文件";
        public static final String RUN_MRP_NO_COPY = "直接运行 MRP（不复制）";
        public static final String READ_FILE_FAILED2 = "无法读取文件";
        public static final String NOT_MRP_FILE = "（不是有效的 MRP 文件）";
        public static final String NOT_JAR_FILE = "（缺少 J2ME 清单或不是有效 JAR）";
        public static final String TIP = "提示";
        public static final String SUGGEST_EXIT_MRP = "建议先在模拟器菜单中退出 MRP。仍要继续吗？";
        public static final String CONTINUE_BACKUP = "继续备份";
        public static final String OPEN_SAVER_FAILED = "无法打开文件保存器：";
        public static final String EXIT_MRP_FIRST = "请先退出 MRP";
        public static final String RESTORE_EXIT_HINT =
                "恢复会覆盖存档和运行时文件，请先在模拟器菜单中退出当前 MRP，";
        public static final String RESTORE_EXIT_HINT2 = "然后重新打开本页面进行恢复。";
        public static final String RESTORE_BACKUP = "恢复备份";
        public static final String CONTINUE_CONFIRM = "确定继续吗？";
        public static final String CHOOSE_BACKUP_FILE = "选择备份文件";
        public static final String CREATING_BACKUP = "正在创建备份…";
        public static final String BACKED_UP = "已备份 ";
        public static final String NON_UTF8_ENTRIES = " 个文件名不是 UTF-8 的条目（不影响正常存档）";
        public static final String RESTORING = "正在恢复备份…";
        public static final String RESTORED = "已恢复 ";
        public static final String RESTORE_DONE = "恢复完成";
        public static final String RESTART_APP = "重启应用";
        public static final String BACKUP_FAILED = "无法写入备份文件";
        public static final String UNSUPPORTED_COMPRESSION =
                "备份文件使用了不支持的压缩方式";
        public static final String UNSUPPORTED_COMPRESSION2 =
                "备份文件使用了不支持的压缩方式: ";
        public static final String NOT_MRPBOX_BACKUP = "不是有效的 MRPBox 备份文件";
        public static final String BACKUP_MISSING = "备份文件缺少 ";
        public static final String BACKUP_ILLEGAL_PATH = "备份文件包含非法路径";
        public static final String NO_BACKUP_FILE = "无法读取备份文件";
        public static final String SELECTED_FILE = "所选文件";
    }

    // ---------------------------------------------------------------- 塞班 S60

    public static final class Symbian {
        private Symbian() {
        }

        public static final String TITLE = "塞班 S60";
        public static final String TYPE = "Symbian S60v3";
        public static final String RUNTIME = "EKA2L1";
        public static final String IMPORT_SIS = "导入塞班 SIS / SISX 游戏与软件";
        public static final String IMPORT_SIS_DESC = "安装 .sis / .sisx 塞班软件和游戏（需要 5320 固件）";
        public static final String INSTALLING = "正在安装塞班软件…";
        public static final String INSTALL_TITLE = "塞班软件安装";
        public static final String INSTALL_RESULT = "已安装：";
        public static final String INSTALL_FAILED_LIST = "未能安装的文件：";
        public static final String NOT_SIS = "（不是 SIS / SISX 文件）";
        public static final String NO_NEW_APP =
                "没有发现新应用，可能该软件已经安装过，或安装包没有可启动的程序。";
        public static final String INVALID_APP = "无效的塞班应用";
        public static final String APP_MISSING = "该塞班软件已不存在，请重新安装后再启动。";
        public static final String NO_PICTURE_TITLE = "没有检测到画面";
        public static final String NO_PICTURE_MESSAGE =
                "该塞班软件长时间没有绘制任何内容，可能与当前 5320 固件不兼容，"
                        + "或依赖已经停止运行的网络服务（例如旧版安全软件和浏览器的下载/激活服务）。\n\n"
                        + "可以重新运行一次，或退出返回游戏库。";
        public static final String RETRY = "重新运行";
        public static final String KEEP_WAITING = "继续等待";
        public static final String LAUNCH_NO_PROGRAM =
                "该安装包没有包含可执行的主程序，无法运行。\n\n"
                        + "常见于“下载器 / 在线安装包”版本：安装包只注册了软件，"
                        + "真正的主程序需要联网下载。\n\n"
                        + "请换用包含完整程序的 SIS / SISX 安装包。";
        public static final String EXIT_GAME = "退出";
        public static final String STARTING = "正在启动塞班模拟器…";
        public static final String LAUNCH_FAILED = "启动塞班应用失败：";
        public static final String ENGINE_FAILED = "塞班模拟器初始化失败：";
        public static final String UNSUPPORTED_CPU =
                "当前设备的处理器架构没有内置塞班模拟器核心，无法运行 SIS 软件。";
        public static final String UNINSTALL_TITLE = "卸载塞班软件";
        public static final String UNINSTALL_MESSAGE = "软件及其数据会被一并移除。";
        public static final String UNINSTALLED = "已卸载";
        public static final String FIRMWARE_TITLE = "需要塞班固件";
        public static final String FIRMWARE_MESSAGE =
                "首次运行塞班模拟器需要 5320 固件（5320.ROM 与 5320.RPKG）。\n\n"
                        + "可以把这两个文件放到以下任一位置：\n"
                        + "· 手机存储/Android/data/com.mrpbox.emulator/files/firmware/\n"
                        + "· 手机存储/sisrom/5320/\n"
                        + "· 手机存储/Download/sisrom/5320/\n\n"
                        + "也可以直接点击“选择固件文件夹”，选中存放固件的文件夹，"
                        + "应用会自动复制并安装固件。";
        public static final String CHOOSE_FIRMWARE = "选择固件文件夹";
        public static final String FIRMWARE_INSTALLING = "正在安装塞班固件（5320）…";
        public static final String FIRMWARE_NOT_FOUND = "所选文件夹中没有找到 5320.ROM";
        public static final String FIRMWARE_NO_RPKG =
                "固件已安装，但没有找到 5320.RPKG，部分系统功能可能不可用";
        public static final String FIRMWARE_READY = "塞班固件安装完成";
        public static final String FIRMWARE_RESTART =
                "塞班固件（5320）已安装完成。\n\n"
                        + "塞班核心只在启动时加载设备，需要重启应用才能生效。"
                        + "重启后会自动继续安装刚才选择的 SIS 软件。";
        public static final String RESTART_NOW = "立即重启";
        public static final String INSTALL_RESTART =
                "塞班软件已安装完成。\n\n"
                        + "塞班系统只在启动时读取软件列表，需要重启应用后新软件才会出现在游戏库中。";
        public static final String SYNC_ADDED = "已加载 ";
        public static final String INSTALLED = "已安装";

        // 显示与设置
        public static final String SCALE_FILL = "拉伸填满";
        public static final String SCALE_FIT = "适应屏幕";
        public static final String SCALE_NONE = "原始大小";
        public static final String SCALE_RATIO = "画面缩放";
        public static final String KEYPAD_OPACITY = "按键透明度";
        public static final String KEYPAD_SCALE = "按键大小（自定义布局）";
        public static final String VIBRATION = "按键振动";
        public static final String SCREENSHOT_FAILED = "保存塞班截图失败";
        public static final String RESTART_CONFIRM = "重新运行会结束当前塞班程序并重新启动它。";
        public static final String EXIT_CONFIRM = "退出后塞班程序将结束，下次从游戏库重新启动。";

        // 设置页「塞班系统」分组
        public static final String SECTION_SETTINGS = "塞班系统";
        public static final String SETTINGS_SUBTITLE =
                "塞班 S60v3（EKA2L1）的固件、画面与按键设置";
        public static final String DEVICE = "设备固件";
        public static final String DEVICE_HINT = "选择要使用的塞班手机固件（重新进入游戏后生效）";
        public static final String DEVICE_NONE = "未安装固件";
        public static final String SHOW_BUILTIN = "显示固件自带的软件和游戏";
        public static final String SHOW_BUILTIN_HINT =
                "打开后，5320 固件内置的应用（如 Zip 管理器、Quickoffice、内置游戏）也会出现在游戏库";
        public static final String SHOW_BUILTIN_LOADING = "正在读取固件自带软件…";
        public static final String SHOW_BUILTIN_DONE = "塞班软件列表已更新";
        public static final String TOUCH_INPUT = "触摸屏输入";
        public static final String TOUCH_INPUT_HINT = "5320 为非触摸机型，一般保持关闭；触摸机型固件可开启";
        public static final String RESET = "恢复塞班默认参数";
        public static final String RESET_DONE = "塞班参数已恢复默认";
        public static final String FONT_READY = "已安装中文字体补丁";
        public static final String SCALE_HINT = "决定塞班画面如何铺满屏幕";
        public static final String RATIO_HINT = "在所选显示方式基础上再放大或缩小";
        public static final String ORIENTATION_HINT = "竖屏、横屏或跟随手机方向";
        public static final String KEYPAD_HINT = "与 MRP / J2ME 共用同一套虚拟按键布局";
        public static final String SETTINGS_NOTE =
                "塞班核心已内置中文回退字体，可修复固件字体缺少汉字时的「口口」方块。"
                        + "固件自带的软件和游戏默认不显示，可打开上方开关后回到游戏库查看。";
    }

    // ---------------------------------------------------------------- 文件管理

    public static final class Files {
        private Files() {
        }

        public static final String NEW_FOLDER = "新建文件夹";
        public static final String RENAME = "重命名";
        public static final String RENAME_FAILED = "重命名失败";
        public static final String DELETE_FILE = "删除文件";
        public static final String CREATE_FOLDER_FAILED = "创建文件夹失败";
        public static final String PARAM_FILE = "参数文件";
        public static final String FOLDER = "文件夹";
        public static final String FILE = "文件";
        public static final String FILE_NAME = "文件名称";
        public static final String INVALID_NAME = "名称无效：";
        public static final String SAME_NAME_EXISTS = "同名文件已存在：";
        public static final String CONFIRM_DELETE = "确定删除“";
        public static final String DELETED = "已删除";
        public static final String BACK_HOME = "返回主页";
        public static final String PREVIOUS_PAGE = "上一页";
        public static final String DATA_DIR = "数据目录：";
        public static final String NO_PERMISSION_HINT =
                "未授予文件访问权限，部分目录不可见（点击此处授权）";
        public static final String ITEM_SUFFIX = " 项";
        public static final String OPERATION_BAR = " · 当前操作栏";
        public static final String RESOURCE_IMPORT_FAILED = "无法导入资源包";
        public static final String RIGHT_DIR_INVALID = "右侧目录无效";
        public static final String MERGE_SKIP = "合并（跳过已存在）";
        public static final String OVERWRITE = "覆盖";
        public static final String EXTRACTING = "正在解压资源包...";
        public static final String IMPORTED = "已导入 ";
        public static final String FILES_SUFFIX = " 个文件";
        public static final String SKIPPED_SUFFIX = "，跳过 ";
        public static final String SKIPPED_FILES_SUFFIX = " 个已存在的文件";
        public static final String FAILED_SUFFIX = "，失败 ";
        public static final String RESOURCE_EXISTS = "资源包已存在";
        public static final String RESOURCE_EXISTS_HINT = "资源包内容已经存在于右侧目录，本次跳过了 ";
        public static final String RESOURCE_OVERWRITE_HINT = "如需重新解压，请在导入时选择“覆盖”。";
        public static final String NOTHING_TO_IMPORT = "没有可导入的文件";
        public static final String RESOURCE_EMPTY_HINT = "该资源包为空，或所有文件都无法写入右侧目录。";
        public static final String COPY_TO_OTHER = "复制到另一栏";
        public static final String MOVE_TO_OTHER = "移动到另一栏";
        public static final String FILE_OPERATION = "文件操作";
        public static final String OTHER_DIR_INVALID = "另一栏不是有效目录";
        public static final String MOVING = "正在移动...";
        public static final String COPYING = "正在复制...";
        public static final String MOVED = "已移动";
        public static final String COPIED = "已复制";
        public static final String MOVE_FAILED = "无法移动文件：";
        public static final String COPY_FAILED = "无法复制文件：";
        public static final String RENAME_HINT = "输入新的文件或文件夹名称";
        public static final String NAME = "名称";
        public static final String RENAME_FILE_FAILED = "无法重命名文件：";
        public static final String DELETE_SUFFIX = "”吗？删除后无法恢复。";
        public static final String DELETING = "正在删除...";
        public static final String PATH = "路径：";
        public static final String CREATE_FOLDER_HINT = "在当前目录创建新文件夹";
        public static final String FOLDER_NAME = "文件夹名称";
        public static final String CREATE_FOLDER_FAILED2 = "无法创建文件夹：";
        public static final String CLICK_TO_ENTER = "点击进入";
        public static final String EMPTY_RESOURCE = "该资源包是空的，没有可导入的内容。";
        public static final String SOURCE_ZIP = "来源 · ZIP / 文件夹";
        public static final String TARGET_MYTHROAD = "目标 · mythroad 资源目录";
        public static final String ZIP_HINT = "选择 ZIP 解压到资源目录，或管理游戏文件";
    }

    // ---------------------------------------------------------------- 设置

    public static final class Settings {
        private Settings() {
        }

        public static final String APPEARANCE = "外观";
        public static final String THEME_ROW_HINT = "浅色 / 深色 / 跟随系统；自绘实现，Android 5.1 起可用";
        public static final String DISPLAY_GENERAL = "画面与显示（通用）";
        public static final String DEFAULT_RESOLUTION = "默认分辨率";
        public static final String DEFAULT_RESOLUTION_HINT =
                "MRP 与 Java 新游戏使用的画面尺寸；单个游戏可在游戏内“更多”中单独调整";
        public static final String DEFAULT_ORIENTATION_HINT = "MRP 与 Java 新游戏使用的默认屏幕方向";
        public static final String DISPLAY_MODE_HINT =
                "控制画面如何缩放、对齐到屏幕；Java 游戏会使用对应的缩放方式";
        public static final String FPS_HINT = "在 MRP 与 Java 游戏画面左上角显示实时帧率";
        public static final String FPS_ON = "已开启 FPS 显示";
        public static final String FPS_OFF = "已关闭 FPS 显示";
        public static final String KEEP_ON_HINT = "运行 MRP 与 Java 游戏时阻止屏幕自动休眠";
        public static final String DISPLAY_NOTE =
                "这些选项用于新启动的游戏；已经单独调整过的游戏仍以游戏内“更多”菜单中的设置为准。";
        public static final String MRP_GAMES = "冒泡（MRP）游戏";
        public static final String SPEED_HINT = "支持最高 20 倍，可自定义倍数";
        public static final String MEMORY_HINT =
                "MRP 虚拟机的堆大小，大型游戏可适当调高（下次运行生效）";
        public static final String SMOOTH_HINT = "放大时使用双线性过滤，MRP 画面更柔和";
        public static final String SOUND_MASTER = "声音总开关";
        public static final String SOUND_OFF_HINT = "关闭后游戏内的 MIDI、WAV、MP3 等声音全部静音";
        public static final String CONFIRM_EXIT_GAME = "退出游戏时确认";
        public static final String CONFIRM_EXIT_HINT = "避免误触退出正在运行的游戏";
        public static final String J2ME_GAMES = "JAVA（J2ME）游戏";
        public static final String GRAPHICS_MODE = "图形模式";
        public static final String GRAPHICS_HINT = "软件渲染兼容性更好，OpenGL 性能更高";
        public static final String JAVA_FONT_HINT = "Java 游戏内的默认字号";
        public static final String ANTIALIAS_HINT = "字体边缘更平滑，极少数游戏可能显示异常";
        public static final String JAVA_FONT_APPLIED = "Java 字体设置已应用";
        public static final String JAVA_TOUCH_HINT = "允许 Java 游戏接收触屏操作";
        public static final String JAVA_TOUCH_APPLIED = "Java 触摸设置已应用";
        public static final String JAVA_FPS_HINT = "限制 Java 游戏的最大帧率";
        public static final String VIBRATION_HINT = "允许 Java 游戏调用手机震动";
        public static final String JAVA_NOTE =
                "Java 设置修改后会同步到所有已安装的 Java 游戏；单个游戏仍可在游戏中通过“更多”菜单单独调整。";
        public static final String JAVA_GRAPHICS = "Java 图形模式";
        public static final String JAVA_GRAPHICS_APPLIED = "Java 图形模式已应用到全部游戏";
        public static final String JAVA_FONT = "Java 字体大小";
        public static final String JAVA_FONT_ALL_APPLIED = "Java 字体大小已应用到全部游戏";
        public static final String JAVA_FPS = "Java FPS 限制";
        public static final String JAVA_FPS_ALL_APPLIED = "Java FPS 限制已应用到全部游戏";
        public static final String KEYPAD_GENERAL = "虚拟按键（通用）";
        public static final String KEYPAD_MODE_HINT = "隐藏 / 全键盘 / 精简（PSP 风格）/ T9 / 自定义布局";
        public static final String CUSTOM_ONLY = "仅对“自定义布局”生效";
        public static final String RESET_ALL_KEYS_HINT = "恢复所有按键的默认位置";
        public static final String KEYPAD_NOTE =
                "进入游戏后点击右上角菜单，选择“按键设置”即可拖动每个按键，或把按键拖到红色区域隐藏。";
        public static final String LIBRARY_GENERAL = "游戏库（通用）";
        public static final String CLEAR_HISTORY_HINT = "删除历史记录，不影响游戏文件和存档";
        public static final String BACKUP_GENERAL = "备份与恢复（通用）";
        public static final String BACKUP_DATA = "备份数据";
        public static final String BACKUP_HINT = "把存档、游戏文件、设置打包为 ZIP 文件";
        public static final String RESTORE_DATA = "恢复数据";
        public static final String RESTORE_HINT = "从 ZIP 备份恢复全部数据";
        public static final String RESTORE_NOTE =
                "恢复前请先退出正在运行的游戏。备份文件可以保存到 SD 卡、下载目录或云盘。";
        public static final String ABOUT = "关于";
        public static final String ABOUT_HINT = "版本与软件说明";
        public static final String CONTROL_SECTION = "游戏控制";
        public static final String OVERLAY_AUTO_HIDE = "游戏内按钮自动隐藏";
        public static final String OVERLAY_AUTO_HIDE_HINT =
                "超过设定时间未点击这两个按钮，自动变透明并禁用；按返回键恢复";
        public static final String OVERLAY_OFF = "关闭";
        public static final String OVERLAY_SECONDS = " 秒";
        public static final String HARDWARE_KEYS = "实体按键映射";
        public static final String HARDWARE_KEYS_HINT =
                "把手机实体按键映射到游戏方向键、功能键和数字键";
        public static final String KEY_MAP_TITLE = "按键映射";
        public static final String KEY_MAP_SUBTITLE = "实体按键 → 游戏按键";
        public static final String KEY_MAP_PRESS = "请按下要映射的实体按键（返回取消）";
        public static final String KEY_MAP_UNSET = "未设置";
        public static final String KEY_MAP_RESET = "恢复默认映射";
        public static final String KEY_MAP_RESET_CONFIRM = "确定恢复所有实体按键的默认映射吗？";
        public static final String KEY_MAP_SAVED = "映射已保存";
        public static final String KEY_MAP_CANCELED = "已取消";
        public static final String KEY_MAP_MAPPED_PREFIX = "已映射 ";
        public static final String KEY_MAP_MAPPED_SUFFIX = " 个";
        public static final String KEY_MAP_NOTE =
                "点击一项后按下手机上的实体按键即可绑定。返回键只用于取消，不会绑定。"
                        + "映射对所有 MRP 和 Java 游戏生效。";
        public static final String RESOLUTION_SAVED = "默认分辨率已保存，新启动的游戏生效";
        public static final String ORIENTATION_SAVED = "屏幕方向已保存，新启动的游戏生效";
        public static final String DISPLAY_MODE_SAVED = "显示方式已保存，新启动的游戏生效";
        public static final String MB_NEXT_RUN = " MB，下次运行游戏时生效";
        public static final String CUSTOM_LAYOUT_ONLY2 = "仅对“自定义布局”生效，可在游戏中拖动编辑位置。";
        public static final String RESET_ALL_KEYS_CONFIRM = "确定恢复所有按键的默认位置吗？";
        public static final String KEYPAD_RESET = "按键布局已重置";
        public static final String CLEAR_HISTORY_CONFIRM =
                "确定删除所有历史记录吗？游戏文件和存档不会受影响。";
        public static final String HISTORY_CLEARED = "历史记录已清除";
        public static final String ABOUT_LINE1 = "双界模拟器  ";
        public static final String ABOUT_LINE2 =
                "内置统一的游戏库和导入、画面、按键、声音、截图、备份与恢复功能，";
        public static final String ABOUT_LINE3 = "让经典游戏在现在的手机上继续运行。";
        public static final String MRP_NOTE_EXACT = "内存修改只会在下一次启动 MRP 时生效，加速可以在游戏内实时调整。声音支持 MIDI、WAV、MP3、AMR、M4A、FLAC 以及 8kHz 16bit PCM。";
        public static final String DATA_DIR_SETTINGS = "数据目录（MRP / J2ME / 塞班）";
        public static final String DATA_DIR_HINT =
                "mythroad、J2ME 与塞班数据位置；切换时会把三者一起移动到新目录";
        public static final String DATA_DIR_NOTE =
                "MRP、JAR 与塞班软件都保存在应用专属目录，切换目录会一并移动，卸载应用会全部删除。直接运行的游戏会保留在历史记录中。";
        public static final String CUSTOM_FOLDER_PATH = "自定义文件夹路径...";
        public static final String DATA_DIR = "数据目录";
        public static final String OPEN_FOLDER_PICKER_FAILED = "无法打开文件夹选择器";
        public static final String PICK_INTERNAL_FOLDER = "请选择内部存储中的文件夹";
        public static final String DIR_NOT_WRITABLE = "该目录不可写";
        public static final String SWITCH_DATA_DIR = "切换数据目录";
        public static final String MIGRATING = "正在迁移数据...";
        public static final String DATA_DIR_SWITCHED = "数据目录已切换";
        public static final String UNAVAILABLE_INTERNAL = "自定义数据目录不可用，已使用内部存储";
        public static final String UNAVAILABLE_RESTORED = "自定义数据目录不可用，已恢复到内部存储";
        public static final String RESTORED_DIR = "数据目录已恢复：";
        public static final String INTERNAL_STORAGE = "内部存储";
        public static final String EXTERNAL_STORAGE = "外部存储";
        public static final String INTERNAL_STORAGE_PRIVATE = "内部存储（应用私有）";
        public static final String EXTERNAL_STORAGE_ANDROID = "外部存储（Android/data/";
        public static final String SOFTWARE = "软件";
        public static final String STANDARD = "标准";
    }

    // ---------------------------------------------------------------- 游戏参数

    public static final class Config {
        private Config() {
        }

        public static final String MRP_MISSING = "MRP 文件不存在，无法编辑参数";
        public static final String ONLY_CURRENT_MRP = "仅对当前 MRP 生效";
        public static final String CURRENT_GAME = "当前游戏";
        public static final String MRP_PATH = "MRP 路径";
        public static final String CONFIG_NOTE =
                "每个 MRP 都有独立的 JSON 参数文件；修改只影响当前游戏，不会改动其他游戏或全局默认值。";
        public static final String RESOLUTION_HINT =
                "原生渲染尺寸；320×480 等大画面游戏请选择对应预设";
        public static final String ORIENTATION_HINT = "竖屏、横屏或跟随手机自动旋转";
        public static final String DISPLAY_MODE_HINT = "控制画面如何缩放、对齐到屏幕";
        public static final String SMOOTH_HINT = "放大时使用双线性过滤，画面更柔和";
        public static final String FPS_HINT = "在游戏画面左上角显示实时帧率";
        public static final String KEEP_ON_HINT = "游戏运行时阻止屏幕自动休眠";
        public static final String PERFORMANCE = "性能与兼容";
        public static final String SPEED_HINT = "默认 100%；支持最高 20 倍，可自定义倍数";
        public static final String MEMORY_HINT = "MRP 虚拟机的堆大小，大型游戏可适当调高";
        public static final String APPLY_NOTE =
                "内存、分辨率和屏幕方向会在下次运行当前游戏时生效；加速可以在游戏内实时调整。";
        public static final String KEYPAD = "虚拟按键";
        public static final String KEYPAD_MODE_HINT = "隐藏 / 全键盘 / 精简（PSP 风格）";
        public static final String RESET_KEYPAD_HINT = "只恢复这个 MRP 的按键位置，不影响其他游戏";
        public static final String KEYPAD_NOTE =
                "按键的具体位置请在游戏内菜单选择“按键设置”后拖动调整；每个 MRP 会保存自己的布局。";
        public static final String SOUND_OFF_HINT = "关闭后当前游戏的 MIDI、WAV、MP3 等声音全部静音";
        public static final String RESTORE_DEFAULTS_HINT = "用全局默认值覆盖当前游戏的参数文件";
        public static final String CONFIG_NOTE2 =
                "参数文件保存在应用私有目录，会随“备份数据”一起打包。删除 MRP 时对应的参数文件也会一并删除。";
        public static final String J2ME_CONFIG_NOTE =
                "修改只影响当前 Java 游戏，并在下次运行时生效；运行中也可通过“更多”菜单调整。";
        public static final String RESET_J2ME_ALL_CONFIRM =
                "将恢复当前 Java 游戏的分辨率、方向、显示方式、字体、按键等默认参数。";
        public static final String KEY_MAPPING_HINT = "选择与游戏适配的实体手机按键布局";
        public static final String BACKGROUND_HINT = "游戏画面之外的背景颜色";
        public static final String J2ME_GRAPHICS = "Java 图形模式";
        public static final String J2ME_GRAPHICS_HINT = "软件渲染兼容性更好，OpenGL 性能更高";
        public static final String SAVE_FAILED = "保存失败";
        public static final String RESOLUTION_SAVED = "分辨率已保存，下次运行当前游戏时生效";
        public static final String ORIENTATION_SAVED = "屏幕方向已保存，下次运行当前游戏时生效";
        public static final String MB_NEXT_RUN = " MB，下次运行当前游戏时生效";
        public static final String RESET_KEYPAD_CONFIRM = "确定恢复这个 MRP 的默认按键位置吗？其他游戏不受影响。";
        public static final String KEYPAD_RESTORED = "已恢复当前游戏的默认按键布局";
        public static final String RESTORE_DEFAULTS_CONFIRM = "用全局默认值覆盖当前游戏的参数文件吗？";
        public static final String RESTORED_DEFAULTS = "已恢复默认参数";
        public static final String J2ME_SETTINGS = "J2ME 专属设置";
        public static final String MORE_SETTINGS = "更多设置";
        public static final String J2ME_PARAMS = "J2ME 专属参数";
        public static final String KEY_MAPPING = "按键映射";
        public static final String RESET_J2ME = "重置 J2ME 参数";
        public static final String RESET_J2ME_CONFIRM = "将重置当前 J2ME 游戏的全部参数，确定继续吗？";
        public static final String CROP_FILL_J2ME = "裁剪填满（J2ME 使用拉伸）";
        public static final String CUSTOM_ONLY_NOTE = "仅对“自定义布局”生效。";
        public static final String LIGHT_GRAY_D0 = "浅灰 D0D0D0";
        public static final String LIGHT_GRAY = "浅灰";
        public static final String BLACK = "黑色";
        public static final String WHITE = "白色";
        public static final String LIGHT_BLUE = "浅蓝";
        public static final String BACKGROUND_COLOR = "背景颜色";
        public static final String ANTIALIAS = "字体抗锯齿";
        public static final String TOUCH_INPUT = "触摸输入";
        public static final String RESET_DEFAULTS = "恢复默认设置";
        public static final String NORMAL = "中";
        public static final String DEFAULT = "默认";
        public static final String RESET_LAYOUT = "重置按键布局";
        public static final String SCREEN_ORIENTATION = "屏幕方向";
        public static final String DISPLAY_MODE = "显示方式";
        public static final String RESOLUTION = "游戏分辨率";
        public static final String MEMORY = "模拟器内存";
        public static final String KEYPAD_MODE = "虚拟键盘显示";
        public static final String SMOOTH = "平滑缩放";
        public static final String KEEP_ON = "保持屏幕常亮";
        public static final String FONT_SIZE = "字体大小";
        public static final String FPS_LIMIT = "FPS 限制";
        public static final String VIBRATION = "震动";
        public static final String TRANSPARENCY = "透明度";
        public static final String TRANSPARENCY_HINT2 = "数值越低，按键越不遮挡游戏画面";
        public static final String PREVIEW_HINT = "调整后会立即预览。";
        public static final String CURRENT_RESOLUTION = "当前已经是该分辨率";
        public static final String RESOLUTION_SAVED2 = "分辨率已保存";
        public static final String CONFIG_UPDATED = "当前游戏的参数文件已更新为 ";
        public static final String RESTART_GAME_CONFIRM =
                "确定重新启动当前游戏吗？未保存的游戏进度可能会丢失。";
        public static final String EXIT_GAME_CONFIRM = "确定退出当前 MRP 游戏吗？";
    }

    // ---------------------------------------------------------------- 按键设置

    public static final class Keypad {
        private Keypad() {
        }

        public static final String CHOOSE_LAYOUT_TITLE = "选择虚拟键盘布局";
        public static final String KEY = "键";
        public static final String MANAGE_LAYOUT = "管理自定义布局";
        public static final String LAYOUT = "按键布局";
        public static final String SAVE_SUCCESS = "当前按键布局已保存";
        public static final String SAVE_SUCCESS2 = "按键布局已保存";
        public static final String RESET_SUCCESS = "已重置当前按键布局";
        public static final String RESET_HINT = "已重置当前布局，可点击撤回恢复";
        public static final String UNDO = "撤回";
        public static final String NOTHING_TO_UNDO = "没有可撤回的操作";
        public static final String SCALE_TITLE = "按键大小（自定义布局）";
        public static final String SCALE_CUSTOM = "自定义按键大小";
        public static final String OPACITY_HINT = "调整虚拟按键的透明程度";
        public static final String DRAG_HINT = "拖动调整位置，点击单个按键可调整大小，拖到红色区域可隐藏";
        public static final String DRAG_HINT2 = "拖动调整位置，点击按键调整大小";
        public static final String HIDE_HINT = "拖到此处隐藏按键";
        public static final String HIDE_ZONE = "拖至此处不显示";
        public static final String CANNOT_RERUN = "无法重新运行";
        public static final String NO_KEYPAD = "不显示虚拟按键";
        public static final String FULL_DESC = "完整数字、方向、软键和 OK 键";
        public static final String FULL_SWAPPED_DESC = "数字、星号、井号在左，方向键和软键在右";
        public static final String SIMPLE_DESC = "常用方向键与功能键，适合动作游戏";
        public static final String T9_DESC = "近似实体手机的紧凑数字键盘";
        public static final String CURRENTLY_USED = "当前使用";
        public static final String TEMPLATE = "模板：";
        public static final String INPUT_NAME = "输入名称并选择模板";
        public static final String MANAGE_HINT = "重命名、更换模板或删除";
        public static final String NAME_HINT = "输入一个便于识别的自定义布局名称";
        public static final String NAME_EXAMPLE = "例如：动作游戏布局";
        public static final String TEMPLATE_HINT = "模板决定初始按键位置，创建后仍可自由拖动和调整大小";
        public static final String NO_CUSTOM = "还没有自定义布局。";
        public static final String CHOOSE_TO_MANAGE = "选择要管理的布局";
        public static final String CHANGE_TEMPLATE = "更换模板（重置位置）";
        public static final String DELETE_LAYOUT = "删除自定义布局";
        public static final String DELETE_LAYOUT_SUFFIX = "”吗？该布局的按键位置和大小会一并删除。";
        public static final String CUSTOM_LAYOUT_PREFIX = "自定义布局 ";
        public static final String EDIT_HINT = "拖动、隐藏、单个按键大小";
        public static final String SAVE_NOW = "立即写入当前自定义布局";
        public static final String RESTORE_TEMPLATE = "恢复模板默认位置";
        public static final String KEY_PREFIX = "按键：";
        public static final String SOFT_LEFT = "左软键";
        public static final String SOFT_RIGHT = "右软键";
        public static final String CALL = "接听";
        public static final String HANG_UP = "挂机";
        public static final String RESET_CONFIRM = "确定恢复当前布局的默认按键位置和大小吗？";
        public static final String RESET_CONFIRM2 = "重置当前游戏按键布局";
    }

    // ---------------------------------------------------------------- 游戏控制

    public static final class Controls {
        private Controls() {
        }

        public static final String UP = "方向上";
        public static final String DOWN = "方向下";
        public static final String LEFT = "方向左";
        public static final String RIGHT = "方向右";
        public static final String OK = "OK / 确认";
        public static final String NUMBER_PREFIX = "数字 ";
        public static final String STAR = "星号 *";
        public static final String POUND = "井号 #";

        public static final String KEY_DPAD_UP = "方向上";
        public static final String KEY_DPAD_DOWN = "方向下";
        public static final String KEY_DPAD_LEFT = "方向左";
        public static final String KEY_DPAD_RIGHT = "方向右";
        public static final String KEY_DPAD_CENTER = "方向中键";
        public static final String KEY_SOFT_LEFT = "实体左软键";
        public static final String KEY_SOFT_RIGHT = "实体右软键";
        public static final String KEY_CALL = "接听键";
        public static final String KEY_ENDCALL = "挂机键";
        public static final String KEY_ENTER = "回车";
        public static final String KEY_SPACE = "空格";
        public static final String KEY_TAB = "Tab";
        public static final String KEY_DEL = "删除";
        public static final String KEY_MENU = "菜单";
        public static final String KEY_HOME = "主页";
        public static final String KEY_BACK = "返回";
        public static final String KEY_CAMERA = "相机";
        public static final String KEY_VOLUME_UP = "音量+";
        public static final String KEY_VOLUME_DOWN = "音量-";
        public static final String KEY_SHIFT = "Shift";
        public static final String KEY_ALT = "Alt";
        public static final String KEY_BUTTON_A = "手柄 A";
        public static final String KEY_BUTTON_B = "手柄 B";
        public static final String KEY_BUTTON_X = "手柄 X";
        public static final String KEY_BUTTON_Y = "手柄 Y";
        public static final String KEY_UNKNOWN = "按键 ";
    }

    // ---------------------------------------------------------------- 游戏内菜单

    public static final class GameMenu {
        private GameMenu() {
        }

        public static final String SCREENSHOT_SAVED = "截图已保存: ";
        public static final String SCREENSHOT_SAVED2 = "截图已保存：";
        public static final String SCREENSHOT_DIR_FAILED = "无法创建截图目录";
        public static final String SCREENSHOT_FAILED = "截图失败";
        public static final String SOUND_ON = "声音已开启";
        public static final String SOUND_OFF = "声音已关闭";
        public static final String FPS_ON = "FPS 显示已开启";
        public static final String FPS_OFF = "FPS 显示已关闭";
        public static final String DISPLAY_SETTINGS = "画面设置";
        public static final String SOUND = "声音";
        public static final String FPS = "FPS 显示";
        public static final String RESTART = "重新运行";
        public static final String EXIT = "退出游戏";
        public static final String CONTINUE = "继续游戏";
        public static final String BACK_TO_GAME = "返回游戏画面";
        public static final String BACK_TO_LIBRARY = "返回游戏库";
        public static final String RESTART_DESC = "重启当前游戏";
        public static final String SAVE_PNG = "保存当前画面为 PNG";
        public static final String TRANSPARENCY_HINT = "透明度越低，按键越不遮挡游戏画面。";
        public static final String HINT = "调整后会立即应用，仅对“自定义布局”生效。";
    }

    // ---------------------------------------------------------------- 游戏加速

    public static final class Speed {
        private Speed() {
        }

        public static final String TITLE = "游戏加速";
        public static final String CUSTOM_TITLE = "自定义游戏加速";
        public static final String CUSTOM_BUTTON = "自定义…";
        public static final String INPUT_HINT2 = " 倍。";
        public static final String INPUT_EXAMPLE = "例如 10";
        public static final String INPUT_SUBTITLE = "输入加速倍数，例如 10 表示 10 倍";
        public static final String OUT_OF_RANGE = "加速倍数需在 ";
        public static final String OUT_OF_RANGE2 = " 之间";
        public static final String INVALID_NUMBER = "请输入有效的数字";
        public static final String NOTE1 = "100% 为原始速度；1000% = 10 倍；最高 2000%（20 倍）。";
        public static final String NOTE2 = "点“自定义”可直接输入倍数。";
        public static final String INPUT_HINT_EXACT = "输入加速倍数，例如 10 表示 10 倍（1000%）。";
        public static final String RANGE_PREFIX = "可选范围 ";
    }

    // ---------------------------------------------------------------- 错误

    public static final class Errors {
        private Errors() {
        }

        public static final String NO_INFO = "没有找到错误信息。";
        public static final String NOTE = "提示：错误信息包含设备与完整堆栈，可直接截图，也可以点击下方按钮复制。";
        public static final String READ_FAILED = "读取错误信息失败：";
        public static final String APP_LABEL = "应用：双界模拟器 ";
        public static final String TIME_LABEL = "时间：";
        public static final String DEVICE_LABEL = "设备：";
        public static final String SYSTEM_LABEL = "系统：Android ";
        public static final String CLIP_LABEL = "双界模拟器错误信息";
    }
}
