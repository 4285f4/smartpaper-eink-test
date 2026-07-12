# Add project specific ProGuard rules here.
# Keep EinkManager reflective access
-keep class android.os.IEinkManager { *; }
-keep class android.os.ServiceManager { *; }
-keep class android.os.IBinder { *; }
