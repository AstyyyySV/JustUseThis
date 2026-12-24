package cc.mochi;

import cc.mochi.event.impl.player.TickEvent;
import cc.mochi.mixin.KeyBindingAccessor;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

public class SnapTapModule extends Module {
   private boolean booleanState;
   private boolean booleanState2;
   private boolean booleanState3;
   private boolean booleanState4;

   private boolean booleanState5;

   private boolean booleanState6;

   public static void setBooleanState5(SnapTapModule snapTapModule, boolean booleanState52) {
      snapTapModule.booleanState5 = booleanState52;
   }

   public static void setBooleanState(SnapTapModule snapTapModule, boolean booleanState7) {
      snapTapModule.booleanState = booleanState7;
   }

   public static boolean getBooleanState3(SnapTapModule snapTapModule) {
      return snapTapModule.booleanState3;
   }

   public static void setBooleanState4(SnapTapModule snapTapModule, boolean booleanState42) {
      snapTapModule.booleanState4 = booleanState42;
   }

   private boolean testKeyBinding(KeyBinding keyBinding) {
      int code = ((KeyBindingAccessor)keyBinding).getBoundKey().getCode();
      int intValue = GLFW.glfwGetKey(mc.getWindow().getHandle(), code);

      return (intValue == 1);
   }

   public static void setBooleanState3(SnapTapModule snapTapModule, boolean booleanState32) {
      snapTapModule.booleanState3 = booleanState32;
   }

   @Override
   public void onDisable() {
      if (GameOptionsAccess.getOptions(mc) != null) {
         ThreadLocalRandom.current().nextInt(9);

         GameOptionsAccess.getOptions(mc).leftKey.setPressed(this.testKeyBinding(GameOptionsAccess.getLeftKey(mc.options)));
         GameOptionsAccess.getRightKey(mc.options).setPressed(this.testKeyBinding(GameOptionsAccess.getRightKey(GameOptionsAccess.getOptions(mc))));
         mc.options.forwardKey.setPressed(this.testKeyBinding(mc.options.forwardKey));
         GameOptionsAccess.getBackKey(mc.options).setPressed(this.testKeyBinding(GameOptionsAccess.getBackKey(GameOptionsAccess.getOptions(mc))));

         setBooleanState5(this, false);
         setBooleanState(this, this.booleanState2 = this.booleanState4 = false);
      }

      super.onDisable();
   }

   public SnapTapModule() {
      super("Snap Tap", "Cancels opposing movement inputs instantly, like a Snap Tap keyboard", ModuleCategory.MOVEMENT);

      this.booleanState = false;

      this.booleanState2 = false;
      this.booleanState4 = false;

      this.booleanState5 = false;
      this.booleanState6 = false;

      this.booleanState3 = false;
   }

   @EventHandler
   private void onTick(TickEvent tickEvent) {
      if (!this.isWorldUnavailable() && mc.currentScreen == null) {
         boolean booleanState7 = this.testKeyBinding(GameOptionsAccess.getLeftKey(mc.options));
         boolean booleanState22 = this.testKeyBinding(GameOptionsAccess.getRightKey(GameOptionsAccess.getOptions(mc)));
         boolean booleanState42 = this.testKeyBinding(GameOptionsAccess.getForwardKey(GameOptionsAccess.getOptions(mc)));
         int intValue = (this.testKeyBinding(GameOptionsAccess.getOptions(mc).backKey)) ? 1 : 0;
         if (booleanState7) {
            if (!this.booleanState) {
               this.booleanState6 = true;
            }
         }

         if (booleanState22 && !this.booleanState2) {
            setBooleanState6(this, false);
         }

         if (booleanState42 && !this.booleanState4) {
            this.booleanState3 = true;
         }

         if (intValue != 0 && !getBooleanState5(this)) {
            setBooleanState3(this, false);
         }

         AutoComboModule autoComboModule;
         byte byteValue;
         label151: {
            boolean booleanValue = booleanState7 && booleanState22 ? this.booleanState6 : booleanState7;
            GameOptionsAccess.getOptions(mc).leftKey.setPressed(booleanValue);
            GameOptionsAccess.getRightKey(GameOptionsAccess.getOptions(mc)).setPressed(booleanState7 && booleanState22 ? !this.booleanState6 : booleanState22);
            autoComboModule = (AutoComboModule)cc.mochi.ModuleLookup.computeModuleForClass(AutoComboModule.class);
            if (autoComboModule != null) {
               if (autoComboModule.checkCondition()) {
                  byteValue = 1;
                  break label151;
               }
            }

            byteValue = 0;
         }

         byte byteValue2 = byteValue;
         if (autoComboModule != null) {
            if (autoComboModule.checkCondition3()) {
               KeyBinding forwardKey2 = GameOptionsAccess.getForwardKey(GameOptionsAccess.getOptions(mc));

               forwardKey2.setPressed(false);
               GameOptionsAccess.getBackKey(mc.options).setPressed(autoComboModule.getBooleanState322());
               this.booleanState4 = booleanState42;
               this.booleanState5 = (intValue != 0);
               return;
            }
         }

         GameOptionsAccess.getForwardKey(GameOptionsAccess.getOptions(mc)).setPressed(((byteValue2 == 0 && (booleanState42 && intValue != 0 ? getBooleanState3(this) : booleanState42) ? 1 : 0) != 0));
         GameOptionsAccess.getBackKey(mc.options).setPressed(((booleanState42 && intValue != 0 ? (!this.booleanState3 ? 1 : 0) : intValue) != 0));
         this.booleanState = booleanState7;
         this.booleanState2 = booleanState22;
         setBooleanState4(this, booleanState42);
         setBooleanState5(this, (intValue != 0));
      }
   }

   public static boolean getBooleanState5(SnapTapModule snapTapModule) {
      return snapTapModule.booleanState5;
   }

   public static void setBooleanState6(SnapTapModule snapTapModule, boolean booleanState62) {
      snapTapModule.booleanState6 = booleanState62;
   }
}
