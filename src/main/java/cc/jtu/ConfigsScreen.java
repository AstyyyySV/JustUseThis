package cc.jtu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.nio.file.Files;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Saved setups: a list on the left, what the chosen one turns on and its actions on the right. */
public final class ConfigsScreen extends RailScreen {
   private static final Scroll list = new Scroll();
   private static final Scroll chips = new Scroll();
   private static String chosen = "default";
   private String note = "";
   private String confirm = "";

   private record Saved(List<String> on, long time) {}

   private final Map<String, Saved> read = new HashMap<>();

   @Override
   String page() {
      return "Configs";
   }

   private static ConfigManager configs() {
      return JtuClient.INSTANCE.getConfigManager();
   }

   /** What a saved file turns on, read once per change. */
   private Saved saved(String name) {
      File file = new File(ConfigManager.getFile(configs()), name + ".json");
      long time = file.lastModified();
      Saved known = read.get(name);
      if (known != null && known.time() == time) return known;
      List<String> on = new ArrayList<>();
      try {
         JsonObject config = JsonParser.parseString(Files.readString(file.toPath())).getAsJsonObject();
         for (Map.Entry<String, JsonElement> entry : config.entrySet()) {
            if (entry.getValue().isJsonObject() && entry.getValue().getAsJsonObject().has("enabled")
                  && entry.getValue().getAsJsonObject().get("enabled").getAsBoolean()) on.add(entry.getKey());
         }
      } catch (Exception unreadable) {
         // Shown as empty; loading it will say what is wrong.
      }
      known = new Saved(on, time);
      read.put(name, known);
      return known;
   }

   private static String when(long time) {
      if (time <= 0) return "never";
      LocalDate day = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate();
      long ago = ChronoUnit.DAYS.between(day, LocalDate.now());
      return ago <= 0 ? "today" : ago == 1 ? "yesterday" : ago < 7 ? ago + " days ago" : ago < 14 ? "last week" : day.toString();
   }

   private static String savedAt(long time) {
      if (time <= 0) return "Not saved yet";
      ZonedDateTime at = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault());
      String clock = String.format(Locale.ROOT, "%02d:%02d", at.getHour(), at.getMinute());
      return "Saved " + when(time) + " at " + clock;
   }

   @Override
   void body() {
      // The menu layout is saved in the same folder; it is not a config.
      List<String> names = new ArrayList<>();
      for (Object entry : (List<?>) configs().computeList()) {
         if (!"gui".equals(String.valueOf(entry))) names.add(String.valueOf(entry));
      }
      // "default" is not a file: it stands for what is on now, which the client saves by itself.
      names.remove("default");
      names.add(0, "default");
      if (!names.contains(chosen)) chosen = "default";
      if (!names.contains(GuiState.get().activeConfig)) GuiState.get().activeConfig = "default";
      heading("Configs", note.isEmpty() ? names.size() - 1 + (names.size() == 2 ? " saved setup" : " saved setups") : note);

      input(81, 66, 250, 0xf067, "Name a new config");
      button(337, 67, 70, 24, "Save", 0, 1, this::saveNew);
      button(413, 67, 95, 24, "Paste config", 0xf0c7, 0, () -> {
         String name = configs().computeString2(search.isBlank() ? null : search.trim(), client.keyboard.getClipboard());
         note = name == null ? "The clipboard is not a config" : "Imported " + name;
         if (name != null) chosen = name;
      });

      beginScroll(81, 102, 427, 240, list);
      for (int i = 0; i < names.size(); i++) {
         String name = names.get(i);
         float y = 102 + i * 46 - list.offset;
         if (y + 40 < 102 || y > 342) continue;
         boolean active = name.equals(GuiState.get().activeConfig);
         card(81, y, 427, 40, name.equals(chosen));
         round(89, y + 8, 26, 26, 9, active ? accent() : 0xFF1E1E25);
         glyph(0xf07b, 96, y + 15, 12, active ? onAccent() : 0xFF90909A);
         label(cut(name, 270, 10), 123, y + 8, 10, WHITE);
         Saved saved = saved(name);
         String line = name.equals("default") ? "Saved automatically"
               : saved.on().size() + (saved.on().size() == 1 ? " module on · " : " modules on · ") + when(saved.time());
         label(line, 123, y + 22, 7.5F, FAINT);
         if (active) {
            round(448, y + 11, 52, 18, 99, 0xFF22222A);
            round(456, y + 17.5F, 5, 5, 99, WHITE);
            label("Active", 465, y + 14.5F, 7.5F, WHITE);
         }
         hit(81, y, 427, 40, () -> {
            chosen = name;
            confirm = "";
            chips.offset = 0;
         });
      }
      endScroll();
      list.clamp(names.size() * 46 - 6, 240);

      side(522, 58, 252, 281);
      boolean current = chosen.equals("default");
      Saved saved = current ? new Saved(enabled(), 0) : saved(chosen);
      bold(cut(chosen, 224, 14), 536, 70, 14, WHITE);
      label(current ? "What is on right now" : savedAt(saved.time()), 536, 90, 7.5F, MUTED);
      label("T U R N E D   O N", 537, 109, 7, 0xFF6C6C74);
      beginScroll(532, 121, 236, 106, chips);
      float x = 536, y = 123 - chips.offset;
      for (String name : saved.on()) {
         float w = labelWidth(name, 7.5F) + 18;
         if (x + w > 764) {
            x = 536;
            y += 22;
         }
         round(x, y, w, 18, 99, 0xFF1D1D24);
         label(name, x + 9, y + 3.75F, 7.5F, WHITE);
         x += w + 5;
      }
      if (saved.on().isEmpty()) label("Nothing", 536, 126, 8, FAINT);
      endScroll();
      chips.clamp(y + chips.offset + 18 - 123, 102);

      String name = chosen;
      if (current) {
         button(536, 234, 224, 28, "Save as a new config", 0, 1, this::saveNew);
         label("Type a name in the box, then save.", 536, 270, 7.5F, FAINT);
         return;
      }
      button(536, 234, 224, 28, "Load this config", 0, 1, () -> {
         configs().updateState6(name);
         GuiState.get().activeConfig = name;
         note = "Loaded " + name;
      });
      button(536, 268, 109, 24, "Share", 0xf0c7, 0, () -> {
         String json = configs().computeString(name);
         if (json != null) client.keyboard.setClipboard(json);
         note = json != null ? "Copied " + name + " to the clipboard" : "Could not read " + name;
      });
      button(651, 268, 109, 24, "Overwrite", 0xe00b, 0, () -> {
         configs().updateState2(name);
         note = "Saved over " + name;
      });
      {
         button(536, 298, 224, 24, confirm.equals(name) ? "Tap again to delete" : "Delete", 0xf00d, 2, () -> {
            if (!confirm.equals(name)) {
               confirm = name;
               return;
            }
            configs().updateState5(name);
            if (name.equals(GuiState.get().activeConfig)) GuiState.get().activeConfig = "default";
            note = "Deleted " + name;
            confirm = "";
         });
      }
   }

   private static List<String> enabled() {
      List<String> on = new ArrayList<>();
      for (ModuleCategory category : categories()) {
         for (Module module : modules(category)) if (module.isEnabled()) on.add(module.getName());
      }
      return on;
   }

   private void saveNew() {
      String name = search.trim().replaceAll("[^\\p{L}\\p{N} _.-]", "");
      if (name.isEmpty() || name.equals("gui") || name.equals("default")) {
         note = "Type a name first";
         typingSearch = true;
         return;
      }
      configs().updateState2(name);
      chosen = name;
      note = "Saved " + name;
      search = "";
   }
}
