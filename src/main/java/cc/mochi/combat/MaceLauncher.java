package cc.mochi.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;

/** ReMace: sends you back up after a smash (wind charge or elytra and rockets) so the next fall hits again. */
public final class MaceLauncher {
   private enum Stage { NONE, WIND, EQUIP, JUMP, GLIDE, CLIMB, UNEQUIP, FALL }

   private static final MinecraftClient mc = MinecraftClient.getInstance();

   private Stage stage = Stage.NONE;
   private int stageTicks;
   private int totalTicks;
   private int rockets;
   private boolean pressedJump;

   public boolean active() {
      return stage != Stage.NONE;
   }

   /** On the way down towards the next hit. */
   public boolean diving() {
      return stage == Stage.FALL;
   }

   /** method: "Auto", "Elytra", "Wind Charge" or "Wind Burst". */
   public void start(String method, boolean hasWindBurst) {
      abort();
      stageTicks = totalTicks = rockets = 0;
      boolean elytra = Combat.find(Items.FIREWORK_ROCKET) >= 0
            && (mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA) || Combat.screenSlot(Items.ELYTRA) >= 0);
      if (method.equals("Auto")) method = hasWindBurst ? "Wind Burst" : elytra ? "Elytra" : "Wind Charge";
      stage = switch (method) {
         case "Wind Burst" -> Stage.FALL;
         case "Elytra" -> elytra ? Stage.EQUIP : Stage.NONE;
         default -> Combat.find(Items.WIND_CHARGE) >= 0 ? Stage.WIND : Stage.NONE;
      };
   }

   /** Stops wherever it is; puts the chestplate back if the elytra was on for the launch. */
   public void abort() {
      if (stage == Stage.JUMP || stage == Stage.GLIDE || stage == Stage.CLIMB || stage == Stage.UNEQUIP
            || stage == Stage.EQUIP && totalTicks > 0) equipChestplate();
      jump(false);
      stage = Stage.NONE;
   }

   private void next(Stage following) {
      stage = following;
      stageTicks = 0;
   }

   private void jump(boolean pressed) {
      if (!pressed && !pressedJump) return;
      mc.options.jumpKey.setPressed(pressed);
      pressedJump = pressed;
   }

   public void tick(LivingEntity target, int delay, double height, float angle, int maxRockets, int rocketDelay, int timeout) {
      if (stage == Stage.NONE) return;
      stageTicks++;
      if (++totalTicks > timeout) {
         abort();
         return;
      }
      switch (stage) {
         case WIND -> {
            if (stageTicks <= delay) return;
            if (mc.player.isOnGround()) mc.player.jump();
            Combat.useItem(Items.WIND_CHARGE, 90.0F);
            next(Stage.FALL);
         }
         case EQUIP -> {
            if (stageTicks <= delay) return;
            if (!mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA)
                  && !Combat.equipChest(Combat.screenSlot(Items.ELYTRA))) {
               abort();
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
               abort();
            } else {
               jump(stageTicks % 2 == 0);
            }
         }
         case CLIMB -> {
            mc.player.setPitch(-angle);
            boolean high = target != null && mc.player.getY() - target.getY() >= height;
            boolean stalled = rockets >= maxRockets && stageTicks > 8 && mc.player.getVelocity().y < 0.05;
            if (high || stalled || !mc.player.isGliding()) {
               next(Stage.UNEQUIP);
            } else if (rockets < maxRockets && (rockets == 0 || stageTicks >= rocketDelay)) {
               Combat.useItem(Items.FIREWORK_ROCKET, -angle);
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
               abort();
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
