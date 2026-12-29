package cc.jtu;

import cc.jtu.script.ScriptModule;
import cc.jtu.script.Scripts;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;

/** A small Lua editor: highlighting, a key row for phones, console, and save and run. */
public final class IdeScreen extends GuiBase {
   private static final float LINE = 12.0F;
   private static final Set<String> KEYWORDS = Set.of("and", "break", "do", "else", "elseif", "end", "false", "for",
         "function", "goto", "if", "in", "local", "nil", "not", "or", "repeat", "return", "then", "true", "until", "while");
   private static final Pattern TOKEN = Pattern.compile("--.*|\"(\\\\.|[^\"\\\\])*\"?|'(\\\\.|[^'\\\\])*'?|\\b0x[0-9A-Fa-f]+|\\b\\d+(\\.\\d+)?|[A-Za-z_]\\w*|\\s+|.");
   private static final String[] KEYS = {"Tab", "(", ")", "\"", "=", ",", ".", ":", "+", "-", "{", "}", "<", ">", "Undo", "Paste"};

   private final String file;
   private final List<String> lines = new ArrayList<>();
   private final ArrayDeque<String> history = new ArrayDeque<>();
   private final Scroll scroll = new Scroll();
   private int row, column, errorLine = -1;
   private boolean changed, follow = true;
   private float sideways;

   IdeScreen(String file) {
      this.file = file;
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

   @Override
   public boolean keyPressed(KeyInput input) {
      int key = input.key();
      boolean control = (input.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0;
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
      } else if (key == GLFW.GLFW_KEY_TAB) insert("  ");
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
      insert(new String(Character.toChars(input.codepoint())));
      return true;
   }

   @Override
   public void removed() {
      // Leaving never loses what was typed.
      if (changed) save();
      super.removed();
   }

   // ---- drawing -----------------------------------------------------------------------------

   private float button(String label, float x, float y, boolean filled, Runnable tap) {
      float width = textWidth(label) + 18;
      round(x, y, width, 20, 10, filled ? accent() : 0xFF16161B);
      text(label, x + 9, y + 10, filled ? onAccent() : 0xFFF4F4F2);
      hit(x, y - 1, width, 22, tap);
      return width;
   }

   @Override
   void draw() {
      float x = 6, y = 6, w = vw() - 12, h = vh() - 12;
      box(x, y, w, h, corner(14), 0xFF0B0B0E, 0xFF24242B);
      float px = x + 8;
      px += button("< Scripts", px, y + 6, false, () -> client.setScreen(new ScriptsScreen())) + 8;
      text(fit(file + (changed ? "  *" : ""), 200), px, y + 16, 0xFFF4F4F2);
      float right = x + w - 8 - textWidth("Save and run") - 18;
      button("Save and run", right, y + 6, true, this::run);
      right -= textWidth("Save") + 24;
      button("Save", right, y + 6, false, this::save);

      // Key row, for keyboards without symbols at hand.
      float keyY = y + 30, kx = x + 8;
      for (String key : KEYS) {
         kx += button(key, kx, keyY, false, () -> {
            if (key.equals("Tab")) insert("  ");
            else if (key.equals("Undo")) undo();
            else if (key.equals("Paste")) insert(client.keyboard.getClipboard());
            else insert(key);
         }) + 3;
      }
      int[][] arrows = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
      String[] marks = {"<", ">", "Up", "Dn"};
      float ax = x + w - 8;
      for (int i = arrows.length - 1; i >= 0; i--) {
         int[] step = arrows[i];
         ax -= textWidth(marks[i]) + 18;
         button(marks[i], ax, keyY, false, () -> move(step[0], step[1]));
         ax -= 3;
      }

      float top = y + 56, view = h - 56 - 46, left = x + 34, room = w - 42;
      round(x + 8, top, w - 16, view, 8, 0xFF08080A);
      float cursorX = textWidth(lines.get(row).substring(0, column));
      if (follow) {
         if (row * LINE < scroll.offset) scroll.offset = row * LINE;
         if ((row + 1) * LINE > scroll.offset + view - 6) scroll.offset = (row + 1) * LINE - view + 6;
         sideways = Math.max(0, cursorX - room + 24);
         follow = false;
      }
      scroll.clamp(lines.size() * LINE + view / 2, view);
      beginScroll(x + 8, top, w - 16, view, scroll);
      for (int i = 0; i < lines.size(); i++) {
         float ly = top + 3 + i * LINE - scroll.offset;
         if (ly + LINE < top || ly > top + view) continue;
         if (i == errorLine) round(x + 9, ly, w - 18, LINE, 3, 0x50DC143C);
         else if (i == row) round(x + 9, ly, w - 18, LINE, 3, 0x14FFFFFF);
         float tx = left - sideways;
         Matcher token = TOKEN.matcher(lines.get(i));
         while (token.find() && tx < x + w) {
            String part = token.group();
            if (!part.isBlank() && tx >= left - 40) text(part, tx, ly + LINE / 2, color(part));
            tx += textWidth(part);
         }
         if (i == row && System.currentTimeMillis() % 1000 < 600) round(left - sideways + cursorX, ly + 1, 1, LINE - 2, 0, 0xFFFFFFFF);
         round(x + 9, ly, 24, LINE, 0, 0xFF08080A);
         small(String.valueOf(i + 1), x + 14, ly + LINE / 2, 0xFF55555E);
         int index = i;
         hit(x + 8, ly, w - 16, LINE, () -> place(index, mx - left + sideways));
      }
      endScroll();

      List<String> console = Scripts.console();
      for (int i = 0; i < 3 && i < console.size(); i++) {
         String line = console.get(console.size() - 1 - i);
         small(fit(line, (w - 24) / 0.8F), x + 12, y + h - 10 - i * 11, line.contains(file + ":") ? 0xFFDC143C : 0xFF7A7A84);
      }
   }

   private void place(int index, float wanted) {
      row = index;
      String line = lines.get(row);
      column = 0;
      while (column < line.length() && textWidth(line.substring(0, column + 1)) <= wanted + 2) column++;
   }

   private static int color(String part) {
      char first = part.charAt(0);
      if (part.startsWith("--")) return 0xFF5E6470;
      if (first == '"' || first == '\'') return 0xFFA9D8B8;
      if (Character.isDigit(first)) return 0xFFE5C07B;
      if (KEYWORDS.contains(part)) return 0xFFFF6B81;
      return 0xFFE4E4E2;
   }
}
