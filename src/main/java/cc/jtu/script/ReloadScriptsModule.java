package cc.jtu.script;

import cc.jtu.JtuClient;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;

/** A button: reads the scripts folder again. */
public final class ReloadScriptsModule extends Module {
   public ReloadScriptsModule() {
      super("Reload Scripts", "Reads config/jtu/scripts again.", ModuleCategory.SCRIPTS);
   }

   @Override
   public void onEnable() {
      // Next tick, so the menu is not walking the list while it changes.
      net.minecraft.client.MinecraftClient.getInstance().send(() -> {
         setEnabled(false);
         JtuClient.INSTANCE.getModuleManager().reloadScripts();
         Scripts.report("Scripts reloaded");
      });
   }
}
