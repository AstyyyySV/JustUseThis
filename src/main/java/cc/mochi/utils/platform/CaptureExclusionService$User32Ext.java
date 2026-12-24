package cc.mochi.utils.platform;

import com.sun.jna.Native;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.win32.StdCallLibrary;

interface CaptureExclusionService$User32Ext extends StdCallLibrary {
   CaptureExclusionService$User32Ext INSTANCE = (CaptureExclusionService$User32Ext)Native.load("user32", CaptureExclusionService$User32Ext.class);

   boolean SetWindowDisplayAffinity(HWND hwnd, int intValue);
}
