package cc.jtu;

import cc.jtu.combat.AimController;
import cc.jtu.combat.Combat;
import cc.jtu.combat.MaceLauncher;
import cc.jtu.event.impl.player.TickEvent;
import cc.jtu.event.impl.render.Render2DEvent;
import cc.jtu.event.impl.render.Render3DEvent;
import dev.koth.combat.Inv;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Mace combat: aims while you fall, swaps to the best mace and smashes, breaks or drains shields, and can launch you
 * again for a second hit (ReMace). On servers where you are not an operator it only attacks mobs and plugin NPCs.
 * All state belongs to one fight: it is dropped as soon as the target dies or leaves, so nothing carries over.
 */
public class AutoMaceModule extends Module implements AttackInputBlocker {
   // Targets
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players + Mobs", "Players", "Players + Mobs", "All");
   private final ChoiceSetting priority = new ChoiceSetting("Priority", "Nearest", "Nearest", "Angle", "Health");
   private final DoubleSetting aimRange = new DoubleSetting("Aim Range", 3.0, 16.0, 8.0, 0.5);
   private final DoubleSetting hitRange = new DoubleSetting("Hit Range", 2.5, 6.0, 3.0, 0.1);
   private final DoubleSetting fov = new DoubleSetting("FOV", 10.0, 360.0, 360.0, 5.0);
   private final BooleanSetting throughWalls = new BooleanSetting("Through Walls", false);
   private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", true);
   private final BooleanSetting ignoreInvisible = new BooleanSetting("Ignore Invisible", false);
   // Trigger
   private final ChoiceSetting trigger = new ChoiceSetting("Trigger", "Automatic", "Automatic", "Crosshair", "Hold Attack");
   private final ChoiceSetting requireWeapon = new ChoiceSetting("Require In Hand", "Weapon", "Anything", "Weapon", "Mace");
   private final DoubleSetting minFall = new DoubleSetting("Min Fall Distance", 0.0, 10.0, 1.6, 0.1);
   private final DoubleSetting cooldown = new DoubleSetting("Cooldown (ms)", 0.0, 2000.0, 250.0, 10.0);
   private final DoubleRangeSetting reaction = new DoubleRangeSetting("Reaction (ticks)", 0.0, 10.0, 0.0, 0.0, 1.0);
   private final DoubleSetting hitChance = new DoubleSetting("Hit Chance (%)", 0.0, 100.0, 100.0, 1.0);
   // Aim
   private final ChoiceSetting aimMode = new ChoiceSetting("Aim Mode", "Smooth", "Smooth", "Instant", "Silent");
   private final DoubleSetting aimSpeed = new DoubleSetting("Aim Speed (deg/s)", 30.0, 1440.0, 720.0, 10.0);
   private final DoubleSetting smoothness = new DoubleSetting("Smoothness", 1.0, 10.0, 4.0, 0.5);
   private final ChoiceSetting aimPoint = new ChoiceSetting("Aim Point", "Body", "Head", "Body", "Feet");
   private final DoubleSetting predict = new DoubleSetting("Predict (ticks)", 0.0, 10.0, 2.0, 0.5);
   private final BooleanSetting airSteer = new BooleanSetting("Air Steering", true);
   private final ChoiceSetting aimStyle = new ChoiceSetting("Aim Style", "Clean", AimController.STYLES);
   private final BooleanSetting aimRising = new BooleanSetting("Aim While Rising", true);
   private final BooleanSetting showTarget = new BooleanSetting("Show Target Ring", true);
   private final ColorSetting ringColor = new ColorSetting("Ring Color", 0x8B6CFF);
   // Mace
   private final ChoiceSetting maceChoice = new ChoiceSetting("Mace Choice", "Auto", "Auto", "Density", "Breach", "First");
   private final DoubleSetting densityHeight = new DoubleSetting("Density Height", 1.0, 30.0, 7.0, 0.5);
   private final BooleanSetting swapBack = new BooleanSetting("Swap Back", true);
   private final DoubleSetting swapBackDelay = new DoubleSetting("Swap Back Delay (ticks)", 0.0, 10.0, 1.0, 1.0);
   // Shield
   private final ChoiceSetting shieldMode = new ChoiceSetting("Shield", "Stun Slam", "Stun Slam", "Shield Drain", "Wait", "Ignore");
   private final BooleanSetting checkFacing = new BooleanSetting("Shield Facing Check", true);
   private final DoubleSetting slamDelay = new DoubleSetting("Stun Slam Delay (ticks)", 0.0, 5.0, 0.0, 1.0);
   private final DoubleSetting slamChance = new DoubleSetting("Stun Slam Chance (%)", 0.0, 100.0, 100.0, 1.0);
   private final DoubleSetting drainHits = new DoubleSetting("Drain Hits Per Tick", 1.0, 20.0, 5.0, 1.0);
   // ReMace
   private final BooleanSetting reMace = new BooleanSetting("ReMace", false);
   private final ChoiceSetting reMethod = new ChoiceSetting("ReMace Method", "Auto", "Auto", "Elytra", "Wind Charge", "Wind Burst");
   private final DoubleSetting reDelay = new DoubleSetting("ReMace Delay (ticks)", 0.0, 20.0, 2.0, 1.0);
   private final DoubleSetting reHeight = new DoubleSetting("ReMace Height", 4.0, 60.0, 18.0, 1.0);
   private final DoubleSetting climbPitch = new DoubleSetting("ReMace Climb Angle", 45.0, 90.0, 82.0, 1.0);
   private final DoubleSetting maxRockets = new DoubleSetting("ReMace Max Rockets", 1.0, 6.0, 2.0, 1.0);
   private final DoubleSetting rocketDelay = new DoubleSetting("Rocket Delay (ticks)", 4.0, 40.0, 14.0, 1.0);
   private final DoubleSetting reChain = new DoubleSetting("ReMace Max Chain", 1.0, 20.0, 5.0, 1.0);
   private final DoubleSetting reTimeout = new DoubleSetting("ReMace Time Limit (s)", 3.0, 20.0, 10.0, 1.0);

