package cc.mochi;

import java.awt.Color;
import java.util.Locale;

public class UiIconsAccess {
   public static Icon getCHECK() {
      return Icon.CHECK;
   }

   public static Icon getPLUS() {
      return Icon.PLUS;
   }

   public static UiLayer getMODAL() {
      return UiLayer.MODAL;
   }

   public static TextStyle getSTRONG() {
      return TextStyle.STRONG;
   }

   public static TextStyle computeTextStyle() {
      return TextStyle.LABEL;
   }

   public static ButtonVariant getGHOST() {
      return ButtonVariant.GHOST;
   }

   public static ChoiceSetting getAccentSourceSetting() {
      return ClickGuiModule.accentSourceSetting;
   }

   public static Icon getCHEVRON_LEFT() {
      return Icon.CHEVRON_LEFT;
   }

   public static TextStyle getCAPTION() {
      return TextStyle.CAPTION;
   }

   public static Icon getWRENCH() {
      return Icon.WRENCH;
   }

   public static Icon getTRASH() {
      return Icon.TRASH;
   }

   public static Color getWHITE() {
      return Color.WHITE;
   }

   public static Locale getROOT() {
      return Locale.ROOT;
   }
}
