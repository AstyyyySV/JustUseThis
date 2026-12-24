package cc.mochi;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class TrajectoryPlanner {
   public static TrajectoryResult computeTrajectoryResultForClientPlayerEntity(ClientPlayerEntity clientPlayerEntity, World world, int intValue) {
      return clientPlayerEntity == null ? new TrajectoryResult(List.of(), null) : computeTrajectoryResultForClientPlayerEntity2(clientPlayerEntity, world, intValue, clientPlayerEntity.getPitch(), clientPlayerEntity.getYaw());
   }

   public static TrajectoryResult computeTrajectoryResultForClientPlayerEntity2(ClientPlayerEntity clientPlayerEntity, World world, int intValue, float floatValue, float floatValue2) {
      if (clientPlayerEntity != null && world != null && intValue > 0) {
         ProjectilePath projectilePath = ProjectileSimulator.computeProjectileSimulatorForWorld(world, clientPlayerEntity, floatValue2, floatValue, ProjectileLaunchMath.createVec3d(clientPlayerEntity), null).computeProjectilePath(intValue);
         ArrayList arrayList = new ArrayList(projectilePath.getSegments22().size() + 1);
         arrayList.add(projectilePath.getStart2());

         for (ProjectileSegment projectileSegment : (java.lang.Iterable<ProjectileSegment>)(java.lang.Iterable<?>)(projectilePath.getSegments22())) {
            arrayList.add(projectileSegment.computeVec3d());
         }

         return new TrajectoryResult(List.copyOf(arrayList), projectilePath.computeHitResult());
      } else {
         return new TrajectoryResult(List.of(), null);
      }
   }

   private TrajectoryPlanner() {
   }

   public static Vec3d multiply(Vec3d vec3d, boolean booleanValue) {
      return vec3d.add(0.0, ((-0.03)), 0.0).multiply((double)(booleanValue ? 0.8F : 0.99F));
   }
}
