package cc.mochi.combat;

import cc.mochi.BooleanSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.Module;
import cc.mochi.ModuleCategory;
import cc.mochi.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.Items;

/** Eats a golden apple when health is low. */
public final class AutoGapModule extends Module {
   private final DoubleSetting health = new DoubleSetting("Health", 1.0, 20.0, 10.0, 0.5);
   private final DoubleSetting until = new DoubleSetting("Stop At Health", 1.0, 20.0, 16.0, 0.5);
   private final BooleanSetting enchanted = new BooleanSetting("Use Enchanted Apple", false);
   private final BooleanSetting swapBack = new BooleanSetting("Swap Back", true);
   private int previous = -1;

   public AutoGapModule() {
      super("Auto Gap", "Eats golden apples at low health.", ModuleCategory.COMBAT);
      addSettings(health, until, enchanted, swapBack);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Combat.ready()) {
         stop();
         return;
      }
      float current = mc.player.getHealth() + mc.player.getAbsorptionAmount();
      if (previous < 0 && current > health.getValue()) return;
      if (previous >= 0 && current >= Math.max(health.getValue(), until.getValue())) {
         stop();
         return;
      }
      int slot = Combat.find(Items.GOLDEN_APPLE);
      if (slot < 0 && enchanted.isOn()) slot = Combat.find(Items.ENCHANTED_GOLDEN_APPLE);
      if (slot < 0) {
         stop();
         return;
      }
      if (previous < 0) previous = Combat.selected();
      Combat.select(slot);
      mc.options.useKey.setPressed(true);
   }

   private void stop() {
      if (previous < 0) return;
      mc.options.useKey.setPressed(false);
      if (swapBack.isOn() && mc.player != null) Combat.select(previous);
      previous = -1;
   }

   @Override
   public void onDisable() {
      stop();
   }
}
