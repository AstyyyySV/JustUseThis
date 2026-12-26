package cc.mochi.combat;

import cc.mochi.BooleanSetting;
import cc.mochi.ChoiceSetting;
import cc.mochi.DoubleRangeSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.Module;
import cc.mochi.ModuleCategory;
import cc.mochi.event.impl.player.AttackEvent;
import cc.mochi.event.impl.player.TickEvent;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.tag.ItemTags;

/** Resets your sprint after each hit (yours or the Trigger Bot's) so the next one knocks back again. */
public final class WTapModule extends Module {
   private final ChoiceSetting mode = new ChoiceSetting("Mode", "W Tap", "W Tap", "S Tap");
   private final BooleanSetting swordOnly = new BooleanSetting("Sword Only", true);
   private final DoubleRangeSetting delay = new DoubleRangeSetting("Delay (ticks)", 0.0, 6.0, 0.0, 1.0, 1.0);
   private final DoubleRangeSetting length = new DoubleRangeSetting("Release (ticks)", 1.0, 8.0, 1.0, 3.0, 1.0);
   private final DoubleSetting chance = new DoubleSetting("Chance (%)", 0.0, 100.0, 100.0, 1.0);
   private int ticks = -1;
   private int start;
   private int end;
   private boolean changed;

   public WTapModule() {
      super("W Tap", "Sprint reset after each hit.", ModuleCategory.COMBAT);
      addSettings(mode, swordOnly, delay, length, chance);
   }

   @EventHandler
   private void onAttack(AttackEvent event) {
      if (ticks >= 0 || !Combat.ready() || !(event.getTarget() instanceof LivingEntity living) || living.hurtTime > 0
            || !mc.player.isSprinting() || !mc.options.forwardKey.isPressed()
            || swordOnly.isOn() && !mc.player.getMainHandStack().isIn(ItemTags.SWORDS)
            || ThreadLocalRandom.current().nextDouble(100.0) >= chance.getValue()) return;
      start = roll(delay);
      end = start + roll(length);
      ticks = 0;
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (ticks < 0) return;
      if (!Combat.ready() || ++ticks > end) {
         restore();
      } else if (ticks > start) {
         if (mode.equals("S Tap")) mc.options.backKey.setPressed(true);
         else mc.options.forwardKey.setPressed(false);
         changed = true;
      }
   }

   private static int roll(DoubleRangeSetting setting) {
      int low = (int) DoubleRangeSetting.getLowerValue(setting);
      int high = (int) DoubleRangeSetting.getUpperValue(setting);
      return ThreadLocalRandom.current().nextInt(low, Math.max(low, high) + 1);
   }

   private void restore() {
      if (changed) {
         Keys.release(mc.options.forwardKey);
         Keys.release(mc.options.backKey);
      }
      changed = false;
      ticks = -1;
   }

   @Override
   public void onDisable() {
      restore();
   }
}
