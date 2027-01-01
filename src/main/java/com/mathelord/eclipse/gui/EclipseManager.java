package com.mathelord.eclipse.gui;

import com.mathelord.eclipse.render.TargetRingColorPreset;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.meteor.KeyEvent;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.renderer.Fonts;
import meteordevelopment.meteorclient.renderer.text.FontFace;
import meteordevelopment.meteorclient.renderer.text.FontFamily;
import meteordevelopment.meteorclient.renderer.text.FontInfo.Type;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.hud.screens.HudEditorScreen;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;

public final class EclipseManager {
   private static final EclipseManager INSTANCE = new EclipseManager();
   private static final Path STATE_FILE = MeteorClient.FOLDER.toPath().resolve("eclipse-gui.nbt");
   private static boolean enabled = true;
   private static boolean loaded;
   private static EclipseLayoutMode layoutMode = EclipseLayoutMode.Central;
   private static Keybind guiKeybind = Keybind.none();
   private static EclipseThemeMode themeMode = EclipseThemeMode.DarkYellow;
   private static double backdropOpacity = 0.7;
   private static double panelScale = 1.0;
   private static double rowDensity = 1.0;
   private static EclipseFontPreset fontPreset = EclipseFontPreset.MeteorDefault;
   private static boolean showDescriptions = true;
   private static boolean showFavorites = true;
   private static boolean compactRows;
   private static boolean clickSounds = true;
   private static boolean toggleSounds = true;
   private static double soundVolume = 0.55;
   private static boolean guiAnimations = true;
   private static double animationSpeed = 1.0;
   private static boolean smoothScrolling = true;
   private static double scrollSpeed = 1.0;
   private static boolean gridView = false;
   private static int gridColumns = 3;
   private static boolean gridShowDescription = false;
   private static double gridCardScale = 1.0;
   private static double gridCardRounding = 10.0;
   private static boolean gridShowKeybind = false;
   private static boolean gridShowCategory = false;
   private static double gridActiveTint = 0.13;
   private static boolean gridActiveFirst = false;
   private static boolean ringEnabled = true;
   private static boolean ringWall = true;
   private static boolean ringFloor = true;
   private static boolean ringRainbow = true;
   private static TargetRingColorPreset ringColorPreset = TargetRingColorPreset.Eclipse;
   private static final int RECENT_MAX = 8;
   private static final ArrayList<String> recentModuleNames = new ArrayList<>();
   private static boolean registered;

   private EclipseManager() {
   }

   public static void init() {
      loadState();
      if (!registered) {
         registered = true;
         MeteorClient.EVENT_BUS.subscribe(INSTANCE);
      }
   }

