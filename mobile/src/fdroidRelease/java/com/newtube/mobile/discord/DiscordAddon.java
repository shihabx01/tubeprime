package com.newtube.mobile.discord;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;

import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * F-Droid / store-compliant stub for DiscordAddon.
 * Dynamic DEX downloading and DexClassLoader execution are omitted in fdroidRelease
 * to comply with F-Droid's inclusion policy (no runtime download of executable code).
 */
public final class DiscordAddon {
    public static final boolean SUPPORTED = false;
    public static final long SIZE = 0L;
    public static final Executor WORKER = Runnable::run;

    private DiscordAddon() {
    }

    public static boolean installed(Context context) {
        return false;
    }

    public static boolean downloading() {
        return false;
    }

    public static void download(Context context, Consumer<Boolean> done) {
        if (done != null) {
            new Handler(Looper.getMainLooper()).post(() -> done.accept(false));
        }
    }

    public static void remove(Context context) {
    }

    @Nullable
    static Class<?> entry(Context context) {
        return null;
    }

    @Nullable
    public static String call(Context context, String method, Object... args) {
        return null;
    }

    public static boolean signedIn(Context context) {
        return false;
    }

    @Nullable
    public static String userName(Context context) {
        return null;
    }

    public static void signIn(Context context, String token) {
    }

    public static void signOut(Context context) {
    }

    @Nullable
    static String token(Context context) {
        return null;
    }

    public static boolean videos(Context context) {
        return false;
    }

    public static void setVideos(Context context, boolean on) {
    }

    public static boolean music(Context context) {
        return false;
    }

    public static void setMusic(Context context, boolean on) {
    }
}
