package cc.mochi;

import org.lwjgl.glfw.GLFW;

import cc.mochi.event.impl.network.DisconnectEvent;
import cc.mochi.event.impl.player.TickEvent;
import cc.mochi.event.impl.world.WorldChangeEvent;
import cc.mochi.mixin.KeyBindingAccessor;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.entity.EquipmentSlot;

public final class SpeedModule extends Module {
   private boolean booleanState;

   private boolean booleanState2;
   private ElytraSpeedState elytraSpeedState = ElytraSpeedState.GROUND;

   private void updateStateForKeyBinding(KeyBinding keyBinding) {
      Key boundKey = ((KeyBindingAccessor)keyBinding).getBoundKey();
      if (boundKey != null && mc.getWindow() != null) {
         int code = boundKey.getCode();
         long handle = mc.getWindow().getHandle();
         byte byteValue;
         switch (InputTypeSwitchMap.intArray2[boundKey.getCategory().ordinal()]) {
            case 1:
               if (code >= 0) {
                  if (GLFW.glfwGetKey(handle, code) == 1) {
                     byteValue = 1;
                     break;
                  }
               } else {
               }

               byteValue = 0;
               break;
            case 2:

               if (code >= 0) {
                  if (GLFW.glfwGetMouseButton(handle, code) == 1) {
                     byteValue = 1;
                     break;
                  }
               }

               byteValue = 0;
               break;
            default:
               byteValue = 0;
         }

         byte byteValue2 = byteValue;
         keyBinding.setPressed((byteValue2 != 0));
      } else {
         keyBinding.setPressed(false);
      }
   }

   public static void setElytraSpeedState(SpeedModule speedModule, ElytraSpeedState elytraSpeedState2) {
      speedModule.elytraSpeedState = elytraSpeedState2;
   }

   private void updateState() {
      if (!mc.options.jumpKey.isPressed()) {
         ThreadLocalRandom.current().nextInt(13);
         MinecraftClientAccess14.getJumpKey(MinecraftClientAccess14.getOptions(mc)).setPressed(true);
         this.booleanState = true;
      } else {
         ThreadLocalRandom.current().nextInt(10);
      }
   }

   public static ElytraSpeedState getElytraSpeedState(SpeedModule speedModule) {
      return speedModule.elytraSpeedState;
   }

   private void updateState2() {
      if ((MinecraftClientAccess14.getOptions(mc) != null)) {
         if (getBooleanState2(this)) {
            this.updateStateForKeyBinding(MinecraftClientAccess14.getSprintKey(mc.options));
         } else {
            ThreadLocalRandom.current().nextInt(10);
         }

         this.updateState3();
         this.booleanState2 = false;
         this.elytraSpeedState = ElytraSpeedState.GROUND;
      }
   }

   @EventHandler
   private void onTick(TickEvent tickEvent) {
      if (!this.isWorldUnavailable() && MinecraftClientAccess14.getCurrentScreen(mc) == null && !mc.player.hasVehicle() && !MinecraftClientAccess14.getPlayer(mc).isSneaking() && !MinecraftClientAccess14.getPlayer(mc).isTouchingWater()) {
         if (!MinecraftClientAccess14.getPlayer(mc).isInLava()) {
            if (!mc.player.isClimbing() && !MinecraftClientAccess14.getFlying(mc.player.getAbilities()) && !mc.player.horizontalCollision && mc.options.forwardKey.isPressed()) {
               label97:
               if (!MinecraftClientAccess14.getOptions(mc).backKey.isPressed() && mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(MinecraftClientAccess14.getELYTRA())) {
                  if (MinecraftClientAccess14.getPlayer(mc).getHungerManager().getFoodLevel() <= 6) {
                     if (!mc.player.getAbilities().allowFlying) {
                        break label97;
                     }
                  }

                  if (!MinecraftClientAccess14.getOptions(mc).sprintKey.isPressed()) {
                     KeyBinding sprintKey = MinecraftClientAccess14.getSprintKey(mc.options);

                     sprintKey.setPressed(true);
                     this.booleanState2 = true;
                  }

                  if (MinecraftClientAccess14.getPlayer(mc).isOnGround()) {
                     this.updateState();
                     setElytraSpeedState(this, ElytraSpeedState.RELEASE);
                  } else {
                     if (this.elytraSpeedState == ElytraSpeedState.RELEASE) {
                        this.updateState3();
                        this.elytraSpeedState = ElytraSpeedState.DEPLOY;
                     } else {
                        if (getElytraSpeedState(this) == ElytraSpeedState.DEPLOY) {
                           ThreadLocalRandom.current().nextInt(12);
                           this.updateState();
                           setElytraSpeedState(this, ElytraSpeedState.GLIDING);
                        } else if (this.elytraSpeedState == ElytraSpeedState.GLIDING) {
                           this.updateState3();
                        }
                     }
                  }

                  return;
               }
            }
         }
      }

      this.updateState2();
   }

   public static boolean getBooleanState2(SpeedModule speedModule) {
      return speedModule.booleanState2;
   }

   @EventHandler
   private void onWorldChange(WorldChangeEvent worldChangeEvent) {
      this.updateState2();
   }

   public static void setBooleanState(SpeedModule speedModule, boolean booleanState3) {
      speedModule.booleanState = booleanState3;
   }

   private void updateState3() {
      if (this.booleanState) {
         this.updateStateForKeyBinding(MinecraftClientAccess14.getOptions(mc).jumpKey);
      }

      setBooleanState(this, false);
   }

   public SpeedModule() {
      super("Speed", "Builds momentum with elytra sprint-jumps", ModuleCategory.MOVEMENT);
   }

   @EventHandler
   private void onDisconnect(DisconnectEvent disconnectEvent) {
      this.updateState2();
   }

   @Override
   public void onDisable() {
      this.updateState2();
   }
}
