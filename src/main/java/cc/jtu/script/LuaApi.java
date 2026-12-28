package cc.jtu.script;

import cc.jtu.BooleanSetting;
import cc.jtu.ChoiceSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.JtuClient;
import cc.jtu.Module;
import cc.jtu.combat.Access;
import cc.jtu.combat.AimController;
import cc.jtu.combat.Combat;
import cc.jtu.combat.CombatTracker;
import cc.jtu.combat.Move;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

/**
 * What scripts can do. Reading and drawing work anywhere; everything that acts (moving, aiming, attacking, the
 * inventory, chat, switching modules) passes the same Access rule as the combat modules.
 */
final class LuaApi {
   private static final MinecraftClient mc = MinecraftClient.getInstance();
   private static final AimController aim = new AimController();

   private LuaApi() {}

   private interface Body {
      Varargs run(Varargs a);
   }

   private static void add(LuaTable table, String name, Body body) {
      table.set(name, new VarArgFunction() {
         @Override
         public Varargs invoke(Varargs a) {
            return body.run(a);
         }
      });
   }

   /** A function that needs a world. Returns nil outside one. */
   private static void world(LuaTable table, String name, Body body) {
      add(table, name, a -> mc.player == null || mc.world == null ? LuaValue.NIL : body.run(a));
   }

   /** A function that acts. Returns false where Access does not allow it. */
   private static void action(LuaTable table, String name, Body body) {
      add(table, name, a -> mc.player == null || mc.world == null || mc.currentScreen != null || !Access.allowed()
            ? LuaValue.FALSE : body.run(a));
   }

   static LuaTable entity(LivingEntity living) {
      LuaTable table = new LuaTable();
      table.set("id", living.getId());
      table.set("name", living.getName().getString());
      table.set("x", living.getX());
      table.set("y", living.getY());
      table.set("z", living.getZ());
      table.set("health", living.getHealth() + living.getAbsorptionAmount());
      table.set("armor", living.getArmor());
      table.set("isPlayer", LuaValue.valueOf(living instanceof PlayerEntity));
      table.set("blocking", LuaValue.valueOf(living.isBlocking()));
      table.set("sneaking", LuaValue.valueOf(living.isSneaking()));
      table.set("hurtTime", living.hurtTime);
      if (mc.player != null) table.set("distance", Combat.reach(living));
      return table;
   }

   private static LivingEntity byId(int id) {
      return mc.world.getEntityById(id) instanceof LivingEntity living && living != mc.player && living.isAlive() ? living : null;
   }

   private static LuaValue or(LivingEntity living) {
      return living == null ? LuaValue.NIL : entity(living);
   }

