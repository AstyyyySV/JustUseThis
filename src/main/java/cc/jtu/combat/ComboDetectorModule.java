package cc.jtu.combat;

import cc.jtu.BooleanSetting;
import cc.jtu.ChoiceSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.TickEvent;
import cc.jtu.event.impl.render.Render2DEvent;
import meteordevelopment.orbit.EventHandler;

/** Says who is winning the trade, shows your fight statistics and can react when you are being comboed. */
public final class ComboDetectorModule extends Module {
   private final ChoiceSetting reaction = new ChoiceSetting("When Comboed", "Jump Reset", "Jump Reset", "Step Back", "Nothing");
   private final BooleanSetting stats = new BooleanSetting("Show Statistics", true);
   private int lastTaken;

   public ComboDetectorModule() {
      super("Combo Detector", "Combo state, hit statistics and a way out of combos.", ModuleCategory.COMBAT);
      addSettings(reaction, stats);
   }

   @Override
   public void onEnable() {
      CombatTracker.resetStats();
      lastTaken = 0;
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Access.allowed() || !Combat.ready()) return;
      int combo = CombatTracker.comboTaken();
      if (combo > lastTaken && combo >= 2) {
         if (reaction.equals("Jump Reset") && mc.player.isOnGround()) Move.jump();
         else if (reaction.equals("Step Back")) Move.holdBack(6);
      }
      lastTaken = combo;
   }

   @EventHandler
   private void onRender(Render2DEvent event) {
      if (!Access.allowed() || !stats.isOn() || mc.player == null || mc.options.hudHidden) return;
      var context = event.getContext();
      int combo = CombatTracker.combo(), against = CombatTracker.comboTaken();
      String top = combo >= 2 ? "Your combo x" + combo : against >= 2 ? "Comboed x" + against : "Even";
      String bottom = "Hits " + CombatTracker.landed() + "  Taken " + CombatTracker.taken() + "  Acc "
            + CombatTracker.accuracy() + "%  Best " + CombatTracker.bestCombo();
      int width = Math.max(mc.textRenderer.getWidth(top), mc.textRenderer.getWidth(bottom)) + 12;
      int x = context.getScaledWindowWidth() - width - 4, y = context.getScaledWindowHeight() / 2;
      context.fill(x, y, x + width, y + 26, 0xC0101014);
      context.fill(x, y, x + 2, y + 26, against >= 2 ? 0xFFDC143C : 0xFFF2F2F5);
      context.drawText(mc.textRenderer, top, x + 7, y + 4, 0xFFF2F2F5, true);
      context.drawText(mc.textRenderer, bottom, x + 7, y + 15, 0xFF9A9AA5, false);
   }
}
