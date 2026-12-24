package cc.mochi;

public final class ClickGuiLauncherModule extends ClickGuiModule {
   @Override
   public void onEnable() {
      openMenu();
      this.setEnabled(false);
   }
}
