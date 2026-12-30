package cc.jtu;

import cc.jtu.script.ScriptModule;
import cc.jtu.script.Scripts;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;

/** The Lua editor: file tabs, highlighting, completion, a key row for phones, console and the API at the side. */
public final class IdeScreen extends GuiBase {
   private static final float LINE = 16.3F;
   private static final Set<String> KEYWORDS = Set.of("and", "break", "do", "else", "elseif", "end", "false", "for",
         "function", "goto", "if", "in", "local", "nil", "not", "or", "repeat", "return", "then", "true", "until", "while");
   private static final Pattern TOKEN = Pattern.compile("--.*|\"(\\\\.|[^\"\\\\])*\"?|'(\\\\.|[^'\\\\])*'?|\\b0x[0-9A-Fa-f]+|\\b\\d+(\\.\\d+)?|[A-Za-z_]\\w*|\\s+|.");
   private static final Pattern TYPED = Pattern.compile("\\b(player|target|combat|move|inv|client|hud|setting)\\.(\\w*)$");
   private static final String[] KEYS = {"Tab", "(", ")", ".", "=", "\"", "{", "}", ",", "..", "end", "◀", "▶"};
   private static final String[] GROUPS = {"player", "target", "combat", "move", "inv", "client", "hud", "setting"};
   /** Group, name, arguments, what it does. */
   private static final String[][] API = {
      {"player", "health", "()", "Health plus absorption"}, {"player", "hunger", "()", "Food level"},
      {"player", "pos", "()", "x, y, z"}, {"player", "yaw", "()", "Where you look, sideways"},
      {"player", "pitch", "()", "Where you look, up and down"}, {"player", "onGround", "()", "True when standing"},
      {"player", "fallDistance", "()", "Blocks fallen"}, {"player", "velocityY", "()", "Vertical speed"},
      {"player", "hurtTime", "()", "Ticks since you were hit"}, {"player", "sprinting", "()", "True while sprinting"},
      {"player", "cooldown", "()", "Attack charge, 0 to 1"}, {"player", "combo", "()", "Your hits in a row"},
      {"player", "comboTaken", "()", "Hits taken in a row"},
      {"target", "nearest", "(range)", "Closest living entity"}, {"target", "players", "(range)", "List of players around"},
      {"target", "looking", "(range)", "What you are aiming at"}, {"target", "opponent", "()", "Who you are fighting"},
      {"target", "get", "(id)", "An entity by its id"},
      {"combat", "allowed", "()", "True where actions work"}, {"combat", "attack", "(id)", "Hit it, within reach"},
      {"combat", "aim", "(id, style, height)", "Turn towards it"},
      {"move", "strafe", "(side, forward, jump)", "Hold movement for a tick"}, {"move", "jump", "()", "Jump"},
      {"move", "sneak", "(ticks)", "Sneak"}, {"move", "wtap", "(ticks)", "Let go of forward"},
      {"move", "stap", "(ticks)", "Tap back"},
      {"inv", "selected", "()", "Hotbar slot, 1 to 9"}, {"inv", "held", "()", "Item id in your hand"},
      {"inv", "find", "(item)", "Hotbar slot of an item"}, {"inv", "select", "(slot)", "Switch slot"},
      {"inv", "use", "()", "Use the held item"},
      {"client", "ticks", "()", "Ticks counted"}, {"client", "fps", "()", "Frames per second"},
      {"client", "say", "(text)", "Chat or command"}, {"client", "enabled", "(name)", "Is a module on"},
      {"client", "setEnabled", "(name, on)", "Switch a module"},
      {"hud", "text", "(text, x, y, color)", "Write on the screen"}, {"hud", "rect", "(x, y, w, h, color)", "Filled box"},
      {"hud", "width", "()", "Screen width"}, {"hud", "height", "()", "Screen height"},
      {"hud", "textWidth", "(text)", "Width of a text"},
      {"setting", "toggle", "(name, default)", "A switch in the menu"},
      {"setting", "slider", "(name, min, max, default, step)", "A slider"},
      {"setting", "choice", "(name, {..}, default)", "A list to pick from"}};
   private static final LinkedHashSet<String> open = new LinkedHashSet<>();
   private static String group = "target";

