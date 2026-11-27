#include <jni.h>

#include <android/bitmap.h>
#if defined(MRPBOX_DIAGNOSTICS) && defined(__ANDROID__)
#include <android/log.h>
#endif
#include <dirent.h>
#include <errno.h>
#include <pthread.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/resource.h>
#include <time.h>
#include <unistd.h>

#include "./header/bridge.h"
#include "./header/memory.h"
#include "./header/types.h"
#include "./header/emulator.h"

#define MR_DIALOG_KEY_OK 0
#define MR_DIALOG_KEY_CANCEL 1

#define FRAME_MAX_WIDTH 1280
#define FRAME_MAX_HEIGHT 1280

typedef struct {
    int type;
    int a;
    int b;
    int c;
    char *text;
} EmuEvent;

enum {
    EV_KEY = 1,
    EV_MOUSE = 2,
    EV_DIALOG = 3,
    EV_PAUSE = 4,
    EV_RESUME = 5,
    EV_EXIT_EVENT = 6,
    EV_QUIT = 7,
};

#define EVENT_QUEUE_SIZE 512

static pthread_mutex_t g_queueLock = PTHREAD_MUTEX_INITIALIZER;
static pthread_cond_t g_queueCond = PTHREAD_COND_INITIALIZER;
static EmuEvent g_queue[EVENT_QUEUE_SIZE];
static int g_queueHead = 0;
static int g_queueTail = 0;

static pthread_mutex_t g_fbLock = PTHREAD_MUTEX_INITIALIZER;
static uint16_t *g_frame = NULL;
static uint16_t *g_frameFront = NULL;
static int g_frameWidth = SCREEN_WIDTH;
static int g_frameHeight = SCREEN_HEIGHT;
static int g_framePixels = SCREEN_WIDTH * SCREEN_HEIGHT;
static uint32_t g_frameSeq = 0;
static uint32_t g_lastCopiedSeq = 0;
static int g_frameDirty = 0;
static int g_pendingWidth = SCREEN_WIDTH;
static int g_pendingHeight = SCREEN_HEIGHT;

static int clampDimension(int value) {
    if (value < 120) {
        return 120;
    }
    if (value > FRAME_MAX_WIDTH) {
        return FRAME_MAX_WIDTH;
    }
    return value;
}

#define MIN_SPEED_PERCENT 25
#define MAX_SPEED_PERCENT 2000

static pthread_mutex_t g_timerLock = PTHREAD_MUTEX_INITIALIZER;
static int g_timerInterval = 0;
static int g_timerBaseInterval = 0;
static int g_speedPercent = 100;
static int64_t g_nextTimer = 0;

static volatile int g_stop = 0;
static volatile int g_started = 0;
static pthread_t g_emuThread;

static int scaledTimerInterval(int base);

static JavaVM *g_vm = NULL;
static jclass g_activityClass = NULL;
static jmethodID g_midShowDialog = NULL;
static jmethodID g_midShowEdit = NULL;
static jmethodID g_midHideDialog = NULL;
static jmethodID g_midExit = NULL;
static jmethodID g_midPlaySound = NULL;
static jmethodID g_midStopSound = NULL;

static char *g_holdText = NULL;

static int64_t nowMs(void) {
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (int64_t)ts.tv_sec * 1000 + ts.tv_nsec / 1000000;
}

static JNIEnv *getJniEnv(void) {
    JNIEnv *env = NULL;
    if (g_vm == NULL) {
        return NULL;
    }
    jint r = (*g_vm)->GetEnv(g_vm, (void **)&env, JNI_VERSION_1_6);
    if (r == JNI_EDETACHED) {
        if ((*g_vm)->AttachCurrentThread(g_vm, &env, NULL) != JNI_OK) {
            return NULL;
        }
    } else if (r != JNI_OK) {
        return NULL;
    }
    return env;
}

static void jniShowDialog(const char *title, const char *text, int type) {
    JNIEnv *env = getJniEnv();
    if (env == NULL || g_activityClass == NULL || g_midShowDialog == NULL) {
        return;
    }
    jstring jt = (*env)->NewStringUTF(env, title ? title : "");
    jstring jx = (*env)->NewStringUTF(env, text ? text : "");
    if (jt && jx) {
        (*env)->CallStaticVoidMethod(env, g_activityClass, g_midShowDialog, jt, jx, (jint)type);
    }
    if (jt) (*env)->DeleteLocalRef(env, jt);
    if (jx) (*env)->DeleteLocalRef(env, jx);
}

