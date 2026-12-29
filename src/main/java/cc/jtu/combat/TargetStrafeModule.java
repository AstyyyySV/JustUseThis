package cc.jtu.combat;

import cc.jtu.BooleanSetting;
import cc.jtu.ChoiceSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.TickEvent;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

/**
 * Presses A/D (and W/S to keep the distance) while you face your opponent. Only keys: the camera is never touched and
 * no movement happens that the keyboard could not do.
 */
public final class TargetStrafeModule extends Module {
   private final ChoiceSetting mode = new ChoiceSetting("Mode", "Smart", "Smart", "Circle", "Zigzag");
   private final ChoiceSetting activation = new ChoiceSetting("Activate", "In Combat", "In Combat", "Holding Forward", "Always");
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players", "Players", "Players + Mobs");
   private final DoubleSetting range = new DoubleSetting("Engage Range", 3.0, 8.0, 4.5, 0.5);
   private final DoubleSetting distance = new DoubleSetting("Distance", 1.5, 4.0, 2.8, 0.1);
   private final DoubleSetting hold = new DoubleSetting("Change Side (ticks)", 6.0, 60.0, 20.0, 1.0);
   private final BooleanSetting spacing = new BooleanSetting("Keep Distance", true);
   private final BooleanSetting whenHit = new BooleanSetting("Switch When Hit", true);
   private final BooleanSetting edge = new BooleanSetting("Edge Safety", true);
   private final BooleanSetting weaponOnly = new BooleanSetting("Weapon Only", true);

   private final TargetPicker picker = new TargetPicker();
   private int side = 1, held, forward;
   private long lastHurtSwitch;
   private int attacking;

   public TargetStrafeModule() {
      super("Strafe", "Strafes around your opponent with your movement keys.", ModuleCategory.COMBAT);
      addSettings(mode, activation, targets, range, distance, hold, spacing, whenHit, edge, weaponOnly);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (attacking > 0) attacking--;
      if (!Access.allowed() || !Combat.ready() || !active()) {
         reset();
         return;
      }
      LivingEntity fighting = CombatTracker.opponent();
      LivingEntity target = fighting != null && picker.fits(fighting, targets.getSelected(), range.getValue()) ? fighting
            : picker.pick(targets.getSelected(), range.getValue(), "Closest", 10);
      // Keys are relative to the view, so strafing only makes sense while you are facing them.
      if (target == null || Combat.yawDifference(target) > 60.0F || mc.player.isTouchingWater() || mc.player.isClimbing()) {
         reset();
         return;
      }
      held++;
      int limit = hold.intValue();
      boolean change = switch (mode.getSelected()) {
         case "Zigzag" -> held >= Math.max(5, limit / 2);
         case "Smart" -> held >= limit + ThreadLocalRandom.current().nextInt(limit)
               || held > 8 && CombatTracker.sinceHit() == 1;
         default -> false;
      };
      if (whenHit.isOn() && mc.player.hurtTime > 0 && held > 6 && CombatTracker.tick() - lastHurtSwitch > 10) {
         lastHurtSwitch = CombatTracker.tick();
         change = true;
      }
      if (mc.player.horizontalCollision && held > 4) change = true;
      if (change) flip();

      double dx = target.getX() - mc.player.getX(), dz = target.getZ() - mc.player.getZ();
      double flat = Math.hypot(dx, dz);
      if (spacing.isOn()) {
         double wanted = distance.getValue();
         // Start a key when clearly off, release it once back near the wanted distance.
         if (flat > wanted + 0.35) forward = 1;
         else if (flat < wanted - 0.45) forward = -1;
         else if (forward > 0 && flat <= wanted || forward < 0 && flat >= wanted - 0.1) forward = 0;
      } else {
         forward = 0;
      }
      if (edge.isOn() && mc.player.isOnGround() && dropAt(side)) {
         flip();
         if (dropAt(side)) return;
      }
      Move.strafe(forward, side, forward >= 0);
   }

   private boolean active() {
      if (weaponOnly.isOn() && !Combat.weapon(mc.player.getMainHandStack()) || mc.player.isBlocking()) return false;
      if (mc.options.attackKey.isPressed()) attacking = 30;
      return switch (activation.getSelected()) {
         case "Always" -> true;
         case "Holding Forward" -> Keys.held(mc.options.forwardKey);
         default -> attacking > 0 || CombatTracker.sinceHit() < 40 || CombatTracker.sinceHurt() < 40;
      };
   }

   /** Whether a step to that side (1 is left) would walk off a ledge. */
   private boolean dropAt(int toSide) {
      double yaw = Math.toRadians(mc.player.getYaw());
      double x = Math.cos(yaw) * toSide, z = Math.sin(yaw) * toSide;
      BlockPos pos = BlockPos.ofFloored(mc.player.getX() + x * 0.9, MathHelper.floor(mc.player.getY()) - 0.5, mc.player.getZ() + z * 0.9);
      return mc.world.isAir(pos) && mc.world.isAir(pos.down()) && mc.world.isAir(pos.down(2));
   }

   private void flip() {
      side = -side;
      held = 0;
   }

   private void reset() {
      held = forward = 0;
   }

   @Override
   public void onDisable() {
      reset();
      Move.clear();
   }
}
