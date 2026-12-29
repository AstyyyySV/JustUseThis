package cc.jtu;

import cc.jtu.combat.AimController;
import cc.jtu.combat.Combat;
import cc.jtu.combat.MaceLauncher;
import cc.jtu.combat.SilentRotation;
import cc.jtu.event.impl.player.TickEvent;
import cc.jtu.event.impl.render.Render2DEvent;
import cc.jtu.event.impl.render.Render3DEvent;
import dev.koth.combat.Inv;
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
 * Mace combat. While you fall it aims (silently by default), swaps to the best mace and smashes; deals with shields
 * (stun slam, drain or wait) and can send you back up for another hit (ReMace).
 */
public class AutoMaceModule extends Module implements AttackInputBlocker {
   // Targets
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players + Mobs", "Players", "Players + Mobs", "All");
   private final ChoiceSetting priority = new ChoiceSetting("Priority", "Nearest", "Nearest", "Angle", "Health");
   private final DoubleSetting aimRange = new DoubleSetting("Aim Range", 3.0, 24.0, 10.0, 0.5);
   private final DoubleSetting hitRange = new DoubleSetting("Hit Range", 2.5, 3.0, 3.0, 0.1);
   private final DoubleSetting fov = new DoubleSetting("FOV", 10.0, 360.0, 360.0, 5.0);
   private final BooleanSetting throughWalls = new BooleanSetting("Through Walls", false);
   private final BooleanSetting ignoreFriends = new BooleanSetting("Ignore Friends", true);
   private final BooleanSetting ignoreInvisible = new BooleanSetting("Ignore Invisible", false);
   // Trigger
   private final ChoiceSetting trigger = new ChoiceSetting("Trigger", "Automatic", "Automatic", "Crosshair", "Hold Attack");
   private final ChoiceSetting requireWeapon = new ChoiceSetting("Require In Hand", "Weapon", "Anything", "Weapon", "Mace");
   private final DoubleSetting minHeight = new DoubleSetting("Min Height Above Target", 1.0, 10.0, 3.0, 0.5);
   private final DoubleSetting minFall = new DoubleSetting("Min Fall Distance", 1.5, 10.0, 1.6, 0.1);
   private final DoubleSetting cooldown = new DoubleSetting("Cooldown (ms)", 0.0, 2000.0, 200.0, 10.0);
   // Aim
   private final ChoiceSetting aimMode = new ChoiceSetting("Aim Mode", "Silent", "Silent", "Smooth", "Instant");
   private final DoubleSetting aimSpeed = new DoubleSetting("Aim Speed (deg/s)", 180.0, 3600.0, 1200.0, 60.0);
   private final ChoiceSetting aimStyle = new ChoiceSetting("Aim Style", "Clean", AimController.STYLES);
   private final DoubleSetting smoothness = new DoubleSetting("Smoothness", 1.0, 10.0, 4.0, 0.5);
   private final ChoiceSetting aimPoint = new ChoiceSetting("Aim Point", "Body", "Head", "Body", "Feet");
   private final DoubleSetting predict = new DoubleSetting("Predict (ticks)", 0.0, 10.0, 2.0, 0.5);
   private final BooleanSetting airSteer = new BooleanSetting("Air Steering", true);
   private final BooleanSetting showTarget = new BooleanSetting("Show Target Ring", true);
   private final ColorSetting ringColor = new ColorSetting("Ring Color", 0xF4F4F2);
   // Mace
   private final ChoiceSetting maceChoice = new ChoiceSetting("Mace Choice", "Auto", "Auto", "Density", "Breach", "First");
   private final DoubleSetting densityHeight = new DoubleSetting("Density Height", 1.0, 30.0, 7.0, 0.5);
   private final BooleanSetting swapBack = new BooleanSetting("Swap Back", true);
   // Shield
   private final ChoiceSetting shieldMode = new ChoiceSetting("Shield", "Stun Slam", "Stun Slam", "Shield Drain", "Wait", "Ignore");
   private final BooleanSetting checkFacing = new BooleanSetting("Shield Facing Check", true);
   private final DoubleSetting slamDelay = new DoubleSetting("Stun Slam Delay (ticks)", 0.0, 4.0, 1.0, 1.0);
   private final DoubleSetting slamRetries = new DoubleSetting("Stun Slam Retries", 0.0, 4.0, 2.0, 1.0);
   private final DoubleSetting drainHits = new DoubleSetting("Drain Hits Per Tick", 1.0, 20.0, 5.0, 1.0);
   // ReMace
   private final BooleanSetting reMace = new BooleanSetting("ReMace", true);
   private final ChoiceSetting reMethod = new ChoiceSetting("ReMace Method", "Auto", "Auto", "Elytra", "Wind Charge", "Wind Burst");
   private final ChoiceSetting reStyle = new ChoiceSetting("Elytra Style", "Dive", "Dive", "Drop");
   private final DoubleSetting reHeight = new DoubleSetting("ReMace Height", 4.0, 60.0, 12.0, 1.0);
   private final DoubleSetting climbPitch = new DoubleSetting("ReMace Climb Angle", 45.0, 90.0, 84.0, 1.0);
   private final DoubleSetting maxRockets = new DoubleSetting("ReMace Max Rockets", 1.0, 6.0, 2.0, 1.0);
   private final DoubleSetting rocketDelay = new DoubleSetting("Rocket Delay (ticks)", 4.0, 40.0, 8.0, 1.0);
   private final DoubleSetting reChain = new DoubleSetting("ReMace Max Chain", 1.0, 50.0, 10.0, 1.0);
   private final DoubleSetting reTimeout = new DoubleSetting("ReMace Time Limit (s)", 3.0, 20.0, 10.0, 1.0);
   private final BooleanSetting diveBoost = new BooleanSetting("Dive Rocket Boost", true);
   private final BooleanSetting glideAssist = new BooleanSetting("Elytra Dive Assist", true);
   // Other
   private final BooleanSetting counter = new BooleanSetting("Counter When Hit", false);
   private final BooleanSetting crystalSafety = new BooleanSetting("Crystal Safety (Breach)", true);

