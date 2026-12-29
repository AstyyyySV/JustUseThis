package cc.jtu;

import cc.jtu.script.ScriptModule;
import cc.jtu.script.Scripts;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** The script files: switch them on, edit them, make new ones. */
public final class ScriptsScreen extends SheetScreen {
   private static final Scroll list = new Scroll();
   private static final String[] TEMPLATES = {"Empty", "HUD text", "Tick", "Combat"};
   private static final String[] CODE = {
      "name = \"My Script\"\ndescription = \"What it does\"\n",
      "name = \"My HUD\"\ndescription = \"Text on screen\"\n\nfunction onRender()\n  draw.text(\"Hello\", 4, 4, 0xFFFFFFFF)\nend\n",
      "name = \"My Tick\"\ndescription = \"Runs 20 times a second\"\n\nfunction onEnable()\n  print(\"on\")\nend\n\nfunction onTick()\nend\n",
      "name = \"My Combat\"\ndescription = \"Reacts to your hits\"\n\nfunction onAttack(target)\n  print(\"hit \" .. target.name)\nend\n"
   };
   private int template;
   private String deleting = "";

   @Override
   String title() {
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

   private static ScriptModule module(String file) {
      for (Module module : modules(ModuleCategory.SCRIPTS)) {
         if (module instanceof ScriptModule script && script.file().equals(file)) return script;
      }
      return null;
   }

   static void reload() {
      JtuClient.INSTANCE.getModuleManager().reloadScripts();
   }

   @Override
   void body(float x, float y, float w, float h) {
      field("new_script", x, y, 180);
      float px = x + 186;
      px += chip("Template: " + TEMPLATES[template], px, y, false, () -> template = (template + 1) % TEMPLATES.length) + 6;
      px += chip("Create", px, y, true, this::create) + 6;
      px += chip("Reload", px, y, false, ScriptsScreen::reload) + 6;
      chip("Copy folder path", px, y, false, () -> client.keyboard.setClipboard(Scripts.folder().toString()));

      List<String> names = files();
      float top = y + 32, view = h - 56;
      beginScroll(x, top, w, view, list);
      for (int i = 0; i < names.size(); i++) {
         String file = names.get(i);
         ScriptModule module = module(file);
         float cy = top + i * 31 - list.offset;
         if (cy + 28 < top || cy > top + view) continue;
         row(x, cy, w);
         icon(0xe014, x + 16, cy + 14, module != null ? WHITE : CARMINE);
         text(fit(module != null ? module.getName() : file, 190), x + 32, cy + 14, WHITE);
         small(fit(module != null ? file + "  -  " + module.getDescription() : file + "  -  has an error", (w - 400) / 0.8F),
               x + 230, cy + 14, module != null ? MUTED : CARMINE);
         float bx = x + w - 40;
         if (module != null) {
            toggle(bx, cy + 5.5F, module.isEnabled());
            hit(bx - 4, cy, 40, 28, module::toggle);
         }
         String label = deleting.equals(file) ? "Sure?" : "Delete";
         bx -= textWidth(label) + 28;
         chip(label, bx, cy + 2, false, () -> delete(file));
         bx -= textWidth("Edit") + 26;
         chip("Edit", bx, cy + 2, true, () -> client.setScreen(new IdeScreen(file)));
      }
      endScroll();
      list.clamp(names.size() * 31, view);
      if (names.isEmpty()) text("No scripts yet: type a name and tap Create", x + 4, top + 14, FAINT);

      List<String> console = Scripts.console();
      String last = console.isEmpty() ? "Console is empty" : console.get(console.size() - 1);
      small(fit(last, w / 0.8F), x + 4, y + h - 8, FAINT);
   }

   private void create() {
      String base = search.trim().replaceAll("[^\\p{L}\\p{N}_-]", "_");
      if (base.isEmpty()) base = "new_script";
      Path path = Scripts.folder().resolve(base + ".lua");
      for (int i = 2; Files.exists(path); i++) path = Scripts.folder().resolve(base + i + ".lua");
      try {
         Files.createDirectories(path.getParent());
         Files.writeString(path, CODE[template]);
      } catch (IOException failure) {
         Scripts.log(failure.getMessage());
         return;
      }
      search = "";
      client.setScreen(new IdeScreen(path.getFileName().toString()));
   }

   private void delete(String file) {
      if (!deleting.equals(file)) {
         deleting = file;
         return;
      }
      ScriptModule module = module(file);
      if (module != null) module.setEnabled(false);
      try {
         Files.deleteIfExists(Scripts.folder().resolve(file));
      } catch (IOException failure) {
         Scripts.log(failure.getMessage());
      }
      deleting = "";
      reload();
   }
}
