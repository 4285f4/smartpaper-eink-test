package com.eink.test;

import android.content.ContentResolver;
import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;

import java.lang.reflect.Method;

/**
 * Reflection-based wrapper for the system {@code EinkManager} service.
 *
 * <p>The EinkManager is obtained via {@code Context.getSystemService("eink")}
 * and its methods are invoked through reflection. This approach mirrors the
 * technique used by KOReader's android-luajit-launcher project.
 *
 * <h3>Available operations</h3>
 * <ul>
 *   <li>{@link #screenRefresh(boolean, int)} — trigger a full-screen refresh</li>
 *   <li>{@link #sendHwcCmd(int, int[])} — send a raw HWC command to the e-ink driver</li>
 *   <li>{@link #setScreenMode(int)} — change the refresh mode (Clear / Smooth / Speed)</li>
 * </ul>
 *
 * <h3>Known limitations</h3>
 * <ul>
 *   <li>{@code sendOneFullFrame()} is blocked by SELinux on Lenovo devices.</li>
 *   <li>The restricted setting {@code eink_screen_mode} cannot be written by
 *       third-party apps, so the Quick Settings panel will not stay in sync.</li>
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

        // Cache: screenRefresh(boolean afterWindowHide, int reserved)
        try {
            mScreenRefresh = mEinkManagerClass.getMethod(
                    "screenRefresh", boolean.class, int.class);
            Log.d(TAG, "Found screenRefresh");
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "screenRefresh not found");
        }

        // Cache: sendHwcCmd(int cmd, int[] params)
        try {
            mSendHwcCmd = mEinkManagerClass.getMethod(
                    "sendHwcCmd", int.class, int[].class);
            Log.d(TAG, "Found sendHwcCmd");
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "sendHwcCmd not found");
        }
    }

    /** Returns {@code true} if the EinkManager service was obtained. */
    public boolean isAvailable() {
        return mAvailable;
    }

    /**
     * Trigger a full-screen refresh via {@code EinkManager.screenRefresh()}.
     *
     * @param afterWindowHide If {@code true}, the refresh happens after the
     *                        current window is hidden.
     * @param reserved        Reserved parameter (typically 1).
     * @return {@code true} if the method was invoked without error.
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
     * Send a raw HWC command to the e-ink driver via
     * {@code EinkManager.sendHwcCmd()}.
     *
     * @param cmd    Command ID (e.g. 2001 = EINK_CMD_SET_SCREENMODE)
     * @param params Command parameters
     * @return {@code true} if the method was invoked without error.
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

    /**
     * Set the e-ink screen refresh mode via {@code sendHwcCmd(2001, [mode, 1])}.
     *
     * <p>After changing the driver mode, this method also attempts to sync the
     * value to {@code Settings.System("eink_screen_mode")} so that the system
     * Quick Settings panel stays in sync. On Lenovo ROMs this sync is blocked
     * for third-party apps, so the attempt will likely fail.
     *
     * @param mode 0 = Clear (清晰), 1 = Smooth (流畅), 2 = Speed (快速)
     * @return {@code true} if the driver command was sent successfully.
     */
    public boolean setScreenMode(int mode) {
        boolean success = sendHwcCmd(2001, new int[]{mode, 1});
        if (success) {
            boolean synced = trySyncScreenMode(mode);
            Log.d(TAG, "setScreenMode: driver=OK, sync=" + (synced ? "OK" : "FAIL"));
        }
        return success;
    }

    /**
     * Attempt to write the screen mode to {@code Settings.System} so that the
     * system Quick Settings panel reflects the change. Four approaches are
     * tried in order; the first one that succeeds short-circuits.
     *
     * <p>On Lenovo devices with Android 11, all four methods are typically
     * blocked by the SettingsProvider's restricted-settings enforcement.
     *
     * @param mode The mode value to write (0, 1, or 2).
     * @return {@code true} if the value was successfully written and verified.
     */
    private boolean trySyncScreenMode(int mode) {
        if (mContext == null) return false;
        ContentResolver resolver = mContext.getContentResolver();

        // Approach 1: ContentResolver.call() — different code path in
        // SettingsProvider, may bypass the restriction.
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

        // Approach 2: putFloat — different data type, may bypass the
        // type-specific restriction.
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

        // Approach 3: putString — yet another data type.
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

        // Approach 4: EinkManager.setSysProperty() — route the write through
        // the system EinkManager service which may have higher privileges.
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
