package cc.mochi;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.PoweredRailBlock;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Direction.AxisDirection;
import net.minecraft.util.math.Direction.Type;
import net.minecraft.world.RaycastContext.FluidHandling;

public class RedstoneCartAccess {
   public static BooleanProperty getPOWERED() {
      return PoweredRailBlock.POWERED;
   }

   public static double getMaxX(Box box) {
      return box.maxX;
   }

   public static FluidHandling getNONE() {
      return FluidHandling.NONE;
   }

   public static double getZ(Vec3d vec3d) {
      return vec3d.z;
   }

   public static double getX(Vec3d vec3d) {
      return vec3d.x;
   }

   public static Input getInput(ClientPlayerEntity clientPlayerEntity) {
      return clientPlayerEntity.input;
   }

   public static AxisDirection getPOSITIVE() {
      return AxisDirection.POSITIVE;
   }

   public static double getY(Vec3d vec3d) {
      return vec3d.y;
   }

   public static double getMinY(Box box) {
      return box.minY;
   }

   public static Vec3d getZERO() {
      return Vec3d.ZERO;
   }

   public static Type getHORIZONTAL() {
      return Type.HORIZONTAL;
   }

   public static net.minecraft.util.hit.HitResult.Type getBLOCK() {
      return net.minecraft.util.hit.HitResult.Type.BLOCK;
   }

   public static double getMinZ(Box box) {
      return box.minZ;
   }

   public static double getLastZ(Entity entity) {
      return entity.lastZ;
   }

   public static Block getPOWERED_RAIL() {
      return Blocks.POWERED_RAIL;
   }

   public static double getLastY(Entity entity) {
      return entity.lastY;
   }

   public static double getLastX(Entity entity) {
      return entity.lastX;
   }

   public static PlayerInput getPlayerInput(Input input) {
      return input.playerInput;
   }

}
