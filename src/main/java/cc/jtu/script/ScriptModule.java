package cc.jtu.script;

import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.event.impl.player.AttackEvent;
import cc.jtu.event.impl.player.TickEvent;
import cc.jtu.event.impl.render.Render2DEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;

/** One script file shown as a module. An error switches it off and says why. */
public final class ScriptModule extends Module {
   private final Sandbox sandbox;
   String file = "";

   /** The file this module came from. */
   public String file() {
      return file;
   }

   /** When the script's code gets to run, for the Scripts screen. */
   public String runs() {
      return sandbox.has("onRender") ? "Runs on every frame" : sandbox.has("onTick") ? "Runs 20 times a second"
            : sandbox.has("onAttack") ? "Runs when you hit" : "Runs when switched on";
   }

   ScriptModule(String name, String description, Sandbox sandbox) {
      super(name, description, ModuleCategory.SCRIPTS);
      this.sandbox = sandbox;
   }

   @Override
   public void onEnable() {
      call("onEnable", LuaValue.NONE);
   }

   @Override
   public void onDisable() {
      // Not through call(): a failing onDisable must not switch off again.
      try {
         sandbox.call("onDisable", LuaValue.NONE);
      } catch (Throwable failure) {
         report(failure);
      }
      cc.jtu.combat.Move.clear();
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (mc.player != null && mc.world != null) call("onTick", LuaValue.NONE);
   }

   @EventHandler
   private void onRender(Render2DEvent event) {
      if (mc.player == null || mc.options.hudHidden) return;
      sandbox.context = event.getContext();
      try {
         call("onRender", LuaValue.NONE);
      } finally {
         sandbox.context = null;
      }
   }

   @EventHandler
   private void onAttack(AttackEvent event) {
      if (event.getTarget() instanceof LivingEntity living) call("onAttack", LuaApi.entity(living));
   }

   private void call(String function, Varargs arguments) {
      if (!isEnabled()) return;
      try {
         sandbox.call(function, arguments);
      } catch (Throwable failure) {
         report(failure);
         setEnabled(false);
      }
   }

   private void report(Throwable failure) {
      Scripts.log("[" + getName() + "] " + failure.getMessage());
      if (mc.player != null) mc.player.sendMessage(Text.literal("[script " + getName() + "] " + failure.getMessage()), false);
      else System.err.println("[script " + getName() + "] " + failure.getMessage());
   }
}