   private final String file;
   private final List<String> lines = new ArrayList<>();
   private final ArrayDeque<String> history = new ArrayDeque<>();
   private final Scroll scroll = new Scroll();
   private final Scroll docs = new Scroll();
   private int row, column, errorLine = -1, entry;
   private boolean changed, follow = true;
   private float sideways, advance = 5.4F;

   IdeScreen(String file) {
      this.file = file;
      skipIntro();
      open.add(file);
      try {
         load(Files.readString(path()).replace("\t", "  "));
      } catch (IOException failure) {
         lines.add("");
         Scripts.log(failure.getMessage());
      }
   }

   private Path path() {
      return Scripts.folder().resolve(file);
   }

   private void load(String code) {
      lines.clear();
      for (String line : code.replace("\r", "").split("\n", -1)) lines.add(line);
   }

   private String code() {
      return String.join("\n", lines);
   }

   @Override
   String style() {
      return ClickGuiModule.guiStyle.getSelected();
   }

   private void save() {
      try {
         Files.writeString(path(), code());
         changed = false;
      } catch (IOException failure) {
         Scripts.log("Could not save: " + failure.getMessage());
      }
   }

   private void run() {
      save();
      int before = Scripts.console().size();
      ScriptsScreen.reload();
      errorLine = -1;
      ScriptModule found = null;
      for (Module module : modules(ModuleCategory.SCRIPTS)) {
         if (module instanceof ScriptModule script && script.file().equals(file)) found = script;
      }
      if (found != null) {
         // Off and on again, so onEnable runs the new code.
         found.setEnabled(false);
         found.setEnabled(true);
         Scripts.log("Running " + found.getName());
         return;
      }
      List<String> console = Scripts.console();
      for (int i = console.size() - 1; i >= Math.max(0, before - 1); i--) {
         Matcher at = Pattern.compile(Pattern.quote(file) + ":(\\d+)").matcher(console.get(i));
         if (at.find()) {
            errorLine = Integer.parseInt(at.group(1)) - 1;
            row = Math.max(0, Math.min(errorLine, lines.size() - 1));
            column = 0;
            follow = true;
            break;
         }
      }
   }

   // ---- editing -----------------------------------------------------------------------------

   private void remember() {
      history.push(row + ":" + column + ":" + code());
      if (history.size() > 100) history.removeLast();
      changed = true;
      follow = true;
      errorLine = -1;
   }

   private void undo() {
      if (history.isEmpty()) return;
      String[] state = history.pop().split(":", 3);
      load(state[2]);
      row = Integer.parseInt(state[0]);
      column = Integer.parseInt(state[1]);
      changed = follow = true;
   }

   private void insert(String added) {
      remember();
      String line = lines.get(row), head = line.substring(0, column), tail = line.substring(column);
      String[] parts = added.replace("\r", "").replace("\t", "  ").split("\n", -1);
      if (parts.length == 1) {
         lines.set(row, head + parts[0] + tail);
         column += parts[0].length();
         return;
      }
      lines.set(row, head + parts[0]);
      for (int i = 1; i < parts.length; i++) lines.add(row + i, parts[i]);
      row += parts.length - 1;
      column = lines.get(row).length();
      lines.set(row, lines.get(row) + tail);
   }

   private void enter() {
      remember();
      String line = lines.get(row), head = line.substring(0, column);
      int indent = 0;
      while (indent < head.length() && head.charAt(indent) == ' ') indent++;
      String trimmed = head.trim();
      if (trimmed.endsWith("then") || trimmed.endsWith("do") || trimmed.endsWith("else") || trimmed.endsWith("{")
            || trimmed.startsWith("function") || trimmed.startsWith("local function")) indent += 2;
      lines.set(row, head);
      lines.add(row + 1, " ".repeat(indent) + line.substring(column));
      row++;
      column = indent;
   }

   private void backspace() {
      if (column > 0) {
         remember();
         String line = lines.get(row);
         lines.set(row, line.substring(0, column - 1) + line.substring(column));
         column--;
      } else if (row > 0) {
         remember();
         column = lines.get(row - 1).length();
         lines.set(row - 1, lines.get(row - 1) + lines.remove(row));
         row--;
      }
   }

