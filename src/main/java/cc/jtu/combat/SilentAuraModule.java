package cc.jtu.combat;

import cc.jtu.BooleanSetting;
import cc.jtu.ChoiceSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * Aims and hits without moving the camera. Based on Eclipse's SilentAura (Mathelord, CC0). Gated by Access like every
 * combat module.
 */
public final class SilentAuraModule extends Module {
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players", "Players", "Players + Mobs", "All");
   private final ChoiceSetting weapon = new ChoiceSetting("Only On Weapon", "Sword", "Sword", "Weapon", "Off");
   private final BooleanSetting lastHitOnly = new BooleanSetting("Only Target Last Hit", false);
   private final ChoiceSetting priority = new ChoiceSetting("Priority", "Smart", TargetPicker.PRIORITIES);
   private final ChoiceSetting aimAt = new ChoiceSetting("Aim At", "Nearest", "Nearest", "Head", "Chest");
   private final DoubleSetting aimRange = new DoubleSetting("Aim Range", 3.0, 6.0, 4.0, 0.1);
   private final DoubleSetting range = new DoubleSetting("Attack Range", 2.0, 3.0, 3.0, 0.05);
   private final DoubleSetting fov = new DoubleSetting("FOV", 10.0, 360.0, 120.0, 5.0);
   private final DoubleSetting speed = new DoubleSetting("Turn Speed (deg/tick)", 5.0, 90.0, 35.0, 1.0);
   private final ChoiceSetting crits = new ChoiceSetting("Criticals", "Prefer", "Prefer", "Only", "Off");
   private final DoubleSetting charge = new DoubleSetting("Min Charge (%)", 80.0, 100.0, 95.0, 1.0);
   private final DoubleSetting reaction = new DoubleSetting("Reaction (ticks)", 0.0, 6.0, 1.0, 1.0);
   private final BooleanSetting requireClick = new BooleanSetting("Only While Clicking", false);
   private final BooleanSetting moveFix = new BooleanSetting("Move Fix", true);
   private final BooleanSetting skipShields = new BooleanSetting("Skip Raised Shields", true);
   private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", true);
   private final BooleanSetting ignoreInvisible = new BooleanSetting("Ignore Invisible", false);

   private final TargetPicker picker = new TargetPicker();
   private LivingEntity seen;
   private long since;

   public SilentAuraModule() {
      super("Silent Aura", "Aims and hits for you without moving your camera.", ModuleCategory.COMBAT);
      addSettings(targets, weapon, lastHitOnly, priority, aimAt, aimRange, range, fov, speed, crits, charge, reaction,
            requireClick, moveFix, skipShields, ignoreFriends, ignoreInvisible);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Combat.ready() || !held() || mc.player.isUsingItem() || requireClick.isOn() && !mc.options.attackKey.isPressed()) {
         stop();
         return;
      }
      LivingEntity target = target();
      if (target == null) {
         stop();
         return;
      }
      long now = CombatTracker.tick();
      if (seen != target) {
         seen = target;
         since = now;
      }
      // Checked before turning: this is the rotation the server already has from the last tick.
      boolean onTarget = SilentRotation.active() && lookingAt(target);

      float[] to = Combat.rotationTo(aimPoint(target));
      SilentRotation.turn(to[0], to[1], (float) speed.getValue());
      SilentRotation.moveFix(moveFix.isOn());

      if (!onTarget || now - since < reaction.intValue()) return;
      if (skipShields.isOn() && target.isBlocking() && Combat.shieldFacesUs(target)) return;
      if (mc.player.getAttackCooldownProgress(0.5F) < charge.getValue() / 100.0 || !timing()) return;
      Combat.swordAttack(target);
   }

   private boolean held() {
      return switch (weapon.getSelected()) {
         case "Sword" -> Combat.holdingSword();
         case "Weapon" -> Combat.weapon(mc.player.getMainHandStack());
         default -> true;
      };
   }

   /** With Only Target Last Hit, the opponent is whoever you (or the aura) hit last; it expires after 10 s. */
   private LivingEntity target() {
      if (lastHitOnly.isOn()) {
         LivingEntity last = CombatTracker.opponent();
         return last != null && picker.fits(last, targets.getSelected(), aimRange.getValue()) && inView(last) ? last : null;
      }
      LivingEntity picked = picker.pick(targets.getSelected(), aimRange.getValue(), priority.getSelected(), 4);
      return picked != null && inView(picked) ? picked : null;
   }

   private boolean inView(LivingEntity target) {
      if (ignoreInvisible.isOn() && target.isInvisible()) return false;
      if (!ignoreFriends.isOn()) {
         return fov.getValue() >= 360.0 || Combat.yawDifference(target) <= fov.getValue() / 2.0;
      }
      return Combat.valid(target, targets.getSelected(), true, false)
            && (fov.getValue() >= 360.0 || Combat.yawDifference(target) <= fov.getValue() / 2.0);
   }

   private Vec3d aimPoint(LivingEntity target) {
      Box box = target.getBoundingBox();
      Vec3d eyes = mc.player.getEyePos();
      return switch (aimAt.getSelected()) {
         case "Head" -> target.getEyePos();
         case "Chest" -> new Vec3d(target.getX(), box.minY + target.getHeight() * 0.65, target.getZ());
         default -> new Vec3d(MathHelper.clamp(eyes.x, box.minX + 0.1, box.maxX - 0.1),
               MathHelper.clamp(eyes.y, box.minY + 0.2, box.maxY - 0.2),
               MathHelper.clamp(eyes.z, box.minZ + 0.1, box.maxZ - 0.1));
      };
   }

   /** The held rotation points at the hitbox, inside attack range and with no block in the way. */
   private boolean lookingAt(LivingEntity target) {
      Vec3d eyes = mc.player.getEyePos();
      Vec3d end = eyes.add(Vec3d.fromPolar(SilentRotation.pitch(), SilentRotation.yaw()).multiply(range.getValue()));
      Box box = target.getBoundingBox().expand(target.getTargetingMargin());
      Vec3d hit = box.contains(eyes) ? eyes : box.raycast(eyes, end).orElse(null);
      return hit != null && mc.world.raycast(new RaycastContext(eyes, hit, RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE, mc.player)).getType() == HitResult.Type.MISS;
   }

   /** False while a critical hit is a few ticks away and worth waiting for. */
   private boolean timing() {
      if (crits.equals("Off")) return true;
      if (Combat.critFall()) {
         if (!mc.player.isSprinting()) return true;
         Move.noSprint(3);
         return false;
      }
      if (crits.equals("Only")) return false;
      return mc.player.isOnGround() || !Combat.canCrit() || mc.player.getVelocity().y <= 0.0 || mc.player.hurtTime > 0;
   }

   private void stop() {
      seen = null;
      SilentRotation.moveFix(false);
   }

   @Override
   public void onDisable() {
      stop();
      picker.reset();
      SilentRotation.clear();
   }
}
