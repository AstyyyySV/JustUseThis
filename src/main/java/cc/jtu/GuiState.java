package cc.jtu;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;

/** Where the windows are, how big they are and which modules are favourites. Saved in config/jtu/gui.json. */
final class GuiState {
   static final class Box {
      float x = Float.NaN, y, w, h;
      boolean collapsed;
   }

   private static GuiState instance;

   Box panel = new Box();
   Map<String, Box> windows = new HashMap<>();
   Set<String> favorites = new HashSet<>();
   String category = "COMBAT";
   String selected = "";
   String theme = "Onyx";
   java.util.List<MenuTheme.Palette> themes = new java.util.ArrayList<>();
   String activeConfig = "default";
   boolean highlightFriends = true;
   /** Script files that stay off when the game starts. */
   Set<String> manualScripts = new HashSet<>();
   /** ClickGUI windows switched off in its bottom bar. */
   Set<String> hiddenWindows = new HashSet<>();

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("jtu").resolve("gui.json");
   }

   static GuiState get() {
      if (instance == null) {
         try {
            instance = new Gson().fromJson(Files.readString(file()), GuiState.class);
         } catch (IOException | RuntimeException missing) {
            // First run, or a damaged file: start from the default layout.
         }
         if (instance == null) instance = new GuiState();
         if (instance.panel == null) instance.panel = new Box();
         if (instance.windows == null) instance.windows = new HashMap<>();
         if (instance.favorites == null) instance.favorites = new HashSet<>();
         if (instance.theme == null) instance.theme = "Onyx";
         if (instance.themes == null) instance.themes = new java.util.ArrayList<>();
         if (instance.activeConfig == null) instance.activeConfig = "default";
         if (instance.manualScripts == null) instance.manualScripts = new HashSet<>();
         if (instance.hiddenWindows == null) instance.hiddenWindows = new HashSet<>();
      }
      return instance;
   }

   void resetLayout() {
      panel = new Box();
      windows.clear();
   }

   void save() {
      try {
         Files.createDirectories(file().getParent());
         Files.writeString(file(), new Gson().toJson(this));
      } catch (IOException failure) {
         failure.printStackTrace();
      }
   }
}
