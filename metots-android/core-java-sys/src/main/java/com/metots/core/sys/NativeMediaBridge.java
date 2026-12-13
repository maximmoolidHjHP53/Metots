package com.metots.core.sys;
public final class NativeMediaBridge {
    static { try { System.loadLibrary("metots_native"); } catch (UnsatisfiedLinkError ignored) {} }
    public static native void enhanceInPlace(int[] px);
}
