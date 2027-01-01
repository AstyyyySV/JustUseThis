package com.mathelord.eclipse.input;

import com.mathelord.eclipse.mixin.KeyBindingAccessor;
import com.mathelord.eclipse.mixin.MinecraftClientAccessor;
import com.mathelord.eclipse.mixin.MouseAccessor;
import com.mathelord.eclipse.util.InventorySlots;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.world.TickEvent.Post;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.input.MouseInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil.Key;
import org.lwjgl.glfw.GLFW;

public final class RealClickSimulator {
   private static final RealClickSimulator INSTANCE = new RealClickSimulator();
   private static final long HUD_CLICK_VISIBLE_MS = 95L;
   private boolean initialized;
   private boolean releaseLeft;
   private boolean releaseRight;
   private boolean holdingRight;
   private long leftVisibleUntil;
   private long rightVisibleUntil;

   private RealClickSimulator() {
   }

   public static void init() {
      if (!INSTANCE.initialized) {
         MeteorClient.EVENT_BUS.subscribe(INSTANCE);
         INSTANCE.initialized = true;
      }
   }

   public static boolean leftClick() {
      return INSTANCE.click(0);
   }

   public static boolean rightClick() {
      return INSTANCE.click(1);
   }

   public static boolean rightClickImmediate() {
      return INSTANCE.clickImmediate(1);
   }

   public static boolean holdRightClick() {
      return INSTANCE.holdRight();
   }

   public static void releaseHeldRightClick() {
      INSTANCE.releaseHeldRight();
   }

   public static boolean useAction() {
      if (MeteorClient.mc.player != null && MeteorClient.mc.world != null && MeteorClient.mc.interactionManager != null && MeteorClient.mc.currentScreen == null) {
         ((MinecraftClientAccessor)MeteorClient.mc).eclipse$doItemUse();
         CpsTracker.recordDirectRightClick();
         INSTANCE.markVisible(1);
         return true;
      } else {
         return false;
      }
   }

   public static boolean hotbarSlot(int slot) {
      return INSTANCE.pressHotbarSlot(slot);
   }

   public static boolean isLeftClickVisiblyPressed() {
      return INSTANCE.isVisiblyPressed(0);
   }

   public static boolean isRightClickVisiblyPressed() {
      return INSTANCE.isVisiblyPressed(1);
   }

   private boolean click(int button) {
      if (MeteorClient.mc.player != null && MeteorClient.mc.world != null && MeteorClient.mc.interactionManager != null && MeteorClient.mc.currentScreen == null) {
         boolean bypassSuppression = button == 0;
         if (bypassSuppression) {
            ActivationClickSuppressor.beginModuleAttack();
         }

         try {
            this.press(button);
            ((MinecraftClientAccessor)MeteorClient.mc).eclipse$handleInputEvents();
         } finally {
            if (bypassSuppression) {
               ActivationClickSuppressor.endModuleAttack();
            }
         }

         if (button == 0) {
            this.releaseLeft = true;
         } else if (button == 1) {
            this.releaseRight = true;
         }

         return true;
      } else {
         return false;
      }
   }

   private boolean clickImmediate(int button) {
      if (MeteorClient.mc.player != null && MeteorClient.mc.world != null && MeteorClient.mc.interactionManager != null && MeteorClient.mc.currentScreen == null) {
         boolean bypassSuppression = button == 0;
         if (bypassSuppression) {
            ActivationClickSuppressor.beginModuleAttack();
         }

         try {
            this.press(button);
            ((MinecraftClientAccessor)MeteorClient.mc).eclipse$handleInputEvents();
         } finally {
            if (bypassSuppression) {
               ActivationClickSuppressor.endModuleAttack();
            }
         }

         this.release(button);
         return true;
      } else {
         return false;
      }
   }

   private boolean holdRight() {
      if (MeteorClient.mc.player == null || MeteorClient.mc.world == null || MeteorClient.mc.interactionManager == null || MeteorClient.mc.currentScreen != null) {
         return false;
      } else if (this.holdingRight && MeteorClient.mc.options.useKey.isPressed()) {
         return true;
      } else {
         this.press(1);
         ((MinecraftClientAccessor)MeteorClient.mc).eclipse$handleInputEvents();
         this.holdingRight = true;
         return true;
      }
   }

   private void releaseHeldRight() {
      if (this.holdingRight) {
         this.release(1);
         this.holdingRight = false;
      }
   }

   private boolean pressHotbarSlot(int slot) {
      if (MeteorClient.mc.player == null || MeteorClient.mc.world == null || MeteorClient.mc.interactionManager == null || MeteorClient.mc.currentScreen != null) {
         return false;
      } else if (slot >= 0 && slot < MeteorClient.mc.options.hotbarKeys.length) {
         KeyBinding key = MeteorClient.mc.options.hotbarKeys[slot];
         if (key != null && !key.isUnbound()) {
            Key boundKey = ((KeyBindingAccessor)key).eclipse$getBoundKey();
            if (boundKey == null) {
               return false;
            } else {
               KeyBinding.setKeyPressed(boundKey, true);
               KeyBinding.onKeyPressed(boundKey);
               ((MinecraftClientAccessor)MeteorClient.mc).eclipse$handleInputEvents();
               KeyBinding.setKeyPressed(boundKey, false);
               key.setPressed(false);
               return InventorySlots.selected(MeteorClient.mc.player.getInventory()) == slot;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @EventHandler
   private void onPostTick(Post event) {
      if (this.releaseLeft) {
         this.release(0);
         this.releaseLeft = false;
      }

      if (this.releaseRight) {
         this.release(1);
         this.releaseRight = false;
      }
   }

   private void press(int button) {
      CpsTracker.recordSyntheticMouseButton(button);
      this.markVisible(button);
      this.mouseButton(button, 1);
   }

   private void release(int button) {
      this.mouseButton(button, 0);
      this.restorePhysicalHold(button);
   }

   private void mouseButton(int button, int action) {
      if (MeteorClient.mc.mouse != null && MeteorClient.mc.getWindow() != null) {
         ((MouseAccessor)MeteorClient.mc.mouse).eclipse$onMouseButton(MeteorClient.mc.getWindow().getHandle(), new MouseInput(button, 0), action);
      }
   }

   private void markVisible(int button) {
      long visibleUntil = System.currentTimeMillis() + 95L;
      if (button == 0) {
         this.leftVisibleUntil = visibleUntil;
      } else if (button == 1) {
         this.rightVisibleUntil = visibleUntil;
      }
   }

   private boolean isVisiblyPressed(int button) {
      long visibleUntil = switch (button) {
         case 0 -> this.leftVisibleUntil;
         case 1 -> this.rightVisibleUntil;
         default -> 0L;
      };
      return System.currentTimeMillis() <= visibleUntil;
   }

   private void restorePhysicalHold(int button) {
      if (MeteorClient.mc.getWindow() != null) {
         if (GLFW.glfwGetMouseButton(MeteorClient.mc.getWindow().getHandle(), button) == 1) {
            KeyBinding key = switch (button) {
               case 0 -> MeteorClient.mc.options.attackKey;
               case 1 -> MeteorClient.mc.options.useKey;
               default -> null;
            };
            if (key != null) {
               key.setPressed(true);
            }
         }
      }
   }
}
