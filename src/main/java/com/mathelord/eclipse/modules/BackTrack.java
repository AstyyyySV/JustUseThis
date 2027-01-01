package com.mathelord.eclipse.modules;

import com.mathelord.eclipse.combat.Access;
import com.mathelord.eclipse.EclipseAddon;
import com.mathelord.eclipse.network.ConnectionLag;
import java.util.Set;
import meteordevelopment.meteorclient.events.packets.PacketEvent.Send;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.EnumSetting.Builder;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.Hand;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket.Handler;

public class BackTrack extends Module {
   private static final long HIT_GRACE_MS = 500L;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgTarget = this.settings.createGroup("Target");
   private final Setting<BackTrack.Mode> mode = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("mode"))
                  .description("Modifies your connection in a way that allows you to hit players at their previous positions, when it is advantageous to you."))
               .defaultValue(BackTrack.Mode.LagBased))
            .build()
      );
   private final Setting<Integer> latency = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("latency"))
                     .description("The amount of lag added to your connection at advantageous moments."))
                  .defaultValue(200))
               .range(0, 2500)
               .sliderRange(0, 2500)
               .visible(() -> this.mode.get() == BackTrack.Mode.LagBased))
            .build()
      );
   private final Setting<Boolean> renderServerPos = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("render-server-pos"))
                     .description("Renders the opponent's last known server side position, while your connection is being controlled by the module."))
                  .defaultValue(true))
               .visible(() -> this.mode.get() == BackTrack.Mode.LagBased))
            .build()
      );
   private final Setting<SettingColor> color = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                     .name("color"))
                  .description("What color to shade the opponent's \"shadow\" with."))
               .defaultValue(new SettingColor(255, 40, 40, 80))
               .visible(() -> this.mode.get() == BackTrack.Mode.LagBased && (Boolean)this.renderServerPos.get()))
            .build()
      );
   private final Setting<Double> range = this.sgTarget
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("range"))
               .description("Only backtrack a target you hit within this range."))
            .defaultValue(5.0)
            .range(1.0, 12.0)
            .sliderRange(2.0, 8.0)
            .build()
      );
   private final Setting<Set<EntityType<?>>> entities = this.sgTarget
      .add(
         ((meteordevelopment.meteorclient.settings.EntityTypeListSetting.Builder)((meteordevelopment.meteorclient.settings.EntityTypeListSetting.Builder)new meteordevelopment.meteorclient.settings.EntityTypeListSetting.Builder()
                  .name("entities"))
               .description("Which entity types BackTrack is allowed to control."))
            .defaultValue(new EntityType[]{EntityType.PLAYER})
            .onlyAttackable()
            .build()
      );
   private final Setting<Boolean> ignoreFriends = this.sgTarget
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("ignore-friends"))
                  .description("Never backtrack players on the Meteor friends list."))
               .defaultValue(true))
            .build()
      );
   private boolean controlling;
   private int targetId = -1;
   private long controlUntilMs;

   public BackTrack() {
      super(
         EclipseAddon.ECLIPSE_CATEGORY,
         "back-track",
         "Hit players at their previous positions by lagging your connection while fighting them.",
         new String[]{"backtrack", "lag-based"}
      );
   }

   public void onDeactivate() {
      this.stopControlling();
   }

   @EventHandler
   private void onPacketSend(Send event) {
      if (!Access.allowed()) { return; }
      if (this.mode.get() == BackTrack.Mode.LagBased && (Integer)this.latency.get() > 0) {
         if (this.mc.player != null && this.mc.world != null) {
            if (event.packet instanceof PlayerInteractEntityC2SPacket interact) {
               if (this.isAttack(interact)) {
                  Entity attacked = this.mc.crosshairTarget instanceof EntityHitResult hit ? hit.getEntity() : null;
                  if (attacked != null && this.isCandidate(attacked)) {
                     this.targetId = attacked.getId();
                     this.controlUntilMs = System.currentTimeMillis() + ((Integer)this.latency.get()).intValue() + 500L;
                     this.controlling = true;
                     this.requestLag();
                  }
               }
            }
         }
      }
   }

   @EventHandler
   private void onTickPre(Pre event) {
      if (!Access.allowed()) { if (this.isActive()) { this.warning("Blocked: only your own world, as OP, or a server without other players."); this.toggle(); } return; }
      if (this.controlling) {
         if (this.mc.player != null
            && this.mc.world != null
            && this.mc.getNetworkHandler() != null
            && System.currentTimeMillis() < this.controlUntilMs
            && this.targetStillPresent()) {
            this.requestLag();
         } else {
            this.stopControlling();
         }
      }
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (!Access.allowed()) { return; }
      if (this.controlling && (Boolean)this.renderServerPos.get() && this.mode.get() == BackTrack.Mode.LagBased) {
         if (this.mc.world != null && this.targetId >= 0) {
            Entity offset = this.mc.world.getEntityById(this.targetId);
            if (offset instanceof Entity) {
               Vec3d offsetx = ConnectionLag.get().heldDisplacement(this.targetId);
               if (offsetx.x == 0.0 && offsetx.y == 0.0 && offsetx.z == 0.0) {
                  return;
               }

               Vec3d lerped = offset.getLerpedPos(event.tickDelta);
               Box box = offset.getBoundingBox()
                  .offset(lerped.x - offset.getX(), lerped.y - offset.getY(), lerped.z - offset.getZ())
                  .offset(offsetx.x, offsetx.y, offsetx.z);
               SettingColor side = (SettingColor)this.color.get();
               Color line = new Color(side.r, side.g, side.b, Math.min(255, side.a + 80));
               event.renderer.box(box, line, side, ShapeMode.Both, 0);
               return;
            }
         }
      }
   }

   private void requestLag() {
      ConnectionLag.get().request(this, (Integer)this.latency.get(), ((Integer)this.latency.get()).intValue() + 500L);
   }

   private void stopControlling() {
      this.controlling = false;
      this.targetId = -1;
      this.controlUntilMs = 0L;
      ConnectionLag.get().release(this);
   }

   private boolean isAttack(PlayerInteractEntityC2SPacket packet) {
      final boolean[] attack = new boolean[]{false};
      packet.handle(new Handler() {
         public void interact(Hand hand) {
         }

         public void interactAt(Hand hand, Vec3d pos) {
         }

         public void attack() {
            attack[0] = true;
         }
      });
      return attack[0];
   }

   private boolean isCandidate(Entity entity) {
      if (this.mc.player != null && entity instanceof LivingEntity living) {
         if (entity != this.mc.player && !entity.isRemoved() && living.isAlive()) {
            if (!((Set)this.entities.get()).contains(entity.getType())) {
               return false;
            } else {
               return entity instanceof PlayerEntity player && this.ignoreFriends.get() && Friends.get().isFriend(player)
                  ? false
                  : this.mc.player.squaredDistanceTo(entity) <= (Double)this.range.get() * (Double)this.range.get();
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean targetStillPresent() {
      return this.targetId >= 0 && this.mc.world.getEntityById(this.targetId) instanceof LivingEntity living && !living.isRemoved() && living.isAlive();
   }

   private static enum Mode {
      LagBased;
   }
}