   public static void loadState() {
      if (!loaded) {
         loaded = true;
         if (Files.exists(STATE_FILE)) {
            try {
               NbtCompound tag = NbtIo.read(STATE_FILE);
               if (tag == null) {
                  return;
               }

               if (tag.contains("enabled")) {
                  enabled = tag.getBoolean("enabled", enabled);
               }

               if (tag.contains("layoutMode")) {
                  layoutMode = EclipseLayoutMode.fromName(tag.getString("layoutMode", ""));
               }

               if (tag.contains("guiKeybind")) {
                  guiKeybind.fromTag(tag.getCompoundOrEmpty("guiKeybind"));
               }

               if (tag.contains("themeMode")) {
                  themeMode = EclipseThemeMode.fromName(tag.getString("themeMode", ""));
               }

               if (tag.contains("backdropOpacity")) {
                  backdropOpacity = tag.getDouble("backdropOpacity", backdropOpacity);
               }

               if (tag.contains("panelScale")) {
                  panelScale = tag.getDouble("panelScale", panelScale);
               }

               if (tag.contains("rowDensity")) {
                  rowDensity = tag.getDouble("rowDensity", rowDensity);
               }

               if (tag.contains("fontPreset")) {
                  fontPreset = EclipseFontPreset.fromName(tag.getString("fontPreset", ""));
               }

               if (tag.contains("showDescriptions")) {
                  showDescriptions = tag.getBoolean("showDescriptions", showDescriptions);
               }

               if (tag.contains("showFavorites")) {
                  showFavorites = tag.getBoolean("showFavorites", showFavorites);
               }

               if (tag.contains("compactRows")) {
                  compactRows = tag.getBoolean("compactRows", compactRows);
               }

               if (tag.contains("clickSounds")) {
                  clickSounds = tag.getBoolean("clickSounds", clickSounds);
               }

               if (tag.contains("toggleSounds")) {
                  toggleSounds = tag.getBoolean("toggleSounds", toggleSounds);
               }

               if (tag.contains("soundVolume")) {
                  soundVolume = tag.getDouble("soundVolume", soundVolume);
               }

               if (tag.contains("guiAnimations")) {
                  guiAnimations = tag.getBoolean("guiAnimations", guiAnimations);
               }

               if (tag.contains("animationSpeed")) {
                  animationSpeed = tag.getDouble("animationSpeed", animationSpeed);
               }

               if (tag.contains("smoothScrolling")) {
                  smoothScrolling = tag.getBoolean("smoothScrolling", smoothScrolling);
               }

               if (tag.contains("scrollSpeed")) {
                  scrollSpeed = tag.getDouble("scrollSpeed", scrollSpeed);
               }

               if (tag.contains("gridView")) {
                  gridView = tag.getBoolean("gridView", gridView);
               }

               if (tag.contains("gridColumns")) {
                  gridColumns = tag.getInt("gridColumns", gridColumns);
               }

               if (tag.contains("gridShowDescription")) {
                  gridShowDescription = tag.getBoolean("gridShowDescription", gridShowDescription);
               }

               if (tag.contains("gridCardScale")) {
                  gridCardScale = tag.getDouble("gridCardScale", gridCardScale);
               }

               if (tag.contains("gridCardRounding")) {
                  gridCardRounding = tag.getDouble("gridCardRounding", gridCardRounding);
               }

               if (tag.contains("gridShowKeybind")) {
                  gridShowKeybind = tag.getBoolean("gridShowKeybind", gridShowKeybind);
               }

               if (tag.contains("gridShowCategory")) {
                  gridShowCategory = tag.getBoolean("gridShowCategory", gridShowCategory);
               }

               if (tag.contains("gridActiveTint")) {
                  gridActiveTint = tag.getDouble("gridActiveTint", gridActiveTint);
               }

               if (tag.contains("gridActiveFirst")) {
                  gridActiveFirst = tag.getBoolean("gridActiveFirst", gridActiveFirst);
               }

               if (tag.contains("ringEnabled")) {
                  ringEnabled = tag.getBoolean("ringEnabled", ringEnabled);
               }

               if (tag.contains("ringWall")) {
                  ringWall = tag.getBoolean("ringWall", ringWall);
               }

               if (tag.contains("ringFloor")) {
                  ringFloor = tag.getBoolean("ringFloor", ringFloor);
               }

               if (tag.contains("ringRainbow")) {
                  ringRainbow = tag.getBoolean("ringRainbow", ringRainbow);
               }

               if (tag.contains("ringColorPreset")) {
                  ringColorPreset = TargetRingColorPreset.fromName(tag.getString("ringColorPreset", ""));
               }

               if (tag.contains("recentModules")) {
                  recentModuleNames.clear();
                  String joined = tag.getString("recentModules", "");
                  if (!joined.isEmpty()) {
                     Collections.addAll(recentModuleNames, joined.split(",", -1));
                  }
               }

               sanitize();
            } catch (IOException var2) {
               MeteorClient.LOG.error("Failed to load Eclipse state.", var2);
            }
         }
      }
   }

