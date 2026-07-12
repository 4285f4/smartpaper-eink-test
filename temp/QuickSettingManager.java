package com.android.systemui.qs.manager;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothHeadset;
import android.bluetooth.BluetoothHearingAid;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.EinkManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import com.android.internal.view.RotationPolicy;
import com.android.systemui.qs.view.QuickSettingChangeListener;
import java.math.BigDecimal;

/* JADX INFO: loaded from: classes.dex */
public class QuickSettingManager {
    private static final String TAG = "QuickSettingManager";
    private static QuickSettingManager mQuickSettingManager;
    private BluetoothA2dp bluetoothA2dp;
    private BluetoothHeadset bluetoothHeadset;
    private BluetoothHearingAid bluetoothHearingAid;
    private final AudioManager mAudioManager;
    private final BluetoothAdapter mBluetoothAdapter;
    private QuickSettingChangeListener mChangeListener;
    private final ConnectivityManager mConnectivityManager;
    private final Context mContext;
    private final EinkManager mEinkManager;
    private Handler mHandler;
    private final WifiManager mWifiManager;

    public int getMaxBrightness() {
        return 99;
    }

    public int getMinBrightness() {
        return 0;
    }

    @SuppressLint({"WrongConstant"})
    private QuickSettingManager(Context context) {
        this.mContext = context;
        this.mEinkManager = (EinkManager) context.getSystemService("eink");
        this.mAudioManager = (AudioManager) context.getSystemService("audio");
        this.mWifiManager = (WifiManager) context.getApplicationContext().getSystemService("wifi");
        this.mConnectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
        BluetoothAdapter defaultAdapter = BluetoothAdapter.getDefaultAdapter();
        this.mBluetoothAdapter = defaultAdapter;
        defaultAdapter.getProfileProxy(context, new BluetoothProfile.ServiceListener() { // from class: com.android.systemui.qs.manager.QuickSettingManager.1
            @Override // android.bluetooth.BluetoothProfile.ServiceListener
            public void onServiceDisconnected(int i) {
            }

            @Override // android.bluetooth.BluetoothProfile.ServiceListener
            public void onServiceConnected(int i, BluetoothProfile bluetoothProfile) {
                QuickSettingManager.this.bluetoothHeadset = (BluetoothHeadset) bluetoothProfile;
            }
        }, 1);
        this.mBluetoothAdapter.getProfileProxy(context, new BluetoothProfile.ServiceListener() { // from class: com.android.systemui.qs.manager.QuickSettingManager.2
            @Override // android.bluetooth.BluetoothProfile.ServiceListener
            public void onServiceDisconnected(int i) {
            }

            @Override // android.bluetooth.BluetoothProfile.ServiceListener
            public void onServiceConnected(int i, BluetoothProfile bluetoothProfile) {
                QuickSettingManager.this.bluetoothA2dp = (BluetoothA2dp) bluetoothProfile;
            }
        }, 2);
        this.mBluetoothAdapter.getProfileProxy(context, new BluetoothProfile.ServiceListener() { // from class: com.android.systemui.qs.manager.QuickSettingManager.3
            @Override // android.bluetooth.BluetoothProfile.ServiceListener
            public void onServiceDisconnected(int i) {
            }

            @Override // android.bluetooth.BluetoothProfile.ServiceListener
            @SuppressLint({"NewApi"})
            public void onServiceConnected(int i, BluetoothProfile bluetoothProfile) {
                QuickSettingManager.this.bluetoothHearingAid = (BluetoothHearingAid) bluetoothProfile;
            }
        }, 21);
        this.mHandler = new Handler(Looper.getMainLooper());
        registerObserver();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.bluetooth.adapter.action.STATE_CHANGED");
        intentFilter.addAction("android.net.wifi.STATE_CHANGE");
        intentFilter.addAction("android.net.wifi.WIFI_STATE_CHANGED");
        intentFilter.addAction("android.net.conn.CONNECTIVITY_CHANGE");
        intentFilter.addAction("android.bluetooth.device.action.ACL_DISCONNECTED");
        intentFilter.addAction("android.bluetooth.device.action.ACL_CONNECTED");
        intentFilter.addAction("android.bluetooth.device.action.BOND_STATE_CHANGED");
        intentFilter.addAction("android.bluetooth.device.action.ALIAS_CHANGED");
        intentFilter.addAction("android.bluetooth.a2dp.profile.action.ACTIVE_DEVICE_CHANGED");
        intentFilter.addAction("android.bluetooth.headset.profile.action.ACTIVE_DEVICE_CHANGED");
        intentFilter.addAction("android.bluetooth.hearingaid.profile.action.ACTIVE_DEVICE_CHANGED");
        intentFilter.addAction("android.media.VOLUME_CHANGED_ACTION");
        intentFilter.addAction("android.intent.action.CLOSE_SYSTEM_DIALOGS");
        this.mContext.registerReceiver(new StateBroadCastReceiver(), intentFilter);
        this.mContext.registerReceiver(new NoUserInterActiveReceiver(), new IntentFilter("com.android.system.nouserinteractive"));
    }

