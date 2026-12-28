package cc.jtu.combat;

import cc.jtu.BooleanSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;

/** Jumps so that the sword is full exactly on the way down, and drops sprint so the hit can be critical. */
public final class AutoCritModule extends Module {
   private final DoubleSetting reach = new DoubleSetting("Range", 2.0, 4.5, 3.4, 0.1);
   private final BooleanSetting clicking = new BooleanSetting("Only While Clicking", true);
   private final BooleanSetting stopSprint = new BooleanSetting("Release Sprint For Crit", true);

   public AutoCritModule() {
      super("Auto Crit", "Jump timing for sword criticals.", ModuleCategory.COMBAT);
      addSettings(reach, clicking, stopSprint);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Access.allowed() || !Combat.ready() || !Combat.holdingSword()
            || clicking.isOn() && !mc.options.attackKey.isPressed()) return;
      LivingEntity target = Combat.lookingAt(reach.getValue(), false);
      if (target == null || !Combat.valid(target, "Players + Mobs", true, false)) return;
      if (shouldJump()) Move.jump();
      if (stopSprint.isOn() && Combat.critFall() && Combat.chargeTicksLeft() < 2.0F) Move.noSprint(3);
   }

   /** A jump starts falling after about six ticks, so jump when the bar fills around then. */
   public static boolean shouldJump() {
      float left = Combat.chargeTicksLeft();
      return mc.player.isOnGround() && Combat.canCrit() && left >= 3.0F && left <= 7.0F
            && mc.world.getBlockState(mc.player.getBlockPos().up(2)).isAir();
   }
}
