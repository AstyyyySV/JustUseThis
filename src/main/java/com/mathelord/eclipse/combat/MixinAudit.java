package com.mathelord.eclipse.combat;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.orbit.EventHandler;
import org.spongepowered.asm.mixin.MixinEnvironment;

public final class MixinAudit {
   @EventHandler
   private void onTick(TickEvent.Post event) {
      MixinEnvironment.getCurrentEnvironment().audit();
      java.lang.System.out.println("ECLIPSE MIXIN AUDIT OK");
      java.lang.System.exit(0);
   }
}
