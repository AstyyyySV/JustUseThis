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

/** Presses A, D and W for you around one opponent, with the same movement your own keys give. */
public final class TargetStrafeModule extends Module {
   private final BooleanSetting weaponOnly = new BooleanSetting("Weapon Only", true);
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players", "Players", "Players + Mobs");
   private final DoubleSetting range = new DoubleSetting("Range", 2.0, 8.0, 4.0, 0.1);
   private final DoubleSetting fov = new DoubleSetting("Target In FOV", 30.0, 360.0, 140.0, 5.0);
   private final ChoiceSetting direction = new ChoiceSetting("Direction", "Smart", "Smart", "Alternate", "Random");
   private final DoubleRangeSetting hold = new DoubleRangeSetting("Hold Side (ticks)", 3.0, 60.0, 8.0, 20.0, 1.0);
   private final DoubleRangeSetting pause = new DoubleRangeSetting("Pause Between (ticks)", 0.0, 10.0, 0.0, 2.0, 1.0);
   private final DoubleSetting keepDistance = new DoubleSetting("Keep Distance", 0.0, 3.5, 2.2, 0.1);
   private final BooleanSetting switchOnDamage = new BooleanSetting("Switch When Hit", true);
   private final BooleanSetting requireForward = new BooleanSetting("Require Forward", true);
   private final BooleanSetting requireAttack = new BooleanSetting("Require Attack Key", false);
   private final BooleanSetting flipOnWall = new BooleanSetting("Flip On Wall", true);
   private final BooleanSetting edgeSafety = new BooleanSetting("Edge Safety", true);
   private final BooleanSetting pauseUsing = new BooleanSetting("Pause While Using Item", true);

   private LivingEntity target;
   private boolean left;
   private boolean active;
   private boolean heldBack;
   private int holdTicks;
   private int pauseTicks;
   private int wallTicks;

   public TargetStrafeModule() {
      super("Target Strafe", "Circles your opponent.", ModuleCategory.COMBAT);
      addSettings(weaponOnly, targets, range, fov, direction, hold, pause, keepDistance, switchOnDamage, requireForward,
            requireAttack, flipOnWall, edgeSafety, pauseUsing);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      // Your own A, D or S always wins.
      if (!Combat.ready() || Keys.held(mc.options.leftKey) || Keys.held(mc.options.rightKey) || Keys.held(mc.options.backKey)
            || requireForward.isOn() && !Keys.held(mc.options.forwardKey)
            || requireAttack.isOn() && !mc.options.attackKey.isPressed()
            || weaponOnly.isOn() && !Combat.weapon(mc.player.getMainHandStack())
            || pauseUsing.isOn() && mc.player.isUsingItem()
            || mc.player.isGliding() || mc.player.isTouchingWater() || (target = pick()) == null) {
         release();
         return;
      }
      if (!active) {
         active = true;
         left = smartSide();
         holdTicks = roll(hold);
         pauseTicks = 0;
      }
      distance();
      if (wallTicks > 0) wallTicks--;
      if (flipOnWall.isOn() && mc.player.horizontalCollision && wallTicks == 0) {
         wallTicks = 10;
         change(!left, 0);
      } else if (switchOnDamage.isOn() && mc.player.hurtTime == 9) {
         change(!left, 0);
      } else if (--holdTicks <= 0) {
         boolean next = switch (direction.getSelected()) {
            case "Alternate" -> !left;
            case "Random" -> ThreadLocalRandom.current().nextBoolean();
            default -> smartSide();
         };
         change(next, roll(pause));
      }
      if (edgeSafety.isOn() && edge(left)) change(!left, 0);
      boolean stop = pauseTicks > 0 || edgeSafety.isOn() && edge(left);
      if (pauseTicks > 0) pauseTicks--;
      mc.options.leftKey.setPressed(!stop && left);
      mc.options.rightKey.setPressed(!stop && !left);
   }

   /** Lets go of forward when you are right on top of them, so you stay at hitting distance. */
   private void distance() {
      if (Combat.reach(target) < keepDistance.getValue()) {
         mc.options.forwardKey.setPressed(false);
         heldBack = true;
      } else if (heldBack) {
         Keys.release(mc.options.forwardKey);
         heldBack = false;
      }
   }

   /** The side that takes you away from where they are looking. */
   private boolean smartSide() {
      if (!direction.equals("Smart")) return ThreadLocalRandom.current().nextBoolean();
      var look = target.getRotationVector();
      double yaw = Math.toRadians(mc.player.getYaw());
      double towardsLeft = look.x * Math.cos(yaw) + look.z * Math.sin(yaw);
      if (Math.abs(towardsLeft) < 0.1) return ThreadLocalRandom.current().nextBoolean();
      return towardsLeft < 0.0;
   }

   private void change(boolean toLeft, int wait) {
      if (toLeft != left) pauseTicks = wait;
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

   /** Stays on the same opponent while they are still close and in view. */
   private LivingEntity pick() {
      if (target != null && mc.world.getEntityById(target.getId()) == target && fits(target, 1.0)) return target;
      LivingEntity best = null;
      for (var entity : mc.world.getEntities()) {
         if (entity instanceof LivingEntity living && fits(living, 0.0)
               && (best == null || mc.player.distanceTo(living) < mc.player.distanceTo(best))) best = living;
      }
      return best;
   }

   private boolean fits(LivingEntity living, double extra) {
      return Combat.valid(living, targets.getSelected(), true, false) && mc.player.distanceTo(living) <= range.getValue() + extra
            && (fov.getValue() >= 360.0 || Combat.yawDifference(living) <= fov.getValue() / 2.0) && mc.player.canSee(living);
   }

   private void release() {
      if (!active) return;
      active = false;
      target = null;
      Keys.release(mc.options.leftKey);
      Keys.release(mc.options.rightKey);
      if (heldBack) Keys.release(mc.options.forwardKey);
      heldBack = false;
   }

   @Override
   public void onDisable() {
      release();
   }
}