static void jniShowEdit(const char *title, const char *text, int type, int maxSize) {
    JNIEnv *env = getJniEnv();
    if (env == NULL || g_activityClass == NULL || g_midShowEdit == NULL) {
        return;
    }
    jstring jt = (*env)->NewStringUTF(env, title ? title : "");
    jstring jx = (*env)->NewStringUTF(env, text ? text : "");
    if (jt && jx) {
        (*env)->CallStaticVoidMethod(env, g_activityClass, g_midShowEdit, jt, jx, (jint)type, (jint)maxSize);
    }
    if (jt) (*env)->DeleteLocalRef(env, jt);
    if (jx) (*env)->DeleteLocalRef(env, jx);
}

static void jniHideDialog(void) {
    JNIEnv *env = getJniEnv();
    if (env == NULL || g_activityClass == NULL || g_midHideDialog == NULL) {
        return;
    }
    (*env)->CallStaticVoidMethod(env, g_activityClass, g_midHideDialog);
}

static void jniExit(void) {
    JNIEnv *env = getJniEnv();
    if (env == NULL || g_activityClass == NULL || g_midExit == NULL) {
        return;
    }
    (*env)->CallStaticVoidMethod(env, g_activityClass, g_midExit);
}

/**
 * Called by the emulator core when guest code cannot continue.  Stop the
 * emulator loop and show a normal Android dialog instead of terminating the
 * process.
 */
void mrpboxRuntimeError(const char *message) {
    g_stop = 1;
    jniShowDialog("游戏运行错误",
                  message == NULL ? "模拟器遇到无法恢复的错误，已停止当前游戏。" : message,
                  0);
}

/* ------------------------------------------------------------------ */
/* Audio bridge                                                        */
/* ------------------------------------------------------------------ */

int32_t android_playSound(int32_t type, const void *data, uint32_t dataLen, int32_t loop) {
    JNIEnv *env = getJniEnv();
    if (env == NULL || g_activityClass == NULL || g_midPlaySound == NULL ||
        data == NULL || dataLen == 0 || dataLen > 32 * 1024 * 1024) {
        return MR_FAILED;
    }

    jbyteArray bytes = (*env)->NewByteArray(env, (jsize)dataLen);
    if (bytes == NULL) {
        return MR_FAILED;
    }
    (*env)->SetByteArrayRegion(env, bytes, 0, (jsize)dataLen, (const jbyte *)data);
    jint ret = (*env)->CallStaticIntMethod(env, g_activityClass, g_midPlaySound,
                                           (jint)type, bytes, (jint)loop);
    (*env)->DeleteLocalRef(env, bytes);
    if ((*env)->ExceptionCheck(env)) {
        (*env)->ExceptionClear(env);
        return MR_FAILED;
    }
    return ret == 0 ? MR_SUCCESS : MR_FAILED;
}

int32_t android_stopSound(int32_t type) {
    JNIEnv *env = getJniEnv();
    if (env == NULL || g_activityClass == NULL || g_midStopSound == NULL) {
        return MR_FAILED;
    }
    jint ret = (*env)->CallStaticIntMethod(env, g_activityClass, g_midStopSound, (jint)type);
    if ((*env)->ExceptionCheck(env)) {
        (*env)->ExceptionClear(env);
        return MR_FAILED;
    }
    return ret == 0 ? MR_SUCCESS : MR_FAILED;
}

/* ------------------------------------------------------------------ */
/* UTF-16BE (MRP unicode) -> UTF-8                                     */
/* ------------------------------------------------------------------ */

static char *ucs2beToUtf8(const uint8_t *s) {
    if (s == NULL) {
        return strdup("");
    }
    size_t n = 0;
    const uint8_t *p = s;
    while (!(p[0] == 0 && p[1] == 0)) {
        n++;
        p += 2;
        if (n > 65535) {
            break;
        }
    }
    char *out = (char *)malloc(n * 4 + 1);
    if (out == NULL) {
        return NULL;
    }
    char *q = out;
    p = s;
    while (!(p[0] == 0 && p[1] == 0)) {
        uint32_t cp = ((uint32_t)p[0] << 8) | p[1];
        p += 2;
        if (cp >= 0xD800 && cp <= 0xDBFF && !(p[0] == 0 && p[1] == 0)) {
            uint32_t lo = ((uint32_t)p[0] << 8) | p[1];
            if (lo >= 0xDC00 && lo <= 0xDFFF) {
                cp = 0x10000 + ((cp - 0xD800) << 10) + (lo - 0xDC00);
                p += 2;
            }
        }
        if (cp < 0x80) {
            *q++ = (char)cp;
        } else if (cp < 0x800) {
            *q++ = (char)(0xC0 | (cp >> 6));
            *q++ = (char)(0x80 | (cp & 0x3F));
        } else if (cp < 0x10000) {
            *q++ = (char)(0xE0 | (cp >> 12));
            *q++ = (char)(0x80 | ((cp >> 6) & 0x3F));
            *q++ = (char)(0x80 | (cp & 0x3F));
        } else {
            *q++ = (char)(0xF0 | (cp >> 18));
            *q++ = (char)(0x80 | ((cp >> 12) & 0x3F));
            *q++ = (char)(0x80 | ((cp >> 6) & 0x3F));
            *q++ = (char)(0x80 | (cp & 0x3F));
        }
    }
    *q = '\0';
    return out;
}