   private final ChoiceSetting reStyle = new ChoiceSetting("Elytra Style", "Rocket Dive", "Rocket Dive", "Free Fall");
   private final BooleanSetting diveBoost = new BooleanSetting("Dive Rocket Boost", true);
   private final BooleanSetting glideAssist = new BooleanSetting("Elytra Dive Assist", true);
   private final DoubleSetting diveRange = new DoubleSetting("Dive Assist Range", 8.0, 64.0, 32.0, 1.0);
   private final BooleanSetting counter = new BooleanSetting("Counter Aim When Hit", false);
   private final BooleanSetting counterJump = new BooleanSetting("Counter Jump", true);
   private final DoubleSetting counterFall = new DoubleSetting("Counter Min Fall", 0.3, 2.0, 0.9, 0.1);
   private final BooleanSetting crystalSafety = new BooleanSetting("Crystal Safety (Breach)", true);
   private final DoubleSetting safetyHeight = new DoubleSetting("Safety Fall Height", 2.0, 30.0, 5.0, 0.5);
   private final DoubleSetting minHeight = new DoubleSetting("Min Height Above Target", 1.0, 10.0, 3.0, 0.5);
   /** The target this jump or fall has been high enough over; cleared on landing. */
   private LivingEntity armed;
   private final AimController spring = new AimController();
   private LivingEntity counterTarget;
   private int counterTicks;
   private int lastHurt;
   private boolean counterJumped;
   private final MaceLauncher launcher = new MaceLauncher();

   private LivingEntity target;
   private LivingEntity struck;
   private int previousSlot = -1;
   private int restoreTicks;
   private int slamTicks = -1;
   private int inRangeTicks;
   private int neededTicks;
   private long lastHit;
   private int chain;
   private boolean pressedForward;
   private String status = "";
   private String skipped;

