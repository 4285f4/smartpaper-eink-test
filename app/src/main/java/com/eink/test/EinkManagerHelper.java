package com.eink.test;

import android.util.Log;

import java.lang.reflect.Method;

/**
 * 通过反射访问系统 EinkManager 服务。
 * 尝试两种方式：
 * 1. 通过 Context.getSystemService("eink") 获取 EinkManager 实例
 * 2. 通过 ServiceManager.getService("eink") 获取 IBinder，再反射调用
 *
 * 这个服务只在联想墨水屏设备上存在，第三方 app 需要通过反射才能访问。
 */
public class EinkManagerHelper {

    private static final String TAG = "EinkManagerHelper";

    private Object mService; // EinkManager 或 IEinkManager 实例
    private Method mSetPropertyMethod;
    private Method mScreenRefreshMethod;
    private Method mSendHwcCmdMethod;
    private boolean mAvailable = false;
    private String mServiceInfo = "";

    public EinkManagerHelper() {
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
        // 方式1：尝试通过 Context.getSystemService("eink")
        // 这需要 EinkManager 在 Context 中注册为系统服务
        try {
            Class<?> contextClass = Class.forName("android.content.Context");
            Method getSystemService = contextClass.getMethod("getSystemService", String.class);
            // 注意：这里需要 Context 实例，但我们没有
            // 所以改用方式2
        } catch (Exception ignored) {
        }

        // 方式2：通过 ServiceManager 获取 binder
        try {
            Class<?> smClass = Class.forName("android.os.ServiceManager");
            Method getService = smClass.getMethod("getService", String.class);
            Object binder = getService.invoke(null, "eink");

            if (binder == null) {
                throw new RuntimeException("Service 'eink' not found in ServiceManager");
            }

            // 获取 binder 的 descriptor
            Method getDesc = binder.getClass().getMethod("getInterfaceDescriptor");
            String descriptor = (String) getDesc.invoke(binder);
            Log.d(TAG, "Service descriptor: " + descriptor);

            // 尝试 queryLocalInterface
            Method queryLocal = binder.getClass().getMethod("queryLocalInterface", String.class);
            Object localInterface = queryLocal.invoke(binder, descriptor);

            if (localInterface != null) {
                // 本地接口可用（系统进程内）
                mService = localInterface;
                mServiceInfo = "本地接口: " + localInterface.getClass().getName();
            } else {
                // 远程服务，使用 binder 作为代理
                // 通过反射调用 transact 方法
                mService = binder;
                mServiceInfo = "远程 Binder: " + binder.getClass().getName();
            }

            cacheMethods();
            return;
        } catch (Exception e) {
            Log.d(TAG, "ServiceManager approach failed: " + e.getMessage());
        }

        throw new RuntimeException("All approaches to connect to EinkManager failed");
    }

    private void cacheMethods() {
        if (mService == null) return;
        Class<?> clazz = mService.getClass();

        // 遍历所有方法，找到匹配的
        for (Method method : clazz.getMethods()) {
            String name = method.getName();
            Class<?>[] params = method.getParameterTypes();

            if ("setProperty".equals(name) && params.length == 2
                    && params[0] == String.class && params[1] == String.class) {
                mSetPropertyMethod = method;
                Log.d(TAG, "Found setProperty method");
            } else if ("screenRefresh".equals(name) && params.length == 2
                    && params[0] == boolean.class && params[1] == int.class) {
                mScreenRefreshMethod = method;
                Log.d(TAG, "Found screenRefresh method");
            } else if ("sendHwcCmd".equals(name) && params.length == 2
                    && params[0] == int.class && params[1] == int[].class) {
                mSendHwcCmdMethod = method;
                Log.d(TAG, "Found sendHwcCmd method");
            }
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

    public String getServiceInfo() {
        if (!mAvailable) return "EinkManager 服务不可用: " + mServiceInfo;
        return "EinkManager 已连接: " + mServiceInfo;
    }
}