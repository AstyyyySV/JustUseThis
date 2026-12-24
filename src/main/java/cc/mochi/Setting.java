package cc.mochi;

import java.util.function.Supplier;

public abstract class Setting {
   private Supplier<Boolean> visibility = () -> initialVisibility();
   private String name;

   public Setting(String name2) {
      this.name = name2;
   }

   public String getName() {
      return this.name;
   }

   public Supplier getVisibility() {
      return getVisibility2(this);
   }

   public boolean isVisible() {
      return getVisibility2(this).get();
   }

   public abstract void reset();

   public static Supplier<Boolean> getVisibility2(Setting setting) {
      return setting.visibility;
   }

   public void setName(String name2) {
      setName2(this, name2);
   }

   public static void setName2(Setting setting, String name2) {
      setting.name = name2;
   }

   private static Boolean defaultVisibility() {
      return true;
   }

   public abstract boolean isDefault();

   public void setVisibility(Supplier supplier) {
      this.visibility = supplier != null ? supplier : () -> defaultVisibility();
   }

   private static Boolean initialVisibility() {
      return true;
   }
}
