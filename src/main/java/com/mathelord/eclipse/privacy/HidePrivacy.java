package com.mathelord.eclipse.privacy;

import com.mathelord.eclipse.modules.Hide;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.SkinTextures;

public final class HidePrivacy {
   private static final MinecraftClient MC = MinecraftClient.getInstance();
   private static final Map<UUID, String> SPOOFED_UUID_NAMES = new HashMap<>();
   private static final Map<String, String> SPOOFED_LITERAL_NAMES = new HashMap<>();

   private HidePrivacy() {
   }

   public static boolean shouldHideNames() {
      Hide module = module();
      return module != null && module.shouldHideNames();
   }

   public static boolean shouldHideSkins() {
      Hide module = module();
      return module != null && module.shouldHideSkins();
   }

   public static boolean shouldHideTabList() {
      Hide module = module();
      return module != null && module.shouldHideTabList();
   }

   public static String spoofName(GameProfile profile) {
      if (profile == null) {
         return fallbackName();
      } else {
         UUID uuid = profile.id();
         return uuid != null ? spoofName(uuid) : spoofName(profile.name());
      }
   }

   public static String spoofName(UUID uuid) {
      return uuid == null ? fallbackName() : SPOOFED_UUID_NAMES.computeIfAbsent(uuid, ignored -> nextFakeName());
   }

   public static String spoofName(String realName) {
      return realName != null && !realName.isBlank() ? SPOOFED_LITERAL_NAMES.computeIfAbsent(realName, ignored -> nextFakeName()) : fallbackName();
   }

   public static SkinTextures spoofSkin(GameProfile profile) {
      UUID uuid = profile != null ? profile.id() : null;
      return spoofSkin(uuid);
   }

   public static SkinTextures spoofSkin(UUID uuid) {
      return DefaultSkinHelper.getSkinTextures(uuid != null ? uuid : new UUID(0L, 0L));
   }

   public static Text spoofText(Text text) {
      if (text == null) {
         return null;
      } else {
         String original = text.getString();
         String spoofed = spoofString(original);
         return (Text)(spoofed.equals(original) ? text : Text.literal(spoofed).setStyle(text.getStyle()));
      }
   }

   public static String spoofString(String text) {
      if (text != null && !text.isEmpty()) {
         String spoofed = text;

         for (HidePrivacy.Replacement replacement : replacements()) {
            spoofed = spoofed.replace(replacement.real(), replacement.fake());
         }

         return spoofed;
      } else {
         return text;
      }
   }

   private static List<HidePrivacy.Replacement> replacements() {
      Hide module = module();
      if (module != null && module.isActive()) {
         List<HidePrivacy.Replacement> replacements = new ArrayList<>();
         Set<String> seen = new HashSet<>();
         if (module.shouldHideNames()) {
            collectPlayerNameReplacements(replacements, seen);
         }

         if (module.shouldHideServer()) {
            collectServerReplacements(replacements, seen);
         }

         replacements.sort(Comparator.<HidePrivacy.Replacement>comparingInt(replacement -> replacement.real().length()).reversed());
         return replacements;
      } else {
         return List.of();
      }
   }

   private static void collectPlayerNameReplacements(List<HidePrivacy.Replacement> replacements, Set<String> seen) {
      ClientPlayNetworkHandler networkHandler = MC.getNetworkHandler();
      if (networkHandler != null) {
         for (PlayerListEntry entry : networkHandler.getPlayerList()) {
            GameProfile profile = entry.getProfile();
            addReplacement(replacements, seen, profile.name(), spoofName(profile));
            Text displayName = entry.getDisplayName();
            if (displayName != null) {
               addReplacement(replacements, seen, displayName.getString(), spoofName(profile));
            }
         }
      }

      if (MC.world != null) {
         for (PlayerEntity player : MC.world.getPlayers()) {
            if (player instanceof AbstractClientPlayerEntity clientPlayer) {
               addReplacement(replacements, seen, clientPlayer.getGameProfile().name(), spoofName(clientPlayer.getGameProfile()));
               Text displayName = clientPlayer.getDisplayName();
               if (displayName != null) {
                  addReplacement(replacements, seen, displayName.getString(), spoofName(clientPlayer.getGameProfile()));
               }
            }
         }
      }

      if (MC.player != null) {
         addReplacement(replacements, seen, MC.player.getGameProfile().name(), spoofName(MC.player.getGameProfile()));
         Text displayName = MC.player.getDisplayName();
         if (displayName != null) {
            addReplacement(replacements, seen, displayName.getString(), spoofName(MC.player.getGameProfile()));
         }
      }
   }

   private static void collectServerReplacements(List<HidePrivacy.Replacement> replacements, Set<String> seen) {
      ClientPlayNetworkHandler networkHandler = MC.getNetworkHandler();
      ServerInfo serverInfo = networkHandler != null ? networkHandler.getServerInfo() : null;
      if (serverInfo != null) {
         addReplacement(replacements, seen, serverInfo.address, "hidden.server");
         addReplacement(replacements, seen, serverInfo.name, "Hidden Server");
         if (serverInfo.address != null) {
            String addressWithoutPort = serverInfo.address;
            int portSeparator = addressWithoutPort.indexOf(58);
            if (portSeparator > 0) {
               addressWithoutPort = addressWithoutPort.substring(0, portSeparator);
            }

            addReplacement(replacements, seen, addressWithoutPort, "hidden.server");
         }
      }
   }

   private static void addReplacement(List<HidePrivacy.Replacement> replacements, Set<String> seen, String real, String fake) {
      if (real != null && fake != null) {
         String trimmed = real.trim();
         if (trimmed.length() >= 3 && !trimmed.equals(fake)) {
            String key = trimmed.toLowerCase(Locale.ROOT);
            if (seen.add(key)) {
               replacements.add(new HidePrivacy.Replacement(trimmed, fake));
            }
         }
      }
   }

   private static String nextFakeName() {
      Hide module = module();
      String prefix = module != null ? module.fakeNamePrefix() : "Player";
      int id = SPOOFED_UUID_NAMES.size() + SPOOFED_LITERAL_NAMES.size() + 1;
      return prefix + id;
   }

   private static String fallbackName() {
      return "Player";
   }

   private static Hide module() {
      try {
         return (Hide)Modules.get().get(Hide.class);
      } catch (RuntimeException var1) {
         return null;
      }
   }

   private record Replacement(String real, String fake) {
   }
}
