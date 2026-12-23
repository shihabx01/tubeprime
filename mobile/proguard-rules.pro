# Safe R8 shrinking rules for TubePrime fdroidRelease (< 30 MB for IzzyOnDroid / F-Droid).
# Keep obfuscation off for clean stack traces and reflection safety.
-dontobfuscate

-keepattributes SourceFile,LineNumberTable
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeInvisibleAnnotations,RuntimeInvisibleParameterAnnotations
-keepattributes InnerClasses,EnclosingMethod

# Keep reflection/OAuth2/JsonPath/Gson/API packages (including googleapi UserCodeResult,
# googlecommon JsonPath/Retrofit converters, youtubeapi, prefs, WebView JS sign-in bridges)
# while letting R8 shrink unused legacy TV/okhttp/okio/third-party code to stay < 30 MB.
-keep class com.liskovsoft.googleapi.** { *; }
-keep class com.liskovsoft.googlecommon.** { *; }
-keep class com.liskovsoft.youtubeapi.** { *; }
-keep class com.liskovsoft.mediaserviceinterfaces.** { *; }
-keep class com.liskovsoft.sharedutils.** { *; }
-keep class com.liskovsoft.smartyoutubetv2.common.prefs.** { *; }
-keep class com.newtube.mobile.ui.signin.** { *; }
-keep class com.newtube.mobile.ui.common.Accent { *; }
-keep class com.newtube.mobile.ui.common.AppIcon { *; }

# Keep WebView @JavascriptInterface, Retrofit HTTP interfaces, and Gson annotated fields
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep interface * {
    @retrofit2.http.* <methods>;
}

# Keep JNI native bindings (J2V8, Cronet, Conscrypt, FFmpeg Media3, Glide WebP)
-keep class com.eclipsesource.v8.** { *; }
-keep class org.chromium.** { *; }
-keep class org.conscrypt.** { *; }
-keep class org.jellyfin.media3.decoder.ffmpeg.** { *; }
-keep class androidx.media3.** { *; }
-keep class com.bumptech.glide.** { *; }
-keep class com.github.zjupure.** { *; }
-keep class com.integration.webp.** { *; }

# Keep Protobuf (SABR / VoiceTranslator), Gson, JsonPath, Retrofit, DoubleTapPlayerView
-keep class * extends com.google.protobuf.GeneratedMessageLite { *; }
-keep class com.google.gson.** { *; }
-keep class com.jayway.jsonpath.** { *; }
-keep class net.minidev.json.** { *; }
-keep class retrofit2.** { *; }
-keep class com.github.vkay94.** { *; }
-keep class dev.mobile.dadb.** { *; }

# Keep native methods everywhere
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# Keep custom Views & Android components referenced from XML
-keepclasseswithmembers class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Suppress non-Android / optional compile-only reference warnings in libraries
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn com.jayway.jsonpath.**
-dontwarn retrofit2.**
-dontwarn org.slf4j.**
-dontwarn org.chromium.**
-dontwarn org.conscrypt.**
-dontwarn com.eclipsesource.v8.**
-dontwarn okio.**
-dontwarn okhttp3.**
-dontwarn io.reactivex.**
-dontwarn kotlin.**
-dontwarn javax.annotation.**
-dontwarn java.lang.invoke.**
-dontwarn java.beans.**
-dontwarn sun.misc.**
-dontwarn com.google.errorprone.**
-dontwarn org.checkerframework.**
-dontwarn net.minidev.**
-dontwarn org.mozilla.javascript.**
-dontwarn com.squareup.**
-dontwarn dev.mobile.dadb.**
-dontwarn com.sun.jna.**
-dontwarn javax.naming.**
-dontwarn lombok.**
-dontwarn org.xbill.DNS.**
