package cc.mochi.utils.keybinding.simulation;

import com.sun.jna.platform.win32.BaseTSD.ULONG_PTR;
import com.sun.jna.platform.win32.WinDef.DWORD;
import com.sun.jna.platform.win32.WinDef.WORD;
import com.sun.jna.platform.win32.WinUser.INPUT;
import com.sun.jna.platform.win32.WinUser.KEYBDINPUT;

final class ClickSimulator$WindowsInput$KeyInputState {
   private final WORD wVk = new WORD(0L);
   private final DWORD dwFlags;
   public final INPUT input;
   private final ULONG_PTR extra;
   private final WORD wScan = new WORD(0L);
   private final DWORD time;

   public void arm(int intValue, boolean booleanValue) {
      this.wVk.setValue((long)intValue);
      this.wScan.setValue((long)ClickSimulator$WindowsInput.scanCode(intValue));
      int intValue2 = ClickSimulator$WindowsInput.extended(intValue) ? 1 : 0;
      this.dwFlags.setValue(booleanValue ? (long)(2 | intValue2) : (long)intValue2);
      this.input.write();
   }

   public ClickSimulator$WindowsInput$KeyInputState(INPUT input2) {
      this.dwFlags = new DWORD(0L);
      this.time = new DWORD(0L);
      this.extra = new ULONG_PTR(0L);
      this.input = input2;
      input2.type = new DWORD(1L);
      input2.input.setType(KEYBDINPUT.class);
      input2.input.ki.wVk = this.wVk;
      input2.input.ki.wScan = this.wScan;
      input2.input.ki.dwFlags = this.dwFlags;
      input2.input.ki.time = this.time;
      input2.input.ki.dwExtraInfo = this.extra;
   }
}
