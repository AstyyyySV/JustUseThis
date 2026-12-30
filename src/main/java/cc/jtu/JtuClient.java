package cc.jtu;

import cc.jtu.module.events.MouseModuleHandler;
import cc.jtu.utils.keybinding.simulation.SimulatedClicks;
import cc.jtu.utils.platform.PlatformService;
import io.github.racoondog.norbit.EventBus;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import meteordevelopment.orbit.IEventBus;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.helpers.NOPLogger;

public final class JtuClient implements ClientModInitializer {
   private final Logger logger = NOPLogger.NOP_LOGGER;
   public static MinecraftClient mc;
   public static final String CLIENT_VERSION = "v1.0";
   public final IEventBus JtuEventBus;
   public final ProfileManager profileManager;
   public final ModuleManager moduleManager;
   public static final boolean shouldUseMouseEvent = System.getProperty("os.name").toLowerCase().contains("windows");
   public final ConfigManager configManager;
   public final FontManager fontManager;
   public static JtuClient INSTANCE;
   public final MouseModuleHandler mouseModuleHandler;
   public final NotificationManager notificationManager;

   public Logger getLogger() {
      return this.logger;
   }

   public static void cleanupRenderers() {
      try {
         OutlinesModule.updateState();
      } catch (Throwable failure) {
      }

      try {
         try {
            if (RenderBackendManager.getINSTANCE().checkCondition2()) {
               HudBlurRenderer.updateState();
               GlassPanelRenderer.updateState8();
               CamouflageRenderer.updateState5();
            }
         } finally {
            RenderBackendManager.getINSTANCE().updateState2();
         }
      } catch (Throwable failure2) {
      }
   }

   private static Path configDir() {
      Path path = mc != null && mc.runDirectory != null ? mc.runDirectory.toPath() : Path.of(".");
      return path.resolve("config").resolve("jtu");
   }

   public ProfileManager getProfileManager() {
      return this.profileManager;
   }

   private static void callback$onInitializeClient$2(MinecraftClient minecraftClient) {
      cleanupRenderers();
   }

   public FontManager getFontManager() {
      return this.fontManager;
   }

   public ModuleManager getModuleManager() {
      return this.moduleManager;
   }

   public JtuClient() {
      INSTANCE = this;
      mc = MinecraftClient.getInstance();
      PlatformService.platform();
      this.JtuEventBus = EventBus.threadSafe();
      this.JtuEventBus.registerLambdaFactory("cc.jtu", (method, objectValue) -> callback$new$0(method, objectValue));
      this.moduleManager = new ModuleManager();
      this.fontManager = new FontManager();
      this.profileManager = new ProfileManager();
      this.configManager = new ConfigManager();
      this.mouseModuleHandler = new MouseModuleHandler();
      this.notificationManager = NotificationManager.getINSTANCE();
      this.JtuEventBus.subscribe(this.mouseModuleHandler);
      this.JtuEventBus.subscribe(this.notificationManager);
      this.JtuEventBus.subscribe(SimulatedClicks.get());
      this.JtuEventBus.subscribe(cc.jtu.combat.CombatTracker.INSTANCE);
      this.JtuEventBus.subscribe(EntityDamageTracker.getINSTANCE());
      this.JtuEventBus.subscribe(ActionSchedulers.getINSTANCE());
      this.JtuEventBus.subscribe(CombatTickBudget.getINSTANCE42());
      new Thread(() -> callback$new$1()).start();
   }

   public MouseModuleHandler getMouseModuleHandler() {
      return this.mouseModuleHandler;
   }

   public IEventBus getJtuEventBus() {
      return this.JtuEventBus;
   }

   private static Lookup callback$new$0(Method method, Class objectValue) throws InvocationTargetException, IllegalAccessException {
      return (Lookup)method.invoke(null, objectValue, MethodHandles.lookup());
   }

   private static void callback$new$1() {
      try {
         ModMenuIntegration.removeFromHiddenMods();
         Thread.sleep(1000L);
         ModMenuIntegration.removeFromHiddenMods();
      } catch (InterruptedException failure) {
         Thread.currentThread().interrupt();
      }
   }