/* ------------------------------------------------------------------ */
/* Dialog / text / edit platform interface                            */
/* ------------------------------------------------------------------ */

int32_t dialogCreate(const char *title, const char *text, int32_t type) {
    char *t = ucs2beToUtf8((const uint8_t *)title);
    char *x = ucs2beToUtf8((const uint8_t *)text);
    jniShowDialog(t, x, type);
    free(t);
    free(x);
    return 1234;
}

int32_t dialogRelease(int32_t dialog) {
    jniHideDialog();
    return MR_SUCCESS;
}

int32_t dialogRefresh(int32_t dialog, const char *title, const char *text, int32_t type) {
    char *t = ucs2beToUtf8((const uint8_t *)title);
    char *x = ucs2beToUtf8((const uint8_t *)text);
    jniShowDialog(t, x, type);
    free(t);
    free(x);
    return MR_SUCCESS;
}

int32_t textCreate(const char *title, const char *text, int32_t type) {
    return dialogCreate(title, text, type);
}

int32_t textRelease(int32_t handle) {
    jniHideDialog();
    return MR_SUCCESS;
}

int32_t textRefresh(int32_t handle, const char *title, const char *text) {
    return dialogRefresh(handle, title, text, -1);
}

/* UTF-8 -> UTF-16BE (MRP unicode), allocated with my_mallocExt(). */
static char *utf8ToUcs2be(const char *s) {
    if (s == NULL) {
        s = "";
    }
    size_t bytes = 2; /* terminating 0x0000 */
    const unsigned char *p = (const unsigned char *)s;
    while (*p) {
        uint32_t cp;
        int extra;
        if (*p < 0x80) {
            cp = *p;
            extra = 0;
        } else if ((*p & 0xE0) == 0xC0) {
            cp = *p & 0x1F;
            extra = 1;
        } else if ((*p & 0xF0) == 0xE0) {
            cp = *p & 0x0F;
            extra = 2;
        } else if ((*p & 0xF8) == 0xF0) {
            cp = *p & 0x07;
            extra = 3;
        } else {
            cp = 0xFFFD;
            extra = 0;
        }
        p++;
        for (int i = 0; i < extra && *p; i++) {
            cp = (cp << 6) | (*p & 0x3F);
            p++;
        }
        bytes += (cp >= 0x10000) ? 4 : 2;
    }

    char *out = (char *)my_mallocExt((uint32_t)bytes);
    if (out == NULL) {
        return NULL;
    }
    unsigned char *q = (unsigned char *)out;
    p = (const unsigned char *)s;
    while (*p) {
        uint32_t cp;
        int extra;
        if (*p < 0x80) {
            cp = *p;
            extra = 0;
        } else if ((*p & 0xE0) == 0xC0) {
            cp = *p & 0x1F;
            extra = 1;
        } else if ((*p & 0xF0) == 0xE0) {
            cp = *p & 0x0F;
            extra = 2;
        } else if ((*p & 0xF8) == 0xF0) {
            cp = *p & 0x07;
            extra = 3;
        } else {
            cp = 0xFFFD;
            extra = 0;
        }
        p++;
        for (int i = 0; i < extra && *p; i++) {
            cp = (cp << 6) | (*p & 0x3F);
            p++;
        }
        if (cp >= 0x10000) {
            cp -= 0x10000;
            uint32_t hi = 0xD800 | (cp >> 10);
            uint32_t lo = 0xDC00 | (cp & 0x3FF);
            *q++ = (unsigned char)(hi >> 8);
            *q++ = (unsigned char)(hi & 0xFF);
            *q++ = (unsigned char)(lo >> 8);
            *q++ = (unsigned char)(lo & 0xFF);
        } else {
            *q++ = (unsigned char)(cp >> 8);
            *q++ = (unsigned char)(cp & 0xFF);
        }
    }
    *q++ = 0;
    *q = 0;
    return out;
}

static size_t ucs2beLenBytes(const char *s) {
    size_t n = 0;
    if (s == NULL) {
        return 0;
    }
    while (!(s[n] == 0 && s[n + 1] == 0)) {
        n += 2;
    }
    return n;
}