   public AutoMaceModule() {
      this("Auto Mace", "Smash, stun slam, shield drain and ReMace (servers: NPCs/mobs).", ModuleCategory.COMBAT);
   }

   protected AutoMaceModule(String name, String description, ModuleCategory category) {
      super(name, description, category);
      addSettings(targets, priority, aimRange, hitRange, fov, throughWalls, ignoreFriends, ignoreInvisible,
            trigger, requireWeapon, minFall, cooldown, reaction, hitChance,
            aimMode, aimSpeed, smoothness, aimPoint, predict, airSteer, aimStyle, aimRising, showTarget, ringColor,
            maceChoice, densityHeight, swapBack, swapBackDelay,
            shieldMode, checkFacing, slamDelay, slamChance, drainHits,
            reMace, reMethod, reDelay, reHeight, climbPitch, maxRockets, rocketDelay, reChain, reTimeout,
            reStyle, diveBoost, glideAssist, diveRange,
            counter, counterJump, counterFall, crystalSafety, safetyHeight, minHeight);
   }

   @Override
   public void onEnable() {
      reset();
      status = "";
   }

   @Override
   public void onDisable() {
      reset();
      status = "";
   }

   @Override
   public boolean shouldBlockAttackInput() {
      if (!cc.jtu.combat.Access.allowed()) return false;
      // Only while a queued stun slam is running, so manual hits keep working the rest of the time.
      return isEnabled() && slamTicks >= 0;
   }

   /** Short text for the HUD: what it is doing, or why it is not attacking. */
   public String status() {
      return status;
   }

   /** Drops everything that belongs to the current fight. */
   private void reset() {
      if (mc.player != null) {
         restoreSlot();
         launcher.abort();
      }
      releaseForward();
      spring.reset();
      target = null;
      struck = null;
      previousSlot = -1;
      restoreTicks = 0;
      slamTicks = -1;
      inRangeTicks = 0;
      lastHit = 0L;
      chain = 0;
      counterTarget = null;
      counterTicks = 0;
      armed = null;
      CombatActionCoordinator.updateState();
   }

   @EventHandler
   private void onTick(TickEvent event) {
      try {
         tick();
      } catch (RuntimeException failure) {
         failure.printStackTrace();
         reset();
         status = "Error: " + failure.getClass().getSimpleName();
      }
   }

