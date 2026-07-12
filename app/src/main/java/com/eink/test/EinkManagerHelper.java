package com.eink.test;

import android.content.Context;
import android.os.IBinder;
import android.os.IInterface;
import android.util.Log;

import java.lang.reflect.Method;

/**
 * 通过反射访问系统 EinkManager (IEinkManager) 服务。
 * 这个服务只在联想墨水屏设备上存在，第三方 app 需要通过反射才能访问。
 */
public class EinkManagerHelper {

    private static final String TAG = "EinkManagerHelper";

    private Object mService; // IEinkManager 实例
    private Method mSetPropertyMethod;
    private Method mScreenRefreshMethod;
    private Method mInitMethod;
    private Method mKillMethod;
    private Method mStandbyMethod;
    private Method mQuitStandbyMethod;
    private Method mSetScreenRotationMethod;
    private Method mGetSeqNumMethod;
    private Method mSendHwcCmdMethod;
    private Method mSetUserGammaMethod;
    private Method mUnsetUserGammaMethod;
    private Method mGetUserSetGammaMethod;

    private boolean mAvailable = false;

    public EinkManagerHelper() {
        try {
            initService();
            mAvailable = true;
            Log.d(TAG, "EinkManager service connected successfully");
        } catch (Exception e) {
            Log.w(TAG, "Failed to connect to EinkManager service: " + e.getMessage());
            mAvailable = false;
        }
    }

    private void initService() throws Exception {
        // 尝试通过 ServiceManager 获取 "eink" 服务
        Class<?> serviceManagerClass = Class.forName("android.os.ServiceManager");
        Method getServiceMethod = serviceManagerClass.getMethod("getService", String.class);
        IBinder binder = (IBinder) getServiceMethod.invoke(null, "eink");

        if (binder == null) {
            throw new RuntimeException("Eink service not found");
        }

        // 获取 IInterface 并调用 queryLocalInterface 或使用 transact
        // IEinkManager 的 descriptor 通常是 "android.os.IEinkManager"
        String descriptor = "android.os.IEinkManager";
        IBinder.IInterfaceCreator creator = binder.getInterfaceDescriptor();

        // 使用 queryLocalInterface 或直接构造
        IInterface localInterface = binder.queryLocalInterface(descriptor);
        if (localInterface != null) {
            mService = localInterface;
        } else {
            // 远程服务，需要通过 Proxy 访问
            // 这里我们直接反射调用 transact
            mService = binder;
        }

        // 缓存常用方法
        cacheMethods();
    }

    private void cacheMethods() {
        if (mService == null) return;

        Class<?> clazz = mService.getClass();
        try {
            mSetPropertyMethod = clazz.getMethod("setProperty", String.class, String.class);
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "setProperty method not found");
        }

        try {
            mScreenRefreshMethod = clazz.getMethod("screenRefresh", boolean.class, int.class);
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "screenRefresh method not found");
        }

        try {
            mInitMethod = clazz.getMethod("init");
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "init method not found");
        }

        try {
            mKillMethod = clazz.getMethod("kill");
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "kill method not found");
        }

        try {
            mStandbyMethod = clazz.getMethod("standby");
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "standby method not found");
        }

        try {
            mQuitStandbyMethod = clazz.getMethod("quitStandby");
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "quitStandby method not found");
        }

        try {
            mSetScreenRotationMethod = clazz.getMethod("setScreenRotation", int.class);
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "setScreenRotation method not found");
        }

        try {
            mGetSeqNumMethod = clazz.getMethod("getSeqNum", int.class);
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "getSeqNum method not found");
        }

        try {
            mSendHwcCmdMethod = clazz.getMethod("sendHwcCmd", int.class, int[].class);
        } catch (NoSuchMethodException e) {
            Log.d(TAG, "sendHwcCmd method not found");
        }
    }

    public boolean isAvailable() {
        return mAvailable;
    }

    /**
     * 设置系统属性（通过 EinkManager 服务）
     */
    public boolean setProperty(String name, String value) {
        if (!mAvailable || mSetPropertyMethod == null) return false;
        try {
            mSetPropertyMethod.invoke(mService, name, value);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "setProperty failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * 执行完全刷新 - 通过设置 sys.eink.one_full_mode_timeline 触发
     */
    public boolean triggerFullRefresh() {
        return setProperty("sys.eink.one_full_mode_timeline", String.valueOf(System.currentTimeMillis()));
    }

    /**
     * 刷新屏幕
     */
    public boolean screenRefresh(boolean afterWindowHide, int reserved) {
        if (!mAvailable || mScreenRefreshMethod == null) return false;
        try {
            mScreenRefreshMethod.invoke(mService, afterWindowHide, reserved);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "screenRefresh failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * 发送 HWC 命令
     */
    public boolean sendHwcCmd(int cmd, int[] params) {
        if (!mAvailable || mSendHwcCmdMethod == null) return false;
        try {
            mSendHwcCmdMethod.invoke(mService, cmd, params);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "sendHwcCmd failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * 设置屏幕旋转
     */
    public boolean setScreenRotation(int rotation) {
        if (!mAvailable || mSetScreenRotationMethod == null) return false;
        try {
            mSetScreenRotationMethod.invoke(mService, rotation);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "setScreenRotation failed: " + e.getMessage());
            return false;
        }
    }

    public String getServiceInfo() {
        if (!mAvailable) return "EinkManager 服务不可用（可能需要系统权限）";
        return "EinkManager 服务已连接: " + mService.getClass().getName();
    }
}
