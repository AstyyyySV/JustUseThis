package com.mathelord.eclipse.gui;

public enum EclipseFontPreset {
   MeteorDefault("Meteor Default", null),
   Comfortaa("Comfortaa", "Comfortaa"),
   JetBrainsMono("JetBrains Mono", "JetBrains Mono"),
   TwCenMt("Tw Cen MT", "Tw Cen MT"),
   Pixelation("Pixelation", "Pixelation");

   public final String title;
   public final String familyName;

   private EclipseFontPreset(String title, String familyName) {
      this.title = title;
      this.familyName = familyName;
   }

   public static EclipseFontPreset fromName(String name) {
      for (EclipseFontPreset preset : values()) {
         if (preset.name().equalsIgnoreCase(name) || preset.title.equalsIgnoreCase(name)) {
            return preset;
         }
      }

      return MeteorDefault;
   }
}