   private final AimController spring = new AimController();
   private final MaceLauncher launcher = new MaceLauncher();

   private LivingEntity target;
   /** The target this jump or fall has been high enough over; cleared on landing. */
   private LivingEntity armed;
   private LivingEntity counterTarget;
   private int counterTicks;
   private int lastHurt;
   // Stun slam: ticks until the mace follows the axe, then ticks to see whether it landed.
   private int stunTicks = -1;
   private int verifyTicks = -1;
   private int retries;
   private float healthBefore;
   private int previousSlot = -1;
   private int restoreTicks;
   private long lastHit;
   private int chain;
   private boolean pressedForward;
   private String status = "";

   public AutoMaceModule() {
      super("Auto Mace", "Silent aim, stun slam, shield drain and ReMace (your world, OP or NPC-only servers).",
            ModuleCategory.COMBAT);
      addSettings(targets, priority, aimRange, hitRange, fov, throughWalls, ignoreFriends, ignoreInvisible,
            trigger, requireWeapon, minHeight, minFall, cooldown,
            aimMode, aimSpeed, aimStyle, smoothness, aimPoint, predict, airSteer, showTarget, ringColor,
            maceChoice, densityHeight, swapBack,
            shieldMode, checkFacing, slamDelay, slamRetries, drainHits,
            reMace, reMethod, reStyle, reHeight, climbPitch, maxRockets, rocketDelay, reChain, reTimeout, diveBoost,
            glideAssist, counter, crystalSafety);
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
      // Only while a stun slam is running, so manual hits keep working the rest of the time.
      return isEnabled() && stunTicks >= 0 && cc.jtu.combat.Access.allowed();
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
      SilentRotation.clear();
      releaseForward();
      spring.reset();
      target = armed = counterTarget = null;
      stunTicks = verifyTicks = -1;
      retries = restoreTicks = counterTicks = chain = 0;
      previousSlot = -1;
      lastHit = 0L;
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
      if (!usable()) {
         if (launcher.active() || previousSlot >= 0 || target != null) reset();
         status = "";
         return;
      }
      if (gone(target) || gone(launcher.chase())) reset();
      if (restoreTicks > 0 && --restoreTicks == 0 && stunTicks < 0 && verifyTicks < 0) restoreSlot();
      if (mc.player.isOnGround() && !launcher.active()) chain = 0;

      // While ReMace or a stun slam is running it stays on the same opponent.
      boolean locked = launcher.active() || stunTicks >= 0 || verifyTicks >= 0;
      if (!locked || target == null) target = launcher.active() ? launcher.chase() : findTarget();
      watchForHits();
      if (counterTarget != null && !locked) target = counterTarget;
      updateArmed();

      launcher.tick(options());
      glideDive();
      aimTick();

      if (stunTicks >= 0) {
         followStun();
         return;
      }
      if (verifyTicks >= 0) {
         verify();
         return;
      }
      if (launcher.justSwapped()) {
         status = "Elytra off, striking";
         return;
      }
      if (launcher.active() && !launcher.falling()) {
         releaseForward();
         status = launcher.describe();
         return;
      }
      if (target == null || !canSmash()) {
         if (!launcher.falling()) {
            releaseForward();
            CombatActionCoordinator.updateState();
         }
         if (pickMace() < 0) status = "No mace in hotbar";
         else if (target == null) status = "No target nearby";
         else status = armed == target ? "Locked, fall to smash" : "Get " + minHeight.getValue() + " blocks above";
         return;
      }
      CombatActionCoordinator.checkCondition2();
      steer();
      if (Combat.reach(target) > hitRange.getValue()) {
         status = "Out of reach";
         return;
      }
      if (!triggered()) {
         status = "Waiting for Trigger / Require In Hand";
         return;
      }
      if (System.currentTimeMillis() - lastHit < cooldown.getValue()) return;
      retries = slamRetries.intValue();
      strike();
   }

