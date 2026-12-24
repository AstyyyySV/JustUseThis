package cc.mochi.utils.keybinding.simulation;

import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.DWORD;
import com.sun.jna.platform.win32.WinUser.INPUT;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;

final class ClickSimulator$WindowsInput implements ClickSimulator$NativeInput {
   private final ClickSimulator$WindowsInput$KeyInputState keyDown;

   private final INPUT[] mouseSingleUp;
   private static final int MOUSEEVENTF_LEFTUP = 4;

   private final INPUT[] mousePair = contiguousInputs(2);

   private final ClickSimulator$WindowsInput$MouseInputState mouseUp;

   private final INPUT[] keySingleDown;

   private static final int KEYEVENTF_EXTENDEDKEY = 1;

   private static final int MOUSEEVENTF_XUP = 256;
   private static final int MOUSEEVENTF_LEFTDOWN = 2;

   private final Object lock;
   private static final int MOUSEEVENTF_RIGHTUP = 16;
   private static final DWORD COUNT_ONE = new DWORD(1L);

   private final INPUT[] mouseSingleDown;

   private final int size;

   private final ClickSimulator$WindowsInput$MouseInputState mouseDown = new ClickSimulator$WindowsInput$MouseInputState(this.mousePair[0]);

   private final INPUT[] keyPair;
   private static final int MOUSEEVENTF_RIGHTDOWN = 8;

   private static final int MAPVK_VK_TO_VSC = 0;

   private static final int KEYEVENTF_KEYUP = 2;
   private static final int MOUSEEVENTF_MIDDLEDOWN = 32;

   private final INPUT[] keySingleUp;
   private static final DWORD COUNT_TWO = new DWORD(2L);

   private static final int MOUSEEVENTF_XDOWN = 128;

   private final ClickSimulator$WindowsInput$KeyInputState keyUp;

   private static final int[] SCAN_CODES = new int[256];
   private static final Map<Integer, Integer> VK_MAP = new HashMap<>();

   private static final int MOUSEEVENTF_MIDDLEUP = 64;

   public static int scanCode(int intValue) {
      if (intValue > 0 && intValue < SCAN_CODES.length) {
         int intValue2 = SCAN_CODES[intValue];
         if (intValue2 == 0) {
            intValue2 = User32.INSTANCE.MapVirtualKeyEx(intValue, 0, User32.INSTANCE.GetKeyboardLayout(0)) & 0xFF;
            SCAN_CODES[intValue] = intValue2 == 0 ? -1 : intValue2;
         }

         return Math.max(0, intValue2);
      } else {
         return 0;
      }
   }

   public static int mouseFlags(int intValue, boolean booleanValue) {
      int intValue2;
      switch (intValue) {
         case 0:
            intValue2 = booleanValue ? 2 : 4;
            break;
         case 1:
            intValue2 = booleanValue ? 8 : 16;
            break;
         case 2:
            intValue2 = booleanValue ? 32 : 64;
            break;
         case 3:
         case 4:
            intValue2 = booleanValue ? 128 : 256;
            break;
         default:
            intValue2 = 0;
      }

      return intValue2;
   }

   @Override
   public void down(int intValue) {
      this.mouseDown.arm(intValue, true);
      synchronized (this.lock) {
         User32.INSTANCE.SendInput(COUNT_ONE, this.mouseSingleDown, this.size);
      }
   }

   public static boolean extended(int intValue) {
      return intValue >= 33 && intValue <= 40 || intValue == 45 || intValue == 46 || intValue == 144 || intValue == 163 || intValue == 165;
   }

   private static INPUT[] contiguousInputs(int intValue) {
      return (INPUT[])new INPUT().toArray(intValue);
   }

   private static int vk(Key key) {
      if (key.getCategory() != Type.KEYSYM) {
         return 0;
      } else {
         int code = key.getCode();
         if (code >= 48 && code <= 57) {
            return code;
         } else if (code >= 65 && code <= 90) {
            return code;
         } else {
            Integer integer = VK_MAP.get(code);
            return integer == null ? 0 : integer;
         }
      }
   }

