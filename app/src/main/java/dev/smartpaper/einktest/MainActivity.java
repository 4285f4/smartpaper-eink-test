package dev.smartpaper.einktest;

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

/**
 * 墨水屏测试工具的主界面。
 * Main activity for the E-ink Test Tool.
 *
 * <p>提供以下控制功能：
 * Provides the following controls:
 * <ul>
 *   <li>亮度和色温调节（SeekBar + −/+ 按钮）
 *       Brightness and color-temperature adjustment</li>
 *   <li>自动亮度开关 / Auto-brightness toggle</li>
 *   <li>屏幕刷新模式切换（清晰/流畅/快速）
 *       E-ink screen refresh mode switching</li>
 *   <li>完全刷新 / Full-screen refresh trigger</li>
 *   <li>日志查看器 / On-screen log viewer</li>
 * </ul>
 *
 * <p>亮度和色温通过 {@link Settings.System#putFloat} 写入，
 * 使用联想 QuickSettingManager 相同的编码格式：
 * Brightness/color-temperature are written via {@link Settings.System#putFloat}
 * using the same encoding as Lenovo's QuickSettingManager:
 * {@code float = (brightness / 100.0f) + (colorTemp / 10000.0f)}
 *
 * <p>屏幕刷新模式通过反射调用 EinkManager 系统服务的
 * {@code sendHwcCmd(2001, [mode, 1])} 方法设置。
 * Screen refresh mode is set through the EinkManager system service via
 * reflection ({@code sendHwcCmd(2001, [mode, 1])}).
 *
 * <p><b>注意 / Note：</b>第三方 app 无法写入受限制的 {@code eink_screen_mode}
 * 设置项，因此系统的快速设置面板不会同步更新。
 * Third-party apps cannot write to the restricted {@code eink_screen_mode}
 * setting, so the Quick Settings panel will not stay in sync.
 */
public class MainActivity extends Activity {

    private static final String TAG = "EinkTest";

    // ========== UI 范围常量 / UI range constants ==========

    /** SeekBar 显示的最大值 (0–24) / Max value shown on SeekBars. */
    private static final int MAX_UI_VALUE = 24;

    /** 系统接受的最大亮度原始值 (0–99) / Max raw brightness value (0–99). */
    private static final int MAX_BRIGHTNESS = 99;

    // ========== Views ==========

    private SeekBar seekbarBrightness;
    private SeekBar seekbarColorTemp;
    private Switch switchAutoBrightness;
    private TextView tvBrightnessValue;
    private TextView tvColorTempValue;
    private TextView tvCurrentMode;
    private TextView tvLog;

    // ========== 辅助类和状态 / Helpers and state ==========

    /** 通过反射访问系统 EinkManager 服务的辅助类 / Reflection-based EinkManager wrapper. */
    private EinkManagerHelper einkHelper;

    /** 当前亮度原始值 (0–99) / Current raw brightness. */
    private int currentBrightness = 0;

    /** 当前色温原始值 (0–24) / Current raw color temperature. */
    private int currentColorTemp = 0;

    /**
     * 当前屏幕刷新模式：0 = 清晰, 1 = 流畅, 2 = 快速
     * Current e-ink screen mode: 0 = Clear, 1 = Smooth, 2 = Speed.
     */
    private int currentScreenMode = -1;

    /** 自动亮度是否开启 / Whether auto-brightness is enabled. */
    private boolean isAutoBrightness = false;

    /**
     * 防止 ContentObserver 无限循环的标志位。
     * 当程序正在写入 Settings.System 时设为 true，使 Observer 忽略该变更。
     * Guard flag to prevent infinite observer loops: set to {@code true}
     * while programmatically writing to Settings.System.
     */
    private boolean isUpdatingFromSettings = false;

    // ========== 日志 / Log ==========

    private final StringBuilder logBuilder = new StringBuilder();
    private final SimpleDateFormat timeFormat =
            new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    /** 监听来自其他 app 的亮度/自动亮度变更 / Observes external brightness changes. */
    private ContentObserver settingsObserver;

    // ================================================================
    //  生命周期 / Lifecycle
    // ================================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        initEinkService();
        setupListeners();
        setupSettingsObserver();

