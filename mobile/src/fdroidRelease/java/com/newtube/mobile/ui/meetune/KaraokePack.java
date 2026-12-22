package com.newtube.mobile.ui.meetune;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;

import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * F-Droid / store-compliant stub for KaraokePack.
 * Dynamic runtime DEX/native-library downloading and DexClassLoader execution are omitted
 * in fdroidRelease to comply with F-Droid's inclusion policy.
 */
public final class KaraokePack {
    public enum State { UNSUPPORTED, NOT_DOWNLOADED, DOWNLOADING, READY }

    static final Executor WORKER = Runnable::run;

    private KaraokePack() {
    }

    static void prepareStorage(Context context) {
    }

    @Nullable
    public static String abi(Context context) {
        return null;
    }

    @Nullable
    static String mapAbi(String name) {
        if ("arm64".equals(name)) return "arm64-v8a";
        if ("x86_64".equals(name)) return "x86_64";
        return null;
    }

    static boolean runtimeReady(Context context) {
        return false;
    }

    static State state(Context context) {
        return State.UNSUPPORTED;
    }

    public static int percent() {
        return 0;
    }

    static void addListener(Runnable listener) {
    }

    static void removeListener(Runnable listener) {
    }

    static void notifyListeners() {
    }

    static boolean download(Context context, Consumer<Boolean> done) {
        if (done != null) {
            new Handler(Looper.getMainLooper()).post(() -> done.accept(false));
        }
        return false;
    }

    static boolean safeEntryName(String name) {
        return !name.isEmpty() && !name.equals(".") && !name.contains("..")
                && name.indexOf('/') < 0 && name.indexOf('\\') < 0;
    }

    static boolean enable(Context context) {
        return false;
    }

    static boolean delete(Context context) {
        return false;
    }
}
