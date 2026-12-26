package cc.mochi.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;

/**
 * ReMace: takes you back up after a smash and down onto the same opponent.
 * Rocket Dive glides back down with the elytra and swaps to the chestplate just before the hit; Free Fall swaps at the
 * top and drops; Wind Charge and Wind Burst use the wind.
 */
public final class MaceLauncher {
   private enum Stage { IDLE, WIND, EQUIP, TAKEOFF, CLIMB, DIVE, FALL }

   public record Options(int delay, double height, float climbAngle, int maxRockets, int rocketDelay, int timeout,
         boolean diveBoost, double hitRange) {}

   private static final MinecraftClient mc = MinecraftClient.getInstance();

   private Stage stage = Stage.IDLE;
   private LivingEntity chase;
   private boolean rocketDive;
   private boolean boosted;
   private boolean swapped;
   private boolean jumpHeld;
   private int ticks;
   private int total;
   private int rockets;

   public boolean active() {
      return stage != Stage.IDLE;
   }

   /** On the way down, without the elytra, ready to hit. */
   public boolean falling() {
      return stage == Stage.FALL;
   }

   /** Gliding down at the opponent; the launcher steers. */
   public boolean gliding() {
      return stage == Stage.DIVE;
   }

   /** True in the tick the elytra came off: the server still counts you as gliding, so a hit would be wasted. */
   public boolean justSwapped() {
      return swapped;
   }

   /** The opponent being chased, whatever the normal range and view limits say. */
   public LivingEntity chase() {
      return chase;
   }

   /** method: "Auto", "Elytra", "Wind Charge" or "Wind Burst"; style: "Rocket Dive" or "Free Fall". */
   public void start(LivingEntity target, String method, String style, boolean hasWindBurst) {
      abort();
      boolean elytra = Combat.find(Items.FIREWORK_ROCKET) >= 0 && (wearingElytra() || Combat.screenSlot(Items.ELYTRA) >= 0);
      if (method.equals("Auto")) method = hasWindBurst ? "Wind Burst" : elytra ? "Elytra" : "Wind Charge";
      chase = target;
      rocketDive = style.equals("Rocket Dive");
      ticks = total = rockets = 0;
      boosted = false;
      stage = switch (method) {
         case "Wind Burst" -> Stage.FALL;
         case "Elytra" -> elytra ? Stage.EQUIP : Stage.IDLE;
         default -> Combat.find(Items.WIND_CHARGE) >= 0 ? Stage.WIND : Stage.IDLE;
      };
      if (stage == Stage.IDLE) chase = null;
   }

   /** You are already gliding at someone: take over for the swap and the hit. */
   public void dive(LivingEntity target) {
      abort();
      chase = target;
      ticks = total = rockets = 0;
      boosted = true;
      stage = Stage.DIVE;
   }

   /** Stops wherever it is and puts the chestplate back if the launcher had the elytra on. */
   public void abort() {
      if (stage == Stage.TAKEOFF || stage == Stage.CLIMB || stage == Stage.DIVE) equipChestplate();
      jump(false);
      stage = Stage.IDLE;
      chase = null;
      swapped = false;
   }

   public void tick(Options options) {
      swapped = false;
      if (stage == Stage.IDLE) return;
      ticks++;
      if (++total > options.timeout() || chase == null || !chase.isAlive()) {
         abort();
         return;
      }
      switch (stage) {
         case WIND -> {
            if (ticks <= options.delay()) return;
            if (mc.player.isOnGround()) mc.player.jump();
            Combat.useItem(Items.WIND_CHARGE, 90.0F);
            next(Stage.FALL);
         }
         case EQUIP -> {
            if (ticks <= options.delay()) return;
            if (!wearingElytra() && !Combat.equipChest(Combat.screenSlot(Items.ELYTRA))) {
               abort();
               return;
            }
            next(Stage.TAKEOFF);
         }
         case TAKEOFF -> {
            if (mc.player.isGliding()) {
               jump(false);
               next(Stage.CLIMB);
            } else if (ticks > 20) {
               abort();
            } else {
               // A fresh press every other tick: from the ground the first one jumps, the next one opens the elytra.
               jump(ticks % 2 == 1);
            }
         }
         case CLIMB -> {
            if (!mc.player.isGliding()) {
               abort();
               return;
            }
            mc.player.setPitch(-options.climbAngle());
            boolean high = mc.player.getY() - chase.getY() >= options.height();
            boolean spent = rockets >= options.maxRockets() && ticks > 8 && mc.player.getVelocity().y < 0.05;
            if (high || spent) {
               if (rocketDive) {
                  next(Stage.DIVE);
               } else {
                  equipChestplate();
                  swapped = true;
                  next(Stage.FALL);
               }
            } else if (rockets < options.maxRockets() && (rockets == 0 || ticks >= options.rocketDelay())) {
               if (!Combat.useItem(Items.FIREWORK_ROCKET, -options.climbAngle())) {
                  rockets = options.maxRockets();
                  return;
               }
               rockets++;
               ticks = 1;
            }
         }
         case DIVE -> {
            if (mc.player.isOnGround()) {
               abort();
               return;
            }
            var centre = chase.getBoundingBox().getCenter();
            Combat.turn(centre, 25.0F);
            double distance = Combat.reach(chase);
            double speed = mc.player.getVelocity().length();
            float[] to = Combat.rotationTo(centre);
            if (options.diveBoost() && !boosted && distance > 16.0 && to[1] > 35.0F) {
               Combat.useItem(Items.FIREWORK_ROCKET, mc.player.getPitch());
               boosted = true;
            }
            // Swap early enough that the next tick is still inside hit range.
            if (distance <= options.hitRange() + speed * 2.0) {
               equipChestplate();
               swapped = true;
               next(Stage.FALL);
            }
         }
         case FALL -> {
            if (mc.player.isOnGround() && ticks > 10) abort();
         }
         default -> {}
      }
   }

   public static boolean wearingElytra() {
      return mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
   }

   private void next(Stage following) {
      stage = following;
      ticks = 0;
   }

   private void jump(boolean pressed) {
      if (pressed) {
         mc.options.jumpKey.setPressed(true);
         jumpHeld = true;
      } else if (jumpHeld) {
         Keys.release(mc.options.jumpKey);
         jumpHeld = false;
      }
   }

   /** Takes the elytra off: the mace only smashes when you are not gliding. */
   private void equipChestplate() {
      if (!wearingElytra()) return;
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