/* g_holdText is always UTF-16BE, as the guest dsm runtime expects. */
static void setHoldTextUcs2be(const char *text) {
    if (g_holdText != NULL) {
        my_freeExt(g_holdText);
        g_holdText = NULL;
    }
    if (text == NULL) {
        text = "\0\0";
    }
    size_t len = ucs2beLenBytes(text) + 2;
    g_holdText = (char *)my_mallocExt((uint32_t)len);
    if (g_holdText != NULL) {
        memcpy(g_holdText, text, len);
    }
}

static void setHoldTextUtf8(const char *text) {
    char *be = utf8ToUcs2be(text);
    if (g_holdText != NULL) {
        my_freeExt(g_holdText);
        g_holdText = NULL;
    }
    g_holdText = be;
}

int32_t editCreate(const char *title, const char *text, int32_t type, int32_t max_size) {
    char *t = ucs2beToUtf8((const uint8_t *)title);
    char *x = ucs2beToUtf8((const uint8_t *)text);
    setHoldTextUcs2be(text);
    jniShowEdit(t, x, type, max_size);
    free(t);
    free(x);
    return 1234;
}

int32_t editRelease(int32_t edit) {
    jniHideDialog();
    if (g_holdText != NULL) {
        my_freeExt(g_holdText);
        g_holdText = NULL;
    }
    return MR_SUCCESS;
}

char *editGetText(int32_t edit) {
    return g_holdText;
}

/* ------------------------------------------------------------------ */
/* Graphics                                                           */
/* ------------------------------------------------------------------ */

void guiDrawBitmap(uint16_t *bmp, int32_t x, int32_t y, int32_t w, int32_t h) {
    if (bmp == NULL || w <= 0 || h <= 0) {
        return;
    }
    pthread_mutex_lock(&g_fbLock);
    if (g_frame == NULL) {
        pthread_mutex_unlock(&g_fbLock);
        return;
    }

    int32_t x0 = x < 0 ? 0 : x;
    int32_t y0 = y < 0 ? 0 : y;
    int32_t x1 = x + w;
    int32_t y1 = y + h;
    if (x1 > g_frameWidth) {
        x1 = g_frameWidth;
    }
    if (y1 > g_frameHeight) {
        y1 = g_frameHeight;
    }
    if (x0 >= x1 || y0 >= y1) {
        pthread_mutex_unlock(&g_fbLock);
        return;
    }

    /*
     * mr_drawBitmap() hands us the mythroad screen cache: a screen-sized
     * 16bpp RGB565 buffer addressed with absolute x/y coordinates, not a
     * tightly packed w*h sprite.  Its stride is the *runtime* screen width,
     * which the patched cfunction.ext reads from SCREEN_INFO_ADDRESS.  The
     * Java side uses an RGB_565 bitmap too, so the rows can be copied
     * directly without a per-pixel 565->ARGB conversion.
     */
    size_t rowBytes = (size_t)(x1 - x0) * sizeof(uint16_t);
    for (int32_t dy = y0; dy < y1; dy++) {
        const uint16_t *src = bmp + dy * g_frameWidth + x0;
        uint16_t *dst = g_frame + dy * g_frameWidth + x0;
        memcpy(dst, src, rowBytes);
    }
    g_frameDirty = 1;
    pthread_mutex_unlock(&g_fbLock);
}

/* ------------------------------------------------------------------ */
/* Timer (runs on the emulator thread)                                 */
/* ------------------------------------------------------------------ */

int32_t timerStart(uint16_t t) {
    pthread_mutex_lock(&g_queueLock);
    pthread_mutex_lock(&g_timerLock);
    g_timerBaseInterval = (t == 0) ? 1 : t;
    g_timerInterval = scaledTimerInterval(g_timerBaseInterval);
    g_nextTimer = nowMs() + g_timerInterval;
#if defined(MRPBOX_DIAGNOSTICS) && defined(__ANDROID__)
    {
        static int timerLogs = 0;
        if (timerLogs < 40) {
            __android_log_print(ANDROID_LOG_ERROR, "MRPBoxDiag",
                                "timerStart t=%u scaled=%d speed=%d",
                                (unsigned)t, g_timerInterval, g_speedPercent);
            timerLogs++;
        }
    }
#endif
    pthread_mutex_unlock(&g_timerLock);
    pthread_cond_signal(&g_queueCond);
    pthread_mutex_unlock(&g_queueLock);
    return MR_SUCCESS;
}

int32_t timerStop() {
    pthread_mutex_lock(&g_queueLock);
    pthread_mutex_lock(&g_timerLock);
    g_timerBaseInterval = 0;
    g_timerInterval = 0;
    g_nextTimer = 0;
    pthread_mutex_unlock(&g_timerLock);
    pthread_mutex_unlock(&g_queueLock);
    return MR_SUCCESS;
}

