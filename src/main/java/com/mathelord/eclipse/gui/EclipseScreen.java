package com.mathelord.eclipse.gui;

import com.mathelord.eclipse.render.TargetRingColorPreset;
import com.mathelord.eclipse.util.GameProfiles;
import com.mathelord.eclipse.util.Sounds;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.friends.Friend;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.profiles.Profile;
import meteordevelopment.meteorclient.systems.profiles.Profiles;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.network.MeteorExecutor;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.PlayerListEntry;

public class EclipseScreen extends TabScreen {
   public EclipseScreen(GuiTheme theme) {
      super(theme, (Tab)Tabs.get().getFirst());
   }

   public void initWidgets() {
      this.add(new EclipseScreen.WEclipse()).expandX().expandWidgetY();
   }

   @FunctionalInterface
   private interface BoolSetter {
      void set(boolean var1);
   }

   private record CategoryEntry(String name, Category category, boolean favorites, boolean recent, int count, int activeCount) {
      boolean matches(boolean selectedFavorites, boolean selectedRecent, Category selectedCategory) {
         if (this.favorites && selectedFavorites) {
            return true;
         } else if (this.recent && selectedRecent) {
            return true;
         } else {
            return !this.favorites && !this.recent && !selectedFavorites && !selectedRecent
               ? this.category != null && this.category.equals(selectedCategory)
               : false;
         }
      }

      String shortName() {
         return this.name.length() <= 18 ? this.name : this.name.substring(0, 15) + "...";
      }
   }

   @FunctionalInterface
   private interface ClickAction {
      void click(int var1);
   }

   private record ControlRow(String label, String value, boolean highlight, boolean isBool, EclipseScreen.ClickAction action, EclipseScreen.SliderConfig slider) {
      ControlRow(String label, String value, boolean highlight, boolean isBool, EclipseScreen.ClickAction action) {
         this(label, value, highlight, isBool, action, null);
      }

      boolean isSlider() {
         return this.slider != null;
      }
   }

   private static enum MainTab {
      Modules("Modules"),
      Hud("HUD"),
      Friends("Friends"),
      Profiles("Profiles");

      private final String title;

      private MainTab(String title) {
         this.title = title;
      }
   }

   private static enum ProfileAction {
      Load,
      Save,
      Config;
   }

   private record SearchResult(EclipseScreen.SearchType type, Module module, Friend friend, Profile profile) {
      static EclipseScreen.SearchResult module(Module module) {
         return new EclipseScreen.SearchResult(EclipseScreen.SearchType.Module, module, null, null);
      }

      static EclipseScreen.SearchResult friend(Friend friend) {
         return new EclipseScreen.SearchResult(EclipseScreen.SearchType.Friend, null, friend, null);
      }

      static EclipseScreen.SearchResult profile(Profile profile) {
         return new EclipseScreen.SearchResult(EclipseScreen.SearchType.Profile, null, null, profile);
      }

      String name() {
         return switch (this.type) {
            case Module -> this.module.title;
            case Friend -> this.friend.getName();
            case Profile -> (String)this.profile.name.get();
         };
      }

      String actionHint() {
         return switch (this.type) {
            case Module -> "L: Toggle";
            case Friend -> "R: Remove";
            case Profile -> "L: Load";
         };
      }
   }

   private static enum SearchType {
      Module("Module"),
      Friend("Friend"),
      Profile("Profile");

      private final String title;

      private SearchType(String title) {
         this.title = title;
      }
   }

   private static enum SettingsSection {
      General("General"),
      Modules("Modules"),
      SilentAim("Silent Aim"),
      Ring("Ring"),
      Baritone("Baritone"),
      GUI("GUI"),
      Sound("Sound");

      private final String title;

      private SettingsSection(String title) {
         this.title = title;
      }
   }

   private record SliderConfig(double min, double max, DoubleSupplier getter, DoubleConsumer setter, Function<Double, String> display) {
      String formatted() {
         return this.display.apply(this.getter.getAsDouble());
      }
   }

   private static final class WEclipse extends WWidget {
      private static final double SETTINGS_HEADER_HEIGHT = 54.0;
      private final List<EclipseScreen.CategoryEntry> categories = new ArrayList<>();
      private final List<Module> modules = new ArrayList<>();
      private final List<EclipseScreen.ControlRow> controls = new ArrayList<>();
      private final List<EclipseScreen.SearchResult> searchResults = new ArrayList<>();
      private final Map<String, Double> hoverAnimations = new HashMap<>();
      private final Map<String, Double> toggleAnimations = new HashMap<>();
      private EclipseScreen.MainTab activeTab = EclipseScreen.MainTab.Modules;
      private Category selectedCategory;
      private boolean selectedFavorites;
      private boolean selectedRecent;
      private boolean searchFocused = true;
      private boolean friendInputFocused;
      private boolean profileInputFocused;
      private boolean settingsOpen;
      private boolean settingsGridOpen;
      private boolean bindingGuiKey;
      private String search = "";
      private String friendInput = "";
      private String profileInput = "";
      private double moduleScroll;
      private double categoryScroll;
      private double settingsScroll;
      private double friendsScroll;
      private double profilesScroll;
      private double searchScroll;
      private double moduleScrollTarget;
      private double categoryScrollTarget;
      private double settingsScrollTarget;
      private double friendsScrollTarget;
      private double profilesScrollTarget;
      private double searchScrollTarget;
      private double frameDelta;
      private double openProgress;
      private double settingsProgress;
      private double lastMouseX;
      private double lastMouseY;
      private String notification;
      private long notificationUntil;
      private EclipseScreen.SettingsSection settingsSection;
      private EclipseScreen.SliderConfig draggedSlider;
      private boolean draggingThemeStrip;
      private String editingSliderLabel;
      private String sliderInput = "";
      private double panelX;
      private double panelY;
      private double panelW;
      private double panelH;
      private double sidebarX;
      private double sidebarY;
      private double sidebarW;
      private double sidebarH;
      private double contentX;
      private double contentY;
      private double contentW;
      private double contentH;
      private double searchX;
      private double searchY;
      private double searchW;
      private double searchH;
      private double friendInputX;
      private double friendInputY;
      private double friendInputW;
      private double friendInputH;
      private double friendAddX;
      private double friendAddY;
      private double friendAddW;
      private double friendAddH;
      private double profileInputX;
      private double profileInputY;
      private double profileInputW;
      private double profileInputH;
      private double profileNewX;
      private double profileNewY;
      private double profileNewW;
      private double profileNewH;
      private double listX;
      private double listY;
      private double listW;
      private double listH;
      private double settingsX;
      private double settingsY;
      private double settingsW;
      private double settingsH;
      private double settingsCloseX;
      private double settingsCloseY;
      private double settingsCloseSize;
      private double gearX;
      private double gearY;
      private double gearSize;

      protected void onCalculateSize() {
         this.width = 640.0;
         this.height = 420.0;
      }

      protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
         this.lastMouseX = mouseX;
         this.lastMouseY = mouseY;
         this.frameDelta = delta;
         EclipseManager.applyFontPreset();
         EclipsePalette palette = EclipsePalette.current();
         this.layout();
         this.refreshCategories();
         this.refreshModules();
         this.refreshSearchResults();
         this.refreshControls();
         this.clampScroll();
         this.updateOpenAnimation(delta);
         this.animateScroll(delta);
         double panelR = this.ui(6.0);
         renderer.quad(0.0, 0.0, this.width, this.height, palette.backdrop());
         this.drawSurface(renderer, palette, this.panelX, this.panelY, this.panelW, this.panelH, panelR, palette.panel());
         this.drawRoundedOutline(renderer, this.panelX, this.panelY, this.panelW, this.panelH, panelR, palette.border());
         this.roundedQuad(renderer, this.panelX, this.panelY, this.panelW, this.headerHeight(), panelR, palette.header());
         renderer.quad(this.panelX, this.panelY + this.headerHeight() - panelR, this.panelW, panelR, palette.header());
         renderer.quad(this.panelX, this.panelY + this.headerHeight(), this.panelW, this.ui(2.0), palette.accent());
         this.drawHeader(renderer, palette);
         if (!this.settingsOpen && this.activeTab == EclipseScreen.MainTab.Modules) {
            this.drawSurface(renderer, palette, this.sidebarX, this.sidebarY, this.sidebarW, this.sidebarH, 0.0, palette.sidebar());
            this.drawLineVertical(renderer, this.sidebarX + this.sidebarW, this.sidebarY, this.sidebarH, palette.border());
            this.drawSidebar(renderer, palette, mouseX, mouseY);
         }

         this.drawSurface(renderer, palette, this.contentX, this.contentY, this.contentW, this.contentH, 0.0, palette.content());
         this.updateSettingsAnimation(delta);
         if (this.activeTab == EclipseScreen.MainTab.Modules) {
            this.drawSearch(renderer, palette);
            if (this.hasGlobalSearch()) {
               this.drawSearchResults(renderer, palette, mouseX, mouseY);
            } else {
               this.drawModules(renderer, palette, mouseX, mouseY);
            }
         } else if (this.activeTab == EclipseScreen.MainTab.Friends) {
            this.drawFriends(renderer, palette, mouseX, mouseY);
         } else {
            this.drawProfiles(renderer, palette, mouseX, mouseY);
         }

         if (this.settingsProgress > 0.01) {
            this.drawSettings(renderer, palette, mouseX, mouseY);
         }

         this.drawNotification(renderer, palette);
      }

      private void drawHeader(GuiRenderer renderer, EclipsePalette palette) {
         double logoX = this.panelX + this.ui(24.0);
         double logoY = this.panelY + this.ui(22.0);
         renderer.text("ECLIPSE", logoX, logoY, palette.text(), true);
         renderer.text("v0.5", logoX + this.theme.textWidth("ECLIPSE") * 1.3 + this.ui(6.0), logoY + this.ui(4.0), palette.muted(), false);
         this.drawTopTabs(renderer, palette);
         this.drawGear(renderer, palette, this.gearX, this.gearY, this.gearSize, this.settingsOpen);
      }

      private void drawTopTabs(GuiRenderer renderer, EclipsePalette palette) {
         double x = this.panelX + this.ui(24.0);
         double y = this.panelY + this.ui(70.0);

         for (EclipseScreen.MainTab tab : EclipseScreen.MainTab.values()) {
            double w = Math.max(this.ui(86.0), this.theme.textWidth(tab.title) + this.ui(24.0));
            boolean hovered = this.contains(this.lastMouseX, this.lastMouseY, x, y - this.ui(13.0), w, this.ui(30.0));
            double hover = this.animationValue(this.hoverAnimations, "tab:" + tab.name(), !hovered && this.activeTab != tab ? 0.0 : 1.0, 16.0);
            double active = this.animationValue(this.toggleAnimations, "tab:" + tab.name(), this.activeTab == tab ? 1.0 : 0.0, 18.0);
            Color color = this.blend(palette.muted(), palette.text(), hover);
            renderer.text(tab.title, x, y - this.theme.textHeight() / 2.0, color, false);
            if (active > 0.01) {
               renderer.quad(
                  x, this.panelY + this.headerHeight() - this.ui(4.0), (w - this.ui(18.0)) * active, this.ui(4.0), this.withAlpha(palette.accent(), active)
               );
            }

            x += w + this.ui(20.0);
         }
      }

      private void drawGear(GuiRenderer renderer, EclipsePalette palette, double x, double y, double size, boolean selected) {
         Color color = selected ? palette.accent() : palette.muted();
         if (this.contains(this.lastMouseX, this.lastMouseY, x - this.ui(8.0), y - this.ui(8.0), size + this.ui(16.0), size + this.ui(16.0))) {
            renderer.quad(x - this.ui(8.0), y - this.ui(8.0), size + this.ui(16.0), size + this.ui(16.0), palette.rowHover());
         }

         double cx = x + size / 2.0;
         double cy = y + size / 2.0;
         double outerR = size * 0.48;
         double ringOuterR = size * 0.34;
         double ringInnerR = size * 0.15;
         double toothInnerR = size * 0.29;
         double toothWidth = this.ui(3.0);

         for (int i = 0; i < 8; i++) {
            double angle = (Math.PI * 2) * i / 8.0;
            this.drawThickLine(
               renderer,
               cx + Math.cos(angle) * toothInnerR,
               cy + Math.sin(angle) * toothInnerR,
               cx + Math.cos(angle) * outerR,
               cy + Math.sin(angle) * outerR,
               toothWidth,
               color
            );
         }

         this.drawRing(renderer, cx, cy, ringInnerR, ringOuterR, 28, color);
      }

      private void drawSidebar(GuiRenderer renderer, EclipsePalette palette, double mouseX, double mouseY) {
         renderer.quad(this.sidebarX + this.ui(14.0), this.sidebarY + this.ui(18.0), this.ui(2.0), this.ui(14.0), palette.accent());
         renderer.text("Categories", this.sidebarX + this.ui(22.0), this.sidebarY + this.ui(22.0), palette.text(), true);
         double rowH = this.categoryRowHeight();
         double gap = this.ui(6.0);
         double y = this.sidebarY + this.ui(66.0) - this.categoryScroll;
         double clipY = this.sidebarY + this.ui(58.0);
         double clipH = this.sidebarH - this.ui(70.0);
         renderer.scissorStart(this.sidebarX, clipY, this.sidebarW, clipH);

         for (EclipseScreen.CategoryEntry entry : this.categories) {
            boolean selected = entry.matches(this.selectedFavorites, this.selectedRecent, this.selectedCategory);
            boolean hovered = this.contains(mouseX, mouseY, this.sidebarX + this.ui(12.0), y, this.sidebarW - this.ui(24.0), rowH);
            double hover = this.animationValue(this.hoverAnimations, "category:" + entry.name, !hovered && !selected ? 0.0 : 1.0, 16.0);
            double active = this.animationValue(this.toggleAnimations, "category:" + entry.name, selected ? 1.0 : 0.0, 16.0);
            if (hover > 0.01) {
               this.drawSurface(
                  renderer,
                  palette,
                  this.sidebarX + this.ui(12.0),
                  y,
                  this.sidebarW - this.ui(24.0),
                  rowH,
                  this.ui(7.0),
                  this.withAlpha(this.blend(palette.rowHover(), palette.selected(), active), hover)
               );
               if (active > 0.01) {
                  this.roundedQuad(
                     renderer,
                     this.sidebarX + this.ui(12.0),
                     y + this.ui(8.0),
                     this.ui(3.0 + 3.0 * active),
                     rowH - this.ui(16.0),
                     this.ui(2.0),
                     this.withAlpha(palette.accent(), active)
                  );
               }
            }

            renderer.text(
               this.categorySymbol(entry) + entry.shortName(),
               this.sidebarX + this.ui(28.0),
               y + this.rowTextY(rowH),
               selected ? palette.text() : palette.muted(),
               false
            );
            if (entry.activeCount > 0) {
               String activeStr = String.valueOf(entry.activeCount);
               double pillPad = this.ui(7.0);
               double pillW = this.theme.textWidth(activeStr) + pillPad;
               double pillH = this.ui(16.0);
               double pillX = this.sidebarX + this.sidebarW - this.ui(22.0) - pillW;
               double pillY = y + (rowH - pillH) / 2.0;
               this.roundedQuad(renderer, pillX, pillY, pillW, pillH, this.ui(8.0), new Color(palette.accent().r, palette.accent().g, palette.accent().b, 48));
               renderer.text(activeStr, pillX + pillPad / 2.0, pillY + this.rowTextY(pillH), palette.accent(), false);
            } else {
               String countStr = Integer.toString(entry.count);
               renderer.text(
                  countStr, this.sidebarX + this.sidebarW - this.ui(22.0) - this.theme.textWidth(countStr), y + this.rowTextY(rowH), palette.muted(), false
               );
            }

            y += rowH + gap;
         }

         renderer.scissorEnd();
         this.drawScrollBar(
            renderer,
            palette,
            this.sidebarX + this.sidebarW - this.ui(7.0),
            clipY,
            clipH,
            this.categories.size() * (this.categoryRowHeight() + this.ui(6.0)),
            this.categoryScroll
         );
      }

