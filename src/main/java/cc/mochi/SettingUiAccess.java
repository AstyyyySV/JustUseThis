package cc.mochi;

import java.awt.Color;
import java.util.Locale;

public class SettingUiAccess {
   public static UiLayer getMODAL() {
      return UiLayer.MODAL;
   }

   public static TextStyle getSTRONG() {
      return TextStyle.STRONG;
   }

   public static Locale getROOT() {
      return Locale.ROOT;
   }

   public static Color getWHITE() {
      return Color.WHITE;
   }

   public static ButtonVariant getPRIMARY() {
      return ButtonVariant.PRIMARY;
   }

   public static Icon getUSERS() {
      return Icon.USERS;
   }
}
