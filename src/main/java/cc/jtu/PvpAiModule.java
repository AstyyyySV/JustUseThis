package cc.jtu;

import cc.jtu.combat.Access;
import cc.jtu.combat.AimController;
import cc.jtu.combat.AttackTimer;
import cc.jtu.combat.AutoCritModule;
import cc.jtu.combat.Combat;
import cc.jtu.combat.CombatTracker;
import cc.jtu.combat.Keys;
import cc.jtu.combat.Move;
import cc.jtu.combat.PearlHunter;
import cc.jtu.combat.ShieldRoutine;
import cc.jtu.combat.SmartShieldModule;
import cc.jtu.combat.StrafeEngine;
import cc.jtu.combat.TargetPicker;
import cc.jtu.combat.WTapModule;
import cc.jtu.event.impl.player.TickEvent;
import cc.jtu.event.impl.render.Render2DEvent;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * A rule based PvP player for your world and your bots: it reads the hotbar to know the game mode, moves, strafes,
 * aims and attacks, and switches the mace and crystal modules on when the situation calls for them.
 */
public final class PvpAiModule extends Module {
   /** What the AI has decided to do right now. */
   private enum Stance { PRESS, TRADE, DEFEND, RETREAT, FINISH }

   private final ChoiceSetting mode = new ChoiceSetting("Mode", "Auto", "Auto", "Aggressive", "Balanced", "Defensive");
   private final BooleanSetting swordStart = new BooleanSetting("Only When Holding Sword", false);
   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players", "Players", "Players + Mobs");
   private final DoubleSetting range = new DoubleSetting("Target Range", 4.0, 48.0, 24.0, 1.0);
   private final ChoiceSetting priority = new ChoiceSetting("Target Priority", "Smart", TargetPicker.PRIORITIES);
   private final ChoiceSetting listMode = new ChoiceSetting("Player List", "Off", "Off", "Only Listed", "Ignore Listed");
   private final StringSetting names = new StringSetting("Listed Names (a,b)", "");
   private final DoubleSetting switchDelay = new DoubleSetting("Target Switch Delay (ticks)", 0.0, 60.0, 15.0, 1.0);
   private final ChoiceSetting weapon = new ChoiceSetting("Prefer Weapon", "Smart", "Smart", "Sword", "Axe");
   private final ChoiceSetting style = new ChoiceSetting("Aim Style", "Cinematic", AimController.STYLES);
   private final DoubleSetting speed = new DoubleSetting("Aim Speed (deg/s)", 90.0, 1440.0, 700.0, 10.0);
   private final DoubleSetting smoothness = new DoubleSetting("Aim Smoothness", 1.0, 10.0, 2.5, 0.5);
   private final BooleanSetting smartAim = new BooleanSetting("Smart Aim Point", true);
   private final DoubleSetting reach = new DoubleSetting("Attack Reach", 2.5, 3.0, 3.0, 0.05);
   private final DoubleSetting cps = new DoubleSetting("CPS Limit", 1.0, 20.0, 14.0, 1.0);
   private final BooleanSetting movement = new BooleanSetting("Control Movement", true);
   private final BooleanSetting strafe = new BooleanSetting("Strafe", true);
   private final ChoiceSetting strafeMode = new ChoiceSetting("Strafe Mode", "Adaptive", StrafeEngine.MODES);
   private final ChoiceSetting tapMode = new ChoiceSetting("Sprint Reset", "Adaptive", "Adaptive", "W Tap", "S Tap", "Shift Tap", "Off");
   private final BooleanSetting hitSelect = new BooleanSetting("Hit Select", true);
   private final BooleanSetting crits = new BooleanSetting("Jump Criticals", true);
   private final BooleanSetting comboAware = new BooleanSetting("Combo Detector", true);
   private final ChoiceSetting shield = new ChoiceSetting("Shield Usage", "Smart", "Smart", "Always (100%)", "Sometimes (50%)", "Rare (10%)", "Never");
   private final BooleanSetting heal = new BooleanSetting("Eat Food", true);
   private final BooleanSetting breakShields = new BooleanSetting("Break Shields With Axe", true);
   private final BooleanSetting useModules = new BooleanSetting("Use Mace And Crystal Modules", true);
   private final BooleanSetting windCharges = new BooleanSetting("Use Wind Charges", true);
   private final BooleanSetting pearls = new BooleanSetting("Use Ender Pearls", true);
   private final BooleanSetting pearlHunt = new BooleanSetting("Pearl Hunting", true);
   private final DoubleSetting pearlDistance = new DoubleSetting("Pearl Distance", 10.0, 40.0, 14.0, 1.0);
   private final BooleanSetting hud = new BooleanSetting("Show HUD", true);

