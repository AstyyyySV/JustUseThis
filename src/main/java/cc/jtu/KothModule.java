package cc.jtu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.koth.combat.Port;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** One ported module shown in the Arsenal tab. Its settings come from port-settings.json. */
public final class KothModule extends Module {
   private final String portName;
   private final Map<String, Supplier<JsonElement>> values = new HashMap<>();

   KothModule(JsonObject entry) {
      super(display(entry.get("name").getAsString()), "Arsenal combat module", -1, ModuleCategory.KOTH);
      this.portName = entry.get("name").getAsString();
      for (JsonElement element : entry.getAsJsonArray("settings")) {
         this.register(element.getAsJsonArray());
      }
   }

   /** A module that also exists under Combat gets a plus, since settings are saved by name. */
   static String display(String name) {
      boolean taken = java.util.Set.of("Trigger Bot", "Hit Flick", "Breach Swap", "Auto Drain", "Xbow Cart", "Totem Hit",
            "Auto Totem", "Auto Anchor", "Auto Mace").contains(name);
      return taken ? name + " +" : name;
   }

   public String getPortName() {
      return this.portName;
   }

   JsonElement value(String key) {
      Supplier<JsonElement> supplier = this.values.get(key);
      return supplier == null ? null : supplier.get();
   }

   // Entry layout: label, type, default, description, then type specific data.
   private void register(JsonArray data) {
      String label = data.get(0).getAsString();
      JsonElement fallback = data.get(2);
      switch (data.get(1).getAsString()) {
         case "check" -> {
            BooleanSetting setting = new BooleanSetting(label, fallback.getAsBoolean());
            this.addSetting(setting);
            this.values.put(label, () -> new JsonPrimitive(setting.getValue()));
         }
         case "number" -> {
            DecimalSetting setting = decimal(label, fallback.getAsDouble(), data);
            this.values.put(label, () -> new JsonPrimitive(setting.getValue()));
         }
         case "range" -> {
            DecimalSetting low = decimal(label + " Min", fallback.getAsJsonArray().get(0).getAsDouble(), data);
            DecimalSetting high = decimal(label + " Max", fallback.getAsJsonArray().get(1).getAsDouble(), data);
            this.values.put(label, () -> {
               JsonArray range = new JsonArray();
               range.add(Math.min(low.getValue(), high.getValue()));
               range.add(Math.max(low.getValue(), high.getValue()));
               return range;
            });
         }
         case "select" -> {
            String[] options = data.get(4).getAsJsonArray().asList().stream().map(JsonElement::getAsString).toArray(String[]::new);
            ChoiceSetting setting = new ChoiceSetting(label, fallback.getAsString(), options);
            this.addSetting(setting);
            this.values.put(label, () -> new JsonPrimitive(setting.getSelected()));
         }
         case "multi" -> {
            Map<String, BooleanSetting> options = new java.util.LinkedHashMap<>();
            for (JsonElement option : data.get(4).getAsJsonArray()) {
               BooleanSetting setting = new BooleanSetting(label + ": " + option.getAsString(), fallback.getAsJsonArray().contains(option));
               this.addSetting(setting);
               options.put(option.getAsString(), setting);
            }
            this.values.put(label, () -> {
               JsonArray selected = new JsonArray();
               options.forEach((name, setting) -> {
                  if (setting.getValue()) selected.add(name);
               });
               return selected;
            });
         }
         case "key" -> {
            KeybindSetting setting = new KeybindSetting(label, Integer.parseInt(fallback.getAsString()), false);
            this.addSetting(setting);
            this.values.put(label, () -> new JsonPrimitive(setting.getKeyCode()));
         }
         case "color" -> {
            int argb = (int) Long.parseLong(fallback.getAsString().replace("#", ""), 16);
            // Catalog colours are #RRGGBB or #RRGGBBAA; the modules expect ARGB.
            argb = fallback.getAsString().length() <= 7 ? argb | 0xFF000000 : Integer.rotateRight(argb, 8);
            ColorSetting setting = new ColorSetting(label, argb, true);
            this.addSetting(setting);
            this.values.put(label, () -> new JsonPrimitive(String.format("#%08X", setting.getRgb())));
         }
         default -> throw new IllegalStateException("Unknown setting type in " + label);
      }
   }

   private DecimalSetting decimal(String label, double value, JsonArray data) {
      double step = data.get(6).getAsDouble();
      int places = step >= 1 ? 0 : step >= 0.1 ? 1 : 2;
      DecimalSetting setting = new DecimalSetting(label, value, data.get(4).getAsDouble(), data.get(5).getAsDouble(), places);
      this.addSetting(setting);
      return setting;
   }

   @Override
   public void onEnable() {
      if (mc.world != null && !cc.jtu.combat.Access.allowed() && mc.player != null) {
         mc.player.sendMessage(net.minecraft.text.Text.literal(getName() + ": paused while other players are online"), true);
      }
      Port.sync();
   }

   @Override
   public void onDisable() {
      Port.sync();
   }
}
