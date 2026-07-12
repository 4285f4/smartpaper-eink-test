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

    private Method mSendOneFullFrame;
    private Method mScreenRefresh;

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

        // sendOneFullFrame() - 无参数
        try {
            mSendOneFullFrame = mEinkManagerClass.getMethod("sendOneFullFrame");
            Log.d(TAG, "Found sendOneFullFrame");
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "sendOneFullFrame not found");
        }

        // screenRefresh(boolean, int)
        try {
            mScreenRefresh = mEinkManagerClass.getMethod("screenRefresh", boolean.class, int.class);
            Log.d(TAG, "Found screenRefresh");
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "screenRefresh not found");
        }
    }

    public boolean isAvailable() {
        return mAvailable;
    }

    /**
     * 执行完全刷新 - 调用 EinkManager.sendOneFullFrame()
     */
    public boolean triggerFullRefresh() {
        if (!mAvailable || mSendOneFullFrame == null) return false;
        try {
            mSendOneFullFrame.invoke(mEinkManager);
            Log.d(TAG, "sendOneFullFrame invoked");
            return true;
        } catch (Exception e) {
            Log.e(TAG, "sendOneFullFrame failed: " + e.getMessage(), e);
            return false;
        }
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

    public String getServiceInfo() {
        if (!mAvailable) return "EinkManager 服务不可用: " + mServiceInfo;
        StringBuilder sb = new StringBuilder("EinkManager 已连接: ");
        sb.append(mServiceInfo);
        sb.append(" | sendOneFullFrame=").append(mSendOneFullFrame != null ? "✓" : "✗");
        sb.append(" screenRefresh=").append(mScreenRefresh != null ? "✓" : "✗");
        return sb.toString();
    }
}