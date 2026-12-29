package cc.jtu.combat;

import cc.jtu.BooleanSetting;
import cc.jtu.ChoiceSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.TickEvent;
import cc.jtu.mixin.MinecraftClientAccessor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;

/**
 * Clicks for you when your crosshair is on an opponent. It uses the game's own crosshair target and attack, so what is
 * sent is exactly what a mouse click sends: same reach, same order, never while using an item or in a screen.
 */
public final class SwordTriggerModule extends Module {
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players", "Players", "Players + Mobs", "All");
   private final ChoiceSetting weapon = new ChoiceSetting("Require", "Sword", "Sword", "Weapon", "Anything");
   private final ChoiceSetting crits = new ChoiceSetting("Criticals", "Prefer", "Prefer", "Only", "Off");
   private final DoubleSetting range = new DoubleSetting("Range", 2.0, 3.0, 3.0, 0.05);
   private final DoubleSetting charge = new DoubleSetting("Min Charge (%)", 80.0, 100.0, 95.0, 1.0);
   private final DoubleSetting reaction = new DoubleSetting("Reaction (ticks)", 0.0, 6.0, 1.0, 1.0);
   private final DoubleSetting cps = new DoubleSetting("CPS Limit", 1.0, 20.0, 12.0, 1.0);
   private final BooleanSetting requireClick = new BooleanSetting("Only While Clicking", false);
   private final BooleanSetting skipShields = new BooleanSetting("Skip Raised Shields", true);
   private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", true);
   private final BooleanSetting ignoreInvisible = new BooleanSetting("Ignore Invisible", false);

   private LivingEntity seen;
   private long since, lastHit;

   public SwordTriggerModule() {
      super("Trigger Bot", "Sword hits when your crosshair is on the target.", ModuleCategory.COMBAT);
      addSettings(targets, weapon, crits, range, charge, reaction, cps, requireClick, skipShields, ignoreFriends, ignoreInvisible);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Access.allowed() || !Combat.ready() || !held() || mc.player.isUsingItem()
            || requireClick.isOn() && !mc.options.attackKey.isPressed()) {
         seen = null;
         return;
      }
      if (!(mc.crosshairTarget instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)
            || !Combat.valid(target, targets.getSelected(), ignoreFriends.isOn(), ignoreInvisible.isOn())
            || mc.player.getEyePos().distanceTo(hit.getPos()) > range.getValue()) {
         seen = null;
         return;
      }
      long now = CombatTracker.tick();
      if (seen != target) {
         seen = target;
         since = now;
      }
      if (now - since < reaction.intValue() || now - lastHit < Math.round(20.0 / cps.getValue())) return;
      if (skipShields.isOn() && target.isBlocking() && Combat.shieldFacesUs(target)) return;
      if (mc.player.getAttackCooldownProgress(0.5F) < charge.getValue() / 100.0 || !timing(target)) return;
      if (CombatTracker.attackedThisTick() || !HitSelectModule.allows(target)) return;
      ((MinecraftClientAccessor) mc).invokeDoAttack();
      lastHit = now;
   }

   private boolean held() {
      return switch (weapon.getSelected()) {
         case "Sword" -> Combat.holdingSword();
         case "Weapon" -> Combat.weapon(mc.player.getMainHandStack());
         default -> true;
      };
   }

   /** False while a critical hit is a few ticks away and worth waiting for. */
   private boolean timing(LivingEntity target) {
      if (crits.equals("Off")) return true;
      if (Combat.critFall()) {
         if (!mc.player.isSprinting()) return true;
         // A sprinting hit is never critical: let go of sprint and hit on the next tick.
         Move.noSprint(3);
         return false;
      }
      if (crits.equals("Only")) return false;
      // Still going up after a jump: wait for the way down.
      return mc.player.isOnGround() || !Combat.canCrit() || mc.player.getVelocity().y <= 0.0 || mc.player.hurtTime > 0;
   }

   @Override
   public void onDisable() {
      seen = null;
   }
}
