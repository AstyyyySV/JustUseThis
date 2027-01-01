package com.mathelord.eclipse.aim;

import com.mathelord.eclipse.mixin.InputAccessor;
import net.minecraft.util.PlayerInput;
import com.mathelord.eclipse.modules.TheDestroyer;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.util.math.Vec2f;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.ClientPlayerEntity;

public final class DecoupledMovementSteering {
   private static final double MIN_INPUT_LENGTH_SQUARED = 1.0E-7;
   private static final float DEGREES_TO_RADIANS = (float) (Math.PI / 180.0);
   private static final float DIGITAL_DIRECTION_THRESHOLD = 0.38268343F;

   private DecoupledMovementSteering() {
   }

   public static void applyToStoredInput(Input input) {
      if (input != null) {
         DecoupledMovementSteering.KeyState rawInput = DecoupledMovementSteering.KeyState.from(input);
         DecoupledMovementSteering.KeyState steeredInput = steerKeys(input, rawInput);
         if (!steeredInput.equals(rawInput)) {
            steeredInput.writeTo(input);
            Vec2f movement = steeredInput.toMovement();
            ((InputAccessor)input).eclipse$setMovementVector(movement);
         }
      }
   }

   public static Vec2f steer(Input input, Vec2f movementInput) {
      MinecraftClient mc = MinecraftClient.getInstance();
      ClientPlayerEntity player = mc.player;
      if (player != null && input != null && movementInput != null && player.input == input) {
         DecoupledAimState state = DecoupledAimState.get();
         if (state.isActive() && DecoupledAimState.isTestSteeringEnabled()) {
            TheDestroyer destroyer = (TheDestroyer)Modules.get().get(TheDestroyer.class);
            if (destroyer != null && destroyer.isActive()) {
               return movementInput;
            } else if (movementInput.x * movementInput.x + movementInput.y * movementInput.y <= 1.0E-7) {
               return movementInput;
            } else {
               float movementYaw = movementYaw(player);
               float rotationDifference = MathHelper.wrapDegrees(state.getVisualYaw() - movementYaw);
               return Math.abs(rotationDifference) <= 0.001F ? movementInput : rotate(movementInput, rotationDifference);
            }
         } else {
            return movementInput;
         }
      } else {
         return movementInput;
      }
   }

   public static DecoupledMovementSteering.KeyState steerKeys(Input input, DecoupledMovementSteering.KeyState rawInput) {
      if (rawInput == null) {
         return null;
      } else {
         TheDestroyer destroyer = (TheDestroyer)Modules.get().get(TheDestroyer.class);
         if (destroyer != null && destroyer.isActive()) {
            return rawInput;
         } else {
            Vec2f steeredMovementInput = steer(input, rawInput.toMovement());
            return DecoupledMovementSteering.KeyState.fromMovement(steeredMovementInput, rawInput);
         }
      }
   }

   private static float movementYaw(ClientPlayerEntity player) {
      SilentAimSystem system = SilentAimSystem.get();
      return system.hasActiveSilentAim() ? system.getLastSilentYaw() : player.getYaw();
   }

   private static Vec2f rotate(Vec2f input, float degrees) {
      float radians = degrees * (float) (Math.PI / 180.0);
      float sin = MathHelper.sin(radians);
      float cos = MathHelper.cos(radians);
      float x = input.x * cos - input.y * sin;
      float y = input.y * cos + input.x * sin;
      return new Vec2f(x, y);
   }

   public record KeyState(boolean forward, boolean backward, boolean left, boolean right, boolean jump, boolean sneak, boolean sprint) {
      public static DecoupledMovementSteering.KeyState from(Input input) {
         PlayerInput keys = input.playerInput;
         return new DecoupledMovementSteering.KeyState(
            keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), keys.sneak(), keys.sprint()
         );
      }

      public static DecoupledMovementSteering.KeyState fromMovement(Vec2f movement, DecoupledMovementSteering.KeyState original) {
         boolean left = movement.x > 0.38268343F;
         boolean right = movement.x < -0.38268343F;
         boolean forward = movement.y > 0.38268343F;
         boolean backward = movement.y < -0.38268343F;
         return new DecoupledMovementSteering.KeyState(forward, backward, left, right, original.jump(), original.sneak(), original.sprint());
      }

      public Vec2f toMovement() {
         return new Vec2f(movementMultiplier(this.left, this.right), movementMultiplier(this.forward, this.backward));
      }

      public void writeTo(Input input) {
         input.playerInput = new PlayerInput(this.forward, this.backward, this.left, this.right, this.jump, this.sneak, this.sprint);
      }

      private static float movementMultiplier(boolean positive, boolean negative) {
         if (positive == negative) {
            return 0.0F;
         } else {
            return positive ? 1.0F : -1.0F;
         }
      }
   }
}