    public static QuickSettingManager getInstance(Context context) {
        if (mQuickSettingManager == null) {
            mQuickSettingManager = new QuickSettingManager(context);
        }
        return mQuickSettingManager;
    }

    public int getAudioMax() {
        return this.mAudioManager.getStreamMaxVolume(3);
    }

    public int getAudioValue() {
        return this.mAudioManager.getStreamVolume(3);
    }

    public void setAudioValue(int i) {
        this.mAudioManager.setStreamVolume(3, i, 1);
    }

    public boolean isRotationLocked() {
        return !RotationPolicy.isRotationLocked(this.mContext);
    }

    public void setRotationLocked(boolean z) {
        RotationPolicy.setRotationLock(this.mContext, !z);
    }

    public boolean getNightMode() {
        return Settings.System.getInt(this.mContext.getContentResolver(), "app_night_mode", 0) == 1;
    }

    public boolean getHandwriting() {
        return Settings.System.getInt(this.mContext.getContentResolver(), "global_hand_writing", 0) == 1;
    }

    public void setHandwriting(boolean z) {
        Settings.System.putInt(this.mContext.getContentResolver(), "global_hand_writing", z ? 1 : 0);
    }

    public void setWifiEnabled(boolean z) {
        this.mWifiManager.setWifiEnabled(z);
    }

    public boolean getWifiEnabled() {
        return this.mWifiManager.getWifiState() == 3;
    }

    @SuppressLint({"MissingPermission"})
    public void setBlueToothEnabled(boolean z) {
        if (z) {
            this.mBluetoothAdapter.enable();
        } else {
            this.mBluetoothAdapter.disable();
        }
    }

    public boolean getBlueToothEnabled() {
        return this.mBluetoothAdapter.isEnabled();
    }

    public String getWifiName() {
        WifiInfo connectionInfo;
        if (this.mConnectivityManager.getActiveNetworkInfo() == null || (connectionInfo = this.mWifiManager.getConnectionInfo()) == null) {
            return null;
        }
        return connectionInfo.getSSID().replace("\"", "");
    }

