package com.mathelord.eclipse.hud;

import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.modules.TriggerBot;
import com.mathelord.eclipse.util.EntityEquipment;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.systems.hud.XAnchor;
import meteordevelopment.meteorclient.systems.hud.YAnchor;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.MathHelper;

public class TargetHud extends HudElement {
   public static final HudElementInfo<TargetHud> INFO = new HudElementInfo(
      EclipseAddon.HUD_GROUP, "target-hud", "Shows name, health and armor of the current combat target.", TargetHud::new
   );
   private static final Color FG = c(-657930);
   private static final Color FG_MUTE = c(1509291510);
   private static final Color HAIRLINE = c(536212982);
   private static final Color BAR_TRACK = c(536870911);
   private static final Color DUR_TRACK = c(654311423);
   private static final Color HP_GOOD = c(-8662135);
   private static final Color HP_WARN = c(-1522581);
   private static final Color HP_BAD = c(-1938869);
   private static final Color MAT_DIAMOND = c(-3151386);
   private static final Color MAT_NETHERITE = c(-7830141);
   private static final Color MAT_IRON = c(-2565928);
   private static final Color MAT_GOLD = c(-1652358);
   private static final Color MAT_CHAIN = c(-5855578);
   private static final Color MAT_LEATHER = c(-4945314);
   private static final Color DUR_GOOD = c(-11163051);
   private static final Color DUR_WARN = c(-1522581);
   private static final Color DUR_BAD = c(-1938869);
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgScale = this.settings.createGroup("Scale");
   private final SettingGroup sgSources = this.settings.createGroup("Sources");
   private final Setting<Boolean> showHpNumber = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("show-hp")).description("Show the HP number.")).defaultValue(true)).build());
   private final Setting<Boolean> showArmor = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("show-armor")).description("Show armor slots.")).defaultValue(true)).build());
   private final Setting<Boolean> showDurability = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("show-durability")).description("Show durability bars.")).defaultValue(true)).build());
   private final Setting<Double> bgOpacity = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("bg-opacity"))
               .description("Background opacity."))
            .defaultValue(0.78)
            .range(0.0, 1.0)
            .sliderRange(0.0, 1.0)
            .build()
      );
   private final Setting<Integer> cornerRadius = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("corner-radius"))
                  .description("Panel corner rounding in pixels."))
               .defaultValue(5))
            .range(0, 12)
            .sliderRange(0, 12)
            .build()
      );
   private final Setting<Boolean> customScale = this.sgScale
      .add(((Builder)((Builder)((Builder)new Builder().name("custom-scale")).description("Use a custom scale for this element.")).defaultValue(false)).build());
   private final Setting<Double> scale = this.sgScale
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                     .name("scale"))
                  .description("Custom HUD scale."))
               .defaultValue(1.0)
               .min(0.5)
               .sliderRange(0.5, 3.0)
               .visible(this.customScale::get))
            .build()
      );
   private final Setting<Boolean> moduleTargets = this.sgSources
      .add(((Builder)((Builder)((Builder)new Builder().name("module-targets")).description("Use targets from combat modules.")).defaultValue(true)).build());
   private final Setting<Boolean> crosshairTarget = this.sgSources
      .add(((Builder)((Builder)((Builder)new Builder().name("crosshair")).description("Use the entity under your crosshair.")).defaultValue(true)).build());
   private final Setting<Boolean> lastAttackTarget = this.sgSources
      .add(((Builder)((Builder)((Builder)new Builder().name("last-attack")).description("Briefly show the last attacked entity.")).defaultValue(true)).build());
   private final Setting<Integer> attackMemoryMs = this.sgSources
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("attack-memory-ms"))
                     .description("How long the last attacked entity stays shown."))
                  .defaultValue(1600))
               .range(100, 8000)
               .sliderRange(400, 3000)
               .visible(this.lastAttackTarget::get))
            .build()
      );
   private Entity lastAttacked;
   private long lastAttackedAt;

   public TargetHud() {
      super(INFO);
      this.box.xAnchor = XAnchor.Center;
      this.box.yAnchor = YAnchor.Top;
      this.box.setPos(0, 24);
      MeteorClient.EVENT_BUS.subscribe(this);
   }

   @EventHandler
   private void onAttack(AttackEntityEvent event) {
      if (this.isValidTarget(event.entity)) {
         this.lastAttacked = event.entity;
         this.lastAttackedAt = System.currentTimeMillis();
      }
   }

   public void render(HudRenderer renderer) {
      Entity target = this.resolveTarget();
      if (target == null && this.isInEditor()) {
         target = MeteorClient.mc.player;
      }

      if (target == null) {
         this.setSize(0.0, 0.0);
      } else {
         double sc = this.getScale();
         double padX = 10.0 * sc;
         double padY = 6.0 * sc;
         double rowGap = 4.0 * sc;
         double hpBarH = Math.max(1.0, 2.0 * sc);
         double armorSq = 6.0 * sc;
         double durH = Math.max(1.0, sc);
         double armorGap = 3.0 * sc;
         double row2Gap = 8.0 * sc;
         double minW = 168.0 * sc;
         double armorSlotH = armorSq + sc + durH;
         String name = target.getName().getString();
         float hp = target instanceof LivingEntity le ? le.getHealth() : 20.0F;
         float maxHp = target instanceof LivingEntity lex ? lex.getMaxHealth() : 20.0F;
         float ratio = MathHelper.clamp(hp / Math.max(1.0F, maxHp), 0.0F, 1.0F);
         Color hpColor = ratio > 0.66F ? HP_GOOD : (ratio > 0.33F ? HP_WARN : HP_BAD);
         double textH = renderer.textHeight(false, sc);
         double nameW = renderer.textWidth(name, false, sc);
         double hpStrW = this.showHpNumber.get() ? renderer.textWidth((int)Math.ceil(hp) + "/" + (int)Math.ceil(maxHp), false, sc) : 0.0;
         double row2H = Math.max(hpBarH, armorSlotH);
         double innerW = Math.max(minW - padX * 2.0, nameW + (hpStrW > 0.0 ? 10.0 * sc + hpStrW : 0.0));
         double panelW = innerW + padX * 2.0;
         double panelH = padY + textH + rowGap + row2H + padY;
         double r = Math.min(((Integer)this.cornerRadius.get()).intValue() * sc, Math.min(panelW, panelH) / 2.0);
         this.setSize(panelW, panelH);
         int bgA = (int)Math.round((Double)this.bgOpacity.get() * 199.0);
         Color bg = new Color(14, 15, 17, bgA);
         this.drawRoundedRect(renderer, this.x, this.y, panelW, panelH, r, bg);
         this.drawRoundedBorder(renderer, this.x, this.y, panelW, panelH, r, HAIRLINE);
         double innerX = this.x + padX;
         double innerY = this.y + padY;
         renderer.text(name, innerX, innerY, FG, false, sc);
         if ((Boolean)this.showHpNumber.get()) {
            String hpNum = String.valueOf((int)Math.ceil(hp));
            String hpMax = "/" + (int)Math.ceil(maxHp);
            double hpNumW = renderer.textWidth(hpNum, false, sc);
            double hpMaxW = renderer.textWidth(hpMax, false, sc);
            double hpRightX = this.x + panelW - padX - hpNumW - hpMaxW;
            renderer.text(hpNum, hpRightX, innerY, hpColor, false, sc);
            renderer.text(hpMax, hpRightX + hpNumW, innerY, FG_MUTE, false, sc);
         }

         double row2Y = innerY + textH + rowGap;
         double row2CenterY = row2Y + row2H / 2.0;
         double armorClusterW = this.showArmor.get() ? 4.0 * armorSq + 3.0 * armorGap : 0.0;
         double hpBarW = innerW - (armorClusterW > 0.0 ? row2Gap + armorClusterW : 0.0);
         double barY = row2CenterY - hpBarH / 2.0;
         renderer.quad(innerX, barY, hpBarW, hpBarH, BAR_TRACK);
         renderer.quad(innerX, barY, hpBarW * ratio, hpBarH, hpColor);
         if ((Boolean)this.showArmor.get() && target instanceof LivingEntity lexx) {
            double slotX = innerX + hpBarW + row2Gap;
            double slotY = row2CenterY - armorSlotH / 2.0;

            for (int i = 0; i < 4; i++) {
               ItemStack stack = this.getArmorSlot(lexx, i);
               double sx = slotX + i * (armorSq + armorGap);
               if (!stack.isEmpty()) {
                  renderer.quad(sx, slotY, armorSq, armorSq, withAlpha(this.getMaterialColor(stack), 234));
                  if ((Boolean)this.showDurability.get()) {
                     int maxDur = stack.getMaxDamage();
                     float dur = maxDur > 0 ? 1.0F - (float)stack.getDamage() / maxDur : 1.0F;
                     Color durColor = dur > 0.5F ? DUR_GOOD : (dur > 0.2F ? DUR_WARN : DUR_BAD);
                     double durY = slotY + armorSq + sc;
                     renderer.quad(sx, durY, armorSq, durH, DUR_TRACK);
                     renderer.quad(sx, durY, Math.max(1.0, armorSq * dur), durH, durColor);
                  }
               }
            }
         }
      }
   }

   private void drawRoundedRect(HudRenderer renderer, double x, double y, double w, double h, double r, Color color) {
      if (r <= 0.0) {
         renderer.quad(x, y, w, h, color);
      } else {
         renderer.quad(x + r, y, w - r * 2.0, r, color);
         renderer.quad(x, y + r, w, h - r * 2.0, color);
         renderer.quad(x + r, y + h - r, w - r * 2.0, r, color);
         this.drawCornerArc(renderer, x + r, y + r, r, Math.PI, color);
         this.drawCornerArc(renderer, x + w - r, y + r, r, Math.PI * 3.0 / 2.0, color);
         this.drawCornerArc(renderer, x + w - r, y + h - r, r, 0.0, color);
         this.drawCornerArc(renderer, x + r, y + h - r, r, Math.PI / 2, color);
      }
   }

   private void drawRoundedBorder(HudRenderer renderer, double x, double y, double w, double h, double r, Color color) {
      if (r <= 0.0) {
         renderer.quad(x, y, w, 1.0, color);
         renderer.quad(x, y + h - 1.0, w, 1.0, color);
         renderer.quad(x, y + 1.0, 1.0, h - 2.0, color);
         renderer.quad(x + w - 1.0, y + 1.0, 1.0, h - 2.0, color);
      } else {
         renderer.line(x + r, y, x + w - r, y, color);
         renderer.line(x + r, y + h, x + w - r, y + h, color);
         renderer.line(x, y + r, x, y + h - r, color);
         renderer.line(x + w, y + r, x + w, y + h - r, color);
         this.drawCornerArcOutline(renderer, x + r, y + r, r, Math.PI, color);
         this.drawCornerArcOutline(renderer, x + w - r, y + r, r, Math.PI * 3.0 / 2.0, color);
         this.drawCornerArcOutline(renderer, x + w - r, y + h - r, r, 0.0, color);
         this.drawCornerArcOutline(renderer, x + r, y + h - r, r, Math.PI / 2, color);
      }
   }

   private void drawCornerArc(HudRenderer renderer, double cx, double cy, double r, double startAngle, Color color) {
      int steps = Math.max(6, (int)(r * 1.5));

      for (int i = 0; i < steps; i++) {
         double a0 = startAngle + (Math.PI / 2) * i / steps;
         double a1 = startAngle + (Math.PI / 2) * (i + 1) / steps;
         renderer.triangle(cx, cy, cx + Math.cos(a0) * r, cy + Math.sin(a0) * r, cx + Math.cos(a1) * r, cy + Math.sin(a1) * r, color);
      }
   }

   private void drawCornerArcOutline(HudRenderer renderer, double cx, double cy, double r, double startAngle, Color color) {
      int steps = Math.max(6, (int)(r * 1.5));

      for (int i = 0; i < steps; i++) {
         double a0 = startAngle + (Math.PI / 2) * i / steps;
         double a1 = startAngle + (Math.PI / 2) * (i + 1) / steps;
         renderer.line(cx + Math.cos(a0) * r, cy + Math.sin(a0) * r, cx + Math.cos(a1) * r, cy + Math.sin(a1) * r, color);
      }
   }

   private Entity resolveTarget() {
      if ((Boolean)this.moduleTargets.get()) {
         Entity t = this.getModuleTarget();
         if (this.isValidTarget(t)) {
            return t;
         }
      }

      if ((Boolean)this.crosshairTarget.get() && this.isValidTarget(MeteorClient.mc.targetedEntity)) {
         return MeteorClient.mc.targetedEntity;
      } else if ((Boolean)this.lastAttackTarget.get() && this.isRecentAttackValid()) {
         return this.lastAttacked;
      } else {
         this.clearExpiredAttack();
         return null;
      }
   }

   private Entity getModuleTarget() {
      TriggerBot tb = (TriggerBot)Modules.get().get(TriggerBot.class);
      return tb != null && tb.isActive() && this.isValidTarget(tb.getFocusTarget()) ? tb.getFocusTarget() : null;
   }

   private boolean isRecentAttackValid() {
      return this.lastAttacked == null
         ? false
         : System.currentTimeMillis() - this.lastAttackedAt <= ((Integer)this.attackMemoryMs.get()).intValue() && this.isValidTarget(this.lastAttacked);
   }

   private void clearExpiredAttack() {
      if (this.lastAttacked != null) {
         if (System.currentTimeMillis() - this.lastAttackedAt > ((Integer)this.attackMemoryMs.get()).intValue() || !this.isValidTarget(this.lastAttacked)) {
            this.lastAttacked = null;
            this.lastAttackedAt = 0L;
         }
      }
   }

   private boolean isValidTarget(Entity entity) {
      if (entity == null || MeteorClient.mc.player == null) {
         return false;
      } else if (entity == MeteorClient.mc.player || entity.isRemoved()) {
         return false;
      } else {
         return entity instanceof LivingEntity le ? le.isAlive() : false;
      }
   }

   private ItemStack getArmorSlot(LivingEntity entity, int i) {
      List<ItemStack> raw = new ArrayList<>();

      for (ItemStack s : EntityEquipment.armorItems(entity)) {
         raw.add(s);
      }

      int idx = 3 - i;
      return idx < raw.size() ? raw.get(idx) : ItemStack.EMPTY;
   }

   private Color getMaterialColor(ItemStack stack) {
      Item item = stack.getItem();
      String path = Registries.ITEM.getId(item).getPath();
      if (path.startsWith("diamond_")) return MAT_DIAMOND;
      if (path.startsWith("netherite_")) return MAT_NETHERITE;
      if (path.startsWith("iron_")) return MAT_IRON;
      if (path.startsWith("golden_")) return MAT_GOLD;
      if (path.startsWith("chainmail_")) return MAT_CHAIN;
      return path.startsWith("leather_") ? MAT_LEATHER : FG_MUTE;
   }

   private double getScale() {
      return this.customScale.get() ? (Double)this.scale.get() : Hud.get().getTextScale();
   }

   private static Color c(int argb) {
      return new Color(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >> 24 & 0xFF);
   }

   private static Color withAlpha(Color base, int a) {
      return new Color(base.r, base.g, base.b, a);
   }
}