   private void move(int rows, int columns) {
      follow = true;
      row = Math.max(0, Math.min(lines.size() - 1, row + rows));
      column += columns;
      if (column < 0 && row > 0) column = lines.get(--row).length();
      else if (column > lines.get(row).length() && columns > 0 && row < lines.size() - 1) {
         row++;
         column = 0;
      }
      column = Math.max(0, Math.min(column, lines.get(row).length()));
   }

   // ---- completion and formatting -------------------------------------------------------------

   /** The functions that finish what is typed before the cursor. */
   private List<String[]> matches() {
      Matcher typed = TYPED.matcher(lines.get(row).substring(0, column));
      List<String[]> found = new ArrayList<>();
      if (!typed.find()) return found;
      for (String[] api : API) {
         if (api[0].equals(typed.group(1)) && api[1].startsWith(typed.group(2)) && !api[1].equals(typed.group(2))) found.add(api);
      }
      return found;
   }

   private void complete(String[] api) {
      Matcher typed = TYPED.matcher(lines.get(row).substring(0, column));
      if (!typed.find()) return;
      insert(api[1].substring(typed.group(2).length()) + (api[2].equals("()") ? "()" : "("));
   }

   /** Indents every line by the blocks it is inside. */
   private void format() {
      remember();
      int depth = 0;
      for (int i = 0; i < lines.size(); i++) {
         String line = lines.get(i).trim();
         int change = 0;
         Matcher token = TOKEN.matcher(line);
         while (token.find()) {
            String part = token.group();
            if (part.equals("function") || part.equals("if") || part.equals("do") || part.equals("repeat") || part.equals("{")) change++;
            else if (part.equals("end") || part.equals("until") || part.equals("}")) change--;
         }
         boolean back = line.startsWith("end") || line.startsWith("until") || line.startsWith("}") || line.startsWith("else");
         lines.set(i, line.isEmpty() ? "" : "  ".repeat(Math.max(0, depth - (back ? 1 : 0))) + line);
         depth = Math.max(0, depth + change);
      }
      column = Math.min(column, lines.get(row).length());
   }

   private void show(String other) {
      client.setScreen(new IdeScreen(other));
   }

   private void closeTab(String name) {
      if (name.equals(file) && changed) save();
      open.remove(name);
      if (!name.equals(file)) return;
      if (open.isEmpty()) client.setScreen(new ScriptsScreen());
      else show(open.iterator().next());
   }

   private void key(String key) {
      switch (key) {
         case "Tab" -> {
            List<String[]> found = matches();
            if (found.isEmpty()) insert("  ");
            else complete(found.get(0));
         }
         case "◀" -> move(0, -1);
         case "▶" -> move(0, 1);
         default -> insert(key);
      }
   }