      private void drawSearch(GuiRenderer renderer, EclipsePalette palette) {
         double sr = this.ui(12.0);
         this.drawTextSurface(renderer, palette, this.searchX, this.searchY, this.searchW, this.searchH, sr, palette.row());
         this.drawRoundedOutline(renderer, this.searchX, this.searchY, this.searchW, this.searchH, sr, this.searchFocused ? palette.accent() : palette.border());
         Color iconColor = palette.muted();
         double iconCX = this.searchX + this.ui(18.0);
         double iconCY = this.searchY + this.searchH / 2.0;
         this.drawRing(renderer, iconCX, iconCY, this.ui(4.0), this.ui(6.5), 16, iconColor);
         this.drawThickLine(renderer, iconCX + this.ui(4.5), iconCY + this.ui(4.5), iconCX + this.ui(8.0), iconCY + this.ui(8.0), this.ui(2.0), iconColor);
         String value = this.search.isEmpty() && !this.searchFocused
            ? "Search modules, friends, profiles..."
            : this.fitText(this.search, this.searchW - this.ui(50.0));
         Color color = this.search.isEmpty() && !this.searchFocused ? palette.muted() : palette.text();
         renderer.text(value, this.searchX + this.ui(34.0), this.searchY + this.ui(12.0), color, false);
         if (this.searchFocused && System.currentTimeMillis() / 450L % 2L == 0L) {
            double caretX = Math.min(this.searchX + this.searchW - this.ui(14.0), this.searchX + this.ui(34.0) + this.theme.textWidth(value));
            renderer.quad(caretX + this.ui(1.0), this.searchY + this.ui(11.0), this.ui(1.0), this.searchH - this.ui(22.0), palette.accent());
         }
      }

      private void drawModules(GuiRenderer renderer, EclipsePalette palette, double mouseX, double mouseY) {
         if (EclipseManager.gridView()) {
            this.drawModulesGrid(renderer, palette, mouseX, mouseY);
         } else {
            double rowH = this.moduleRowHeight();
            double gap = this.moduleGap();
            double y = this.listY - this.moduleScroll;
            renderer.scissorStart(this.listX, this.listY, this.listW, this.listH);
            if (this.modules.isEmpty()) {
               renderer.text("No modules", this.listX + this.ui(18.0), this.listY + this.ui(20.0), palette.muted(), false);
            }

            for (Module module : this.modules) {
               boolean visible = y + rowH >= this.listY && y <= this.listY + this.listH;
               if (visible) {
                  this.drawModuleRow(renderer, palette, module, this.listX, y, this.listW, rowH, mouseX, mouseY);
               }

               y += rowH + gap;
            }

            renderer.scissorEnd();
            this.drawScrollBar(
               renderer, palette, this.listX + this.listW - this.ui(7.0), this.listY, this.listH, this.modules.size() * (rowH + gap), this.moduleScroll
            );
         }
      }

      private void drawModulesGrid(GuiRenderer renderer, EclipsePalette palette, double mouseX, double mouseY) {
         int cols = EclipseManager.gridColumns();
         double gap = this.ui(8.0);
         double cardW = (this.listW - gap * (cols - 1)) / cols;
         double cardH = this.gridCardHeight();
         double startY = this.listY - this.moduleScroll;
         renderer.scissorStart(this.listX, this.listY, this.listW, this.listH);
         if (this.modules.isEmpty()) {
            renderer.text("No modules", this.listX + this.ui(18.0), this.listY + this.ui(20.0), palette.muted(), false);
         }

         for (int i = 0; i < this.modules.size(); i++) {
            int col = i % cols;
            int row = i / cols;
            double cardX = this.listX + col * (cardW + gap);
            double cardY = startY + row * (cardH + gap);
            if (cardY + cardH >= this.listY && cardY <= this.listY + this.listH) {
               this.drawModuleCard(renderer, palette, this.modules.get(i), cardX, cardY, cardW, cardH, mouseX, mouseY);
            }
         }

         renderer.scissorEnd();
         int rows = this.modules.isEmpty() ? 0 : (this.modules.size() + cols - 1) / cols;
         this.drawScrollBar(renderer, palette, this.listX + this.listW - this.ui(7.0), this.listY, this.listH, rows * (cardH + gap), this.moduleScroll);
      }

      private void drawModuleCard(
         GuiRenderer renderer, EclipsePalette palette, Module module, double cardX, double cardY, double cardW, double cardH, double mouseX, double mouseY
      ) {
         boolean hovered = this.contains(mouseX, mouseY, cardX, cardY, cardW, cardH);
         double hover = this.animationValue(this.hoverAnimations, "module:" + module.name, hovered ? 1.0 : 0.0, 18.0);
         double active = this.animationValue(this.toggleAnimations, "module:" + module.name, module.isActive() ? 1.0 : 0.0, 16.0);
         double r = this.ui(EclipseManager.gridCardRounding());
         this.drawSurface(renderer, palette, cardX, cardY, cardW, cardH, r, this.blend(palette.row(), palette.rowHover(), hover));
         if (active > 0.01) {
            this.drawSurface(renderer, palette, cardX, cardY, cardW, cardH, r, this.withAlpha(palette.accent(), active * EclipseManager.gridActiveTint()));
            this.roundedQuad(renderer, cardX, cardY + this.ui(8.0), this.ui(3.0), cardH - this.ui(16.0), this.ui(2.0), this.withAlpha(palette.accent(), active));
         }

         double toggleW = this.ui(34.0);
         double toggleX = cardX + cardW - this.ui(12.0) - toggleW;
         double nameMaxW = toggleX - cardX - this.ui(18.0);
         boolean hasDesc = EclipseManager.gridShowDescription();
         boolean hasCat = EclipseManager.gridShowCategory();
         boolean hasExtra = hasDesc || hasCat;
         boolean hasKeybind = EclipseManager.gridShowKeybind() && module.keybind.isSet();
         double lineH = this.theme.textHeight() + this.ui(4.0);
         double nameY = hasExtra ? cardY + this.ui(12.0) : cardY + cardH / 2.0 - this.theme.textHeight() / 2.0;
         renderer.text(this.fitText(module.title, nameMaxW), cardX + this.ui(14.0), nameY, active > 0.5 ? palette.text() : palette.muted(), false);
         double extraY = nameY + lineH;
         if (hasCat && module.category != null) {
            renderer.text(module.category.name, cardX + this.ui(14.0), extraY, palette.muted(), false);
            extraY += lineH;
         }

         if (hasDesc) {
            String desc = module.getInfoString();
            if (desc == null || desc.isBlank()) {
               desc = module.description;
            }

            if (desc != null && !desc.isBlank()) {
               renderer.text(this.fitText(desc, nameMaxW), cardX + this.ui(14.0), extraY, palette.muted(), false);
            }
         }

         if (hasKeybind) {
            String kb = module.keybind.toString();
            double kbW = this.theme.textWidth(kb) + this.ui(10.0);
            double kbH = this.ui(16.0);
            double kbX = cardX + cardW - this.ui(12.0) - kbW;
            double kbY = cardY + cardH - kbH - this.ui(8.0);
            this.drawTextSurface(
               renderer, palette, kbX, kbY, kbW, kbH, this.ui(4.0), new Color(palette.border().r, palette.border().g, palette.border().b, 180)
            );
            renderer.text(kb, kbX + this.ui(5.0), kbY + (kbH - this.theme.textHeight()) / 2.0, palette.muted(), false);
         }

         if (module.favorite) {
            renderer.text("*", toggleX - this.ui(24.0), cardY + cardH / 2.0 - this.theme.textHeight() / 2.0, palette.accent(), true);
         }

         this.drawToggle(renderer, palette, toggleX, cardY + cardH / 2.0 - this.ui(9.0), active);
      }

      private double gridCardHeight() {
         boolean hasDesc = EclipseManager.gridShowDescription();
         boolean hasCat = EclipseManager.gridShowCategory();
         boolean hasKeybind = EclipseManager.gridShowKeybind();
         int extraLines = (hasDesc ? 1 : 0) + (hasCat ? 1 : 0);
         double base = extraLines == 0 ? 50.0 : (extraLines == 1 ? 66.0 : 82.0);
         if (hasKeybind && extraLines == 0) {
            base = 66.0;
         }

         return this.ui(base * EclipseManager.gridCardScale());
      }

      private void drawFriends(GuiRenderer renderer, EclipsePalette palette, double mouseX, double mouseY) {
         double rowH = this.ui(56.0);
         double gap = this.ui(8.0);
         double y = this.listY - this.friendsScroll;
         renderer.text("Friends", this.listX, this.contentY + this.ui(22.0), palette.text(), true);
         this.drawFriendInput(renderer, palette);
         this.drawSearch(renderer, palette);
         if (this.hasGlobalSearch()) {
            this.drawSearchResults(renderer, palette, mouseX, mouseY);
         } else {
            renderer.scissorStart(this.listX, this.listY, this.listW, this.listH);
            if (Friends.get().isEmpty()) {
               renderer.text("No friends", this.listX + this.ui(18.0), this.listY + this.ui(20.0), palette.muted(), false);
            }

            for (Friend friend : Friends.get()) {
               if (friend.headTextureNeedsUpdate()) {
                  MeteorExecutor.execute(friend::updateInfo);
               }

               boolean visible = y + rowH >= this.listY && y <= this.listY + this.listH;
               if (visible) {
                  boolean hovered = this.contains(mouseX, mouseY, this.listX, y, this.listW, rowH);
                  this.drawSurface(
                     renderer,
                     palette,
                     this.listX + this.ui(4.0),
                     y + this.ui(2.0),
                     this.listW - this.ui(8.0),
                     rowH - this.ui(4.0),
                     this.ui(8.0),
                     hovered ? palette.rowHover() : palette.row()
                  );
                  renderer.texture(
                     this.listX + this.ui(16.0), y + this.ui(12.0), this.ui(32.0), this.ui(32.0), friend.getHead().needsRotate() ? 90.0 : 0.0, friend.getHead()
                  );
                  renderer.text(friend.getName(), this.listX + this.ui(62.0), y + this.rowTextY(rowH), palette.text(), false);
                  this.drawOnlineStatus(renderer, palette, this.listX + this.listW - this.ui(126.0), y + rowH / 2.0 - this.ui(5.0), this.isOnline(friend));
               }

               y += rowH + gap;
            }

            renderer.scissorEnd();
            this.drawScrollBar(
               renderer, palette, this.listX + this.listW - this.ui(7.0), this.listY, this.listH, Friends.get().count() * (rowH + gap), this.friendsScroll
            );
         }
      }

      private void drawFriendInput(GuiRenderer renderer, EclipsePalette palette) {
         this.drawTextSurface(renderer, palette, this.friendInputX, this.friendInputY, this.friendInputW, this.friendInputH, this.ui(8.0), palette.row());
         this.drawOutline(
            renderer, this.friendInputX, this.friendInputY, this.friendInputW, this.friendInputH, this.friendInputFocused ? palette.accent() : palette.border()
         );
         String text = this.friendInput.isBlank() && !this.friendInputFocused ? "Add friend name..." : this.friendInput;
         renderer.text(
            this.fitText(text, this.friendInputW - this.ui(28.0)),
            this.friendInputX + this.ui(14.0),
            this.friendInputY + this.rowTextY(this.friendInputH),
            this.friendInput.isBlank() && !this.friendInputFocused ? palette.muted() : palette.text(),
            false
         );
         if (this.friendInputFocused && System.currentTimeMillis() / 450L % 2L == 0L) {
            double caretX = Math.min(
               this.friendInputX + this.friendInputW - this.ui(12.0), this.friendInputX + this.ui(14.0) + this.theme.textWidth(this.friendInput)
            );
            renderer.quad(caretX + this.ui(1.0), this.friendInputY + this.ui(10.0), this.ui(1.0), this.friendInputH - this.ui(20.0), palette.accent());
         }

         boolean addHovered = this.contains(this.lastMouseX, this.lastMouseY, this.friendAddX, this.friendAddY, this.friendAddW, this.friendAddH);
         this.drawSurface(
            renderer,
            palette,
            this.friendAddX,
            this.friendAddY,
            this.friendAddW,
            this.friendAddH,
            this.ui(8.0),
            addHovered ? palette.rowHover() : palette.selected()
         );
         renderer.text(
            "Add",
            this.friendAddX + this.friendAddW / 2.0 - this.theme.textWidth("Add") / 2.0,
            this.friendAddY + this.rowTextY(this.friendAddH),
            palette.text(),
            false
         );
      }

      private void drawProfiles(GuiRenderer renderer, EclipsePalette palette, double mouseX, double mouseY) {
         double rowH = this.ui(52.0);
         double gap = this.ui(8.0);
         double y = this.listY - this.profilesScroll;
         renderer.text("Profiles", this.listX, this.contentY + this.ui(22.0), palette.text(), true);
         this.drawProfileInput(renderer, palette);
         this.drawSearch(renderer, palette);
         if (this.hasGlobalSearch()) {
            this.drawSearchResults(renderer, palette, mouseX, mouseY);
         } else {
            renderer.scissorStart(this.listX, this.listY, this.listW, this.listH);
            if (Profiles.get().isEmpty()) {
               renderer.text("No profiles", this.listX + this.ui(18.0), this.listY + this.ui(20.0), palette.muted(), false);
            }

            for (Profile profile : Profiles.get()) {
               boolean visible = y + rowH >= this.listY && y <= this.listY + this.listH;
               if (visible) {
                  boolean hovered = this.contains(mouseX, mouseY, this.listX, y, this.listW, rowH);
                  this.drawSurface(
                     renderer,
                     palette,
                     this.listX + this.ui(4.0),
                     y + this.ui(2.0),
                     this.listW - this.ui(8.0),
                     rowH - this.ui(4.0),
                     this.ui(8.0),
                     hovered ? palette.rowHover() : palette.row()
                  );
                  double loadW = this.profileActionButtonWidth("Load");
                  double saveW = this.profileActionButtonWidth("Save");
                  double configW = this.profileActionButtonWidth("Config");
                  double saveX = this.listX + this.listW - this.ui(20.0) - saveW;
                  double loadX = saveX - this.ui(8.0) - loadW;
                  double configX = loadX - this.ui(8.0) - configW;
                  renderer.text(
                     this.fitText((String)profile.name.get(), configX - this.listX - this.ui(34.0)),
                     this.listX + this.ui(22.0),
                     y + this.rowTextY(rowH),
                     palette.text(),
                     false
                  );
                  this.drawProfileActionButton(renderer, palette, "Load", loadX, y + rowH / 2.0 - this.ui(11.0), loadW, mouseX, mouseY);
                  this.drawProfileActionButton(renderer, palette, "Save", saveX, y + rowH / 2.0 - this.ui(11.0), saveW, mouseX, mouseY);
                  this.drawProfileActionButton(renderer, palette, "Config", configX, y + rowH / 2.0 - this.ui(11.0), configW, mouseX, mouseY);
               }

               y += rowH + gap;
            }

            renderer.scissorEnd();
            this.drawScrollBar(
               renderer,
               palette,
               this.listX + this.listW - this.ui(7.0),
               this.listY,
               this.listH,
               Profiles.get().getAll().size() * (rowH + gap),
               this.profilesScroll
            );
         }
      }

