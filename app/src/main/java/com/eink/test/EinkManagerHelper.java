package com.eink.test;

import android.content.Context;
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
     */
    public boolean setScreenMode(int mode) {
        return sendHwcCmd(2001, new int[]{mode, 1});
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