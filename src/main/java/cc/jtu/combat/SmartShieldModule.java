package cc.jtu.combat;

import cc.jtu.ChoiceSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;

/** Smart blocking: hit, block, jump critical, with a usage preset. */
public final class SmartShieldModule extends Module {
   public static final String[] PRESETS = {"Smart", "Always (100%)", "Sometimes (50%)", "Rare (10%)", "Custom"};

   private final ChoiceSetting usage = new ChoiceSetting("Usage", "Smart", PRESETS);
   private final DoubleSetting custom = new DoubleSetting("Custom Usage (%)", 0.0, 100.0, 50.0, 5.0);
   private final DoubleSetting min = new DoubleSetting("Min Block (s)", 0.3, 2.0, 1.0, 0.1);
   private final DoubleSetting max = new DoubleSetting("Max Block (s)", 0.5, 4.0, 1.8, 0.1);
   private final ShieldRoutine routine = new ShieldRoutine();

   public SmartShieldModule() {
      super("Smart Shield", "Hit, block, then crit. Needs a shield in the offhand.", ModuleCategory.COMBAT);
      addSettings(usage, custom, min, max);
      custom.setVisibility(() -> usage.equals("Custom"));
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Access.allowed() || !Combat.ready() || !Combat.holdingSword()) {
         routine.reset();
         return;
      }
      LivingEntity target = CombatTracker.opponent();
      if (target == null) {
         routine.reset();
         return;
      }
      routine.tick(target, percent(usage.getSelected(), custom.getValue(), target), (int) (min.getValue() * 20),
            (int) (Math.max(min.getValue(), max.getValue()) * 20));
   }

   public static double percent(String preset, double custom, LivingEntity target) {
      return switch (preset) {
         case "Always (100%)" -> 100.0;
         case "Sometimes (50%)" -> 50.0;
         case "Rare (10%)" -> 10.0;
         case "Never" -> 0.0;
         case "Custom" -> custom;
         default -> ShieldRoutine.smartUsage(target);
      };
   }

   @Override
   public void onDisable() {
      routine.reset();
   }
}
