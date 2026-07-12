package com.android.systemui.qs.view;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.Configuration;
import android.preference.PreferenceManager;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.ContextThemeWrapper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.android.systemui.R;
import com.android.systemui.qs.manager.QuickSettingManager;
import com.android.systemui.qs.utils.DataUtils;
import com.tpcdroid.global.handwrite.GlobalHandwriteManager;

/* JADX INFO: loaded from: classes.dex */
public class QuickSettingsLayout extends FrameLayout {
    private GlobalHandwriteManager handwriteManager;
    private HandwritingDialog handwritingIntroduceDialog;
    private QuickSettingSwitch mAutoMatic;
    private QuickSettingButton mBluetooth;
    private QuickSettingSeekBar mBrightness;
    private QuickSettingButton mClear;
    private QuickSettingButton mCollaboration;
    private DataUtils mDataUtils;
    private final int[] mDownPointerId;
    private int mDownPointers;
    private final long[] mDownTime;
    private final float[] mDownX;
    private final float[] mDownY;
    private QuickSettingButton mHandwriting;
    private TextView mHeadSetTips;
    private QuickSettingButton mMiracast;
    private QuickSettingManager mQuickSettingManager;
    private QuickSettingButton mRotation;
    private QuickSettingButton mScreen;
    private QuickSettingButton mSmooth;
    private QuickSettingButton mSpeed;
    private QuickSettingSeekBar mVoice;
    private LinearLayout mVolumeLayout;
    private QuickSettingSeekBar mWarmth;
    private QuickSettingButton mWifi;
    private float preFontScale;
    private String preLocale;
    private int preOrientation;
    private int screenHeight;
    private int screenWidth;
    private boolean volumeChangeFlag;

    static /* synthetic */ void lambda$initView$1(View view) {
    }

    public QuickSettingsLayout(Context context) {
        super(context);
        this.preOrientation = -1;
        this.preFontScale = -1.0f;
        this.preLocale = "";
        this.volumeChangeFlag = false;
        this.mDownPointerId = new int[32];
        this.mDownX = new float[32];
        this.mDownY = new float[32];
        this.mDownTime = new long[32];
        this.screenHeight = 0;
        this.screenWidth = 0;
        initView(context);
        this.handwriteManager = new GlobalHandwriteManager(context);
    }

    public QuickSettingsLayout(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.preOrientation = -1;
        this.preFontScale = -1.0f;
        this.preLocale = "";
        this.volumeChangeFlag = false;
        this.mDownPointerId = new int[32];
        this.mDownX = new float[32];
        this.mDownY = new float[32];
        this.mDownTime = new long[32];
        this.screenHeight = 0;
        this.screenWidth = 0;
        initView(context);
        this.handwriteManager = new GlobalHandwriteManager(context);
    }

