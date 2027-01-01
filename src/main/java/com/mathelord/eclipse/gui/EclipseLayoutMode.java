package com.mathelord.eclipse.gui;

public enum EclipseLayoutMode {
   Central("Central");

   public final String title;

   private EclipseLayoutMode(String title) {
      this.title = title;
   }

   public static EclipseLayoutMode fromName(String name) {
      for (EclipseLayoutMode mode : values()) {
         if (mode.name().equalsIgnoreCase(name) || mode.title.equalsIgnoreCase(name)) {
            return mode;
         }
      }

      return Central;
   }
}
