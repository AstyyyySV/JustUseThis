package cc.jtu.script;

import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.Setting;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/** Loads config/jtu/scripts/*.lua (and .luau written in plain Lua 5.2 syntax) as modules. */
public final class Scripts {
   private Scripts() {}

   /** What scripts printed and what went wrong, newest last. */
   private static final java.util.ArrayDeque<String> console = new java.util.ArrayDeque<>();

   public static synchronized void log(String line) {
      console.addLast(line);
      while (console.size() > 80) console.removeFirst();
   }

   public static synchronized void clear() {
      console.clear();
   }

   public static synchronized List<String> console() {
      return new ArrayList<>(console);
   }

   public static Path folder() {
      return FabricLoader.getInstance().getConfigDir().resolve("jtu").resolve("scripts");
   }

   /** Reads every script. A broken one is reported and skipped. */
   public static List<Module> load(Set<String> taken) {
      List<Module> modules = new ArrayList<>();
      Set<String> names = new HashSet<>(taken);
      try {
         boolean first = !Files.isDirectory(folder());
         Files.createDirectories(folder());
         if (first) example("example_hud.lua");
         try (Stream<Path> files = Files.list(folder())) {
            for (Path file : files.sorted().toList()) {
               String fileName = file.getFileName().toString();
               if (!fileName.endsWith(".lua") && !fileName.endsWith(".luau")) continue;
               try {
                  modules.add(read(file, fileName, names));
               } catch (Throwable failure) {
                  report("Script " + fileName + ": " + failure.getMessage());
               }
            }
         }
      } catch (IOException failure) {
         report("Scripts folder: " + failure.getMessage());
      }
      return modules;
   }

   private static Module read(Path file, String fileName, Set<String> names) throws IOException {
      Sandbox sandbox = new Sandbox();
      sandbox.run(Files.readString(file), fileName);
      String name = sandbox.text("name", fileName.substring(0, fileName.lastIndexOf('.')));
      while (!names.add(name)) name += " (script)";
      ScriptModule module = new ScriptModule(name, sandbox.text("description", "Lua script"), sandbox);
      module.file = fileName;
      for (Setting setting : sandbox.settings) module.addSettings(setting);
      return module;
   }

   private static void example(String name) throws IOException {
      try (InputStream stream = Scripts.class.getResourceAsStream("/assets/jtu/scripts/" + name)) {
         if (stream != null) Files.writeString(folder().resolve(name), new String(stream.readAllBytes(), StandardCharsets.UTF_8));
      }
   }

   static void report(String message) {
      System.err.println(message);
      log(message);
      var player = MinecraftClient.getInstance().player;
      if (player != null) player.sendMessage(Text.literal(message), false);
   }
}
