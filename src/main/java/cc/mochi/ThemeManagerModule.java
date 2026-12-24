package cc.mochi;

public final class ThemeManagerModule extends Module {
   public ThemeManagerModule() {
      super("Theme Manager", "Opens the theme manager", -1, ModuleCategory.CLIENT);
   }

   @Override
   public void onEnable() {
      ClickGuiScreen.updateStateForClickGuiTab(ClickGuiTab.THEMES);

      this.setEnabled(false);
   }
}
