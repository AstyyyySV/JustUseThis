package com.mathelord.eclipse.aim;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.util.math.MathHelper;

public final class DecoupledAimState {
   private static final DecoupledAimState INSTANCE = new DecoupledAimState();
   private static final Path STATE_FILE = MeteorClient.FOLDER.toPath().resolve("eclipse-aim.properties");
   private static final String GLOBAL_ENABLED_KEY = "globalEnabled";
   private static final String TEST_STEERING_ENABLED_KEY = "testSteeringEnabled";
   private static boolean globalEnabled = false;
   private static boolean testSteeringEnabled = false;
   private static boolean loaded;
   private boolean active;
   private float visualYaw;
   private float visualPitch;

   private DecoupledAimState() {
   }

   public static DecoupledAimState get() {
      return INSTANCE;
   }

   public static void init() {
      loadState();
   }

   public static boolean isGloballyEnabled() {
      loadState();
      return globalEnabled;
   }

   public static void setGloballyEnabled(boolean enabled) {
      loadState();
      globalEnabled = enabled;
      saveState();
      if (!enabled) {
         INSTANCE.clear();
      }
   }

   public static boolean isTestSteeringEnabled() {
      loadState();
      return testSteeringEnabled;
   }

   public static void setTestSteeringEnabled(boolean enabled) {
      loadState();
      testSteeringEnabled = enabled;
      saveState();
   }

   private static void loadState() {
      if (!loaded) {
         loaded = true;
         if (Files.exists(STATE_FILE)) {
            try {
               String content = Files.readString(STATE_FILE).trim();
               if (content.equalsIgnoreCase("true") || content.equalsIgnoreCase("false")) {
                  globalEnabled = Boolean.parseBoolean(content);
                  testSteeringEnabled = false;
                  return;
               }

               Properties properties = new Properties();
               properties.load(new StringReader(content));
               globalEnabled = Boolean.parseBoolean(properties.getProperty("globalEnabled", "false"));
               testSteeringEnabled = Boolean.parseBoolean(properties.getProperty("testSteeringEnabled", "false"));
            } catch (IOException var2) {
               MeteorClient.LOG.error("Failed to load Eclipse aim state.", var2);
            }
         }
      }
   }

   private static void saveState() {
      try {
         Files.createDirectories(STATE_FILE.getParent());
         Properties properties = new Properties();
         properties.setProperty("globalEnabled", Boolean.toString(globalEnabled));
         properties.setProperty("testSteeringEnabled", Boolean.toString(testSteeringEnabled));

         try (BufferedWriter writer = Files.newBufferedWriter(STATE_FILE)) {
            properties.store(writer, "Eclipse aim state");
         }
      } catch (IOException var6) {
         MeteorClient.LOG.error("Failed to save Eclipse aim state.", var6);
      }
   }

   public void activate(float playerYaw, float playerPitch) {
      if (!this.active) {
         this.visualYaw = playerYaw;
         this.visualPitch = playerPitch;
         this.active = true;
      }
   }

   public void applyMouseDelta(float dYaw, float dPitch) {
      this.visualYaw += dYaw;
      this.visualPitch = MathHelper.clamp(this.visualPitch + dPitch, -90.0F, 90.0F);
   }

   public void clear() {
      if (this.active) {
         this.active = false;
         if (MeteorClient.mc.player != null) {
            float currentYaw = MeteorClient.mc.player.getYaw();
            MeteorClient.mc.player.setYaw(currentYaw + MathHelper.wrapDegrees(this.visualYaw - currentYaw));
            MeteorClient.mc.player.setPitch(this.visualPitch);
         }
      }
   }

   public boolean isActive() {
      return this.active;
   }

   public float getVisualYaw() {
      return this.visualYaw;
   }

   public float getVisualPitch() {
      return this.visualPitch;
   }

   public AimAngles getVisualAngles() {
      return new AimAngles(this.visualYaw, this.visualPitch).clampedPitch();
   }
}
