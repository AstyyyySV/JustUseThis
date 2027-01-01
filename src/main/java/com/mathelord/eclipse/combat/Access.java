package com.mathelord.eclipse.combat;

import java.util.UUID;
import net.minecraft.client.MinecraftClient;

/**
 * Where the gated combat modules may run: your own world, a server where you are an operator, or one where you
 * are the only real player online (NPCs are not in the tab list, or use version 2 UUIDs like Citizens). They switch off when someone else joins.
 */
public final class Access {
   private static final MinecraftClient mc = MinecraftClient.getInstance();

   private Access() {}

   /** You are an operator of this server, so it is yours to run (bot servers such as VexBot's). */
   public static boolean operator() {
      return mc.player != null && mc.player.getPermissions().hasPermission(net.minecraft.command.DefaultPermissions.GAMEMASTERS);
   }

   private static long checkedAt;
   private static Object checkedFor;
   private static boolean cached;

   /** Checked by every combat module before it acts; the answer is reused for a quarter of a second. */
   public static boolean allowed() {
      long now = System.currentTimeMillis();
      var network = mc.getNetworkHandler();
      if (network != checkedFor || now - checkedAt > 250L) {
         checkedFor = network;
         checkedAt = now;
         cached = check();
      }
      return cached;
   }

   private static boolean check() {
      // Your own world, also while it is open to LAN.
      if (mc.isIntegratedServerRunning()) return true;
      if (operator()) return true;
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
