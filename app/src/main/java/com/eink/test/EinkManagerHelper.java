package com.eink.test;

import android.content.ContentResolver;
import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;

import java.lang.reflect.Method;

/**
 * 通过反射访问系统 EinkManager 服务的辅助类。
 * Reflection-based wrapper for the system {@code EinkManager} service.
 *
 * <p>EinkManager 通过 {@code Context.getSystemService("eink")} 获取，
 * 然后通过反射调用其方法。这种做法参考了 KOReader android-luajit-launcher 项目。
 * The EinkManager is obtained via {@code Context.getSystemService("eink")}
 * and its methods are invoked through reflection. This mirrors the technique
 * used by KOReader's android-luajit-launcher project.
 *
 * <h3>可用操作 / Available operations</h3>
 * <ul>
 *   <li>{@link #screenRefresh(boolean, int)} — 触发全屏刷新 / Trigger a full-screen refresh</li>
 *   <li>{@link #sendHwcCmd(int, int[])} — 向 e-ink 驱动发送原始 HWC 命令 / Send a raw HWC command</li>
 *   <li>{@link #setScreenMode(int)} — 切换刷新模式（清晰/流畅/快速）/ Change refresh mode</li>
 * </ul>
 *
 * <h3>已知限制 / Known limitations</h3>
 * <ul>
 *   <li>{@code sendOneFullFrame()} 在联想设备上被 SELinux 阻止。
 *       Blocked by SELinux on Lenovo devices.</li>
 *   <li>受限制的设置 {@code eink_screen_mode} 无法被第三方 app 写入，
 *       因此快速设置面板不会同步更新。
 *       The restricted setting cannot be written by third-party apps,
 *       so the Quick Settings panel will not stay in sync.</li>
 * </ul>
 */
public class EinkManagerHelper {

    private static final String TAG = "EinkManagerHelper";

    private final Context mContext;
    private Object mEinkManager;
    private Class<?> mEinkManagerClass;

    private Method mScreenRefresh;
    private Method mSendHwcCmd;

    private boolean mAvailable = false;
    private String mServiceInfo = "";

    public EinkManagerHelper(Context context) {
        mContext = context.getApplicationContext();
        try {
            initService();
            mAvailable = true;
            Log.d(TAG, "EinkManager connected: " + mServiceInfo);
        } catch (Exception e) {
            Log.w(TAG, "EinkManager unavailable: " + e.getMessage());
            mServiceInfo = "unavailable: " + e.getMessage();
            mAvailable = false;
        }
    }

    /**
     * 通过反射获取 EinkManager 实例，并缓存需要的 Method 对象。
     * Obtain the EinkManager instance via reflection and cache the
     * {@link Method} handles we need.
     */
    private void initService() throws Exception {
        mEinkManagerClass = Class.forName("android.os.EinkManager");

        Method getSystemService = mContext.getClass()
                .getMethod("getSystemService", String.class);
        mEinkManager = getSystemService.invoke(mContext, "eink");

        if (mEinkManager == null) {
            throw new RuntimeException("getSystemService('eink') returned null");
        }

        mServiceInfo = mEinkManager.getClass().getName();

        // 缓存 screenRefresh(boolean afterWindowHide, int reserved)
        try {
            mScreenRefresh = mEinkManagerClass.getMethod(
                    "screenRefresh", boolean.class, int.class);
            Log.d(TAG, "Found screenRefresh");
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "screenRefresh not found");
        }

