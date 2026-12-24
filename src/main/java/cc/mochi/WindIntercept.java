package cc.mochi;

import net.minecraft.util.math.Vec3d;

public record WindIntercept(int age, Vec3d point, Vec3d windPos) {
   public static Vec3d getWindPos(WindIntercept windIntercept) {
      return windIntercept.windPos;
   }

   public static int getAge(WindIntercept windIntercept) {
      return windIntercept.age;
   }

   public Vec3d getWindPos2() {
      return getWindPos(this);
   }

   public Vec3d getPoint() {
      return this.point;
   }

   public int getAge2() {
      return getAge(this);
   }
}
