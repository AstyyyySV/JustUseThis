package cc.jtu;

import cc.jtu.script.ScriptModule;
import cc.jtu.script.Scripts;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.client.input.KeyInput;

/** The script files on the left, the chosen one on the right. */
public final class ScriptsScreen extends RailScreen {
   private static final Scroll list = new Scroll();
   private static final Scroll options = new Scroll();
   private static String chosen = "";
   private static boolean templates;
   private static int template;

   static final String[][] TEMPLATES = {
      {"Empty", "A name and a description", "name = \"My Script\"\ndescription = \"What it does\"\n"},
      {"HUD text", "HUD · writes on the screen",
            "name = \"My HUD\"\ndescription = \"Text on screen\"\n\nfunction onRender()\n  hud.text(\"Hello\", 4, 4, 0xFFFFFF)\nend\n"},
      {"Health box", "HUD · health and combo",
            "name = \"Health Box\"\ndescription = \"HUD · health and combo\"\n\nfunction onRender()\n  hud.rect(4, 90, 110, 26, 0xC0101014)\n"
                  + "  hud.text(\"HP \" .. player.health(), 9, 94)\n  hud.text(\"Combo \" .. player.combo(), 9, 104)\nend\n"},
      {"Tick", "Utility · runs 20 times a second",
            "name = \"My Tick\"\ndescription = \"Runs 20 times a second\"\n\nfunction onEnable()\n  print(\"on\")\nend\n\nfunction onTick()\nend\n"},
      {"On hit", "Combat · reacts to your hits",
            "name = \"My Combat\"\ndescription = \"Reacts to your hits\"\n\nfunction onAttack(target)\n  print(\"hit \" .. target.name)\nend\n"}};

   private String confirm = "";
   private boolean waiting;

   @Override
   String page() {
      return "Scripts";
   }

   private static List<String> files() {
      List<String> names = new ArrayList<>();
      try (Stream<Path> paths = Files.list(Scripts.folder())) {
         paths.map(path -> path.getFileName().toString()).filter(n -> n.endsWith(".lua") || n.endsWith(".luau")).sorted().forEach(names::add);
      } catch (IOException missing) {
         // No folder yet: nothing to list.
      }
      return names;
   }

   static ScriptModule module(String file) {
      for (Module module : modules(ModuleCategory.SCRIPTS)) {
         if (module instanceof ScriptModule script && script.file().equals(file)) return script;
      }
      return null;
   }

   static void reload() {
      JtuClient.INSTANCE.getModuleManager().reloadScripts();
   }

   /** Writes a new file that does not overwrite anything. Returns its name, or null. */
   static String create(String base, String code) {
      Path path = Scripts.folder().resolve(base + ".lua");
      for (int i = 2; Files.exists(path); i++) path = Scripts.folder().resolve(base + "_" + i + ".lua");
      try {
         Files.createDirectories(path.getParent());
         Files.writeString(path, code);
      } catch (IOException failure) {
         Scripts.log(failure.getMessage());
         return null;
      }
      reload();
      return path.getFileName().toString();
   }

   private void edit(String file) {
      if (file == null) return;
      chosen = file;
      client.setScreen(new IdeScreen(file));
   }

   @Override
   void rail() {
      ModuleCategory[] categories = {ModuleCategory.COMBAT, ModuleCategory.MOVEMENT, ModuleCategory.PLAYER, ModuleCategory.RENDER,
            ModuleCategory.CLIENT};
      for (int i = 0; i < categories.length; i++) {
         ModuleCategory category = categories[i];
         railItem(category.getName(), categoryIcon(category), 46 + i * 43, 38, false, () -> PanelScreen.open(category));
      }
      railItem("Scripts", 0xe014, 46 + 5 * 43, 38, true, () -> {});
      glyph(0xf013, 33.5F, 314, 15, 0xFF70707A);
      hit(19, 308, 44, 28, () -> client.setScreen(new ConfigsScreen()));
   }

