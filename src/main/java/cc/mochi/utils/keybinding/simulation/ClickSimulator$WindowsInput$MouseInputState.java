package cc.mochi.utils.keybinding.simulation;

import com.sun.jna.platform.win32.BaseTSD.ULONG_PTR;
import com.sun.jna.platform.win32.WinDef.DWORD;
import com.sun.jna.platform.win32.WinDef.LONG;
import com.sun.jna.platform.win32.WinUser.INPUT;
import com.sun.jna.platform.win32.WinUser.MOUSEINPUT;

final class ClickSimulator$WindowsInput$MouseInputState {
   private final LONG dx = new LONG(0L);
   private final DWORD time;
   private final LONG dy = new LONG(0L);
   private final DWORD mouseData = new DWORD(0L);
   private final ULONG_PTR extra;
   public final INPUT input;
   private final DWORD dwFlags = new DWORD(0L);

   public ClickSimulator$WindowsInput$MouseInputState(INPUT input2) {
      this.time = new DWORD(0L);
      this.extra = new ULONG_PTR(0L);
      this.input = input2;
      input2.type = new DWORD(0L);
      input2.input.setType(MOUSEINPUT.class);
      input2.input.mi.dx = this.dx;
      input2.input.mi.dy = this.dy;
      input2.input.mi.mouseData = this.mouseData;
      input2.input.mi.dwFlags = this.dwFlags;
      input2.input.mi.time = this.time;
      input2.input.mi.dwExtraInfo = this.extra;
   }

   public void arm(int intValue, boolean booleanValue) {
      this.dwFlags.setValue((long)ClickSimulator$WindowsInput.mouseFlags(intValue, booleanValue));
      this.mouseData.setValue(intValue == 3 ? 1L : (intValue == 4 ? 2L : 0L));
      this.input.write();
   }
}
