package cc.mochi.combat;

import cc.mochi.BooleanSetting;
import cc.mochi.ChoiceSetting;
import cc.mochi.DoubleRangeSetting;
import cc.mochi.DoubleSetting;
import cc.mochi.Module;
import cc.mochi.ModuleCategory;
import cc.mochi.event.impl.player.TickEvent;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.hit.EntityHitResult;

/** Sword only: attacks what is under your crosshair with the timing you choose. */
public final class SwordTriggerModule extends Module {
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players", "Players", "Players + Mobs", "All");
   private final BooleanSetting requireClick = new BooleanSetting("Only While Clicking", true);
   private final DoubleSetting range = new DoubleSetting("Range", 1.5, 3.0, 3.0, 0.05);
   private final DoubleRangeSetting reaction = new DoubleRangeSetting("Reaction (ms)", 0.0, 500.0, 40.0, 90.0, 5.0);
   private final DoubleRangeSetting delay = new DoubleRangeSetting("Extra Delay (ms)", 0.0, 500.0, 0.0, 40.0, 5.0);
   private final DoubleRangeSetting cooldown = new DoubleRangeSetting("Cooldown (%)", 50.0, 100.0, 92.0, 100.0, 1.0);
   private final DoubleSetting missChance = new DoubleSetting("Miss Chance (%)", 0.0, 50.0, 0.0, 1.0);
   private final ChoiceSetting crits = new ChoiceSetting("Criticals", "Prefer", "Off", "Prefer", "Only");
   private final ChoiceSetting shields = new ChoiceSetting("Shields", "Skip", "Skip", "Hit");
   private final BooleanSetting sticky = new BooleanSetting("Sticky Target", false);
   private final DoubleSetting stickyRange = new DoubleSetting("Sticky Range", 3.0, 12.0, 6.0, 0.5);
   private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", true);
   private final BooleanSetting ignoreInvisible = new BooleanSetting("Ignore Invisible", false);
   private final BooleanSetting pauseUsing = new BooleanSetting("Pause While Using Item", true);

   private LivingEntity seen;
   private LivingEntity locked;
   private long readyAt;
   private float charge = -1.0F;

   public SwordTriggerModule() {
      super("Trigger Bot", "Sword trigger bot for your crosshair target.", ModuleCategory.COMBAT);
      addSettings(targets, requireClick, range, reaction, delay, cooldown, missChance, crits, shields, sticky,
            stickyRange, ignoreFriends, ignoreInvisible, pauseUsing);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Combat.ready() || !mc.isWindowFocused() || !mc.player.getMainHandStack().isIn(ItemTags.SWORDS)
            || requireClick.isOn() && !mc.options.attackKey.isPressed()
            || pauseUsing.isOn() && mc.player.isUsingItem()) {
         seen = null;
         return;
      }
      if (locked != null && (!sticky.isOn() || !locked.isAlive() || mc.world.getEntityById(locked.getId()) != locked
            || mc.player.distanceTo(locked) > stickyRange.getValue())) locked = null;

      if (!(mc.crosshairTarget instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity living)
            || !Combat.valid(living, targets.getSelected(), ignoreFriends.isOn(), ignoreInvisible.isOn())
            || Combat.reach(living) > range.getValue() || locked != null && living != locked) {
         seen = null;
         return;
      }
      long now = System.currentTimeMillis();
      if (living != seen) {
         seen = living;
         readyAt = Math.max(readyAt, now + roll(reaction));
      }
      if (charge < 0.0F) charge = roll(cooldown) / 100.0F;
      if (now < readyAt || mc.player.getAttackCooldownProgress(0.5F) < charge) return;
      if (shields.equals("Skip") && living.isBlocking() && Combat.shieldFacesUs(living)) return;
      if (waitForCrit()) return;

      if (ThreadLocalRandom.current().nextDouble(100.0) < missChance.getValue()) {
         readyAt = now + 150L + roll(delay);
         return;
      }
      Combat.attack(living);
      if (sticky.isOn()) locked = living;
      readyAt = now + roll(delay);
      charge = -1.0F;
   }

   private boolean waitForCrit() {
      if (crits.equals("Off")) return false;
      boolean able = !mc.player.isClimbing() && !mc.player.isTouchingWater() && !mc.player.hasVehicle()
            && !mc.player.hasStatusEffect(StatusEffects.BLINDNESS) && !mc.player.getAbilities().flying;
      boolean airborne = !mc.player.isOnGround();
      boolean falling = airborne && able && mc.player.fallDistance > 0.0 && mc.player.getVelocity().y < 0.0;
      if (crits.equals("Only")) return !falling;
      // Prefer: on the ground hit right away, going up wait for the way down.
      return airborne && able && !falling;
   }

   private static int roll(DoubleRangeSetting setting) {
      int low = (int) DoubleRangeSetting.getLowerValue(setting);
      int high = (int) DoubleRangeSetting.getUpperValue(setting);
      return ThreadLocalRandom.current().nextInt(low, Math.max(low, high) + 1);
   }

   @Override
   public void onDisable() {
      seen = locked = null;
      charge = -1.0F;
      readyAt = 0L;
   }
}
