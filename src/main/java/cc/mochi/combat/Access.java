package cc.mochi.combat;

import java.util.UUID;
import net.minecraft.client.MinecraftClient;

/**
 * Where the gated combat modules may run: singleplayer, or a server where you are the only real player online
 * (NPCs are not in the tab list, or use version 2 UUIDs like Citizens). They switch off when someone else joins.
 */
public final class Access {
   private static final MinecraftClient mc = MinecraftClient.getInstance();

   private Access() {}

   public static boolean allowed() {
      if (mc.isInSingleplayer()) return true;
      var network = mc.getNetworkHandler();
      if (network == null || mc.player == null) return false;
      UUID own = mc.player.getUuid();
      boolean seenSelf = false;
      for (var entry : network.getListedPlayerListEntries()) {
         UUID id = entry.getProfile().id();
         if (id.equals(own)) seenSelf = true;
         else if (id.version() != 2) return false;
      }
      // A hidden tab list tells us nothing, so it does not count.
      return seenSelf;
   }
}
