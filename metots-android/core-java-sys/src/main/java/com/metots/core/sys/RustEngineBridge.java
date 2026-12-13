package com.metots.core.sys;
public final class RustEngineBridge {
    private static boolean ok = false;
    static { try { System.loadLibrary("metots_core"); ok = true; } catch (UnsatisfiedLinkError ignored) {} }
    public static boolean isActive() { return ok; }
    public static native String ping();
}
