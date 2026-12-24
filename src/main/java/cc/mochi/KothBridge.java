package cc.mochi;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.koth.combat.Port;
import dev.koth.combat.PortHost;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

/** Connects the ported modules to JustUseThis. Everything reports "off" outside singleplayer. */
public final class KothBridge implements PortHost {
   private final Map<String, KothModule> modules = new LinkedHashMap<>();

   private KothBridge() {}

   static List<Module> createModules() {
      KothBridge bridge = new KothBridge();
      try (InputStream stream = KothBridge.class.getResourceAsStream("/assets/mochi/port-settings.json")) {
         var list = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray();
         for (JsonElement entry : list) {
            KothModule module = new KothModule(entry.getAsJsonObject());
            bridge.modules.put(module.getPortName(), module);
         }
      } catch (java.io.IOException error) {
         throw new IllegalStateException("Could not read port-settings.json", error);
      }
      Port.install(bridge);
      return new ArrayList<>(bridge.modules.values());
   }

   @Override
   public JsonElement value(String module, String key) {
      KothModule found = this.modules.get(module);
      return found == null ? null : found.value(key);
   }

   @Override
   public boolean enabled(String module) {
      KothModule found = this.modules.get(module);
      return found != null && found.isEnabled() && MinecraftClient.getInstance().isInSingleplayer();
   }

   @Override
   public void setEnabled(String module, boolean enabled) {
      KothModule found = this.modules.get(module);
      if (found != null) found.setEnabled(enabled);
   }

   @Override
   public void notify(String module, String message) {
      var player = MinecraftClient.getInstance().player;
      if (player != null) player.sendMessage(Text.literal(module + ": " + message), true);
   }

   // World drawing is not wired up, so the modules run without their overlays.
   @Override
   public void box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int fill, int outline) {}

   @Override
   public void line(double x1, double y1, double z1, double x2, double y2, double z2, int color, float width) {}

   @Override
   public boolean friend(String name) {
      var world = MinecraftClient.getInstance().world;
      if (world == null) return false;
      for (PlayerEntity player : world.getPlayers()) {
         if (player.getName().getString().equals(name)) return FriendManager.testPlayerEntity(player);
      }
      return false;
   }
}
