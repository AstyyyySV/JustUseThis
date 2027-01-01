package com.mathelord.eclipse.gui;

import meteordevelopment.meteorclient.utils.render.color.Color;

public enum EclipseThemeMode {
   DarkYellow("Dark Yellow", new Color(232, 205, 73), false),
   Purple("Purple", new Color(145, 81, 235), false),
   Blue("Blue", new Color(74, 143, 236), false),
   Green("Green", new Color(48, 194, 126), false),
   Red("Red", new Color(238, 77, 93), false),
   Rainbow("Rainbow", new Color(255, 100, 100), false),
   Custom("Custom", new Color(145, 81, 235), false),
   LightBlue("Light Blue", new Color(37, 120, 220), true),
   LightPurple("Light Purple", new Color(120, 60, 210), true),
   LightGreen("Light Green", new Color(30, 160, 95), true);

   public final String title;
   public final boolean light;
   private final Color accent;

   private EclipseThemeMode(String title, Color accent, boolean light) {
      this.title = title;
      this.accent = accent;
      this.light = light;
   }

   public Color accent() {
      return new Color(this.accent);
   }

   public boolean isLight() {
      return this.light;
   }

   public static EclipseThemeMode fromName(String name) {
      for (EclipseThemeMode mode : values()) {
         if (mode.name().equalsIgnoreCase(name) || mode.title.equalsIgnoreCase(name)) {
            return mode;
         }
      }

      return DarkYellow;
   }
}
