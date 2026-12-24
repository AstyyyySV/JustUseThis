package cc.mochi;

import java.util.Objects;

public class StringSetting extends Setting {
   private final String defaultValue;

   private String value;

   public StringSetting(String name, String string2) {
      super(name);
      this.defaultValue = string2;
      this.value = string2;
   }

   public static void setValue(StringSetting stringSetting, String value2) {
      stringSetting.value = value2;
   }

   public String getDefaultValue() {
      return this.defaultValue;
   }

   public static String getValue(StringSetting stringSetting) {
      return stringSetting.value;
   }

   @Override
   public boolean isDefault() {
      return Objects.equals(getValue(this), this.defaultValue);
   }

   @Override
   public void reset() {
      setValue(this, this.defaultValue);
   }

   public static void setValue2(StringSetting stringSetting, String value2) {
      stringSetting.value = value2;
   }

   public String getValue3() {
      return getValue(this);
   }

   public void setValue(String value2) {
      setValue2(this, value2);
   }
}
