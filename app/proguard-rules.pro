# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Shizuku UserService (instantiated via reflection by Shizuku server)
-keep class com.bl4ckswordsman.cerberustiles.shizuku.SecureSettingsGrantUserService {
    public <init>(...);
}
-keep interface com.bl4ckswordsman.cerberustiles.shizuku.ISecureSettingsGrantService { *; }
-keep class com.bl4ckswordsman.cerberustiles.shizuku.ISecureSettingsGrantService$* { *; }

# Preserve Shizuku AIDL interface descriptors against R8 obfuscation
-keepnames interface moe.shizuku.server.**
-keepnames interface rikka.shizuku.**
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }