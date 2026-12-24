package cc.mochi.combat;

import cc.mochi.BooleanSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.Module;
import cc.mochi.ModuleCategory;
import cc.mochi.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.Items;

/** One key: throws a wind charge at your feet and jumps, to set up a mace hit. Give it a keybind. */
public final class WindLaunchModule extends Module {
   private final BooleanSetting jump = new BooleanSetting("Jump", true);
   private final DoubleSetting pitch = new DoubleSetting("Throw Pitch", 60.0, 90.0, 90.0, 1.0);
   private final BooleanSetting holdMace = new BooleanSetting("Hold Mace After", true);

   public WindLaunchModule() {
      super("Wind Launch", "Wind charge jump for a mace smash (bind a key).", ModuleCategory.COMBAT);
      addSettings(jump, pitch, holdMace);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (Combat.ready()) {
         if (jump.isOn() && mc.player.isOnGround()) mc.player.jump();
         if (Combat.useItem(Items.WIND_CHARGE, pitch.floatValue()) && holdMace.isOn()) {
            Combat.select(Combat.find(Items.MACE));
         }
      }
      setEnabled(false);
   }
}
