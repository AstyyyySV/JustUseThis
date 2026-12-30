package cc.jtu;

import cc.jtu.script.ScriptModule;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

/** The two choices of the menu screens that act outside them. */
public final class FriendHighlight {
   private FriendHighlight() {}

   /** Friends get the game's glowing outline, if asked for on the Friends screen. */
   public static boolean shouldOutline(Entity entity) {
      return GuiState.get().highlightFriends && entity instanceof PlayerEntity player
            && FriendManager.testUUID(player.getUuid());
   }

   /** Turns off the scripts that are set not to start with the game. Runs after the saved profile is loaded. */
   public static void applyScriptAutostart() {
      for (Module module : GuiBase.modules(ModuleCategory.SCRIPTS)) {
         if (module instanceof ScriptModule script && GuiState.get().manualScripts.contains(script.file())) module.setEnabled(false);
      }
   }
}