      private void drawProfileInput(GuiRenderer renderer, EclipsePalette palette) {
         this.drawTextSurface(renderer, palette, this.profileInputX, this.profileInputY, this.profileInputW, this.profileInputH, this.ui(8.0), palette.row());
         this.drawOutline(
            renderer,
            this.profileInputX,
            this.profileInputY,
            this.profileInputW,
            this.profileInputH,
            this.profileInputFocused ? palette.accent() : palette.border()
         );
         String text = this.profileInput.isBlank() && !this.profileInputFocused ? "Profile name..." : this.profileInput;
         renderer.text(
            this.fitText(text, this.profileInputW - this.ui(28.0)),
            this.profileInputX + this.ui(14.0),
            this.profileInputY + this.rowTextY(this.profileInputH),
            this.profileInput.isBlank() && !this.profileInputFocused ? palette.muted() : palette.text(),
            false
         );
         if (this.profileInputFocused && System.currentTimeMillis() / 450L % 2L == 0L) {
            double caretX = Math.min(
               this.profileInputX + this.profileInputW - this.ui(12.0), this.profileInputX + this.ui(14.0) + this.theme.textWidth(this.profileInput)
            );
            renderer.quad(caretX + this.ui(1.0), this.profileInputY + this.ui(10.0), this.ui(1.0), this.profileInputH - this.ui(20.0), palette.accent());
         }

         boolean newHovered = this.contains(this.lastMouseX, this.lastMouseY, this.profileNewX, this.profileNewY, this.profileNewW, this.profileNewH);
         this.drawSurface(
            renderer,
            palette,
            this.profileNewX,
            this.profileNewY,
            this.profileNewW,
            this.profileNewH,
            this.ui(8.0),
            newHovered ? palette.rowHover() : palette.selected()
         );
         renderer.text(
            "+ New",
            this.profileNewX + this.profileNewW / 2.0 - this.theme.textWidth("+ New") / 2.0,
            this.profileNewY + this.rowTextY(this.profileNewH),
            palette.text(),
            false
         );
      }

      private void drawProfileActionButton(
         GuiRenderer renderer, EclipsePalette palette, String label, double x, double y, double w, double mouseX, double mouseY
      ) {
         double h = this.ui(22.0);
         boolean hovered = this.contains(mouseX, mouseY, x, y, w, h);
         Color border = hovered ? palette.accent() : palette.border();
         Color fill = hovered ? palette.selected() : palette.rowHover();
         double inset = this.ui(1.0);
         this.drawSurface(renderer, palette, x, y, w, h, h / 2.0, border);
         this.drawSurface(renderer, palette, x + inset, y + inset, w - inset * 2.0, h - inset * 2.0, (h - inset * 2.0) / 2.0, fill);
         renderer.text(label, x + w / 2.0 - this.theme.textWidth(label) / 2.0, y + this.rowTextY(h), hovered ? palette.text() : palette.muted(), false);
      }

      private double profileActionButtonWidth(String label) {
         return this.theme.textWidth(label) + this.ui(22.0);
      }

      private void drawSearchResults(GuiRenderer renderer, EclipsePalette palette, double mouseX, double mouseY) {
         double rowH = this.ui(52.0);
         double gap = this.ui(8.0);
         double y = this.listY - this.searchScroll;
         renderer.scissorStart(this.listX, this.listY, this.listW, this.listH);
         if (this.searchResults.isEmpty()) {
            renderer.text("No results", this.listX + this.ui(18.0), this.listY + this.ui(20.0), palette.muted(), false);
         }

         for (EclipseScreen.SearchResult result : this.searchResults) {
            boolean visible = y + rowH >= this.listY && y <= this.listY + this.listH;
            if (visible) {
               boolean hovered = this.contains(mouseX, mouseY, this.listX, y, this.listW, rowH);
               this.drawSurface(
                  renderer,
                  palette,
                  this.listX + this.ui(4.0),
                  y + this.ui(2.0),
                  this.listW - this.ui(8.0),
                  rowH - this.ui(4.0),
                  this.ui(8.0),
                  hovered ? palette.rowHover() : palette.row()
               );
               if (result.type() == EclipseScreen.SearchType.Module && result.module() != null) {
                  double active = this.animationValue(this.toggleAnimations, "module:" + result.module().name, result.module().isActive() ? 1.0 : 0.0, 16.0);
                  if (active > 0.01) {
                     this.drawSurface(
                        renderer,
                        palette,
                        this.listX + this.ui(4.0),
                        y + this.ui(2.0),
                        this.listW - this.ui(8.0),
                        rowH - this.ui(4.0),
                        this.ui(8.0),
                        this.withAlpha(palette.accent(), active * 0.1)
                     );
                     this.roundedQuad(
                        renderer,
                        this.listX + this.ui(4.0),
                        y + this.ui(8.0),
                        this.ui(3.0 + 3.0 * active),
                        rowH - this.ui(20.0),
                        this.ui(2.0),
                        this.withAlpha(palette.accent(), active)
                     );
                  }

                  renderer.text(result.type().title, this.listX + this.ui(18.0), y + this.rowTextY(rowH), palette.accent(), false);
                  renderer.text(
                     this.fitText(result.module().title, this.listW - this.ui(200.0)),
                     this.listX + this.ui(104.0),
                     y + this.rowTextY(rowH),
                     palette.text(),
                     false
                  );
                  if (result.module().favorite) {
                     renderer.text("*", this.listX + this.listW - this.ui(126.0), y + this.rowTextY(rowH), palette.accent(), true);
                  }

                  this.drawToggle(renderer, palette, this.listX + this.listW - this.ui(84.0), y + rowH / 2.0 - this.ui(9.0), active);
                  this.drawMenuDots(renderer, palette, this.listX + this.listW - this.ui(26.0), y + rowH / 2.0 - this.ui(7.0));
               } else {
                  renderer.text(result.type().title, this.listX + this.ui(18.0), y + this.rowTextY(rowH), palette.accent(), false);
                  renderer.text(
                     this.fitText(result.name(), this.listW - this.ui(270.0)), this.listX + this.ui(104.0), y + this.rowTextY(rowH), palette.text(), false
                  );
                  renderer.text(result.actionHint(), this.listX + this.listW - this.ui(138.0), y + this.rowTextY(rowH), palette.muted(), false);
               }
            }

            y += rowH + gap;
         }

         renderer.scissorEnd();
         this.drawScrollBar(
            renderer, palette, this.listX + this.listW - this.ui(7.0), this.listY, this.listH, this.searchResults.size() * (rowH + gap), this.searchScroll
         );
      }

      private void drawOnlineStatus(GuiRenderer renderer, EclipsePalette palette, double x, double y, boolean online) {
         Color status = online ? new Color(58, 207, 128) : new Color(92, 94, 98);
         this.roundedQuad(renderer, x, y, this.ui(10.0), this.ui(10.0), this.ui(5.0), status);
         renderer.text(online ? "Online" : "Offline", x + this.ui(18.0), y - this.ui(2.0), online ? palette.text() : palette.muted(), false);
      }

      private void drawModuleRow(
         GuiRenderer renderer, EclipsePalette palette, Module module, double rowX, double rowY, double rowW, double rowH, double mouseX, double mouseY
      ) {
         boolean hovered = this.contains(mouseX, mouseY, rowX, rowY, rowW, rowH);
         double hover = this.animationValue(this.hoverAnimations, "module:" + module.name, hovered ? 1.0 : 0.0, 18.0);
         double active = this.animationValue(this.toggleAnimations, "module:" + module.name, module.isActive() ? 1.0 : 0.0, 16.0);
         double rx = rowX + this.ui(4.0);
         double ry = rowY + this.ui(2.0);
         double rw = rowW - this.ui(8.0);
         double rh = rowH - this.ui(4.0);
         this.drawSurface(renderer, palette, rx, ry, rw, rh, this.ui(8.0), this.blend(palette.row(), palette.rowHover(), hover));
         if (active > 0.01) {
            this.drawSurface(renderer, palette, rx, ry, rw, rh, this.ui(8.0), this.withAlpha(palette.accent(), active * 0.1));
            this.roundedQuad(
               renderer, rx, ry + this.ui(6.0), this.ui(3.0 + 3.0 * active), rh - this.ui(12.0), this.ui(2.0), this.withAlpha(palette.accent(), active)
            );
         }

         double titleX = rowX + this.ui(22.0);
         double toggleX = rowX + rowW - this.ui(84.0);
         double dotsX = rowX + rowW - this.ui(26.0);
         double descriptionX = rowX + Math.max(this.ui(190.0), Math.min(this.ui(240.0), rowW * 0.34));
         double descriptionW = Math.max(0.0, toggleX - descriptionX - this.ui(22.0));
         renderer.text(this.fitText(module.title, descriptionX - titleX - this.ui(12.0)), titleX, rowY + this.rowTextY(rowH), palette.text(), false);
         if (EclipseManager.showDescriptions() && !EclipseManager.compactRows() && descriptionW > this.ui(28.0)) {
            String summary = module.getInfoString();
            if (summary == null || summary.isBlank()) {
               summary = module.description;
            }

            renderer.text(this.fitText(summary, descriptionW), descriptionX, rowY + this.rowTextY(rowH), palette.muted(), false);
         }

         if (module.favorite) {
            renderer.text("*", dotsX - this.ui(28.0), rowY + this.rowTextY(rowH), palette.accent(), true);
         }

         this.drawToggle(renderer, palette, toggleX, rowY + rowH / 2.0 - this.ui(9.0), active);
         this.drawMenuDots(renderer, palette, dotsX, rowY + rowH / 2.0 - this.ui(7.0));
      }

      private void drawToggle(GuiRenderer renderer, EclipsePalette palette, double x, double y, double active) {
         double w = this.ui(34.0);
         double h = this.ui(18.0);
         this.drawSurface(renderer, palette, x, y, w, h, h / 2.0, this.blend(palette.toggleOff(), palette.accent(), active));
         double knobSize = this.ui(10.0);
         this.drawSurface(
            renderer,
            palette,
            x + this.ui(4.0) + (w - this.ui(18.0)) * active,
            y + this.ui(4.0),
            knobSize,
            knobSize,
            knobSize / 2.0,
            this.blend(palette.toggleKnob(), palette.text(), active)
         );
      }

      private void drawMenuDots(GuiRenderer renderer, EclipsePalette palette, double x, double y) {
         double dotSize = this.ui(3.0);
         double r = dotSize / 2.0;
         this.roundedQuad(renderer, x, y, dotSize, dotSize, r, palette.muted());
         this.roundedQuad(renderer, x, y + this.ui(6.0), dotSize, dotSize, r, palette.muted());
         this.roundedQuad(renderer, x, y + this.ui(12.0), dotSize, dotSize, r, palette.muted());
      }

      private void drawSurface(GuiRenderer renderer, EclipsePalette palette, double x, double y, double w, double h, double r, Color color) {
         if (r > 0.5) {
            this.roundedQuad(renderer, x, y, w, h, r, color);
         } else {
            renderer.quad(x, y, w, h, color);
         }
      }

      private void drawTextSurface(GuiRenderer renderer, EclipsePalette palette, double x, double y, double w, double h, double r, Color color) {
         if (r > 0.5) {
            this.roundedQuad(renderer, x, y, w, h, r, color);
         } else {
            renderer.quad(x, y, w, h, color);
         }
      }

      private void roundedQuad(GuiRenderer renderer, double x, double y, double w, double h, double r, Color color) {
         r = Math.min(r, Math.min(w, h) * 0.5);
         if (r < 0.5) {
            renderer.quad(x, y, w, h, color);
         } else {
            renderer.quad(x + r, y, w - 2.0 * r, h, color);
            renderer.quad(x, y + r, r, h - 2.0 * r, color);
            renderer.quad(x + w - r, y + r, r, h - 2.0 * r, color);
            int steps = 6;
            double[][] centers = new double[][]{{x + r, y + r}, {x + w - r, y + r}, {x + w - r, y + h - r}, {x + r, y + h - r}};
            double[] starts = new double[]{Math.PI, Math.PI * 3.0 / 2.0, 0.0, Math.PI / 2};

            for (int corner = 0; corner < 4; corner++) {
               double cx = centers[corner][0];
               double cy = centers[corner][1];

               for (int i = 0; i < steps; i++) {
                  double a0 = starts[corner] + (Math.PI / 2) * i / steps;
                  double a1 = starts[corner] + (Math.PI / 2) * (i + 1) / steps;
                  renderer.triangle(cx, cy, cx + Math.cos(a0) * r, cy + Math.sin(a0) * r, cx + Math.cos(a1) * r, cy + Math.sin(a1) * r, color);
               }
            }
         }
      }

      private void drawSettings(GuiRenderer renderer, EclipsePalette palette, double mouseX, double mouseY) {
         double visibleW = this.contentW * this.settingsProgress;
         this.settingsX = this.contentX + this.contentW - visibleW;
         this.settingsY = this.contentY;
         this.settingsW = visibleW;
         this.settingsH = this.contentH;
         if (!(this.settingsW < this.ui(160.0))) {
            this.settingsCloseSize = this.ui(16.0);
            this.settingsCloseX = this.settingsX + this.settingsW - this.ui(32.0);
            this.settingsCloseY = this.settingsY + this.ui(19.0);
            this.drawSurface(renderer, palette, this.settingsX, this.settingsY, this.settingsW, this.settingsH, 0.0, palette.content());
            this.drawSurface(renderer, palette, this.settingsX, this.settingsY, this.settingsW, this.ui(54.0), 0.0, palette.header());
            renderer.quad(this.settingsX, this.settingsY + this.ui(54.0), this.settingsW, this.ui(2.0), palette.accent());
            String settingsTitle = this.settingsSection == null ? "Settings" : (this.settingsGridOpen ? "GUI  /  Grid" : this.settingsSection.title);
            renderer.text(settingsTitle, this.settingsX + this.ui(24.0), this.settingsY + this.ui(19.0), palette.text(), false);
            this.drawClose(renderer, palette, this.settingsCloseX, this.settingsCloseY, this.settingsCloseSize);
            if (this.settingsSection == null) {
               this.drawSettingsRoot(renderer, palette, mouseX, mouseY);
            } else {
               this.drawSettingsControls(renderer, palette, mouseX, mouseY);
            }
         }
      }

      private void drawClose(GuiRenderer renderer, EclipsePalette palette, double x, double y, double size) {
         Color color = this.contains(this.lastMouseX, this.lastMouseY, x - this.ui(8.0), y - this.ui(8.0), size + this.ui(16.0), size + this.ui(16.0))
            ? palette.text()
            : palette.muted();
         double inset = this.ui(2.0);
         this.drawThickLine(renderer, x + inset, y + inset, x + size - inset, y + size - inset, this.ui(2.0), color);
         this.drawThickLine(renderer, x + size - inset, y + inset, x + inset, y + size - inset, this.ui(2.0), color);
      }

      private void drawSettingsRoot(GuiRenderer renderer, EclipsePalette palette, double mouseX, double mouseY) {
         double rowH = this.settingsRowHeight();
         double y = this.settingsY + this.ui(76.0) - this.settingsScroll;
         double contentBottom = this.settingsY + this.settingsH - this.ui(22.0);
         renderer.scissorStart(this.settingsX, this.settingsY + this.ui(54.0), this.settingsW, this.settingsH - this.ui(54.0));

         for (EclipseScreen.SettingsSection section : EclipseScreen.SettingsSection.values()) {
            this.drawSettingsNavRow(
               renderer,
               palette,
               section.title,
               y,
               rowH,
               this.contains(mouseX, mouseY, this.settingsX + this.ui(18.0), y, this.settingsW - this.ui(36.0), rowH)
            );
            y += rowH + this.ui(6.0);
         }

         y += this.ui(8.0);
         this.drawThemeStrip(renderer, palette, y);
         y += this.ui(54.0);
         this.drawDirectRow(renderer, palette, "Rebind GUI", EclipseManager.guiKeybind().toString(), y, rowH, this.bindingGuiKey, mouseX, mouseY);
         y += rowH + this.ui(6.0);
         if (y < contentBottom) {
            renderer.quad(this.settingsX + this.ui(18.0), y, this.settingsW - this.ui(36.0), this.ui(1.0), palette.border());
         }

         renderer.scissorEnd();
         this.drawScrollBar(
            renderer,
            palette,
            this.settingsX + this.settingsW - this.ui(7.0),
            this.settingsY + this.ui(54.0),
            this.settingsH - this.ui(54.0),
            EclipseScreen.SettingsSection.values().length * (rowH + this.ui(6.0)) + this.ui(112.0),
            this.settingsScroll
         );
      }