   @Override
   void body() {
      bold("Scripts", 81, 21, 18, WHITE);
      float x = 92 + boldWidth("Scripts", 18) + 6;
      float mine = labelWidth("Mine", 8.5F) + 20, other = labelWidth("Templates", 8.5F) + 20;
      box(x, 20, mine + other + 4, 25, 99, 0xFF08080A, 0xFF222228);
      segment("Mine", x + 2, mine, !templates, () -> templates = false);
      segment("Templates", x + 2 + mine, other, templates, () -> templates = true);
      input(611, 20, 132, 0xf002, "Search");
      closeButton(751, 20);

      button(81, 54, 92, 24, "New script", 0xf067, 1, () -> edit(create("new_script", TEMPLATES[0][2])));
      button(179, 54, 74, 24, "Paste", 0xf0c7, 0, () -> {
         String text = client.keyboard.getClipboard();
         if (!text.isBlank()) edit(create("pasted", text));
      });
      button(259, 54, 96, 24, "Reload all", 0xe00b, 0, ScriptsScreen::reload);

      if (templates) templates();
      else mine();
   }

   private void segment(String name, float x, float w, boolean on, Runnable tap) {
      if (on) round(x, 23, w, 19, 99, accent());
      label(name, x + 10, 26.5F, 8.5F, on ? onAccent() : 0xFF80808A);
      hit(x, 20, w, 25, tap);
   }

   private void entry(float y, String title, String sub, boolean lit, boolean picked) {
      card(81, y, 440, 44, picked);
      round(90, y + 9, 27, 27, 9, lit ? accent() : 0xFF1F1F27);
      glyph(0xe014, 97.5F, y + 16.5F, 12, lit ? onAccent() : 0xFF90909A);
      bold(cut(title, 270, 10), 125, y + 9, 10, WHITE);
      label(cut(sub, 280, 7.5F), 125, y + 25, 7.5F, sub.startsWith("Has an error") ? CARMINE : 0xFF70707A);
   }

   private void mine() {
      String query = search.toLowerCase(Locale.ROOT);
      List<String> names = new ArrayList<>();
      for (String file : files()) {
         ScriptModule module = module(file);
         if ((file + (module == null ? "" : module.getName())).toLowerCase(Locale.ROOT).contains(query)) names.add(file);
      }
      if (!names.contains(chosen)) chosen = names.isEmpty() ? "" : names.get(0);
      beginScroll(81, 87, 440, 258, list);
      for (int i = 0; i < names.size(); i++) {
         String file = names.get(i);
         ScriptModule module = module(file);
         float y = 87 + i * 50 - list.offset;
         if (y + 44 < 87 || y > 345) continue;
         entry(y, module != null ? module.getName() : file, module != null ? module.getDescription() : "Has an error · open it to fix",
               module != null && module.isEnabled(), file.equals(chosen));
         Runnable pick = () -> {
            chosen = file;
            confirm = "";
            waiting = false;
            options.offset = 0;
         };
         hit(81, y, 440, 44, pick);
         if (module != null) {
            if (module.getKeyCode() > 0) {
               String key = BindsScreen.name(module.getKeyCode());
               float w = Math.max(20, labelWidth(key, 8) + 10);
               round(440 - w, y + 13, w, 18, 5, 0xFF24242C);
               label(key, 440 - w / 2 - labelWidth(key, 8) / 2, y + 16.5F, 8, WHITE);
            }
            toggle(450, y + 13.5F, module.isEnabled());
            hit(446, y + 6, 38, 32, module::toggle);
         }
         glyph(0xf013, 497, y + 16.5F, 11, 0xFF90909A);
         hit(490, y + 8, 26, 28, pick);
      }
      endScroll();
      list.clamp(names.size() * 50 - 6, 258);
      if (names.isEmpty()) label("No scripts yet: tap New script or pick a template", 85, 96, 8.5F, FAINT);
      detail();
   }

