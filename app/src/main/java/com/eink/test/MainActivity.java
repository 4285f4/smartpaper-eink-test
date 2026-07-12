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

/**
 * Main activity for the E-ink Test Tool.
 *
 * Provides controls for:
 *  - Brightness and color-temperature adjustment (SeekBar + step buttons)
 *  - Auto-brightness toggle
 *  - E-ink screen refresh mode switching (Clear / Smooth / Speed)
 *  - Full-screen refresh trigger
 *  - On-screen log viewer
 *
 * Brightness/color-temperature are written via {@link Settings.System#putFloat}
 * with the combined encoding used by Lenovo's QuickSettingManager:
 *   float = (brightness / 100.0f) + (colorTemp / 10000.0f)
 *
 * Screen refresh mode is set through the EinkManager system service via
 * reflection ({@code sendHwcCmd(2001, [mode, 1])}). A third-party app
 * cannot write to the restricted {@code eink_screen_mode} setting, so
 * the Quick Settings panel will not stay in sync.
 */
public class MainActivity extends Activity {

    private static final String TAG = "EinkTest";

    // ---------- UI range constants ----------

    /** Max value shown on SeekBars (0‑24). */
    private static final int MAX_UI_VALUE = 24;

    /** Max raw brightness value accepted by the system (0‑99). */
    private static final int MAX_BRIGHTNESS = 99;

    // ---------- Views ----------

    private SeekBar seekbarBrightness;
    private SeekBar seekbarColorTemp;
    private Switch switchAutoBrightness;
    private TextView tvBrightnessValue;
    private TextView tvColorTempValue;
    private TextView tvCurrentMode;
    private TextView tvLog;

    // ---------- Helpers / state ----------

    /** Reflection-based wrapper around the system EinkManager service. */
    private EinkManagerHelper einkHelper;

    /** Current raw brightness (0–99). */
    private int currentBrightness = 0;

    /** Current raw color temperature (0–24). */
    private int currentColorTemp = 0;

    /** Current e-ink screen mode: 0 = Clear, 1 = Smooth, 2 = Speed. */
    private int currentScreenMode = -1;

    /** Whether auto-brightness is enabled. */
    private boolean isAutoBrightness = false;

    /**
     * Guard flag to prevent infinite observer loops:
     * set to {@code true} while we are programmatically writing to
     * Settings.System so that the ContentObserver ignores the change.
     */
    private boolean isUpdatingFromSettings = false;

    // ---------- Log ----------

    private final StringBuilder logBuilder = new StringBuilder();
    private final SimpleDateFormat timeFormat =
            new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    /** Observes brightness / auto-brightness changes from other apps. */
    private ContentObserver settingsObserver;

    // ================================================================
    //  Lifecycle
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
    //  Permission handling
    // ================================================================

    private static final int REQUEST_WRITE_SETTINGS = 1001;

    /**
     * Check / request the WRITE_SETTINGS permission.
     * On Android this is a special permission that cannot be granted
     * through the normal runtime-permission flow; the user must toggle
     * it in a system settings screen.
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
    //  View initialisation
    // ================================================================

    private void initViews() {
        seekbarBrightness    = findViewById(R.id.seekbar_brightness);
        seekbarColorTemp     = findViewById(R.id.seekbar_color_temp);
        switchAutoBrightness = findViewById(R.id.switch_auto_brightness);
        tvBrightnessValue    = findViewById(R.id.tv_brightness_value);
        tvColorTempValue     = findViewById(R.id.tv_color_temp_value);
        tvCurrentMode        = findViewById(R.id.tv_current_mode);
        tvLog                = findViewById(R.id.tv_log);

        // Brightness step buttons (− / +)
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

        // Color-temperature step buttons (− / +)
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
    //  Load current system settings into the UI
    // ================================================================

    /**
     * Read brightness, color temperature, auto-brightness, and screen mode
     * from {@link Settings.System} and update all controls accordingly.
     */
    private void loadCurrentSettings() {
        try {
            ContentResolver resolver = getContentResolver();

            // screen_brightness_float encodes both brightness and color temp:
            //   float = (brightness / 100) + (colorTemp / 10000)
            float brightnessFloat = Settings.System.getFloat(
                    resolver, "screen_brightness_float", 0f);

            // Extract raw brightness (0–99)
            currentBrightness = Math.round(brightnessFloat * 10000f) / 100;
            if (currentBrightness > MAX_BRIGHTNESS) currentBrightness = MAX_BRIGHTNESS;
            int brightnessUI = mapToUI(currentBrightness, MAX_BRIGHTNESS);
            seekbarBrightness.setProgress(brightnessUI);
            tvBrightnessValue.setText(String.valueOf(brightnessUI));

            // Extract raw color temperature (0–24)
            int colorTempRaw = Math.round(brightnessFloat * 10000f) % 100;
            currentColorTemp = colorTempRaw;
            int colorTempUI = mapToUI(colorTempRaw, getMaxColorTemp());
            seekbarColorTemp.setProgress(colorTempUI);
            tvColorTempValue.setText(String.valueOf(colorTempUI));

            // Auto-brightness: 0 = off, 1 = on
            isAutoBrightness = Settings.System.getInt(
                    resolver, "screen_brightness_mode", 0) == 1;
            switchAutoBrightness.setChecked(isAutoBrightness);

            // E-ink screen mode
            currentScreenMode = Settings.System.getInt(
                    resolver, "eink_screen_mode", 0);
            updateScreenModeUI(currentScreenMode);
        } catch (SecurityException e) {
            appendLog(getString(R.string.log_read_settings_failed, e.getMessage()));
        }
    }