    /* JADX WARN: Removed duplicated region for block: B:19:0x0052  */
    /* JADX WARN: Removed duplicated region for block: B:23:0x005d  */
    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:18:0x004f -> B:19:0x0052). Please report as a decompilation issue!!! */
    @android.annotation.SuppressLint({"MissingPermission"})
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public java.lang.String getBlueToothName() {
        /*
            r9 = this;
            java.lang.String r0 = "getActiveDevice"
            android.bluetooth.BluetoothAdapter r1 = r9.mBluetoothAdapter
            java.util.Set r1 = r1.getBondedDevices()
            java.lang.String r2 = ""
            if (r1 == 0) goto L9e
            int r3 = r1.size()
            if (r3 <= 0) goto L9e
            android.bluetooth.BluetoothA2dp r3 = r9.bluetoothA2dp
            r4 = 1
            r5 = 0
            if (r3 == 0) goto L52
            android.bluetooth.BluetoothHeadset r3 = r9.bluetoothHeadset
            if (r3 == 0) goto L52
            java.lang.Class<android.bluetooth.BluetoothA2dp> r3 = android.bluetooth.BluetoothA2dp.class
            r6 = 0
            java.lang.Class[] r7 = new java.lang.Class[r6]     // Catch: java.lang.Throwable -> L4e
            java.lang.reflect.Method r3 = r3.getDeclaredMethod(r0, r7)     // Catch: java.lang.Throwable -> L4e
            r3.setAccessible(r4)     // Catch: java.lang.Throwable -> L4e
            android.bluetooth.BluetoothA2dp r7 = r9.bluetoothA2dp     // Catch: java.lang.Throwable -> L4e
            java.lang.Object[] r8 = new java.lang.Object[r6]     // Catch: java.lang.Throwable -> L4e
            java.lang.Object r3 = r3.invoke(r7, r8)     // Catch: java.lang.Throwable -> L4e
            if (r3 == 0) goto L35
            android.bluetooth.BluetoothDevice r3 = (android.bluetooth.BluetoothDevice) r3     // Catch: java.lang.Throwable -> L4e
            goto L53
        L35:
            java.lang.Class<android.bluetooth.BluetoothHeadset> r3 = android.bluetooth.BluetoothHeadset.class
            java.lang.Class[] r7 = new java.lang.Class[r6]     // Catch: java.lang.Throwable -> L4e
            java.lang.reflect.Method r0 = r3.getDeclaredMethod(r0, r7)     // Catch: java.lang.Throwable -> L4e
            r0.setAccessible(r4)     // Catch: java.lang.Throwable -> L4e
            android.bluetooth.BluetoothHeadset r9 = r9.bluetoothHeadset     // Catch: java.lang.Throwable -> L4e
            java.lang.Object[] r3 = new java.lang.Object[r6]     // Catch: java.lang.Throwable -> L4e
            java.lang.Object r9 = r0.invoke(r9, r3)     // Catch: java.lang.Throwable -> L4e
            if (r9 == 0) goto L52
            r3 = r9
            android.bluetooth.BluetoothDevice r3 = (android.bluetooth.BluetoothDevice) r3     // Catch: java.lang.Throwable -> L4e
            goto L53
        L4e:
            r9 = move-exception
            r9.printStackTrace()
        L52:
            r3 = r5
        L53:
            java.util.Iterator r9 = r1.iterator()
        L57:
            boolean r0 = r9.hasNext()
            if (r0 == 0) goto L9e
            java.lang.Object r0 = r9.next()
            android.bluetooth.BluetoothDevice r0 = (android.bluetooth.BluetoothDevice) r0
            java.lang.Class<android.bluetooth.BluetoothDevice> r1 = android.bluetooth.BluetoothDevice.class
            java.lang.String r6 = "isConnected"
            java.lang.reflect.Method r1 = r1.getDeclaredMethod(r6, r5)     // Catch: java.lang.Exception -> L99
            r1.setAccessible(r4)     // Catch: java.lang.Exception -> L99
            java.lang.Object r1 = r1.invoke(r0, r5)     // Catch: java.lang.Exception -> L99
            java.lang.Boolean r1 = (java.lang.Boolean) r1     // Catch: java.lang.Exception -> L99
            boolean r1 = r1.booleanValue()     // Catch: java.lang.Exception -> L99
            if (r1 == 0) goto L57
            if (r3 == 0) goto L8a
            java.lang.String r1 = r3.getName()     // Catch: java.lang.Exception -> L99
            java.lang.String r6 = r0.getName()     // Catch: java.lang.Exception -> L99
            boolean r1 = r1.equals(r6)     // Catch: java.lang.Exception -> L99
            if (r1 == 0) goto L57
        L8a:
            java.lang.String r2 = r0.getAlias()     // Catch: java.lang.Exception -> L99
            boolean r1 = android.text.TextUtils.isEmpty(r2)     // Catch: java.lang.Exception -> L99
            if (r1 == 0) goto L57
            java.lang.String r2 = r0.getName()     // Catch: java.lang.Exception -> L99
            goto L57
        L99:
            r0 = move-exception
            r0.printStackTrace()
            goto L57
        L9e:
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.systemui.qs.manager.QuickSettingManager.getBlueToothName():java.lang.String");
    }

    public void setMiraCast(boolean z) {
        Settings.Global.putInt(this.mContext.getContentResolver(), "wifi_display_on", z ? 1 : 0);
    }

    public boolean getMiraCast() {
        try {
            return Settings.Global.getInt(this.mContext.getContentResolver(), "wifi_display_on") == 1;
        } catch (Settings.SettingNotFoundException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean getAutoMatic() {
        return Settings.System.getInt(this.mContext.getContentResolver(), "screen_brightness_mode", 0) == 1;
    }

    public void setAutoMatic(boolean z) {
        Settings.System.putInt(this.mContext.getContentResolver(), "screen_brightness_mode", z ? 1 : 0);
    }

    private void registerObserver() {
        this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor("wifi_display_on"), true, new ContentObserver(new Handler(Looper.getMainLooper())) { // from class: com.android.systemui.qs.manager.QuickSettingManager.4
            @Override // android.database.ContentObserver
            public void onChange(boolean z) {
                if (QuickSettingManager.this.mChangeListener != null) {
                    QuickSettingManager.this.mChangeListener.onChange("ACTION_MIRACAST", Boolean.valueOf(QuickSettingManager.this.getMiraCast()));
                }
            }
        });
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("global_hand_writing"), true, new ContentObserver(new Handler(Looper.getMainLooper())) { // from class: com.android.systemui.qs.manager.QuickSettingManager.5
            @Override // android.database.ContentObserver
            public void onChange(boolean z) {
                if (QuickSettingManager.this.mChangeListener != null) {
                    QuickSettingManager.this.mChangeListener.onChange("ACTION_HANDWRITING", Boolean.valueOf(QuickSettingManager.this.getHandwriting()));
                }
            }
        });
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("eink_screen_mode"), true, new ContentObserver(new Handler(Looper.getMainLooper())) { // from class: com.android.systemui.qs.manager.QuickSettingManager.6
            @Override // android.database.ContentObserver
            public void onChange(boolean z) {
                if (QuickSettingManager.this.mChangeListener != null) {
                    QuickSettingManager.this.mChangeListener.onChange("ACTION_SCREEN_MODE", Integer.valueOf(QuickSettingManager.this.getEinkScreenMode()));
                }
            }
        });
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("app_night_mode"), true, new ContentObserver(new Handler(Looper.getMainLooper())) { // from class: com.android.systemui.qs.manager.QuickSettingManager.7
            @Override // android.database.ContentObserver
            public void onChange(boolean z) {
                if (QuickSettingManager.this.mChangeListener != null) {
                    QuickSettingManager.this.mChangeListener.onChange("ACTION_DARK_MODE", Boolean.valueOf(QuickSettingManager.this.getNightMode()));
                }
            }
        });
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("screen_brightness_float"), true, new ContentObserver(new Handler(Looper.getMainLooper())) { // from class: com.android.systemui.qs.manager.QuickSettingManager.8
            @Override // android.database.ContentObserver
            public void onChange(boolean z) {
                if (QuickSettingManager.this.mChangeListener != null) {
                    QuickSettingManager.this.mChangeListener.onChange("ACTION_BRIGHTNESS", null);
                }
            }
        });
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("screen_brightness_mode"), true, new ContentObserver(new Handler(Looper.getMainLooper())) { // from class: com.android.systemui.qs.manager.QuickSettingManager.9
            @Override // android.database.ContentObserver
            public void onChange(boolean z) {
                if (QuickSettingManager.this.mChangeListener != null) {
                    QuickSettingManager.this.mChangeListener.onChange("ACTION_AUTOMATIC", null);
                }
            }
        });
    }

    public void setChanegListener(QuickSettingChangeListener quickSettingChangeListener) {
        this.mChangeListener = quickSettingChangeListener;
    }

    public void setEinkScreenMode() {
        this.mEinkManager.screenRefresh(true, 0);
    }

    public void setEinkScreenMode(int i) {
        Settings.System.putInt(this.mContext.getContentResolver(), "eink_screen_mode", i);
    }

    public int getEinkScreenMode() {
        return Settings.System.getInt(this.mContext.getContentResolver(), "eink_screen_mode", 0);
    }

    private class NoUserInterActiveReceiver extends BroadcastReceiver {
        private NoUserInterActiveReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            Log.d("WWW", "Receive NoUserInterActiveReceiver");
            QuickSettingManager.mQuickSettingManager.setRotationLocked(false);
            QuickSettingManager.this.mChangeListener.onChange("ACTION_ROTATION", Boolean.FALSE);
            QuickSettingManager.this.setHandwriting(false);
        }
    }

    private class StateBroadCastReceiver extends BroadcastReceiver {
        private StateBroadCastReceiver() {
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Removed duplicated region for block: B:41:0x0094  */
        @Override // android.content.BroadcastReceiver
        @android.annotation.SuppressLint({"MissingPermission"})
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void onReceive(android.content.Context r10, android.content.Intent r11) {
            /*
                Method dump skipped, instruction units count: 530
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.systemui.qs.manager.QuickSettingManager.StateBroadCastReceiver.onReceive(android.content.Context, android.content.Intent):void");
        }
    }

    public int getMaxColorTemp() {
        try {
            return ((Integer) PowerManager.class.getField("BRIGHTNESS_COLORTEMP_MAX").get(Integer.class)).intValue();
        } catch (IllegalAccessException | NoSuchFieldException e) {
            e.printStackTrace();
            return 24;
        }
    }

    public void setBrightness(int i) {
        int maxBrightness = getMaxBrightness();
        int minBrightness = getMinBrightness();
        int iRound = Math.round(((float) (((double) i) / 24.0d)) * maxBrightness);
        if (iRound > maxBrightness) {
            iRound = maxBrightness;
        }
        float colorTemperatureForUI = (iRound / 100.0f) + (getColorTemperatureForUI() / 10000.0f);
        Log.e(TAG, "setBrightness : min:" + minBrightness + ", max:" + maxBrightness + ",progress:" + i + ",brightness:" + iRound + "; setValue: " + getSaveValue(colorTemperatureForUI));
        try {
            Settings.System.putFloat(this.mContext.getContentResolver(), "screen_brightness_float", getSaveValue(colorTemperatureForUI));
        } catch (SecurityException unused) {
        }
    }

    private float getSaveValue(float f) {
        return new BigDecimal(f).setScale(4, 4).floatValue();
    }

    public void setColorTemperature(int i) {
        int maxColorTemp = getMaxColorTemp();
        if (maxColorTemp >= 24) {
            i = Math.round(((float) (((double) i) / 24.0d)) * maxColorTemp);
        }
        if (i <= maxColorTemp) {
            maxColorTemp = i;
        }
        try {
            Settings.System.putFloat(this.mContext.getContentResolver(), "screen_brightness_float", getSaveValue((getBrightness() / 100.0f) + (maxColorTemp / 10000.0f)));
        } catch (SecurityException unused) {
        }
    }

    public int getBrightnessForUI() {
        int brightness = getBrightness();
        int maxBrightness = getMaxBrightness();
        return maxBrightness >= 24 ? (int) Math.round((((double) brightness) / (((double) maxBrightness) * 1.0d)) * 24.0d) : brightness;
    }

    private int getBrightness() {
        int maxBrightness = getMaxBrightness();
        int iRound = Math.round(Settings.System.getFloat(this.mContext.getContentResolver(), "screen_brightness_float", Float.NaN) * 10000.0f) / 100;
        return iRound > maxBrightness ? maxBrightness : iRound;
    }

    public int getColorTemperatureForUI() {
        int maxColorTemp = getMaxColorTemp();
        int colorTemperature = getColorTemperature();
        return maxColorTemp >= 24 ? (int) Math.round((((double) colorTemperature) / (((double) maxColorTemp) * 1.0d)) * 24.0d) : colorTemperature;
    }

    private int getColorTemperature() {
        int maxColorTemp = getMaxColorTemp();
        int iRound = Math.round(Settings.System.getFloat(this.mContext.getContentResolver(), "screen_brightness_float", Float.NaN) * 10000.0f) % 100;
        return iRound > maxColorTemp ? maxColorTemp : iRound;
    }

    public void runFunction(Runnable runnable) {
        Handler handler = this.mHandler;
        if (handler != null) {
            handler.post(runnable);
        }
    }
}
}