   private void detail() {
      side(532, 54, 244, 287);
      if (chosen.isEmpty()) return;
      String file = chosen;
      ScriptModule module = module(file);
      bold(cut(module != null ? module.getName() : file, 216, 13), 545, 65, 13, WHITE);
      boolean failed = module != null && Scripts.console().stream().anyMatch(line -> line.startsWith("[" + module.getName() + "]"));
      label(module == null ? "Did not load · see the editor" : module.runs() + (failed ? " · had an error" : " · no errors"),
            545, 85, 7.5F, module == null || failed ? CARMINE : MUTED);
      button(545, 103, 218, 28, "Open in editor", 0xe014, 1, () -> edit(file));
      label("S E T T I N G S   F R O M   T H E   S C R I P T", 546, 141, 6, 0xFF6C6C74);
      round(542, 154, 224, 62, 10, 0xFF15151A);
      if (module != null) {
         beginScroll(542, 155, 224, 60, options);
         float used = compactRows(module, 548, 160 - options.offset, 212, module.getKeybind());
         if (used == 0) label("This script has no settings", 548, 160, 8, FAINT);
         endScroll();
         options.clamp(used + 8, 60);

         label("Keybind", 546, 227, 8.5F, 0xFFB7B7BE);
         String key = waiting ? "press.." : BindsScreen.name(module.getKeyCode());
         float w = Math.max(42, labelWidth(key, 7.5F) + 12);
         round(763 - w, 224, w, 18, 5, waiting ? accent() : 0xFF24242C);
         label(key, 763 - w / 2 - labelWidth(key, 7.5F) / 2, 228, 7.5F, waiting ? onAccent() : WHITE);
         hit(760 - w, 222, w + 6, 22, () -> {
            if (waiting) module.setKeyCode(-1);
            waiting = !waiting;
         });
         label("Start with the game", 546, 249, 8.5F, 0xFFB7B7BE);
         boolean starts = !GuiState.get().manualScripts.contains(file);
         pip(739, 248, starts);
         hit(542, 244, 224, 22, () -> {
            if (starts) GuiState.get().manualScripts.add(file);
            else GuiState.get().manualScripts.remove(file);
         });
      }
      button(545, 277, 106, 24, "Duplicate", 0xe011, 0, () -> {
         try {
            String base = file.substring(0, file.lastIndexOf('.'));
            String made = create(base + "_copy", Files.readString(Scripts.folder().resolve(file)));
            if (made != null) chosen = made;
         } catch (IOException failure) {
            Scripts.log(failure.getMessage());
         }
      });
      button(657, 277, 106, 24, "Share", 0xf0c7, 0, () -> {
         try {
            client.keyboard.setClipboard(Files.readString(Scripts.folder().resolve(file)));
            Scripts.log("Copied " + file);
         } catch (IOException failure) {
            Scripts.log(failure.getMessage());
         }
      });
      button(545, 307, 218, 24, confirm.equals(file) ? "Tap again to delete" : "Delete", 0xf00d, 2, () -> delete(file));
   }

   private void templates() {
      beginScroll(81, 87, 440, 258, list);
      for (int i = 0; i < TEMPLATES.length; i++) {
         float y = 87 + i * 50 - list.offset;
         int index = i;
         entry(y, TEMPLATES[i][0], TEMPLATES[i][1], false, i == template);
         hit(81, y, 440, 44, () -> template = index);
      }
      endScroll();
      list.clamp(TEMPLATES.length * 50 - 6, 258);

      side(532, 54, 244, 287);
      bold(TEMPLATES[template][0], 545, 65, 13, WHITE);
      label(TEMPLATES[template][1], 545, 85, 7.5F, MUTED);
      button(545, 103, 218, 28, "Use this template", 0xf067, 1, () -> {
         String base = TEMPLATES[template][0].toLowerCase(Locale.ROOT).replace(' ', '_');
         templates = false;
         edit(create(base, TEMPLATES[template][2]));
      });
      round(542, 141, 224, 190, 10, 0xFF15151A);
      beginScroll(542, 141, 224, 190, options);
      String[] lines = TEMPLATES[template][2].split("\n");
      for (int i = 0; i < lines.length; i++) mono(lines[i], 549, 147 + i * 12, 7, 0xFFC4C4CA);
      endScroll();
      options.clamp(0, 190);
   }

   private void delete(String file) {
      if (!confirm.equals(file)) {
         confirm = file;
         return;
      }
      ScriptModule module = module(file);
      if (module != null) module.setEnabled(false);
      try {
         Files.deleteIfExists(Scripts.folder().resolve(file));
      } catch (IOException failure) {
         Scripts.log(failure.getMessage());
      }
      GuiState.get().manualScripts.remove(file);
      confirm = "";
      reload();
   }

   @Override
   public boolean keyPressed(KeyInput input) {
      if (!waiting) return super.keyPressed(input);
      ScriptModule module = module(chosen);
      int key = input.key();
      if (module != null) module.setKeyCode(key == 256 || key == 259 || key == 261 ? -1 : key);
      waiting = false;
      return true;
   }
}