        // 缓存 sendHwcCmd(int cmd, int[] params)
        try {
            mSendHwcCmd = mEinkManagerClass.getMethod(
                    "sendHwcCmd", int.class, int[].class);
            Log.d(TAG, "Found sendHwcCmd");
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "sendHwcCmd not found");
        }
    }

    /** EinkManager 服务是否可用 / Returns {@code true} if the service was obtained. */
    public boolean isAvailable() {
        return mAvailable;
    }

    /**
     * 触发全屏刷新。
     * Trigger a full-screen refresh via {@code EinkManager.screenRefresh()}.
     *
     * @param afterWindowHide 如果为 true，则在当前窗口隐藏后刷新。
     *                        If {@code true}, the refresh happens after the current window is hidden.
     * @param reserved        保留参数，通常传 1。Reserved parameter (typically 1).
     * @return 调用是否成功 / {@code true} if the method was invoked without error.
     */
    public boolean screenRefresh(boolean afterWindowHide, int reserved) {
        if (!mAvailable || mScreenRefresh == null) return false;
        try {
            mScreenRefresh.invoke(mEinkManager, afterWindowHide, reserved);
            Log.d(TAG, "screenRefresh: afterWindowHide=" + afterWindowHide
                    + ", reserved=" + reserved);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "screenRefresh failed: " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * 向 e-ink 驱动发送原始 HWC 命令。
     * Send a raw HWC command to the e-ink driver via
     * {@code EinkManager.sendHwcCmd()}.
     *
     * @param cmd    命令 ID，例如 2001 = EINK_CMD_SET_SCREENMODE
     *               Command ID (e.g. 2001 = EINK_CMD_SET_SCREENMODE)
     * @param params 命令参数 / Command parameters
     * @return 调用是否成功 / {@code true} if the method was invoked without error.
     */
    public boolean sendHwcCmd(int cmd, int[] params) {
        if (!mAvailable || mSendHwcCmd == null) return false;
        try {
            mSendHwcCmd.invoke(mEinkManager, cmd, params);
            Log.d(TAG, "sendHwcCmd: cmd=" + cmd);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "sendHwcCmd failed: " + e.getMessage(), e);
            return false;
        }
    }

    // ========================================================================
    //  设置屏幕刷新模式 / Set e-ink screen refresh mode
    // ========================================================================

    /**
     * 设置 e-ink 屏幕刷新模式。
     * Set the e-ink screen refresh mode.
     *
     * <p><b>当前可用方案 / Working approach：</b>
     * 通过 {@code sendHwcCmd(2001, [mode, 1])} 直接修改 e-ink 驱动的刷新模式。
     * 该方法可以正确切换清晰/流畅/快速三种模式，但有一个限制：
     * <b>系统的快速设置面板不会同步更新</b>，因为第三方 app 无法写入受限制的
     * {@code eink_screen_mode} 设置项。
     *
     * <p>Uses {@code sendHwcCmd(2001, [mode, 1])} to change the e-ink driver
     * mode directly. This correctly switches between Clear / Smooth / Speed,
     * but with one limitation: <b>the system Quick Settings panel will not
     * sync</b>, because third-party apps cannot write to the restricted
     * {@code eink_screen_mode} setting.
     *
     * @param mode 0 = 清晰 Clear, 1 = 流畅 Smooth, 2 = 快速 Speed
     * @return 驱动命令是否成功发送 / {@code true} if the driver command was sent.
     */
    public boolean setScreenMode(int mode) {
        return sendHwcCmd(2001, new int[]{mode, 1});
    }

    // ========================================================================
    //  以下代码仅供学习参考，实际调用会被 SettingsProvider 拦截
    //  The following code is for educational reference only.
    //  Calling these methods will be blocked by SettingsProvider.
    // ========================================================================

    /**
     * 【参考代码 — 不会正常工作】
     * 通过 Settings.System 写入 eink_screen_mode，与系统 QuickSettingManager
     * 使用相同的方式。
     *
     * [REFERENCE — DOES NOT WORK]
     * Write eink_screen_mode via Settings.System, using the same approach as
     * the system QuickSettingManager. On Lenovo devices with Android 11, this
     * throws {@code IllegalArgumentException} or silently fails because
     * SettingsProvider enforces a restricted-settings whitelist for
     * third-party apps.
     *
     * <p>异常信息 / Error message:
     * "You cannot keep your settings in the secure settings for
     * non-platform signed apps"
     *
     * @param mode 0 = Clear, 1 = Smooth, 2 = Speed
     */
    @SuppressWarnings("unused")
    private void setScreenModeViaSettings(int mode) {
        // 这段代码永远不会成功，仅作为教学参考
        // This code will never succeed — kept for educational reference only
        ContentResolver resolver = mContext.getContentResolver();
        Settings.System.putInt(resolver, "eink_screen_mode", mode);
    }

    /**
     * 【参考代码 — 不会正常工作】
     * 尝试通过多种方式同步屏幕模式到 Settings.System，使快速设置面板更新。
     * 在联想 Android 11 设备上，所有方法均被 SettingsProvider 的限制机制阻止。
     *
     * [REFERENCE — DOES NOT WORK]
     * Attempt to sync the screen mode to Settings.System so the Quick Settings
     * panel reflects the change. On Lenovo Android 11 devices, all four
     * approaches are blocked by the SettingsProvider's restricted-settings
     * enforcement.
     *
     * <p>已尝试的方法 / Approaches tried:
     * <ol>
     *   <li>{@code ContentResolver.call()} — 不同的代码路径 / Different code path</li>
     *   <li>{@code Settings.System.putFloat()} — 不同的数据类型 / Different data type</li>
     *   <li>{@code Settings.System.putString()} — 不同的数据类型 / Different data type</li>
     *   <li>{@code EinkManager.setSysProperty()} — 通过系统服务 / Via system service</li>
     * </ol>
     *
     * @param mode The mode value to write (0, 1, or 2).
     * @return Whether the value was successfully written (always {@code false} on Lenovo).
     */
    @SuppressWarnings("unused")
    private boolean trySyncScreenMode(int mode) {
        if (mContext == null) return false;
        ContentResolver resolver = mContext.getContentResolver();

        // 方法 1 / Approach 1: ContentResolver.call()
        // 不同的代码路径，可能绕过限制
        // Different code path in SettingsProvider, may bypass the restriction
        try {
            Bundle args = new Bundle();
            args.putInt("value", mode);
            resolver.call(Settings.System.CONTENT_URI,
                    "PUT_int", "eink_screen_mode", args);
            int readBack = Settings.System.getInt(
                    resolver, "eink_screen_mode", -1);
            if (readBack == mode) {
                Log.d(TAG, "trySyncScreenMode: call() succeeded!");
                return true;
            }
        } catch (Exception e) {
            Log.d(TAG, "trySyncScreenMode: call() failed: " + e.getMessage());
        }

        // 方法 2 / Approach 2: putFloat()
        // 不同的数据类型，可能绕过类型限制
        // Different data type, may bypass the type-specific restriction
        try {
            Settings.System.putFloat(resolver, "eink_screen_mode", (float) mode);
            float readBack = Settings.System.getFloat(
                    resolver, "eink_screen_mode", -1f);
            if (readBack == (float) mode) {
                Log.d(TAG, "trySyncScreenMode: putFloat succeeded!");
                return true;
            }
        } catch (Exception e) {
            Log.d(TAG, "trySyncScreenMode: putFloat failed: " + e.getMessage());
        }

        // 方法 3 / Approach 3: putString()
        // 另一种数据类型
        // Yet another data type
        try {
            Settings.System.putString(resolver,
                    "eink_screen_mode", String.valueOf(mode));
            String readBack = Settings.System.getString(
                    resolver, "eink_screen_mode");
            if (String.valueOf(mode).equals(readBack)) {
                Log.d(TAG, "trySyncScreenMode: putString succeeded!");
                return true;
            }
        } catch (Exception e) {
            Log.d(TAG, "trySyncScreenMode: putString failed: " + e.getMessage());
        }

        // 方法 4 / Approach 4: EinkManager.setSysProperty()
        // 通过系统 EinkManager 服务写入，可能有更高权限
        // Route the write through the system EinkManager service
        try {
            Method setSysProperty = mEinkManagerClass.getMethod(
                    "setSysProperty", String.class, String.class);
            setSysProperty.invoke(mEinkManager,
                    "eink_screen_mode", String.valueOf(mode));
            int readBack = Settings.System.getInt(
                    resolver, "eink_screen_mode", -1);
            if (readBack == mode) {
                Log.d(TAG, "trySyncScreenMode: setSysProperty succeeded!");
                return true;
            }
        } catch (Exception e) {
            Log.d(TAG, "trySyncScreenMode: setSysProperty failed: " + e.getMessage());
        }

        Log.d(TAG, "trySyncScreenMode: all 4 methods failed");
        return false;
    }

    /**
     * 返回服务连接状态的可读摘要。
     * Return a human-readable summary of the service connection state.
     */
    public String getServiceInfo() {
        if (!mAvailable) return "EinkManager unavailable: " + mServiceInfo;
        StringBuilder sb = new StringBuilder("EinkManager connected: ");
        sb.append(mServiceInfo);
        sb.append(" | screenRefresh=").append(mScreenRefresh != null ? "✓" : "✗");
        sb.append(" sendHwcCmd=").append(mSendHwcCmd != null ? "✓" : "✗");
        return sb.toString();
    }
}
