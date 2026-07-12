package com.eink.test;

import android.content.ContentResolver;
import android.content.Context;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;

import java.lang.reflect.Method;

/**
 * 通过反射访问系统 EinkManager 服务。
 *
 * 参考 KOReader android-luajit-launcher 的实现：
 * 使用 Context.getSystemService("eink") 获取 EinkManager 实例，
 * 然后通过反射调用 sendOneFullFrame()、screenRefresh() 等方法。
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
            mServiceInfo = "不可用: " + e.getMessage();
            mAvailable = false;
        }
    }

    private void initService() throws Exception {
        mEinkManagerClass = Class.forName("android.os.EinkManager");

        Method getSystemService = mContext.getClass().getMethod("getSystemService", String.class);
        mEinkManager = getSystemService.invoke(mContext, "eink");

        if (mEinkManager == null) {
            throw new RuntimeException("getSystemService('eink') returned null");
        }

        mServiceInfo = mEinkManager.getClass().getName();

        // screenRefresh(boolean, int)
        try {
            mScreenRefresh = mEinkManagerClass.getMethod("screenRefresh", boolean.class, int.class);
            Log.d(TAG, "Found screenRefresh");
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "screenRefresh not found");
        }

        // sendHwcCmd(int, int[])
        try {
            mSendHwcCmd = mEinkManagerClass.getMethod("sendHwcCmd", int.class, int[].class);
            Log.d(TAG, "Found sendHwcCmd");
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "sendHwcCmd not found");
        }
    }

    public boolean isAvailable() {
        return mAvailable;
    }

    /**
     * 刷新屏幕 - 调用 EinkManager.screenRefresh(afterWindowHide, reserved)
     */
    public boolean screenRefresh(boolean afterWindowHide, int reserved) {
        if (!mAvailable || mScreenRefresh == null) return false;
        try {
            mScreenRefresh.invoke(mEinkManager, afterWindowHide, reserved);
            Log.d(TAG, "screenRefresh invoked: afterWindowHide=" + afterWindowHide + ", reserved=" + reserved);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "screenRefresh failed: " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * 发送 HWC 命令 - 调用 EinkManager.sendHwcCmd(cmd, params)
     */
    public boolean sendHwcCmd(int cmd, int[] params) {
        if (!mAvailable || mSendHwcCmd == null) return false;
        try {
            mSendHwcCmd.invoke(mEinkManager, cmd, params);
            Log.d(TAG, "sendHwcCmd invoked: cmd=" + cmd);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "sendHwcCmd failed: " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * 设置屏幕模式 - 通过 sendHwcCmd(2001, [mode, 1])
     * cmd=2001 是 EINK_CMD_SET_SCREENMODE
     * 同时尝试同步到 Settings.System 使快速设置面板更新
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
     * 尝试同步屏幕模式到 Settings.System，使快速设置面板同步显示。
     * 尝试多种方法，看哪种能绕过 SettingsProvider 的限制。
     */
    private boolean trySyncScreenMode(int mode) {
        if (mContext == null) return false;
        ContentResolver resolver = mContext.getContentResolver();

        // 方法1: ContentResolver.call() - 不同的代码路径，可能绕过限制
        try {
            Bundle args = new Bundle();
            args.putInt("value", mode);
            resolver.call(Settings.System.CONTENT_URI, "PUT_int", "eink_screen_mode", args);
            int readBack = Settings.System.getInt(resolver, "eink_screen_mode", -1);
            if (readBack == mode) {
                Log.d(TAG, "trySyncScreenMode: ContentResolver.call() succeeded!");
                return true;
            }
        } catch (Exception e) {
            Log.d(TAG, "trySyncScreenMode: call() failed: " + e.getMessage());
        }

        // 方法2: putFloat - 可能绕过类型限制
        try {
            Settings.System.putFloat(resolver, "eink_screen_mode", (float) mode);
            float readBack = Settings.System.getFloat(resolver, "eink_screen_mode", -1f);
            if (readBack == (float) mode) {
                Log.d(TAG, "trySyncScreenMode: putFloat succeeded!");
                return true;
            }
        } catch (Exception e) {
            Log.d(TAG, "trySyncScreenMode: putFloat failed: " + e.getMessage());
        }

        // 方法3: putString - 可能绕过类型限制
        try {
            Settings.System.putString(resolver, "eink_screen_mode", String.valueOf(mode));
            String readBack = Settings.System.getString(resolver, "eink_screen_mode");
            if (String.valueOf(mode).equals(readBack)) {
                Log.d(TAG, "trySyncScreenMode: putString succeeded!");
                return true;
            }
        } catch (Exception e) {
            Log.d(TAG, "trySyncScreenMode: putString failed: " + e.getMessage());
        }

        // 方法4: 通过 EinkManager.setSysProperty 设置属性
        try {
            Method setSysProperty = mEinkManagerClass.getMethod("setSysProperty", String.class, String.class);
            setSysProperty.invoke(mEinkManager, "eink_screen_mode", String.valueOf(mode));
            int readBack = Settings.System.getInt(resolver, "eink_screen_mode", -1);
            if (readBack == mode) {
                Log.d(TAG, "trySyncScreenMode: setSysProperty succeeded!");
                return true;
            }
        } catch (Exception e) {
            Log.d(TAG, "trySyncScreenMode: setSysProperty failed: " + e.getMessage());
        }

        Log.d(TAG, "trySyncScreenMode: All 4 methods failed");
        return false;
    }

    public String getServiceInfo() {
        if (!mAvailable) return "EinkManager 服务不可用: " + mServiceInfo;
        StringBuilder sb = new StringBuilder("EinkManager 已连接: ");
        sb.append(mServiceInfo);
        sb.append(" | screenRefresh=").append(mScreenRefresh != null ? "✓" : "✗");
        sb.append(" sendHwcCmd=").append(mSendHwcCmd != null ? "✓" : "✗");
        return sb.toString();
    }
}