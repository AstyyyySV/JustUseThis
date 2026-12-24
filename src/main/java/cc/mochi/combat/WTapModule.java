package cc.mochi.combat;

import cc.mochi.DoubleSetting;
import cc.mochi.Module;
import cc.mochi.ModuleCategory;
import cc.mochi.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;

/** Releases forward for a moment after each hit so the next hit knocks back again. */
public final class WTapModule extends Module {
   private final DoubleSetting delay = new DoubleSetting("Delay (ticks)", 0.0, 6.0, 0.0, 1.0);
   private final DoubleSetting length = new DoubleSetting("Release (ticks)", 1.0, 8.0, 2.0, 1.0);
   private int ticks = -1;
   private boolean released;

   public WTapModule() {
      super("W Tap", "Sprint reset after each hit.", ModuleCategory.COMBAT);
      addSettings(delay, length);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Combat.ready()) {
         restore();
         return;
      }
      if (ticks < 0) {
         if (mc.player.isSprinting() && mc.options.forwardKey.isPressed() && mc.options.attackKey.isPressed()
               && mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living
               && living.hurtTime == 0 && mc.player.getAttackCooldownProgress(0.0F) > 0.9F) {
            ticks = 0;
         }
         return;
      }
      ticks++;
      if (ticks > delay.intValue() && ticks <= delay.intValue() + length.intValue()) {
         mc.options.forwardKey.setPressed(false);
         released = true;
      } else if (ticks > delay.intValue() + length.intValue()) {
         restore();
      }
   }

   private void restore() {
      if (released) mc.options.forwardKey.setPressed(true);
      released = false;
      ticks = -1;
   }

   @Override
   public void onDisable() {
      restore();
   }
}
