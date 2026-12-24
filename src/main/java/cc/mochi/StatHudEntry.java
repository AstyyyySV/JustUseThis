package cc.mochi;

import java.awt.Color;

public record StatHudEntry(String label, String value, Color color) {
   public String getValue() {
      return this.value;
   }

   public Color getColor() {
      return this.color;
   }

   public String getLabel() {
      return this.label;
   }
}