   static void install(Sandbox sandbox, Globals globals) {
      globals.set("print", new VarArgFunction() {
         @Override
         public Varargs invoke(Varargs a) {
            StringBuilder line = new StringBuilder();
            for (int i = 1; i <= a.narg(); i++) line.append(i > 1 ? "  " : "").append(a.arg(i).tojstring());
            if (mc.player != null) mc.player.sendMessage(Text.literal(line.toString()), false);
            else System.out.println("[script] " + line);
            return LuaValue.NONE;
         }
      });

      LuaTable player = new LuaTable();
      world(player, "health", a -> LuaValue.valueOf(mc.player.getHealth() + mc.player.getAbsorptionAmount()));
      world(player, "hunger", a -> LuaValue.valueOf(mc.player.getHungerManager().getFoodLevel()));
      world(player, "pos", a -> LuaValue.varargsOf(new LuaValue[] {LuaValue.valueOf(mc.player.getX()),
            LuaValue.valueOf(mc.player.getY()), LuaValue.valueOf(mc.player.getZ())}));
      world(player, "yaw", a -> LuaValue.valueOf(mc.player.getYaw()));
      world(player, "pitch", a -> LuaValue.valueOf(mc.player.getPitch()));
      world(player, "onGround", a -> LuaValue.valueOf(mc.player.isOnGround()));
      world(player, "fallDistance", a -> LuaValue.valueOf(mc.player.fallDistance));
      world(player, "velocityY", a -> LuaValue.valueOf(mc.player.getVelocity().y));
      world(player, "hurtTime", a -> LuaValue.valueOf(mc.player.hurtTime));
      world(player, "sprinting", a -> LuaValue.valueOf(mc.player.isSprinting()));
      world(player, "cooldown", a -> LuaValue.valueOf(mc.player.getAttackCooldownProgress(0.5F)));
      world(player, "combo", a -> LuaValue.valueOf(CombatTracker.combo()));
      world(player, "comboTaken", a -> LuaValue.valueOf(CombatTracker.comboTaken()));
      globals.set("player", player);

      LuaTable target = new LuaTable();
      world(target, "nearest", a -> {
         double best = a.optdouble(1, 6.0);
         LivingEntity found = null;
         for (var e : mc.world.getEntities()) {
            if (e instanceof LivingEntity living && Combat.valid(living, "All", true, false) && mc.player.distanceTo(living) <= best) {
               best = mc.player.distanceTo(living);
               found = living;
            }
         }
         return or(found);
      });
      world(target, "players", a -> {
         LuaTable list = new LuaTable();
         int n = 0;
         for (var other : mc.world.getPlayers()) {
            if (other != mc.player && other.isAlive() && mc.player.distanceTo(other) <= a.optdouble(1, 32.0)) list.set(++n, entity(other));
         }
         return list;
      });
      world(target, "looking", a -> or(Combat.lookingAt(a.optdouble(1, 3.0), false)));
      world(target, "opponent", a -> or(CombatTracker.opponent()));
      world(target, "get", a -> or(byId(a.checkint(1))));
      globals.set("target", target);

      LuaTable combat = new LuaTable();
      add(combat, "allowed", a -> LuaValue.valueOf(Access.allowed()));
      action(combat, "attack", a -> {
         LivingEntity living = byId(a.checkint(1));
         // The same reach as a normal click.
         return LuaValue.valueOf(living != null && Combat.reach(living) <= mc.player.getEntityInteractionRange()
               && Combat.valid(living, "All", true, false) && Combat.swordAttack(living));
      });
      action(combat, "aim", a -> {
         LivingEntity living = byId(a.checkint(1));
         if (living == null) return LuaValue.FALSE;
         Vec3d point = living.getEntityPos().add(0.0, living.getHeight() * a.optdouble(3, 0.65), 0.0);
         aim.aim(point, a.optjstring(2, "Smooth"), 600.0F, 3.0F, true);
         return LuaValue.TRUE;
      });
      globals.set("combat", combat);

      LuaTable move = new LuaTable();
      action(move, "strafe", a -> {
         Move.strafe(Integer.signum(a.optint(1, 0)), Integer.signum(a.optint(2, 0)), a.optboolean(3, false));
         return LuaValue.TRUE;
      });
      action(move, "jump", a -> {
         Move.jump();
         return LuaValue.TRUE;
      });
      action(move, "sneak", a -> {
         Move.sneak(0, Math.min(40, a.optint(1, 2)));
         return LuaValue.TRUE;
      });
      action(move, "wtap", a -> {
         Move.releaseForward(Math.min(20, a.optint(1, 2)));
         return LuaValue.TRUE;
      });
      action(move, "stap", a -> {
         Move.holdBack(Math.min(20, a.optint(1, 2)));
         return LuaValue.TRUE;
      });
      globals.set("move", move);

      LuaTable inv = new LuaTable();
      world(inv, "selected", a -> LuaValue.valueOf(Combat.selected() + 1));
      world(inv, "held", a -> LuaValue.valueOf(Registries.ITEM.getId(mc.player.getMainHandStack().getItem()).toString()));
      world(inv, "find", a -> {
         String wanted = a.checkjstring(1);
         if (!wanted.contains(":")) wanted = "minecraft:" + wanted;
         for (int slot = 0; slot < 9; slot++) {
            if (Registries.ITEM.getId(mc.player.getInventory().getStack(slot).getItem()).toString().equals(wanted)) {
               return LuaValue.valueOf(slot + 1);
            }
         }
         return LuaValue.NIL;
      });
      action(inv, "select", a -> {
         int slot = a.checkint(1) - 1;
         Combat.select(slot);
         return LuaValue.valueOf(slot >= 0 && slot < 9);
      });
      action(inv, "use", a -> {
         mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
         return LuaValue.TRUE;
      });
      globals.set("inv", inv);

      LuaTable client = new LuaTable();
      add(client, "ticks", a -> LuaValue.valueOf(CombatTracker.tick()));
      add(client, "fps", a -> LuaValue.valueOf(mc.getCurrentFps()));
      action(client, "say", a -> {
         String message = a.checkjstring(1);
         if (message.startsWith("/")) mc.player.networkHandler.sendChatCommand(message.substring(1));
         else mc.player.networkHandler.sendChatMessage(message);
         return LuaValue.TRUE;
      });
      add(client, "enabled", a -> {
         Module module = find(a.checkjstring(1));
         return LuaValue.valueOf(module != null && module.isEnabled());
      });
      action(client, "setEnabled", a -> {
         Module module = find(a.checkjstring(1));
         if (module == null || module instanceof ScriptModule) return LuaValue.FALSE;
         module.setEnabled(a.checkboolean(2));
         return LuaValue.TRUE;
      });
      globals.set("client", client);

      LuaTable hud = new LuaTable();
      add(hud, "text", a -> {
         if (sandbox.context != null) {
            sandbox.context.drawText(mc.textRenderer, a.checkjstring(1), a.checkint(2), a.checkint(3), color(a, 4), a.optboolean(5, true));
         }
         return LuaValue.NONE;
      });
      add(hud, "rect", a -> {
         if (sandbox.context != null) {
            int x = a.checkint(1), y = a.checkint(2);
            sandbox.context.fill(x, y, x + a.checkint(3), y + a.checkint(4), color(a, 5));
         }
         return LuaValue.NONE;
      });
      add(hud, "width", a -> LuaValue.valueOf(mc.getWindow().getScaledWidth()));
      add(hud, "height", a -> LuaValue.valueOf(mc.getWindow().getScaledHeight()));
      add(hud, "textWidth", a -> LuaValue.valueOf(mc.textRenderer.getWidth(a.checkjstring(1))));
      globals.set("hud", hud);

      LuaTable setting = new LuaTable();
      add(setting, "toggle", a -> {
         BooleanSetting made = new BooleanSetting(a.checkjstring(1), a.optboolean(2, false));
         sandbox.settings.add(made);
         return reader(() -> LuaValue.valueOf(made.isOn()));
      });
      add(setting, "slider", a -> {
         double min = a.checkdouble(2), max = a.checkdouble(3);
         DoubleSetting made = new DoubleSetting(a.checkjstring(1), min, max, a.optdouble(4, min), a.optdouble(5, 1.0));
         sandbox.settings.add(made);
         return reader(() -> LuaValue.valueOf(made.getValue()));
      });
      add(setting, "choice", a -> {
         LuaTable options = a.checktable(2);
         String[] names = new String[options.length()];
         for (int i = 0; i < names.length; i++) names[i] = options.get(i + 1).tojstring();
         if (names.length == 0) return LuaValue.NIL;
         ChoiceSetting made = new ChoiceSetting(a.checkjstring(1), a.optjstring(3, names[0]), names);
         sandbox.settings.add(made);
         return reader(() -> LuaValue.valueOf(made.getSelected()));
      });
      globals.set("setting", setting);
   }

   private static LuaValue reader(java.util.function.Supplier<LuaValue> value) {
      return new VarArgFunction() {
         @Override
         public Varargs invoke(Varargs a) {
            return value.get();
         }
      };
   }

   /** 0xRRGGBB or 0xAARRGGBB. */
   private static int color(Varargs a, int index) {
      int value = (int) (long) a.optdouble(index, 0xFFFFFFFFL);
      return value >>> 24 == 0 ? value | 0xFF000000 : value;
   }

   private static Module find(String name) {
      for (Object module : JtuClient.INSTANCE.getModuleManager().getModules()) {
         if (((Module) module).getName().equalsIgnoreCase(name)) return (Module) module;
      }
      return null;
   }
}
