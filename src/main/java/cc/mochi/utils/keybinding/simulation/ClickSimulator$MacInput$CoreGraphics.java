package cc.mochi.utils.keybinding.simulation;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;

interface ClickSimulator$MacInput$CoreGraphics extends Library {
   ClickSimulator$MacInput$CoreGraphics INSTANCE = (ClickSimulator$MacInput$CoreGraphics)Native.load("CoreGraphics", ClickSimulator$MacInput$CoreGraphics.class);

   void CFRelease(Pointer pointer);

   Pointer CGEventCreateMouseEvent(Pointer pointer, int intValue, Pointer pointer2, int intValue2);

   Pointer CGEventCreateKeyboardEvent(Pointer pointer, short shortValue, boolean booleanValue);

   void CGEventPost(int intValue, Pointer pointer);
}
