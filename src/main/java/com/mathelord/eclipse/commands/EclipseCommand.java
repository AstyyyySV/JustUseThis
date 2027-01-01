package com.mathelord.eclipse.commands;

import com.mathelord.eclipse.aim.DecoupledAimState;
import com.mathelord.eclipse.gui.EclipseLayoutMode;
import com.mathelord.eclipse.gui.EclipseManager;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.gui.GuiThemes;
import net.minecraft.command.CommandSource;

public class EclipseCommand extends Command {
   private boolean decoupledConfirmationPending;

   public EclipseCommand() {
      super("eclipse", "Controls the Eclipse mode.", new String[]{"eclipse", "egui"});
   }

   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.executes(context -> this.open());
      builder.then(literal("open").executes(context -> this.open()));
      builder.then(literal("on").executes(context -> this.setEnabled(true)));
      builder.then(literal("off").executes(context -> this.setEnabled(false)));
      builder.then(literal("reset").executes(context -> this.reset()));
      builder.then(
         ((LiteralArgumentBuilder)literal("mode").executes(context -> this.showMode()))
            .then(literal("central").executes(context -> this.setMode(EclipseLayoutMode.Central)))
      );
      builder.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)literal("decoupled").executes(context -> this.showDecoupled()))
               .then(literal("on").executes(context -> this.setDecoupled(true))))
            .then(literal("off").executes(context -> this.setDecoupled(false)))
      );
      builder.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)literal("teststeer").executes(context -> this.showTestSteering()))
               .then(literal("on").executes(context -> this.setTestSteering(true))))
            .then(literal("off").executes(context -> this.setTestSteering(false)))
      );
   }

   private int open() {
      EclipseManager.openSelected(GuiThemes.get());
      return 1;
   }

   private int setEnabled(boolean value) {
      if (value && !EclipseManager.isGuiSupported()) {
         this.info("Eclipse GUI is not supported on this version of Minecraft.", new Object[0]);
         return 1;
      } else {
         if (EclipseManager.isEnabled() == value) {
            this.info("Eclipse mode is already " + (value ? "on" : "off") + ".", new Object[0]);
         } else {
            EclipseManager.setEnabled(value);
            this.info("Eclipse mode set to " + (value ? "on" : "off") + ".", new Object[0]);
         }

         return 1;
      }
   }

   private int reset() {
      EclipseManager.resetSettings();
      this.info("Eclipse settings reset.", new Object[0]);
      return 1;
   }

   private int showMode() {
      this.info("Eclipse layout mode is " + EclipseManager.layoutMode().title + ".", new Object[0]);
      return 1;
   }

   private int setMode(EclipseLayoutMode mode) {
      EclipseManager.setLayoutMode(mode);
      this.info("Eclipse layout mode set to " + mode.title + ".", new Object[0]);
      return 1;
   }

   private int showDecoupled() {
      this.info("Decoupled aim is " + (DecoupledAimState.isGloballyEnabled() ? "on" : "off") + ".", new Object[0]);
      return 1;
   }

   private int setDecoupled(boolean value) {
      if (value) {
         if (DecoupledAimState.isGloballyEnabled()) {
            this.decoupledConfirmationPending = false;
            this.info("Decoupled aim is already on.", new Object[0]);
            return 1;
         }

         if (!this.decoupledConfirmationPending) {
            this.decoupledConfirmationPending = true;
            this.info("This is not finished and maybe does not bypass anticheats. If u wanna use it type the command again.", new Object[0]);
            return 1;
         }
      } else {
         this.decoupledConfirmationPending = false;
      }

      DecoupledAimState.setGloballyEnabled(value);
      this.decoupledConfirmationPending = false;
      this.info("Decoupled aim set to " + (value ? "on" : "off") + ".", new Object[0]);
      return 1;
   }

   private int showTestSteering() {
      this.info(this.testSteeringStatus(), new Object[0]);
      return 1;
   }

   private int setTestSteering(boolean value) {
      DecoupledAimState.setTestSteeringEnabled(value);
      this.info(this.testSteeringStatus(), new Object[0]);
      return 1;
   }

   private String testSteeringStatus() {
      return "Test Steering: " + (DecoupledAimState.isTestSteeringEnabled() ? "ON" : "OFF");
   }
}
