# SmartPaper Eink Test Tool

联想 SmartPaper / Yoga Paper 墨水屏测试工具，用于调试和学习 e-ink 屏幕控制接口。

A test tool for the Lenovo SmartPaper / Yoga Paper e-ink tablet, built for debugging and learning the e-ink screen control interfaces.

---

## 设备说明 / Device Notes

### SmartPaper (Overseas) vs YogaPaper (China)

| | SmartPaper (Overseas) | YogaPaper (China) |
|------|---------------------|---------------------|
| 开发者选项 / Developer options | ❌ 无法通过多次点击版本号开启 / Cannot enable via build number tapping | ❌ 无法通过多次点击版本号开启 / Cannot enable via build number tapping |
| ADB | ✅ 默认开启 / Enabled by default | ❌ 默认关闭，无法开启 / Disabled, cannot enable |
| 安装第三方应用 / Install 3rd-party apps | ✅ 无限制 / No restriction | ❌ 仅限应用商店 / App store only |

> **注意：** 本项目在中国版设备上测试，但该设备已通过 **RKDevTool** 刷入海外版固件，因此 ADB 可用。
>
> **Note:** This project was tested on a China-version device that was flashed to overseas firmware via **RKDevTool**, so ADB is available.

### 硬件参数 / Hardware Specs

- 处理器 / Processor: RK3566
- 屏幕分辨率 / Screen resolution: 1872 × 1404
- 系统版本 / Android version: 11

---

## 功能 / Features

| 功能 | 状态 | 说明 |
|------|------|------|
| 亮度调节 | ✅ | SeekBar + −/+ 按钮，长按设为 0/最大 |
| 色温调节 | ✅ | SeekBar + −/+ 按钮，长按设为 0/最大 |
| 自动亮度 | ✅ | Switch 开关 |
| 屏幕刷新模式 | ✅ | sendHwcCmd 改驱动，快速设置不同步 |
| 完全刷新 | ✅ | screenRefresh(true, 1) |
| 中英文切换 | ✅ | 跟随系统语言 |

| Feature | Status | Notes |
|---------|--------|-------|
| Brightness | ✅ | SeekBar + −/+ buttons, long-press for 0/max |
| Color temperature | ✅ | SeekBar + −/+ buttons, long-press for 0/max |
| Auto brightness | ✅ | Switch toggle |
| Screen refresh mode | ✅ | sendHwcCmd changes driver; Quick Settings panel does not sync |
| Full refresh | ✅ | screenRefresh(true, 1) |
| i18n (CN/EN) | ✅ | Follows system language |

---

## 已知限制 / Known Limitations

### 屏幕刷新模式无法与快速设置同步

通过 `sendHwcCmd(2001, [mode, 1])` 可以正确切换 e-ink 驱动的刷新模式（清晰/流畅/快速），但系统的快速设置面板不会同步更新。

原因：第三方 app 无法写入受限制的 `eink_screen_mode` 设置项（`Settings.System.putInt` 会被 SettingsProvider 拦截）。

**The screen mode can be changed via `sendHwcCmd(2001, [mode, 1])`, but the Quick Settings panel will not sync.** This is because third-party apps cannot write to the restricted `eink_screen_mode` setting — `Settings.System.putInt` is blocked by SettingsProvider.

### 为什么不用 sendOneFullFrame？/ Why not sendOneFullFrame?

`EinkManager.sendOneFullFrame()` 在联想设备上被 SELinux 策略阻止（`property_service` 写入被拒绝），即使能调用也不会触发屏幕闪烁刷新残影。

`EinkManager.sendOneFullFrame()` is blocked by SELinux policy on Lenovo devices (property_service write denied). Even if it could be called, it would not trigger a screen flash to clear residual images.

因此本项目使用 `EinkManager.screenRefresh(true, 1)` 来执行全屏刷新，该方法可以正常触发屏幕黑白闪烁以清除残影。

Therefore this project uses `EinkManager.screenRefresh(true, 1)` for full-screen refresh, which correctly triggers a black/white flash to clear residual images.

---

## 技术实现 / Technical Details

### 反射调用系统服务 / Reflection-based System Service Access

本项目通过反射调用 `android.os.EinkManager` 系统服务，参考了 [KOReader](https://github.com/koreader/koreader) 的 android-luajit-launcher 项目。

```java
// 获取 EinkManager 实例 / Obtain EinkManager instance
Method getSystemService = context.getClass().getMethod("getSystemService", String.class);
Object einkManager = getSystemService.invoke(context, "eink");

// 调用 screenRefresh / Invoke screenRefresh
Method screenRefresh = einkManagerClass.getMethod("screenRefresh", boolean.class, int.class);
screenRefresh.invoke(einkManager, true, 1);
```

### 亮度编码 / Brightness Encoding

亮度和色温合并编码为一个浮点数，写入 `screen_brightness_float`：

Brightness and color temperature are combined into a single float value written to `screen_brightness_float`:

```
float = (brightness / 100.0f) + (colorTemp / 10000.0f)
```

---

## temp 目录 / temp Directory

`temp/` 目录包含从系统 APK 中反编译获取的相关代码，仅供学习参考：

The `temp/` directory contains decompiled code from system APKs, for educational reference only:

| 文件 | 来源 | 说明 |
|------|------|------|
| `EinkManager.java` | `framework.jar` | 系统 EinkManager 服务接口 |
| `QuickSettingManager.java` | `SystemUI.apk` | 快速设置管理器，包含屏幕模式切换逻辑 |
| `QuickSettingsLayout.java` | `SystemUI.apk` | 快速设置界面布局 |

| File | Source | Description |
|------|--------|-------------|
| `EinkManager.java` | `framework.jar` | System EinkManager service interface |
| `QuickSettingManager.java` | `SystemUI.apk` | Quick Settings manager with screen mode logic |
| `QuickSettingsLayout.java` | `SystemUI.apk` | Quick Settings UI layout |

---

## 构建 / Build

```bash
./gradlew assembleDebug
```

需要 / Requires:
- Android SDK (compileSdk 35)
- Java 17
- Gradle 9.4.1

---

## 参考项目 / Related Projects

- [KOReader android-luajit-launcher](https://github.com/koreader/koreader) — EinkManager 反射调用的参考实现
- [KOReader android-luajit-launcher EPD controller](https://github.com/koreader/koreader/blob/master/base/frameworks/java/android-luajit-launcher/app/src/main/java/org/koreader/launcher/device/epd/rockchip/RK35xxEPDController.kt) — RK3566 e-ink 驱动控制参考