   private void tick() {
      // Both copies of the module would fight over the hotbar.
      if (this instanceof KothAutoMaceModule && combatCopyEnabled()) {
         status = "";
         return;
      }
      if (!usable()) {
         if (launcher.active() || previousSlot >= 0 || target != null) reset();
         status = "";
         return;
      }
      if (gone(struck) || gone(target)) reset();
      if (restoreTicks > 0 && --restoreTicks == 0) restoreSlot();

      if (slamTicks >= 0) {
         if (slamTicks-- == 0) {
            if (target != null && Combat.reach(target) <= hitRange.getValue() + 0.5) smash(1);
            else scheduleRestore();
         }
         return;
      }

      // While ReMace is running it stays on the same opponent, however far up it takes you.
      target = launcher.active() && !gone(launcher.chase()) ? launcher.chase() : findTarget();
      watchForHits();
      if (counterTarget != null && !launcher.active()) target = counterTarget;
      updateArmed();
      manualHit();
      glideDive();
      launcher.tick(new MaceLauncher.Options(reDelay.intValue(), reHeight.getValue(), climbPitch.floatValue(),
            maxRockets.intValue(), rocketDelay.intValue(), (int) (reTimeout.getValue() * 20.0), diveBoost.isOn(),
            hitRange.getValue()));
      if (launcher.justSwapped()) {
         status = "Swapped, striking";
         return;
      }
      if (launcher.active() && !launcher.falling()) {
         releaseForward();
         status = launcher.gliding() ? "Diving" : "Launching";
         return;
      }
      if (mc.player.isOnGround() && !launcher.active()) chain = 0;

      if (target == null || !canSmash()) {
         if (!launcher.falling()) {
            releaseForward();
            CombatActionCoordinator.updateState();
         }
         inRangeTicks = 0;
         if (pickMace() < 0) status = "No mace in hotbar";
         else if (target != null) status = armed == target ? "Target locked, fall to smash"
               : "Get " + minHeight.getValue() + " blocks above the target";
         else status = skipped != null ? skipped : "No target nearby";
         return;
      }
      if (crystalRisk() && breachSlot() < 0) {
         status = "Crystal safety: needs a Breach mace";
         inRangeTicks = 0;
         return;
      }
      CombatActionCoordinator.checkCondition2();
      steer();
      if (aimMode.equals("Instant")) Combat.turn(point(target, 1.0F), 360.0F);

      if (Combat.reach(target) > hitRange.getValue()) {
         status = "Out of reach";
         inRangeTicks = 0;
         return;
      }
      if (!triggered()) {
         status = "Waiting for Trigger / Require In Hand";
         inRangeTicks = 0;
         return;
      }
      status = "Ready";
      if (inRangeTicks++ == 0) {
         int low = (int) DoubleRangeSetting.getLowerValue(reaction);
         int high = (int) DoubleRangeSetting.getUpperValue(reaction);
         neededTicks = ThreadLocalRandom.current().nextInt(low, Math.max(low, high) + 1);
      }
      // A dive gives only a tick or two, so it skips the reaction delay.
      if (!launcher.falling() && counterTarget == null && inRangeTicks <= neededTicks || System.currentTimeMillis() - lastHit < cooldown.getValue()) return;
      if (ThreadLocalRandom.current().nextDouble(100.0) >= hitChance.getValue()) {
         lastHit = System.currentTimeMillis();
         return;
      }
      strike();
   }

   private static boolean combatCopyEnabled() {
      for (Object module : JtuClient.INSTANCE.getModuleManager().getModules()) {
         if (module instanceof AutoMaceModule auto && !(module instanceof KothAutoMaceModule) && auto.isEnabled()) return true;
      }
      return false;
   }

   private boolean gone(LivingEntity entity) {
      return entity != null && (!entity.isAlive() || mc.world.getEntityById(entity.getId()) != entity);
   }

   private boolean usable() {
      if (!cc.jtu.combat.Access.allowed()) return false;
      return mc.player != null && mc.world != null && mc.interactionManager != null && mc.currentScreen == null
            && mc.player.isAlive() && !mc.player.isSpectator();
   }

   // ---- Counter attack and safety -----------------------------------------------------------

   /** Being hit on the ground: turn to whoever did it and hit back, even from a hop of one block. */
   private void watchForHits() {
      int hurt = mc.player.hurtTime;
      if (counter.isOn() && hurt > lastHurt && pickMace() >= 0 && !launcher.active()) {
         LivingEntity by = attacker();
         if (by != null) {
            counterTarget = by;
            counterTicks = 40;
            counterJumped = false;
         }
      }
      lastHurt = hurt;
      if (counterTicks > 0) counterTicks--;
      if (counterTicks == 0 || gone(counterTarget)) counterTarget = null;
      if (counterTarget != null && counterJump.isOn() && !counterJumped && mc.player.isOnGround() && hurt < 8
            && Combat.reach(counterTarget) <= 4.5) {
         mc.player.jump();
         counterJumped = true;
      }
   }

   private LivingEntity attacker() {
      var source = mc.player.getRecentDamageSource();
      if (source != null && source.getAttacker() instanceof LivingEntity living && living != mc.player && reject(living) == null) {
         return living;
      }
      LivingEntity near = findTarget();
      return near != null && Combat.reach(near) <= 6.0 ? near : null;
   }