   public ClickSimulator$WindowsInput() {
      this.mouseUp = new ClickSimulator$WindowsInput$MouseInputState(this.mousePair[1]);
      this.mouseSingleDown = new INPUT[]{this.mouseDown.input};
      this.mouseSingleUp = new INPUT[]{this.mouseUp.input};
      this.keyPair = contiguousInputs(2);
      this.keyDown = new ClickSimulator$WindowsInput$KeyInputState(this.keyPair[0]);
      this.keyUp = new ClickSimulator$WindowsInput$KeyInputState(this.keyPair[1]);
      this.keySingleDown = new INPUT[]{this.keyDown.input};
      this.keySingleUp = new INPUT[]{this.keyUp.input};
      this.size = new INPUT().size();
      this.lock = new Object();
   }

   @Override
   public void keyUp(Key key) {
      int intValue = vk(key);
      if (intValue != 0) {
         this.keyUp.arm(intValue, true);
         synchronized (this.lock) {
            User32.INSTANCE.SendInput(COUNT_ONE, this.keySingleUp, this.size);
         }
      }
   }

   @Override
   public void tap(int intValue) {
      this.mouseDown.arm(intValue, true);
      this.mouseUp.arm(intValue, false);
      synchronized (this.lock) {
         User32.INSTANCE.SendInput(COUNT_TWO, this.mousePair, this.size);
      }
   }

   @Override
   public void keyDown(Key key) {
      int intValue = vk(key);
      if (intValue != 0) {
         this.keyDown.arm(intValue, false);
         synchronized (this.lock) {
            User32.INSTANCE.SendInput(COUNT_ONE, this.keySingleDown, this.size);
         }
      }
   }

   @Override
   public void keyTap(Key key) {
      int intValue = vk(key);
      if (intValue != 0) {
         this.keyDown.arm(intValue, false);
         this.keyUp.arm(intValue, true);
         synchronized (this.lock) {
            User32.INSTANCE.SendInput(COUNT_TWO, this.keyPair, this.size);
         }
      }
   }

   @Override
   public void up(int intValue) {
      this.mouseUp.arm(intValue, false);
      synchronized (this.lock) {
         User32.INSTANCE.SendInput(COUNT_ONE, this.mouseSingleUp, this.size);
      }
   }

   static {
      VK_MAP.put(32, 32);
      VK_MAP.put(39, 222);
      VK_MAP.put(44, 188);
      VK_MAP.put(45, 189);
      VK_MAP.put(46, 190);
      VK_MAP.put(47, 191);
      VK_MAP.put(59, 186);
      VK_MAP.put(61, 187);
      VK_MAP.put(91, 219);
      VK_MAP.put(92, 220);
      VK_MAP.put(93, 221);
      VK_MAP.put(96, 192);
      VK_MAP.put(256, 27);
      VK_MAP.put(257, 13);
      VK_MAP.put(258, 9);
      VK_MAP.put(259, 8);
      VK_MAP.put(260, 45);
      VK_MAP.put(261, 46);
      VK_MAP.put(262, 39);
      VK_MAP.put(263, 37);
      VK_MAP.put(264, 40);
      VK_MAP.put(265, 38);
      VK_MAP.put(266, 33);
      VK_MAP.put(267, 34);
      VK_MAP.put(268, 36);
      VK_MAP.put(269, 35);
      VK_MAP.put(280, 20);
      VK_MAP.put(281, 145);
      VK_MAP.put(282, 144);
      VK_MAP.put(283, 44);
      VK_MAP.put(284, 19);
      VK_MAP.put(340, 160);
      VK_MAP.put(341, 162);
      VK_MAP.put(342, 164);
      VK_MAP.put(343, 91);
      VK_MAP.put(344, 161);
      VK_MAP.put(345, 163);
      VK_MAP.put(346, 165);
      VK_MAP.put(347, 92);
      VK_MAP.put(348, 93);
      VK_MAP.put(320, 96);
      VK_MAP.put(321, 97);
      VK_MAP.put(322, 98);
      VK_MAP.put(323, 99);
      VK_MAP.put(324, 100);
      VK_MAP.put(325, 101);
      VK_MAP.put(326, 102);
      VK_MAP.put(327, 103);
      VK_MAP.put(328, 104);
      VK_MAP.put(329, 105);
      VK_MAP.put(330, 110);
      VK_MAP.put(331, 111);
      VK_MAP.put(332, 106);
      VK_MAP.put(333, 109);
      VK_MAP.put(334, 107);
      VK_MAP.put(335, 13);

      for (int intValue = 0; intValue < 24; intValue++) {
         VK_MAP.put(290 + intValue, 112 + intValue);
      }
   }
}