   @Override
   public boolean keyPressed(KeyInput input) {
      int key = input.key();
      boolean control = (input.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0;
      if (typingSearch) {
         if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) typingSearch = false;
         else if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) search = search.substring(0, search.length() - 1);
         return true;
      }
      if (key == GLFW.GLFW_KEY_ESCAPE) client.setScreen(new ScriptsScreen());
      else if (control && key == GLFW.GLFW_KEY_S) save();
      else if (control && key == GLFW.GLFW_KEY_Z) undo();
      else if (control && key == GLFW.GLFW_KEY_V) insert(client.keyboard.getClipboard());
      else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) enter();
      else if (key == GLFW.GLFW_KEY_BACKSPACE) backspace();
      else if (key == GLFW.GLFW_KEY_DELETE) {
         if (column < lines.get(row).length()) {
            column++;
            backspace();
         }
      } else if (key == GLFW.GLFW_KEY_TAB) key("Tab");
      else if (key == GLFW.GLFW_KEY_LEFT) move(0, -1);
      else if (key == GLFW.GLFW_KEY_RIGHT) move(0, 1);
      else if (key == GLFW.GLFW_KEY_UP) move(-1, 0);
      else if (key == GLFW.GLFW_KEY_DOWN) move(1, 0);
      else if (key == GLFW.GLFW_KEY_HOME) column = 0;
      else if (key == GLFW.GLFW_KEY_END) column = lines.get(row).length();
      return true;
   }

   @Override
   public boolean charTyped(CharInput input) {
      if (input.codepoint() < 32) return false;
      String typed = new String(Character.toChars(input.codepoint()));
      if (typingSearch) search += typed;
      else insert(typed);
      return true;
   }

   @Override
   public void removed() {
      // Leaving never loses what was typed.
      if (changed) save();
      super.removed();
   }

   // ---- drawing -----------------------------------------------------------------------------

   @Override
   void draw() {
      float w = vw(), h = vh(), side = w < 700 ? 190 : 220, right = w - side;
      float consoleTop = h - 82, keysTop = h - 32;
      round(0, 0, w, h, 0, 0xFF0A0A0D);
      hit(0, 0, w, h, () -> {});
      editor(right, consoleTop);
      console(right, consoleTop);
      keys(right, keysTop);
      reference(right, side);
      topBar(w);
      popup(right, consoleTop);
   }

   private void topBar(float w) {
      round(0, 0, w, 32, 0, 0xFF111116);
      round(0, 31, w, 1, 0, 0xFF23232B);
      round(8, 5, 22, 22, 99, 0xFF1D1D24);
      mono("‹", 16, 9, 11, 0xFFF4F4F2);
      hit(4, 2, 30, 28, () -> client.setScreen(new ScriptsScreen()));
      open.removeIf(name -> !Files.exists(Scripts.folder().resolve(name)));
      open.add(file);
      float x = 38, limit = w - 262;
      List<String> names = new ArrayList<>(open);
      int fit = Math.max(1, (int) ((limit - x - 24) / 108));
      int from = Math.max(0, names.indexOf(file) - fit + 1);
      for (int i = from; i < names.size() && i < from + fit; i++) {
         String name = names.get(i);
         boolean current = name.equals(file);
         if (current) {
            round(x, 6, 104, 26, 8, 0xFF0A0A0D);
            round(x, 20, 104, 12, 0, 0xFF0A0A0D);
         }
         label(cut(name + (current && changed ? " *" : ""), 78, 8), x + 9, 13.5F, 8, current ? 0xFFFFFFFF : 0xFF70707A);
         mono("×", x + 89, 13.5F, 8, 0xFF70707A);
         hit(x, 6, 84, 26, () -> {
            if (!name.equals(file)) show(name);
         });
         hit(x + 84, 6, 20, 26, () -> closeTab(name));
         x += 108;
      }
      label("+", x + 6, 8, 12, 0xFF90909A);
      hit(x, 4, 24, 26, () -> {
         String made = ScriptsScreen.create("new_script", ScriptsScreen.TEMPLATES[0][2]);
         if (made != null) show(made);
      });
      button(w - 260, 5, 52, 22, "Undo", 0xe00c, 0, this::undo);
      button(w - 202, 5, 58, 22, "Format", 0xe011, 0, this::format);
      button(w - 138, 5, 56, 22, "Save", 0xf0c7, 0, this::save);
      round(w - 76, 5, 68, 22, 99, accent());
      mono("▶", w - 62, 10.5F, 8, onAccent());
      label("Run", w - 50, 10, 8.5F, onAccent());
      hit(w - 76, 3, 68, 26, this::run);
   }

   private void editor(float right, float bottom) {
      advance = monoWidth("0000000000", 9) / 10;
      float view = bottom - 32, left = 46, room = right - left - 8;
      round(0, 32, 36, view, 0, 0xFF0D0D11);
      float cursor = column * advance;
      if (follow) {
         if (row * LINE < scroll.offset) scroll.offset = row * LINE;
         if ((row + 1) * LINE > scroll.offset + view - 8) scroll.offset = (row + 1) * LINE - view + 8;
         sideways = Math.max(0, cursor - room + 24);
         follow = false;
      }
      scroll.clamp(lines.size() * LINE + view / 2, view);
      beginScroll(0, 32, right, view, scroll);
      for (int i = 0; i < lines.size(); i++) {
         float y = 36 + i * LINE - scroll.offset;
         if (y + LINE < 32 || y > bottom) continue;
         if (i == errorLine) round(36, y, right - 36, LINE, 0, 0x40DC143C);
         else if (i == row) round(36, y, right - 36, LINE, 0, 0xFF16161D);
         Matcher token = TOKEN.matcher(lines.get(i));
         while (token.find()) {
            float x = left - sideways + token.start() * advance;
            if (x > right) break;
            String part = token.group();
            if (!part.isBlank() && x >= 36) mono(part, x, y + 2, 9, color(part, lines.get(i), token.end()));
         }
         if (i == row && !typingSearch && System.currentTimeMillis() % 1000 < 600) {
            round(left - sideways + cursor, y + 2, 1.2F, LINE - 4, 0, 0xFFFFFFFF);
         }
         String number = String.valueOf(i + 1);
         mono(number, 28 - monoWidth(number, 8), y + 2.5F, 8, 0xFF4C4C57);
         int index = i;
         hit(0, y, right, LINE, () -> {
            typingSearch = false;
            row = index;
            column = Math.max(0, Math.min(lines.get(row).length(), Math.round((mx - left + sideways) / advance)));
         });
      }
      endScroll();
   }

   private void popup(float right, float bottom) {
      List<String[]> found = matches();
      if (found.isEmpty() || typingSearch) return;
      int shown = Math.min(4, found.size());
      float high = shown * 19 + 6;
      float x = Math.max(40, Math.min(right - 212, 46 - sideways + column * advance - 20));
      float y = 36 + (row + 1) * LINE - scroll.offset;
      if (y + high > bottom) y -= LINE + high;
      box(x, y, 206, high, 9, 0xFF17171E, 0xFF44444F);
      hit(x, y, 206, high, () -> {});
      for (int i = 0; i < shown; i++) {
         String[] api = found.get(i);
         float at = y + 3 + i * 19;
         if (i == 0) round(x + 3, at, 200, 17, 6, 0xFF2A2A35);
         mono(api[1], x + 11, at + 3, 8.5F, 0xFFFFFFFF);
         mono(cut(api[2], 118, 7.5F), x + 78, at + 3, 8.5F, 0xFF80808A);
         hit(x, at, 206, 19, () -> complete(api));
      }
   }

   private void console(float right, float top) {
      round(0, top, right, 50, 0, 0xFF08080B);
      round(0, top, right, 1, 0, 0xFF23232B);
      label("C O N S O L E", 10, top + 4, 7, 0xFF6C6C74);
      label("Clear", right - 34, top + 4, 7.5F, 0xFF80808A);
      hit(right - 44, top, 44, 18, Scripts::clear);
      List<String> console = Scripts.console();
      for (int i = 0; i < Math.min(2, console.size()); i++) {
         String line = console.get(console.size() - Math.min(2, console.size()) + i);
         boolean bad = line.startsWith("[") || line.startsWith("Script") || line.startsWith("Could not") || line.contains(".lua:");
         float y = top + 18 + i * 14;
         mono(bad ? "✕" : "✓", 10, y, 8, bad ? 0xFFFF5C76 : 0xFFA9D8B8);
         int most = (int) ((right - 34) / monoWidth("0", 8));
         mono(line.length() > most ? line.substring(0, most) : line, 22, y, 8, bad ? 0xFFFF5C76 : 0xFFA9D8B8);
      }
   }

   private void keys(float right, float top) {
      round(0, top, right, 32, 0, 0xFF141419);
      round(0, top, right, 1, 0, 0xFF23232B);
      float step = Math.min(44, (right - 8) / KEYS.length);
      for (int i = 0; i < KEYS.length; i++) {
         String key = KEYS[i];
         float x = 6 + i * step;
         round(x, top + 4, step - 4, 24, 7, over(x, top + 4, step - 4, 24) ? 0xFF30303A : 0xFF22222A);
         mono(key, x + (step - 4) / 2 - monoWidth(key, 9) / 2, top + 10, 9, 0xFFF4F4F2);
         hit(x, top + 2, step - 2, 28, () -> {
            typingSearch = false;
            key(key);
         });
      }
   }

   private void reference(float x, float side) {
      float h = vh(), w = side - 16;
      round(x, 32, side, h - 32, 0, 0xFF101015);
      round(x, 32, 1, h - 32, 0, 0xFF23232B);
      input(x + 10, 40, w - 4, 0xf002, "Search the API");
      String query = search.toLowerCase(java.util.Locale.ROOT);
      List<String[]> shown = new ArrayList<>();
      for (String[] api : API) {
         if (query.isEmpty() ? api[0].equals(group) : (api[0] + "." + api[1] + " " + api[3]).toLowerCase(java.util.Locale.ROOT).contains(query)) shown.add(api);
      }
      entry = Math.max(0, Math.min(entry, shown.size() - 1));
      label(query.isEmpty() ? spaced(group) : "F O U N D", x + 12, 75, 7, 0xFF6C6C74);
      float bottom = h - 34, others = bottom - 90;
      beginScroll(x + 4, 87, side - 8, others - 92, docs);
      for (int i = 0; i < shown.size(); i++) {
         String[] api = shown.get(i);
         float y = 88 + i * 36 - docs.offset;
         if (y + 31 < 87 || y > others) continue;
         if (i == entry) box(x + 8, y, w, 31, 8, 0xFF17171D, 0xFF2A2A33);
         mono(cut(api[0] + "." + api[1] + api[2], w * 0.92F, 8), x + 16, y + 4, 8, 0xFF9DB8FF);
         label(api[3], x + 16, y + 18, 7, 0xFF83838C);
         int index = i;
         hit(x + 8, y, w, 34, () -> entry = index);
      }
      endScroll();
      docs.clamp(shown.size() * 36, others - 92);
      label("O T H E R   G R O U P S", x + 12, others + 1, 7, 0xFF6C6C74);
      float cw = (w - 16) / 3;
      int n = 0;
      for (String name : GROUPS) {
         if (name.equals(group)) continue;
         float cx = x + 10 + n % 3 * (cw + 6), cy = others + 15 + n / 3 * 22;
         round(cx, cy, cw, 18, 99, over(cx, cy, cw, 18) ? 0xFF2A2A35 : 0xFF1D1D24);
         label(name, cx + cw / 2 - labelWidth(name, 8) / 2, cy + 3.5F, 8, 0xFFF4F4F2);
         hit(cx, cy, cw, 20, () -> {
            group = name;
            search = "";
            typingSearch = false;
            entry = 0;
            docs.offset = 0;
         });
         n++;
      }
      List<String[]> picked = shown;
      button(x + 10, h - 30, w - 4, 22, "Insert example", 0, 0, () -> {
         if (!picked.isEmpty()) insert(example(picked.get(entry)));
      });
   }

   private static String spaced(String word) {
      return String.join(" ", word.toUpperCase(java.util.Locale.ROOT).split(""));
   }

   private static String example(String[] api) {
      String call = api[0] + "." + api[1];
      return switch (call) {
         case "target.nearest" -> "local enemy = target.nearest(6)";
         case "target.players" -> "local around = target.players(32)";
         case "target.looking" -> "local aimed = target.looking(3)";
         case "combat.attack" -> "if enemy then combat.attack(enemy.id) end";
         case "combat.aim" -> "if enemy then combat.aim(enemy.id, \"Smooth\", 0.65) end";
         case "move.strafe" -> "move.strafe(1, 1, false)";
         case "hud.text" -> "hud.text(\"Hello\", 4, 4, 0xFFFFFF)";
         case "hud.rect" -> "hud.rect(4, 4, 100, 20, 0xC0101014)";
         case "setting.toggle" -> "local show = setting.toggle(\"Show\", true)";
         case "setting.slider" -> "local y = setting.slider(\"Height\", 40, 300, 90, 5)";
         case "setting.choice" -> "local mode = setting.choice(\"Mode\", {\"A\", \"B\"}, \"A\")";
         default -> api[2].equals("()") ? call + "()" : call + "(";
      };
   }

   private static int color(String part, String line, int end) {
      char first = part.charAt(0);
      if (part.startsWith("--")) return 0xFF5E6470;
      if (first == '"' || first == '\'') return 0xFFA9D8B8;
      if (Character.isDigit(first)) return 0xFFE5C07B;
      if (KEYWORDS.contains(part)) return 0xFFFF5C76;
      if (Character.isLetter(first) && (end < line.length() && line.charAt(end) == '(' || line.startsWith(part + " = "))) return 0xFF9DB8FF;
      return 0xFFD8D8DE;
   }
}
