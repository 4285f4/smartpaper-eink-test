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

    // EinkManager EPD 模式常量（来自 EinkManager.EinkMode）
    private static final String EPD_AUTO = "0";
    private static final String EPD_FULL_GC16 = "2";
    private static final String EPD_FULL_GL16 = "3";
    private static final String EPD_PART_GC16 = "7";
    private static final String EPD_DU = "14";
    private static final String EPD_A2 = "12";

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
    private TextView tvCurrentEpdMode;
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

        // 检查并请求 WRITE_SETTINGS 权限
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
        tvCurrentEpdMode = findViewById(R.id.tv_current_epd_mode);
        tvLog = findViewById(R.id.tv_log);
    }

    private void initEinkService() {
        einkHelper = new EinkManagerHelper();
    }

    private void loadCurrentSettings() {
        ContentResolver resolver = getContentResolver();

        // 读取当前亮度值
        float brightnessFloat = Settings.System.getFloat(resolver, "screen_brightness_float", 0f);
        currentBrightness = Math.round(brightnessFloat * 10000f) / 100;
        if (currentBrightness > MAX_BRIGHTNESS) currentBrightness = MAX_BRIGHTNESS;
        int brightnessUI = mapToUI(currentBrightness, MAX_BRIGHTNESS);
        seekbarBrightness.setProgress(brightnessUI);
        tvBrightnessValue.setText(String.valueOf(brightnessUI));

        // 读取当前色温值
        int colorTempRaw = Math.round(brightnessFloat * 10000f) % 100;
        currentColorTemp = colorTempRaw;
        int colorTempUI = mapToUI(colorTempRaw, getMaxColorTemp());
        seekbarColorTemp.setProgress(colorTempUI);
        tvColorTempValue.setText(String.valueOf(colorTempUI));

        // 读取自动亮度
        isAutoBrightness = Settings.System.getInt(resolver, "screen_brightness_mode", 0) == 1;
        switchAutoBrightness.setChecked(isAutoBrightness);

        // 读取屏幕模式
        currentScreenMode = Settings.System.getInt(resolver, "eink_screen_mode", 0);
        updateScreenModeUI(currentScreenMode);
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
            Settings.System.putInt(getContentResolver(), "screen_brightness_mode", isChecked ? 1 : 0);
            appendLog("自动亮度: " + (isChecked ? "开启" : "关闭"));
        });

        // 屏幕模式按钮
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
            appendLog("完全刷新: " + (success ? "成功" : "失败（服务不可用）"));
        });

        // screenRefresh 按钮
        Button btnScreenRefresh = findViewById(R.id.btn_screen_refresh);
        btnScreenRefresh.setOnClickListener(v -> {
            boolean success = einkHelper.screenRefresh(true, 0);
            appendLog("screenRefresh: " + (success ? "成功" : "失败（服务不可用）"));
        });

        // EPD 模式按钮
        findViewById(R.id.btn_epd_gc16).setOnClickListener(v -> setEpdMode(EPD_FULL_GC16, "GC16"));
        findViewById(R.id.btn_epd_gl16).setOnClickListener(v -> setEpdMode(EPD_FULL_GL16, "GL16"));
        findViewById(R.id.btn_epd_du).setOnClickListener(v -> setEpdMode(EPD_DU, "DU"));
        findViewById(R.id.btn_epd_a2).setOnClickListener(v -> setEpdMode(EPD_A2, "A2"));
        findViewById(R.id.btn_epd_auto).setOnClickListener(v -> setEpdMode(EPD_AUTO, "AUTO"));
        findViewById(R.id.btn_epd_part_gc16).setOnClickListener(v -> setEpdMode(EPD_PART_GC16, "PART_GC16"));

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
        resolver.registerContentObserver(
                Settings.System.getUriFor("eink_screen_mode"),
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

    /**
     * 将当前亮度和色温值写入 Settings.System。
     * 编码方式：float = (brightness / 100.0f) + (colorTemp / 10000.0f)
     */
    private void writeBrightnessSettings() {
        isUpdatingFromSettings = true;
        try {
            float value = (currentBrightness / 100.0f) + (currentColorTemp / 10000.0f);
            // 保留4位小数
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
        } catch (SecurityException e) {
            appendLog("设置屏幕模式失败: " + e.getMessage());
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

    // ====== EPD 模式 ======

    private void setEpdMode(String modeValue, String name) {
        boolean success = einkHelper.setProperty("sys.eink.mode", modeValue);
        if (success) {
            tvCurrentEpdMode.setText("当前 EPD: " + name + " (" + modeValue + ")");
            appendLog("EPD 模式设为: " + name + " (" + modeValue + ")");
        } else {
            appendLog("EPD 模式设置失败: 服务不可用");
        }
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
            return 24; // 默认值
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

    // ====== SeekBar Listener Helper ======

    private static abstract class SimpleSeekBarListener implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {}

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {}
    }
}
