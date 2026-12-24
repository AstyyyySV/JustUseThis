package cc.mochi.utils.keybinding.simulation;

import com.sun.jna.NativeLong;
import com.sun.jna.platform.unix.X11;
import com.sun.jna.platform.unix.X11.Display;
import com.sun.jna.platform.unix.X11.KeySym;
import com.sun.jna.platform.unix.X11.XTest;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;

final class ClickSimulator$LinuxInput implements ClickSimulator$NativeInput {
   private final Object lock = new Object();

   private static final NativeLong ZERO_DELAY = new NativeLong(0L);
   private final Display display;
   private static final Map<Integer, Long> XK_MAP = new HashMap<>();

   private int keycode(Key key) {
      if (key.getCategory() != Type.KEYSYM) {
         return 0;
      } else {
         long longValue = keysym(key.getCode());
         if (longValue == 0L) {
            return 0;
         } else {
            byte byteValue = X11.INSTANCE.XKeysymToKeycode(this.display, new KeySym(longValue));
            return byteValue & 0xFF;
         }
      }
   }

   public ClickSimulator$LinuxInput() {
      Display display2 = X11.INSTANCE.XOpenDisplay(null);
      if (display2 == null) {
         throw new IllegalStateException("Could not open X11 display");
      } else {
         this.display = display2;
      }
   }

   static {
      XK_MAP.put(256, 65307L);
      XK_MAP.put(257, 65293L);
      XK_MAP.put(258, 65289L);
      XK_MAP.put(259, 65288L);
      XK_MAP.put(260, 65379L);
      XK_MAP.put(261, 65535L);
      XK_MAP.put(262, 65363L);
      XK_MAP.put(263, 65361L);
      XK_MAP.put(264, 65364L);
      XK_MAP.put(265, 65362L);
      XK_MAP.put(266, 65365L);
      XK_MAP.put(267, 65366L);
      XK_MAP.put(268, 65360L);
      XK_MAP.put(269, 65367L);
      XK_MAP.put(280, 65509L);
      XK_MAP.put(281, 65300L);
      XK_MAP.put(282, 65407L);
      XK_MAP.put(283, 65377L);
      XK_MAP.put(284, 65299L);
      XK_MAP.put(340, 65505L);
      XK_MAP.put(341, 65507L);
      XK_MAP.put(342, 65513L);
      XK_MAP.put(343, 65515L);
      XK_MAP.put(344, 65506L);
      XK_MAP.put(345, 65508L);
      XK_MAP.put(346, 65514L);
      XK_MAP.put(347, 65516L);
      XK_MAP.put(348, 65383L);
      XK_MAP.put(320, 65456L);
      XK_MAP.put(321, 65457L);
      XK_MAP.put(322, 65458L);
      XK_MAP.put(323, 65459L);
      XK_MAP.put(324, 65460L);
      XK_MAP.put(325, 65461L);
      XK_MAP.put(326, 65462L);
      XK_MAP.put(327, 65463L);
      XK_MAP.put(328, 65464L);
      XK_MAP.put(329, 65465L);
      XK_MAP.put(330, 65454L);
      XK_MAP.put(331, 65455L);
      XK_MAP.put(332, 65450L);
      XK_MAP.put(333, 65453L);
      XK_MAP.put(334, 65451L);
      XK_MAP.put(335, 65421L);
      XK_MAP.put(336, 65469L);

      for (int intValue = 0; intValue < 24; intValue++) {
         XK_MAP.put(290 + intValue, 65470L + (long)intValue);
      }
   }

   private static long keysym(int intValue) {
      if (intValue >= 32 && intValue <= 126) {
         return (long)intValue;
      } else {
         Long objectValue = XK_MAP.get(intValue);
         return objectValue == null ? 0L : objectValue;
      }
   }

   @Override
   public void tap(int intValue) {
      int intValue2 = x11Button(intValue);
      if (intValue2 != 0) {
         synchronized (this.lock) {
            XTest.INSTANCE.XTestFakeButtonEvent(this.display, intValue2, true, ZERO_DELAY);
            X11.INSTANCE.XFlush(this.display);
            XTest.INSTANCE.XTestFakeButtonEvent(this.display, intValue2, false, ZERO_DELAY);
            X11.INSTANCE.XFlush(this.display);
         }
      }
   }

   @Override
   public void keyUp(Key key) {
      int intValue = this.keycode(key);
      if (intValue != 0) {
         synchronized (this.lock) {
            XTest.INSTANCE.XTestFakeKeyEvent(this.display, intValue, false, ZERO_DELAY);
            X11.INSTANCE.XFlush(this.display);
         }
      }
   }

   @Override
   public void down(int intValue) {
      int intValue2 = x11Button(intValue);
      if (intValue2 != 0) {
         synchronized (this.lock) {
            XTest.INSTANCE.XTestFakeButtonEvent(this.display, intValue2, true, ZERO_DELAY);
            X11.INSTANCE.XFlush(this.display);
         }
      }
   }

   private static int x11Button(int intValue) {
      byte byteValue;
      switch (intValue) {
         case 0:
            byteValue = 1;
            break;
         case 1:
            byteValue = 3;
            break;
         case 2:
            byteValue = 2;
            break;
         case 3:
            byteValue = 8;
            break;
         case 4:
            byteValue = 9;
            break;
         default:
            byteValue = 0;
      }

      return byteValue;
   }

   @Override
   public void keyDown(Key key) {
      int intValue = this.keycode(key);
      if (intValue != 0) {
         synchronized (this.lock) {
            XTest.INSTANCE.XTestFakeKeyEvent(this.display, intValue, true, ZERO_DELAY);
            X11.INSTANCE.XFlush(this.display);
         }
      }
   }

   @Override
   public void up(int intValue) {
      int intValue2 = x11Button(intValue);
      if (intValue2 != 0) {
         synchronized (this.lock) {
            XTest.INSTANCE.XTestFakeButtonEvent(this.display, intValue2, false, ZERO_DELAY);
            X11.INSTANCE.XFlush(this.display);
         }
      }
   }

   @Override
   public void keyTap(Key key) {
      int intValue = this.keycode(key);
      if (intValue != 0) {
         synchronized (this.lock) {
            XTest.INSTANCE.XTestFakeKeyEvent(this.display, intValue, true, ZERO_DELAY);
            X11.INSTANCE.XFlush(this.display);
            XTest.INSTANCE.XTestFakeKeyEvent(this.display, intValue, false, ZERO_DELAY);
            X11.INSTANCE.XFlush(this.display);
         }
      }
   }
}
