package cc.mochi;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.io.File;
import java.io.IOException;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

public final class ProfileManager {
   private final File file;

   private final ModuleManager moduleManager = MochiClient.INSTANCE != null ? MochiClient.INSTANCE.getModuleManager() : null;
   private static final Map<String, String> stringByString = Map.of(
      "Backdrop Blur",
      "GUI Blur",
      "UI Scale",
      "GUI Scale",
      "Show Module Descriptions",
      "Module Descriptions",
      "Auto-focus Search",
      "Auto Focus Search",
      "Snow",
      "Snow Effect"
   );

   private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

   public static File getFile(ProfileManager profileManager) {
      return profileManager.file;
   }

   static int computeIntForJsonObject(JsonObject jsonObject) {
      if (jsonObject != null) {
         if (jsonObject.has("schemaVersion")) {
            try {
               return Math.max(0, jsonObject.get("schemaVersion").getAsInt());
            } catch (RuntimeException failure) {
               return 0;
            }
         }
      }

      return 0;
   }

   public void updateState(String string) {
      if (string != null) {
         if (this.moduleManager != null) {
            File file2 = new File(this.file, string + ".json");
            if (!file2.exists()) {
               ChatMessages.updateState7("Profile not found: " + string);
               return;
            }

            this.updateStateForFile(file2);
            return;
         }
      }
   }

   public static ModuleManager getModuleManager(ProfileManager profileManager) {
      return profileManager.moduleManager;
   }

   private void updateStateForFile(File file) {
      if (file == null || !file.exists() || this.moduleManager == null) return;
      try (java.io.FileReader reader = new java.io.FileReader(file, java.nio.charset.StandardCharsets.UTF_8)) {
         JsonObject profile = this.gson.fromJson(reader, JsonObject.class);
         if (profile != null) {
            this.updateState4();
            int version = computeIntForJsonObject(profile);
            if (version > 1) ChatMessages.updateState7("§eProfile uses a newer schema; loading known values only.");
            java.util.List<Module> modules = getModuleManager(this).getModules() != null ? getModuleManager(this).getModules() : java.util.Collections.emptyList();
            for (Object entry : modules) {
            Module module = (Module)entry;
               if (module == null) continue;
               JsonObject values = ConfigMigration.computeJsonObjectForJsonObject(profile, module.getName());
               if (values != null) this.updateStateForModule(module, values, version);
            }
         }
         ChatMessages.updateState7("Profile loaded successfully.");
      } catch (com.google.gson.JsonSyntaxException error) {
         ChatMessages.updateState7("§cFailed to parse profile (invalid JSON): " + file.getName());
      } catch (IOException error) {
         ChatMessages.updateState7("§cFailed to load profile: " + error.getMessage());
      }
   }

   public void updateState2(String string) {
      this.updateState6(string, false, true);
   }

   public void updateState3(String string, boolean booleanValue) {
      this.updateState6(string, booleanValue, false);
   }

   public void updateState4() {
      if (this.moduleManager != null) {
         if (this.moduleManager.getModules() != null) {
            for (Module module : (java.lang.Iterable<Module>)(java.lang.Iterable<?>)(getModuleManager(this).getModules())) {
               if ((module != null)) {
                  module.setEnabled(false);
                  if (module.getKeybind() != null) {
                     module.getKeybind().reset();
                     module.setKeyCode(module.getKeybind().getDefaultKeyCode());
                  }

                  if (module.getSettings() != null) {
                     for (Iterator iterator = module.getSettings().iterator(); iterator.hasNext(); ) {
                        Setting setting = (Setting)iterator.next();
                        if (setting != null) {
                           setting.reset();
                        }
                     }
                  }
               }
            }

            return;
         }
      }
   }

   public ProfileManager() {
      File file2;
      if (MochiClient.mc != null && MochiClient.mc.runDirectory != null) {
         File runDirectory = MochiClient.mc.runDirectory;
         String string = ClientText.CLIENT_NAME.toString();
         String separator = File.separator;
         String string2 = string;
         file2 = new File(runDirectory, string2 + separator + "profiles");
      } else {
         file2 = new File("profiles");
      }

      this.file = file2;
      this.updateState7();
   }

