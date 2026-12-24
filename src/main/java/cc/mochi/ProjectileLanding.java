package cc.mochi;

import java.util.List;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;

public record ProjectileLanding(BlockHitResult landing, List<Vec3d> path, int initialAge) {
   public List getPath2() {
      return getPath(this);
   }

   public static List<Vec3d> getPath(ProjectileLanding projectileLanding) {
      return projectileLanding.path;
   }

   public BlockHitResult getLanding() {
      return this.landing;
   }

   public int getInitialAge() {
      return this.initialAge;
   }
}