   public void onInitializeClient() {
      if (Boolean.getBoolean("jtu.mixinAudit")) {
         org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit();
         System.out.println("JTU MIXIN AUDIT OK");
         System.exit(0);
      }
      if (Boolean.getBoolean("jtu.shot")) {
         int[] ticks = {0};
         java.util.function.IntConsumer shot = number -> net.minecraft.client.util.ScreenshotRecorder.takeScreenshot(
               net.minecraft.client.MinecraftClient.getInstance().getFramebuffer(), image -> {
                  try {
                     image.writeTo(java.nio.file.Path.of(System.getProperty("jtu.shotFile") + number + ".png"));
                  } catch (java.io.IOException e) {
                     e.printStackTrace();
                  }
               });
         net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.getOverlay() != null) return;
            int t = ++ticks[0];
            if (t == 20) client.getWindow().setWindowedSize(1600, 720);
            java.util.function.IntConsumer scale = n -> {
               client.options.getGuiScale().setValue(n);
               client.onResolutionChanged();
            };
            java.util.function.BiConsumer<String, String> open = (category, tab) -> {
               GuiState.get().category = category;
               try {
                  var field = PanelScreen.class.getDeclaredField("tab");
                  field.setAccessible(true);
                  field.set(null, tab);
               } catch (ReflectiveOperationException e) {
                  e.printStackTrace();
               }
               ClickGuiModule.showMenu();
            };
            if (t == 40) {
               scale.accept(2);
               GuiState state = GuiState.get();
               state.selected = "Strafe";
               state.favorites.add("Trigger Bot");
               state.favorites.add("Strafe");
               open.accept("COMBAT", "All");
            }
            java.util.function.Consumer<net.minecraft.client.gui.screen.Screen> show = screen -> net.minecraft.client.MinecraftClient.getInstance().setScreen(screen);
            if (t == 80) open.accept("COMBAT", "All");
            if (t == 100) shot.accept(0);
            if (t == 101) { int n = 0; for (Module m : GuiBase.modules(ModuleCategory.RENDER)) if (n++ % 2 == 0 && !m.getName().equals("Free Cam")) m.setEnabled(true); GuiState.get().selected = "Full Bright"; open.accept("RENDER", "All"); }
            if (t == 110) shot.accept(1);
            if (t == 111) show.accept(new BindsScreen());
            if (t == 130) shot.accept(2);
            if (t == 131) show.accept(new ScriptsScreen());
            if (t == 150) shot.accept(3);
            if (t == 151) show.accept(new IdeScreen("example_hud.lua"));
            if (t == 175) shot.accept(4);
            if (t == 176) { scale.accept(3); show.accept(new ConfigsScreen()); }
            if (t == 195) shot.accept(5);
            if (t == 196) { scale.accept(2); show.accept(new ThemesScreen()); }
            if (t == 215) shot.accept(6);
            if (t == 216) show.accept(new HudScreen());
            if (t == 235) shot.accept(7);
            if (t == 236) { ClickGuiModule.guiStyle.select("ClickGUI"); ClickGuiModule.showMenu(); }
            if (t == 255) shot.accept(8);
            if (t == 256) { ClickGuiModule.guiStyle.select("Panel"); FriendManager.updateState2("Steve_Bot"); FriendManager.updateState2("Alex_Test"); show.accept(new PlayersScreen()); }
            if (t == 275) shot.accept(9);
            if (t == 276) { MenuTheme.select(MenuTheme.BUILT_IN[2]); open.accept("COMBAT", "All"); }
            if (t == 295) shot.accept(10);
            if (t == 300) System.exit(0);
         });
      }
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)minecraftClient -> callback$onInitializeClient$2(minecraftClient));
   }

   public ConfigManager getConfigManager() {
      return this.configManager;
   }

   public NotificationManager getNotificationManager() {
      return this.notificationManager;
   }
}
