package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.EclipseAddon;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;

public class Hide extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> hideNames = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("hide-names"))
                  .description("Replaces known player names in local rendered text with stable fake names."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> hideSkins = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("hide-skins")).description("Replaces rendered player skins with vanilla default skins client-side."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> hideTabList = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("hide-tab-list")).description("Spoofs names and skins shown in the local player list."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> hideServer = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("hide-server")).description("Replaces the current server name and address in local rendered text."))
               .defaultValue(true))
            .build()
      );
   private final Setting<String> fakeNamePrefix = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)new meteordevelopment.meteorclient.settings.StringSetting.Builder()
                     .name("fake-name-prefix"))
                  .description("Prefix used for generated fake player names."))
               .defaultValue("Player"))
            .build()
      );

   public Hide() {
      super(EclipseAddon.ECLIPSE_CATEGORY, "hide", "Client-side video privacy: spoofs visible player names, skins, tab list entries, and server text.");
   }

   public boolean shouldHideNames() {
      return this.isActive() && (Boolean)this.hideNames.get();
   }

   public boolean shouldHideSkins() {
      return this.isActive() && (Boolean)this.hideSkins.get();
   }

   public boolean shouldHideTabList() {
      return this.isActive() && (Boolean)this.hideTabList.get();
   }

   public boolean shouldHideServer() {
      return this.isActive() && (Boolean)this.hideServer.get();
   }

   public String fakeNamePrefix() {
      String value = ((String)this.fakeNamePrefix.get()).trim();
      return value.isEmpty() ? "Player" : value;
   }
}