   private MaceLauncher.Options options() {
      return new MaceLauncher.Options(reHeight.getValue(), climbPitch.floatValue(), maxRockets.intValue(),
            rocketDelay.intValue(), (int) (reTimeout.getValue() * 20.0), diveBoost.isOn(), hitRange.getValue());
   }

   private boolean gone(LivingEntity entity) {
      return entity != null && (!entity.isAlive() || mc.world.getEntityById(entity.getId()) != entity);
   }

   private boolean usable() {
      if (!cc.jtu.combat.Access.allowed()) return false;
      return mc.player != null && mc.world != null && mc.interactionManager != null && mc.currentScreen == null
            && mc.player.isAlive() && !mc.player.isSpectator();
   }

   // ---- Attack ------------------------------------------------------------------------------

   private boolean shielded() {
      return target.isBlocking() && (!checkFacing.isOn() || Combat.shieldFacesUs(target));
   }

   private void strike() {
      if (!shielded() || shieldMode.equals("Ignore")) {
         if (smash(1)) startReMace();
         return;
      }
      switch (shieldMode.getSelected()) {
         case "Shield Drain" -> {
            // Blocked smashes keep the fall distance, so every one of them wears the shield down.
            smash(drainHits.intValue());
            lastHit = 0L;
            status = "Draining shield";
         }
         case "Stun Slam" -> axeHit();
         default -> {
            status = "Waiting for the shield to drop";
            // About to land with the shield still up: go back up instead of wasting the dive.
            if (reMace.isOn() && groundClose()) startReMace();
         }
      }
   }

   /** The axe disables the shield at any charge; the mace follows after the delay. */
   private void axeHit() {
      int axe = Combat.findAxe();
      if (axe < 0) {
         status = "Shield up and no axe in hotbar";
         return;
      }
      hold(axe);
      healthBefore = target.getHealth() + target.getAbsorptionAmount();
      Combat.attack(target);
      lastHit = System.currentTimeMillis();
      status = "Stun slam";
      stunTicks = slamDelay.intValue();
      if (stunTicks == 0) followStun();
   }

   private void followStun() {
      if (stunTicks > 0) {
         stunTicks--;
         return;
      }
      stunTicks = -1;
      if (target == null || mc.player.isOnGround()) {
         scheduleRestore();
         return;
      }
      // The server allows a little more than the client reach, and a falling player moves fast.
      if (Combat.reach(target) > hitRange.getValue() + 0.75 || !smash(1)) {
         scheduleRestore();
         return;
      }
      verifyTicks = 4;
   }

