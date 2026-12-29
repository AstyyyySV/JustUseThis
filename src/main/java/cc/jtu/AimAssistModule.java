package cc.jtu;

import cc.jtu.combat.Combat;
import cc.jtu.event.impl.render.Render2DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Pulls the camera gently towards your opponent. It adds to your own mouse movement, so you stay in control. */
public class AimAssistModule extends Module {
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players", "Players", "Players + Mobs", "All");
   private final DoubleSetting horizontal = new DoubleSetting("Horizontal Speed", 20.0, 720.0, 220.0, 10.0);
   private final DoubleSetting vertical = new DoubleSetting("Vertical Speed", 0.0, 360.0, 80.0, 10.0);
   private final DoubleSetting smoothness = new DoubleSetting("Smoothness", 1.0, 10.0, 5.0, 0.5);
   private final DoubleSetting range = new DoubleSetting("Range", 2.0, 8.0, 4.5, 0.1);
   private final DoubleSetting fov = new DoubleSetting("FOV", 10.0, 360.0, 90.0, 5.0);
   private final ChoiceSetting aimPoint = new ChoiceSetting("Aim Point", "Nearest", "Nearest", "Head", "Body");
   private final ChoiceSetting weapon = new ChoiceSetting("Require", "Sword", "Sword", "Weapon", "Anything");
   private final BooleanSetting clicking = new BooleanSetting("Only While Clicking", false);
   private final BooleanSetting rest = new BooleanSetting("Rest On Hitbox", true);
   private final BooleanSetting visible = new BooleanSetting("Visible Only", true);
   private final BooleanSetting sticky = new BooleanSetting("Keep Target", true);
   private LivingEntity target;
   private long last;

   public AimAssistModule() {
      super("Aim Assist", "Gentle, smooth help keeping your crosshair on the opponent.", ModuleCategory.COMBAT);
      addSettings(targets, horizontal, vertical, smoothness, range, fov, aimPoint, weapon, clicking, rest, visible, sticky);
   }

   private boolean held() {
      return switch (weapon.getSelected()) {
         case "Sword" -> Combat.holdingSword();
         case "Weapon" -> Combat.weapon(mc.player.getMainHandStack());
         default -> true;
      };
   }

   private boolean fits(LivingEntity living) {
      return Combat.valid(living, targets.getSelected(), true, false) && Combat.reach(living) <= range.getValue()
            && (fov.getValue() >= 360.0 || Combat.yawDifference(living) <= fov.getValue() / 2.0)
            && (!visible.isOn() || mc.player.canSee(living));
   }

   private void pick() {
      if (sticky.isOn() && target != null && mc.world.getEntityById(target.getId()) == target && fits(target)) return;
      target = null;
      for (var entity : mc.world.getEntities()) {
         if (entity instanceof LivingEntity living && fits(living)
               && (target == null || Combat.yawDifference(living) < Combat.yawDifference(target))) target = living;
      }
   }

   @EventHandler
   private void onFrame(Render2DEvent event) {
      long now = System.nanoTime();
      float seconds = last == 0L ? 0.016F : Math.min(0.05F, (now - last) / 1.0E9F);
      last = now;
      if (!cc.jtu.combat.Access.allowed() || !Combat.ready() || !held() || clicking.isOn() && !mc.options.attackKey.isPressed()) {
         target = null;
         return;
      }
      pick();
      if (target == null) return;
      Vec3d base = target.getLerpedPos(mc.getRenderTickCounter().getTickProgress(true));
      double height = switch (aimPoint.getSelected()) {
         case "Head" -> target.getStandingEyeHeight();
         case "Body" -> target.getHeight() * 0.55;
         // The part closest to where you already look, so the camera moves as little as possible.
         default -> MathHelper.clamp(mc.player.getEyeY() - base.y, target.getHeight() * 0.35, target.getHeight() * 0.85);
      };
      float[] to = Combat.rotationTo(base.add(0.0, height, 0.0));
      float yaw = MathHelper.wrapDegrees(to[0] - mc.player.getYaw());
      float pitch = to[1] - mc.player.getPitch();
      boolean on = mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() == target;
      // Already on them: only a light touch, so it does not stick to the middle.
      float strength = on && rest.isOn() ? 0.2F : 1.0F;
      float share = 1.0F - (float) Math.exp(-seconds * 40.0F / smoothness.floatValue());
      float stepYaw = MathHelper.clamp(yaw * share, -horizontal.floatValue() * seconds, horizontal.floatValue() * seconds);
      float stepPitch = MathHelper.clamp(pitch * share, -vertical.floatValue() * seconds, vertical.floatValue() * seconds);
      if (on && rest.isOn()) stepPitch = 0.0F;
      // The same path the mouse takes (0.15 degrees per unit).
      mc.player.changeLookDirection(stepYaw * strength / 0.15, stepPitch * strength / 0.15);
   }

   @Override
   public void onDisable() {
      target = null;
      last = 0L;
   }
}