   public static void saveState() {
      loadState();
      sanitize();

      try {
         Files.createDirectories(STATE_FILE.getParent());
         NbtCompound tag = new NbtCompound();
         tag.putBoolean("enabled", enabled);
         tag.putString("layoutMode", layoutMode.name());
         tag.put("guiKeybind", guiKeybind.toTag());
         tag.putString("themeMode", themeMode.name());
         tag.putDouble("backdropOpacity", backdropOpacity);
         tag.putDouble("panelScale", panelScale);
         tag.putDouble("rowDensity", rowDensity);
         tag.putString("fontPreset", fontPreset.name());
         tag.putBoolean("showDescriptions", showDescriptions);
         tag.putBoolean("showFavorites", showFavorites);
         tag.putBoolean("compactRows", compactRows);
         tag.putBoolean("clickSounds", clickSounds);
         tag.putBoolean("toggleSounds", toggleSounds);
         tag.putDouble("soundVolume", soundVolume);
         tag.putBoolean("guiAnimations", guiAnimations);
         tag.putDouble("animationSpeed", animationSpeed);
         tag.putBoolean("smoothScrolling", smoothScrolling);
         tag.putDouble("scrollSpeed", scrollSpeed);
         tag.putBoolean("gridView", gridView);
         tag.putInt("gridColumns", gridColumns);
         tag.putBoolean("gridShowDescription", gridShowDescription);
         tag.putDouble("gridCardScale", gridCardScale);
         tag.putDouble("gridCardRounding", gridCardRounding);
         tag.putBoolean("gridShowKeybind", gridShowKeybind);
         tag.putBoolean("gridShowCategory", gridShowCategory);
         tag.putDouble("gridActiveTint", gridActiveTint);
         tag.putBoolean("gridActiveFirst", gridActiveFirst);
         tag.putBoolean("ringEnabled", ringEnabled);
         tag.putBoolean("ringWall", ringWall);
         tag.putBoolean("ringFloor", ringFloor);
         tag.putBoolean("ringRainbow", ringRainbow);
         tag.putString("ringColorPreset", ringColorPreset.name());
         tag.putString("recentModules", String.join(",", recentModuleNames));
         NbtIo.write(tag, STATE_FILE);
      } catch (IOException var1) {
         MeteorClient.LOG.error("Failed to save Eclipse state.", var1);
      }
   }

   public static void resetSettings() {
      enabled = true;
      layoutMode = EclipseLayoutMode.Central;
      guiKeybind = Keybind.none();
      themeMode = EclipseThemeMode.DarkYellow;
      backdropOpacity = 0.7;
      panelScale = 1.0;
      rowDensity = 1.0;
      fontPreset = EclipseFontPreset.MeteorDefault;
      showDescriptions = true;
      showFavorites = true;
      compactRows = false;
      clickSounds = true;
      toggleSounds = true;
      soundVolume = 0.55;
      guiAnimations = true;
      animationSpeed = 1.0;
      smoothScrolling = true;
      scrollSpeed = 1.0;
      gridView = false;
      gridColumns = 3;
      gridShowDescription = false;
      gridCardScale = 1.0;
      gridCardRounding = 10.0;
      gridShowKeybind = false;
      gridShowCategory = false;
      gridActiveTint = 0.13;
      gridActiveFirst = false;
      ringEnabled = true;
      ringWall = true;
      ringFloor = true;
      ringRainbow = true;
      ringColorPreset = TargetRingColorPreset.Eclipse;
      saveState();
   }

   public static void openSelected(GuiTheme theme) {
      MeteorClient.mc.setScreen(new EclipseScreen(theme));
   }

   public static void openCentral(GuiTheme theme) {
      MeteorClient.mc.setScreen(new EclipseScreen(theme));
   }

   public static void openHudEditor(GuiTheme theme) {
      MeteorClient.mc.setScreen(new HudEditorScreen(theme));
   }

   public static boolean isGuiSupported() {
      return true;
   }

   public static boolean isEnabled() {
      loadState();
      return enabled;
   }

   public static void setEnabled(boolean value) {
      enabled = value;
      saveState();
   }

   public static EclipseLayoutMode layoutMode() {
      loadState();
      return layoutMode;
   }

   public static void setLayoutMode(EclipseLayoutMode value) {
      layoutMode = value == null ? EclipseLayoutMode.Central : value;
      saveState();
   }

   public static Keybind guiKeybind() {
      loadState();
      return guiKeybind;
   }

   public static void setGuiKeybind(Keybind value) {
      guiKeybind = value == null ? Keybind.none() : value.copy();
      saveState();
   }

   public static EclipseThemeMode themeMode() {
      loadState();
      return themeMode;
   }

