package cc.jtu.combat;

import cc.jtu.BooleanSetting;
import cc.jtu.ChoiceSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.TickEvent;
import cc.jtu.event.impl.render.Render2DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/** Moves around your opponent. Silent Strafe only changes the movement keys, never the camera. */
public final class TargetStrafeModule extends Module {
   private final ChoiceSetting mode = new ChoiceSetting("Mode", "Adaptive", StrafeEngine.MODES);
   private final ChoiceSetting activation = new ChoiceSetting("Activate", "When Attacking", "When Attacking", "Holding Forward", "Always");
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players", "Players", "Players + Mobs");
   private final DoubleSetting range = new DoubleSetting("Engage Range", 3.0, 10.0, 5.0, 0.5);
   private final DoubleSetting min = new DoubleSetting("Min Distance", 1.0, 4.0, 2.3, 0.1);
   private final DoubleSetting max = new DoubleSetting("Max Distance", 1.5, 5.0, 3.0, 0.1);
   private final DoubleSetting strength = new DoubleSetting("Strafe Strength", 0.2, 2.0, 1.0, 0.1);
   private final DoubleSetting smooth = new DoubleSetting("Smooth Factor", 0.0, 10.0, 3.0, 0.5);
   private final DoubleSetting predict = new DoubleSetting("Predict Ticks", 0.0, 10.0, 3.0, 1.0);
   private final BooleanSetting silent = new BooleanSetting("Silent Strafe", true);
   private final BooleanSetting sprint = new BooleanSetting("Keep Sprint", true);
   private final BooleanSetting jump = new BooleanSetting("Auto Jump", false);
   private final BooleanSetting sneak = new BooleanSetting("Sneak Juke", false);
   private final BooleanSetting weaponOnly = new BooleanSetting("Weapon Only", true);
   private final BooleanSetting noLiquid = new BooleanSetting("Disable In Liquid", true);
   private final BooleanSetting noBlocking = new BooleanSetting("Disable When Blocking", true);
   private final BooleanSetting whenHit = new BooleanSetting("Switch When Hit", true);
   private final BooleanSetting wall = new BooleanSetting("Flip On Wall", true);
   private final BooleanSetting edge = new BooleanSetting("Edge Safety", true);

   private final StrafeEngine engine = new StrafeEngine();
   private final StrafeEngine.Config config = new StrafeEngine.Config();
   private final TargetPicker picker = new TargetPicker();
   private final AimController aim = new AimController();
   private LivingEntity target;
   private long attackHeld = -100;

   public TargetStrafeModule() {
      super("Strafe", "Smart strafing around your opponent.", ModuleCategory.COMBAT);
      addSettings(mode, activation, targets, range, min, max, strength, smooth, predict, silent, sprint, jump, sneak,
            weaponOnly, noLiquid, noBlocking, whenHit, wall, edge);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Access.allowed()) return;
      if (!active()) {
         target = null;
         engine.reset();
         return;
      }
      // The one you are hitting comes first, so it stays in step with your aim.
      LivingEntity fighting = CombatTracker.opponent();
      target = fighting != null && picker.fits(fighting, targets.getSelected(), range.getValue()) ? fighting
            : picker.pick(targets.getSelected(), range.getValue(), "Closest", 10);
      if (target == null) return;
      config.mode = mode.getSelected();
      config.strength = strength.getValue();
      config.min = Math.min(min.getValue(), max.getValue());
      config.max = max.getValue();
      config.smooth = smooth.getValue();
      config.predict = (int) predict.getValue();
      config.sprint = sprint.isOn();
      config.autoJump = jump.isOn();
      config.sneakJuke = sneak.isOn();
      config.switchWhenHit = whenHit.isOn();
      config.flipOnWall = wall.isOn();
      config.edgeSafety = edge.isOn();
      engine.tick(target, config);
   }

   private boolean active() {
      if (!Combat.ready() || weaponOnly.isOn() && !Combat.weapon(mc.player.getMainHandStack())) return false;
      if (noLiquid.isOn() && (mc.player.isTouchingWater() || mc.player.isInLava())) return false;
      if (noBlocking.isOn() && mc.player.isBlocking()) return false;
      if (mc.options.attackKey.isPressed()) attackHeld = CombatTracker.tick();
      return switch (activation.getSelected()) {
         case "Always" -> true;
         case "Holding Forward" -> Keys.held(mc.options.forwardKey);
         default -> CombatTracker.tick() - attackHeld < 20 || CombatTracker.sinceHit() < 40 || CombatTracker.sinceHurt() < 40;
      };
   }

   @EventHandler
   private void onFrame(Render2DEvent event) {
      if (!Access.allowed() || silent.isOn() || target == null || !target.isAlive() || mc.currentScreen != null) {
         aim.reset();
         return;
      }
      Vec3d point = target.getLerpedPos(mc.getRenderTickCounter().getTickProgress(true)).add(0.0, target.getHeight() * 0.65, 0.0);
      aim.aim(point, "Smooth", 420.0F, 3.0F, false);
   }

   @Override
   public void onDisable() {
      engine.reset();
      target = null;
      Move.clear();
   }
}
