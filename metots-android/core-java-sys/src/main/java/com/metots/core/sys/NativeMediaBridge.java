package com.metots.core.sys;

public final class NativeMediaBridge {
    private static boolean ok = false;
    static {
        try { System.loadLibrary("metots_native"); ok = true; }
        catch (UnsatisfiedLinkError ignored) {}
    }
    private NativeMediaBridge() {}
    public static boolean isActive() { return ok; }
    public static native void enhanceInPlace(int[] px);
}