   /** Did the mace land? If the shield is still up, break it again while there is still height. */
   private void verify() {
      boolean landed = target != null
            && (target.hurtTime > 0 || target.getHealth() + target.getAbsorptionAmount() < healthBefore);
      if (landed) {
         verifyTicks = -1;
         scheduleRestore();
         startReMace();
         return;
      }
      if (--verifyTicks >= 0) return;
      if (target != null && retries > 0 && !mc.player.isOnGround() && Combat.reach(target) <= hitRange.getValue()) {
         retries--;
         if (shielded()) axeHit();
         else if (smash(1)) verifyTicks = 4;
         return;
      }
      status = "Stun slam missed";
      scheduleRestore();
      if (reMace.isOn() && groundClose()) startReMace();
   }

   private boolean smash(int hits) {
      int mace = crystalRisk() ? breachSlot() : pickMace();
      if (mace < 0 || target == null) {
         scheduleRestore();
         return false;
      }
      hold(mace);
      for (int i = 0; i < hits; i++) Combat.attack(target);
      lastHit = System.currentTimeMillis();
      scheduleRestore();
      return true;
   }

   private void startReMace() {
      if (!reMace.isOn() || target == null || chain >= reChain.intValue()) {
         launcher.abort();
         return;
      }
      chain++;
      int mace = pickMace();
      boolean burst = mace >= 0 && Inv.level(mc.player.getInventory().getStack(mace), Enchantments.WIND_BURST) > 0;
      releaseForward();
      stunTicks = verifyTicks = -1;
      launcher.start(target, reMethod.getSelected(), reStyle.getSelected(), burst);
      // Already in the air: put the elytra on in this same tick, right behind the hit.
      if (launcher.active() && !mc.player.isOnGround()) {
         launcher.tick(options());
         aimTick();
      }
      status = launcher.active() ? "ReMace" : "ReMace: needs elytra + rockets or wind charges";
   }