      private void drawSettingsNavRow(GuiRenderer renderer, EclipsePalette palette, String title, double y, double rowH, boolean hovered) {
         if (hovered) {
            this.drawSurface(renderer, palette, this.settingsX + this.ui(18.0), y, this.settingsW - this.ui(36.0), rowH, this.ui(7.0), palette.rowHover());
         }

         renderer.text(title, this.settingsX + this.ui(24.0), y + this.rowTextY(rowH), hovered ? palette.text() : palette.muted(), false);
         this.drawRightTriangle(
            renderer,
            this.settingsX + this.settingsW - this.ui(42.0),
            y + rowH / 2.0,
            this.ui(7.0),
            this.ui(10.0),
            hovered ? palette.accent() : palette.muted()
         );
      }

      private void drawDirectRow(
         GuiRenderer renderer, EclipsePalette palette, String title, String value, double y, double rowH, boolean active, double mouseX, double mouseY
      ) {
         boolean hovered = this.contains(mouseX, mouseY, this.settingsX + this.ui(18.0), y, this.settingsW - this.ui(36.0), rowH);
         if (hovered || active) {
            this.drawSurface(
               renderer,
               palette,
               this.settingsX + this.ui(18.0),
               y,
               this.settingsW - this.ui(36.0),
               rowH,
               this.ui(7.0),
               active ? palette.selected() : palette.rowHover()
            );
         }

         renderer.text(title, this.settingsX + this.ui(24.0), y + this.rowTextY(rowH), active ? palette.accent() : palette.text(), false);
         renderer.text(
            this.fitText(active ? "Press a key..." : value, this.ui(115.0)),
            this.settingsX + this.settingsW - this.ui(150.0),
            y + this.rowTextY(rowH),
            palette.muted(),
            false
         );
      }

      private void drawThemeStrip(GuiRenderer renderer, EclipsePalette palette, double y) {
         boolean isRainbow = EclipseManager.themeMode() == EclipseThemeMode.Rainbow;
         renderer.text("GUI Theme", this.settingsX + this.ui(24.0), y, palette.text(), false);
         double pillPadX = this.ui(10.0);
         double pillH = this.ui(20.0);
         double pillW = this.theme.textWidth("Rainbow") + pillPadX * 2.0;
         double pillX = this.settingsX + this.settingsW - this.ui(24.0) - pillW;
         double pillY = y - (pillH - this.theme.textHeight()) / 2.0;
         Color rbColor = Color.fromHsv(System.currentTimeMillis() * 0.05 % 360.0, 0.78, 0.95);
         if (isRainbow) {
            this.roundedQuad(renderer, pillX, pillY, pillW, pillH, this.ui(10.0), this.withAlpha(rbColor, 0.22));
            renderer.text("Rainbow", pillX + pillPadX, pillY + this.rowTextY(pillH), rbColor, false);
         } else {
            this.roundedQuad(renderer, pillX, pillY, pillW, pillH, this.ui(10.0), palette.rowHover());
            renderer.text("Rainbow", pillX + pillPadX, pillY + this.rowTextY(pillH), palette.muted(), false);
         }

         List<EclipseThemeMode> stripModes = new ArrayList<>();

         for (EclipseThemeMode m : EclipseThemeMode.values()) {
            if (m != EclipseThemeMode.Rainbow && m != EclipseThemeMode.Custom) {
               stripModes.add(m);
            }
         }

         double stripX = this.settingsX + this.ui(24.0);
         double stripY = y + this.ui(30.0);
         double stripW = this.settingsW - this.ui(72.0);
         double segmentW = stripW / stripModes.size();
         double stripOpacity = isRainbow ? 0.45 : 1.0;
         EclipseThemeMode current = EclipseManager.themeMode();
         int targetIndex = 0;

         for (int j = 0; j < stripModes.size(); j++) {
            if (stripModes.get(j) == current) {
               targetIndex = j;
               break;
            }
         }

         double animatedIndex = this.animationValue(this.hoverAnimations, "themeIndicator", targetIndex, 14.0);

         for (int i = 0; i < stripModes.size(); i++) {
            Color color = this.withAlpha(stripModes.get(i).accent(), stripOpacity);
            renderer.quad(stripX + segmentW * i, stripY, segmentW - this.ui(2.0), this.ui(4.0), color);
         }

         if (!isRainbow) {
            Color thumbColor = current.accent();
            double cx = stripX + segmentW * animatedIndex + segmentW / 2.0;
            double cy = stripY + this.ui(2.0);
            this.roundedQuad(renderer, cx - this.ui(9.0), cy - this.ui(9.0), this.ui(18.0), this.ui(18.0), this.ui(9.0), palette.content());
            this.roundedQuad(renderer, cx - this.ui(7.0), cy - this.ui(7.0), this.ui(14.0), this.ui(14.0), this.ui(7.0), thumbColor);
         }
      }

      private void drawInlineSlider(GuiRenderer renderer, EclipsePalette palette, String label, EclipseScreen.SliderConfig sc, double rowY, double rowH) {
         double trackW = this.ui(82.0);
         double trackX = this.settingsX + this.settingsW - this.ui(18.0) - trackW;
         double trackH = this.ui(4.0);
         double trackY = rowY + rowH / 2.0 - trackH / 2.0;
         double thumbW = this.ui(3.0);
         double thumbH = this.ui(12.0);
         double t = this.clamp((sc.getter().getAsDouble() - sc.min()) / (sc.max() - sc.min()), 0.0, 1.0);
         renderer.quad(trackX, trackY, trackW, trackH, palette.border());
         if (t > 0.001) {
            renderer.quad(trackX, trackY, Math.max(thumbW / 2.0, trackW * t), trackH, this.withAlpha(palette.accent(), 0.9));
         }

         renderer.quad(trackX + trackW * t - thumbW / 2.0, trackY - (thumbH - trackH) / 2.0, thumbW, thumbH, palette.text());
         if (label.equals(this.editingSliderLabel)) {
            String display = this.sliderInput + (System.currentTimeMillis() % 700L < 350L ? "|" : "");
            double boxW = this.ui(44.0);
            double boxH = this.ui(15.0);
            double boxX = trackX - this.ui(8.0) - boxW;
            double boxY = rowY + rowH / 2.0 - boxH / 2.0;
            renderer.quad(boxX, boxY, boxW, boxH, palette.selected());
            this.drawOutline(renderer, boxX, boxY, boxW, boxH, palette.accent());
            renderer.text(display, boxX + this.ui(4.0), rowY + this.rowTextY(rowH), palette.text(), false);
         } else {
            String val = sc.formatted();
            renderer.text(val, trackX - this.ui(8.0) - this.theme.textWidth(val), rowY + this.rowTextY(rowH), palette.muted(), false);
         }
      }

      private void applySliderDrag(double mouseX) {
         if (this.draggedSlider != null) {
            double trackW = this.ui(82.0);
            double trackX = this.settingsX + this.settingsW - this.ui(18.0) - trackW;
            double t = this.clamp((mouseX - trackX) / trackW, 0.0, 1.0);
            this.draggedSlider.setter().accept(this.draggedSlider.min() + t * (this.draggedSlider.max() - this.draggedSlider.min()));
         }
      }

      private void applyThemeStripDrag(double mouseX) {
         List<EclipseThemeMode> stripModes = new ArrayList<>();

         for (EclipseThemeMode m : EclipseThemeMode.values()) {
            if (m != EclipseThemeMode.Rainbow && m != EclipseThemeMode.Custom) {
               stripModes.add(m);
            }
         }

         double stripX = this.settingsX + this.ui(24.0);
         double stripW = this.settingsW - this.ui(72.0);
         int index = (int)Math.floor((mouseX - stripX) / (stripW / stripModes.size()));
         index = (int)this.clamp(index, 0.0, stripModes.size() - 1);
         EclipseThemeMode mode = stripModes.get(index);
         if (mode != EclipseManager.themeMode()) {
            EclipseManager.setThemeMode(mode);
            this.notifySetting("Theme set to " + mode.title);
         }
      }

      private void drawScrollBar(GuiRenderer renderer, EclipsePalette palette, double x, double y, double h, double contentH, double scroll) {
         if (!(contentH <= h) && !(h <= this.ui(24.0))) {
            double trackW = this.ui(3.0);
            double thumbH = Math.max(this.ui(28.0), h * (h / contentH));
            double maxScroll = Math.max(1.0, contentH - h);
            double thumbY = y + (h - thumbH) * this.clamp(scroll / maxScroll, 0.0, 1.0);
            renderer.quad(x, y, trackW, h, new Color(255, 255, 255, 32));
            renderer.quad(x - this.ui(1.0), thumbY, trackW + this.ui(2.0), thumbH, palette.accent());
         }
      }

      private void drawSettingsControls(GuiRenderer renderer, EclipsePalette palette, double mouseX, double mouseY) {
         double rowH = this.settingsRowHeight();
         double y = this.settingsY + this.ui(70.0) - this.settingsScroll;
         renderer.scissorStart(this.settingsX, this.settingsY + this.ui(54.0), this.settingsW, this.settingsH - this.ui(54.0));

         for (EclipseScreen.ControlRow control : this.controls) {
            boolean hovered = this.contains(mouseX, mouseY, this.settingsX + this.ui(18.0), y, this.settingsW - this.ui(36.0), rowH);
            double hover = this.animationValue(this.hoverAnimations, "control:" + this.settingsSection + ":" + control.label(), hovered ? 1.0 : 0.0, 18.0);
            if (hover > 0.01) {
               this.drawSurface(
                  renderer,
                  palette,
                  this.settingsX + this.ui(18.0),
                  y,
                  this.settingsW - this.ui(36.0),
                  rowH,
                  this.ui(7.0),
                  this.withAlpha(palette.rowHover(), hover)
               );
            }

            renderer.text(this.fitText(control.label(), this.settingsW * 0.47), this.settingsX + this.ui(24.0), y + this.rowTextY(rowH), palette.text(), false);
            if (control.isBool()) {
               double active = this.animationValue(
                  this.toggleAnimations, "stoggle:" + this.settingsSection + ":" + control.label(), control.highlight() ? 1.0 : 0.0, 16.0
               );
               this.drawToggle(renderer, palette, this.settingsX + this.settingsW - this.ui(68.0), y + rowH / 2.0 - this.ui(9.0), active);
            } else if (control.isSlider()) {
               this.drawInlineSlider(renderer, palette, control.label(), control.slider(), y, rowH);
            } else {
               renderer.text(
                  this.fitText(control.value(), this.settingsW * 0.34),
                  this.settingsX + this.settingsW - this.ui(180.0),
                  y + this.rowTextY(rowH),
                  control.highlight() ? palette.accent() : palette.muted(),
                  false
               );
            }

            y += rowH + this.ui(6.0);
         }

         renderer.scissorEnd();
         this.drawScrollBar(
            renderer,
            palette,
            this.settingsX + this.settingsW - this.ui(7.0),
            this.settingsY + this.ui(54.0),
            this.settingsH - this.ui(54.0),
            this.controls.size() * (rowH + this.ui(6.0)),
            this.settingsScroll
         );
      }

      private void drawNotification(GuiRenderer renderer, EclipsePalette palette) {
         if (this.notification != null && System.currentTimeMillis() <= this.notificationUntil) {
            long remaining = this.notificationUntil - System.currentTimeMillis();
            double fade = EclipseManager.guiAnimations() ? this.clamp(Math.min(remaining / 220.0, 1.0), 0.0, 1.0) : 1.0;
            double w = Math.min(this.panelW - this.ui(48.0), this.theme.textWidth(this.notification) + this.ui(28.0));
            double h = this.ui(30.0);
            double x = this.panelX + this.panelW / 2.0 - w / 2.0;
            double y = this.panelY + this.panelH - h - this.ui(18.0) + this.ui(8.0) * (1.0 - fade);
            renderer.quad(x, y, w, h, this.withAlpha(palette.header(), fade));
            this.drawOutline(renderer, x, y, w, h, this.withAlpha(palette.accent(), fade));
            renderer.text(this.fitText(this.notification, w - this.ui(20.0)), x + this.ui(14.0), y + this.ui(9.0), this.withAlpha(palette.text(), fade), false);
         }
      }

      @Override
      public boolean onMouseClicked(Click click, boolean doubled) {
         return this.clicked(click.x(), click.y(), click.button(), doubled);
      }

      @Override
      public boolean onMouseReleased(Click click) {
         return this.released(click.x(), click.y(), click.button());
      }

      @Override
      public boolean onKeyPressed(KeyInput input) {
         return this.pressed(input.key(), input.modifiers());
      }

      @Override
      public boolean onKeyRepeated(KeyInput input) {
         return this.repeated(input.key(), input.modifiers());
      }

      @Override
      public boolean onCharTyped(CharInput input) {
         return this.typed((char)input.codepoint());
      }

      private boolean clicked(double mouseX, double mouseY, int button, boolean used) {
         this.lastMouseX = mouseX;
         this.lastMouseY = mouseY;
         this.layout();
         this.refreshCategories();
         this.refreshModules();
         this.refreshControls();
         if (this.bindingGuiKey) {
            if (EclipseManager.guiKeybind().canBindTo(false, button, 0)) {
               EclipseManager.setGuiKeybind(Keybind.fromButton(button));
               this.bindingGuiKey = false;
               this.notifySetting("GUI bind set to " + EclipseManager.guiKeybind());
            }

            return true;
         } else if (this.contains(
               mouseX, mouseY, this.gearX - this.ui(8.0), this.gearY - this.ui(8.0), this.gearSize + this.ui(16.0), this.gearSize + this.ui(16.0)
            )
            && button == 0) {
            this.settingsOpen = !this.settingsOpen;
            this.settingsSection = null;
            this.settingsGridOpen = false;
            this.setSettingsScroll(0.0);
            this.searchFocused = false;
            this.friendInputFocused = false;
            this.profileInputFocused = false;
            this.playClick(false);
            return true;
         } else {
            EclipseScreen.MainTab clickedTab = this.topTabAt(mouseX, mouseY);
            if (clickedTab != null && button == 0) {
               if (clickedTab == EclipseScreen.MainTab.Hud) {
                  this.searchFocused = false;
                  this.friendInputFocused = false;
                  this.profileInputFocused = false;
                  this.playClick(false);
                  EclipseManager.openHudEditor(this.theme);
                  return true;
               } else {
                  this.activeTab = clickedTab;
                  this.settingsOpen = false;
                  this.settingsSection = null;
                  this.searchFocused = false;
                  this.friendInputFocused = false;
                  this.profileInputFocused = false;
                  this.setModuleScroll(0.0);
                  this.setFriendsScroll(0.0);
                  this.setProfilesScroll(0.0);
                  this.playClick(false);
                  return true;
               }
            } else if (this.settingsOpen) {
               return this.clickSettings(mouseX, mouseY, button);
            } else if (this.activeTab == EclipseScreen.MainTab.Friends) {
               return this.clickFriends(mouseX, mouseY, button);
            } else if (this.activeTab == EclipseScreen.MainTab.Profiles) {
               return this.clickProfiles(mouseX, mouseY, button);
            } else {
               this.searchFocused = this.contains(mouseX, mouseY, this.searchX, this.searchY, this.searchW, this.searchH);
               this.profileInputFocused = false;
               if (this.searchFocused) {
                  return true;
               } else if (this.hasGlobalSearch() && this.clickSearchResult(mouseY, button)) {
                  return true;
               } else {
                  EclipseScreen.CategoryEntry clickedCategory = this.categoryAt(mouseX, mouseY);
                  if (clickedCategory != null && button == 0) {
                     this.selectedFavorites = clickedCategory.favorites;
                     this.selectedRecent = clickedCategory.recent;
                     this.selectedCategory = clickedCategory.category;
                     this.setModuleScroll(0.0);
                     this.playClick(false);
                     return true;
                  } else {
                     Module clickedModule = this.moduleAt(mouseX, mouseY);
                     if (clickedModule != null) {
                        if (button == 0) {
                           clickedModule.toggle();
                           EclipseManager.recordModuleToggle(clickedModule.name);
                           this.playClick(true);
                           this.notifyModule(clickedModule.title + (clickedModule.isActive() ? " enabled" : " disabled"));
                        } else if (button == 1) {
                           MeteorClient.mc.setScreen(this.theme.moduleScreen(clickedModule));
                        }

                        return true;
                     } else {
                        return this.contains(mouseX, mouseY, this.panelX, this.panelY, this.panelW, this.panelH);
                     }
                  }
               }
            }
         }
      }

