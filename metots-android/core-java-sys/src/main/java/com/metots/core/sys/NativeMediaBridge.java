package com.metots.core.sys;

public final class NativeMediaBridge {
    private static boolean ok = false;
    static {
        try { System.loadLibrary("metots_native"); ok = true; }
        catch (Throwable ignored) { ok = false; }
    }
    private NativeMediaBridge() {}
    public static boolean isActive() { return ok; }
    private static native void nativeEnhanceInPlace(int[] px);
    public static void enhanceInPlace(int[] px) {
        if (ok && px != null) nativeEnhanceInPlace(px);
    }
}
