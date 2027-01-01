package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.EclipseAddon;
import meteordevelopment.meteorclient.systems.modules.Module;

public class NoJumpDelay extends Module {
   public NoJumpDelay() {
      super(EclipseAddon.ECLIPSE_CATEGORY, "no-jump-delay", "Removes the local jump cooldown.");
   }
}
