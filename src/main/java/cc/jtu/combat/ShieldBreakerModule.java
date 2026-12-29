package cc.jtu.combat;

import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.DoAttackEvent;
import cc.jtu.event.impl.player.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.hit.EntityHitResult;

/** Click a shield with your sword and the axe takes that hit, then you get the sword back. */
public final class ShieldBreakerModule extends Module {
   private final DoubleSetting back = new DoubleSetting("Swap Back (ticks)", 1.0, 10.0, 2.0, 1.0);
   private int previous = -1;
   private int ticks;

   public ShieldBreakerModule() {
      super("Shield Breaker", "Axe swap on blocking opponents.", ModuleCategory.COMBAT);
      addSettings(back);
   }

   @EventHandler
   private void onClick(DoAttackEvent event) {
      if (!Combat.ready() || !mc.player.getMainHandStack().isIn(ItemTags.SWORDS)
            || !(mc.crosshairTarget instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity living)
            || !living.isBlocking() || !Combat.shieldFacesUs(living)) return;
      int axe = Combat.findAxe();
      if (axe < 0) return;
      previous = Combat.selected();
      ticks = back.intValue();
      // The click that follows is sent with the axe.
      Combat.select(axe);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      if (previous >= 0 && --ticks <= 0) restore();
   }

   private void restore() {
      if (previous >= 0 && mc.player != null) Combat.select(previous);
      previous = -1;
   }

   @Override
   public void onDisable() {
      restore();
   }
}
