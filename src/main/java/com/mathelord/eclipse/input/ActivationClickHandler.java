package com.mathelord.eclipse.input;

import com.mathelord.eclipse.modules.SilentAura;
import com.mathelord.eclipse.modules.TriggerBot;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.orbit.EventHandler;

public final class ActivationClickHandler {
   private static final ActivationClickHandler INSTANCE = new ActivationClickHandler();
   private boolean initialized;

   private ActivationClickHandler() {
   }

   public static void init() {
      if (!INSTANCE.initialized) {
         MeteorClient.EVENT_BUS.subscribe(INSTANCE);
         INSTANCE.initialized = true;
      }
   }

   @EventHandler(
      priority = -200
   )
   private void onMouseButton(MouseClickEvent event) {
      if (event.action == KeyAction.Press) {
         if (this.shouldSuppressPhysicalAttackClick(Modules.get().get(SilentAura.class), event.button())
            || this.shouldSuppressPhysicalAttackClick(Modules.get().get(TriggerBot.class), event.button())) {
            ActivationClickSuppressor.arm();
         }
      }
   }

   private boolean shouldSuppressPhysicalAttackClick(Module module, int button) {
      if (module instanceof SilentAura silentAura && silentAura.isActive()) {
         return silentAura.shouldSuppressPhysicalAttackMouseClick(button);
      } else {
         return module instanceof TriggerBot triggerBot && triggerBot.isActive() ? triggerBot.shouldSuppressPhysicalAttackMouseClick(button) : false;
      }
   }
}
