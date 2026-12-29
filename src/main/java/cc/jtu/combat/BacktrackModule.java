package cc.jtu.combat;

import cc.jtu.BooleanSetting;
import cc.jtu.ChoiceSetting;
import cc.jtu.ColorSetting;
import cc.jtu.DoubleSetting;
import cc.jtu.Module;
import cc.jtu.ModuleCategory;
import cc.jtu.Render3D;
import cc.jtu.event.impl.player.TickEvent;
import cc.jtu.event.impl.render.Render2DEvent;
import cc.jtu.event.impl.render.Render3DEvent;
import cc.jtu.event.impl.world.WorldChangeEvent;
import java.util.concurrent.ConcurrentLinkedQueue;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityPositionS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityPositionSyncS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityS2CPacket;
import net.minecraft.util.math.Box;

/** Holds back your opponent's movement for a moment so you can still hit where they were. Singleplayer or a server with only NPCs. */
public final class BacktrackModule extends Module {
   private static volatile BacktrackModule instance;

   private final ChoiceSetting targets = new ChoiceSetting("Targets", "Players + Mobs", "Players", "Players + Mobs", "All");
   private final DoubleSetting delay = new DoubleSetting("Delay (ms)", 50.0, 1000.0, 200.0, 10.0);
   private final DoubleSetting range = new DoubleSetting("Range", 2.0, 10.0, 6.0, 0.5);
   private final DoubleSetting maxReal = new DoubleSetting("Max Real Distance", 3.0, 8.0, 5.5, 0.1);
   private final BooleanSetting smart = new BooleanSetting("Smart Release", true);
   private final BooleanSetting onlyWeapon = new BooleanSetting("Only Weapon", false);
   private final BooleanSetting showReal = new BooleanSetting("Show Real Position", true);
   private final ColorSetting color = new ColorSetting("Box Color", 0x8B6CFF);

   private record Held(Packet<?> packet, long at) {}

   private final ConcurrentLinkedQueue<Held> held = new ConcurrentLinkedQueue<>();
   private volatile LivingEntity target;

   public BacktrackModule() {
      super("Backtrack", "Delays opponent movement to extend your hits.", ModuleCategory.COMBAT);
      addSettings(targets, delay, range, maxReal, smart, onlyWeapon, showReal, color);
      instance = this;
   }

   /** Called for every incoming packet, on the network thread. True keeps it for later. */
   public static boolean capture(Packet<?> packet) {
      BacktrackModule module = instance;
      return module != null && module.isEnabled() && module.hold(packet);
   }

   private boolean hold(Packet<?> packet) {
      LivingEntity current = this.target;
      if (current == null || mc.world == null || !Access.allowed()) return false;
      boolean matches = packet instanceof EntityS2CPacket move && move.getEntity(mc.world) == current
            || packet instanceof EntityPositionSyncS2CPacket sync && sync.id() == current.getId()
            || packet instanceof EntityPositionS2CPacket position && position.entityId() == current.getId();
      if (!matches) return false;
      this.held.add(new Held(packet, System.currentTimeMillis()));
      return true;
   }

   /** Applies the held packets older than the given age, in order. */
   @SuppressWarnings("unchecked")
   private void release(long age) {
      long limit = System.currentTimeMillis() - age;
      Held next;
      while ((next = this.held.peek()) != null && next.at() <= limit) {
         this.held.poll();
         if (mc.getNetworkHandler() != null) ((Packet<ClientPlayPacketListener>) next.packet()).apply(mc.getNetworkHandler());
      }
   }

   private void drop() {
      this.target = null;
      release(0L);
   }

   /** Where the server really has the target (we are the server in singleplayer). */
   private Entity real(Entity entity) {
      if (mc.getServer() == null || mc.world == null) return null;
      var world = mc.getServer().getWorld(mc.world.getRegistryKey());
      return world == null ? null : world.getEntityById(entity.getId());
   }

   @EventHandler
   private void onTick(TickEvent event) {
      if (!Combat.ready() || onlyWeapon.isOn() && !Combat.weapon(mc.player.getMainHandStack())) {
         drop();
         return;
      }
      LivingEntity best = null;
      double bestDistance = range.getValue();
      for (Entity entity : mc.world.getEntities()) {
         if (entity instanceof LivingEntity living && Combat.valid(living, targets.getSelected(), true, false)
               && Combat.reach(living) <= bestDistance) {
            bestDistance = Combat.reach(living);
            best = living;
         }
      }
      if (best != this.target) {
         drop();
         this.target = best;
         return;
      }
      if (best == null) return;
      Entity server = real(best);
      if (server != null) {
         double actual = Combat.reach(server);
         // Nothing to gain once they are really closer than what we see.
         if (actual > maxReal.getValue() || smart.isOn() && actual + 0.6 < Combat.reach(best)) {
            release(0L);
            return;
         }
      }
      release((long) delay.getValue());
   }

   @EventHandler
   private void onRender2D(Render2DEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      // Releasing every frame keeps the delayed movement smooth.
      if (this.target != null) release((long) delay.getValue());
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      LivingEntity current = this.target;
      if (!showReal.isOn() || current == null) return;
      Entity server = real(current);
      if (server == null) return;
      Box box = current.getBoundingBox().offset(server.getX() - current.getX(), server.getY() - current.getY(), server.getZ() - current.getZ());
      int rgb = color.getRgb() & 0xFFFFFF;
      Render3D.updateStateForBox2(box, 0x30000000 | rgb, true);
      Render3D.updateStateForBox(box, Render3D.computeFloat(1.5F), 0xFF000000 | rgb, true);
   }

   @EventHandler
   private void onWorldChange(WorldChangeEvent event) {
      if (!cc.jtu.combat.Access.allowed()) return;
      this.target = null;
      this.held.clear();
   }

   @Override
   public void onDisable() {
      drop();
   }
}