        appendLog(getString(R.string.log_app_started));
        appendLog(einkHelper.getServiceInfo());

        requestWriteSettingsPermission();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (settingsObserver != null) {
            getContentResolver().unregisterContentObserver(settingsObserver);
        }
    }

    // ================================================================
    //  权限处理 / Permission handling
    // ================================================================

    private static final int REQUEST_WRITE_SETTINGS = 1001;

    /**
     * 检查并请求 WRITE_SETTINGS 权限。
     * 在 Android 上这是一个特殊权限，不能通过普通的运行时权限流程授予，
     * 用户必须在系统设置页面手动开启。
     *
     * Check / request the WRITE_SETTINGS permission.
     * On Android this is a special permission that cannot be granted through
     * the normal runtime-permission flow; the user must toggle it in a
     * system settings screen.
     */
    private void requestWriteSettingsPermission() {
        if (Settings.System.canWrite(this)) {
            appendLog(getString(R.string.log_permission_granted));
            loadCurrentSettings();
        } else {
            appendLog(getString(R.string.log_permission_requesting));
            Toast.makeText(this,
                    R.string.toast_permission_required,
                    Toast.LENGTH_LONG).show();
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
                appendLog(getString(R.string.log_permission_granted) + " ✓");
                loadCurrentSettings();
            } else {
                appendLog(getString(R.string.log_permission_denied) + " ✗");
                Toast.makeText(this,
                        R.string.toast_permission_denied,
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    // ================================================================
    //  初始化视图 / View initialisation
    // ================================================================

    private void initViews() {
        seekbarBrightness    = findViewById(R.id.seekbar_brightness);
        seekbarColorTemp     = findViewById(R.id.seekbar_color_temp);
        switchAutoBrightness = findViewById(R.id.switch_auto_brightness);
        tvBrightnessValue    = findViewById(R.id.tv_brightness_value);
        tvColorTempValue     = findViewById(R.id.tv_color_temp_value);
        tvCurrentMode        = findViewById(R.id.tv_current_mode);
        tvLog                = findViewById(R.id.tv_log);

        // 亮度 −/+ 按钮 / Brightness step buttons
        Button btnBrightnessMinus = findViewById(R.id.btn_brightness_minus);
        Button btnBrightnessPlus  = findViewById(R.id.btn_brightness_plus);
        setupStepButton(btnBrightnessMinus, seekbarBrightness, tvBrightnessValue,
                -1, 0, MAX_UI_VALUE, progress -> {
                    currentBrightness = mapFromUI(progress, MAX_BRIGHTNESS);
                    writeBrightnessSettings();
                });
        setupStepButton(btnBrightnessPlus, seekbarBrightness, tvBrightnessValue,
                1, 0, MAX_UI_VALUE, progress -> {
                    currentBrightness = mapFromUI(progress, MAX_BRIGHTNESS);
                    writeBrightnessSettings();
                });

        // 色温 −/+ 按钮 / Color-temperature step buttons
        Button btnColorTempMinus = findViewById(R.id.btn_color_temp_minus);
        Button btnColorTempPlus  = findViewById(R.id.btn_color_temp_plus);
        setupStepButton(btnColorTempMinus, seekbarColorTemp, tvColorTempValue,
                -1, 0, MAX_UI_VALUE, progress -> {
                    currentColorTemp = mapFromUI(progress, getMaxColorTemp());
                    writeBrightnessSettings();
                });
        setupStepButton(btnColorTempPlus, seekbarColorTemp, tvColorTempValue,
                1, 0, MAX_UI_VALUE, progress -> {
                    currentColorTemp = mapFromUI(progress, getMaxColorTemp());
                    writeBrightnessSettings();
                });
    }

    private void initEinkService() {
        einkHelper = new EinkManagerHelper(this);
    }

    // ================================================================
    //  读取当前系统设置 / Load current system settings
    // ================================================================

    /**
     * 从 Settings.System 读取亮度、色温、自动亮度和屏幕模式，并更新所有控件。
     * Read brightness, color temperature, auto-brightness, and screen mode
     * from {@link Settings.System} and update all controls accordingly.
     */
    private void loadCurrentSettings() {
        try {
            ContentResolver resolver = getContentResolver();

            // screen_brightness_float 同时编码亮度和色温：
            //   float = (brightness / 100) + (colorTemp / 10000)
            // screen_brightness_float encodes both brightness and color temp
            float brightnessFloat = Settings.System.getFloat(
                    resolver, "screen_brightness_float", 0f);

            // 提取亮度原始值 (0–99) / Extract raw brightness (0–99)
            currentBrightness = Math.round(brightnessFloat * 10000f) / 100;
            if (currentBrightness > MAX_BRIGHTNESS) currentBrightness = MAX_BRIGHTNESS;
            int brightnessUI = mapToUI(currentBrightness, MAX_BRIGHTNESS);
            seekbarBrightness.setProgress(brightnessUI);
            tvBrightnessValue.setText(String.valueOf(brightnessUI));

            // 提取色温原始值 (0–24) / Extract raw color temperature (0–24)
            int colorTempRaw = Math.round(brightnessFloat * 10000f) % 100;
            currentColorTemp = colorTempRaw;
            int colorTempUI = mapToUI(colorTempRaw, getMaxColorTemp());
            seekbarColorTemp.setProgress(colorTempUI);
            tvColorTempValue.setText(String.valueOf(colorTempUI));

            // 自动亮度：0 = 关闭, 1 = 开启 / Auto-brightness: 0 = off, 1 = on
            isAutoBrightness = Settings.System.getInt(
                    resolver, "screen_brightness_mode", 0) == 1;
            switchAutoBrightness.setChecked(isAutoBrightness);

            // 屏幕刷新模式 / E-ink screen mode
            currentScreenMode = Settings.System.getInt(
                    resolver, "eink_screen_mode", 0);
            updateScreenModeUI(currentScreenMode);
        } catch (SecurityException e) {
            appendLog(getString(R.string.log_read_settings_failed, e.getMessage()));
        }
    }

    // ================================================================
    //  事件监听器 / Event listeners
    // ================================================================

    private void setupListeners() {
        // --- 亮度 SeekBar / Brightness SeekBar ---
        seekbarBrightness.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                tvBrightnessValue.setText(String.valueOf(progress));
                currentBrightness = mapFromUI(progress, MAX_BRIGHTNESS);
                writeBrightnessSettings();
                appendLog(getString(R.string.log_brightness_set, progress, currentBrightness));
            }
        });

        // --- 色温 SeekBar / Color-temperature SeekBar ---
        seekbarColorTemp.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                tvColorTempValue.setText(String.valueOf(progress));
                currentColorTemp = mapFromUI(progress, getMaxColorTemp());
                writeBrightnessSettings();
                appendLog(getString(R.string.log_color_temp_set, progress, currentColorTemp));
            }
        });

        // --- 自动亮度开关 / Auto-brightness switch ---
        switchAutoBrightness.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isAutoBrightness = isChecked;
            try {
                Settings.System.putInt(getContentResolver(),
                        "screen_brightness_mode", isChecked ? 1 : 0);
                appendLog(getString(isChecked
                        ? R.string.log_auto_brightness_on
                        : R.string.log_auto_brightness_off));
            } catch (Exception e) {
                appendLog(getString(R.string.log_auto_brightness_failed, e.getMessage()));
            }
        });

        // --- 屏幕模式按钮 / Screen mode buttons ---
        Button btnClear  = findViewById(R.id.btn_mode_clear);
        Button btnSmooth = findViewById(R.id.btn_mode_smooth);
        Button btnSpeed  = findViewById(R.id.btn_mode_speed);

        btnClear.setOnClickListener(v ->
                setScreenMode(0, getString(R.string.mode_clear)));
        btnSmooth.setOnClickListener(v ->
                setScreenMode(1, getString(R.string.mode_smooth)));
        btnSpeed.setOnClickListener(v ->
                setScreenMode(2, getString(R.string.mode_speed)));

        // --- 完全刷新 / Full refresh ---
        Button btnFullRefresh = findViewById(R.id.btn_full_refresh);
        btnFullRefresh.setOnClickListener(v -> {
            boolean success = einkHelper.screenRefresh(true, 1);
            appendLog(getString(success
                    ? R.string.log_full_refresh_ok
                    : R.string.log_full_refresh_fail));
        });

        // --- 清除日志 / Clear log ---
        Button btnClearLog = findViewById(R.id.btn_clear_log);
        btnClearLog.setOnClickListener(v -> {
            logBuilder.setLength(0);
            tvLog.setText(R.string.log_cleared);
        });
    }

    // ================================================================
    //  设置监听器（外部变更）/ Settings observer
    // ================================================================

    /**
     * 监听来自其他 app（如系统亮度滑块）的亮度/自动亮度变更，并同步 UI。
     * Listen for brightness / auto-brightness changes made by other apps
     * (e.g. the system brightness slider) and sync the UI.
     */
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

    // ================================================================
    //  写入亮度/色温 / Write brightness / color temperature
    // ================================================================

    /**
     * 将 currentBrightness 和 currentColorTemp 编码为合并的浮点数格式，
     * 写入 screen_brightness_float。
     *
     * Encode currentBrightness and currentColorTemp into the combined float
     * format and write to {@code screen_brightness_float}.
     *
     * <p>编码格式 / Encoding:
     * {@code value = (brightness / 100.0f) + (colorTemp / 10000.0f)}
     */
    private void writeBrightnessSettings() {
        isUpdatingFromSettings = true;
        try {
            float value = (currentBrightness / 100.0f) + (currentColorTemp / 10000.0f);
            value = Math.round(value * 10000f) / 10000f;
            Settings.System.putFloat(getContentResolver(),
                    "screen_brightness_float", value);
        } catch (SecurityException e) {
            appendLog(getString(R.string.log_write_brightness_failed, e.getMessage()));
            Log.e(TAG, "Failed to write brightness", e);
        } finally {
            isUpdatingFromSettings = false;
        }
    }

    // ================================================================
    //  屏幕模式 / Screen mode
    // ================================================================

    /**
     * 设置 e-ink 屏幕刷新模式。
     * Set the e-ink screen refresh mode.
     *
     * <p><b>已知限制 / Known limitation：</b>
     * 驱动模式会正确切换，但系统的快速设置面板不会同步更新。
     * The driver mode changes correctly, but the system Quick Settings
     * panel will not sync.
     *
     * @param mode 0 = 清晰 Clear, 1 = 流畅 Smooth, 2 = 快速 Speed
     * @param name 已本地化的模式名称 / Localised mode name
     */
    private void setScreenMode(int mode, String name) {
        isUpdatingFromSettings = true;
        try {
            boolean success = einkHelper.setScreenMode(mode);
            if (success) {
                currentScreenMode = mode;
                updateScreenModeUI(mode);
                appendLog(getString(R.string.log_screen_mode_set, name, mode));
            } else {
                appendLog(getString(R.string.log_screen_mode_failed));
            }
        } catch (Exception e) {
            appendLog(getString(R.string.log_screen_mode_error, e.getMessage()));
        } finally {
            isUpdatingFromSettings = false;
        }
    }

    /**
     * 更新"当前模式: …"标签。
     * Update the "Current Mode: …" label.
     */
    private void updateScreenModeUI(int mode) {
        String modeName;
        switch (mode) {
            case 0:  modeName = getString(R.string.mode_clear);  break;
            case 1:  modeName = getString(R.string.mode_smooth); break;
            case 2:  modeName = getString(R.string.mode_speed);  break;
            default: modeName = getString(R.string.mode_unknown, mode); break;
        }
        tvCurrentMode.setText(getString(R.string.current_mode, modeName));
    }

    // ================================================================
    //  步进按钮 / Step buttons (− / +)
    // ================================================================

    /** 按钮点击回调 / Callback when step button changes the SeekBar value. */
    @FunctionalInterface
    private interface OnStepChanged {
        void onChanged(int newProgress);
    }

    /**
     * 配置步进按钮：短按增减 1 格，长按 − 设为 0，长按 + 设为最大值。
     * Configure a step button: short-press adjusts by {@code step},
     * long-press jumps to {@code min} (−) or {@code max} (+).
     *
     * @param btn      按钮视图 / The Button view
     * @param seekBar  关联的 SeekBar / The associated SeekBar
     * @param tvLabel  显示当前数值的 TextView / The TextView showing the numeric value
     * @param step     +1 递增，−1 递减 / +1 for increment, −1 for decrement
     * @param min      SeekBar 最小值 / Minimum SeekBar value (typically 0)
     * @param max      SeekBar 最大值 / Maximum SeekBar value (typically 24)
     * @param callback SeekBar 更新后的回调 / Called after the SeekBar has been updated
     */
    private void setupStepButton(Button btn, SeekBar seekBar, TextView tvLabel,
                                 int step, int min, int max,
                                 OnStepChanged callback) {
        // 根据 SeekBar 判断是亮度还是色温，用于日志输出
        // Determine label for log messages
        boolean isBrightness = (seekBar == seekbarBrightness);
        String label = getString(isBrightness
                ? R.string.label_brightness
                : R.string.label_color_temp);

        // 短按：增减 1 / Short press: increment/decrement by 1
        btn.setOnClickListener(v -> {
            int current = seekBar.getProgress();
            int next = Math.max(min, Math.min(max, current + step));
            seekBar.setProgress(next);
            tvLabel.setText(String.valueOf(next));
            callback.onChanged(next);
            String sign = (step < 0) ? "−" : "+";
            appendLog(label + getString(R.string.log_step, label, sign, next));
        });

        // 长按：跳到最小值(−)或最大值(+) / Long press: jump to min(−) or max(+)
        btn.setOnLongClickListener(v -> {
            int target = (step < 0) ? min : max;
            seekBar.setProgress(target);
            tvLabel.setText(String.valueOf(target));
            callback.onChanged(target);
            if (step < 0) {
                appendLog(label + " " + getString(R.string.log_step_set_zero));
            } else {
                appendLog(label + " " + getString(R.string.log_step_set_max, target));
            }
            return true;
        });
    }

    // ================================================================
    //  工具方法 / Utility helpers
    // ================================================================

    /**
     * 将原始值 (0 … maxValue) 映射到 UI 范围 (0 … MAX_UI_VALUE)。
     * Map a raw value (0 … maxValue) to the UI range (0 … MAX_UI_VALUE).
     */
    private int mapToUI(int rawValue, int maxValue) {
        if (maxValue <= 0) return 0;
        return Math.round(((float) rawValue / maxValue) * MAX_UI_VALUE);
    }

    /**
     * 将 UI 值 (0 … MAX_UI_VALUE) 映射回原始范围 (0 … maxValue)。
     * Map a UI value (0 … MAX_UI_VALUE) back to the raw range (0 … maxValue).
     */
    private int mapFromUI(int uiValue, int maxValue) {
        return Math.round(((float) uiValue / MAX_UI_VALUE) * maxValue);
    }

    /**
     * 通过反射读取 PowerManager.BRIGHTNESS_COLORTEMP_MAX，
     * 如果不可访问则返回默认值 24。
     *
     * Read {@code PowerManager.BRIGHTNESS_COLORTEMP_MAX} via reflection,
     * falling back to 24 if the field is not accessible.
     */
    private int getMaxColorTemp() {
        try {
            return (int) android.os.PowerManager.class
                    .getField("BRIGHTNESS_COLORTEMP_MAX")
                    .get(null);
        } catch (Exception e) {
            return 24;
        }
    }

    /**
     * 向屏幕日志追加一行带时间戳的消息。
     * 日志超过约 3000 字符时自动截断。
     *
     * Append a timestamped line to the on-screen log.
     * The log is automatically trimmed when it exceeds ~3 000 characters.
     */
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

    // ================================================================
    //  内部类 / Inner classes
    // ================================================================

    /** SeekBar.OnSeekBarChangeListener 的空实现。No-op implementation. */
    private static abstract class SimpleSeekBarListener
            implements SeekBar.OnSeekBarChangeListener {
        @Override public void onStartTrackingTouch(SeekBar seekBar) {}
        @Override public void onStopTrackingTouch(SeekBar seekBar) {}
    }
}
