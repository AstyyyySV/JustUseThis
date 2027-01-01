package com.mathelord.eclipse.input;

import net.minecraft.client.MinecraftClient;

public final class ActivationClickSuppressor {
   private static boolean suppressAttackUntilRelease;
   private static int moduleAttackBypassDepth;

   private ActivationClickSuppressor() {
   }

   public static void arm() {
      suppressAttackUntilRelease = true;
   }

   public static void armIfAttackKeyHeld(boolean enabled) {
      MinecraftClient mc = MinecraftClient.getInstance();
      suppressAttackUntilRelease = enabled && mc != null && mc.options != null && mc.options.attackKey.isPressed();
   }

   public static void beginModuleAttack() {
      moduleAttackBypassDepth++;
   }

   public static void endModuleAttack() {
      if (moduleAttackBypassDepth > 0) {
         moduleAttackBypassDepth--;
      }
   }

   public static void clear() {
      suppressAttackUntilRelease = false;
      moduleAttackBypassDepth = 0;
   }

   public static boolean shouldSuppressAttack() {
      if (moduleAttackBypassDepth > 0) {
         return false;
      } else if (!suppressAttackUntilRelease) {
         return false;
      } else {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc != null && mc.options != null && mc.options.attackKey.isPressed()) {
            return true;
         } else {
            suppressAttackUntilRelease = false;
            return false;
         }
      }
   }
}
