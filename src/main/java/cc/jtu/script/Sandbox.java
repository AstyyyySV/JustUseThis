package cc.jtu.script;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LoadState;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.Bit32Lib;
import org.luaj.vm2.lib.CoroutineLib;
import org.luaj.vm2.lib.DebugLib;
import org.luaj.vm2.lib.PackageLib;
import org.luaj.vm2.lib.StringLib;
import org.luaj.vm2.lib.TableLib;
import org.luaj.vm2.lib.jse.JseBaseLib;
import org.luaj.vm2.lib.jse.JseMathLib;

/**
 * A Lua state with no access to Java, files or the system: only the basic libraries and the client API. A call that
 * runs too long is stopped, so a loop in a script cannot freeze the game.
 */
final class Sandbox {
   private static final int BUDGET = 300_000;

   /** Set while onRender runs. */
   DrawContext context;
   final List<cc.jtu.Setting> settings = new ArrayList<>();

   private final Globals globals = new Globals();
   private int used;

   Sandbox() {
      globals.load(new JseBaseLib());
      globals.load(new PackageLib());
      globals.load(new Bit32Lib());
      globals.load(new TableLib());
      globals.load(new StringLib());
      globals.load(new CoroutineLib());
      globals.load(new JseMathLib());
      globals.load(new DebugLib() {
         @Override
         public void onInstruction(int pc, Varargs values, int top) {
            if (++used > BUDGET) throw new Overrun();
            super.onInstruction(pc, values, top);
         }
      });
      LoadState.install(globals);
      LuaC.install(globals);
      for (String name : new String[] {"debug", "package", "require", "dofile", "loadfile", "load", "collectgarbage"}) {
         globals.set(name, LuaValue.NIL);
      }
      LuaApi.install(this, globals);
      // print goes to the IDE console.
      globals.set("print", new org.luaj.vm2.lib.VarArgFunction() {
         @Override
         public Varargs invoke(Varargs arguments) {
            StringBuilder line = new StringBuilder();
            for (int i = 1; i <= arguments.narg(); i++) line.append(i > 1 ? "  " : "").append(arguments.arg(i).tojstring());
            Scripts.log(line.toString());
            return LuaValue.NONE;
         }
      });
   }

   /** An Error, so that pcall inside the script cannot swallow it. */
   private static final class Overrun extends Error {
      Overrun() {
         super("script ran too long (infinite loop?)");
      }
   }

   void run(String code, String name) {
      used = 0;
      globals.load(code, name).call();
   }

   void call(String function, Varargs arguments) {
      LuaValue value = globals.get(function);
      if (!value.isfunction()) return;
      used = 0;
      value.invoke(arguments);
   }

   boolean has(String function) {
      return globals.get(function).isfunction();
   }

   String text(String global, String fallback) {
      LuaValue value = globals.get(global);
      return value.isstring() ? value.tojstring() : fallback;
   }
}
