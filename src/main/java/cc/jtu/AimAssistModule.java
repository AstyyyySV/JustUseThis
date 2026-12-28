package cc.jtu;

import cc.jtu.combat.AimController;
import cc.jtu.combat.Combat;
import cc.jtu.event.impl.player.TickEvent;
import cc.jtu.event.impl.render.Render2DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.MaceItem;
import net.minecraft.item.TridentItem;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Helps the camera onto your opponent, in one of four aim styles. Same rule as the other combat modules. */
public class AimAssistModule extends Module {
   private final ChoiceSetting style = new ChoiceSetting("Aim Style", "Clean", AimController.STYLES);
   private final DoubleSetting speed = new DoubleSetting("Max Speed (deg/s)", 30.0, 1440.0, 360.0, 10.0);
   private final DoubleSetting smoothness = new DoubleSetting("Aim Smoothness", 1.0, 10.0, 5.0, 0.5);
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players", "Players", "Players + Mobs", "All");
   private final DoubleSetting range = new DoubleSetting("Range", 2.0, 8.0, 4.5, 0.1);
   private final DoubleSetting fov = new DoubleSetting("FOV", 10.0, 360.0, 90.0, 5.0);
   private final ChoiceSetting aimPoint = new ChoiceSetting("Aim Point", "Nearest", "Nearest", "Head", "Body", "Feet");
   private final DoubleSetting predict = new DoubleSetting("Predict (ticks)", 0.0, 8.0, 1.0, 0.5);
   private final ChoiceSetting weapon = new ChoiceSetting("Require", "Weapon", "Anything", "Weapon", "Sword");
   private final BooleanSetting clicking = new BooleanSetting("Only While Clicking", false);
   private final BooleanSetting vertical = new BooleanSetting("Vertical", true);
   private final BooleanSetting stopOnTarget = new BooleanSetting("Stop On Hitbox", true);
   private final BooleanSetting visible = new BooleanSetting("Visible Only", true);
   private final BooleanSetting sticky = new BooleanSetting("Sticky Target", true);
   private final AimController aim = new AimController();
   private LivingEntity target;

   public AimAssistModule() {
      super("Aim Assist", "Clean, Smooth, Cinematic or Flick aim.", ModuleCategory.COMBAT);
      addSettings(style, speed, smoothness, targets, range, fov, aimPoint, predict, weapon, clicking, vertical, stopOnTarget,
            visible, sticky);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Combat.ready() || !held() || clicking.isOn() && !mc.options.attackKey.isPressed()) {
         target = null;
         return;
      }
      if (sticky.isOn() && target != null && mc.world.getEntityById(target.getId()) == target && fits(target)) return;
      LivingEntity best = null;
      for (var entity : mc.world.getEntities()) {
         if (entity instanceof LivingEntity living && fits(living)
               && (best == null || Combat.yawDifference(living) < Combat.yawDifference(best))) best = living;
      }
      target = best;
   }

   private boolean held() {
      var stack = mc.player.getMainHandStack();
      boolean sword = stack.isIn(ItemTags.SWORDS);
      return switch (weapon.getSelected()) {
         case "Sword" -> sword;
         case "Weapon" -> Combat.weapon(stack) || stack.getItem() instanceof MaceItem || stack.getItem() instanceof TridentItem;
         default -> true;
      };
   }

   private boolean fits(LivingEntity living) {
      return Combat.valid(living, targets.getSelected(), true, false) && Combat.reach(living) <= range.getValue()
            && (fov.getValue() >= 360.0 || Combat.yawDifference(living) <= fov.getValue() / 2.0)
            && (!visible.isOn() || mc.player.canSee(living));
   }

   private Vec3d point(LivingEntity living, float tickDelta) {
      Vec3d base = living.getLerpedPos(tickDelta).add((living.getX() - living.lastX) * predict.getValue(), 0.0,
            (living.getZ() - living.lastZ) * predict.getValue());
      double height = switch (aimPoint.getSelected()) {
         case "Head" -> living.getStandingEyeHeight();
         case "Body" -> living.getHeight() * 0.55;
         case "Feet" -> 0.25;
         // The part of the body closest to where you already look, so the camera moves as little as possible.
         default -> MathHelper.clamp(mc.player.getEyeY() - base.y, living.getHeight() * 0.3, living.getHeight() * 0.85);
      };
      return base.add(0.0, height, 0.0);
   }

   @EventHandler
   private void onFrame(Render2DEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      if (mc.player == null || mc.currentScreen != null || target == null || !target.isAlive()) {
         aim.reset();
         return;
      }
      Vec3d point = point(target, mc.getRenderTickCounter().getTickProgress(true));
      if (stopOnTarget.isOn() && mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() == target
            && AimController.angleTo(point) < 6.0F) {
         aim.reset();
         return;
      }
      aim.aim(point, style.getSelected(), speed.floatValue(), smoothness.floatValue(), vertical.isOn());
   }

   @Override
   public void onDisable() {
      target = null;
      aim.reset();
   }
}
