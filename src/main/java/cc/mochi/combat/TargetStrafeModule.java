package cc.mochi.combat;

import cc.mochi.BooleanSetting;
import cc.mochi.ChoiceSetting;
import cc.mochi.DoubleRangeSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.Module;
import cc.mochi.ModuleCategory;
import cc.mochi.event.impl.player.TickEvent;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;

/** Presses A and D for you around your opponent, with the same movement your own keys give. */
public final class TargetStrafeModule extends Module {
   private final BooleanSetting weaponOnly = new BooleanSetting("Weapon Only", true);
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players", "Players", "Players + Mobs");
   private final DoubleSetting range = new DoubleSetting("Range", 2.0, 8.0, 3.8, 0.1);
   private final DoubleSetting fov = new DoubleSetting("Target In FOV", 30.0, 360.0, 120.0, 5.0);
   private final ChoiceSetting direction = new ChoiceSetting("Direction", "Alternate", "Alternate", "Random");
   private final DoubleRangeSetting hold = new DoubleRangeSetting("Hold Side (ticks)", 3.0, 60.0, 10.0, 22.0, 1.0);
   private final DoubleRangeSetting pause = new DoubleRangeSetting("Pause Between (ticks)", 0.0, 10.0, 1.0, 3.0, 1.0);
   private final BooleanSetting requireForward = new BooleanSetting("Require Forward", true);
   private final BooleanSetting requireAttack = new BooleanSetting("Require Attack Key", false);
   private final BooleanSetting flipOnWall = new BooleanSetting("Flip On Wall", true);
   private final BooleanSetting edgeSafety = new BooleanSetting("Edge Safety", true);
   private final BooleanSetting pauseUsing = new BooleanSetting("Pause While Using Item", true);

   private boolean left;
   private boolean active;
   private int holdTicks;
   private int pauseTicks;

   public TargetStrafeModule() {
      super("Target Strafe", "Strafes around your opponent.", ModuleCategory.COMBAT);
      addSettings(weaponOnly, targets, range, fov, direction, hold, pause, requireForward, requireAttack, flipOnWall,
            edgeSafety, pauseUsing);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      // Your own A or D always wins.
      if (!Combat.ready() || Keys.held(mc.options.leftKey) || Keys.held(mc.options.rightKey)
            || requireForward.isOn() && !mc.options.forwardKey.isPressed()
            || requireAttack.isOn() && !mc.options.attackKey.isPressed()
            || weaponOnly.isOn() && !Combat.weapon(mc.player.getMainHandStack())
            || pauseUsing.isOn() && mc.player.isUsingItem()
            || mc.player.isGliding() || !hasTarget()) {
         release();
         return;
      }
      if (!active) {
         active = true;
         left = ThreadLocalRandom.current().nextBoolean();
         holdTicks = roll(hold);
         pauseTicks = 0;
      }
      if (pauseTicks > 0) {
         pauseTicks--;
         press(false, false);
         return;
      }
      if (flipOnWall.isOn() && mc.player.horizontalCollision || edgeSafety.isOn() && edge(left)) {
         change(!left);
      } else if (--holdTicks <= 0) {
         change(direction.equals("Alternate") ? !left : ThreadLocalRandom.current().nextBoolean());
      }
      if (pauseTicks > 0 || edgeSafety.isOn() && edge(left)) press(false, false);
      else press(left, !left);
   }

   private void change(boolean toLeft) {
      if (toLeft != left) pauseTicks = roll(pause);
      left = toLeft;
      holdTicks = roll(hold);
   }

   private static int roll(DoubleRangeSetting setting) {
      int low = (int) DoubleRangeSetting.getLowerValue(setting);
      int high = (int) DoubleRangeSetting.getUpperValue(setting);
      return ThreadLocalRandom.current().nextInt(low, Math.max(low, high) + 1);
   }

   /** True when a step to that side would be a drop of three blocks or more. */
   private boolean edge(boolean toLeft) {
      if (!mc.player.isOnGround()) return false;
      double yaw = Math.toRadians(mc.player.getYaw());
      double side = toLeft ? 0.9 : -0.9;
      BlockPos pos = BlockPos.ofFloored(mc.player.getX() + Math.cos(yaw) * side, mc.player.getY() - 0.5,
            mc.player.getZ() + Math.sin(yaw) * side);
      return mc.world.isAir(pos) && mc.world.isAir(pos.down()) && mc.world.isAir(pos.down(2));
   }

   private boolean hasTarget() {
      for (var entity : mc.world.getEntities()) {
         if (entity instanceof LivingEntity living && Combat.valid(living, targets.getSelected(), true, false)
               && mc.player.distanceTo(living) <= range.getValue()
               && (fov.getValue() >= 360.0 || Combat.yawDifference(living) <= fov.getValue() / 2.0)) return true;
      }
      return false;
   }

   private void press(boolean leftDown, boolean rightDown) {
      mc.options.leftKey.setPressed(leftDown);
      mc.options.rightKey.setPressed(rightDown);
   }

   private void release() {
      if (!active) return;
      active = false;
      Keys.release(mc.options.leftKey);
      Keys.release(mc.options.rightKey);
   }

   @Override
   public void onDisable() {
      release();
   }
}
