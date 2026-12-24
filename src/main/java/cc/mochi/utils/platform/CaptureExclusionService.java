package cc.mochi.utils.platform;

import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.WinDef.HWND;
import org.lwjgl.glfw.GLFWNativeWin32;
import org.slf4j.Logger;
import org.slf4j.helpers.NOPLogger;

public final class CaptureExclusionService {
   private static boolean warned;

   private static final int WDA_NONE = 0;

   private static final int WDA_EXCLUDEFROMCAPTURE = 17;

   private static final Logger LOGGER = NOPLogger.NOP_LOGGER;

   public static boolean setWindowExcluded(long longValue, boolean booleanValue) {
      if (isSupported() && longValue != 0L) {
         try {
            long longValue2 = GLFWNativeWin32.glfwGetWin32Window(longValue);
            if (longValue2 == 0L) {
               return false;
            } else {
               HWND hwnd = new HWND(Pointer.createConstant(longValue2));
               boolean booleanValue2 = CaptureExclusionService$User32Ext.INSTANCE.SetWindowDisplayAffinity(hwnd, booleanValue ? 17 : 0);
               if (!booleanValue2 && !warned) {
                  warned = true;
                  LOGGER.warn("SetWindowDisplayAffinity was rejected; capture exclusion needs Windows 10 2004+");
               }

               return booleanValue2;
            }
         } catch (Throwable failure) {
            if (!warned) {
               warned = true;
               LOGGER.warn("Could not toggle window capture exclusion", failure);
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private CaptureExclusionService() {
   }

   public static boolean isSupported() {
      return Platform.isWindows();
   }
}