   private final AimController aim = new AimController();
   private final StrafeEngine engine = new StrafeEngine();
   private final StrafeEngine.Config config = new StrafeEngine.Config();
   private final TargetPicker picker = new TargetPicker();
   private final AttackTimer timer = new AttackTimer();
   private final ShieldRoutine guard = new ShieldRoutine();
   private final PearlHunter hunter = new PearlHunter();
   private final List<Module> enabledByAi = new ArrayList<>();
   private final List<Module> pausedByAi = new ArrayList<>();
   private final List<KeyBinding> pressed = new ArrayList<>();

   private LivingEntity target;
   private Stance stance = Stance.TRADE;
   private Vec3d lookAt;
   private boolean aiming;
   private boolean launching;
   private boolean engaged;
   private int windWait;
   private int pearlWait;
   private int eatTicks;
   private int eatSlot = -1;
   private int eatCount;
   private int counterTicks;
   private int retreatTicks;
   private int lastHurt;
   private int ownSlot = -1;
   private String kit = "";
   private String action = "";
   private String reason = "";

   public PvpAiModule() {
      super("PvP AI", "Reads the fight and plays it: sword, mace and crystal.", ModuleCategory.COMBAT);
      addSettings(mode, swordStart, targets, range, priority, listMode, names, switchDelay, weapon, style, speed, smoothness,
            smartAim, reach, cps, movement, strafe, strafeMode, tapMode, hitSelect, crits, comboAware, shield, heal,
            breakShields, useModules, windCharges, pearls, pearlHunt, pearlDistance, hud);
   }

   @Override
   public void onEnable() {
      lastHurt = 0;
      ownSlot = -1;
      engaged = false;
      // These would fight the AI over the camera, the clicks and the movement keys.
      for (String name : new String[] {"Aim Assist", "Trigger Bot", "Strafe", "W Tap", "Auto Clicker", "Auto Crit",
            "Smart Shield", "Auto Weapon"}) pause(name);
   }

