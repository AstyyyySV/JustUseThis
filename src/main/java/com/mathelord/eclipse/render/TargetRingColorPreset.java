package com.mathelord.eclipse.render;

import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.util.math.MathHelper;

public enum TargetRingColorPreset {
   Eclipse("Eclipse", new Color(255, 214, 71), new Color(255, 112, 64)),
   Aqua("Aqua", new Color(42, 235, 255), new Color(64, 142, 255)),
   Violet("Violet", new Color(188, 90, 255), new Color(255, 73, 196)),
   Toxic("Toxic", new Color(83, 255, 96), new Color(218, 255, 55)),
   Fire("Fire", new Color(255, 64, 42), new Color(255, 176, 44)),
   Frost("Frost", new Color(210, 246, 255), new Color(83, 174, 255)),
   White("White", new Color(255, 255, 255), new Color(185, 210, 255));

   public final String title;
   private final Color primary;
   private final Color secondary;

   private TargetRingColorPreset(String title, Color primary, Color secondary) {
      this.title = title;
      this.primary = primary;
      this.secondary = secondary;
   }

   public Color colorAt(double position, int alpha) {
      double t = (1.0 - Math.cos(position * Math.PI * 2.0)) * 0.5;
      return new Color(
         lerp(this.primary.r, this.secondary.r, t),
         lerp(this.primary.g, this.secondary.g, t),
         lerp(this.primary.b, this.secondary.b, t),
         MathHelper.clamp(alpha, 0, 255)
      );
   }

   public static TargetRingColorPreset fromName(String name) {
      for (TargetRingColorPreset preset : values()) {
         if (preset.name().equalsIgnoreCase(name) || preset.title.equalsIgnoreCase(name)) {
            return preset;
         }
      }

      return Eclipse;
   }

   private static int lerp(int from, int to, double t) {
      return (int)Math.round(from + (to - from) * MathHelper.clamp(t, 0.0, 1.0));
   }
}