   public static void setThemeMode(EclipseThemeMode value) {
      themeMode = value == null ? EclipseThemeMode.DarkYellow : value;
      saveState();
   }

   public static double backdropOpacity() {
      loadState();
      return backdropOpacity;
   }

   public static void setBackdropOpacity(double value) {
      backdropOpacity = clamp(value, 0.15, 0.95);
      saveState();
   }

   public static double panelScale() {
      loadState();
      return panelScale;
   }

   public static void setPanelScale(double value) {
      panelScale = clamp(value, 0.7, 1.7);
      saveState();
   }

   public static double rowDensity() {
      loadState();
      return rowDensity;
   }

   public static void setRowDensity(double value) {
      rowDensity = clamp(value, 0.75, 1.35);
      saveState();
   }

   public static EclipseFontPreset fontPreset() {
      loadState();
      return fontPreset;
   }

   public static void setFontPreset(EclipseFontPreset value) {
      fontPreset = value == null ? EclipseFontPreset.MeteorDefault : value;
      applyFontPreset();
      saveState();
   }

   public static boolean showDescriptions() {
      loadState();
      return showDescriptions;
   }

   public static void setShowDescriptions(boolean value) {
      showDescriptions = value;
      saveState();
   }

   public static boolean showFavorites() {
      loadState();
      return showFavorites;
   }

   public static void setShowFavorites(boolean value) {
      showFavorites = value;
      saveState();
   }

   public static boolean compactRows() {
      loadState();
      return compactRows;
   }

   public static void setCompactRows(boolean value) {
      compactRows = value;
      saveState();
   }

   public static boolean clickSounds() {
      loadState();
      return clickSounds;
   }

   public static void setClickSounds(boolean value) {
      clickSounds = value;
      saveState();
   }

   public static boolean toggleSounds() {
      loadState();
      return toggleSounds;
   }

   public static void setToggleSounds(boolean value) {
      toggleSounds = value;
      saveState();
   }

   public static double soundVolume() {
      loadState();
      return soundVolume;
   }

   public static void setSoundVolume(double value) {
      soundVolume = clamp(value, 0.0, 1.0);
      saveState();
   }

   public static boolean guiAnimations() {
      loadState();
      return guiAnimations;
   }

   public static void setGuiAnimations(boolean value) {
      guiAnimations = value;
      saveState();
   }

   public static double animationSpeed() {
      loadState();
      return animationSpeed;
   }

   public static void setAnimationSpeed(double value) {
      animationSpeed = clamp(value, 0.4, 2.5);
      saveState();
   }

   public static boolean smoothScrolling() {
      loadState();
      return smoothScrolling;
   }

   public static void setSmoothScrolling(boolean value) {
      smoothScrolling = value;
      saveState();
   }

   public static double scrollSpeed() {
      loadState();
      return scrollSpeed;
   }

   public static void setScrollSpeed(double value) {
      scrollSpeed = clamp(value, 0.55, 1.8);
      saveState();
   }

   public static boolean gridView() {
      loadState();
      return gridView;
   }

   public static void setGridView(boolean value) {
      gridView = value;
      saveState();
   }

   public static int gridColumns() {
      loadState();
      return gridColumns;
   }

   public static void setGridColumns(int value) {
      gridColumns = (int)clamp(value, 2.0, 5.0);
      saveState();
   }

   public static boolean gridShowDescription() {
      loadState();
      return gridShowDescription;
   }

   public static void setGridShowDescription(boolean value) {
      gridShowDescription = value;
      saveState();
   }

   public static double gridCardScale() {
      loadState();
      return gridCardScale;
   }

   public static void setGridCardScale(double value) {
      gridCardScale = clamp(value, 0.7, 1.4);
      saveState();
   }

   public static double gridCardRounding() {
      loadState();
      return gridCardRounding;
   }

   public static void setGridCardRounding(double value) {
      gridCardRounding = clamp(value, 2.0, 18.0);
      saveState();
   }

   public static boolean gridShowKeybind() {
      loadState();
      return gridShowKeybind;
   }

   public static void setGridShowKeybind(boolean value) {
      gridShowKeybind = value;
      saveState();
   }

   public static boolean gridShowCategory() {
      loadState();
      return gridShowCategory;
   }