   @Override
   public void onDisable() {
      stopAll();
      for (Module module : pausedByAi) module.setEnabled(true);
      pausedByAi.clear();
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Access.allowed() || !Combat.ready()) {
         stopAll();
         return;
      }
      if (swordStart.isOn()) {
         // A slot the AI did not choose was chosen by you: it decides whether the AI keeps playing.
         if (Combat.selected() != ownSlot) engaged = Combat.holdingSword();
         ownSlot = Combat.selected();
         if (!engaged) {
            stopAll();
            action = "Hold a sword to start";
            return;
         }
      }
      think();
      ownSlot = Combat.selected();
   }

   private void think() {
      int hurt = mc.player.hurtTime;
      if (hurt > lastHurt) counterTicks = 30;
      else if (counterTicks > 0) counterTicks--;
      lastHurt = hurt;
      if (retreatTicks > 0) retreatTicks--;
      if (windWait > 0) windWait--;
      if (pearlWait > 0) pearlWait--;

      picker.list(listMode.getSelected(), names.getValue3());
      target = picker.pick(targets.getSelected(), range.getValue(), priority.getSelected(), (int) switchDelay.getValue());
      release();
      lookAt = null;
      if (target == null) {
         stopAll();
         action = "No target";
         return;
      }
      int sword = Combat.findSword();
      int axe = Combat.findAxe();
      boolean mace = Combat.find(Items.MACE) >= 0;
      boolean crystals = Combat.find(Items.END_CRYSTAL) >= 0 && Combat.find(Items.OBSIDIAN) >= 0;
      kit = crystals ? mace ? "Crystal + Mace" : "Crystal" : mace ? "Mace" : sword >= 0 ? "Sword" : axe >= 0 ? "Axe" : "Fists";
      decide();

      double distance = Combat.reach(target);
      boolean userMoving = Keys.held(mc.options.forwardKey) || Keys.held(mc.options.backKey)
            || Keys.held(mc.options.leftKey) || Keys.held(mc.options.rightKey);
      boolean move = movement.isOn() && !userMoving;

      // Mace phase: a fall onto the target belongs to Auto Mace.
      boolean diving = mace && !mc.player.isOnGround() && !mc.player.isGliding()
            && (mc.player.fallDistance > 2.0 || mc.player.getY() - target.getY() > 3.0);
      // Crystal phase: close enough, with obsidian down or room to put it.
      boolean crystalPhase = !diving && crystals && distance <= 5.0 && (obsidianNear() || stance == Stance.FINISH);
      if (useModules.isOn()) {
         // Stays on while you stand near them so it can counter a hit.
         module("Auto Mace", mace && (diving || counterTicks > 0));
         module("Auto Crystal", crystalPhase);
         AutoCrystalModule.aiDriven = crystalPhase;
      }
      // In the air after a hit, the camera and the clicks belong to the Auto Mace counter.
      boolean countering = useModules.isOn() && mace && counterTicks > 0 && !mc.player.isOnGround();
      aiming = !(useModules.isOn() && (diving || crystalPhase || countering));
      if (diving) {
         action = "Mace dive";
         if (move && distance > 1.0) press(mc.options.forwardKey);
         return;
      }
      if (countering) {
         action = "Mace counter";
         return;
      }
      // The wind charge goes under your feet on the tick after the jump.
      if (launching) {
         launching = false;
         if (Combat.useItem(Items.WIND_CHARGE, 90.0F)) action = "Wind charge jump";
         return;
      }
      if (heal.isOn() && eat(distance, move)) {
         guard.reset();
         return;
      }
      if (windCharges.isOn() && mace && windLaunch(distance)) return;
      if (pearlHunt.isOn() && hunt(move)) return;
      if (pearls.isOn() && stance != Stance.RETREAT && pearl(target.getEntityPos(), distance)) return;
      if (move) moveAround(distance);
      if (crystalPhase) {
         action = "Crystals";
         return;
      }
      fight(distance, sword, axe);
   }

   /** Cheap enough to run every tick, so the answer to a hit comes on the next one. */
   private void decide() {
      float mine = mc.player.getHealth() + mc.player.getAbsorptionAmount();
      float theirs = target.getHealth() + target.getAbsorptionAmount();
      int against = comboAware.isOn() ? CombatTracker.comboTaken() : 0;
      int ours = comboAware.isOn() ? CombatTracker.combo() : 0;
      String profile = mode.getSelected();
      // How low you have to be before the profile backs off.
      float fear = profile.equals("Aggressive") ? 5.0F : profile.equals("Defensive") ? 12.0F : 8.0F;
      // Being comboed: break it by getting out of reach, then come back.
      if (against >= (profile.equals("Aggressive") ? 4 : 3) && retreatTicks == 0 && CombatTracker.sinceHurt() < 2) retreatTicks = 12;

      if (theirs <= 6.0F && mine >= theirs - 3.0F) set(Stance.FINISH, "finishing");
      else if (mine <= fear && theirs > mine) set(Stance.RETREAT, "low health");
      else if (retreatTicks > 0) set(Stance.RETREAT, "resetting the combo");
      else if (ours >= 2) set(Stance.PRESS, "keeping the combo");
      else if (profile.equals("Aggressive")) set(Stance.PRESS, "pressing");
      else if (profile.equals("Defensive")) set(Stance.DEFEND, "guarding");
      else if (profile.equals("Auto") && against >= 2) set(Stance.DEFEND, "they are comboing");
      else if (profile.equals("Auto") && mine > theirs + 4.0F) set(Stance.PRESS, "ahead on health");
      else set(Stance.TRADE, "trading");
   }

   private void set(Stance next, String why) {
      stance = next;
      reason = why;
   }

   private void moveAround(double distance) {
      if (mc.player.horizontalCollision && mc.player.isOnGround()) Move.jump();
      // Far away: run straight in.
      if (distance > 4.5 && stance != Stance.RETREAT) {
         press(mc.options.forwardKey);
         press(mc.options.sprintKey);
         engine.reset();
         return;
      }
      config.mode = stance == Stance.RETREAT ? "Backwards" : stance == Stance.PRESS && strafeMode.equals("Adaptive")
            ? "Target-Based" : strafeMode.getSelected();
      config.min = switch (stance) {
         case PRESS, FINISH -> 2.0;
         case TRADE -> 2.4;
         case DEFEND -> 2.8;
         case RETREAT -> 3.8;
      };
      config.max = config.min + (stance == Stance.RETREAT ? 1.0 : 0.6);
      config.strength = strafe.isOn() ? 1.0 : 0.0;
      config.smooth = 2.5;
      config.predict = 3;
      config.sprint = true;
      engine.tick(target, config);
   }

   private void fight(double distance, int sword, int axe) {
      boolean axeNow = breakShields.isOn() && axe >= 0 && target.isBlocking() && Combat.shieldFacesUs(target);
      int preferred = weapon.equals("Axe") && axe >= 0 ? axe : sword >= 0 ? sword : axe;
      int slot = axeNow ? axe : preferred;
      if (slot >= 0 && distance < 5.0) Combat.select(slot);

      double usage = SmartShieldModule.percent(shield.getSelected(), 50.0, target);
      if (stance == Stance.DEFEND) usage = Math.min(100.0, usage * 1.4);
      if (stance == Stance.PRESS) usage *= 0.5;
      if (axeNow || usage <= 0.0) guard.reset();
      else guard.tick(target, usage, 20, stance == Stance.DEFEND ? 40 : 28);
      if (guard.busy()) {
         action = guard.blocking() ? "Shield up" : "Jump critical";
         return;
      }
      // Backing off with a shield: keep it up while they are in reach and our sword is empty.
      if (stance == Stance.RETREAT && distance < 4.0 && mc.player.getOffHandStack().isOf(Items.SHIELD)
            && !shield.equals("Never") && mc.player.getAttackCooldownProgress(0.5F) < 0.8F) {
         press(mc.options.useKey);
         action = "Blocking";
         return;
      }
      action = distance > reach.getValue() ? "Closing in" : stance == Stance.PRESS ? "Comboing" : "Trading";

      boolean critPlay = crits.isOn() && movement.isOn()
            && (stance == Stance.FINISH || stance == Stance.TRADE || stance == Stance.DEFEND && CombatTracker.sinceHurt() > 20);
      if (critPlay && distance < 3.4 && AutoCritModule.shouldJump()) Move.jump();
      boolean rising = !mc.player.isOnGround() && mc.player.getVelocity().y > 0.0 && Combat.canCrit();
      if (distance > reach.getValue() || Combat.lookingAt(reach.getValue(), false) != target) return;
      if (!axeNow) {
         if (!timer.ready(target, 0.0, 0.0) || mc.player.getAttackCooldownProgress(0.5F) < 0.93F) return;
         if (critPlay && rising) return;
         if (Combat.critFall() && mc.player.isSprinting()) {
            Move.noSprint(3);
            return;
         }
         // Wait out their invulnerability frames, and hit back while being hit to take less knockback.
         if (hitSelect.isOn() && target.hurtTime > 1 && mc.player.hurtTime == 0) return;
      }
      boolean critical = Combat.critFall();
      if (!Combat.swordAttack(target)) return;
      timer.hit(cps.getValue(), 0.0);
      action = axeNow ? "Breaking shield" : critical ? "Critical" : "Hit";
      if (!tapMode.equals("Off") && movement.isOn() && !critical) {
         WTapModule.tap(stance == Stance.RETREAT ? "S Tap" : tapMode.getSelected(), target, 2, 10);
      }
   }

   /** Goes to where their pearl will land, throwing one of yours when it is far. */
   private boolean hunt(boolean move) {
      Vec3d landing = hunter.landing(target);
      if (landing == null) return false;
      double distance = mc.player.getEntityPos().distanceTo(landing);
      if (distance < 4.0) return false;
      lookAt = landing.add(0.0, 1.0, 0.0);
      aiming = true;
      action = "Pearl hunting";
      if (pearls.isOn() && pearl(landing, distance)) return true;
      if (move) {
         press(mc.options.forwardKey);
         press(mc.options.sprintKey);
         if (mc.player.horizontalCollision && mc.player.isOnGround()) Move.jump();
      }
      return true;
   }

   /** Eats the best food in the hotbar when it is worth it. Returns true while eating. */
   private boolean eat(double distance, boolean move) {
      if (eatSlot >= 0) {
         ItemStack stack = mc.player.getInventory().getStack(eatSlot);
         if (--eatTicks <= 0 || stack.isEmpty() || stack.getCount() < eatCount) {
            stopEating();
            return false;
         }
      } else {
         float health = mc.player.getHealth() + mc.player.getAbsorptionAmount();
         int hunger = mc.player.getHungerManager().getFoodLevel();
         int slot = bestFood(health, hunger);
         if (slot < 0) return false;
         ItemStack stack = mc.player.getInventory().getStack(slot);
         boolean apple = golden(stack);
         // Golden apples are for low health. Other food keeps hunger high enough to sprint and regenerate.
         boolean needed = apple ? health <= 12.0F : hunger <= 6 || hunger < 18 && health < 18.0F;
         // Do not start in their face unless it is the only way to live.
         if (!needed || distance < 3.5 && !(apple && health <= 8.0F)) return false;
         eatSlot = slot;
         eatCount = stack.getCount();
         eatTicks = 50;
      }
      Combat.select(eatSlot);
      press(mc.options.useKey);
      if (move) press(mc.options.backKey);
      if (useModules.isOn()) {
         module("Auto Mace", false);
         module("Auto Crystal", false);
         AutoCrystalModule.aiDriven = false;
      }
      aiming = true;
      action = "Eating " + mc.player.getInventory().getStack(eatSlot).getName().getString();
      return true;
   }

   private void stopEating() {
      eatSlot = -1;
      eatTicks = 0;
   }

   private static boolean golden(ItemStack stack) {
      return stack.isOf(Items.GOLDEN_APPLE) || stack.isOf(Items.ENCHANTED_GOLDEN_APPLE);
   }

   /** Enchanted apple, then golden apple, then whatever food restores the most. Harmful food is never picked. */
   private int bestFood(float health, int hunger) {
      int best = -1;
      double bestScore = 0.0;
      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = mc.player.getInventory().getStack(slot);
         FoodComponent food = stack.get(DataComponentTypes.FOOD);
         if (food == null || stack.isOf(Items.ROTTEN_FLESH) || stack.isOf(Items.SPIDER_EYE) || stack.isOf(Items.POISONOUS_POTATO)
               || stack.isOf(Items.PUFFERFISH) || stack.isOf(Items.CHICKEN) || stack.isOf(Items.CHORUS_FRUIT)
               || stack.isOf(Items.SUSPICIOUS_STEW)) continue;
         // Normal food cannot be eaten on a full hunger bar.
         if (!golden(stack) && hunger >= 20) continue;
         double score = stack.isOf(Items.ENCHANTED_GOLDEN_APPLE) ? 1000.0 : stack.isOf(Items.GOLDEN_APPLE) ? 500.0
               : food.nutrition() + food.saturation();
         // Apples are kept for a fight that needs them; a hungry player at good health eats normal food.
         if (golden(stack) && health > 12.0F) continue;
         if (score > bestScore) {
            bestScore = score;
            best = slot;
         }
      }
      return best;
   }

   /** Jumps on a wind charge to open a mace fight from the ground. */
   private boolean windLaunch(double distance) {
      int slot = Combat.find(Items.WIND_CHARGE);
      if (slot < 0 || windWait > 0 || !mc.player.isOnGround() || mc.player.hurtTime > 0 || stance == Stance.RETREAT
            || distance < 1.5 || distance > 5.0 || cooling(slot)) return false;
      // A roof would stop the jump and waste the charge.
      for (int up = 2; up <= 6; up++) {
         if (!mc.world.getBlockState(mc.player.getBlockPos().up(up)).isAir()) return false;
      }
      mc.player.jump();
      launching = true;
      windWait = 80;
      action = "Wind charge jump";
      return true;
   }

   /** Throws a pearl at a point that is far away, aiming the arc so it lands there. */
   private boolean pearl(Vec3d spot, double distance) {
      int slot = Combat.find(Items.ENDER_PEARL);
      if (slot < 0 || pearlWait > 0 || distance < pearlDistance.getValue() || !mc.player.isOnGround() || cooling(slot)) return false;
      Vec3d eyes = mc.player.getEyePos();
      double dx = spot.x - eyes.x, dz = spot.z - eyes.z;
      float pitch = pearlPitch(Math.hypot(dx, dz), spot.y + 0.5 - eyes.y);
      if (Float.isNaN(pitch)) return false;
      int previous = Combat.selected();
      float oldYaw = mc.player.getYaw(), oldPitch = mc.player.getPitch();
      mc.player.setYaw((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
      mc.player.setPitch(pitch);
      Combat.select(slot);
      mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
      mc.player.swingHand(Hand.MAIN_HAND);
      Combat.select(previous);
      mc.player.setYaw(oldYaw);
      mc.player.setPitch(oldPitch);
      pearlWait = 60;
      action = "Pearl grapple";
      return true;
   }

   /** The flattest throw that reaches the point, or NaN when it is out of range. Pearl: 1.5 speed, 0.03 gravity. */
   private static float pearlPitch(double flat, double rise) {
      for (float pitch = 20.0F; pitch >= -45.0F; pitch -= 1.0F) {
         double radians = Math.toRadians(pitch);
         double forward = Math.cos(radians) * 1.5, up = -Math.sin(radians) * 1.5, x = 0.0, y = 0.0;
         for (int tick = 0; tick < 100 && x < flat; tick++) {
            x += forward;
            y += up;
            forward *= 0.99;
            up = up * 0.99 - 0.03;
         }
         if (x >= flat && y >= rise) return pitch;
      }
      return Float.NaN;
   }

   private boolean cooling(int slot) {
      return mc.player.getItemCooldownManager().isCoolingDown(mc.player.getInventory().getStack(slot));
   }

   private boolean obsidianNear() {
      BlockPos feet = target.getBlockPos();
      for (BlockPos pos : BlockPos.iterate(feet.add(-3, -2, -3), feet.add(3, 0, 3))) {
         if (mc.world.getBlockState(pos).isOf(Blocks.OBSIDIAN) || mc.world.getBlockState(pos).isOf(Blocks.BEDROCK)) return true;
      }
      return false;
   }

   @EventHandler
   private void onFrame(Render2DEvent event) {
      if (!Access.allowed() || mc.player == null || mc.currentScreen != null || target == null || !target.isAlive()) {
         aim.reset();
         return;
      }
      if (aiming) {
         Vec3d point = lookAt;
         if (point == null) {
            // Head while falling for a critical, chest on the ground, lower when they crouch.
            double part = !smartAim.isOn() ? 0.65 : target.isSneaking() ? 0.5 : Combat.critFall() ? 0.85 : 0.65;
            point = target.getLerpedPos(mc.getRenderTickCounter().getTickProgress(true)).add(0.0, target.getHeight() * part, 0.0);
         }
         aim.aim(point, style.getSelected(), speed.floatValue(), smoothness.floatValue(), true);
      } else {
         aim.reset();
      }
      if (hud.isOn() && !mc.options.hudHidden) {
         String title = "PvP AI  " + mode.getSelected() + ": " + stance.name().charAt(0)
               + stance.name().substring(1).toLowerCase(java.util.Locale.ROOT) + (reason.isEmpty() ? "" : " (" + reason + ")");
         String detail = kit + "  -  " + action;
         int width = Math.max(mc.textRenderer.getWidth(title), mc.textRenderer.getWidth(detail)) + 10;
         var context = event.getContext();
         context.fill(4, 40, 4 + width, 64, 0xC0101014);
         context.fill(4, 40, 6, 64, 0xFFF2F2F5);
         context.drawText(mc.textRenderer, title, 10, 43, 0xFFF2F2F5, true);
         context.drawText(mc.textRenderer, detail, 10, 53, 0xFF9A9AA5, false);
      }
   }

   private void press(KeyBinding key) {
      key.setPressed(true);
      pressed.add(key);
   }

   private void release() {
      for (KeyBinding key : pressed) Keys.release(key);
      pressed.clear();
   }

   private void stopAll() {
      release();
      for (Module module : enabledByAi) module.setEnabled(false);
      enabledByAi.clear();
      AutoCrystalModule.aiDriven = false;
      stopEating();
      launching = false;
      counterTicks = retreatTicks = 0;
      target = null;
      guard.reset();
      engine.reset();
      timer.reset();
      Move.clear();
      aim.reset();
   }

   private void module(String name, boolean wanted) {
      Module module = named(name);
      if (module == null) return;
      if (wanted && !module.isEnabled()) {
         module.setEnabled(true);
         enabledByAi.add(module);
      } else if (!wanted && enabledByAi.remove(module)) {
         module.setEnabled(false);
      }
   }

   private void pause(String name) {
      Module module = named(name);
      if (module != null && module.isEnabled()) {
         module.setEnabled(false);
         pausedByAi.add(module);
      }
   }

   private static Module named(String name) {
      for (Object module : JtuClient.INSTANCE.getModuleManager().getModules()) {
         if (((Module) module).getName().equals(name)) return (Module) module;
      }
      return null;
   }
}
