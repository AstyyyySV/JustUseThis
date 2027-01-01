package com.mathelord.eclipse;

import baritone.silentaim.SilentAimBridge;
import com.mathelord.eclipse.aim.DecoupledAimState;
import com.mathelord.eclipse.aim.SilentAimSystem;
import com.mathelord.eclipse.commands.EclipseCommand;
import com.mathelord.eclipse.gui.EclipseManager;
import com.mathelord.eclipse.hud.ArrayListHud;
import com.mathelord.eclipse.hud.CpsHud;
import com.mathelord.eclipse.hud.KeystrokesHud;
import com.mathelord.eclipse.hud.ModuleMindHud;
import com.mathelord.eclipse.hud.TargetHud;
import com.mathelord.eclipse.hud.TestSteerKeysHud;
import com.mathelord.eclipse.input.ActivationClickHandler;
import com.mathelord.eclipse.input.CpsTracker;
import com.mathelord.eclipse.input.RealClickSimulator;
import com.mathelord.eclipse.modules.AimAssist;
import com.mathelord.eclipse.modules.AnchorAuraPlus;
import com.mathelord.eclipse.modules.AutoGG;
import com.mathelord.eclipse.modules.AutoGapPlus;
import com.mathelord.eclipse.modules.AutoToolPlus;
import com.mathelord.eclipse.modules.AutoTotemPlus;
import com.mathelord.eclipse.modules.AutoWebPlus;
import com.mathelord.eclipse.modules.BackTrack;
import com.mathelord.eclipse.modules.CrystalAuraPlus;
import com.mathelord.eclipse.modules.Eagle;
import com.mathelord.eclipse.modules.Hide;
import com.mathelord.eclipse.modules.HitSwap;
import com.mathelord.eclipse.modules.LeftClicker;
import com.mathelord.eclipse.modules.MultiPlace;
import com.mathelord.eclipse.modules.NoJumpDelay;
import com.mathelord.eclipse.modules.RightClicker;
import com.mathelord.eclipse.modules.SilentAura;
import com.mathelord.eclipse.modules.TargetStrafe;
import com.mathelord.eclipse.modules.TheDestroyer;
import com.mathelord.eclipse.modules.TriggerBot;
import com.mathelord.eclipse.network.ConnectionLag;
import com.mathelord.eclipse.render.TargetRingRenderer;
import com.mathelord.eclipse.util.ServerVersionDetector;
import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.GithubRepo;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudGroup;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.slf4j.Logger;

public class EclipseAddon extends MeteorAddon {
   public static final Logger LOG = LogUtils.getLogger();
   public static final Category ECLIPSE_CATEGORY = new Category("Eclipse");
   public static final HudGroup HUD_GROUP = new HudGroup("Eclipse");
   public static final String VERSION = "v0.5";

   public void onInitialize() {
      LOG.info("Initializing Eclipse");
      MeteorClient.EVENT_BUS.subscribe(new com.mathelord.eclipse.combat.MeteorGate());
      // CI only: apply every mixin once the game is running, then close.
      if (Boolean.getBoolean("eclipse.mixinAudit")) MeteorClient.EVENT_BUS.subscribe(new com.mathelord.eclipse.combat.MixinAudit());
      EclipseManager.init();
      ServerVersionDetector.init();
      DecoupledAimState.init();
      ActivationClickHandler.init();
      CpsTracker.init();
      RealClickSimulator.init();
      MeteorClient.EVENT_BUS.subscribe(SilentAimSystem.get());
      MeteorClient.EVENT_BUS.subscribe(TargetRingRenderer.get());
      MeteorClient.EVENT_BUS.subscribe(ConnectionLag.get());
      MeteorClient.EVENT_BUS.registerLambdaFactory("baritone.silentaim", EclipseAddon::createLambdaFactoryLookup);
      SilentAimBridge.install();
      Modules.get().add(new NoJumpDelay());
      Modules.get().add(new AutoGG());
      Modules.get().add(new AutoToolPlus());
      Modules.get().add(new TriggerBot());
      Modules.get().add(new HitSwap());
      Modules.get().add(new AimAssist());
      Modules.get().add(new AutoGapPlus());
      Modules.get().add(new SilentAura());
      Modules.get().add(new TheDestroyer());
      Modules.get().add(new BackTrack());
      Modules.get().add(new Hide());
      Modules.get().add(new CrystalAuraPlus());
      Modules.get().add(new Eagle());
      Modules.get().add(new AutoWebPlus());
      Modules.get().add(new AnchorAuraPlus());
      Modules.get().add(new AutoTotemPlus());
      Modules.get().add(new LeftClicker());
      Modules.get().add(new RightClicker());
      Modules.get().add(new MultiPlace());
      Modules.get().add(new TargetStrafe());
      Commands.add(new EclipseCommand());
      Hud.get().register(ArrayListHud.INFO);
      Hud.get().register(CpsHud.INFO);
      Hud.get().register(KeystrokesHud.INFO);
      Hud.get().register(ModuleMindHud.INFO);
      Hud.get().register(TargetHud.INFO);
      Hud.get().register(TestSteerKeysHud.INFO);
   }

   public void onRegisterCategories() {
      Modules.registerCategory(ECLIPSE_CATEGORY);
   }

   public String getPackage() {
      return "com.mathelord.eclipse";
   }

   public GithubRepo getRepo() {
      return new GithubRepo("Mathelord", "eclipse");
   }

   private static Lookup createLambdaFactoryLookup(Method method, Class<?> clazz) throws InvocationTargetException, IllegalAccessException {
      return (Lookup)method.invoke(null, clazz, MethodHandles.lookup());
   }
}
