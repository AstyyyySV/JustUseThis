package cc.jtu.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Follows the ender pearl your target threw and says where it will land. */
public final class PearlHunter {
   private static final MinecraftClient mc = MinecraftClient.getInstance();

   private int pearlId = -1;
   private int targetId = -1;
   private Vec3d spot;
   private long expires;

   /** The landing point while it is still worth going there, otherwise null. */
   public Vec3d landing(LivingEntity target) {
      long now = CombatTracker.tick();
      if (target.getId() != targetId) {
         targetId = target.getId();
         pearlId = -1;
         spot = null;
      }
      for (Entity entity : mc.world.getEntities()) {
         // A pearl that shows up next to them is theirs.
         if (entity instanceof EnderPearlEntity pearl && pearl.getId() != pearlId && pearl.age < 6
               && pearl.squaredDistanceTo(target.getEyePos()) < 25.0) {
            pearlId = pearl.getId();
            spot = simulate(pearl);
            expires = now + 80;
         }
      }
      return spot != null && now < expires ? spot : null;
   }

   private static Vec3d simulate(EnderPearlEntity pearl) {
      Vec3d position = pearl.getEntityPos();
      Vec3d velocity = pearl.getVelocity();
      for (int tick = 0; tick < 100; tick++) {
         Vec3d next = position.add(velocity);
         var hit = mc.world.raycast(new RaycastContext(position, next, RaycastContext.ShapeType.COLLIDER,
               RaycastContext.FluidHandling.NONE, pearl));
         if (hit.getType() != HitResult.Type.MISS) return hit.getPos();
         position = next;
         velocity = velocity.multiply(0.99).subtract(0.0, 0.03, 0.0);
      }
      return null;
   }
}