   private void updateStateForModule(Module module, JsonObject jsonObject, int intValue) {
      if (module != null && jsonObject != null) {
         if (jsonObject.has("enabled")) {
            module.setEnabled(jsonObject.get("enabled").getAsBoolean());
         }

         if (jsonObject.has("bind")) {
            module.setKeyCode(jsonObject.get("bind").getAsInt());
         }

         if (module.getSettings() != null) {
            for (Setting setting : (java.lang.Iterable<Setting>)(java.lang.Iterable<?>)(module.getSettings())) {
               if (setting != null) {
                  updateStateForSetting(module.getName(), setting, jsonObject, intValue);
               }
            }
         }

         if (module instanceof HudElement var10) {
            HudLayoutJson.updateStateForJsonObject2(jsonObject, var10);
         }
      }
   }

   public void updateState5(String string, boolean booleanValue) {
      this.updateState6(string, booleanValue, true);
   }

   private void updateStateForFile2(File file) {
      if (file == null || getModuleManager(this) == null) return;
      JsonObject profile = new JsonObject();
      profile.addProperty("schemaVersion", 1);
      if (getModuleManager(this).getModules() != null) {
         for (Object entry : this.moduleManager.getModules()) {
            Module module = (Module)entry;
            if (module == null) continue;
            JsonObject values = new JsonObject();
            values.addProperty("enabled", module.isEnabled());
            values.addProperty("bind", module.getKeyCode());
            if (module.getSettings() != null) {
               for (Object settingEntry : module.getSettings()) {
                  Setting setting = (Setting)settingEntry;
                  if (setting != null) write(setting, values);
               }
            }
            if (module instanceof HudElement hud) HudLayoutJson.updateStateForJsonObject(values, hud);
            if (module.getName() != null) profile.add(module.getName(), values);
         }
      }
      try (java.io.FileWriter writer = new java.io.FileWriter(file, StandardCharsetsAccess2.getUTF_8())) {
         this.gson.toJson(profile, writer);
      } catch (IOException error) {
         ChatMessages.updateState7("§cFailed to write profile: " + error.getMessage());
      }
   }

   private static JsonElement computeJsonElementForJsonObject(String string, String string2, JsonObject jsonObject, int intValue) {
      if (jsonObject.has(string2)) {
         return jsonObject.get(string2);
      } else {
         if ("Click Gui".equals(string)) {
            ThreadLocalRandom.current().nextInt(5);

            if (intValue <= 1) {
               if ("Glass Opacity".equals(string2)) {
                  if (jsonObject.has("GUI Transparency")) {
                     try {
                        double asDouble = jsonObject.get("GUI Transparency").getAsDouble();

                        return createJsonElement(Math.max((0.0), Math.min((100.0), 100.0 - asDouble)));
                     } catch (RuntimeException failure) {
                        return null;
                     }
                  }
               }

               if ("Background Blur".equals(string2)) {
                  if (jsonObject.has("Backdrop Blur")) {
                     return jsonObject.get("Backdrop Blur");
                  }

                  if (jsonObject.has("GUI Blur")) {
                     return jsonObject.get("GUI Blur");
                  }
               }

               String string3 = getStringByString().get(string2);
               if (string3 != null) {
                  ThreadLocalRandom.current().nextInt(17);
                  if (jsonObject.has(string3)) {
                     return jsonObject.get(string3);
                  }
               } else {
                  ThreadLocalRandom.current().nextInt(7);
               }

               return null;
            }
         }

         return null;
      }
   }

   public File getFile3() {
      return this.file;
   }

   static void updateStateForSetting(String module, Setting setting, JsonObject json, int version) {
      if (setting == null || json == null) return;
      String name = setting.getName();
      if (name == null) return;
      JsonElement value = computeJsonElementForJsonObject(module, name, json, version);
      if (value == null || value.isJsonNull()) return;
      try {
         SettingJson.read(setting, value);
      } catch (Exception error) {
         ChatMessages.updateState7("§cFailed to load setting: " + name);
      }
   }

