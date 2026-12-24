package cc.mochi;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public final class PlayerStateUtils implements MinecraftAccess {
   private static int airborneTicks;

   static final boolean assertionsDisabled;
   private static int groundedTicks;

   public static boolean isPlayerUnavailable() {
      if (mc.player != null) {
         if (MinecraftClientAccess.getWorld(mc) != null) {
            if (!mc.player.isDead()) {
               if (!(MinecraftClientAccess.getPlayer(mc).getHealth() <= 0.0F)) {
                  if (!mc.player.isSpectator()) {
                     ThreadLocalRandom.current().nextInt(6);
                     if (!(mc.currentScreen instanceof DeathScreen)) {
                        return false;
                     }
                  } else {
                     ThreadLocalRandom.current().nextInt(5);
                  }
               }
            }
         }
      }

      return true;
   }

   private PlayerStateUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static void setGroundedTicks(int groundedTicks2) {
      groundedTicks = groundedTicks2;
   }

   public static int getAirborneTicks() {
      return airborneTicks;
   }

   public static boolean getAssertionsDisabled() {
      return assertionsDisabled;
   }

   static {
      byte byteValue;
      if (!PlayerStateUtils.class.desiredAssertionStatus()) {
         byteValue = 1;
      } else {
         byteValue = 0;
      }

      assertionsDisabled = (byteValue != 0);

      airborneTicks = 0;

      groundedTicks = 0;
   }

   public static int updateGroundTicks() {
      if (!getAssertionsDisabled()) {
         if (MinecraftClientAccess.getPlayer(mc) == null) {
            throw new AssertionError();
         }
      }

      if (mc.player.isOnGround()) {
         groundedTicks++;
         airborneTicks = 0;
      } else {
         setGroundedTicks(0);
         setAirborneTicks(getAirborneTicks() + 1);
      }

      return getAirborneTicks();
   }

   public static boolean isLookingAtBlock(BlockPos blockPos, double doubleValue) {
      if (MinecraftClientAccess.getPlayer(mc) != null) {
         if (MinecraftClientAccess.getWorld(mc) != null) {
            Vec3d cameraPosVec = mc.player.getCameraPosVec(1.0F);

            Vec3d rotationVec = mc.player.getRotationVec((1.0F));
            Vec3d vec3d = cameraPosVec.add(rotationVec.multiply(doubleValue));
            BlockHitResult blockHitResult = mc.world.raycast(new RaycastContext(cameraPosVec, vec3d, ShapeType.OUTLINE, FluidHandling.NONE, MinecraftClientAccess.getPlayer(mc)));
            if (blockHitResult != null) {
               if (blockHitResult.getBlockPos().equals(blockPos)) {
                  return true;
               }
            } else {
               ThreadLocalRandom.current().nextInt(14);
            }

            return false;
         }
      }

      return false;
   }

   public static boolean canInteract() {
      if (!isPlayerUnavailable()) {
         if (MinecraftClientAccess.getCurrentScreen(mc) == null) {
            return true;
         }
      }

      return false;
   }

   public static void setAirborneTicks(int airborneTicks2) {
      airborneTicks = airborneTicks2;
   }

}
