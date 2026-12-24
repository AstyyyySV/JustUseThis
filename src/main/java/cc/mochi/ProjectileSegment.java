package cc.mochi;

import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;

public record ProjectileSegment(int age, Vec3d from, Vec3d sweepEnd, Vec3d velocity, float tolerance, HitResult hit, boolean leftOwner) {
   public Vec3d getSweepEnd2() {
      return getSweepEnd(this);
   }

   public boolean getLeftOwner() {
      return this.leftOwner;
   }

   public Vec3d getVelocity2() {
      return getVelocity(this);
   }

   public float getTolerance2() {
      return getTolerance(this);
   }

   public static Vec3d getSweepEnd(ProjectileSegment projectileSegment) {
      return projectileSegment.sweepEnd;
   }

   public Vec3d computeVec3d() {
      if (this.hit != null) {
         return this.hit.getPos();
      } else {
         return getFrom(this).add(this.velocity);
      }
   }

   public static Vec3d getFrom(ProjectileSegment projectileSegment) {
      return projectileSegment.from;
   }

   public int getAge() {
      return this.age;
   }

   public static float getTolerance(ProjectileSegment projectileSegment) {
      return projectileSegment.tolerance;
   }

   public boolean checkCondition() {
      return (this.hit != null);
   }

   public static Vec3d getVelocity(ProjectileSegment projectileSegment) {
      return projectileSegment.velocity;
   }

   public HitResult getHit() {
      return this.hit;
   }

   public Vec3d getFrom2() {
      return this.from;
   }
}
