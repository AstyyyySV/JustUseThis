package cc.mochi.utils.platform;

import com.sun.jna.Native;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.win32.StdCallLibrary;

interface OverlayWindowManager$User32Ext extends StdCallLibrary {
   OverlayWindowManager$User32Ext INSTANCE = (OverlayWindowManager$User32Ext)Native.load("user32", OverlayWindowManager$User32Ext.class);

   long SetWindowLongPtrW(HWND hwnd, int intValue, long longValue);

   boolean SetWindowPos(HWND hwnd, HWND hwnd2, int intValue, int intValue2, int intValue3, int intValue4, int intValue5);

   int GetWindowLongW(HWND hwnd, int intValue);

   HWND GetWindow(HWND hwnd, int intValue);

   int SetWindowLongW(HWND hwnd, int intValue, int intValue2);
}
