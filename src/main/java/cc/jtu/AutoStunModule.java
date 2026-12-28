package cc.jtu;

import cc.jtu.combat.Combat;
import cc.jtu.event.impl.player.TickEvent;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.hit.EntityHitResult;

/** Shield stun: swaps to an axe, breaks the raised shield and can follow up. Singleplayer only. */
public class AutoStunModule extends Module implements AttackInputBlocker, AttackTargetBlocker {
   /** True while this module holds another slot; other modules wait. */
   public static boolean booleanState;

   private final ChoiceSetting mode = new ChoiceSetting("Mode", "Auto", "Auto", "On Hit", "Hold Attack");
   private final DoubleSetting range = new DoubleSetting("Range", 2.5, 6.0, 3.0, 0.1);
   private final DoubleSetting fov = new DoubleSetting("FOV", 10.0, 360.0, 120.0, 5.0);
   private final DoubleRangeSetting reaction = new DoubleRangeSetting("Reaction (ticks)", 0.0, 10.0, 0.0, 1.0, 1.0);
   private final DoubleSetting chance = new DoubleSetting("Break Chance (%)", 0.0, 100.0, 100.0, 1.0);
   private final ChoiceSetting followUp = new ChoiceSetting("Follow Up", "Auto", "Auto", "Mace", "Weapon", "Nothing");
   private final DoubleSetting followDelay = new DoubleSetting("Follow Up Delay (ticks)", 0.0, 5.0, 1.0, 1.0);
   private final DoubleSetting cooldown = new DoubleSetting("Cooldown (ms)", 0.0, 2000.0, 300.0, 10.0);
   private final BooleanSetting onlyWeapon = new BooleanSetting("Only Weapon", true);
   private final BooleanSetting swapBack = new BooleanSetting("Swap Back", true);
   private final BooleanSetting facing = new BooleanSetting("Shield Facing Check", true);

   private PlayerEntity target;
   private int previousSlot = -1;
   private int followTicks = -1;
   private int seenTicks;
   private int neededTicks;
   private long lastStun;

   public AutoStunModule() {
      super("Auto Stun", "Breaks raised shields with an axe (stun slam ready).", ModuleCategory.COMBAT);
      addSettings(mode, range, fov, reaction, chance, followUp, followDelay, cooldown, onlyWeapon, swapBack, facing);
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      if (!Combat.ready() || CombatActionCoordinator.checkCondition()) {
         finish();
         return;
      }
      if (followTicks >= 0) {
         if (followTicks-- == 0) {
            followUp();
            finish();
         }
         return;
      }
      target = findTarget();
      if (target == null) {
         seenTicks = 0;
         return;
      }
      if (seenTicks++ == 0) {
         int low = (int) DoubleRangeSetting.getLowerValue(reaction);
         int high = (int) DoubleRangeSetting.getUpperValue(reaction);
         neededTicks = ThreadLocalRandom.current().nextInt(low, Math.max(low, high) + 1);
      }
      if (seenTicks <= neededTicks || System.currentTimeMillis() - lastStun < cooldown.getValue()) return;
      lastStun = System.currentTimeMillis();
      if (ThreadLocalRandom.current().nextDouble(100.0) >= chance.getValue()) return;
      int axe = Combat.findAxe();
      if (axe < 0) return;
      previousSlot = Combat.selected();
      booleanState = true;
      Combat.select(axe);
      // No charge needed: any axe hit disables a raised shield.
      Combat.attack(target);
      followTicks = followDelay.intValue();
      if (followTicks == 0) {
         followUp();
         finish();
      }
   }

   private void followUp() {
      if (target == null || !target.isAlive() || Combat.reach(target) > range.getValue() + 0.5) return;
      String kind = followUp.getSelected();
      if (kind.equals("Nothing")) return;
      int mace = Combat.find(Items.MACE);
      boolean falling = !mc.player.isOnGround() && mc.player.fallDistance >= 1.5;
      if (mace >= 0 && (kind.equals("Mace") || kind.equals("Auto") && falling)) {
         Combat.select(mace);
      } else if (previousSlot >= 0 && Combat.weapon(mc.player.getInventory().getStack(previousSlot))) {
         Combat.select(previousSlot);
      } else {
         return;
      }
      Combat.attack(target);
   }

   private void finish() {
      followTicks = -1;
      if (previousSlot >= 0 && mc.player != null && swapBack.isOn()) Combat.select(previousSlot);
      previousSlot = -1;
      booleanState = false;
   }

   private PlayerEntity findTarget() {
      if (onlyWeapon.isOn() && !Combat.weapon(mc.player.getMainHandStack())) return null;
      if (mode.equals("Hold Attack") && !mc.options.attackKey.isPressed()) return null;
      if (mode.equals("On Hit")) {
         return mc.options.attackKey.isPressed() && mc.crosshairTarget instanceof EntityHitResult hit
               && hit.getEntity() instanceof PlayerEntity player && breakable(player) ? player : null;
      }
      PlayerEntity best = null;
      double bestDistance = Double.MAX_VALUE;
      for (PlayerEntity player : mc.world.getPlayers()) {
         if (!breakable(player) || fov.getValue() < 360.0 && Combat.yawDifference(player) > fov.getValue() / 2.0) continue;
         double distance = Combat.reach(player);
         if (distance < bestDistance) {
            bestDistance = distance;
            best = player;
         }
      }
      return best;
   }

   private boolean breakable(PlayerEntity player) {
      return player != mc.player && player.isAlive() && player.isBlocking() && !FriendManager.testPlayerEntity(player)
            && Combat.reach(player) <= range.getValue() && mc.player.canSee(player)
            && (!facing.isOn() || Combat.shieldFacesUs(player));
   }

   @Override
   public void onDisable() {
      finish();
      target = null;
   }

   @Override
   public boolean shouldBlockAttackInput() {
      if (!cc.jtu.combat.Access.allowed()) return false;
      return isEnabled() && followTicks >= 0;
   }

   @Override
   public boolean shouldBlockAttackTarget(Entity entity) {
      if (!cc.jtu.combat.Access.allowed()) return false;
      return shouldBlockAttackInput() && entity == target;
   }

   public boolean returnFalse() {
      return false;
   }
}