   /** Carrying crystals, high above someone with no obsidian around: a long density smash leaves you open to being blown up. */
   private boolean crystalRisk() {
      if (!crystalSafety.isOn() || target == null || Combat.find(Items.END_CRYSTAL) < 0
            || mc.player.fallDistance < safetyHeight.getValue()) return false;
      BlockPos feet = target.getBlockPos();
      for (BlockPos pos : BlockPos.iterate(feet.add(-3, -2, -3), feet.add(3, 1, 3))) {
         if (mc.world.getBlockState(pos).isOf(Blocks.OBSIDIAN)) return false;
      }
      return true;
   }

   private int breachSlot() {
      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = mc.player.getInventory().getStack(slot);
         if (stack.isOf(Items.MACE) && Inv.level(stack, Enchantments.BREACH) > 0) return slot;
      }
      return -1;
   }

   // ---- Attack ------------------------------------------------------------------------------

   private void strike() {
      boolean shielded = target.isBlocking() && (!checkFacing.isOn() || Combat.shieldFacesUs(target));
      if (!shielded || shieldMode.equals("Ignore")) {
         smash(1);
      } else if (shieldMode.equals("Shield Drain")) {
         // Blocked smashes keep the fall distance, so every one of them wears the shield down.
         smash(drainHits.intValue());
      } else if (shieldMode.equals("Stun Slam") && ThreadLocalRandom.current().nextDouble(100.0) < slamChance.getValue()) {
         int axe = Combat.findAxe();
         if (axe < 0) {
            status = "Shield up and no axe";
            return;
         }
         // An axe hit disables the shield at any charge, so the mace can follow immediately.
         hold(axe);
         Combat.attack(target);
         lastHit = System.currentTimeMillis();
         if (slamDelay.getValue() < 1.0) smash(1);
         else slamTicks = slamDelay.intValue() - 1;
      } else {
         status = "Waiting for shield";
      }
   }

   private void smash(int hits) {
      int mace = crystalRisk() ? breachSlot() : pickMace();
      if (mace < 0 || target == null) {
         scheduleRestore();
         return;
      }
      boolean blocked = target.isBlocking() && hits > 1;
      hold(mace);
      struck = target;
      for (int i = 0; i < hits; i++) Combat.attack(target);
      lastHit = System.currentTimeMillis();
      inRangeTicks = 0;
      scheduleRestore();
      if (!blocked) startReMace();
   }

   /** A hit you do yourself with the mace also starts ReMace. */
   private void manualHit() {
      if (launcher.active() && !launcher.falling()) return;
      if (reMace.isOn() && target != null && mc.options.attackKey.isPressed() && mc.player.getMainHandStack().isOf(Items.MACE)
            && mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() == target
            && System.currentTimeMillis() - lastHit > 500L) {
         lastHit = System.currentTimeMillis();
         struck = target;
         startReMace();
      }
   }

   private void startReMace() {
      if (!reMace.isOn() || chain >= reChain.intValue()) {
         launcher.abort();
         return;
      }
      chain++;
      int mace = pickMace();
      boolean burst = mace >= 0 && Inv.level(mc.player.getInventory().getStack(mace), Enchantments.WIND_BURST) > 0;
      releaseForward();
      launcher.start(target, reMethod.getSelected(), reStyle.getSelected(), burst);
   }

   /** Already gliding down at someone with the mace in hand: hand the swap and hit to the launcher. */
   private void glideDive() {
      if (!glideAssist.isOn() || launcher.active() || !mc.player.isGliding() || !mc.player.getMainHandStack().isOf(Items.MACE)
            || mc.player.getVelocity().y > -0.5) return;
      LivingEntity best = null;
      double bestAngle = 30.0;
      for (Entity entity : mc.world.getEntities()) {
         if (!(entity instanceof LivingEntity living) || living == mc.player || !allowed(living)
               || !Combat.valid(living, targets.getSelected(), ignoreFriends.isOn(), ignoreInvisible.isOn())
               || Combat.reach(living) > diveRange.getValue() || !mc.player.canSee(living)) continue;
         float[] to = Combat.rotationTo(living.getBoundingBox().getCenter());
         double angle = Math.hypot(MathHelper.wrapDegrees(to[0] - mc.player.getYaw()), to[1] - mc.player.getPitch());
         if (angle < bestAngle) {
            bestAngle = angle;
            best = living;
         }
      }
      if (best != null) {
         target = best;
         launcher.dive(best);
      }
   }

   private void hold(int slot) {
      if (previousSlot < 0) previousSlot = Combat.selected();
      restoreTicks = 0;
      Combat.select(slot);
   }

   private void scheduleRestore() {
      if (swapBackDelay.getValue() < 1.0) restoreSlot();
      else restoreTicks = swapBackDelay.intValue();
   }

   private void restoreSlot() {
      if (previousSlot >= 0 && swapBack.isOn()) Combat.select(previousSlot);
      previousSlot = -1;
      restoreTicks = 0;
   }

   /**
    * The height is checked once per fall and then remembered: by the time the target is in reach you are
    * already less than that above it.
    */
   private void updateArmed() {
      if (mc.player.isOnGround() || armed != target) armed = null;
      if (target != null && !mc.player.isOnGround() && mc.player.getY() - target.getY() >= minHeight.getValue()) armed = target;
   }

   private boolean canSmash() {
      if (!launcher.falling() && armed != target && !(counterTarget != null && counterTarget == target)) return false;
      return !mc.player.isOnGround() && !(mc.player.isGliding() && MaceLauncher.wearingElytra()) && !mc.player.isTouchingWater() && !mc.player.isClimbing()
            && !mc.player.getAbilities().flying && mc.player.getVelocity().y < 0.0
            && mc.player.fallDistance >= (counterTarget != null ? counterFall.getValue() : minFall.getValue()) && pickMace() >= 0;
   }

   private boolean triggered() {
      // During a ReMace dive the hit always goes through.
      if (launcher.falling() || counterTarget != null && counterTarget == target) return true;
      ItemStack hand = mc.player.getMainHandStack();
      boolean held = switch (requireWeapon.getSelected()) {
         case "Mace" -> hand.isOf(Items.MACE);
         case "Weapon" -> Combat.weapon(hand) || previousSlot >= 0;
         default -> true;
      };
      if (!held) return false;
      return switch (trigger.getSelected()) {
         case "Crosshair" -> mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() == target;
         case "Hold Attack" -> mc.options.attackKey.isPressed();
         default -> true;
      };
   }

   private int pickMace() {
      boolean density = switch (maceChoice.getSelected()) {
         case "Density" -> true;
         case "Breach" -> false;
         default -> mc.player.fallDistance >= densityHeight.getValue();
      };
      int best = -1;
      int bestLevel = -1;
      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = mc.player.getInventory().getStack(slot);
         if (!stack.isOf(Items.MACE)) continue;
         if (maceChoice.equals("First")) return slot;
         int level = Inv.level(stack, density ? Enchantments.DENSITY : Enchantments.BREACH);
         if (level > bestLevel) {
            bestLevel = level;
            best = slot;
         }
      }
      return best;
   }

   // ---- Targets -----------------------------------------------------------------------------

   /**
    * On a server where you are not an operator, real players are never targets. A player-shaped entity counts as an NPC
    * when it has a version 2 UUID (Citizens) or is not shown in the tab list, which is how NPC plugins set them up.
    */
   private boolean allowed(LivingEntity living) {
      if (mc.isIntegratedServerRunning() || cc.jtu.combat.Access.operator() || !(living instanceof PlayerEntity)) return true;
      if (living.getUuid().version() == 2) return true;
      var network = mc.getNetworkHandler();
      if (network == null) return false;
      for (var entry : network.getListedPlayerListEntries()) {
         if (entry.getProfile().id().equals(living.getUuid())
               || entry.getProfile().name().equalsIgnoreCase(living.getName().getString())) return false;
      }
      return true;
   }

   /** Null when it can be attacked, otherwise the reason shown on the HUD. */
   private String reject(LivingEntity living) {
      if (!allowed(living)) return "listed player, needs /op";
      if (living instanceof PlayerEntity player && (player.isCreative() || player.isSpectator())) return "creative/spectator";
      if (!Combat.valid(living, targets.getSelected(), ignoreFriends.isOn(), ignoreInvisible.isOn())) return "filtered by settings";
      if (Combat.reach(living) > Math.max(aimRange.getValue(), hitRange.getValue())) return "too far";
      if (fov.getValue() < 360.0 && Combat.yawDifference(living) > fov.getValue() / 2.0) return "outside FOV";
      if (!throughWalls.isOn() && !mc.player.canSee(living)) return "behind a wall";
      return null;
   }

   private LivingEntity findTarget() {
      skipped = null;
      // Stay on the same one while it is in reach, so the camera does not jump between close targets.
      if (target != null && !gone(target) && reject(target) == null
            && Combat.reach(target) <= hitRange.getValue() + 0.5) return target;
      LivingEntity best = null;
      double bestScore = Double.MAX_VALUE;
      double skippedDistance = Math.max(aimRange.getValue(), hitRange.getValue());
      for (Entity entity : mc.world.getEntities()) {
         if (!(entity instanceof LivingEntity living) || living == mc.player || living instanceof ArmorStandEntity
               || !living.isAlive()) continue;
         double distance = Combat.reach(living);
         String reason = reject(living);
         if (reason != null) {
            if (distance <= skippedDistance) {
               skippedDistance = distance;
               skipped = living.getName().getString() + ": " + reason;
            }
            continue;
         }
         double score = switch (priority.getSelected()) {
            case "Angle" -> Combat.yawDifference(living);
            case "Health" -> living.getHealth() + living.getAbsorptionAmount();
            default -> distance;
         };
         if (score < bestScore) {
            bestScore = score;
            best = living;
         }
      }
      return best;
   }

   // ---- Aim ---------------------------------------------------------------------------------

   /** Aim point at the position drawn this frame (tickDelta), not the last tick's, to avoid stutter. */
   private Vec3d point(LivingEntity entity, float tickDelta) {
      double height = switch (aimPoint.getSelected()) {
         case "Head" -> entity.getStandingEyeHeight();
         case "Feet" -> 0.2;
         default -> entity.getHeight() * 0.55;
      };
      double ticks = predict.getValue();
      return entity.getLerpedPos(tickDelta).add((entity.getX() - entity.lastX) * ticks, height,
            (entity.getZ() - entity.lastZ) * ticks);
   }

   private void steer() {
      if (!airSteer.isOn() || aimMode.equals("Silent")) return;
      double dx = target.getX() - mc.player.getX(), dz = target.getZ() - mc.player.getZ();
      float angle = Combat.yawDifference(target);
      // Two thresholds, so the key does not flicker on and off.
      boolean forward = dx * dx + dz * dz > (pressedForward ? 0.5 : 1.2) && angle < (pressedForward ? 60.0F : 35.0F);
      if (forward) {
         mc.options.forwardKey.setPressed(true);
         pressedForward = true;
      } else {
         releaseForward();
      }
   }

   private void releaseForward() {
      if (pressedForward) mc.options.forwardKey.setPressed(false);
      pressedForward = false;
   }

   /** Smooth aim runs every frame: fast while far from the target, easing in as it arrives. */
   @EventHandler
   private void onRender(Render2DEvent event) {
      drawStatus(event);
      if (!aimMode.equals("Smooth") || !usable() || target == null || gone(target) || !aiming()) {
         spring.reset();
         return;
      }
      spring.aim(point(target, mc.getRenderTickCounter().getTickProgress(true)), aimStyle.getSelected(),
            aimSpeed.floatValue(), smoothness.floatValue(), true);
   }

   private boolean aiming() {
      if (launcher.falling()) return true;
      if (launcher.active()) return false;
      // Never turn the camera while standing.
      if (mc.player.isOnGround() || pickMace() < 0) return false;
      if (counterTarget != null && counterTarget == target) return true;
      return armed == target && !mc.player.isGliding() && pickMace() >= 0
            && (aimRising.isOn() || mc.player.getVelocity().y < 0.0);
   }

   // ---- Visuals -----------------------------------------------------------------------------

   /** The status line, when the Mace HUD is not there to show it. */
   private void drawStatus(Render2DEvent event) {
      if (mc.player == null || mc.options.hudHidden || mc.currentScreen != null || status.isEmpty()) return;
      for (Object module : JtuClient.INSTANCE.getModuleManager().getModules()) {
         if (module instanceof cc.jtu.visual.MaceHudModule hud && hud.isEnabled()) return;
      }
      int x = (mc.getWindow().getScaledWidth() - mc.textRenderer.getWidth(status)) / 2;
      event.getContext().drawText(mc.textRenderer, status, x, mc.getWindow().getScaledHeight() / 2 + 40, 0xFFB9BDD1, true);
   }

   /** Twin spinning rings, a sweeping scan ring and a diamond over the target; white once it is in reach. */
   @EventHandler
   private void onRenderWorld(Render3DEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      LivingEntity current = target;
      if (!showTarget.isOn() || current == null || !current.isAlive() || mc.player == null || pickMace() < 0) return;
      double time = System.currentTimeMillis() / 1000.0;
      Vec3d feet = current.getLerpedPos(event.getTickDelta());
      int base = Combat.reach(current) <= hitRange.getValue() ? 0xFFFFFF : ringColor.getRgb() & 0xFFFFFF;
      double radius = current.getWidth() * 0.95;
      double height = current.getHeight();
      double scan = 0.5 + 0.5 * Math.sin(time * 2.2);
      // Scan ring with a short fading tail behind its movement.
      double direction = Math.cos(time * 2.2) >= 0 ? -1.0 : 1.0;
      for (int tail = 0; tail < 6; tail++) {
         double y = Math.max(0.0, Math.min(1.0, scan + direction * tail * 0.025));
         ring(feet.add(0.0, height * y, 0.0), radius, 0.0, 2.0 * Math.PI, (200 - tail * 32) << 24 | base, 2.5F);
      }
      ring(feet.add(0.0, 0.03, 0.0), radius * 1.35, time * 2.4, Math.PI * 0.7, 0xE0 << 24 | base, 3.0F);
      ring(feet.add(0.0, 0.03, 0.0), radius * 1.35, time * 2.4 + Math.PI, Math.PI * 0.7, 0xE0 << 24 | base, 3.0F);
      Vec3d top = feet.add(0.0, height + 0.55 + 0.08 * Math.sin(time * 4.0), 0.0);
      for (int i = 0; i < 4; i++) {
         double a = time * 2.0 + i * Math.PI / 2.0, b = a + Math.PI / 2.0;
         Vec3d one = top.add(Math.cos(a) * 0.16, 0.0, Math.sin(a) * 0.16);
         Vec3d two = top.add(Math.cos(b) * 0.16, 0.0, Math.sin(b) * 0.16);
         edge(one, two, 0xFF000000 | base, 2.0F);
         edge(one, top.add(0.0, 0.24, 0.0), 0xFF000000 | base, 2.0F);
         edge(one, top.add(0.0, -0.24, 0.0), 0xFF000000 | base, 2.0F);
      }
   }

   private void ring(Vec3d center, double radius, double start, double length, int color, float width) {
      Vec3d previous = center.add(Math.cos(start) * radius, 0.0, Math.sin(start) * radius);
      for (int i = 1; i <= 24; i++) {
         double angle = start + length * i / 24.0;
         Vec3d next = center.add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
         edge(previous, next, color, width);
         previous = next;
      }
   }

   private void edge(Vec3d from, Vec3d to, int color, float width) {
      Render3D.updateState9(from.x, from.y, from.z, to.x, to.y, to.z, Render3D.computeFloat(width), color, true);
   }
}