   public static Map<String, String> getStringByString() {
      return stringByString;
   }

   static void write(Setting setting, JsonObject json) {
      SettingJson.write(setting, json);
   }

   private void updateState6(String name, boolean overwrite, boolean announce) {
      if (name == null || ClientCleanup.getBooleanState()) return;
      File file = new File(this.file, name + ".json");
      if (file.exists() && !overwrite) {
         ChatMessages.updateState7("§eProfile '" + name + "' already exists. Use .save <name> -override to overwrite it.");
         return;
      }
      try {
         if (!file.exists() && !file.createNewFile()) {
            ChatMessages.updateState7("§cFailed to create profile file: " + file.getAbsolutePath());
            return;
         }
         if (announce) ChatMessages.updateState7("§aProfile '" + name + (overwrite ? "' overridden successfully." : "' saved successfully."));
      } catch (IOException error) {
         ChatMessages.updateState7("§cFailed to save profile: " + error.getMessage());
         return;
      }
      this.updateStateForFile2(file);
   }

   private void updateState7() {
      if (this.file != null) {
         if (!getFile(this).exists()) {
            if (!this.file.mkdirs()) {
               String absolutePath = getFile(this).getAbsolutePath();
               ChatMessages.updateState7("§cFailed to create profile directory: " + absolutePath);
            }
         } else {
            ThreadLocalRandom.current().nextInt(13);
         }
      }
   }

   private static JsonElement createJsonElement(double doubleValue) {
      return new JsonPrimitive(doubleValue);
   }

   private static int settingTypeIndex0(Object objectValue, int intValue) {
      Objects.checkIndex(intValue, 12);
      if (objectValue == null) {
         return -1;
      } else if (intValue <= 0 && objectValue instanceof BooleanSetting) {
         return 0;
      } else if (intValue <= 1 && objectValue instanceof DoubleSetting) {
         return 1;
      } else if (intValue <= 2 && objectValue instanceof DecimalSetting) {
         return 2;
      } else if (intValue <= 3 && objectValue instanceof DoubleRangeSetting) {
         return 3;
      } else if (intValue <= 4 && objectValue instanceof ChoiceSetting) {
         return 4;
      } else if (intValue <= 5 && objectValue instanceof KeybindSetting) {
         return 5;
      } else if (intValue <= 6 && objectValue instanceof StringSetting) {
         return 6;
      } else if (intValue <= 7 && objectValue instanceof HotbarPatternSetting) {
         return 7;
      } else if (intValue <= 8 && objectValue instanceof ItemListSetting) {
         return 8;
      } else if (intValue <= 9 && objectValue instanceof HotbarSlotSetting) {
         return 9;
      } else {
         return intValue <= 10 && objectValue instanceof ColorSetting ? 10 : 11;
      }
   }

   private static int settingTypeIndex1(Object objectValue, int intValue) {
      Objects.checkIndex(intValue, 12);
      if (objectValue == null) {
         return -1;
      } else if (intValue <= 0 && objectValue instanceof BooleanSetting) {
         return 0;
      } else if (intValue <= 1 && objectValue instanceof DoubleSetting) {
         return 1;
      } else if (intValue <= 2 && objectValue instanceof DecimalSetting) {
         return 2;
      } else if (intValue <= 3 && objectValue instanceof DoubleRangeSetting) {
         return 3;
      } else if (intValue <= 4 && objectValue instanceof ChoiceSetting) {
         return 4;
      } else if (intValue <= 5 && objectValue instanceof KeybindSetting) {
         return 5;
      } else if (intValue <= 6 && objectValue instanceof StringSetting) {
         return 6;
      } else if (intValue <= 7 && objectValue instanceof HotbarPatternSetting) {
         return 7;
      } else if (intValue <= 8 && objectValue instanceof ItemListSetting) {
         return 8;
      } else if (intValue <= 9 && objectValue instanceof HotbarSlotSetting) {
         return 9;
      } else {
         return intValue <= 10 && objectValue instanceof ColorSetting ? 10 : 11;
      }
   }
}
