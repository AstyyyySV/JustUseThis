package cc.jtu;

public class JtuClientAccess {
   public static JtuClient getINSTANCE() {
      return JtuClient.INSTANCE;
   }

   public static ConfirmationDialog getConfirmationDialog(ModuleBrowser moduleBrowser) {
      return moduleBrowser.confirmationDialog;
   }

}
