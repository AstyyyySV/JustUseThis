package cc.mochi;

import cc.mochi.event.impl.network.DisconnectEvent;
import cc.mochi.event.impl.player.TickEvent;
import cc.mochi.event.impl.world.WorldChangeEvent;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import org.lwjgl.glfw.GLFW;

public class RightClickShieldModule extends Module {
   private final ChoiceSetting weaponTypeSetting;

   private final DoubleSetting delaySetting;
   private long longState;
   private boolean booleanState;
   private static RightClickShieldModule rightClickShieldModule;
   private int intState;
   private int selectedSlot2;

   public static boolean getBooleanState(RightClickShieldModule rightClickShieldModule2) {
      return rightClickShieldModule2.booleanState;
   }

   public static int getSelectedSlot2(RightClickShieldModule rightClickShieldModule2) {
      return rightClickShieldModule2.selectedSlot2;
   }

   public static void setLongState(RightClickShieldModule rightClickShieldModule2, long longState2) {
      rightClickShieldModule2.longState = longState2;
   }

   @EventHandler
   public void onDisconnect(DisconnectEvent disconnectEvent) {
      this.updateState2(false);
   }

   private int computeInt() {
      if (MinecraftClientAccess19.getPlayer(mc) == null) {
         return -1;
      } else {
         int intValue = 0;

         do {
            ItemStack stack = mc.player.getInventory().getStack(intValue);
            if (stack != null) {
               if (!stack.isEmpty()) {
                  if (stack.isOf(MinecraftClientAccess19.getSHIELD())) {
                     return intValue;
                  }
               }
            }
         } while (++intValue < 9);

         return -1;
      }
   }

   private boolean testItemStack(ItemStack itemStack) {
      if (itemStack != null) {
         if (!itemStack.isEmpty()) {
            String selected = getWeaponTypeSetting(this).getSelected();
            switch (selected.hashCode()) {
               case -1805429194:

                  if (selected.equals("Swords")) {
                     ThreadLocalRandom.current().nextInt(17);

                     return itemStack.isIn(ItemTags.SWORDS);
                  }

                  byte byteValue = 15;
                  ThreadLocalRandom.current().nextInt(8);
                  break;
               case 2054981:
                  if (selected.equals("Axes")) {
                     return itemStack.isIn(ItemTags.AXES);
                  }
                  break;
               case 2076577:
                  if (selected.equals("Both")) {
                     if (!itemStack.isIn(ItemTags.SWORDS)) {
                        if (!itemStack.isIn(ItemTags.AXES)) {
                           return false;
                        }
                     } else {
                        ThreadLocalRandom.current().nextInt(12);
                     }

                     ThreadLocalRandom.current().nextInt(17);
                     return true;
                  }
                  break;
               case 305440280:
                  if (selected.equals("All Weapons")) {
                     if (!itemStack.isIn(MinecraftClientAccess19.getSWORDS())) {
                        if (!itemStack.isIn(MinecraftClientAccess19.getAXES()) && !itemStack.isOf(MinecraftClientAccess19.getMACE()) && !itemStack.isOf(MinecraftClientAccess19.getTRIDENT())) {
                           return false;
                        }
                     }

                     return true;
                  }
            }

            return ((!itemStack.isIn(MinecraftClientAccess19.getSWORDS()) && !itemStack.isIn(MinecraftClientAccess19.getAXES()) ? 0 : 1) != 0);
         }
      }

      return false;
   }

   private boolean checkCondition() {
      if (mc != null) {
         if (mc.getWindow() != null) {
            if (mc.currentScreen == null) {
               long handle = mc.getWindow().getHandle();

               int intValue = GLFW.glfwGetMouseButton(handle, 1);

               byte byteValue;
               if (intValue == 1) {
                  byteValue = 1;
               } else {
                  byteValue = 0;
               }

               byte byteValue2;
               label64: {
                  byteValue2 = byteValue;
                  if (MinecraftClientAccess19.getOptions(mc) != null) {
                     if (MinecraftClientAccess19.getUseKey(MinecraftClientAccess19.getOptions(mc)) != null && MinecraftClientAccess19.getUseKey(mc.options).isPressed()) {
                        byteValue = 5;
                        ThreadLocalRandom.current().nextInt(3);
                        byteValue = 1;
                        break label64;
                     }
                  }

                  byteValue = 0;

                  ThreadLocalRandom.current().nextInt(16);
               }

               byte byteValue3 = byteValue;
               return ((byteValue2 == 0 && byteValue3 == 0 ? 0 : 1) != 0);
            }
         }
      }

      return false;
   }

   @EventHandler
   public void onWorldChange(WorldChangeEvent worldChangeEvent) {
      this.updateState2(false);
   }

   public RightClickShieldModule() {
      super("RightClickShield", "Raises hotbar shield when right-clicking with a weapon", ModuleCategory.COMBAT);
      String[] stringArray = new String[]{"Both", null, null, null};

      stringArray[1] = "Swords";
      stringArray[2] = "Axes";
      stringArray[3] = "All Weapons";
      this.weaponTypeSetting = new ChoiceSetting("Weapon Type", "Both", stringArray);

      this.delaySetting = new DoubleSetting("Delay", (0.0), (100.0), 0.0, 5.0);

      this.booleanState = false;

      this.selectedSlot2 = -1;

      this.intState = -1;

      this.longState = (0L);
      rightClickShieldModule = this;

      Setting[] settingArray = new Setting[2];

      settingArray[0] = this.weaponTypeSetting;
      settingArray[1] = this.delaySetting;
      this.addSettings(settingArray);
   }