      private boolean clickFriends(double mouseX, double mouseY, int button) {
         this.searchFocused = false;
         this.friendInputFocused = this.contains(mouseX, mouseY, this.friendInputX, this.friendInputY, this.friendInputW, this.friendInputH);
         this.profileInputFocused = false;
         if (this.friendInputFocused) {
            return true;
         } else {
            this.searchFocused = this.contains(mouseX, mouseY, this.searchX, this.searchY, this.searchW, this.searchH);
            if (this.searchFocused) {
               return true;
            } else if (this.contains(mouseX, mouseY, this.friendAddX, this.friendAddY, this.friendAddW, this.friendAddH) && button == 0) {
               this.addFriend();
               return true;
            } else if (!this.contains(mouseX, mouseY, this.listX, this.listY, this.listW, this.listH)) {
               return this.contains(mouseX, mouseY, this.panelX, this.panelY, this.panelW, this.panelH);
            } else if (this.hasGlobalSearch() && this.clickSearchResult(mouseY, button)) {
               return true;
            } else if (button != 1) {
               return true;
            } else {
               Friend friend = this.friendAt(mouseY);
               if (friend != null) {
                  Friends.get().remove(friend);
                  this.notifySetting("Removed friend " + friend.getName());
                  this.playClick(false);
               }

               return true;
            }
         }
      }

      private void addFriend() {
         String name = this.friendInput.trim();
         if (!name.isEmpty() && !name.contains(" ")) {
            Friend friend = new Friend(name);
            if (!Friends.get().add(friend)) {
               this.notifySetting("Friend already exists or name is invalid");
            } else {
               this.friendInput = "";
               this.friendInputFocused = false;
               this.notifySetting("Added friend " + name);
               this.playClick(false);
               MeteorExecutor.execute(friend::updateInfo);
            }
         } else {
            this.notifySetting("Enter a valid Minecraft name");
         }
      }

      private boolean clickProfiles(double mouseX, double mouseY, int button) {
         this.friendInputFocused = false;
         this.searchFocused = false;
         this.profileInputFocused = this.contains(mouseX, mouseY, this.profileInputX, this.profileInputY, this.profileInputW, this.profileInputH);
         if (this.profileInputFocused) {
            return true;
         } else {
            this.searchFocused = this.contains(mouseX, mouseY, this.searchX, this.searchY, this.searchW, this.searchH);
            if (this.searchFocused) {
               return true;
            } else if (this.contains(mouseX, mouseY, this.profileNewX, this.profileNewY, this.profileNewW, this.profileNewH) && button == 0) {
               this.createProfile();
               return true;
            } else if (!this.contains(mouseX, mouseY, this.listX, this.listY, this.listW, this.listH)) {
               return this.contains(mouseX, mouseY, this.panelX, this.panelY, this.panelW, this.panelH);
            } else if (this.hasGlobalSearch() && this.clickSearchResult(mouseY, button)) {
               return true;
            } else {
               Profile profile = this.profileAt(mouseY);
               if (profile != null) {
                  EclipseScreen.ProfileAction action = this.profileActionAt(mouseX, mouseY);
                  if (button == 0 && action == EclipseScreen.ProfileAction.Save) {
                     profile.save();
                     this.notifySetting("Saved profile " + (String)profile.name.get());
                  } else if (button == 0 && action == EclipseScreen.ProfileAction.Config) {
                     Tabs.get().stream().filter(t -> t.name.equals("Profiles")).findFirst().ifPresent(t -> t.openScreen(this.theme));
                  } else if (button == 0) {
                     profile.load();
                     this.notifySetting("Loaded profile " + (String)profile.name.get());
                  } else if (button == 1) {
                     profile.save();
                     this.notifySetting("Saved profile " + (String)profile.name.get());
                  }

                  this.playClick(false);
               }

               return true;
            }
         }
      }

      private void createProfile() {
         String name = this.profileInput.trim();
         if (!this.isValidProfileName(name)) {
            this.notifySetting("Enter a valid profile name");
         } else if (Profiles.get().get(name) != null) {
            this.notifySetting("Profile already exists");
         } else {
            Profile profile = new Profile();
            profile.name.set(name);
            profile.modules.set(true);
            profile.hud.set(true);
            profile.macros.set(true);
            profile.waypoints.set(true);
            Profiles.get().add(profile);
            this.profileInput = "";
            this.profileInputFocused = false;
            this.notifySetting("Created profile " + name);
            this.playClick(false);
         }
      }

