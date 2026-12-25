package cc.mochi;

import cc.mochi.combat.CameraSpring;
import cc.mochi.combat.Combat;
import cc.mochi.event.impl.player.TickEvent;
import cc.mochi.event.impl.render.Render2DEvent;
import cc.mochi.event.impl.render.Render3DEvent;
import dev.koth.combat.Inv;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;

/**
 * Mace combat: aims while you fall, swaps to the best mace and smashes, breaks or drains shields, and can launch you
 * again for a second hit (ReMace). On servers it only attacks mobs and plugin NPCs, never real players.
 */
public class AutoMaceModule extends Module implements AttackInputBlocker {
   private enum Stage { NONE, WIND, EQUIP, JUMP, GLIDE, CLIMB, UNEQUIP, FALL }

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
   private final ChoiceSetting aimStyle = new ChoiceSetting("Aim Style", "Cinematic", "Cinematic", "Snappy");
   private final BooleanSetting aimRising = new BooleanSetting("Aim While Rising", true);
   private final BooleanSetting showTarget = new BooleanSetting("Show Target Ring", true);
   private final ColorSetting ringColor = new ColorSetting("Ring Color", 0x8B6CFF);
   private final CameraSpring spring = new CameraSpring();
   private LivingEntity struck;
   private String status = "";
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
   private final DoubleSetting reTimeout = new DoubleSetting("ReMace Timeout (s)", 2.0, 20.0, 8.0, 1.0);