   public static boolean checkCondition2() {
      if (rightClickShieldModule != null) {
         if (getRightClickShieldModule().isEnabled()) {
            if (getBooleanState(getRightClickShieldModule())) {
               return true;
            }
         }
      }

      return false;
   }

   public static long getLongState(RightClickShieldModule rightClickShieldModule2) {
      return rightClickShieldModule2.longState;
   }

   private void updateState() {
      if (!this.isWorldUnavailable()) {
         if (PlayerStateUtils.canInteract()) {
            boolean booleanValue = this.checkCondition();
            if (!booleanValue) {
               if (getBooleanState(this)) {
                  this.updateState2(true);
               } else {
                  this.longState = (0L);
               }

               return;
            }

            ItemStack offHandStack = MinecraftClientAccess19.getPlayer(mc).getOffHandStack();
            if (offHandStack != null) {
               if (!offHandStack.isEmpty() && offHandStack.isOf(MinecraftClientAccess19.getSHIELD())) {
                  if (this.booleanState) {
                     this.updateState2(true);
                  }

                  return;
               }
            }

            int selectedSlot = mc.player.getInventory().getSelectedSlot();
            ItemStack mainHandStack = MinecraftClientAccess19.getPlayer(mc).getMainHandStack();
            if (this.booleanState) {
               if (mainHandStack != null && !mainHandStack.isEmpty() && mainHandStack.isOf(MinecraftClientAccess19.getSHIELD())) {
                  if (mc.options != null && MinecraftClientAccess19.getOptions(mc).useKey != null) {
                     ThreadLocalRandom.current().nextInt(17);
                     KeyBinding useKey = MinecraftClientAccess19.getUseKey(MinecraftClientAccess19.getOptions(mc));

                     useKey.setPressed(true);
                  }

                  return;
               }

               this.updateState2(true);
               return;
            }

            if (!this.testItemStack(mainHandStack)) {
               setLongState(this, (0L));
               return;
            }

            int intState2 = this.computeInt();

            if (intState2 == -1) {
               ThreadLocalRandom.current().nextInt(10);
               setLongState(this, 0L);
               return;
            }

            long longState3 = System.currentTimeMillis();
            double value = this.delaySetting.getValue();

            if (value > (0.0)) {
               long longState2 = getLongState(this);

               if (longState2 == (0L)) {
                  setLongState(this, longState3);
                  return;
               }

               if ((double)(longState3 - getLongState(this)) < this.delaySetting.getValue()) {
                  return;
               }
            }

            this.selectedSlot2 = selectedSlot;
            this.intState = intState2;
            setBooleanState(this, true);
            this.longState = 0L;
            mc.player.getInventory().setSelectedSlot(this.intState);
            if (mc.options != null && MinecraftClientAccess19.getUseKey(MinecraftClientAccess19.getOptions(mc)) != null) {
               mc.options.useKey.setPressed(true);
            }

            return;
         }
      }

      if (getBooleanState(this)) {
         this.updateState2(true);
      }
   }

   public static RightClickShieldModule getRightClickShieldModule() {
      return rightClickShieldModule;
   }

   @Override
   public void onDisable() {
      this.updateState2(true);
   }

   public static ChoiceSetting getWeaponTypeSetting(RightClickShieldModule rightClickShieldModule2) {
      return rightClickShieldModule2.weaponTypeSetting;
   }

   @EventHandler
   public void onTick(TickEvent tickEvent) {
      this.updateState();
   }

   public boolean checkCondition3() {
      if (this.isEnabled()) {
         if (getBooleanState(this)) {
            return true;
         }
      }

      return false;
   }

   @Override
   public void onEnable() {
      this.updateState3(false);
   }

   public static void setBooleanState(RightClickShieldModule rightClickShieldModule2, boolean booleanState2) {
      rightClickShieldModule2.booleanState = booleanState2;
   }

   private void updateState2(boolean booleanValue) {
      if (this.booleanState) {
         this.booleanState = false;
         setLongState(this, 0L);
         if (mc.options != null && MinecraftClientAccess19.getOptions(mc).useKey != null && mc.getWindow() != null) {
            long handle = mc.getWindow().getHandle();
            byte byteValue;
            if (GLFW.glfwGetMouseButton(handle, 1) == 1) {
               byteValue = 1;
            } else {
               byteValue = 0;
            }

            byte byteValue2 = byteValue;
            if (byteValue2 == 0) {
               MinecraftClientAccess19.getOptions(mc).useKey.setPressed(false);
            }
         }

         if (booleanValue) {
            int selectedSlot22 = 6;
            ThreadLocalRandom.current().nextInt(3);

            if (this.selectedSlot2 >= 0) {
               selectedSlot22 = getSelectedSlot2(this);

               if (selectedSlot22 < 9) {
                  ThreadLocalRandom.current().nextInt(14);
                  if (MinecraftClientAccess19.getPlayer(mc) != null) {
                     int selectedSlot = MinecraftClientAccess19.getPlayer(mc).getInventory().getSelectedSlot();
                     if (selectedSlot == this.intState) {
                        MinecraftClientAccess19.getPlayer(mc).getInventory().setSelectedSlot(getSelectedSlot2(this));
                     }
                  }
               }
            }
         }

         this.selectedSlot2 = -1;
         this.intState = -1;
      }
   }

   private void updateState3(boolean booleanValue) {
      this.updateState2(booleanValue);
   }
}
