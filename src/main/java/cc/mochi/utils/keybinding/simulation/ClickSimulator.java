package cc.mochi.utils.keybinding.simulation;

import cc.mochi.mixin.KeyBindingAccessor;
import cc.mochi.utils.platform.PlatformService;
import com.sun.jna.Platform;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.InputUtil.Key;
import org.slf4j.Logger;
import org.slf4j.helpers.NOPLogger;

public final class ClickSimulator {
   public static final int BUTTON_MIDDLE = 2;
   public static final int BUTTON_LEFT = 0;
   public static final int BUTTON_RIGHT = 1;
   private static final Logger LOGGER = NOPLogger.NOP_LOGGER;

   public static final int BUTTON_X2 = 4;
   public static final int BUTTON_X1 = 3;
   private static final ClickSimulator$NativeInput INPUT = selectInput();
   private static volatile boolean nativeHealthy = true;

   public static void leftClick() {
      tap(0);
   }

   public static void tap(int intValue, long longValue) {
      if (longValue <= 0L) {
         tap(intValue);
      } else {
         ClickSimulator$NativeInput input = INPUT;
         if (input != null && nativeCall(() -> callback$tap$1(input, intValue))) {
            ClickSimulator$HoldScheduler.schedule(longValue, () -> callback$tap$2(intValue));
         } else {
            fallbackTap(intValue);
         }
      }
   }

   private static void releaseButton(int intValue) {
      ClickSimulator$NativeInput input = INPUT;
      if (input != null) {
         nativeCall(() -> callback$releaseButton$10(input, intValue));
      }
   }

   public static void tapKey(KeyBinding keyBinding, long longValue) {
      if (keyBinding != null) {
         ClickSimulator$NativeInput input = INPUT;
         if (input == null) {
            fallbackTapKey(keyBinding);
         } else if (longValue <= 0L) {
            keyBinding.setPressed(true);
            if (!nativeCall(() -> callback$tapKey$5(input, keyBinding))) {
               fallbackPressKey(keyBinding);
            }

            keyBinding.setPressed(false);
         } else {
            keyBinding.setPressed(true);
            if (!nativeCall(() -> callback$tapKey$6(input, keyBinding))) {
               fallbackPressKey(keyBinding);
            } else {
               ClickSimulator$HoldScheduler.schedule(longValue, () -> callback$tapKey$7(keyBinding));
            }
         }
      }
   }

   private static void callback$release$4(ClickSimulator$NativeInput objectValue, int intValue) {
      objectValue.up(intValue);
   }

   public static void tapLeft() {
      tap(0);
   }

   private static void callback$press$3(ClickSimulator$NativeInput objectValue, int intValue) {
      objectValue.down(intValue);
   }

   private static boolean nativeCall(Runnable runnable) {
      if (INPUT != null && nativeHealthy) {
         try {
            runnable.run();
            return true;
         } catch (Throwable failure) {
            nativeHealthy = false;
            LOGGER.warn("Native input simulator failed, using in-process input for this session: {}", failure.toString());
            return false;
         }
      } else {
         return false;
      }
   }

   public static void tap(int intValue) {
      ClickSimulator$NativeInput input = INPUT;
      if (input == null || !nativeCall(() -> callback$tap$0(input, intValue))) {
         fallbackTap(intValue);
      }
   }

   public static void tapMiddle() {
      tap(2);
   }

   private static void callback$releaseKey$9(ClickSimulator$NativeInput objectValue, KeyBinding keyBinding) {
      objectValue.keyUp(boundKey(keyBinding));
   }

   public static void tapRight() {
      tap(1);
   }

   public static void press(int intValue) {
      ClickSimulator$NativeInput input = INPUT;
      if (input != null) {
         nativeCall(() -> callback$press$3(input, intValue));
      }
   }

   public static void pressKey(KeyBinding keyBinding) {
      if (keyBinding != null) {
         ClickSimulator$NativeInput input = INPUT;
         if (input == null) {
            fallbackPressKey(keyBinding);
         } else {
            keyBinding.setPressed(true);
            if (!nativeCall(() -> callback$pressKey$8(input, keyBinding))) {
               fallbackPressKey(keyBinding);
            }
         }
      }
   }

