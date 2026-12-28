package cc.jtu.combat;

import cc.jtu.BooleanSetting;
import cc.jtu.ChoiceSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.AttackEvent;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;

/** Resets sprint after each hit with W tap, S tap or shift tap, or picks one for the situation. */
public final class WTapModule extends Module {
   public static final String[] MODES = {"Adaptive", "W Tap", "S Tap", "Shift Tap"};

   private final ChoiceSetting mode = new ChoiceSetting("Mode", "Adaptive", MODES);
   private final BooleanSetting swordOnly = new BooleanSetting("Sword Only", true);
   private final DoubleSetting length = new DoubleSetting("Release (ticks)", 1.0, 6.0, 2.0, 1.0);
   private final DoubleSetting sneak = new DoubleSetting("Shift Hold (ms)", 100.0, 800.0, 500.0, 50.0);
   private final DoubleSetting chance = new DoubleSetting("Chance (%)", 0.0, 100.0, 100.0, 1.0);

   public WTapModule() {
      super("W Tap", "Adaptive sprint reset: W, S or shift tap.", ModuleCategory.COMBAT);
      addSettings(mode, swordOnly, length, sneak, chance);
   }

   @EventHandler
   private void onAttack(AttackEvent event) {
      if (!Access.allowed() || !Combat.ready() || event.isCancelled()
            || !(event.getTarget() instanceof LivingEntity living) || living.hurtTime > 0
            || swordOnly.isOn() && !Combat.holdingSword()
            || ThreadLocalRandom.current().nextDouble(100.0) >= chance.getValue()) return;
      tap(mode.getSelected(), living, length.intValue(), (int) (sneak.getValue() / 50.0));
   }

   public static void tap(String mode, LivingEntity target, int ticks, int sneakTicks) {
      if (mode.equals("Adaptive")) {
         // Too close: step back. Trading hits: make them miss with a shift tap. Otherwise keep the chase.
         mode = Combat.reach(target) < 1.9 ? "S Tap" : CombatTracker.sinceHurt() < 20 ? "Shift Tap" : "W Tap";
      }
      switch (mode) {
         case "S Tap" -> Move.holdBack(ticks);
         case "Shift Tap" -> {
            Move.releaseForward(1);
            Move.sneak(1, sneakTicks);
         }
         case "W Tap" -> Move.releaseForward(ticks);
         default -> {
         }
      }
   }

   @Override
   public void onDisable() {
      Move.clear();
   }
}
