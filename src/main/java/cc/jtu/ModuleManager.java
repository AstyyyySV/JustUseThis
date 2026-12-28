package cc.jtu;

import cc.jtu.utils.platform.PlatformService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class ModuleManager {
   private final List<Module> modules = new ArrayList<>();

   private static boolean equals(Class objectValue, Module module) {
      return module.getClass().equals(objectValue);
   }

   public ModuleManager() {
      this.registerModules();
      this.addModules(new Module[]{new cc.jtu.script.ReloadScriptsModule()});
      this.addScripts();
      this.sortModules();
   }

   private void addScripts() {
      java.util.Set<String> taken = new java.util.HashSet<>();
      for (Module module : getModules2(this)) taken.add(module.getName());
      getModules2(this).addAll(cc.jtu.script.Scripts.load(taken));
   }

   /** Drops the script modules and reads the folder again, keeping the ones that were on. */
   public void reloadScripts() {
      java.util.Set<String> on = new java.util.HashSet<>();
      for (Module module : getModules2(this)) {
         if (module instanceof cc.jtu.script.ScriptModule && module.isEnabled()) {
            on.add(module.getName());
            module.setEnabled(false);
         }
      }
      getModules2(this).removeIf(module -> module instanceof cc.jtu.script.ScriptModule);
      this.addScripts();
      this.sortModules();
      for (Module module : getModules2(this)) if (on.contains(module.getName())) module.setEnabled(true);
   }

   public List getModulesByCategory(ModuleCategory moduleCategory) {
      return this.modules.stream().filter(module -> testModuleCategory(moduleCategory, module)).toList();
   }

   private static boolean testModuleCategory(ModuleCategory moduleCategory, Module module) {
      return ((module.getCategory() == moduleCategory ? 1 : 0) != 0);
   }

   public static List<Module> getModules2(ModuleManager moduleManager) {
      return moduleManager.modules;
   }

   private void registerModules() {
      Module[] moduleArray = new Module[24];

      moduleArray[0] = new TotemHitModule();
      moduleArray[1] = new AntiMissModule();

      moduleArray[2] = new KeyLavaModule();
      moduleArray[3] = new AutoPotModule();
      moduleArray[4] = new AutoWebModule();

      moduleArray[5] = new CrystalOptimizerModule();

      moduleArray[6] = new cc.jtu.combat.SwordTriggerModule();

      moduleArray[7] = new AutoComboModule();

      moduleArray[8] = new cc.jtu.combat.HitSelectModule();

      moduleArray[9] = new BreachSwapModule();
      moduleArray[10] = new SpearReachModule();

      moduleArray[11] = new AutoMaceModule();
      moduleArray[12] = new AutoAnchorModule();

      moduleArray[13] = new SilentSafeAnchorModule();

      moduleArray[14] = new LungeSwapModule();
      moduleArray[15] = new KeyAnchorModule();
      moduleArray[16] = new AimAssistModule();
      moduleArray[17] = new AutoStunModule();
      moduleArray[18] = new InstaCartModule();
      moduleArray[19] = new XbowCartModule();

      moduleArray[20] = new AutoCrystalModule();
      moduleArray[21] = new AutoHitCrystalModule();
      moduleArray[22] = new AutoDrainModule();

      moduleArray[23] = new RightClickShieldModule();
      Module[] adaptiveModuleArray = new Module[]{new PvpAiModule(), new cc.jtu.combat.AutoCritModule(),
            new cc.jtu.combat.ShieldBreakerModule(), new cc.jtu.combat.SwordSpacingModule()};
      this.addModules(moduleArray);
      this.addModules(adaptiveModuleArray);
      this.addModules(new Module[]{new cc.jtu.combat.WTapModule(), new cc.jtu.combat.AutoGapModule(),
            new cc.jtu.combat.WindLaunchModule(), new cc.jtu.combat.AutoWeaponModule(),
            new cc.jtu.combat.TargetStrafeModule(), new cc.jtu.combat.BacktrackModule(), new cc.jtu.combat.DTapModule(), new cc.jtu.combat.HitFlickModule(), new KothAutoMaceModule(),
            new cc.jtu.combat.SmartShieldModule(), new cc.jtu.combat.AutoClickerModule(), new cc.jtu.combat.ComboDetectorModule(),
            new cc.jtu.visual.MaceHudModule(), new cc.jtu.visual.HitMarkerModule(), new cc.jtu.visual.TrailModule(),
            new cc.jtu.visual.ChinaHatModule(), new cc.jtu.visual.LandingMarkerModule(), new cc.jtu.visual.TracersModule(), new cc.jtu.visual.ShockwaveModule(), new cc.jtu.visual.CrosshairModule(),
            new cc.jtu.visual.FirefliesModule(), new cc.jtu.visual.VignetteModule(), new cc.jtu.visual.SwordSlashModule(),
            new cc.jtu.visual.HitBurstModule(), new cc.jtu.visual.ComboModule(), new cc.jtu.visual.CooldownBarModule(), new cc.jtu.visual.CrystalGlowModule(),
            new cc.jtu.visual.CrystalBurstModule()});
      this.addModules(KothBridge.createModules().toArray(new Module[0]));
      Module[] moduleArray2 = new Module[]{new SprintModule(), null, null, null, null, null, null, null, null, null, null, null};

      moduleArray2[1] = new SpeedModule();
      moduleArray2[2] = new SnapTapModule();
      moduleArray2[3] = new NoJumpDelayModule();

      moduleArray2[4] = new ScaffoldModule();

      moduleArray2[5] = new JumpResetModule();
      moduleArray2[6] = new AutoWindChargeModule();

      moduleArray2[7] = new AutoMLGModule();
      moduleArray2[8] = new PearlSwitchModule();
      moduleArray2[9] = new KeyPearlModule();

      moduleArray2[10] = new PearlCatchModule();
      moduleArray2[11] = new GravityModule();
      this.addModules(moduleArray2);

      Module[] moduleArray3 = new Module[]{new AutoTotemModule(), new HoverTotemModule(), null, null, null, null, null, null, null, null, null, null, null, null};

      moduleArray3[2] = new PotRefillModule();

      moduleArray3[3] = new AutoCartRefillModule();

      moduleArray3[4] = new FastXPModule();

      moduleArray3[5] = new ReBuffNotifierModule();
      moduleArray3[6] = new NoBreakDelayModule();
      moduleArray3[7] = new NoHurtCamModule();
      moduleArray3[8] = new FreeCamModule();
      moduleArray3[9] = new AutoReconnectModule();

      moduleArray3[10] = new AutoRespawnModule();

      moduleArray3[11] = new NickModule();

      moduleArray3[12] = new MouseTweaksModule();

      moduleArray3[13] = new AutoToolModule();
      this.addModules(moduleArray3);
      Module[] moduleArray4 = new Module[23];

      moduleArray4[0] = new FullBrightModule();
      moduleArray4[1] = new DynamicIslandModule();

      moduleArray4[2] = new TargetHUDModule();
      moduleArray4[3] = new SwingSpeedModule();
      moduleArray4[4] = new NotificationsModule();
      moduleArray4[5] = new OutlineESPModule();
      moduleArray4[6] = new OutlinesModule();
      moduleArray4[7] = new TargetESPModule();
      moduleArray4[8] = new ArrayListModule();
      moduleArray4[9] = new TrajectoriesModule();

      moduleArray4[10] = new AntiDebuffModule();

      moduleArray4[11] = new HitFXModule();
      moduleArray4[12] = new JumpCirclesModule();
      moduleArray4[13] = new WatermarkModule();
      moduleArray4[14] = new KeyBindsModule();
      moduleArray4[15] = new StatsModule();
      moduleArray4[16] = new CoordinatesModule();

      moduleArray4[17] = new PotionsModule();
      moduleArray4[18] = new ArmorModule();

      moduleArray4[19] = new KeystrokesModule();
      moduleArray4[20] = new ESPModule();
      moduleArray4[21] = new NameTagsModule();
      moduleArray4[22] = new AtmosphereModule();
      this.addModules(moduleArray4);
      Object objectValue;
      if (PlatformService.isMobile()) {
         objectValue = new ClickGuiLauncherModule();
      } else {
         objectValue = new ClickGuiModule();
      }

      Object objectValue2 = objectValue;

      Module[] moduleArray5 = new Module[]{(Module)objectValue2, new ConfigManagerModule(), null, null, null, null, null};

      moduleArray5[2] = new ThemeManagerModule();

      moduleArray5[3] = new FriendsModule();

      moduleArray5[5] = new HudEditorModule();

      moduleArray5[6] = new ClickSimulationModule();
      this.addModules(java.util.Arrays.stream(moduleArray5).filter(java.util.Objects::nonNull).toArray(Module[]::new));
   }

   private void addModules(Module... moduleArray) {
      getModules2(this).addAll(Arrays.asList(moduleArray));
   }

   public List toList(Class objectValue) {
      return getModules2(this).stream().filter(module -> module.isEnabled()).filter(module2 -> objectValue.isInstance(module2)).map(module3 -> objectValue.cast((Module)module3)).toList();
   }

   public List toList2() {
      return getModules2(this).stream().filter(module -> module.isEnabled()).toList();
   }

   public List getModules() {
      return this.modules;
   }

   private void sortModules() {
      getModules2(this).sort(Comparator.comparing(module -> module.getName(), String.CASE_INSENSITIVE_ORDER));
   }

   public List getModulesByCategory2(ModuleCategory moduleCategory) {
      return this.getModulesByCategory(moduleCategory);
   }

   public Optional findFirst(Class objectValue) {
      return this.modules.stream().filter(module -> equals(objectValue, module)).map(module2 -> (Module)objectValue.cast((Module)module2)).findFirst();
   }
}
