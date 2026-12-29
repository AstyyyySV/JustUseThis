package cc.jtu.combat;

import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.tag.ItemTags;

/** Lets go of forward when you get too close, keeping the distance where your sword wins. */
public final class SwordSpacingModule extends Module {
   private final DoubleSetting distance = new DoubleSetting("Distance", 1.0, 3.0, 2.5, 0.1);
   private boolean holding;

   public SwordSpacingModule() {
      super("Sword Spacing", "Holds your best sword distance.", ModuleCategory.COMBAT);
      addSettings(distance);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      boolean close = false;
      if (Combat.ready() && Keys.held(mc.options.forwardKey) && mc.player.getMainHandStack().isIn(ItemTags.SWORDS)) {
         for (var entity : mc.world.getEntities()) {
            if (entity instanceof LivingEntity living && Combat.valid(living, "Players", true, false)
                  && Combat.reach(living) < distance.getValue() && Combat.yawDifference(living) < 45.0F) {
               close = true;
               break;
            }
         }
      }
      if (close) {
         mc.options.forwardKey.setPressed(false);
         holding = true;
      } else {
         release();
      }
   }

   private void release() {
      if (holding) Keys.release(mc.options.forwardKey);
      holding = false;
   }

   @Override
   public void onDisable() {
      release();
   }
}