   private LivingEntity target;
   private int previousSlot = -1;
   private int restoreTicks;
   private int slamTicks = -1;
   private int inRangeTicks;
   private int neededTicks;
   private long lastHit;
   private long lastFrame;
   private Stage stage = Stage.NONE;
   private int stageTicks;
   private int totalTicks;
   private int rockets;
   private int chain;
   private boolean pressedForward;
   private boolean pressedJump;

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
            reMace, reMethod, reDelay, reHeight, climbPitch, maxRockets, rocketDelay, reChain, reTimeout);
   }

   @Override
   public void onDisable() {
      reset();
   }

   @Override
   public boolean shouldBlockAttackInput() {
      // Only while a queued stun slam is running, so manual hits keep working the rest of the time.
      return isEnabled() && slamTicks >= 0;
   }

   private void reset() {
      if (mc.player != null) restoreSlot();
      releaseKeys();
      previousSlot = -1;
      restoreTicks = 0;
      slamTicks = -1;
      stage = Stage.NONE;
      target = null;
      chain = 0;
      CombatActionCoordinator.updateState();
   }

   private void releaseKeys() {
      if (pressedForward) mc.options.forwardKey.setPressed(false);
      if (pressedJump) mc.options.jumpKey.setPressed(false);
      pressedForward = pressedJump = false;
   }

   private void restoreSlot() {
      if (previousSlot >= 0 && swapBack.isOn()) Combat.select(previousSlot);
      previousSlot = -1;
      restoreTicks = 0;
   }

   private void hold(int slot) {
      if (previousSlot < 0) previousSlot = Combat.selected();
      Combat.select(slot);
   }

   private void scheduleRestore() {
      if (swapBackDelay.getValue() < 1.0) restoreSlot();
      else restoreTicks = swapBackDelay.intValue();
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!usable()) {
         if (stage != Stage.NONE || previousSlot >= 0 || target != null) reset();
         return;
      }
      // After a kill, start clean: nothing from the old fight may block the next one.
      if (struck != null && !struck.isAlive() || target != null && !target.isAlive()) {
         if (stage == Stage.EQUIP || stage == Stage.JUMP || stage == Stage.GLIDE || stage == Stage.CLIMB) equipChestplate();
         reset();
         spring.reset();
         struck = null;
         inRangeTicks = 0;
         lastHit = 0L;
      }
      if (restoreTicks > 0 && --restoreTicks == 0) restoreSlot();

      if (slamTicks >= 0) {
         if (slamTicks-- == 0) {
            if (target != null && target.isAlive() && Combat.reach(target) <= hitRange.getValue() + 0.5) smash(1);
            else scheduleRestore();
         }
         return;
      }

      target = findTarget();
      boolean falling = canSmash();
      manualHit();
      if (stage != Stage.NONE) tickReMace();
      if (mc.player.isOnGround() && stage == Stage.NONE) chain = 0;

      if (target == null || !falling) {
         if (stage != Stage.FALL) {
            if (pressedForward) releaseKeys();
            CombatActionCoordinator.updateState();
         }
         inRangeTicks = 0;
         status = pickMace() < 0 ? "No mace in hotbar" : target == null ? "No target" : "Waiting to fall";
         return;
      }
      CombatActionCoordinator.checkCondition2();
      steer();
      if (aimMode.equals("Instant")) Combat.turn(point(target, 1.0F), 360.0F);

      boolean far = Combat.reach(target) > hitRange.getValue();
      status = far ? "Out of reach" : triggered() ? "Ready" : "Check Trigger / Require In Hand";
      if (far || !triggered()) {
         inRangeTicks = 0;
         return;
      }
      if (inRangeTicks++ == 0) {
         int low = (int) DoubleRangeSetting.getLowerValue(reaction);
         int high = (int) DoubleRangeSetting.getUpperValue(reaction);
         neededTicks = ThreadLocalRandom.current().nextInt(low, Math.max(low, high) + 1);
      }
      if (inRangeTicks <= neededTicks || System.currentTimeMillis() - lastHit < cooldown.getValue()) return;
      if (ThreadLocalRandom.current().nextDouble(100.0) >= hitChance.getValue()) {
         lastHit = System.currentTimeMillis();
         return;
      }
      strike();
   }

   private void strike() {
      boolean shielded = target.isBlocking() && (!checkFacing.isOn() || Combat.shieldFacesUs(target));
      if (!shielded || shieldMode.equals("Ignore")) {
         smash(1);
         return;
      }
      if (shieldMode.equals("Shield Drain")) {
         // Blocked smashes keep the fall distance, so every one of them wears the shield down.
         smash(drainHits.intValue());
         return;
      }
      if (!shieldMode.equals("Stun Slam") || ThreadLocalRandom.current().nextDouble(100.0) >= slamChance.getValue()) return;
      int axe = Combat.findAxe();
      if (axe < 0 || pickMace() < 0) return;
      // An axe hit disables the shield at any charge, so the mace can follow immediately.
      hold(axe);
      Combat.attack(target);
      lastHit = System.currentTimeMillis();
      if (slamDelay.getValue() < 1.0) smash(1);
      else slamTicks = slamDelay.intValue() - 1;
   }

   private void smash(int hits) {
      int mace = pickMace();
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

   private boolean canSmash() {
      return !mc.player.isOnGround() && !mc.player.isGliding() && !mc.player.isTouchingWater() && !mc.player.isClimbing()
            && !mc.player.getAbilities().flying && mc.player.getVelocity().y < 0.0
            && mc.player.fallDistance >= minFall.getValue() && pickMace() >= 0;
   }

   private boolean triggered() {
      ItemStack hand = mc.player.getMainHandStack();
      boolean held = switch (requireWeapon.getSelected()) {
         case "Mace" -> hand.isOf(Items.MACE);
         case "Weapon" -> Combat.weapon(hand) || previousSlot >= 0;
         default -> true;
      };
      // During a ReMace dive the hit always goes through.
      if (stage == Stage.FALL) return true;
      if (!held) return false;
      return switch (trigger.getSelected()) {
         case "Crosshair" -> mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() == target;
         case "Hold Attack" -> mc.options.attackKey.isPressed();
         default -> true;
      };
   }

   private boolean usable() {
      return mc.player != null && mc.world != null && mc.interactionManager != null && mc.currentScreen == null
            && mc.player.isAlive() && !mc.player.isSpectator();
   }

   /**
    * On a server, real players are never targets. A player-shaped entity counts as an NPC when it has a version 2
    * UUID (Citizens) or is not shown in the tab list, which is how NPC plugins normally set them up.
    */
   private boolean allowed(LivingEntity living) {
      if (mc.isIntegratedServerRunning() || cc.mochi.combat.Access.operator() || !(living instanceof PlayerEntity)) return true;
      if (living.getUuid().version() == 2) return true;
      var network = mc.getNetworkHandler();
      if (network == null) return false;
      for (var entry : network.getListedPlayerListEntries()) {
         if (entry.getProfile().id().equals(living.getUuid())
               || entry.getProfile().name().equalsIgnoreCase(living.getName().getString())) return false;
      }
      return true;
   }

   private boolean candidate(LivingEntity living) {
      return allowed(living)
            && Combat.valid(living, targets.getSelected(), ignoreFriends.isOn(), ignoreInvisible.isOn())
            && Combat.reach(living) <= Math.max(aimRange.getValue(), hitRange.getValue())
            && (fov.getValue() >= 360.0 || Combat.yawDifference(living) <= fov.getValue() / 2.0)
            && (throughWalls.isOn() || mc.player.canSee(living));
   }

   private LivingEntity findTarget() {
      // Stay on the same one while it is still good, so the camera does not jump between close targets.
      // Switch only when the current one is out of hitting distance.
      if (target != null && target.getEntityWorld() == mc.world && candidate(target)
            && Combat.reach(target) <= hitRange.getValue() + 0.5) return target;
      LivingEntity best = null;
      double bestScore = Double.MAX_VALUE;
      for (Entity entity : mc.world.getEntities()) {
         if (!(entity instanceof LivingEntity living) || !candidate(living)) continue;
         double distance = Combat.reach(living);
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
      } else if (pressedForward) {
         mc.options.forwardKey.setPressed(false);
         pressedForward = false;
      }
   }

   /** Smooth aim runs every frame: fast while far from the target, easing in as it arrives. */
   @EventHandler
   private void onRender(Render2DEvent event) {
      long now = System.nanoTime();
      float seconds = Math.min(0.1F, (now - lastFrame) / 1.0E9F);
      lastFrame = now;
      if (!aimMode.equals("Smooth") || target == null || !target.isAlive() || !usable() || !aiming()) {
         spring.reset();
         return;
      }
      Vec3d point = point(target, mc.getRenderTickCounter().getTickProgress(true));
      if (aimStyle.equals("Cinematic")) {
         spring.aim(point, smoothness.floatValue(), aimSpeed.floatValue(), true);
         return;
      }
      float[] to = Combat.rotationTo(point);
      double dx = point.x - mc.player.getX(), dz = point.z - mc.player.getZ();
      float yaw = dx * dx + dz * dz < 0.16 ? 0.0F : MathHelper.wrapDegrees(to[0] - mc.player.getYaw());
      float pitch = to[1] - mc.player.getPitch();
      float distance = (float) Math.sqrt(yaw * yaw + pitch * pitch);
      if (distance < 0.05F) return;
      float eased = distance * (1.0F - (float) Math.exp(-seconds * 60.0F / smoothness.floatValue()));
      float part = Math.min(eased, aimSpeed.floatValue() * seconds) / distance;
      mc.player.changeLookDirection(yaw * part / 0.15, pitch * part / 0.15);
   }

   private boolean aiming() {
      if (stage == Stage.FALL) return true;
      return !mc.player.isOnGround() && !mc.player.isGliding() && pickMace() >= 0
            && (aimRising.isOn() || mc.player.getVelocity().y < 0.0);
   }

   /** Twin spinning rings, a sweeping scan ring and a diamond over the target; white once it is in reach. */
   @EventHandler
   private void onRenderWorld(Render3DEvent event) {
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

   /** Short text for the Mace HUD: why it is or is not attacking. */
   public String status() {
      return status;
   }

   // ---- ReMace ------------------------------------------------------------------------------

   /** A hit you do yourself with the mace also starts ReMace. */
   private void manualHit() {
      if (stage != Stage.NONE && stage != Stage.FALL) return;
      if (reMace.isOn() && target != null && mc.options.attackKey.isPressed() && mc.player.getMainHandStack().isOf(Items.MACE)
            && mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() == target
            && System.currentTimeMillis() - lastHit > 500L) {
         lastHit = System.currentTimeMillis();
         startReMace();
      }
   }

   private void startReMace() {
      if (!reMace.isOn() || chain >= reChain.intValue()) {
         stage = Stage.NONE;
         releaseKeys();
         return;
      }
      chain++;
      releaseKeys();
      stageTicks = totalTicks = rockets = 0;
      int mace = pickMace();
      boolean burst = mace >= 0 && Inv.level(mc.player.getInventory().getStack(mace), Enchantments.WIND_BURST) > 0;
      boolean elytra = Combat.find(Items.FIREWORK_ROCKET) >= 0
            && (mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA) || Combat.screenSlot(Items.ELYTRA) >= 0);
      String method = reMethod.getSelected();
      if (method.equals("Auto")) method = burst ? "Wind Burst" : elytra ? "Elytra" : "Wind Charge";
      stage = switch (method) {
         case "Wind Burst" -> Stage.FALL;
         case "Elytra" -> elytra ? Stage.EQUIP : Stage.NONE;
         default -> Combat.find(Items.WIND_CHARGE) >= 0 ? Stage.WIND : Stage.NONE;
      };
   }

   private void next(Stage following) {
      stage = following;
      stageTicks = 0;
   }

   private void jump(boolean pressed) {
      mc.options.jumpKey.setPressed(pressed);
      pressedJump = pressed;
   }

   private void tickReMace() {
      stageTicks++;
      if (++totalTicks > reTimeout.getValue() * 20.0) {
         if (stage == Stage.GLIDE || stage == Stage.CLIMB) equipChestplate();
         releaseKeys();
         stage = Stage.NONE;
         return;
      }
      switch (stage) {
         case WIND -> {
            if (stageTicks <= reDelay.intValue()) return;
            if (mc.player.isOnGround()) mc.player.jump();
            Combat.useItem(Items.WIND_CHARGE, 90.0F);
            next(Stage.FALL);
         }
         case EQUIP -> {
            if (stageTicks <= reDelay.intValue()) return;
            if (!mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA)
                  && !Combat.equipChest(Combat.screenSlot(Items.ELYTRA))) {
               stage = Stage.NONE;
               return;
            }
            next(Stage.JUMP);
         }
         case JUMP -> {
            if (mc.player.isOnGround()) {
               jump(true);
            } else {
               jump(false);
               next(Stage.GLIDE);
            }
         }
         case GLIDE -> {
            if (mc.player.isGliding()) {
               jump(false);
               next(Stage.CLIMB);
            } else if (stageTicks > 15) {
               equipChestplate();
               releaseKeys();
               stage = Stage.NONE;
            } else {
               jump(stageTicks % 2 == 0);
            }
         }
         case CLIMB -> {
            mc.player.setPitch(-climbPitch.floatValue());
            boolean high = target != null && mc.player.getY() - target.getY() >= reHeight.getValue();
            boolean stalled = rockets >= maxRockets.intValue() && stageTicks > 8 && mc.player.getVelocity().y < 0.05;
            if (high || stalled || !mc.player.isGliding()) {
               next(Stage.UNEQUIP);
            } else if (rockets < maxRockets.intValue() && (rockets == 0 || stageTicks >= rocketDelay.intValue())) {
               Combat.useItem(Items.FIREWORK_ROCKET, -climbPitch.floatValue());
               rockets++;
               stageTicks = 1;
            }
         }
         case UNEQUIP -> {
            equipChestplate();
            next(Stage.FALL);
         }
         case FALL -> {
            if (mc.player.isOnGround() && stageTicks > 12) {
               releaseKeys();
               stage = Stage.NONE;
            }
         }
         default -> {}
      }
   }

   /** Takes the elytra off (mace damage needs a normal fall). */
   private void equipChestplate() {
      if (!mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA)) return;
      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = mc.player.getInventory().getStack(slot);
         if (stack.isIn(ItemTags.CHEST_ARMOR) && !stack.isOf(Items.ELYTRA)) {
            Combat.equipChest(slot < 9 ? 36 + slot : slot);
            return;
         }
      }
      int empty = mc.player.getInventory().getEmptySlot();
      if (empty >= 0) Combat.equipChest(empty < 9 ? 36 + empty : empty);
   }
}
