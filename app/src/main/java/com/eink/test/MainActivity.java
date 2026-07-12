package com.eink.test;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final String TAG = "EinkTest";

    // 亮度和色温范围
    private static final int MAX_UI_VALUE = 24;
    private static final int MAX_BRIGHTNESS = 99;

    // Views
    private SeekBar seekbarBrightness;
    private SeekBar seekbarColorTemp;
    private Switch switchAutoBrightness;
    private TextView tvBrightnessValue;
    private TextView tvColorTempValue;
    private TextView tvCurrentMode;
    private TextView tvLog;

    // 服务
    private EinkManagerHelper einkHelper;

    // 状态
    private int currentBrightness = 0;
    private int currentColorTemp = 0;
    private int currentScreenMode = -1;
    private boolean isAutoBrightness = false;
    private boolean isUpdatingFromSettings = false;

    // 日志
    private StringBuilder logBuilder = new StringBuilder();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    // Settings observer
    private ContentObserver settingsObserver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        initEinkService();
        setupListeners();
        setupSettingsObserver();

        appendLog("App 启动完成");
        appendLog(einkHelper.getServiceInfo());

        requestWriteSettingsPermission();
    }

    private static final int REQUEST_WRITE_SETTINGS = 1001;

    private void requestWriteSettingsPermission() {
        if (Settings.System.canWrite(this)) {
            appendLog("WRITE_SETTINGS 权限已授予");
            loadCurrentSettings();
        } else {
            appendLog("请求 WRITE_SETTINGS 权限...");
            Toast.makeText(this, "请授予修改系统设置权限", Toast.LENGTH_LONG).show();
            Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS);
            intent.setData(Uri.parse("package:" + getPackageName()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivityForResult(intent, REQUEST_WRITE_SETTINGS);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_WRITE_SETTINGS) {
            if (Settings.System.canWrite(this)) {
                appendLog("WRITE_SETTINGS 权限已授予 ✓");
                loadCurrentSettings();
            } else {
                appendLog("WRITE_SETTINGS 权限被拒绝 ✗");
                Toast.makeText(this, "未授予权限，亮度/色温调节将不可用", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void initViews() {
        seekbarBrightness = findViewById(R.id.seekbar_brightness);
        seekbarColorTemp = findViewById(R.id.seekbar_color_temp);
        switchAutoBrightness = findViewById(R.id.switch_auto_brightness);
        tvBrightnessValue = findViewById(R.id.tv_brightness_value);
        tvColorTempValue = findViewById(R.id.tv_color_temp_value);
        tvCurrentMode = findViewById(R.id.tv_current_mode);
        tvLog = findViewById(R.id.tv_log);
    }

    private void initEinkService() {
        einkHelper = new EinkManagerHelper(this);
    }

    private void loadCurrentSettings() {
        try {
            ContentResolver resolver = getContentResolver();

            float brightnessFloat = Settings.System.getFloat(resolver, "screen_brightness_float", 0f);
            currentBrightness = Math.round(brightnessFloat * 10000f) / 100;
            if (currentBrightness > MAX_BRIGHTNESS) currentBrightness = MAX_BRIGHTNESS;
            int brightnessUI = mapToUI(currentBrightness, MAX_BRIGHTNESS);
            seekbarBrightness.setProgress(brightnessUI);
            tvBrightnessValue.setText(String.valueOf(brightnessUI));

            int colorTempRaw = Math.round(brightnessFloat * 10000f) % 100;
            currentColorTemp = colorTempRaw;
            int colorTempUI = mapToUI(colorTempRaw, getMaxColorTemp());
            seekbarColorTemp.setProgress(colorTempUI);
            tvColorTempValue.setText(String.valueOf(colorTempUI));

            isAutoBrightness = Settings.System.getInt(resolver, "screen_brightness_mode", 0) == 1;
            switchAutoBrightness.setChecked(isAutoBrightness);

            currentScreenMode = Settings.System.getInt(resolver, "eink_screen_mode", 0);
            updateScreenModeUI(currentScreenMode);
        } catch (SecurityException e) {
            appendLog("读取设置失败: " + e.getMessage());
        }
    }

    private void setupListeners() {
        // 亮度 SeekBar
        seekbarBrightness.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                tvBrightnessValue.setText(String.valueOf(progress));
                currentBrightness = mapFromUI(progress, MAX_BRIGHTNESS);
                writeBrightnessSettings();
                appendLog("亮度设为: " + progress + " (raw=" + currentBrightness + ")");
            }
        });

        // 色温 SeekBar
        seekbarColorTemp.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                tvColorTempValue.setText(String.valueOf(progress));
                currentColorTemp = mapFromUI(progress, getMaxColorTemp());
                writeBrightnessSettings();
                appendLog("色温设为: " + progress + " (raw=" + currentColorTemp + ")");
            }
        });

        // 自动亮度开关
        switchAutoBrightness.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isAutoBrightness = isChecked;
            try {
                Settings.System.putInt(getContentResolver(), "screen_brightness_mode", isChecked ? 1 : 0);
                appendLog("自动亮度: " + (isChecked ? "开启" : "关闭"));
            } catch (Exception e) {
                appendLog("设置自动亮度失败: " + e.getMessage());
            }
        });

        // 屏幕模式按钮 - 使用 Settings.System（与 QuickSettingManager 方式一致）
        Button btnClear = findViewById(R.id.btn_mode_clear);
        Button btnSmooth = findViewById(R.id.btn_mode_smooth);
        Button btnSpeed = findViewById(R.id.btn_mode_speed);

        btnClear.setOnClickListener(v -> setScreenMode(0, "清晰"));
        btnSmooth.setOnClickListener(v -> setScreenMode(1, "流畅"));
        btnSpeed.setOnClickListener(v -> setScreenMode(2, "快速"));

        // 完全刷新按钮
        Button btnFullRefresh = findViewById(R.id.btn_full_refresh);
        btnFullRefresh.setOnClickListener(v -> {
            boolean success = einkHelper.triggerFullRefresh();
            appendLog("完全刷新 (sendOneFullFrame): " + (success ? "成功" : "失败"));
        });

        // screenRefresh 按钮 - 使用 (true, 1) 参数
        Button btnScreenRefresh = findViewById(R.id.btn_screen_refresh);
        btnScreenRefresh.setOnClickListener(v -> {
            boolean success = einkHelper.screenRefresh(true, 1);
            appendLog("screenRefresh(true, 1): " + (success ? "成功" : "失败"));
        });

        // 清除日志
        Button btnClearLog = findViewById(R.id.btn_clear_log);
        btnClearLog.setOnClickListener(v -> {
            logBuilder.setLength(0);
            tvLog.setText("日志已清除");
        });
    }

    private void setupSettingsObserver() {
        settingsObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange, Uri uri) {
                if (isUpdatingFromSettings) return;
                runOnUiThread(() -> loadCurrentSettings());
            }
        };
        ContentResolver resolver = getContentResolver();
        resolver.registerContentObserver(
                Settings.System.getUriFor("screen_brightness_float"),
                true, settingsObserver);
        resolver.registerContentObserver(
                Settings.System.getUriFor("screen_brightness_mode"),
                true, settingsObserver);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (settingsObserver != null) {
            getContentResolver().unregisterContentObserver(settingsObserver);
        }
    }

    // ====== 亮度/色温写入 ======

    private void writeBrightnessSettings() {
        isUpdatingFromSettings = true;
        try {
            float value = (currentBrightness / 100.0f) + (currentColorTemp / 10000.0f);
            value = Math.round(value * 10000f) / 10000f;
            Settings.System.putFloat(getContentResolver(), "screen_brightness_float", value);
        } catch (SecurityException e) {
            appendLog("写入亮度失败: " + e.getMessage());
            Log.e(TAG, "Failed to write brightness", e);
        } finally {
            isUpdatingFromSettings = false;
        }
    }

    // ====== 屏幕模式 ======

    private void setScreenMode(int mode, String name) {
        isUpdatingFromSettings = true;
        try {
            Settings.System.putInt(getContentResolver(), "eink_screen_mode", mode);
            currentScreenMode = mode;
            updateScreenModeUI(mode);
            appendLog("屏幕模式设为: " + name + " (" + mode + ")");
        } catch (Exception e) {
            appendLog("设置屏幕模式失败: " + e.getMessage());
            Log.e(TAG, "setScreenMode failed", e);
        } finally {
            isUpdatingFromSettings = false;
        }
    }

    private void updateScreenModeUI(int mode) {
        Button btnClear = findViewById(R.id.btn_mode_clear);
        Button btnSmooth = findViewById(R.id.btn_mode_smooth);
        Button btnSpeed = findViewById(R.id.btn_mode_speed);

        btnClear.setEnabled(mode != 0);
        btnSmooth.setEnabled(mode != 1);
        btnSpeed.setEnabled(mode != 2);

        String modeName;
        switch (mode) {
            case 0: modeName = "清晰 (Clear)"; break;
            case 1: modeName = "流畅 (Smooth)"; break;
            case 2: modeName = "快速 (Speed)"; break;
            default: modeName = "未知 (" + mode + ")"; break;
        }
        tvCurrentMode.setText("当前模式: " + modeName);
    }

    // ====== 工具方法 ======

    private int mapToUI(int rawValue, int maxValue) {
        if (maxValue <= 0) return 0;
        return Math.round(((float) rawValue / maxValue) * MAX_UI_VALUE);
    }

    private int mapFromUI(int uiValue, int maxValue) {
        return Math.round(((float) uiValue / MAX_UI_VALUE) * maxValue);
    }

    private int getMaxColorTemp() {
        try {
            return (int) android.os.PowerManager.class
                    .getField("BRIGHTNESS_COLORTEMP_MAX")
                    .get(null);
        } catch (Exception e) {
            return 24;
        }
    }

    private void appendLog(String message) {
        String time = timeFormat.format(new Date());
        String line = "[" + time + "] " + message;
        Log.d(TAG, line);

        if (logBuilder.length() > 3000) {
            logBuilder.delete(0, 500);
        }
        logBuilder.append(line).append("\n");
        tvLog.setText(logBuilder.toString());
    }

    private static abstract class SimpleSeekBarListener implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {}
        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {}
    }
}