static int scaledTimerInterval(int base) {
    int speed = g_speedPercent;
    if (speed < MIN_SPEED_PERCENT) {
        speed = MIN_SPEED_PERCENT;
    } else if (speed > MAX_SPEED_PERCENT) {
        speed = MAX_SPEED_PERCENT;
    }
    int interval = (int)((int64_t)base * 100 / speed);
    if (interval < 1) {
        interval = 1;
    }
    return interval;
}

/* ------------------------------------------------------------------ */
/* Input queue                                                         */
/* ------------------------------------------------------------------ */

static void enqueue(int type, int a, int b, int c, char *text) {
    pthread_mutex_lock(&g_queueLock);
    /*
     * Touch screens emit far more ACTION_MOVE events than the guest needs.
     * Coalesce consecutive mouse-move events so a slow device does not spend
     * its time replaying every intermediate pixel of a swipe.
     */
    if (type == EV_MOUSE && a == MR_MOUSE_MOVE && g_queueHead != g_queueTail) {
        int last = (g_queueTail + EVENT_QUEUE_SIZE - 1) % EVENT_QUEUE_SIZE;
        if (g_queue[last].type == EV_MOUSE && g_queue[last].a == MR_MOUSE_MOVE) {
            g_queue[last].b = b;
            g_queue[last].c = c;
            pthread_cond_signal(&g_queueCond);
            pthread_mutex_unlock(&g_queueLock);
            free(text);
            return;
        }
    }
    int next = (g_queueTail + 1) % EVENT_QUEUE_SIZE;
    if (next == g_queueHead) {
        /* queue full: drop this event */
        pthread_mutex_unlock(&g_queueLock);
        free(text);
        return;
    }
    g_queue[g_queueTail].type = type;
    g_queue[g_queueTail].a = a;
    g_queue[g_queueTail].b = b;
    g_queue[g_queueTail].c = c;
    g_queue[g_queueTail].text = text;
    g_queueTail = next;
    pthread_cond_signal(&g_queueCond);
    pthread_mutex_unlock(&g_queueLock);
}

/* ------------------------------------------------------------------ */
/* Emulator thread                                                     */
/* ------------------------------------------------------------------ */

/*
 * A game frame may consist of many mr_drawBitmap() calls (background,
 * sprites, text).  Publish the completed frame only after the timer/event
 * callback that produced it has returned, so the render thread never
 * snapshots a half-drawn screen.
 */
static void guiCommitFrame(void) {
    pthread_mutex_lock(&g_fbLock);
    if (g_frameDirty) {
        g_frameDirty = 0;
        g_frameSeq++;
    }
    pthread_mutex_unlock(&g_fbLock);
}

static void dispatchEvent(EmuEvent *ev) {
    switch (ev->type) {
        case EV_KEY:
            event(ev->a, ev->b, 0);
            break;
        case EV_MOUSE:
            event(ev->a, ev->b, ev->c);
            break;
        case EV_DIALOG:
            if (ev->text != NULL) {
                setHoldTextUtf8(ev->text);
            }
            event(MR_DIALOG_EVENT, ev->a, 0);
            break;
        case EV_PAUSE:
            pauseEmulator();
            break;
        case EV_RESUME:
            resumeEmulator();
            break;
        case EV_EXIT_EVENT:
            event(MR_EVENT_EXIT, 0, 0);
            break;
        default:
            break;
    }
    free(ev->text);
    ev->text = NULL;
}