   private static void callback$tap$2(int intValue) {
      releaseButton(intValue);
   }

   private static ClickSimulator$NativeInput selectInput() {
      try {
         if (PlatformService.isMobile()) {
            return null;
         }

         if (Platform.isWindows()) {
            return new ClickSimulator$WindowsInput();
         }

         if (Platform.isMac()) {
            return new ClickSimulator$MacInput();
         }

         if (Platform.isLinux()) {
            return new ClickSimulator$LinuxInput();
         }
      } catch (Throwable failure) {
         LOGGER.warn("Native input simulator unavailable, using in-process fallback: {}", failure.toString());
      }

      return null;
   }

   private static void callback$tap$1(ClickSimulator$NativeInput objectValue, int intValue) {
      objectValue.down(intValue);
   }

   public static void releaseKey(KeyBinding keyBinding) {
      if (keyBinding != null) {
         ClickSimulator$NativeInput input = INPUT;
         if (input == null) {
            fallbackReleaseKey(keyBinding);
         } else if (!nativeCall(() -> callback$releaseKey$9(input, keyBinding))) {
            fallbackReleaseKey(keyBinding);
         } else {
            keyBinding.setPressed(false);
         }
      }
   }

   private static void callback$releaseButton$10(ClickSimulator$NativeInput objectValue, int intValue) {
      objectValue.up(intValue);
   }

   private static void callback$tapKey$7(KeyBinding keyBinding) {
      releaseKey(keyBinding);
   }

   private static void fallbackPressKey(KeyBinding keyBinding) {
      keyBinding.setPressed(true);
      if (keyBinding instanceof KeyBindingAccessor var1) {
         var1.setTimesPressed(var1.getTimesPressed() + 1);
      }
   }

   public static boolean isNative() {
      return INPUT != null && nativeHealthy;
   }

   public static void release(int intValue) {
      ClickSimulator$NativeInput input = INPUT;
      if (input != null) {
         nativeCall(() -> callback$release$4(input, intValue));
      }
   }

   public static void tapKey(KeyBinding keyBinding) {
      tapKey(keyBinding, 0L);
   }

   private static Key boundKey(KeyBinding keyBinding) {
      return InputUtil.fromTranslationKey(keyBinding.getBoundKeyTranslationKey());
   }

   private static void callback$tap$0(ClickSimulator$NativeInput objectValue, int intValue) {
      objectValue.tap(intValue);
   }

   private static void fallbackTapKey(KeyBinding keyBinding) {
      fallbackPressKey(keyBinding);
      fallbackReleaseKey(keyBinding);
   }

   private static void callback$tapKey$6(ClickSimulator$NativeInput objectValue, KeyBinding keyBinding) {
      objectValue.keyDown(boundKey(keyBinding));
   }

   private static void callback$pressKey$8(ClickSimulator$NativeInput objectValue, KeyBinding keyBinding) {
      objectValue.keyDown(boundKey(keyBinding));
   }

   private ClickSimulator() {
   }

   private static void fallbackReleaseKey(KeyBinding keyBinding) {
      keyBinding.setPressed(false);
   }

   private static void fallbackTap(int intValue) {
      MinecraftClient minecraftClient = MinecraftClient.getInstance();
      if (minecraftClient != null && minecraftClient.options != null) {
         KeyBinding keyBinding;
         switch (intValue) {
            case 0:
               keyBinding = minecraftClient.options.attackKey;
               break;
            case 1:
               keyBinding = minecraftClient.options.useKey;
               break;
            default:
               keyBinding = null;
         }

         if (keyBinding instanceof KeyBindingAccessor var3) {
            var3.setTimesPressed(var3.getTimesPressed() + 1);
         }
      }
   }

   private static void callback$tapKey$5(ClickSimulator$NativeInput objectValue, KeyBinding keyBinding) {
      objectValue.keyTap(boundKey(keyBinding));
   }
}