   public static void setGridShowCategory(boolean value) {
      gridShowCategory = value;
      saveState();
   }

   public static double gridActiveTint() {
      loadState();
      return gridActiveTint;
   }

   public static void setGridActiveTint(double value) {
      gridActiveTint = clamp(value, 0.03, 0.35);
      saveState();
   }

   public static boolean gridActiveFirst() {
      loadState();
      return gridActiveFirst;
   }

   public static void setGridActiveFirst(boolean value) {
      gridActiveFirst = value;
      saveState();
   }

   public static boolean ringEnabled() {
      loadState();
      return ringEnabled;
   }

   public static void setRingEnabled(boolean value) {
      ringEnabled = value;
      saveState();
   }

   public static boolean ringWall() {
      loadState();
      return ringWall;
   }

   public static void setRingWall(boolean value) {
      ringWall = value;
      saveState();
   }

   public static boolean ringFloor() {
      loadState();
      return ringFloor;
   }

   public static void setRingFloor(boolean value) {
      ringFloor = value;
      saveState();
   }

   public static boolean ringRainbow() {
      loadState();
      return ringRainbow;
   }

   public static void setRingRainbow(boolean value) {
      ringRainbow = value;
      saveState();
   }

   public static TargetRingColorPreset ringColorPreset() {
      loadState();
      return ringColorPreset;
   }

   public static void setRingColorPreset(TargetRingColorPreset value) {
      ringColorPreset = value == null ? TargetRingColorPreset.Eclipse : value;
      saveState();
   }

   public static List<String> recentModuleNames() {
      loadState();
      return Collections.unmodifiableList(recentModuleNames);
   }

   public static void recordModuleToggle(String moduleName) {
      recentModuleNames.remove(moduleName);
      recentModuleNames.add(0, moduleName);
      if (recentModuleNames.size() > 8) {
         recentModuleNames.subList(8, recentModuleNames.size()).clear();
      }

      saveState();
   }

   public static void applyFontPreset() {
      loadState();
      if (fontPreset.familyName != null) {
         Config config = Config.get();
         FontFamily family = Fonts.getFamily(fontPreset.familyName);
         if (config != null && family != null) {
            FontFace face = family.get(Type.Regular);
            if (face != null) {
               if (!(Boolean)config.customFont.get()) {
                  config.customFont.set(true);
               }

               if (!face.equals(config.font.get())) {
                  config.font.set(face);
               }
            }
         }
      }
   }

   private static void sanitize() {
      backdropOpacity = clamp(backdropOpacity, 0.15, 0.95);
      panelScale = clamp(panelScale, 0.7, 1.7);
      rowDensity = clamp(rowDensity, 0.75, 1.35);
      soundVolume = clamp(soundVolume, 0.0, 1.0);
      animationSpeed = clamp(animationSpeed, 0.4, 2.5);
      scrollSpeed = clamp(scrollSpeed, 0.55, 1.8);
      gridColumns = (int)clamp(gridColumns, 2.0, 5.0);
      gridCardScale = clamp(gridCardScale, 0.7, 1.4);
      gridCardRounding = clamp(gridCardRounding, 2.0, 18.0);
      gridActiveTint = clamp(gridActiveTint, 0.03, 0.35);
      if (ringColorPreset == null) {
         ringColorPreset = TargetRingColorPreset.Eclipse;
      }
   }

   private static double clamp(double value, double min, double max) {
      return Math.max(min, Math.min(max, value));
   }

   @EventHandler
   private void onKey(KeyEvent event) {
      if (event.action == KeyAction.Press && isEnabled() && MeteorClient.mc.currentScreen == null) {
         if (guiKeybind.matches(true, event.key, event.modifiers)) {
            openSelected(GuiThemes.get());
            event.cancel();
         }
      }
   }

   @EventHandler
   private void onMouseButton(MouseClickEvent event) {
      if (event.action == KeyAction.Press && isEnabled() && MeteorClient.mc.currentScreen == null) {
         if (guiKeybind.matches(false, event.button(), 0)) {
            openSelected(GuiThemes.get());
            event.cancel();
         }
      }
   }
}