static void *emuThreadMain(void *arg) {
    char *dir = (char *)arg;
    chdir(dir);
    free(dir);

    /*
     * Leave the emulator thread at the process default priority.  Several
     * titles busy-poll the platform time APIs; a negative nice value made the
     * polling thread starve the UI and frame uploads on slower devices.
     */
    setpriority(PRIO_PROCESS, 0, 0);

    int r = startEmulator();
    if (r != MR_SUCCESS) {
        jniShowDialog("启动失败", "无法初始化 MRP 模拟器，请查看日志。", 0);
        return NULL;
    }
    guiCommitFrame();

    for (;;) {
        pthread_mutex_lock(&g_queueLock);
        while (!g_stop && g_queueHead == g_queueTail) {
            pthread_mutex_lock(&g_timerLock);
            int interval = g_timerInterval;
            int64_t next = g_nextTimer;
            pthread_mutex_unlock(&g_timerLock);

            if (interval > 0) {
                int64_t now = nowMs();
                if (next > now) {
                    int64_t delta = next - now;
                    struct timespec ts;
                    clock_gettime(CLOCK_REALTIME, &ts);
                    ts.tv_sec += delta / 1000;
                    ts.tv_nsec += (delta % 1000) * 1000000L;
                    if (ts.tv_nsec >= 1000000000L) {
                        ts.tv_sec++;
                        ts.tv_nsec -= 1000000000L;
                    }
                    pthread_cond_timedwait(&g_queueCond, &g_queueLock, &ts);
                    continue;
                }
                break;
            } else {
                pthread_cond_wait(&g_queueCond, &g_queueLock);
            }
        }
        if (g_stop) {
            pthread_mutex_unlock(&g_queueLock);
            break;
        }

        EmuEvent evs[64];
        int n = 0;
        while (g_queueHead != g_queueTail && n < 64) {
            evs[n++] = g_queue[g_queueHead];
            g_queueHead = (g_queueHead + 1) % EVENT_QUEUE_SIZE;
        }

        int doTimer = 0;
        pthread_mutex_lock(&g_timerLock);
        if (g_timerInterval > 0 && nowMs() >= g_nextTimer) {
            doTimer = 1;
            g_nextTimer = nowMs() + g_timerInterval;
        }
        pthread_mutex_unlock(&g_timerLock);
        pthread_mutex_unlock(&g_queueLock);

        for (int i = 0; i < n; i++) {
            dispatchEvent(&evs[i]);
        }
        if (doTimer) {
            timer();
        }
        guiCommitFrame();
    }

    return NULL;
}

/* ------------------------------------------------------------------ */
/* JNI entry points                                                    */
/* ------------------------------------------------------------------ */

JNIEXPORT void JNICALL
Java_com_mrpbox_emulator_EmulatorActivity_nativeStart(JNIEnv *env, jclass clazz,
                                                   jstring filesDir, jstring mrpPath) {
    if (g_started) {
        return;
    }
    (*env)->GetJavaVM(env, &g_vm);
    if (g_activityClass == NULL) {
        g_activityClass = (jclass)(*env)->NewGlobalRef(env, clazz);
        g_midShowDialog = (*env)->GetStaticMethodID(env, clazz, "showDialogFromNative",
                                                    "(Ljava/lang/String;Ljava/lang/String;I)V");
        g_midShowEdit = (*env)->GetStaticMethodID(env, clazz, "showEditFromNative",
                                                  "(Ljava/lang/String;Ljava/lang/String;II)V");
        g_midHideDialog = (*env)->GetStaticMethodID(env, clazz, "hideDialogFromNative", "()V");
        g_midExit = (*env)->GetStaticMethodID(env, clazz, "exitFromNative", "()V");
        g_midPlaySound = (*env)->GetStaticMethodID(env, clazz, "playSoundFromNative", "(I[BI)I");
        g_midStopSound = (*env)->GetStaticMethodID(env, clazz, "stopSoundFromNative", "(I)I");
        // Callback lookup failure is handled by the per-call null checks.
    }

    const char *dir = (*env)->GetStringUTFChars(env, filesDir, NULL);
    char *dirCopy = strdup(dir ? dir : "");
    (*env)->ReleaseStringUTFChars(env, filesDir, dir);

    if (mrpPath != NULL) {
        const char *path = (*env)->GetStringUTFChars(env, mrpPath, NULL);
        if (path != NULL) {
            setStartupMrpPath(path);
            (*env)->ReleaseStringUTFChars(env, mrpPath, path);
        }
    } else {
        setStartupMrpPath(NULL);
    }

    g_stop = 0;
    g_started = 1;

    int frameWidth = clampDimension(g_pendingWidth);
    int frameHeight = clampDimension(g_pendingHeight);
    int framePixels = frameWidth * frameHeight;

    pthread_mutex_lock(&g_fbLock);
    free(g_frame);
    g_frame = NULL;
    g_frameFront = NULL;
    g_frame = (uint16_t *)malloc((size_t)framePixels * 2 * sizeof(uint16_t));
    if (g_frame == NULL) {
        g_frameWidth = SCREEN_WIDTH;
        g_frameHeight = SCREEN_HEIGHT;
        g_framePixels = SCREEN_WIDTH * SCREEN_HEIGHT;
        frameWidth = g_frameWidth;
        frameHeight = g_frameHeight;
        framePixels = g_framePixels;
        g_frame = (uint16_t *)malloc((size_t)framePixels * 2 * sizeof(uint16_t));
    }
    if (g_frame != NULL) {
        g_frameWidth = frameWidth;
        g_frameHeight = frameHeight;
        g_framePixels = framePixels;
        g_frameFront = g_frame + g_framePixels;
        memset(g_frame, 0, (size_t)g_framePixels * 2 * sizeof(uint16_t));
    }
    g_frameSeq = 0;
    g_lastCopiedSeq = 0;
    g_frameDirty = 0;
    pthread_mutex_unlock(&g_fbLock);

    setScreenResolution(g_frameWidth, g_frameHeight);

    pthread_attr_t attr;
    pthread_attr_init(&attr);
    pthread_attr_setstacksize(&attr, 2 * 1024 * 1024);
    int ret = pthread_create(&g_emuThread, &attr, emuThreadMain, dirCopy);
    pthread_attr_destroy(&attr);
    if (ret != 0) {
        free(dirCopy);
        g_started = 0;
    }
}

