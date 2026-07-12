package android.os;

import android.content.Context;
import android.util.Log;
import java.security.InvalidParameterException;

/* JADX INFO: loaded from: classes2.dex */
public class EinkManager {
    private static final boolean DEBUG = true;
    public static final int EINK_CMD_SET_GUESTURE = 2000;
    public static final int EINK_CMD_SET_SCREENMODE = 2001;
    public static final int EINK_DEFAULT_GLOBAL_GAMMA = 0;
    public static final int EINK_DEFAULT_GLOBAL_SPLEVEL = 0;
    public static final int EINK_FRWKCMD_BASE = 2000;
    public static final int EINK_FRWKCMD_END = 3000;
    public static final int EINK_MANACMD_BASE = 4000;
    public static final int EINK_MANACMD_END = 5000;
    public static final int EINK_MAX_GLOBAL_GAMMA = 7;
    public static final int EINK_MAX_GLOBAL_SPLEVEL = 6;
    public static final int EINK_MCMD_DEBUG_FBDUMP = 4002;
    public static final int EINK_MCMD_DEBUG_FRMDLY = 4003;
    public static final int EINK_MCMD_DEBUG_LOGGER = 4004;
    public static final int EINK_MCMD_PWSTATUS = 4000;
    public static final int EINK_MCMD_SHUTDOWN_SCREEN = 4005;
    public static final int EINK_MCMD_TOUCHSTATUS = 4001;
    public static final int EINK_MIN_GLOBAL_GAMMA = 0;
    public static final int EINK_MIN_GLOBAL_SPLEVEL = 0;
    public static final int EINK_SCREEN_MODE_CLEAR = 0;
    public static final int EINK_SCREEN_MODE_DEFAULT = 0;
    public static final int EINK_SCREEN_MODE_SMOOTH = 1;
    public static final int EINK_SCREEN_MODE_SPEED = 2;
    public static final String SETTING_A2_AUTO_GC_COUNT = "eink_a2_auto_gcx";
    public static final String SETTING_DU_AUTO_GC_COUNT = "eink_du_auto_gcx";
    public static final String SETTING_EINK_DBG_CMD = "eink_dbg_cmd";
    public static final String SETTING_EINK_GLOBAL_GAMMA = "eink_extrude_level";
    public static final String SETTING_EINK_GLOBAL_PW = "eink_global_pw";
    public static final String SETTING_EINK_GLOBAL_SPLEVEL = "eink_darker_level";
    public static final String SETTING_EINK_GRAY_REVERT = "eink_gray_revert";
    public static final String SETTING_EINK_SCREEN_MODE = "eink_screen_mode";
    public static final String SETTING_EINK_UI_AUTO = "eink_ui_full_auto";
    public static final String SETTING_EINK_USER_SPLEVEL = "eink_user_splevel";
    public static final String SETTING_GL_AUTO_GC_COUNT = "eink_gl_auto_gcx";
    public static final String SETTING_POWEROFF_KEEP_UI = "eink_power_keep_ui";
    public static final String SETTING_SLEEP_KEEP_UI = "eink_sleep_keep_ui";
    public static final String SETTING_TP_MAJOR = "sys_tp_major";
    public static final int SFC_SCMD_DITHERTYPE = 1002;
    public static final int SFC_SCMD_SCREENSET = 1005;
    private static final String TAG = "EinkManager";
    final Context mContext;
    final Handler mHandler;
    IEinkManager mService;
    private static boolean EINK = true;
    private static int num = 1;

    public class EinkMode {
        public static final String EPD_A2 = "12";
        public static final String EPD_A2_DITHER = "13";
        public static final String EPD_A2_ENTER = "16";
        public static final String EPD_AUTO = "0";
        public static final String EPD_AUTO_DU = "22";
        public static final String EPD_AUTO_DU4 = "23";
        public static final String EPD_DU = "14";
        public static final String EPD_DU4 = "15";
        public static final String EPD_FULL_GC16 = "2";
        public static final String EPD_FULL_GCC16 = "6";
        public static final String EPD_FULL_GL16 = "3";
        public static final String EPD_FULL_GLD16 = "5";
        public static final String EPD_FULL_GLR16 = "4";
        public static final String EPD_NULL = "-1";
        public static final String EPD_OVERLAY = "1";
        public static final String EPD_PART_GC16 = "7";
        public static final String EPD_PART_GCC16 = "11";
        public static final String EPD_PART_GL16 = "8";
        public static final String EPD_PART_GLD16 = "10";
        public static final String EPD_PART_GLR16 = "9";
        public static final String EPD_RESET = "17";

        private EinkMode() {
        }
    }

    private static void LOG(String msg) {
        Log.d(TAG, msg);
    }

    public EinkManager(Context context, IEinkManager service, Handler handler) {
        LOG("EinkManager constructor,service=" + service);
        this.mContext = context;
        this.mService = service;
        this.mHandler = handler;
    }

    public static void setEinkEnabled() {
        EINK = true;
    }

    public static boolean getEinkEnabled() {
        return EINK;
    }

    public void sendOneFullFrame() {
        try {
            LOG("sendOneFullFrame");
            int i = num + 1;
            num = i;
            num = i;
            if (i > 2147483547) {
                num = 1;
            }
            String numStr = num + "";
            this.mService.setProperty("sys.eink.one_full_mode_timeline", numStr);
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
        }
    }