      private boolean isValidProfileName(String name) {
         if (!name.isBlank() && name.length() <= 64) {
            for (int i = 0; i < name.length(); i++) {
               if (!Utils.nameFilter(name, name.charAt(i))) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      }

      private boolean clickSearchResult(double mouseY, int button) {
         EclipseScreen.SearchResult result = this.searchResultAt(mouseY);
         if (result == null) {
            return false;
         } else if (result.type() == EclipseScreen.SearchType.Module && result.module() != null) {
            if (button == 0) {
               result.module().toggle();
               EclipseManager.recordModuleToggle(result.module().name);
               this.notifyModule(result.module().title + (result.module().isActive() ? " enabled" : " disabled"));
               this.playClick(true);
            } else if (button == 1) {
               MeteorClient.mc.setScreen(this.theme.moduleScreen(result.module()));
            }

            return true;
         } else if (result.type() == EclipseScreen.SearchType.Friend && result.friend() != null) {
            if (button == 1) {
               Friends.get().remove(result.friend());
               this.notifySetting("Removed friend " + result.friend().getName());
               this.playClick(false);
            }

            return true;
         } else if (result.type() == EclipseScreen.SearchType.Profile && result.profile() != null) {
            if (button == 0) {
               result.profile().load();
               this.notifySetting("Loaded profile " + (String)result.profile().name.get());
            } else if (button == 1) {
               result.profile().save();
               this.notifySetting("Saved profile " + (String)result.profile().name.get());
            }

            this.playClick(false);
            return true;
         } else {
            return false;
         }
      }

      private boolean clickSettings(double mouseX, double mouseY, int button) {
         this.searchFocused = false;
         this.friendInputFocused = false;
         this.profileInputFocused = false;
         if (this.settingsSection != null) {
            this.commitSliderInput();
         }

         if (this.contains(
               mouseX,
               mouseY,
               this.settingsCloseX - this.ui(8.0),
               this.settingsCloseY - this.ui(8.0),
               this.settingsCloseSize + this.ui(16.0),
               this.settingsCloseSize + this.ui(16.0)
            )
            && button == 0) {
            if (this.settingsGridOpen) {
               this.settingsGridOpen = false;
            } else if (this.settingsSection != null) {
               this.settingsSection = null;
            } else {
               this.settingsOpen = false;
            }

            this.setSettingsScroll(0.0);
            this.playClick(false);
            return true;
         } else {
            return this.settingsSection == null ? this.clickSettingsRoot(mouseX, mouseY, button) : this.clickSettingsControls(mouseX, mouseY, button);
         }
      }

      private boolean clickSettingsRoot(double mouseX, double mouseY, int button) {
         double rowH = this.settingsRowHeight();
         double y = this.settingsY + this.ui(76.0) - this.settingsScroll;

         for (EclipseScreen.SettingsSection section : EclipseScreen.SettingsSection.values()) {
            if (this.contains(mouseX, mouseY, this.settingsX + this.ui(18.0), y, this.settingsW - this.ui(36.0), rowH) && button == 0) {
               this.settingsSection = section;
               this.setSettingsScroll(0.0);
               this.playClick(false);
               return true;
            }

            y += rowH + this.ui(6.0);
         }

         y += this.ui(8.0);
         if (this.clickThemeStrip(mouseX, mouseY, y, button)) {
            return true;
         } else {
            y += this.ui(54.0);
            if (this.contains(mouseX, mouseY, this.settingsX + this.ui(18.0), y, this.settingsW - this.ui(36.0), rowH) && button == 0) {
               this.bindingGuiKey = true;
               this.notifySetting("Press a key or mouse button for Eclipse");
               this.playClick(false);
               return true;
            } else {
               return this.contains(mouseX, mouseY, this.settingsX, this.settingsY, this.settingsW, this.settingsH);
            }
         }
      }

      private boolean clickThemeStrip(double mouseX, double mouseY, double y, int button) {
         if (button != 0) {
            return false;
         } else {
            double pillPadX = this.ui(10.0);
            double pillH = this.ui(20.0);
            double pillW = this.theme.textWidth("Rainbow") + pillPadX * 2.0;
            double pillX = this.settingsX + this.settingsW - this.ui(24.0) - pillW;
            double pillY = y - this.theme.textHeight() / 2.0 - this.ui(4.0);
            if (this.contains(mouseX, mouseY, pillX, pillY, pillW, pillH + this.ui(8.0))) {
               boolean nowRainbow = EclipseManager.themeMode() != EclipseThemeMode.Rainbow;
               if (nowRainbow) {
                  EclipseManager.setThemeMode(EclipseThemeMode.Rainbow);
                  this.notifySetting("Rainbow mode on");
               } else {
                  EclipseManager.setThemeMode(EclipseThemeMode.DarkYellow);
                  this.notifySetting("Rainbow mode off");
               }

               this.playClick(false);
               return true;
            } else {
               double stripX = this.settingsX + this.ui(24.0);
               double stripY = y + this.ui(30.0);
               double stripW = this.settingsW - this.ui(72.0);
               if (!this.contains(mouseX, mouseY, stripX, stripY - this.ui(10.0), stripW, this.ui(24.0))) {
                  return false;
               } else {
                  this.draggingThemeStrip = true;
                  this.applyThemeStripDrag(mouseX);
                  return true;
               }
            }
         }
      }

      private boolean clickSettingsControls(double mouseX, double mouseY, int button) {
         this.commitSliderInput();
         double rowH = this.settingsRowHeight();
         double y = this.settingsY + this.ui(70.0) - this.settingsScroll;

         for (EclipseScreen.ControlRow control : this.controls) {
            if (this.contains(mouseX, mouseY, this.settingsX + this.ui(18.0), y, this.settingsW - this.ui(36.0), rowH)) {
               if (control.isSlider() && button == 0) {
                  double trackX = this.settingsX + this.settingsW - this.ui(18.0) - this.ui(82.0);
                  if (mouseX < trackX - this.ui(4.0)) {
                     this.editingSliderLabel = control.label();
                     this.sliderInput = control.slider().formatted().replaceAll("[^0-9,.-]", "");
                  } else {
                     this.draggedSlider = control.slider();
                     this.applySliderDrag(mouseX);
                  }
               } else {
                  control.action().click(button);
               }

               return true;
            }

            y += rowH + this.ui(6.0);
         }

         return this.contains(mouseX, mouseY, this.settingsX, this.settingsY, this.settingsW, this.settingsH);
      }

      private void commitSliderInput() {
         if (this.editingSliderLabel != null) {
            try {
               double val = Double.parseDouble(this.normalizeSliderInput(this.sliderInput));

               for (EclipseScreen.ControlRow c : this.controls) {
                  if (c.label().equals(this.editingSliderLabel) && c.isSlider()) {
                     EclipseScreen.SliderConfig sc = c.slider();
                     sc.setter().accept(this.clamp(val, sc.min(), sc.max()));
                     break;
                  }
               }
            } catch (NumberFormatException var6) {
            }

            this.editingSliderLabel = null;
            this.sliderInput = "";
         }
      }

      public boolean onMouseScrolled(double amount) {
         this.layout();
         this.refreshCategories();
         this.refreshModules();
         this.refreshSearchResults();
         this.refreshControls();
         if (this.settingsOpen
            && this.contains(this.lastMouseX, this.lastMouseY, this.settingsX, this.settingsY + this.ui(54.0), this.settingsW, this.settingsH - this.ui(54.0))) {
            this.setSettingsScroll(this.settingsScrollTarget - amount * this.ui(34.0) * EclipseManager.scrollSpeed());
            this.clampScroll();
            return true;
         } else if (!this.settingsOpen
            && this.hasGlobalSearch()
            && this.contains(this.lastMouseX, this.lastMouseY, this.listX, this.listY, this.listW, this.listH)) {
            this.setSearchScroll(this.searchScrollTarget - amount * this.ui(34.0) * EclipseManager.scrollSpeed());
            this.clampScroll();
            return true;
         } else if (!this.settingsOpen
            && this.activeTab == EclipseScreen.MainTab.Friends
            && this.contains(this.lastMouseX, this.lastMouseY, this.listX, this.listY, this.listW, this.listH)) {
            this.setFriendsScroll(this.friendsScrollTarget - amount * this.ui(34.0) * EclipseManager.scrollSpeed());
            this.clampScroll();
            return true;
         } else if (!this.settingsOpen
            && this.activeTab == EclipseScreen.MainTab.Profiles
            && this.contains(this.lastMouseX, this.lastMouseY, this.listX, this.listY, this.listW, this.listH)) {
            this.setProfilesScroll(this.profilesScrollTarget - amount * this.ui(34.0) * EclipseManager.scrollSpeed());
            this.clampScroll();
            return true;
         } else if (!this.settingsOpen && this.contains(this.lastMouseX, this.lastMouseY, this.listX, this.listY, this.listW, this.listH)) {
            this.setModuleScroll(this.moduleScrollTarget - amount * this.ui(34.0) * EclipseManager.scrollSpeed());
            this.clampScroll();
            return true;
         } else if (this.contains(this.lastMouseX, this.lastMouseY, this.sidebarX, this.sidebarY, this.sidebarW, this.sidebarH)) {
            this.setCategoryScroll(this.categoryScrollTarget - amount * this.ui(30.0) * EclipseManager.scrollSpeed());
            this.clampScroll();
            return true;
         } else {
            return false;
         }
      }

      public void onMouseMoved(double mouseX, double mouseY, double lastMouseX, double lastMouseY) {
         this.lastMouseX = mouseX;
         this.lastMouseY = mouseY;
         if (this.draggedSlider != null) {
            this.applySliderDrag(mouseX);
         }

         if (this.draggingThemeStrip) {
            this.applyThemeStripDrag(mouseX);
         }
      }

      private boolean released(double mouseX, double mouseY, int button) {
         if (this.draggedSlider != null) {
            this.draggedSlider = null;
            return true;
         } else if (this.draggingThemeStrip) {
            this.draggingThemeStrip = false;
            return true;
         } else {
            return false;
         }
      }

      private boolean pressed(int key, int modifiers) {
         if (this.editingSliderLabel != null) {
            if (key == 259 && !this.sliderInput.isEmpty()) {
               this.sliderInput = this.sliderInput.substring(0, this.sliderInput.length() - 1);
            } else if (key == 257 || key == 335) {
               this.commitSliderInput();
            } else if (key == 256) {
               this.editingSliderLabel = null;
               this.sliderInput = "";
            }

            return true;
         } else if (this.bindingGuiKey) {
            if (key == 256) {
               EclipseManager.setGuiKeybind(Keybind.none());
               this.bindingGuiKey = false;
               this.notifySetting("GUI bind cleared");
               return true;
            } else if (EclipseManager.guiKeybind().canBindTo(true, key, modifiers)) {
               EclipseManager.setGuiKeybind(Keybind.fromKeys(key, modifiers));
               this.bindingGuiKey = false;
               this.notifySetting("GUI bind set to " + EclipseManager.guiKeybind());
               return true;
            } else {
               return true;
            }
         } else if (this.friendInputFocused) {
            return this.handleFriendInputKey(key);
         } else if (this.profileInputFocused) {
            return this.handleProfileInputKey(key);
         } else {
            return key == 70 && this.toggleHoveredModuleFavorite() ? true : this.searchFocused && this.handleSearchKey(key);
         }
      }

      private boolean handleSearchKey(int key) {
         if (key == 256 || key == 257 || key == 335) {
            this.searchFocused = false;
            return true;
         } else if (key == 259) {
            if (!this.search.isEmpty()) {
               this.search = this.search.substring(0, this.search.length() - 1);
               this.setModuleScroll(0.0);
               this.setSearchScroll(0.0);
            }

            return true;
         } else if (key == 261) {
            this.search = "";
            this.setModuleScroll(0.0);
            this.setSearchScroll(0.0);
            return true;
         } else {
            return false;
         }
      }

      private boolean handleProfileInputKey(int key) {
         if (key != 256 && key != 257 && key != 335) {
            if (key == 259) {
               if (!this.profileInput.isEmpty()) {
                  this.profileInput = this.profileInput.substring(0, this.profileInput.length() - 1);
               }

               return true;
            } else if (key == 261) {
               this.profileInput = "";
               return true;
            } else {
               return false;
            }
         } else {
            if (key != 257 && key != 335) {
               this.profileInputFocused = false;
            } else {
               this.createProfile();
            }

            return true;
         }
      }

      private boolean toggleHoveredModuleFavorite() {
         Module module = this.hoveredModule();
         if (module == null) {
            return false;
         } else {
            module.favorite = !module.favorite;
            Modules.get().save();
            this.refreshCategories();
            this.refreshModules();
            this.notifySetting(module.title + (module.favorite ? " added to Favorites" : " removed from Favorites"));
            this.playClick(false);
            return true;
         }
      }

      private Module hoveredModule() {
         if (this.settingsOpen || !this.contains(this.lastMouseX, this.lastMouseY, this.listX, this.listY, this.listW, this.listH)) {
            return null;
         } else if (!this.hasGlobalSearch()) {
            return this.activeTab == EclipseScreen.MainTab.Modules ? this.moduleAt(this.lastMouseX, this.lastMouseY) : null;
         } else {
            EclipseScreen.SearchResult result = this.searchResultAt(this.lastMouseY);
            return result != null && result.type() == EclipseScreen.SearchType.Module ? result.module() : null;
         }
      }

      private boolean handleFriendInputKey(int key) {
         if (key != 256 && key != 257 && key != 335) {
            if (key == 259) {
               if (!this.friendInput.isEmpty()) {
                  this.friendInput = this.friendInput.substring(0, this.friendInput.length() - 1);
               }

               return true;
            } else if (key == 261) {
               this.friendInput = "";
               return true;
            } else {
               return false;
            }
         } else {
            if (key != 257 && key != 335) {
               this.friendInputFocused = false;
            } else {
               this.addFriend();
            }

            return true;
         }
      }

      private boolean repeated(int key, int modifiers) {
         return this.pressed(key, modifiers);
      }

      private boolean typed(char c) {
         if (this.editingSliderLabel == null) {
            if (this.bindingGuiKey) {
               return false;
            } else if (this.friendInputFocused) {
               if (c >= ' ' && c != 127 && c != ' ' && this.friendInput.length() < 32) {
                  this.friendInput = this.friendInput + c;
                  return true;
               } else {
                  return true;
               }
            } else if (this.profileInputFocused) {
               if (c >= ' ' && c != 127 && this.profileInput.length() < 64) {
                  if (Utils.nameFilter(this.profileInput, c)) {
                     this.profileInput = this.profileInput + c;
                  }

                  return true;
               } else {
                  return true;
               }
            } else if (!this.searchFocused) {
               return false;
            } else if (c >= ' ' && c != 127 && this.search.length() < 64) {
               this.search = this.search + c;
               this.setModuleScroll(0.0);
               this.setSearchScroll(0.0);
               return true;
            } else {
               return true;
            }
         } else {
            if (c >= '0' && c <= '9' || this.isSliderDecimalSeparator(c) && !this.hasSliderDecimalSeparator() || c == '-' && this.sliderInput.isEmpty()) {
               this.sliderInput = this.sliderInput + c;
            }

            return true;
         }
      }

      private void layout() {
         double margin = this.ui(32.0);
         this.panelW = Math.min(this.width - margin * 2.0, this.ui(980.0));
         this.panelH = Math.min(this.height - margin * 2.0, this.ui(590.0));
         this.panelW = Math.max(this.panelW, this.ui(600.0));
         this.panelH = Math.max(this.panelH, this.ui(380.0));
         this.panelX = Math.round(this.width / 2.0 - this.panelW / 2.0);
         this.panelY = Math.round(this.height / 2.0 - this.panelH / 2.0);
         this.gearSize = this.ui(18.0);
         this.gearX = this.panelX + this.panelW - this.ui(42.0);
         this.gearY = this.panelY + this.ui(22.0);
         this.sidebarX = this.panelX;
         this.sidebarY = this.panelY + this.headerHeight();
         this.sidebarW = !this.settingsOpen && this.activeTab == EclipseScreen.MainTab.Modules ? Math.min(this.ui(230.0), this.panelW * 0.34) : 0.0;
         this.sidebarH = this.panelH - this.headerHeight();
         this.contentX = this.panelX + this.sidebarW;
         this.contentY = this.sidebarY;
         this.contentW = this.panelW - this.sidebarW;
         this.contentH = this.sidebarH;
         this.friendAddW = this.ui(70.0);
         this.friendAddH = this.ui(38.0);
         this.friendAddX = this.contentX + this.contentW - this.ui(28.0) - this.friendAddW;
         this.friendAddY = this.contentY + this.ui(58.0);
         this.friendInputX = this.contentX + this.ui(28.0);
         this.friendInputY = this.contentY + this.ui(58.0);
         this.friendInputW = Math.max(this.ui(160.0), this.friendAddX - this.friendInputX - this.ui(12.0));
         this.friendInputH = this.friendAddH;
         this.profileNewW = this.ui(82.0);
         this.profileNewH = this.ui(38.0);
         this.profileNewX = this.contentX + this.contentW - this.ui(28.0) - this.profileNewW;
         this.profileNewY = this.contentY + this.ui(58.0);
         this.profileInputX = this.contentX + this.ui(28.0);
         this.profileInputY = this.contentY + this.ui(58.0);
         this.profileInputW = Math.max(this.ui(160.0), this.profileNewX - this.profileInputX - this.ui(12.0));
         this.profileInputH = this.profileNewH;
         this.searchX = this.contentX + this.ui(28.0);
         if (this.activeTab == EclipseScreen.MainTab.Modules) {
            this.searchY = this.contentY + this.ui(26.0);
         } else if (this.activeTab == EclipseScreen.MainTab.Friends) {
            this.searchY = this.friendInputY + this.friendInputH + this.ui(12.0);
         } else {
            this.searchY = this.profileInputY + this.profileInputH + this.ui(12.0);
         }

         this.searchW = this.contentW - this.ui(56.0);
         this.searchH = this.ui(42.0);
         this.listX = this.searchX;
         if (this.activeTab == EclipseScreen.MainTab.Modules) {
            this.listY = this.searchY + this.searchH + this.ui(24.0);
         } else if (this.activeTab == EclipseScreen.MainTab.Friends) {
            this.listY = this.searchY + this.searchH + this.ui(18.0);
         } else {
            this.listY = this.searchY + this.searchH + this.ui(18.0);
         }

         this.listW = this.searchW;
         this.listH = this.panelY + this.panelH - this.listY - this.ui(26.0);
         this.settingsX = this.contentX;
         this.settingsY = this.contentY;
         this.settingsW = this.contentW;
         this.settingsH = this.contentH;
      }

      private void refreshCategories() {
         this.categories.clear();
         List<Module> favorites = new ArrayList<>();
         if (EclipseManager.showFavorites()) {
            for (Module module : Modules.get().getAll()) {
               if (module.favorite && this.isVisible(module)) {
                  favorites.add(module);
               }
            }
         }

         if (!favorites.isEmpty()) {
            int favActive = 0;

            for (Module m : favorites) {
               if (m.isActive()) {
                  favActive++;
               }
            }

            this.categories.add(new EclipseScreen.CategoryEntry("Favorites", null, true, false, favorites.size(), favActive));
         }

         List<Module> recentList = new ArrayList<>();

         for (String rname : EclipseManager.recentModuleNames()) {
            Module mx = Modules.get().get(rname);
            if (mx != null && this.isVisible(mx)) {
               recentList.add(mx);
            }
         }

         if (!recentList.isEmpty()) {
            int recentActive = 0;

            for (Module mx : recentList) {
               if (mx.isActive()) {
                  recentActive++;
               }
            }

            this.categories.add(new EclipseScreen.CategoryEntry("Recent", null, false, true, recentList.size(), recentActive));
         }

         for (Category category : Modules.loopCategories()) {
            int count = 0;
            int activeCount = 0;

            for (Module modulex : Modules.get().getGroup(category)) {
               if (this.isVisible(modulex)) {
                  count++;
                  if (modulex.isActive()) {
                     activeCount++;
                  }
               }
            }

            if (count > 0) {
               this.categories.add(new EclipseScreen.CategoryEntry(category.name, category, false, false, count, activeCount));
            }
         }

         if (this.categories.isEmpty()) {
            this.selectedCategory = null;
            this.selectedFavorites = false;
            this.selectedRecent = false;
         } else {
            boolean selectedStillExists = false;

            for (EclipseScreen.CategoryEntry entry : this.categories) {
               if (entry.matches(this.selectedFavorites, this.selectedRecent, this.selectedCategory)) {
                  selectedStillExists = true;
                  break;
               }
            }

            if (!selectedStillExists) {
               EclipseScreen.CategoryEntry first = this.categories.get(0);
               this.selectedFavorites = first.favorites;
               this.selectedRecent = first.recent;
               this.selectedCategory = first.category;
               this.setModuleScroll(0.0);
            }
         }
      }

      private void refreshModules() {
         this.modules.clear();
         boolean keepOrder = false;
         if (this.selectedFavorites) {
            for (Module module : Modules.get().getAll()) {
               if (module.favorite && this.isVisible(module) && this.matchesSearch(module)) {
                  this.modules.add(module);
               }
            }
         } else if (this.selectedRecent) {
            for (String rname : EclipseManager.recentModuleNames()) {
               Module m = Modules.get().get(rname);
               if (m != null && this.isVisible(m) && this.matchesSearch(m)) {
                  this.modules.add(m);
               }
            }

            keepOrder = true;
         } else if (this.selectedCategory != null) {
            for (Module modulex : Modules.get().getGroup(this.selectedCategory)) {
               if (this.isVisible(modulex) && this.matchesSearch(modulex)) {
                  this.modules.add(modulex);
               }
            }
         }

         this.sortModules(keepOrder);
      }

      private void sortModules(boolean keepOrder) {
         if (EclipseManager.gridActiveFirst()) {
            if (keepOrder) {
               this.modules.sort(Comparator.comparing(module -> !module.isActive()));
            } else {
               this.modules
                  .sort(
                     Comparator.<Module, Boolean>comparing(module -> !module.isActive()).thenComparing(module -> module.title, String.CASE_INSENSITIVE_ORDER)
                  );
            }
         } else {
            if (!keepOrder) {
               this.modules.sort(Comparator.comparing(module -> module.title, String.CASE_INSENSITIVE_ORDER));
            }
         }
      }

      private void refreshSearchResults() {
         this.searchResults.clear();
         if (this.hasGlobalSearch()) {
            String needle = this.search.toLowerCase(Locale.ROOT);

            for (Module module : Modules.get().getAll()) {
               if (this.isVisible(module)
                  && (
                     this.containsIgnoreCase(module.title, needle)
                        || this.containsIgnoreCase(module.name, needle)
                        || this.containsIgnoreCase(module.description, needle)
                        || this.containsIgnoreCase(module.getInfoString(), needle)
                  )) {
                  this.searchResults.add(EclipseScreen.SearchResult.module(module));
               }
            }

            for (Friend friend : Friends.get()) {
               if (this.containsIgnoreCase(friend.getName(), needle)) {
                  this.searchResults.add(EclipseScreen.SearchResult.friend(friend));
               }
            }

            for (Profile profile : Profiles.get()) {
               if (this.containsIgnoreCase((String)profile.name.get(), needle)) {
                  this.searchResults.add(EclipseScreen.SearchResult.profile(profile));
               }
            }
         }
      }

      private void refreshControls() {
         this.controls.clear();
         if (this.settingsOpen && this.settingsSection != null) {
            if (this.settingsGridOpen) {
               this.addGridControls();
            } else {
               switch (this.settingsSection) {
                  case General:
                     this.controls.add(this.boolRow("Eclipse enabled", EclipseManager.isEnabled(), EclipseManager::setEnabled));
                     this.controls
                        .add(this.sliderRow("Panel scale", 0.7, 1.7, EclipseManager::panelScale, EclipseManager::setPanelScale, v -> "%.2f".formatted(v)));
                     this.controls
                        .add(
                           this.sliderRow(
                              "Backdrop opacity",
                              0.15,
                              0.95,
                              EclipseManager::backdropOpacity,
                              EclipseManager::setBackdropOpacity,
                              v -> "%.0f%%".formatted(v * 100.0)
                           )
                        );
                     this.controls.add(new EclipseScreen.ControlRow("Reset Eclipse settings", "Click", true, false, button -> {
                        if (button == 0) {
                           EclipseManager.resetSettings();
                           this.settingsSection = null;
                           this.setSettingsScroll(0.0);
                           this.notifySetting("Eclipse settings reset");
                           this.playClick(false);
                        }
                     }));
                     break;
                  case Modules:
                     this.controls.add(this.boolRow("Show descriptions", EclipseManager.showDescriptions(), EclipseManager::setShowDescriptions));
                     this.controls.add(this.boolRow("Compact rows", EclipseManager.compactRows(), EclipseManager::setCompactRows));
                     this.controls.add(this.boolRow("Favorites category", EclipseManager.showFavorites(), EclipseManager::setShowFavorites));
                     this.controls.add(this.boolRow("Search aliases", (Boolean)Config.get().moduleAliases.get(), Config.get().moduleAliases::set));
                     this.controls
                        .add(
                           this.numberRow(
                              "Search result count",
                              ((Integer)Config.get().moduleSearchCount.get()).toString(),
                              () -> Config.get().moduleSearchCount.set((Integer)Config.get().moduleSearchCount.get() + 1),
                              () -> Config.get().moduleSearchCount.set((Integer)Config.get().moduleSearchCount.get() - 1)
                           )
                        );
                     break;
                  case SilentAim:
                     this.addSilentAimControls();
                     break;
                  case Ring:
                     this.controls.add(this.boolRow("Target ring", EclipseManager.ringEnabled(), EclipseManager::setRingEnabled));
                     this.controls.add(this.boolRow("Ring wall", EclipseManager.ringWall(), EclipseManager::setRingWall));
                     this.controls.add(this.boolRow("Floor cap", EclipseManager.ringFloor(), EclipseManager::setRingFloor));
                     this.controls.add(this.boolRow("Rainbow mode", EclipseManager.ringRainbow(), EclipseManager::setRingRainbow));
                     this.controls
                        .add(
                           new EclipseScreen.ControlRow(
                              "Color preset", EclipseManager.ringColorPreset().title, true, false, button -> this.cycleRingPreset(button == 1 ? -1 : 1)
                           )
                        );
                     break;
                  case Baritone:
                     this.addBaritoneControls();
                     break;
                  case GUI:
                     this.controls.add(new EclipseScreen.ControlRow("Grid", ">", true, false, button -> {
                        if (button == 0) {
                           this.settingsGridOpen = true;
                           this.setSettingsScroll(0.0);
                           this.playClick(false);
                        }
                     }));
                     this.controls
                        .add(
                           new EclipseScreen.ControlRow(
                              "Theme mode", EclipseManager.themeMode().title, true, false, button -> this.cycleTheme(button == 1 ? -1 : 1)
                           )
                        );
                     this.controls
                        .add(
                           new EclipseScreen.ControlRow(
                              "Font preset", EclipseManager.fontPreset().title, true, false, button -> this.cycleFont(button == 1 ? -1 : 1)
                           )
                        );
                     this.controls.add(this.boolRow("GUI animations", EclipseManager.guiAnimations(), EclipseManager::setGuiAnimations));
                     this.controls
                        .add(
                           this.sliderRow(
                              "Animation speed", 0.4, 2.5, EclipseManager::animationSpeed, EclipseManager::setAnimationSpeed, v -> "%.2f".formatted(v)
                           )
                        );
                     this.controls.add(this.boolRow("Smooth scrolling", EclipseManager.smoothScrolling(), EclipseManager::setSmoothScrolling));
                     this.controls
                        .add(this.sliderRow("Scroll speed", 0.55, 1.8, EclipseManager::scrollSpeed, EclipseManager::setScrollSpeed, v -> "%.2f".formatted(v)));
                     this.controls
                        .add(this.sliderRow("Row density", 0.75, 1.35, EclipseManager::rowDensity, EclipseManager::setRowDensity, v -> "%.2f".formatted(v)));
                     break;
                  case Sound:
                     this.controls.add(this.boolRow("Click sounds", EclipseManager.clickSounds(), EclipseManager::setClickSounds));
                     this.controls.add(this.boolRow("Toggle sounds", EclipseManager.toggleSounds(), EclipseManager::setToggleSounds));
                     this.controls
                        .add(
                           this.sliderRow("Volume", 0.0, 1.0, EclipseManager::soundVolume, EclipseManager::setSoundVolume, v -> "%.0f%%".formatted(v * 100.0))
                        );
               }
            }
         }
      }

      private void addBaritoneControls() {
         Settings settings = PathManagers.get().getSettings().get();
         int added = 0;

         for (String groupName : List.of("Checkboxes", "Numbers", "Whole Numbers")) {
            SettingGroup group = settings.getGroup(groupName);
            if (group != null) {
               for (Setting<?> setting : group) {
                  if (setting.isVisible()) {
                     if (setting.get() instanceof Boolean val) {
                        String boolLabel = setting.title;
                        this.controls.add(new EclipseScreen.ControlRow(boolLabel, val ? "On" : "Off", val, true, button -> {
                           if (button == 0 || button == 1) {
                              boolean current = (Boolean)setting.get();
                              ((Setting<Boolean>)setting).set(!current);
                              this.notifySetting(boolLabel + ": " + (!current ? "On" : "Off"));
                              this.playClick(false);
                           }
                        }));
                     } else {
                        this.controls.add(this.settingRow(setting.title, setting));
                     }

                     added++;
                  }
               }
            }
         }

         if (added == 0) {
            this.controls.add(new EclipseScreen.ControlRow("Baritone not installed", "", false, false, button -> {}));
         }
      }

      private void addSilentAimControls() {
         int added = 0;

         for (Module module : Modules.get().getAll()) {
            SettingGroup group = module.settings.getGroup("Silent Aim");
            if (group != null) {
               for (Setting<?> setting : group) {
                  if (setting.isVisible()) {
                     this.controls.add(this.settingRow(module.title + " / " + setting.title, setting));
                     added++;
                  }
               }
            }
         }

         if (added == 0) {
            this.controls.add(new EclipseScreen.ControlRow("No Silent Aim settings found", "", false, false, button -> {}));
         }
      }

      private void addGridControls() {
         this.controls.add(this.boolRow("Grid view", EclipseManager.gridView(), EclipseManager::setGridView));
         this.controls
            .add(
               this.numberRow(
                  "Columns",
                  String.valueOf(EclipseManager.gridColumns()),
                  () -> EclipseManager.setGridColumns(EclipseManager.gridColumns() + 1),
                  () -> EclipseManager.setGridColumns(EclipseManager.gridColumns() - 1)
               )
            );
         this.controls.add(this.sliderRow("Card scale", 0.7, 1.4, EclipseManager::gridCardScale, EclipseManager::setGridCardScale, v -> "%.2f".formatted(v)));
         this.controls
            .add(
               this.sliderRow(
                  "Card rounding",
                  2.0,
                  18.0,
                  EclipseManager::gridCardRounding,
                  v -> EclipseManager.setGridCardRounding(Math.round(v)),
                  v -> "%.0fpx".formatted(v)
               )
            );
         this.controls
            .add(
               this.sliderRow("Active tint", 0.03, 0.35, EclipseManager::gridActiveTint, EclipseManager::setGridActiveTint, v -> "%.0f%%".formatted(v * 100.0))
            );
         this.controls.add(this.boolRow("Active modules first", EclipseManager.gridActiveFirst(), EclipseManager::setGridActiveFirst));
         this.controls.add(this.boolRow("Show description", EclipseManager.gridShowDescription(), EclipseManager::setGridShowDescription));
         this.controls.add(this.boolRow("Show category", EclipseManager.gridShowCategory(), EclipseManager::setGridShowCategory));
         this.controls.add(this.boolRow("Show keybind", EclipseManager.gridShowKeybind(), EclipseManager::setGridShowKeybind));
      }

      private EclipseScreen.ControlRow boolRow(String label, boolean value, EclipseScreen.BoolSetter setter) {
         return new EclipseScreen.ControlRow(label, value ? "On" : "Off", value, true, button -> {
            if (button == 0 || button == 1) {
               setter.set(!value);
               this.notifySetting(label + ": " + (!value ? "On" : "Off"));
               this.playClick(false);
            }
         });
      }

      private EclipseScreen.ControlRow numberRow(String label, String value, Runnable increment, Runnable decrement) {
         return new EclipseScreen.ControlRow(label, value, true, false, button -> {
            if (button == 0) {
               increment.run();
            } else {
               if (button != 1) {
                  return;
               }

               decrement.run();
            }

            this.notifySetting(label + ": " + value);
            this.playClick(false);
         });
      }

      private EclipseScreen.ControlRow sliderRow(
         String label, double min, double max, DoubleSupplier getter, DoubleConsumer setter, Function<Double, String> display
      ) {
         EclipseScreen.SliderConfig sc = new EclipseScreen.SliderConfig(min, max, getter, setter, display);
         return new EclipseScreen.ControlRow(label, display.apply(getter.getAsDouble()), true, false, button -> {}, sc);
      }

      private EclipseScreen.ControlRow settingRow(String label, Setting<?> setting) {
         return new EclipseScreen.ControlRow(label, this.fitText(String.valueOf(setting.get()), this.ui(160.0)), true, false, button -> {
            if (button == 0 || button == 1) {
               this.changeSetting(setting, button == 1 ? -1 : 1);
               this.notifySetting(setting.title + ": " + setting.get());
               this.playClick(false);
            }
         });
      }

      private void changeSetting(Setting setting, int direction) {
         Object value = setting.get();
         if (value instanceof Boolean bool) {
            setting.set(!bool);
         } else if (value instanceof Integer integer) {
            setting.parse(Integer.toString(integer + direction));
         } else if (value instanceof Double number) {
            setting.parse(Double.toString(number + direction * 0.05));
         } else {
            List<String> suggestions = setting.getSuggestions();
            if (!suggestions.isEmpty()) {
               int index = suggestions.indexOf(String.valueOf(value));
               if (index < 0) {
                  index = 0;
               }

               index = Math.floorMod(index + direction, suggestions.size());
               setting.parse(suggestions.get(index));
            }
         }
      }

      private void cycleTheme(int direction) {
         List<EclipseThemeMode> modes = new ArrayList<>();

         for (EclipseThemeMode m : EclipseThemeMode.values()) {
            if (m != EclipseThemeMode.Custom) {
               modes.add(m);
            }
         }

         int index = modes.indexOf(EclipseManager.themeMode());
         if (index < 0) {
            index = 0;
         }

         EclipseManager.setThemeMode(modes.get(Math.floorMod(index + direction, modes.size())));
         this.notifySetting("Theme set to " + EclipseManager.themeMode().title);
         this.playClick(false);
      }

      private void cycleFont(int direction) {
         EclipseFontPreset[] presets = EclipseFontPreset.values();
         int index = EclipseManager.fontPreset().ordinal();
         EclipseManager.setFontPreset(presets[Math.floorMod(index + direction, presets.length)]);
         this.notifySetting("Font set to " + EclipseManager.fontPreset().title);
         this.playClick(false);
      }

      private void cycleRingPreset(int direction) {
         TargetRingColorPreset[] presets = TargetRingColorPreset.values();
         int index = EclipseManager.ringColorPreset().ordinal();
         EclipseManager.setRingColorPreset(presets[Math.floorMod(index + direction, presets.length)]);
         this.notifySetting("Ring preset set to " + EclipseManager.ringColorPreset().title);
         this.playClick(false);
      }

      private boolean isVisible(Module module) {
         try {
            Field hiddenModules = Config.class.getField("hiddenModules");
            Object setting = hiddenModules.get(Config.get());
            return !(setting.getClass().getMethod("get").invoke(setting) instanceof Collection<?> collection && collection.contains(module));
         } catch (ReflectiveOperationException var6) {
            return true;
         }
      }

      private boolean matchesSearch(Module module) {
         if (this.search.isBlank()) {
            return true;
         } else {
            String needle = this.search.toLowerCase(Locale.ROOT);
            return this.containsIgnoreCase(module.title, needle)
               || this.containsIgnoreCase(module.name, needle)
               || this.containsIgnoreCase(module.description, needle)
               || this.containsIgnoreCase(module.getInfoString(), needle);
         }
      }

      private boolean containsIgnoreCase(String value, String needle) {
         return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
      }

      private boolean hasGlobalSearch() {
         return !this.search.isBlank();
      }

      private boolean isOnline(Friend friend) {
         if (MeteorClient.mc.getNetworkHandler() == null) {
            return false;
         } else {
            for (PlayerListEntry entry : MeteorClient.mc.getNetworkHandler().getPlayerList()) {
               if (GameProfiles.name(entry.getProfile()).equalsIgnoreCase(friend.getName())) {
                  return true;
               }
            }

            return false;
         }
      }

      private EclipseScreen.CategoryEntry categoryAt(double mouseX, double mouseY) {
         double rowH = this.categoryRowHeight();
         double gap = this.ui(6.0);
         double y = this.sidebarY + this.ui(66.0) - this.categoryScroll;

         for (EclipseScreen.CategoryEntry entry : this.categories) {
            if (this.contains(mouseX, mouseY, this.sidebarX + this.ui(12.0), y, this.sidebarW - this.ui(24.0), rowH)) {
               return entry;
            }

            y += rowH + gap;
         }

         return null;
      }

      private Module moduleAt(double mouseX, double mouseY) {
         if (!this.contains(mouseX, mouseY, this.listX, this.listY, this.listW, this.listH)) {
            return null;
         } else if (EclipseManager.gridView()) {
            return this.moduleAtGrid(mouseX, mouseY);
         } else {
            double rowH = this.moduleRowHeight();
            double gap = this.moduleGap();
            double y = this.listY - this.moduleScroll;

            for (Module module : this.modules) {
               if (this.contains(mouseX, mouseY, this.listX, y, this.listW, rowH)) {
                  return module;
               }

               y += rowH + gap;
            }

            return null;
         }
      }

      private Module moduleAtGrid(double mouseX, double mouseY) {
         int cols = EclipseManager.gridColumns();
         double gap = this.ui(8.0);
         double cardW = (this.listW - gap * (cols - 1)) / cols;
         double cardH = this.gridCardHeight();
         double startY = this.listY - this.moduleScroll;

         for (int i = 0; i < this.modules.size(); i++) {
            double cardX = this.listX + i % cols * (cardW + gap);
            double cardY = startY + i / cols * (cardH + gap);
            if (this.contains(mouseX, mouseY, cardX, cardY, cardW, cardH)) {
               return this.modules.get(i);
            }
         }

         return null;
      }

      private void clampScroll() {
         double moduleContentH;
         if (EclipseManager.gridView()) {
            int cols = EclipseManager.gridColumns();
            int rows = this.modules.isEmpty() ? 0 : (this.modules.size() + cols - 1) / cols;
            moduleContentH = rows * (this.gridCardHeight() + this.ui(8.0));
         } else {
            moduleContentH = this.modules.size() * (this.moduleRowHeight() + this.moduleGap());
         }

         double maxModuleScroll = Math.max(0.0, moduleContentH - this.listH);
         this.moduleScrollTarget = this.clamp(this.moduleScrollTarget, 0.0, maxModuleScroll);
         this.moduleScroll = this.clamp(this.moduleScroll, 0.0, maxModuleScroll);
         double categoryContentH = this.categories.size() * (this.categoryRowHeight() + this.ui(6.0));
         double maxCategoryScroll = Math.max(0.0, categoryContentH - Math.max(0.0, this.sidebarH - this.ui(70.0)));
         this.categoryScrollTarget = this.clamp(this.categoryScrollTarget, 0.0, maxCategoryScroll);
         this.categoryScroll = this.clamp(this.categoryScroll, 0.0, maxCategoryScroll);
         double settingsContentH = this.settingsSection == null
            ? EclipseScreen.SettingsSection.values().length * (this.settingsRowHeight() + this.ui(6.0)) + this.ui(204.0)
            : this.controls.size() * (this.settingsRowHeight() + this.ui(6.0));
         double maxSettingsScroll = Math.max(0.0, settingsContentH - Math.max(0.0, this.settingsH - this.ui(76.0)));
         this.settingsScrollTarget = this.clamp(this.settingsScrollTarget, 0.0, maxSettingsScroll);
         this.settingsScroll = this.clamp(this.settingsScroll, 0.0, maxSettingsScroll);
         double friendsContentH = Friends.get().count() * (this.ui(56.0) + this.ui(8.0));
         this.friendsScrollTarget = this.clamp(this.friendsScrollTarget, 0.0, Math.max(0.0, friendsContentH - this.listH));
         this.friendsScroll = this.clamp(this.friendsScroll, 0.0, Math.max(0.0, friendsContentH - this.listH));
         double profilesContentH = Profiles.get().getAll().size() * (this.ui(52.0) + this.ui(8.0));
         this.profilesScrollTarget = this.clamp(this.profilesScrollTarget, 0.0, Math.max(0.0, profilesContentH - this.listH));
         this.profilesScroll = this.clamp(this.profilesScroll, 0.0, Math.max(0.0, profilesContentH - this.listH));
         double searchContentH = this.searchResults.size() * (this.ui(52.0) + this.ui(8.0));
         this.searchScrollTarget = this.clamp(this.searchScrollTarget, 0.0, Math.max(0.0, searchContentH - this.listH));
         this.searchScroll = this.clamp(this.searchScroll, 0.0, Math.max(0.0, searchContentH - this.listH));
      }

      private String currentCategoryName() {
         if (this.selectedFavorites) {
            return "Favorites";
         } else if (this.selectedRecent) {
            return "Recent";
         } else {
            return this.selectedCategory == null ? "Modules" : this.selectedCategory.name;
         }
      }

      private String fitText(String text, double maxWidth) {
         if (text != null && !text.isBlank() && !(maxWidth <= 0.0)) {
            if (this.theme.textWidth(text) <= maxWidth) {
               return text;
            } else {
               String suffix = "...";
               int length = text.length();

               while (length > 0 && this.theme.textWidth(text, length, false) + this.theme.textWidth(suffix) > maxWidth) {
                  length--;
               }

               return length <= 0 ? suffix : text.substring(0, length) + suffix;
            }
         } else {
            return "";
         }
      }

      private void notifyModule(String message) {
         this.notification = message;
         this.notificationUntil = System.currentTimeMillis() + 1800L;
      }

      private void notifySetting(String message) {
         this.notification = message;
         this.notificationUntil = System.currentTimeMillis() + 1800L;
      }

      private void playClick(boolean moduleToggle) {
         if ((!moduleToggle || EclipseManager.toggleSounds()) && (moduleToggle || EclipseManager.clickSounds())) {
            if (MeteorClient.mc.getSoundManager() != null) {
               MeteorClient.mc.getSoundManager().play(Sounds.buttonClickInstance((float)EclipseManager.soundVolume()));
            }
         }
      }

      private double moduleRowHeight() {
         double base = EclipseManager.compactRows() ? 38.0 : 52.0;
         return this.ui(base * EclipseManager.rowDensity());
      }

      private double moduleGap() {
         return this.ui((EclipseManager.compactRows() ? 6.0 : 8.0) * EclipseManager.rowDensity());
      }

      private double categoryRowHeight() {
         return this.ui(42.0 * EclipseManager.rowDensity());
      }

      private double settingsRowHeight() {
         return this.ui(42.0 * EclipseManager.rowDensity());
      }

      private double headerHeight() {
         return this.ui(96.0);
      }

      private double rowTextY(double rowH) {
         return rowH / 2.0 - this.theme.textHeight() / 2.0;
      }

      private void drawOutline(GuiRenderer renderer, double x, double y, double w, double h, Color color) {
         renderer.quad(x, y, w, this.ui(1.0), color);
         renderer.quad(x, y + h - this.ui(1.0), w, this.ui(1.0), color);
         renderer.quad(x, y, this.ui(1.0), h, color);
         renderer.quad(x + w - this.ui(1.0), y, this.ui(1.0), h, color);
      }

      private void drawLine(GuiRenderer renderer, double x, double y, double w, Color color) {
         renderer.quad(x, y, w, this.ui(1.0), color);
      }

      private void drawLineVertical(GuiRenderer renderer, double x, double y, double h, Color color) {
         renderer.quad(x, y, this.ui(1.0), h, color);
      }

      private void drawThickLine(GuiRenderer renderer, double x1, double y1, double x2, double y2, double thickness, Color color) {
         double dx = x2 - x1;
         double dy = y2 - y1;
         double length = Math.hypot(dx, dy);
         if (!(length <= 0.001)) {
            double ox = -dy / length * thickness / 2.0;
            double oy = dx / length * thickness / 2.0;
            renderer.triangle(x1 + ox, y1 + oy, x2 + ox, y2 + oy, x2 - ox, y2 - oy, color);
            renderer.triangle(x1 + ox, y1 + oy, x2 - ox, y2 - oy, x1 - ox, y1 - oy, color);
         }
      }

      private void drawRing(GuiRenderer renderer, double cx, double cy, double innerR, double outerR, int segments, Color color) {
         if (!(innerR <= 0.0) && !(outerR <= innerR) && segments >= 3) {
            for (int i = 0; i < segments; i++) {
               double a0 = (Math.PI * 2) * i / segments;
               double a1 = (Math.PI * 2) * (i + 1) / segments;
               double outerX0 = cx + Math.cos(a0) * outerR;
               double outerY0 = cy + Math.sin(a0) * outerR;
               double outerX1 = cx + Math.cos(a1) * outerR;
               double outerY1 = cy + Math.sin(a1) * outerR;
               double innerX0 = cx + Math.cos(a0) * innerR;
               double innerY0 = cy + Math.sin(a0) * innerR;
               double innerX1 = cx + Math.cos(a1) * innerR;
               double innerY1 = cy + Math.sin(a1) * innerR;
               renderer.triangle(outerX0, outerY0, outerX1, outerY1, innerX1, innerY1, color);
               renderer.triangle(outerX0, outerY0, innerX1, innerY1, innerX0, innerY0, color);
            }
         }
      }

      private void drawRightTriangle(GuiRenderer renderer, double x, double centerY, double w, double h, Color color) {
         renderer.triangle(x, centerY - h / 2.0, x, centerY + h / 2.0, x + w, centerY, color);
      }

      private void drawRoundedOutline(GuiRenderer renderer, double x, double y, double w, double h, double r, Color color) {
         r = Math.min(r, Math.min(w, h) * 0.5);
         if (r < 0.5) {
            this.drawOutline(renderer, x, y, w, h, color);
         } else {
            double t = this.ui(1.0);
            renderer.quad(x + r, y, w - 2.0 * r, t, color);
            renderer.quad(x + r, y + h - t, w - 2.0 * r, t, color);
            renderer.quad(x, y + r, t, h - 2.0 * r, color);
            renderer.quad(x + w - t, y + r, t, h - 2.0 * r, color);
            int steps = 6;
            double[][] centers = new double[][]{{x + r, y + r}, {x + w - r, y + r}, {x + w - r, y + h - r}, {x + r, y + h - r}};
            double[] starts = new double[]{Math.PI, Math.PI * 3.0 / 2.0, 0.0, Math.PI / 2};

            for (int corner = 0; corner < 4; corner++) {
               double cx = centers[corner][0];
               double cy = centers[corner][1];

               for (int i = 0; i < steps; i++) {
                  double a0 = starts[corner] + (Math.PI / 2) * i / steps;
                  double a1 = starts[corner] + (Math.PI / 2) * (i + 1) / steps;
                  double ox0 = Math.cos(a0);
                  double oy0 = Math.sin(a0);
                  double ox1 = Math.cos(a1);
                  double oy1 = Math.sin(a1);
                  renderer.triangle(cx + ox0 * (r - t), cy + oy0 * (r - t), cx + ox0 * r, cy + oy0 * r, cx + ox1 * r, cy + oy1 * r, color);
                  renderer.triangle(cx + ox0 * (r - t), cy + oy0 * (r - t), cx + ox1 * r, cy + oy1 * r, cx + ox1 * (r - t), cy + oy1 * (r - t), color);
               }
            }
         }
      }

      private String categorySymbol(EclipseScreen.CategoryEntry entry) {
         if (entry.favorites) {
            return "★ ";
         } else if (entry.recent) {
            return "↺ ";
         } else if (entry.category == null) {
            return "• ";
         } else {
            String var2 = entry.category.name;

            return switch (var2) {
               case "Combat" -> "⚔ ";
               case "Player" -> "♟ ";
               case "Movement" -> "➤ ";
               case "Render" -> "◈ ";
               case "World" -> "⊕ ";
               case "Misc" -> "≡ ";
               case "Eclipse" -> "◎ ";
               default -> "• ";
            };
         }
      }

      private boolean contains(double mouseX, double mouseY, double x, double y, double w, double h) {
         return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
      }

      private double ui(double value) {
         return this.theme.scale(value * EclipseManager.panelScale());
      }

      private double animationValue(Map<String, Double> values, String key, double target, double speed) {
         if (!EclipseManager.guiAnimations()) {
            values.put(key, target);
            return target;
         } else {
            double current = values.getOrDefault(key, target);
            double next = this.smoothTo(current, target, this.animationFactor(this.frameDelta, speed * EclipseManager.animationSpeed()));
            values.put(key, next);
            return next;
         }
      }

      private double animationFactor(double delta, double speed) {
         return this.clamp(1.0 - Math.exp(-Math.max(0.0, delta) * Math.max(0.1, speed)), 0.0, 1.0);
      }

      private Color blend(Color first, Color second, double factor) {
         double t = this.clamp(factor, 0.0, 1.0);
         return new Color(
            this.lerpColor(first.r, second.r, t),
            this.lerpColor(first.g, second.g, t),
            this.lerpColor(first.b, second.b, t),
            this.lerpColor(first.a, second.a, t)
         );
      }

      private Color withAlpha(Color color, double opacity) {
         return new Color(color.r, color.g, color.b, this.lerpColor(0, color.a, this.clamp(opacity, 0.0, 1.0)));
      }

      private int lerpColor(int start, int end, double factor) {
         return (int)Math.round(start + (end - start) * this.clamp(factor, 0.0, 1.0));
      }

      private double clamp(double value, double min, double max) {
         return Math.max(min, Math.min(max, value));
      }

      private EclipseScreen.MainTab topTabAt(double mouseX, double mouseY) {
         double x = this.panelX + this.ui(24.0);
         double y = this.panelY + this.ui(70.0);

         for (EclipseScreen.MainTab tab : EclipseScreen.MainTab.values()) {
            double w = Math.max(this.ui(86.0), this.theme.textWidth(tab.title) + this.ui(24.0));
            if (this.contains(mouseX, mouseY, x, y - this.ui(13.0), w, this.ui(30.0))) {
               return tab;
            }

            x += w + this.ui(20.0);
         }

         return null;
      }

      private Friend friendAt(double mouseY) {
         double rowH = this.ui(56.0);
         double gap = this.ui(8.0);
         double y = this.listY - this.friendsScroll;

         for (Friend friend : Friends.get()) {
            if (mouseY >= y && mouseY <= y + rowH) {
               return friend;
            }

            y += rowH + gap;
         }

         return null;
      }

      private Profile profileAt(double mouseY) {
         double rowH = this.ui(52.0);
         double gap = this.ui(8.0);
         double y = this.listY - this.profilesScroll;

         for (Profile profile : Profiles.get()) {
            if (mouseY >= y && mouseY <= y + rowH) {
               return profile;
            }

            y += rowH + gap;
         }

         return null;
      }

      private EclipseScreen.ProfileAction profileActionAt(double mouseX, double mouseY) {
         double rowH = this.ui(52.0);
         double gap = this.ui(8.0);
         double y = this.listY - this.profilesScroll;
         double loadW = this.profileActionButtonWidth("Load");
         double saveW = this.profileActionButtonWidth("Save");
         double configW = this.profileActionButtonWidth("Config");
         double saveX = this.listX + this.listW - this.ui(20.0) - saveW;
         double loadX = saveX - this.ui(8.0) - loadW;
         double configX = loadX - this.ui(8.0) - configW;

         for (Profile ignored : Profiles.get()) {
            double buttonY = y + rowH / 2.0 - this.ui(11.0);
            if (this.contains(mouseX, mouseY, loadX, buttonY, loadW, this.ui(22.0))) {
               return EclipseScreen.ProfileAction.Load;
            }

            if (this.contains(mouseX, mouseY, saveX, buttonY, saveW, this.ui(22.0))) {
               return EclipseScreen.ProfileAction.Save;
            }

            if (this.contains(mouseX, mouseY, configX, buttonY, configW, this.ui(22.0))) {
               return EclipseScreen.ProfileAction.Config;
            }

            y += rowH + gap;
         }

         return null;
      }

      private EclipseScreen.SearchResult searchResultAt(double mouseY) {
         double rowH = this.ui(52.0);
         double gap = this.ui(8.0);
         double y = this.listY - this.searchScroll;

         for (EclipseScreen.SearchResult result : this.searchResults) {
            if (mouseY >= y && mouseY <= y + rowH) {
               return result;
            }

            y += rowH + gap;
         }

         return null;
      }

      private void setModuleScroll(double value) {
         this.moduleScrollTarget = value;
         if (!EclipseManager.smoothScrolling()) {
            this.moduleScroll = value;
         }
      }

      private void setCategoryScroll(double value) {
         this.categoryScrollTarget = value;
         if (!EclipseManager.smoothScrolling()) {
            this.categoryScroll = value;
         }
      }

      private void setSettingsScroll(double value) {
         this.settingsScrollTarget = value;
         if (!EclipseManager.smoothScrolling()) {
            this.settingsScroll = value;
         }
      }

      private void setFriendsScroll(double value) {
         this.friendsScrollTarget = value;
         if (!EclipseManager.smoothScrolling()) {
            this.friendsScroll = value;
         }
      }

      private void setProfilesScroll(double value) {
         this.profilesScrollTarget = value;
         if (!EclipseManager.smoothScrolling()) {
            this.profilesScroll = value;
         }
      }

      private void setSearchScroll(double value) {
         this.searchScrollTarget = value;
         if (!EclipseManager.smoothScrolling()) {
            this.searchScroll = value;
         }
      }

      private boolean isSliderDecimalSeparator(char c) {
         return c == '.' || c == ',';
      }

      private boolean hasSliderDecimalSeparator() {
         return this.sliderInput.indexOf(46) >= 0 || this.sliderInput.indexOf(44) >= 0;
      }

      private String normalizeSliderInput(String value) {
         return value.replace(',', '.');
      }

      private void animateScroll(double delta) {
         if (!EclipseManager.smoothScrolling()) {
            this.moduleScroll = this.moduleScrollTarget;
            this.categoryScroll = this.categoryScrollTarget;
            this.settingsScroll = this.settingsScrollTarget;
            this.friendsScroll = this.friendsScrollTarget;
            this.profilesScroll = this.profilesScrollTarget;
            this.searchScroll = this.searchScrollTarget;
         } else {
            double factor = this.animationFactor(delta, 15.0 * EclipseManager.animationSpeed());
            this.moduleScroll = this.smoothTo(this.moduleScroll, this.moduleScrollTarget, factor);
            this.categoryScroll = this.smoothTo(this.categoryScroll, this.categoryScrollTarget, factor);
            this.settingsScroll = this.smoothTo(this.settingsScroll, this.settingsScrollTarget, factor);
            this.friendsScroll = this.smoothTo(this.friendsScroll, this.friendsScrollTarget, factor);
            this.profilesScroll = this.smoothTo(this.profilesScroll, this.profilesScrollTarget, factor);
            this.searchScroll = this.smoothTo(this.searchScroll, this.searchScrollTarget, factor);
         }
      }

      private double smoothTo(double current, double target, double factor) {
         return Math.abs(current - target) < 0.35 ? target : current + (target - current) * factor;
      }

      private void updateOpenAnimation(double delta) {
         if (!EclipseManager.guiAnimations()) {
            this.openProgress = 1.0;
         } else {
            this.openProgress = this.smoothTo(this.openProgress, 1.0, this.animationFactor(delta, 10.0 * EclipseManager.animationSpeed()));
         }
      }

      private void updateSettingsAnimation(double delta) {
         double target = this.settingsOpen ? 1.0 : 0.0;
         if (!EclipseManager.guiAnimations()) {
            this.settingsProgress = target;
         } else {
            double step = Math.max(0.02, delta * 8.0 * EclipseManager.animationSpeed());
            if (this.settingsProgress < target) {
               this.settingsProgress = Math.min(target, this.settingsProgress + step);
            } else if (this.settingsProgress > target) {
               this.settingsProgress = Math.max(target, this.settingsProgress - step);
            }
         }
      }
   }
}