JNIEXPORT void JNICALL
Java_com_mrpbox_emulator_EmulatorActivity_nativeStop(JNIEnv *env, jclass clazz) {
    g_stop = 1;
    pthread_mutex_lock(&g_queueLock);
    pthread_cond_broadcast(&g_queueCond);
    pthread_mutex_unlock(&g_queueLock);
}

JNIEXPORT void JNICALL
Java_com_mrpbox_emulator_EmulatorActivity_nativeConfigure(JNIEnv *env, jclass clazz,
                                                       jint memoryMb, jint speedPercent,
                                                       jint screenWidth, jint screenHeight) {
    setMemorySizeMb((int)memoryMb);
    if (speedPercent < MIN_SPEED_PERCENT) {
        speedPercent = MIN_SPEED_PERCENT;
    } else if (speedPercent > MAX_SPEED_PERCENT) {
        speedPercent = MAX_SPEED_PERCENT;
    }
    g_speedPercent = (int)speedPercent;
    g_pendingWidth = clampDimension((int)screenWidth);
    g_pendingHeight = clampDimension((int)screenHeight);
    setScreenResolution(g_pendingWidth, g_pendingHeight);
}

JNIEXPORT void JNICALL
Java_com_mrpbox_emulator_EmulatorActivity_nativeSetSpeed(JNIEnv *env, jclass clazz,
                                                      jint speedPercent) {
    if (speedPercent < MIN_SPEED_PERCENT) {
        speedPercent = MIN_SPEED_PERCENT;
    } else if (speedPercent > MAX_SPEED_PERCENT) {
        speedPercent = MAX_SPEED_PERCENT;
    }
    pthread_mutex_lock(&g_queueLock);
    pthread_mutex_lock(&g_timerLock);
    g_speedPercent = (int)speedPercent;
    if (g_timerBaseInterval > 0) {
        g_timerInterval = scaledTimerInterval(g_timerBaseInterval);
        g_nextTimer = nowMs() + g_timerInterval;
    }
    pthread_mutex_unlock(&g_timerLock);
    pthread_cond_broadcast(&g_queueCond);
    pthread_mutex_unlock(&g_queueLock);
}

JNIEXPORT void JNICALL
Java_com_mrpbox_emulator_EmulatorActivity_nativeKey(JNIEnv *env, jclass clazz, jint action, jint key) {
    enqueue(EV_KEY, action, key, 0, NULL);
}

JNIEXPORT void JNICALL
Java_com_mrpbox_emulator_EmulatorActivity_nativeMouse(JNIEnv *env, jclass clazz, jint action, jint x, jint y) {
    enqueue(EV_MOUSE, action, x, y, NULL);
}

JNIEXPORT void JNICALL
Java_com_mrpbox_emulator_EmulatorActivity_nativeDialogResult(JNIEnv *env, jclass clazz, jint key, jstring text) {
    char *copy = NULL;
    if (text != NULL) {
        const char *s = (*env)->GetStringUTFChars(env, text, NULL);
        if (s != NULL) {
            copy = strdup(s);
            (*env)->ReleaseStringUTFChars(env, text, s);
        }
    }
    enqueue(EV_DIALOG, key, 0, 0, copy);
}

JNIEXPORT void JNICALL
Java_com_mrpbox_emulator_EmulatorActivity_nativePause(JNIEnv *env, jclass clazz) {
    enqueue(EV_PAUSE, 0, 0, 0, NULL);
}

JNIEXPORT void JNICALL
Java_com_mrpbox_emulator_EmulatorActivity_nativeResume(JNIEnv *env, jclass clazz) {
    enqueue(EV_RESUME, 0, 0, 0, NULL);
}