    // ================================================================
    //  Event listeners
    // ================================================================

    private void setupListeners() {
        // --- Brightness SeekBar ---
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

        // --- Color-temperature SeekBar ---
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

        // --- Auto-brightness switch ---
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

        // --- Screen mode buttons ---
        Button btnClear  = findViewById(R.id.btn_mode_clear);
        Button btnSmooth = findViewById(R.id.btn_mode_smooth);
        Button btnSpeed  = findViewById(R.id.btn_mode_speed);

        btnClear.setOnClickListener(v ->
                setScreenMode(0, getString(R.string.mode_clear)));
        btnSmooth.setOnClickListener(v ->
                setScreenMode(1, getString(R.string.mode_smooth)));
        btnSpeed.setOnClickListener(v ->
                setScreenMode(2, getString(R.string.mode_speed)));

        // --- Full refresh ---
        Button btnFullRefresh = findViewById(R.id.btn_full_refresh);
        btnFullRefresh.setOnClickListener(v -> {
            boolean success = einkHelper.screenRefresh(true, 1);
            appendLog(getString(success
                    ? R.string.log_full_refresh_ok
                    : R.string.log_full_refresh_fail));
        });

        // --- Clear log ---
        Button btnClearLog = findViewById(R.id.btn_clear_log);
        btnClearLog.setOnClickListener(v -> {
            logBuilder.setLength(0);
            tvLog.setText(R.string.log_cleared);
        });
    }

    // ================================================================
    //  Settings observer (external changes)
    // ================================================================

    /**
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
    //  Write brightness / color temperature
    // ================================================================

    /**
     * Encode currentBrightness and currentColorTemp into the combined
     * float format and write to {@code screen_brightness_float}.
     *
     * <p>Encoding: {@code value = (brightness / 100.0f) + (colorTemp / 10000.0f)}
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
    //  Screen mode
    // ================================================================

    /**
     * Set the e-ink screen refresh mode.
     *
     * @param mode 0 = Clear, 1 = Smooth, 2 = Speed
     * @param name Human-readable name (already localised by the caller)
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
    //  Step buttons (− / +)
    // ================================================================

    /** Callback invoked when the step button changes the SeekBar value. */
    @FunctionalInterface
    private interface OnStepChanged {
        void onChanged(int newProgress);
    }

    /**
     * Configure a step button that adjusts a SeekBar by {@code step} on
     * short-press, or jumps to {@code min} / {@code max} on long-press.
     *
     * @param btn      The Button view
     * @param seekBar  The associated SeekBar
     * @param tvLabel  The TextView showing the current numeric value
     * @param step     +1 for increment, −1 for decrement
     * @param min      Minimum SeekBar value (typically 0)
     * @param max      Maximum SeekBar value (typically 24)
     * @param callback Called after the SeekBar has been updated
     */
    private void setupStepButton(Button btn, SeekBar seekBar, TextView tvLabel,
                                 int step, int min, int max,
                                 OnStepChanged callback) {
        // Determine which label to use in log messages
        boolean isBrightness = (seekBar == seekbarBrightness);
        String label = getString(isBrightness
                ? R.string.label_brightness
                : R.string.label_color_temp);

        // Short press: increment / decrement by 1
        btn.setOnClickListener(v -> {
            int current = seekBar.getProgress();
            int next = Math.max(min, Math.min(max, current + step));
            seekBar.setProgress(next);
            tvLabel.setText(String.valueOf(next));
            callback.onChanged(next);
            String sign = (step < 0) ? "−" : "+";
            appendLog(label + getString(R.string.log_step, label, sign, next));
        });

        // Long press: jump to min (−) or max (+)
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
    //  Utility helpers
    // ================================================================

    /** Map a raw value (0 … maxValue) to the UI range (0 … MAX_UI_VALUE). */
    private int mapToUI(int rawValue, int maxValue) {
        if (maxValue <= 0) return 0;
        return Math.round(((float) rawValue / maxValue) * MAX_UI_VALUE);
    }

    /** Map a UI value (0 … MAX_UI_VALUE) back to the raw range (0 … maxValue). */
    private int mapFromUI(int uiValue, int maxValue) {
        return Math.round(((float) uiValue / MAX_UI_VALUE) * maxValue);
    }

    /**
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
    //  Inner classes
    // ================================================================

    /** No-op implementation of {@link SeekBar.OnSeekBarChangeListener}. */
    private static abstract class SimpleSeekBarListener
            implements SeekBar.OnSeekBarChangeListener {
        @Override public void onStartTrackingTouch(SeekBar seekBar) {}
        @Override public void onStopTrackingTouch(SeekBar seekBar) {}
    }
}