   private boolean groundClose() {
      BlockPos feet = mc.player.getBlockPos();
      for (int down = 1; down <= 3; down++) {
         if (!mc.world.getBlockState(feet.down(down)).getCollisionShape(mc.world, feet.down(down)).isEmpty()) return true;
      }
      return false;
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
               || Combat.reach(living) > 40.0 || !mc.player.canSee(living)) continue;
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
      restoreTicks = 2;
   }

   private void restoreSlot() {
      if (previousSlot >= 0 && swapBack.isOn()) Combat.select(previousSlot);
      previousSlot = -1;
      restoreTicks = 0;
   }

   // ---- Conditions --------------------------------------------------------------------------

   /** Being hit: remember who did it, so even a small hop counts against them. */
   private void watchForHits() {
      int hurt = mc.player.hurtTime;
      if (counter.isOn() && hurt > lastHurt && pickMace() >= 0 && !launcher.active()) {
         var source = mc.player.getRecentDamageSource();
         if (source != null && source.getAttacker() instanceof LivingEntity by && by != mc.player && reject(by) == null) {
            counterTarget = by;
            counterTicks = 40;
            if (mc.player.isOnGround() && Combat.reach(by) <= 4.5) mc.player.jump();
         }
      }
      lastHurt = hurt;
      if (counterTicks > 0) counterTicks--;
      if (counterTicks == 0 || gone(counterTarget)) counterTarget = null;
   }

   /** Carrying crystals, high above someone with no obsidian around: a long density smash leaves you open. */
   private boolean crystalRisk() {
      if (!crystalSafety.isOn() || target == null || Combat.find(Items.END_CRYSTAL) < 0
            || mc.player.fallDistance < 5.0 || breachSlot() < 0) return false;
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

   /** The height is checked once per fall and then remembered: in reach you are already lower than that. */
   private void updateArmed() {
      if (mc.player.isOnGround() || armed != target && stunTicks < 0) armed = null;
      if (target != null && !mc.player.isOnGround() && mc.player.getY() - target.getY() >= minHeight.getValue()) armed = target;
   }

   private boolean canSmash() {
      if (!launcher.falling() && armed != target && !(counterTarget != null && counterTarget == target)) return false;
      return !mc.player.isOnGround() && !(mc.player.isGliding() && MaceLauncher.wearingElytra()) && !mc.player.isTouchingWater()
            && !mc.player.isClimbing() && !mc.player.getAbilities().flying && mc.player.getVelocity().y < 0.0
            && mc.player.fallDistance >= (counterTarget != null ? 0.6 : minFall.getValue()) && pickMace() >= 0;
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

   /** Null when it can be attacked, otherwise the reason. */
   private String reject(LivingEntity living) {
      if (!allowed(living)) return "listed player, needs /op";
      if (living instanceof PlayerEntity player && (player.isCreative() || player.isSpectator())) return "creative/spectator";
      if (!Combat.valid(living, targets.getSelected(), ignoreFriends.isOn(), ignoreInvisible.isOn())) return "filtered";
      if (Combat.reach(living) > Math.max(aimRange.getValue(), hitRange.getValue())) return "too far";
      if (fov.getValue() < 360.0 && Combat.yawDifference(living) > fov.getValue() / 2.0) return "outside FOV";
      if (!throughWalls.isOn() && !mc.player.canSee(living)) return "behind a wall";
      return null;
   }

   private LivingEntity findTarget() {
      // Stay on the same one while it is in reach, so it does not jump between close targets.
      if (target != null && !gone(target) && reject(target) == null && Combat.reach(target) <= hitRange.getValue() + 0.5) {
         return target;
      }
      LivingEntity best = null;
      double bestScore = Double.MAX_VALUE;
      for (Entity entity : mc.world.getEntities()) {
         if (!(entity instanceof LivingEntity living) || living == mc.player || living instanceof ArmorStandEntity
               || !living.isAlive() || reject(living) != null) continue;
         double score = switch (priority.getSelected()) {
            case "Angle" -> Combat.yawDifference(living);
            case "Health" -> living.getHealth() + living.getAbsorptionAmount();
            default -> Combat.reach(living);
         };
         if (score < bestScore) {
            bestScore = score;
            best = living;
         }
      }
      return best;
   }

   // ---- Aim ---------------------------------------------------------------------------------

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

   private boolean aiming() {
      if (launcher.falling() || stunTicks >= 0 || verifyTicks >= 0) return true;
      if (launcher.active()) return false;
      // Never turn while standing.
      if (mc.player.isOnGround() || mc.player.isGliding() || pickMace() < 0) return false;
      return armed == target || counterTarget != null && counterTarget == target;
   }

   /** Once per tick: the launcher's heading and the silent or instant aim. */
   private void aimTick() {
      boolean silent = aimMode.equals("Silent");
      float yaw, pitch;
      if (launcher.steering()) {
         yaw = launcher.yaw();
         pitch = launcher.pitch();
      } else if (target != null && aiming() && !aimMode.equals("Smooth")) {
         float[] to = Combat.rotationTo(point(target, 1.0F));
         yaw = to[0];
         pitch = to[1];
      } else {
         return;
      }
      float step = aimSpeed.floatValue() / 20.0F;
      if (silent) {
         // Eased turn: a share of what is left each tick, so it starts quick and settles without a snap.
         float share = 2.0F / (smoothness.floatValue() + 1.0F);
         float fromYaw = SilentRotation.yaw(), fromPitch = SilentRotation.pitch();
         SilentRotation.set(fromYaw + MathHelper.clamp(MathHelper.wrapDegrees(yaw - fromYaw) * share, -step, step),
               fromPitch + MathHelper.clamp((pitch - fromPitch) * share, -step, step));
      } else if (launcher.steering() || aimMode.equals("Instant")) {
         float current = mc.player.getYaw();
         mc.player.setYaw(current + MathHelper.clamp(MathHelper.wrapDegrees(yaw - current), -step, step));
         mc.player.setPitch(MathHelper.clamp(pitch, -90.0F, 90.0F));
      }
   }

   private void steer() {
      if (!airSteer.isOn() || target == null) {
         releaseForward();
         return;
      }
      double dx = target.getX() - mc.player.getX(), dz = target.getZ() - mc.player.getZ();
      float angle = Math.abs(MathHelper.wrapDegrees(Combat.rotationTo(target.getEntityPos())[0] - SilentRotation.yaw()));
      // Two thresholds, so the key does not flicker.
      if (dx * dx + dz * dz > (pressedForward ? 0.5 : 1.2) && angle < (pressedForward ? 60.0F : 35.0F)) {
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

   /** Smooth aim runs every frame. */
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
