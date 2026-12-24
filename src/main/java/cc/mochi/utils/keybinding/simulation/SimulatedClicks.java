package cc.mochi.utils.keybinding.simulation;

import cc.mochi.event.impl.player.TickEndEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;

public final class SimulatedClicks {
   private static final int BUTTONS = 3;
   private static final SimulatedClicks INSTANCE = new SimulatedClicks();
   private static final boolean[] HELD = new boolean[3];

   public static boolean rightOn(MinecraftClient minecraftClient, BlockPos blockPos) {
      if (blockPos != null && canSimulate(minecraftClient)) {
         if (minecraftClient.crosshairTarget instanceof BlockHitResult var2 && var2.getType() == Type.BLOCK) {
            return var2.getBlockPos().equals(blockPos) && tap(minecraftClient, 1);
         }

         return false;
      } else {
         return false;
      }
   }

   public static void releaseAll() {
      for (int intValue = 0; intValue < 3; intValue++) {
         release(intValue);
      }
   }

   private static boolean isButton(int intValue) {
      return intValue >= 0 && intValue < 3;
   }

   public static boolean canSimulate(MinecraftClient minecraftClient) {
      return minecraftClient != null && minecraftClient.currentScreen == null && minecraftClient.player != null;
   }

   public static boolean tap(MinecraftClient minecraftClient, int intValue) {
      if (canSimulate(minecraftClient) && isButton(intValue)) {
         ClickSimulator.tap(intValue);
         return true;
      } else {
         return false;
      }
   }

   @EventHandler
   private void onTickEnd(TickEndEvent tickEndEvent) {
      releaseAll();
   }

   public static boolean leftOn(MinecraftClient minecraftClient, Entity entity) {
      if (entity != null && canSimulate(minecraftClient)) {
         if (minecraftClient.crosshairTarget instanceof EntityHitResult var2 && var2.getEntity() == entity && tap(minecraftClient, 0)) {
            return true;
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean isHeld(int intValue) {
      return isButton(intValue) && HELD[intValue];
   }

   public static boolean hold(MinecraftClient minecraftClient, int intValue) {
      if (canSimulate(minecraftClient) && isButton(intValue)) {
         if (HELD[intValue]) {
            release(intValue);
         }

         if (!ClickSimulator.isNative()) {
            ClickSimulator.tap(intValue);
            return true;
         } else {
            ClickSimulator.press(intValue);
            HELD[intValue] = true;
            return true;
         }
      } else {
         return false;
      }
   }

   private SimulatedClicks() {
   }

   public static boolean rightOn(MinecraftClient minecraftClient, BlockHitResult blockHitResult) {
      if (blockHitResult != null && canSimulate(minecraftClient)) {
         if (minecraftClient.crosshairTarget instanceof BlockHitResult var2 && var2.getType() == Type.BLOCK) {
            return var2.getBlockPos().equals(blockHitResult.getBlockPos()) && var2.getSide() == blockHitResult.getSide() && tap(minecraftClient, 1);
         }

         return false;
      } else {
         return false;
      }
   }

   public static void release(int intValue) {
      if (isButton(intValue) && HELD[intValue]) {
         HELD[intValue] = false;
         if (ClickSimulator.isNative()) {
            ClickSimulator.release(intValue);
         }
      }
   }

   public static SimulatedClicks get() {
      return INSTANCE;
   }
}