    public boolean isValid() {
        return this.mService != null;
    }

    public void setMode(String einkMode) {
        try {
            this.mService.setProperty("sys.eink.mode", einkMode);
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
        }
    }

    public void setSysProperty(String propName, String propValue) {
        try {
            this.mService.setProperty(propName, propValue);
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
        }
    }

    public String getMode() {
        return SystemProperties.get("sys.eink.mode", EinkMode.EPD_PART_GC16);
    }

    public int init() {
        try {
            return this.mService.init();
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
            return -1;
        }
    }

    public int kill() {
        try {
            return this.mService.kill();
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
            return -1;
        }
    }

    public int standby() {
        try {
            return this.mService.standby();
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
            return -1;
        }
    }

    public int quitStandby() {
        try {
            return this.mService.quitStandby();
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
            return -1;
        }
    }

    public void screenRefresh(boolean afterWindowHide, int reserved) {
        IEinkManager iEinkManager = this.mService;
        if (iEinkManager == null) {
            LOG("EinkManager.screenRefresh()***: null Service, afterWindowHide=" + afterWindowHide + ",resv=" + reserved);
            return;
        }
        try {
            iEinkManager.screenRefresh(afterWindowHide, reserved);
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
        }
    }

    public void setScreenRotation(int rotation) {
        IEinkManager iEinkManager = this.mService;
        if (iEinkManager == null) {
            LOG("EinkManager.setScreenRotation()***: null Service, rotation=" + rotation);
            return;
        }
        try {
            iEinkManager.setScreenRotation(rotation);
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
        }
    }

    public void setGlobalGuestureEnabled(boolean z) {
        sendHwcCmd(2000, new int[]{1, z ? 1 : 0});
    }

    public void setStylusGuestureEnabled(boolean z) {
        int[] iArr = {2, z ? 1 : 0};
        Log.d(TAG, "setStylusGuesture: enable=" + z);
        sendHwcCmd(2000, iArr);
    }

    public void setScreenMode(int i, boolean z) {
        sendHwcCmd(2001, new int[]{i, z ? 1 : 0});
    }

    public void freezeScreen(boolean z, int i) {
        sendHwcCmd(1005, new int[]{1, z ? 1 : 0, i, 0});
    }

    public void shutDownScreen(int reason, int reserve) {
        int[] param = {reason, reserve, 0, 0};
        Log.d(TAG, "shutDownScreen: reason=" + reason);
        sendHwcCmd(EINK_MCMD_SHUTDOWN_SCREEN, param);
    }

    public void setDitherType(int ditherType) {
        int[] param = {9, ditherType, 0, 0};
        Log.d(TAG, "setDitherType: ditherType=" + ditherType);
        sendHwcCmd(1002, param);
    }

    public void enableFullUiAuto(boolean z) {
        sendHwcCmd(1002, new int[]{2, z ? 1 : 0, 0, 0});
    }

    public void setWindowTitle(String title, int winType) {
        try {
            String typeTitle = "" + winType + "@" + title;
            LOG("setWindowTitle:" + typeTitle);
            this.mService.setProperty("sys.eink.titlx", typeTitle);
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
        }
    }

    public void setUserGamma(int[] gammaTable64) {
        Log.d(TAG, "setUserGamma: gammaTable64=" + gammaTable64);
        if (gammaTable64 == null || gammaTable64.length != 64) {
            throw new InvalidParameterException("gammaTable Must be 64-lenght int-array");
        }
        try {
            this.mService.setUserGamma(gammaTable64);
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
        }
    }

    public void unsetUserGamma() {
        try {
            this.mService.unsetUserGamma();
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
        }
    }

    public int[] getUserSetGamma() {
        try {
            return this.mService.getUserSetGamma();
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
            return null;
        }
    }

    public int getSeqNum(int type) {
        IEinkManager iEinkManager = this.mService;
        if (iEinkManager == null) {
            LOG("EinkManager.getSeqNum()***: null Service, type=" + type);
            return -1;
        }
        try {
            return iEinkManager.getSeqNum(type);
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
            return -1;
        }
    }

    public int getActivityProperty(String cls, String pkg) {
        IEinkManager iEinkManager = this.mService;
        if (iEinkManager == null) {
            LOG("EinkManager.getActivityProperty()***: null Service, cls=" + cls);
            return 0;
        }
        try {
            return iEinkManager.getActivityProperty(cls, pkg);
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
            return 0;
        }
    }

    public int getTpMajor(int level) {
        IEinkManager iEinkManager = this.mService;
        if (iEinkManager == null) {
            LOG("EinkManager.getTpMajor()***: null Service, level=" + level);
            return 0;
        }
        try {
            return iEinkManager.getTpMajor(level);
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
            return 0;
        }
    }

    public void sendHwcCmd(int cmd, int[] param) {
        IEinkManager iEinkManager = this.mService;
        if (iEinkManager == null) {
            LOG("EinkManager.SendHWCCmd()***: null Service, cmd=" + cmd);
            return;
        }
        try {
            iEinkManager.sendHwcCmd(cmd, param);
        } catch (RemoteException e) {
            e.rethrowFromSystemServer();
        }
    }
}