    @SuppressLint({"NewApi"})
    private void initView(final Context context) {
        View viewInflate = View.inflate(context, R.layout.layout_quick_settings, null);
        addView(viewInflate, new FrameLayout.LayoutParams(-1, -1));
        this.screenHeight = context.getResources().getDisplayMetrics().heightPixels;
        this.screenWidth = context.getResources().getDisplayMetrics().widthPixels;
        QuickSettingButton quickSettingButton = (QuickSettingButton) viewInflate.findViewById(R.id.qs_wifi);
        this.mWifi = quickSettingButton;
        quickSettingButton.setText(R.string.qs_wifi);
        this.mWifi.setImageRes(R.drawable.selector_wifi_ic);
        QuickSettingButton quickSettingButton2 = (QuickSettingButton) viewInflate.findViewById(R.id.qs_bluetooth);
        this.mBluetooth = quickSettingButton2;
        quickSettingButton2.setText(R.string.quick_settings_bluetooth_label);
        this.mBluetooth.setImageRes(R.drawable.selector_bluetooth_ic);
        QuickSettingButton quickSettingButton3 = (QuickSettingButton) viewInflate.findViewById(R.id.qs_rotation);
        this.mRotation = quickSettingButton3;
        quickSettingButton3.setText(R.string.qs_rotation);
        this.mRotation.setImageRes(R.drawable.selector_rotation_ic);
        QuickSettingButton quickSettingButton4 = (QuickSettingButton) viewInflate.findViewById(R.id.qs_handwriting);
        this.mHandwriting = quickSettingButton4;
        quickSettingButton4.setText(R.string.qs_handwriting);
        this.mHandwriting.setImageRes(R.drawable.selector_handwriting_ic);
        QuickSettingButton quickSettingButton5 = (QuickSettingButton) viewInflate.findViewById(R.id.qs_miracast);
        this.mMiracast = quickSettingButton5;
        quickSettingButton5.setText(R.string.qs_miracast);
        this.mMiracast.setImageRes(R.drawable.selector_miracast_ic);
        QuickSettingButton quickSettingButton6 = (QuickSettingButton) viewInflate.findViewById(R.id.qs_collaboration);
        this.mCollaboration = quickSettingButton6;
        quickSettingButton6.setText(R.string.qs_collaboration);
        this.mCollaboration.setImageRes(R.drawable.selector_collaboration_ic);
        this.mCollaboration.setVisibility(4);
        QuickSettingButton quickSettingButton7 = (QuickSettingButton) viewInflate.findViewById(R.id.qs_screen);
        this.mScreen = quickSettingButton7;
        quickSettingButton7.setText(R.string.qs_screen);
        this.mScreen.setImageRes(R.drawable.selector_screen_ic);
        QuickSettingButton quickSettingButton8 = (QuickSettingButton) viewInflate.findViewById(R.id.qs_clear);
        this.mClear = quickSettingButton8;
        quickSettingButton8.setText(R.string.qs_clear);
        this.mClear.setImageRes(R.drawable.selector_clear_ic);
        QuickSettingButton quickSettingButton9 = (QuickSettingButton) viewInflate.findViewById(R.id.qs_speed);
        this.mSpeed = quickSettingButton9;
        quickSettingButton9.setText(R.string.qs_speed);
        this.mSpeed.setImageRes(R.drawable.selector_speed_ic);
        QuickSettingButton quickSettingButton10 = (QuickSettingButton) viewInflate.findViewById(R.id.qs_smooth);
        this.mSmooth = quickSettingButton10;
        quickSettingButton10.setText(R.string.qs_smooth);
        this.mSmooth.setImageRes(R.drawable.selector_smooth_ic);
        QuickSettingSeekBar quickSettingSeekBar = (QuickSettingSeekBar) viewInflate.findViewById(R.id.qs_brightness);
        this.mBrightness = quickSettingSeekBar;
        quickSettingSeekBar.setText(R.string.qs_brightness);
        QuickSettingSeekBar quickSettingSeekBar2 = (QuickSettingSeekBar) viewInflate.findViewById(R.id.qs_warmth);
        this.mWarmth = quickSettingSeekBar2;
        quickSettingSeekBar2.setText(R.string.qs_warmth);
        QuickSettingSeekBar quickSettingSeekBar3 = (QuickSettingSeekBar) viewInflate.findViewById(R.id.qs_voice);
        this.mVoice = quickSettingSeekBar3;
        quickSettingSeekBar3.setText(R.string.qs_voice);
        this.mVolumeLayout = (LinearLayout) viewInflate.findViewById(R.id.volume_layout);
        this.mHeadSetTips = (TextView) viewInflate.findViewById(R.id.headset_tips);
        QuickSettingSwitch quickSettingSwitch = (QuickSettingSwitch) viewInflate.findViewById(R.id.qs_automatic);
        this.mAutoMatic = quickSettingSwitch;
        quickSettingSwitch.setText(R.string.status_bar_settings_auto_brightness_label);
        if (this.mQuickSettingManager == null) {
            this.mQuickSettingManager = QuickSettingManager.getInstance(getContext());
        }
        this.mDataUtils = new DataUtils(context, false);
        findViewById(R.id.qs_content).setOnClickListener(new View.OnClickListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$wTm8Foal9MLso56MIEdrMnElqz4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                this.f$0.lambda$initView$0$QuickSettingsLayout(view);
            }
        });
        findViewById(R.id.real_qs_content).setOnClickListener(new View.OnClickListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$B8Ee8uxe7GyRqwGg5wD29Sn-clk
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                QuickSettingsLayout.lambda$initView$1(view);
            }
        });
        this.mWifi.setChecked(this.mQuickSettingManager.getWifiEnabled());
        this.mWifi.setListener(new QuickSettingListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$R0rGPkO5AaLqv9VphkNCEyCyLHw
            @Override // com.android.systemui.qs.view.QuickSettingListener
            public final void doing(Object obj) {
                this.f$0.lambda$initView$2$QuickSettingsLayout(obj);
            }
        });
        this.mWifi.setLongListener(new QuickSettingListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$4wmHKIiEpExq9KNIsDIp42uYAZw
            @Override // com.android.systemui.qs.view.QuickSettingListener
            public final void doing(Object obj) {
                this.f$0.lambda$initView$3$QuickSettingsLayout(obj);
            }
        });
        this.mBluetooth.setChecked(this.mQuickSettingManager.getBlueToothEnabled());
        this.mBluetooth.setListener(new QuickSettingListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$H3VSnz5EZ9VSRc5Kp5Uz8GSP1DA
            @Override // com.android.systemui.qs.view.QuickSettingListener
            public final void doing(Object obj) {
                this.f$0.lambda$initView$4$QuickSettingsLayout(obj);
            }
        });
        this.mBluetooth.setLongListener(new QuickSettingListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$8s01ozDuE90ChMZddT8GHK09dRo
            @Override // com.android.systemui.qs.view.QuickSettingListener
            public final void doing(Object obj) {
                this.f$0.lambda$initView$5$QuickSettingsLayout(obj);
            }
        });
        this.mHandwriting.setChecked(this.mQuickSettingManager.getHandwriting());
        this.mHandwriting.setListener(new QuickSettingListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$iW5zCBJ69POfpk0a5YYz2Q6lJBo
            @Override // com.android.systemui.qs.view.QuickSettingListener
            public final void doing(Object obj) {
                this.f$0.lambda$initView$6$QuickSettingsLayout(context, obj);
            }
        });
        this.mHandwriting.setLongListener(new QuickSettingListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$FlovYVi1BzwUl900cBPBaQTEhi0
            @Override // com.android.systemui.qs.view.QuickSettingListener
            public final void doing(Object obj) {
                this.f$0.lambda$initView$8$QuickSettingsLayout(obj);
            }
        });
        this.mRotation.setChecked(this.mQuickSettingManager.isRotationLocked());
        this.mRotation.setListener(new QuickSettingListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$6HIX169VtOqNs3zfXJRKgbQ6q6k
            @Override // com.android.systemui.qs.view.QuickSettingListener
            public final void doing(Object obj) {
                this.f$0.lambda$initView$9$QuickSettingsLayout(obj);
            }
        });
        this.mVoice.setMax(this.mQuickSettingManager.getAudioMax());
        this.mVoice.notNeedProgressChanged();
        this.mVoice.setValue(this.mQuickSettingManager.getAudioValue());
        this.mVoice.setListener(new QuickSettingListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$BXI858gwLfzqtMbMakfTxaUAEHA
            @Override // com.android.systemui.qs.view.QuickSettingListener
            public final void doing(Object obj) {
                this.f$0.lambda$initView$10$QuickSettingsLayout(obj);
            }
        });
        if (this.mQuickSettingManager.getWifiEnabled()) {
            String wifiName = this.mQuickSettingManager.getWifiName();
            QuickSettingButton quickSettingButton11 = this.mWifi;
            if (TextUtils.isEmpty(wifiName)) {
                wifiName = getContext().getString(R.string.qs_wifi);
            }
            quickSettingButton11.setText(wifiName);
        }
        if (this.mQuickSettingManager.getBlueToothEnabled()) {
            String blueToothName = this.mQuickSettingManager.getBlueToothName();
            this.mBluetooth.setText(TextUtils.isEmpty(blueToothName) ? getContext().getString(R.string.quick_settings_bluetooth_label) : blueToothName);
            if (!TextUtils.isEmpty(blueToothName)) {
                this.mVolumeLayout.setAlpha(1.0f);
                this.mHeadSetTips.setVisibility(8);
                this.mVoice.setClickable(true);
            } else {
                this.mVolumeLayout.setAlpha(0.4f);
                this.mHeadSetTips.setVisibility(0);
                this.mVoice.setClickable(false);
            }
        } else {
            this.mVolumeLayout.setAlpha(0.4f);
            this.mHeadSetTips.setVisibility(0);
            this.mVoice.setClickable(false);
        }
        this.mBrightness.setMax(24);
        this.mBrightness.setValue(this.mQuickSettingManager.getBrightnessForUI());
        this.mBrightness.setListener(new QuickSettingListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$JB-nwe63ChX30kLf7AE8TZPToAc
            @Override // com.android.systemui.qs.view.QuickSettingListener
            public final void doing(Object obj) {
                this.f$0.lambda$initView$11$QuickSettingsLayout(obj);
            }
        });
        this.mBrightness.setClickable(true);
        this.mBrightness.openLongPress();
        this.mWarmth.setMax(24);
        this.mWarmth.setValue(this.mQuickSettingManager.getColorTemperatureForUI());
        this.mWarmth.setListener(new QuickSettingListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$dK38XTkAzl1Hns_07uJVcaYBfNk
            @Override // com.android.systemui.qs.view.QuickSettingListener
            public final void doing(Object obj) {
                this.f$0.lambda$initView$12$QuickSettingsLayout(obj);
            }
        });
        this.mWarmth.setClickable(true);
        this.mWarmth.openLongPress();
        this.mMiracast.setText(R.string.qs_miracast);
        this.mMiracast.setImageRes(R.drawable.selector_miracast_ic);
        this.mMiracast.setChecked(this.mQuickSettingManager.getMiraCast());
        this.mMiracast.setListener(new QuickSettingListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$Uh8mu5BuGsQj3-A45hGeICrPRYQ
            @Override // com.android.systemui.qs.view.QuickSettingListener
            public final void doing(Object obj) {
                this.f$0.lambda$initView$13$QuickSettingsLayout(obj);
            }
        });
        this.mAutoMatic.setChecked(this.mQuickSettingManager.getAutoMatic());
        this.mAutoMatic.setListener(new QuickSettingListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$STYL735N2_c1eoVl9EJ40XLa10U
            @Override // com.android.systemui.qs.view.QuickSettingListener
            public final void doing(Object obj) {
                this.f$0.lambda$initView$14$QuickSettingsLayout(obj);
            }
        });
        this.mScreen.setChecked(false);
        this.mScreen.setListener(new QuickSettingListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$Rxw1Ohp8k6mMnQcN4ZuG_ytF_W8
            @Override // com.android.systemui.qs.view.QuickSettingListener
            public final void doing(Object obj) {
                this.f$0.lambda$initView$15$QuickSettingsLayout(obj);
            }
        });
        this.mClear.setOnClickListener(new View.OnClickListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$_tSkBmzz4C0Kdiz8NG1gNiZWXM8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                this.f$0.lambda$initView$16$QuickSettingsLayout(view);
            }
        });
        this.mSmooth.setOnClickListener(new View.OnClickListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$6rUZBMZIHMkiccJwwOL0xNmXq0s
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                this.f$0.lambda$initView$17$QuickSettingsLayout(view);
            }
        });
        this.mSpeed.setOnClickListener(new View.OnClickListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$pBN4VNLRTd3CoiMKajUL9tAl1KU
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                this.f$0.lambda$initView$18$QuickSettingsLayout(view);
            }
        });
        changeScreenModeUI(this.mQuickSettingManager.getEinkScreenMode());
        this.mQuickSettingManager.setChanegListener(new QuickSettingChangeListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$24WiURl6awjSFB0jpEIlHsDMZtM
            @Override // com.android.systemui.qs.view.QuickSettingChangeListener
            public final void onChange(String str, Object obj) {
                this.f$0.lambda$initView$22$QuickSettingsLayout(str, obj);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$0, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$0$QuickSettingsLayout(View view) {
        setVisibility(4);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$2, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$2$QuickSettingsLayout(Object obj) {
        this.mQuickSettingManager.setWifiEnabled(((Boolean) obj).booleanValue());
        sendData("EAS115");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$3, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$3$QuickSettingsLayout(Object obj) {
        setVisibility(4);
        this.mQuickSettingManager.runFunction(new Runnable() { // from class: com.android.systemui.qs.view.QuickSettingsLayout.1
            @Override // java.lang.Runnable
            public void run() {
                Intent intent = new Intent("android.settings.WIFI_SETTINGS");
                intent.addFlags(335544320);
                QuickSettingsLayout.this.getContext().startActivity(intent);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$4, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$4$QuickSettingsLayout(Object obj) {
        this.mQuickSettingManager.setBlueToothEnabled(((Boolean) obj).booleanValue());
        sendData("EAS118");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$5, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$5$QuickSettingsLayout(Object obj) {
        setVisibility(4);
        this.mQuickSettingManager.runFunction(new Runnable() { // from class: com.android.systemui.qs.view.QuickSettingsLayout.2
            @Override // java.lang.Runnable
            public void run() {
                Intent intent = new Intent("android.settings.BLUETOOTH_SETTINGS");
                intent.addFlags(335544320);
                QuickSettingsLayout.this.getContext().startActivity(intent);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$6, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$6$QuickSettingsLayout(Context context, Object obj) {
        Boolean bool = (Boolean) obj;
        this.mQuickSettingManager.setHandwriting(bool.booleanValue());
        if (bool.booleanValue()) {
            setVisibility(4);
            if (PreferenceManager.getDefaultSharedPreferences(context).getBoolean("handwritingNotRemindAgain", false)) {
                return;
            }
            showHandwritingIntroduceDialog();
            return;
        }
        HandwritingDialog handwritingDialog = this.handwritingIntroduceDialog;
        if (handwritingDialog != null) {
            handwritingDialog.dismiss();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$8, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$8$QuickSettingsLayout(Object obj) {
        setVisibility(4);
        this.mQuickSettingManager.runFunction(new Runnable() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$SvkH5QzXBYKUepNU2LSZ4r4Nl6Q
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$initView$7$QuickSettingsLayout();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$7, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$7$QuickSettingsLayout() {
        Intent intent = new Intent("eink.settings.intent.MORE_SETTINGS");
        intent.addFlags(335544320);
        getContext().startActivity(intent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$9, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$9$QuickSettingsLayout(Object obj) {
        Boolean bool = (Boolean) obj;
        this.mQuickSettingManager.setRotationLocked(bool.booleanValue());
        sendData("EQS103", "status", bool.booleanValue() ? "1" : "2");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$10, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$10$QuickSettingsLayout(Object obj) {
        Integer num = (Integer) obj;
        this.volumeChangeFlag = false;
        this.mQuickSettingManager.setAudioValue(num.intValue());
        sendData("EAS120", "type", "2", "volume", String.valueOf(num));
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$11, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$11$QuickSettingsLayout(Object obj) {
        Integer num = (Integer) obj;
        this.mQuickSettingManager.setBrightness(num.intValue());
        sendData("EAS124", "type", "2", "volume", String.valueOf(num));
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$12, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$12$QuickSettingsLayout(Object obj) {
        Integer num = (Integer) obj;
        this.mQuickSettingManager.setColorTemperature(num.intValue());
        sendData("EAS125", "type", "2", "volume", String.valueOf(num));
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$13, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$13$QuickSettingsLayout(Object obj) {
        Boolean bool = (Boolean) obj;
        this.mQuickSettingManager.setMiraCast(bool.booleanValue());
        sendData("EQS105", "type", "1", "action", bool.booleanValue() ? "2" : "1");
        if (bool.booleanValue()) {
            sendData("EQS104", "type", "1");
            this.mQuickSettingManager.runFunction(new Runnable() { // from class: com.android.systemui.qs.view.QuickSettingsLayout.3
                @Override // java.lang.Runnable
                public void run() {
                    Intent intent = new Intent("android.settings.CAST_SETTINGS");
                    intent.addFlags(335544320);
                    QuickSettingsLayout.this.getContext().startActivity(intent);
                }
            });
        }
        setVisibility(4);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$14, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$14$QuickSettingsLayout(Object obj) {
        this.mQuickSettingManager.setAutoMatic(((Boolean) obj).booleanValue());
        sendData("EAS121");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$15, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$15$QuickSettingsLayout(Object obj) {
        this.mQuickSettingManager.setEinkScreenMode();
        sendData("EQS102");
        this.mScreen.setChecked(false);
        setVisibility(4);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$16, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$16$QuickSettingsLayout(View view) {
        changeScreenModeUI(0);
        this.mQuickSettingManager.setEinkScreenMode(0);
        sendData("EAS123", "status", "Clear", "type", "2");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$17, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$17$QuickSettingsLayout(View view) {
        changeScreenModeUI(1);
        this.mQuickSettingManager.setEinkScreenMode(1);
        sendData("EAS123", "status", "Smooth", "type", "2");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$18, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$18$QuickSettingsLayout(View view) {
        changeScreenModeUI(2);
        this.mQuickSettingManager.setEinkScreenMode(2);
        sendData("EAS123", "status", "Speed", "type", "2");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:44:0x0096  */
    /* JADX INFO: renamed from: lambda$initView$22, reason: merged with bridge method [inline-methods] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public /* synthetic */ void lambda$initView$22$QuickSettingsLayout(java.lang.String r4, java.lang.Object r5) {
        /*
            Method dump skipped, instruction units count: 514
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.systemui.qs.view.QuickSettingsLayout.lambda$initView$22$QuickSettingsLayout(java.lang.String, java.lang.Object):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$19, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$19$QuickSettingsLayout() {
        this.mVolumeLayout.setAlpha(1.0f);
        this.mHeadSetTips.setVisibility(8);
        this.mVoice.setValue(this.mQuickSettingManager.getAudioValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$20, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$20$QuickSettingsLayout() {
        this.mVolumeLayout.setAlpha(0.4f);
        this.mHeadSetTips.setVisibility(0);
        this.mVoice.setValue(this.mQuickSettingManager.getAudioValue());
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$initView$21, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$initView$21$QuickSettingsLayout(int i) {
        this.mQuickSettingManager.setAudioValue(i);
        this.volumeChangeFlag = false;
    }

    private void showHandwritingIntroduceDialog() {
        HandwritingDialog handwritingDialog = new HandwritingDialog(new ContextThemeWrapper(getContext(), R.style.qs_theme));
        this.handwritingIntroduceDialog = handwritingDialog;
        handwritingDialog.setOnDismissListener(new DialogInterface.OnDismissListener() { // from class: com.android.systemui.qs.view.-$$Lambda$QuickSettingsLayout$iG_RyP8UT-0HPEyLfjxs6lnLq9o
            @Override // android.content.DialogInterface.OnDismissListener
            public final void onDismiss(DialogInterface dialogInterface) {
                this.f$0.lambda$showHandwritingIntroduceDialog$23$QuickSettingsLayout(dialogInterface);
            }
        });
        this.handwritingIntroduceDialog.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: lambda$showHandwritingIntroduceDialog$23, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void lambda$showHandwritingIntroduceDialog$23$QuickSettingsLayout(DialogInterface dialogInterface) {
        this.handwritingIntroduceDialog = null;
    }

    private void startGlobalHandWrite(boolean z) {
        if (z) {
            this.handwriteManager.start();
        } else {
            this.handwriteManager.stop();
        }
    }

    private void changeScreenModeUI(int i) {
        if (i == 0) {
            this.mClear.setChecked(true);
            this.mSmooth.setChecked(false);
            this.mSpeed.setChecked(false);
        } else if (i == 1) {
            this.mClear.setChecked(false);
            this.mSmooth.setChecked(true);
            this.mSpeed.setChecked(false);
        } else if (i == 2) {
            this.mClear.setChecked(false);
            this.mSmooth.setChecked(false);
            this.mSpeed.setChecked(true);
        }
    }

    @Override // android.view.View
    protected void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        if (this.preOrientation == configuration.orientation && this.preLocale.equals(configuration.locale.toString()) && this.preFontScale == configuration.fontScale) {
            return;
        }
        this.preOrientation = configuration.orientation;
        this.preLocale = configuration.locale.toString();
        this.preFontScale = configuration.fontScale;
        removeAllViews();
        initView(getContext());
    }

    private void sendData(String str) {
        ContentValues contentValues = new ContentValues();
        contentValues.put("Event", str);
        this.mDataUtils.sendData(null, DataUtils.SendType.APP, contentValues);
    }

    private void sendData(String str, String str2, String str3) {
        ContentValues contentValues = new ContentValues();
        contentValues.put("Event", str);
        contentValues.put(str2, str3);
        this.mDataUtils.sendData(null, DataUtils.SendType.APP, contentValues);
    }

    private void sendData(String str, String str2, String str3, String str4, String str5) {
        ContentValues contentValues = new ContentValues();
        contentValues.put("Event", str);
        contentValues.put(str2, str3);
        contentValues.put(str4, str5);
        this.mDataUtils.sendData(null, DataUtils.SendType.APP, contentValues);
    }

    @Override // android.widget.FrameLayout, android.view.View
    protected void onMeasure(int i, int i2) {
        super.onMeasure(i, i2);
        QuickSettingButton quickSettingButton = this.mClear;
        if (quickSettingButton == null || this.mSpeed == null || this.mSmooth == null || quickSettingButton.getChecked() || this.mSpeed.getChecked() || this.mSmooth.getChecked()) {
            return;
        }
        this.mWifi.setChecked(this.mQuickSettingManager.getWifiEnabled());
        this.mBluetooth.setChecked(this.mQuickSettingManager.getBlueToothEnabled());
        this.mRotation.setChecked(this.mQuickSettingManager.isRotationLocked());
        this.mVoice.setMax(this.mQuickSettingManager.getAudioMax());
        this.mVoice.setValue(this.mQuickSettingManager.getAudioValue());
        if (this.mQuickSettingManager.getBlueToothEnabled()) {
            String blueToothName = this.mQuickSettingManager.getBlueToothName();
            this.mBluetooth.setText(TextUtils.isEmpty(blueToothName) ? getContext().getString(R.string.quick_settings_bluetooth_label) : blueToothName);
            if (!TextUtils.isEmpty(blueToothName)) {
                this.mVolumeLayout.setAlpha(1.0f);
                this.mHeadSetTips.setVisibility(8);
                this.mVoice.setClickable(true);
            } else {
                this.mVolumeLayout.setAlpha(0.4f);
                this.mHeadSetTips.setVisibility(0);
                this.mVoice.setClickable(false);
            }
        } else {
            this.mVolumeLayout.setAlpha(0.4f);
            this.mHeadSetTips.setVisibility(0);
            this.mVoice.setClickable(false);
        }
        if (this.mQuickSettingManager.getWifiEnabled()) {
            String wifiName = this.mQuickSettingManager.getWifiName();
            QuickSettingButton quickSettingButton2 = this.mWifi;
            if (TextUtils.isEmpty(wifiName)) {
                wifiName = getContext().getString(R.string.qs_wifi);
            }
            quickSettingButton2.setText(wifiName);
        }
        this.mBrightness.setMax(24);
        this.mBrightness.setValue(this.mQuickSettingManager.getBrightnessForUI());
        this.mWarmth.setMax(24);
        this.mWarmth.setValue(this.mQuickSettingManager.getColorTemperatureForUI());
        this.mMiracast.setChecked(this.mQuickSettingManager.getMiraCast());
        this.mAutoMatic.setChecked(this.mQuickSettingManager.getAutoMatic());
        this.mScreen.setChecked(false);
        changeScreenModeUI(this.mQuickSettingManager.getEinkScreenMode());
    }

    @Override // android.view.View
    public void setVisibility(int i) {
        if (getVisibility() == 4 && i == 0) {
            sendData("EQS101");
        }
        super.setVisibility(i);
    }

    @Override // android.view.ViewGroup
    public boolean onInterceptTouchEvent(MotionEvent motionEvent) {
        return super.onInterceptTouchEvent(motionEvent);
    }

    @Override // android.view.ViewGroup, android.view.View
    public boolean dispatchTouchEvent(MotionEvent motionEvent) {
        if (motionEvent.getAction() == 0) {
            captureDown(motionEvent, 0);
        } else if (motionEvent.getAction() == 5) {
            captureDown(motionEvent, motionEvent.getActionIndex());
        } else if (detectSwipe(motionEvent) != 0) {
            setVisibility(4);
        }
        return super.dispatchTouchEvent(motionEvent);
    }

    private void captureDown(MotionEvent motionEvent, int i) {
        int iFindIndex = findIndex(motionEvent.getPointerId(i));
        if (iFindIndex != -1) {
            this.mDownX[iFindIndex] = motionEvent.getX(i);
            this.mDownY[iFindIndex] = motionEvent.getY(i);
            this.mDownTime[iFindIndex] = motionEvent.getEventTime();
        }
    }

    private int detectSwipe(MotionEvent motionEvent) {
        int historySize = motionEvent.getHistorySize();
        int pointerCount = motionEvent.getPointerCount();
        for (int i = 0; i < pointerCount; i++) {
            int iFindIndex = findIndex(motionEvent.getPointerId(i));
            if (iFindIndex != -1) {
                for (int i2 = 0; i2 < historySize; i2++) {
                    int iDetectSwipe = detectSwipe(iFindIndex, motionEvent.getHistoricalEventTime(i2), motionEvent.getHistoricalX(i, i2), motionEvent.getHistoricalY(i, i2));
                    if (iDetectSwipe != 0) {
                        return iDetectSwipe;
                    }
                }
                int iDetectSwipe2 = detectSwipe(iFindIndex, motionEvent.getEventTime(), motionEvent.getX(i), motionEvent.getY(i));
                if (iDetectSwipe2 != 0) {
                    return iDetectSwipe2;
                }
            }
        }
        return 0;
    }

    private int findIndex(int i) {
        int i2 = 0;
        while (true) {
            int i3 = this.mDownPointers;
            if (i2 >= i3) {
                if (i3 == 32 || i == -1) {
                    return -1;
                }
                int[] iArr = this.mDownPointerId;
                int i4 = i3 + 1;
                this.mDownPointers = i4;
                iArr[i3] = i;
                return i4 - 1;
            }
            if (this.mDownPointerId[i2] == i) {
                return i2;
            }
            i2++;
        }
    }

    private int detectSwipe(int i, long j, float f, float f2) {
        float f3 = this.mDownX[i];
        float f4 = this.mDownY[i];
        long j2 = j - this.mDownTime[i];
        if (f4 <= 54.0f && f2 > f4 + 54.0f && j2 < 400) {
            return 1;
        }
        if (f4 >= this.screenHeight - 54 && f2 < f4 - 54.0f && j2 < 400) {
            return 2;
        }
        if (f3 < this.screenWidth - 54 || f >= f3 - 54.0f || j2 >= 400) {
            return (f3 > 54.0f || f <= f3 + 54.0f || j2 >= 400) ? 0 : 4;
        }
        return 3;
    }
}