JNIEXPORT jobjectArray JNICALL
Java_com_mrpbox_emulator_SafeFiles_nativeListDir(JNIEnv *env, jclass clazz, jstring path) {
    if (path == NULL) {
        return NULL;
    }
    const char *dirPath = (*env)->GetStringUTFChars(env, path, NULL);
    if (dirPath == NULL) {
        return NULL;
    }
    DIR *dir = opendir(dirPath);
    (*env)->ReleaseStringUTFChars(env, path, dirPath);
    if (dir == NULL) {
        return NULL;
    }

    int count = 0;
    struct dirent *entry;
    while ((entry = readdir(dir)) != NULL) {
        if (strcmp(entry->d_name, ".") == 0 || strcmp(entry->d_name, "..") == 0) {
            continue;
        }
        count++;
    }
    rewinddir(dir);

    jclass byteArrayClass = (*env)->FindClass(env, "[B");
    if (byteArrayClass == NULL) {
        closedir(dir);
        return NULL;
    }
    jobjectArray result = (*env)->NewObjectArray(env, count, byteArrayClass, NULL);
    if (result == NULL) {
        closedir(dir);
        return NULL;
    }

    int index = 0;
    while (index < count && (entry = readdir(dir)) != NULL) {
        if (strcmp(entry->d_name, ".") == 0 || strcmp(entry->d_name, "..") == 0) {
            continue;
        }
        jsize length = (jsize)strlen(entry->d_name);
        jbyteArray bytes = (*env)->NewByteArray(env, length);
        if (bytes == NULL) {
            break;
        }
        (*env)->SetByteArrayRegion(env, bytes, 0, length,
                                   (const jbyte *)entry->d_name);
        (*env)->SetObjectArrayElement(env, result, index, bytes);
        (*env)->DeleteLocalRef(env, bytes);
        index++;
    }
    closedir(dir);
    return result;
}

JNIEXPORT jboolean JNICALL
Java_com_mrpbox_emulator_EmulatorActivity_nativeCopyFrame(JNIEnv *env, jclass clazz, jobject bitmap) {
    if (bitmap == NULL) {
        return JNI_FALSE;
    }
    pthread_mutex_lock(&g_fbLock);
    if (g_frame == NULL || g_frameFront == NULL || g_frameSeq == g_lastCopiedSeq) {
        pthread_mutex_unlock(&g_fbLock);
        return JNI_FALSE;
    }

    /*
     * Snapshot the completed frame by swapping the back/front buffers.  The
     * emulator can immediately keep drawing into the new back buffer while
     * this thread uploads the snapshot, so the frame lock is only held for
     * the pointer swap, not for the whole bitmap copy.
     */
    uint16_t *snapshot = g_frame;
    g_frame = g_frameFront;
    g_frameFront = snapshot;
    /*
     * The game may only redraw a dirty rectangle (some titles update just the
     * bottom half of the screen each frame).  The two native buffers must
     * therefore start from the same content after a flip; otherwise the
     * untouched rows alternate between the old and new buffer and the screen
     * flickers between two half-updated images.  Re-sync the new back buffer
     * from the snapshot before releasing the lock.
     */
    memcpy(g_frame, snapshot,
           (size_t) g_frameWidth * g_frameHeight * sizeof(uint16_t));
    g_lastCopiedSeq = g_frameSeq;
    int snapshotWidth = g_frameWidth;
    int snapshotHeight = g_frameHeight;
    pthread_mutex_unlock(&g_fbLock);

    AndroidBitmapInfo info;
    if (AndroidBitmap_getInfo(env, bitmap, &info) != ANDROID_BITMAP_RESULT_SUCCESS ||
        info.format != ANDROID_BITMAP_FORMAT_RGB_565 ||
        (int)info.width < snapshotWidth || (int)info.height < snapshotHeight) {
        return JNI_FALSE;
    }

    void *pixels = NULL;
    if (AndroidBitmap_lockPixels(env, bitmap, &pixels) != ANDROID_BITMAP_RESULT_SUCCESS ||
        pixels == NULL) {
        return JNI_FALSE;
    }

    size_t rowBytes = (size_t)snapshotWidth * sizeof(uint16_t);
    for (int y = 0; y < snapshotHeight; y++) {
        memcpy((uint8_t *)pixels + (size_t)y * info.stride,
               snapshot + (size_t)y * snapshotWidth, rowBytes);
    }
    AndroidBitmap_unlockPixels(env, bitmap);
    return JNI_TRUE;
}

JNIEXPORT jint JNICALL
Java_com_mrpbox_emulator_EmulatorActivity_nativeGetFrameWidth(JNIEnv *env, jclass clazz) {
    return g_frameWidth;
}

JNIEXPORT jint JNICALL
Java_com_mrpbox_emulator_EmulatorActivity_nativeGetFrameHeight(JNIEnv *env, jclass clazz) {
    return g_frameHeight;
}

/* ------------------------------------------------------------------ */
/* Hooks used by the shared emulator core                              */
/* ------------------------------------------------------------------ */

void platformExit(void) {
    jniExit();
    g_stop = 1;
    pthread_mutex_lock(&g_queueLock);
    pthread_cond_broadcast(&g_queueCond);
    pthread_mutex_unlock(&g_queueLock);
}
