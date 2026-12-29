package cc.jtu;

public final class ThemeManagerModule extends Module {
   public ThemeManagerModule() {
      super("Theme Manager", "Opens the theme manager", -1, ModuleCategory.CLIENT);
   }

   @Override
   public void onEnable() {
      mc.setScreen(new ThemesScreen());

      this.setEnabled(false);
   }
}
