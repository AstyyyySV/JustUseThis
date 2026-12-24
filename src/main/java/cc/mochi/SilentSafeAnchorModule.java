package cc.mochi;

import cc.mochi.event.impl.player.MovementSendEvent;
import cc.mochi.mixin.ClientPlayerInteractionManagerMixin;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResult.Success;
import net.minecraft.util.ActionResult.SwingSource;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public class SilentSafeAnchorModule extends AnchorModule {
   private AnchorPlacementCandidate anchorPlacementCandidate;

   private final DoubleSetting cooldownMsSetting;
   private float floatState;

   private final DoubleSetting rotationSpeedSetting;

   private Vec3d vec3d2;
   private long longState;
   private AnchorActionState anchorActionState;

   private final BooleanSetting silentSwapSetting;

   private final BooleanSetting glowstoneShieldSetting;

   private final DoubleSetting shieldDelayMsSetting;

   private float floatState2;
   private long longState2;
   private boolean booleanState2;
   private boolean booleanState3;

   private final DoubleSetting shieldTimeoutMsSetting;
   private long deadlineMillis;

   private AnchorPlacementCandidate computeAnchorPlacementCandidateForBlockPos(BlockPos blockPos3, Vec3d vec3d3, double doubleValue) {
      if (!this.testBlockPos3(blockPos3)) {
         return null;
      } else {
         BlockState blockState = CombatPlayerAccess.getWorld(mc).getBlockState(blockPos3);
         if (blockState.isOf(CombatPlayerAccess.getGLOWSTONE())) {
            Vec3d vec3d4 = this.computeVec3dForBlockPos2(blockPos3);

            return new AnchorPlacementCandidate(blockPos3, null, vec3d4, true, doubleValue - (0.5));
         } else {
            BlockFaceCandidate blockFaceCandidate = this.computeBlockFaceCandidateForBlockPos(blockPos3, vec3d3);
            if (blockFaceCandidate == null) {
               return null;
            } else {
               BlockHitResult blockHitResult = this.computeBlockHitResultForBlockPos(blockFaceCandidate.getBlock2(), blockFaceCandidate.getSide2());
               Vec3d point2 = blockFaceCandidate.getPoint2();

               return new AnchorPlacementCandidate(blockPos3, blockHitResult, point2, false, doubleValue + blockFaceCandidate.getScore());
            }
         }
      }
   }

   private void updateStateForRunnable(int intState22, Runnable runnable) {
      if (InventoryUtils.computeInt() == intState22) {
         ThreadLocalRandom.current().nextInt(17);

         runnable.run();
      } else if (!CombatTickBudget.checkCondition2()) {
      } else {
         this.updateState13(intState22);
         long currentTick22 = ActionSchedulers.getCurrentTick22();
         ClientPlayerEntity player = CombatPlayerAccess.getPlayer(mc);
         setLongState(this, currentTick22);
         ActionSchedulers.schedule2(this, () -> this.updateStateForClientPlayerEntity(player, currentTick22, intState22, runnable), () -> this.setLongState32());
      }
   }

   public static BooleanSetting getSilentSwapSetting(SilentSafeAnchorModule silentSafeAnchorModule) {
      return silentSafeAnchorModule.silentSwapSetting;
   }

   public static DoubleSetting getRotationSpeedSetting(SilentSafeAnchorModule silentSafeAnchorModule) {
      return silentSafeAnchorModule.rotationSpeedSetting;
   }

   public static void setLongState(SilentSafeAnchorModule silentSafeAnchorModule, long longState3) {
      silentSafeAnchorModule.longState = longState3;
   }

   private boolean testVec3d(Vec3d vec3d3, Vec3d vec3d4, BlockPos blockPos3) {
      double[] doubleArray = new double[3];

      doubleArray[0] = CombatPlayerAccess.getX(vec3d3);

      doubleArray[1] = vec3d3.y;
      doubleArray[2] = CombatPlayerAccess.getZ(vec3d3);
      double[] doubleArray2 = doubleArray;

      doubleArray = new double[]{vec3d4.x - vec3d3.x, vec3d4.y - CombatPlayerAccess.getY(vec3d3), 0.0};

      doubleArray[2] = CombatPlayerAccess.getZ(vec3d4) - vec3d3.z;
      double[] doubleArray3 = doubleArray;
      doubleArray = new double[3];

      doubleArray[0] = (double)blockPos3.getX();
      doubleArray[1] = (double)blockPos3.getY();

      doubleArray[2] = (double)blockPos3.getZ();
      double[] doubleArray4 = doubleArray;
      doubleArray = new double[3];
      double x = (double)blockPos3.getX();

      doubleArray[0] = x + (1.0);
      doubleArray[1] = (double)blockPos3.getY() + 1.0;
      double z = (double)blockPos3.getZ();

      doubleArray[2] = z + (1.0);
      double[] doubleArray5 = doubleArray;
      double doubleValue = 0.0;
      double doubleValue2 = 1.0;
      int intValue = 0;

      while (true) {
         double doubleValue3 = Math.abs(doubleArray3[intValue]);

         if (doubleValue3 < (1.0E-7)) {
            if (doubleArray2[intValue] < doubleArray4[intValue] - 1.0E-6) {
               break;
            }

            if (doubleArray2[intValue] > doubleArray5[intValue] + 1.0E-6) {
               break;
            }
         } else {
            ThreadLocalRandom.current().nextInt(14);
            double doubleValue5 = (doubleArray4[intValue] - doubleArray2[intValue]) / doubleArray3[intValue];
            double doubleValue6 = (doubleArray5[intValue] - doubleArray2[intValue]) / doubleArray3[intValue];
            if (doubleValue5 > doubleValue6) {
               double doubleValue4 = doubleValue5;
               doubleValue5 = doubleValue6;
               doubleValue6 = doubleValue4;
            }

            doubleValue = Math.max(doubleValue, doubleValue5);
            doubleValue2 = Math.min(doubleValue2, doubleValue6);
            if (doubleValue > doubleValue2 + 1.0E-6) {
               return false;
            }
         }

         if (++intValue >= 3) {
            if (doubleValue2 >= ((-1.0E-6))) {
               ThreadLocalRandom.current().nextInt(13);

               if (doubleValue <= (1.000001)) {
                  return true;
               }
            } else {
               ThreadLocalRandom.current().nextInt(15);
            }

            return false;
         }
      }

      return false;
   }

   public static Vec3d getVec3d22(SilentSafeAnchorModule silentSafeAnchorModule) {
      return silentSafeAnchorModule.vec3d2;
   }

   private boolean checkCondition7(long longValue) {
      byte byteValue;
      if (System.currentTimeMillis() - Math.max(this.longState2, getDeadlineMillis(this)) > longValue) {
         byteValue = 1;

         ThreadLocalRandom.current().nextInt(5);
      } else {
         byteValue = 0;
      }

      return (byteValue != 0);
   }

   @Override
   protected boolean checkCondition3() {
      return false;
   }

   public static BooleanSetting getGlowstoneShieldSetting(SilentSafeAnchorModule silentSafeAnchorModule) {
      return silentSafeAnchorModule.glowstoneShieldSetting;
   }

   private AnchorPlacementCandidate computeAnchorPlacementCandidate() {
      if (this.blockPos2 != null && CombatPlayerAccess.getPlayer(mc) != null) {
         if (mc.world != null) {
            Vec3d eyePos = mc.player.getEyePos();
            Vec3d vec3d3 = this.computeVec3dForBlockPos2(this.blockPos2);
            double doubleValue = CombatPlayerAccess.getX(eyePos) - vec3d3.x;
            double doubleValue2 = CombatPlayerAccess.getY(eyePos) - vec3d3.y;
            double doubleValue3 = eyePos.z - CombatPlayerAccess.getZ(vec3d3);
            double doubleValue4 = doubleValue * doubleValue + doubleValue2 * doubleValue2 + doubleValue3 * doubleValue3;
            if (doubleValue4 < 1.0E-6) {
               return null;
            }

            ArrayList arrayList = new ArrayList(26);

            int intValue = -1;

            do {
               int intValue2 = -1;

               do {
                  int intValue3 = -1;

                  do {
                     if (!(intValue == 0 && intValue2 == 0 && intValue3 == 0)) {
                        BlockPos blockPos3 = this.blockPos2.add(intValue, intValue2, intValue3);
                        if (this.testBlockPos5(blockPos3) && this.testVec3d(vec3d3, eyePos, blockPos3)) {
                           double doubleValue5 = this.computeDoubleForBlockPos(blockPos3, vec3d3, eyePos, doubleValue4, doubleValue, doubleValue2, doubleValue3);
                           AnchorPlacementCandidate anchorPlacementCandidate2 = this.computeAnchorPlacementCandidateForBlockPos(blockPos3, eyePos, doubleValue5);
                           if (anchorPlacementCandidate2 != null) {
                              arrayList.add(anchorPlacementCandidate2);
                           }
                        }
                     }

                     intValue3++;
                  } while (intValue3 <= 1);

                  intValue2++;
               } while (intValue2 <= 1);

               intValue++;
            } while (intValue <= 1);

            return (AnchorPlacementCandidate)(arrayList.stream().min(Comparator.comparingDouble(objectValue -> ((AnchorPlacementCandidate)objectValue).getScore())).orElse(null));
         }

         ThreadLocalRandom.current().nextInt(3);
      }

      return null;
   }

   public static long getDeadlineMillis(SilentSafeAnchorModule silentSafeAnchorModule) {
      return silentSafeAnchorModule.deadlineMillis;
   }

   public static AnchorActionState getCHARGE() {
      return AnchorActionState.CHARGE;
   }

   private int computeIntForBlockPos(BlockPos blockPos3) {
      BlockState blockState;
      if (mc.world == null) {
         blockState = null;
      } else {
         blockState = CombatPlayerAccess.getWorld(mc).getBlockState(blockPos3);
      }

      BlockState blockState2 = blockState;
      if (blockState2 != null) {
         ThreadLocalRandom.current().nextInt(10);
         if (blockState2.isOf(Blocks.RESPAWN_ANCHOR)) {
            return (Integer)blockState2.get(CombatPlayerAccess.getCHARGES());
         }
      } else {
         ThreadLocalRandom.current().nextInt(5);
      }

      return 0;
   }

   public static void setAnchorActionState(SilentSafeAnchorModule silentSafeAnchorModule, AnchorActionState anchorActionState2) {
      silentSafeAnchorModule.anchorActionState = anchorActionState2;
   }

   private void updateState12() {
      if (this.computeIntForBlockPos(this.blockPos2) <= 0) {
         AnchorActionState charge = AnchorActionState.CHARGE;

         this.updateStateForAnchorActionState(charge, (0.0));
         this.updateState14();
      } else {
         int intState22 = this.computeInt3();
         if (intState22 >= 0) {
            if (!this.checkCondition7((1000L))) {
               ThreadLocalRandom.current().nextInt(12);

               this.updateStateForRunnable3(intState22, () -> this.updateState16());
               return;
            }

            ThreadLocalRandom.current().nextInt(15);
         }

         this.updateState4();
      }
   }

   public static void setLongState2(SilentSafeAnchorModule silentSafeAnchorModule, long longState22) {
      silentSafeAnchorModule.longState2 = longState22;
   }

   @Override
   protected boolean isSilentAimEnabled() {
      return true;
   }

   private void updateStateForAnchorActionState(AnchorActionState anchorActionState2, double doubleValue) {
      long longState22 = System.currentTimeMillis();
      setAnchorActionState(this, anchorActionState2);

      this.deadlineMillis = longState22 + (long)Math.max((0.0), doubleValue);
      setLongState2(this, longState22);
   }

   @Override
   protected void updateStateForBlockPos2(BlockPos blockPos3) {
      AnchorActionState charge;
      if (this.computeIntForBlockPos(blockPos3) <= 0) {
         ThreadLocalRandom.current().nextInt(17);
         charge = AnchorActionState.CHARGE;

         ThreadLocalRandom.current().nextInt(4);
      } else {
         charge = this.computeAnchorActionState();
      }

      this.updateStateForAnchorActionState(charge, this.fillDelayMsSetting.getValue());
      this.anchorPlacementCandidate = null;
      byte byteValue;
      if (getSilentSwapSetting(this).isOn() && mc.player != null && mc.world != null) {
         byteValue = 1;
      } else {
         byteValue = 0;

         ThreadLocalRandom.current().nextInt(14);
      }

      this.booleanState2 = (byteValue != 0);
      if (getBooleanState2(this)) {
         HotbarSwapCoordinator.updateStateForClientPlayerEntity(this, CombatPlayerAccess.getPlayer(mc), mc.world, InventoryUtils.computeInt());
      }
   }

   public static DoubleSetting getCooldownMsSetting(SilentSafeAnchorModule silentSafeAnchorModule) {
      return silentSafeAnchorModule.cooldownMsSetting;
   }

   public static AnchorActionState getAnchorActionState(SilentSafeAnchorModule silentSafeAnchorModule) {
      return silentSafeAnchorModule.anchorActionState;
   }

   public static AnchorActionState getSHIELD() {
      return AnchorActionState.SHIELD;
   }

   private void updateStateForAnchorPlacementCandidate(AnchorPlacementCandidate anchorPlacementCandidate2) {
      BlockHitTarget blockHitTarget = this.computeBlockHitTargetForAnchorPlacementCandidate(anchorPlacementCandidate2, CombatPlayerAccess.getPlayer(mc).getMainHandStack());
      if ((blockHitTarget != null)) {
         this.updateStateForBlockHitResult2(blockHitTarget.getHit2());
         this.updateStateForAnchorActionState(AnchorActionState.EXPLODE, this.explodeDelayMsSetting.getValue());
      }
   }

   private Vec3d computeVec3d2() {
      if (this.vec3d2 != null) {
         return getVec3d22(this);
      } else {
         return mc.player.getEyePos();
      }
   }

   private boolean testBlockPos3(BlockPos blockPos3) {
      Vec3d eyePos = CombatPlayerAccess.getPlayer(mc).getEyePos();
      Vec3d vec3d3 = this.computeVec3d();
      double blockInteractionRange = CombatPlayerAccess.getPlayer(mc).getBlockInteractionRange();
      if (!(eyePos.squaredDistanceTo(vec3d3) > blockInteractionRange * blockInteractionRange)) {
         if (!this.testVec3d(eyePos, vec3d3, blockPos3)) {
            BlockHitResult blockHitResult = CombatPlayerAccess.getWorld(mc).raycast(new RaycastContext(eyePos, vec3d3, CombatPlayerAccess.getOUTLINE(), FluidHandling.NONE, mc.player));
            if (blockHitResult.getType() == Type.BLOCK && blockHitResult.getBlockPos().equals(blockPos3)) {
               if (this.testBlockState(CombatPlayerAccess.getWorld(mc).getBlockState(blockPos3))) {
                  blockHitResult = CombatPlayerAccess.getWorld(mc).raycast(new RaycastContext(eyePos, vec3d3, CombatPlayerAccess.getCOLLIDER(), CombatPlayerAccess.getNONE(), CombatPlayerAccess.getPlayer(mc)));
               }
            }

            if (blockHitResult.getType() == Type.BLOCK) {
               if (blockHitResult.getBlockPos().equals(this.blockPos2)) {
                  return true;
               }
            }

            return false;
         }
      }

      return false;
   }

   private void updateState13(int intState22) {
      InventoryUtils.updateState3(intState22);
      ((ClientPlayerInteractionManagerMixin.ClientPlayerInteractionManagerAccessor)CombatPlayerAccess.getInteractionManager(mc)).mochi$syncSelectedSlot();
      CombatTickBudget.setBooleanState222();
      CombatTickBudget.updateIntState();
      this.intState2 = intState22;
      if (this.booleanState2) {
         ThreadLocalRandom.current().nextInt(17);

         HotbarSwapCoordinator.updateState3(this, intState22);
      }
   }

   private BlockHitTarget computeBlockHitTargetForAnchorPlacementCandidate(AnchorPlacementCandidate anchorPlacementCandidate2, ItemStack itemStack) {
      ClientPlayerEntity player4 = CombatPlayerAccess.getPlayer(mc);
      BlockHitTarget blockHitTarget = InteractionActions.computeBlockHitTargetForWorld(CombatPlayerAccess.getWorld(mc), player4, this.computeVec3d2(), player4.getYaw(), player4.getPitch(), itemStack);
      if (blockHitTarget != null) {
         if (blockHitTarget.getCell().equals(anchorPlacementCandidate2.getCell2())) {
            return blockHitTarget;
         }
      }

      return null;
   }

   private void updateStateForRunnable2(Runnable runnable) {
      BlockHitResult blockHitResult = this.computeBlockHitResult2();
      if ((blockHitResult != null)) {
         this.updateStateForBlockHitResult2(blockHitResult);
         runnable.run();
      }
   }

   private static boolean testClientPlayerEntity(ClientPlayerEntity clientPlayerEntity, Entity entity) {
      if (entity != clientPlayerEntity) {
         if (!entity.isSpectator()) {
            if (entity.canHit()) {
               return true;
            }
         }
      }

      return false;
   }

   public static AnchorActionState getNONE() {
      return AnchorActionState.NONE;
   }

   public static DoubleSetting getShieldTimeoutMsSetting(SilentSafeAnchorModule silentSafeAnchorModule) {
      return silentSafeAnchorModule.shieldTimeoutMsSetting;
   }

   @Override
   protected RotationProfile computeRotationProfile() {
      RotationProfile rotationProfile = RotationProfile.createRotationProfile().withMaxRotationSpeed(getRotationSpeedSetting(this).getValue());

      rotationProfile = rotationProfile.computeRotationProfile10((1.0));

      rotationProfile = rotationProfile.withSilentAim(true).computeRotationProfile7(true).computeRotationProfile8(true);

      rotationProfile = rotationProfile.computeRotationProfile4((0.0)).computeRotationProfile3(0.0);

      return rotationProfile.computeRotationProfile9((0L));
   }

   @Override
   protected int computeInt2() {
      return MathHelper.ceil(getCooldownMsSetting(this).getValue() / 50.0);
   }

   private void updateState14() {
      if (this.computeIntForBlockPos(this.blockPos2) > 0) {
         ThreadLocalRandom.current().nextInt(16);
         this.updateStateForAnchorActionState(this.computeAnchorActionState(), this.computeDouble2());
         if (getAnchorActionState(this) == AnchorActionState.SHIELD) {
            this.updateState15();
         } else {
            this.updateState12();
         }
      } else {
         int intState22 = this.computeIntForItem(Items.GLOWSTONE);
         if (intState22 >= 0) {
            if (!this.checkCondition7(1000L)) {
               this.updateStateForRunnable3(intState22, () -> this.updateState17());
               return;
            }
         }

         this.updateState4();
      }
   }

   public SilentSafeAnchorModule() {
      super("Silent Safe Anchor", "Charges, shields and explodes your anchors on a silent look", 0.0);

      this.rotationSpeedSetting = new DoubleSetting("Rotation Speed", (180.0), (3600.0), (1800.0), (30.0));

      this.glowstoneShieldSetting = new BooleanSetting("Glowstone Shield", true);

      this.shieldDelayMsSetting = new DoubleSetting("Shield Delay (ms)", 0.0, (500.0), (0.0), 1.0);

      this.shieldTimeoutMsSetting = new DoubleSetting("Shield Timeout (ms)", 50.0, (1000.0), 300.0, 10.0);

      this.cooldownMsSetting = new DoubleSetting("Cooldown (ms)", (0.0), 1000.0, (0.0), (10.0));
      this.silentSwapSetting = new BooleanSetting("Silent Swap", true);
      this.anchorActionState = AnchorActionState.NONE;
      this.anchorPlacementCandidate = null;

      this.longState = Long.MIN_VALUE;

      Setting[] settingArray = new Setting[]{this.rotationSpeedSetting, null, null, null, null, null};

      settingArray[1] = this.glowstoneShieldSetting;

      settingArray[2] = this.shieldDelayMsSetting;

      settingArray[3] = this.shieldTimeoutMsSetting;
      settingArray[4] = this.cooldownMsSetting;

      settingArray[5] = this.silentSwapSetting;
      this.addSettings(settingArray);
      this.shieldDelayMsSetting.setVisibility(() -> this.glowstoneShieldSetting.isOn());
      this.shieldTimeoutMsSetting.setVisibility(() -> this.glowstoneShieldSetting.isOn());
   }

   private double computeDouble2() {
      if (getGlowstoneShieldSetting(this).isOn()) {
         return this.shieldDelayMsSetting.getValue();
      } else {
         return this.explodeDelayMsSetting.getValue();
      }
   }

   private double computeDoubleForBlockPos(BlockPos blockPos3, Vec3d vec3d3, Vec3d vec3d4, double doubleValue, double doubleValue2, double doubleValue3, double doubleValue4) {
      Vec3d vec3d5 = this.computeVec3dForBlockPos2(blockPos3);
      double doubleValue5 = CombatPlayerAccess.getX(vec3d5) - CombatPlayerAccess.getX(vec3d3);
      double doubleValue6 = CombatPlayerAccess.getY(vec3d5) - CombatPlayerAccess.getY(vec3d3);
      double doubleValue7 = CombatPlayerAccess.getZ(vec3d5) - vec3d3.z;

      double doubleValue8 = Math.max(0.0, Math.min((1.0), (doubleValue5 * doubleValue2 + doubleValue6 * doubleValue3 + doubleValue7 * doubleValue4) / doubleValue));
      double doubleValue9 = vec3d3.x + doubleValue2 * doubleValue8;
      double doubleValue10 = vec3d3.y + doubleValue3 * doubleValue8;
      double doubleValue11 = CombatPlayerAccess.getZ(vec3d3) + doubleValue4 * doubleValue8;
      double doubleValue12 = vec3d5.squaredDistanceTo(new Vec3d(doubleValue9, doubleValue10, doubleValue11));
      byte byteValue;
      if (blockPos3.getX() == this.blockPos2.getX()) {
         byteValue = 0;
      } else {
         byteValue = 1;
      }

      byte byteValue2;
      if (blockPos3.getY() == this.blockPos2.getY()) {
         ThreadLocalRandom.current().nextInt(13);
         byteValue2 = 0;
      } else {
         byteValue2 = 1;
      }

      byteValue += byteValue2;
      byte byteValue3;
      if (blockPos3.getZ() == this.blockPos2.getZ()) {
         byteValue3 = 0;
      } else {
         ThreadLocalRandom.current().nextInt(15);
         byteValue3 = 1;
      }

      int intValue = byteValue + byteValue3;
      double doubleValue13 = doubleValue12 * 100.0;

      double doubleValue14 = doubleValue13 + ((1.0) - doubleValue8) * 6.0;
      double intValue2 = (double)intValue;

      return doubleValue14 - intValue2 * (0.35) + vec3d4.squaredDistanceTo(vec3d5) * 0.01;
   }

   private boolean testBlockPos4(BlockPos blockPos3, BlockPos blockPos4) {
      int intValue = 0;
      byte byteValue = 0;
      Iterator iterator = CombatPlayerAccess.getHORIZONTAL().iterator();

      while (iterator.hasNext()) {
         BlockPos blockPos5;
         byte byteValue2;
         label62: {
            Direction direction = (Direction)iterator.next();
            blockPos5 = blockPos4.offset(direction);
            BlockState blockState = mc.world.getBlockState(blockPos5);
            BlockState blockState2 = CombatPlayerAccess.getWorld(mc).getBlockState(blockPos5.up());
            if (blockState.isReplaceable()) {
               byteValue2 = 11;
               ThreadLocalRandom.current().nextInt(7);
               if (!blockState.isLiquid()) {
                  if (blockState2.isReplaceable() && !blockState2.isLiquid()) {
                     byteValue2 = 1;
                     break label62;
                  }
               }
            } else {
               byteValue2 = 14;
               ThreadLocalRandom.current().nextInt(12);
            }

            byteValue2 = 0;
         }

         byte byteValue22 = byteValue2;
         if (byteValue22 != 0) {
            intValue++;
            byteValue |= blockPos5.equals(blockPos3) ? 1 : 0;
         }
      }

      if (byteValue != 0) {
         if (intValue <= 1) {
            return true;
         }
      }

      return false;
   }

   public static AnchorActionState getEXPLODE() {
      return AnchorActionState.EXPLODE;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      HotbarSwapCoordinator.updateState(this);
   }

   private boolean testBlockPos5(BlockPos blockPos3) {
      if (!blockPos3.equals(this.blockPos2) && !CombatPlayerAccess.getWorld(mc).getBlockState(blockPos3).isLiquid()) {
         BlockPos blockPos4 = CombatPlayerAccess.getPlayer(mc).getBlockPos();
         if (!blockPos3.equals(blockPos4)) {
            if (!blockPos3.equals(blockPos4.up())) {
               if (this.testBlockPos4(blockPos3, blockPos4)) {
                  return false;
               }

               BlockState blockState = mc.world.getBlockState(blockPos3);
               int intValue = !blockState.isOf(CombatPlayerAccess.getGLOWSTONE()) && !this.testBlockState(blockState) ? 0 : 1;
               if (intValue == 0) {
                  return false;
               }

               Box box = new Box(
                  (double)blockPos3.getX(),
                  (double)blockPos3.getY(),
                  (double)blockPos3.getZ(),
                  (double)blockPos3.getX() + 1.0,
                  (double)blockPos3.getY() + 1.0,
                  (double)blockPos3.getZ() + 1.0
               );

               Box box2 = box.expand((0.001));
               return ((!box2.intersects(CombatPlayerAccess.getPlayer(mc).getBoundingBox()) ? 1 : 0) != 0);
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @Override
   protected void updateState6() {
      if (this.blockPos2 != null) {
         if (mc.interactionManager != null) {
            if (this.booleanState3) {
               if (this.longState != ActionSchedulers.getCurrentTick22()) {
                  ThreadLocalRandom.current().nextInt(7);
                  switch (getAnchorActionState(this)) {
                     case NONE:

                        this.updateStateForBlockPos2(this.blockPos2);
                        break;
                     case CHARGE:

                        this.updateState14();

                        break;
                     case SHIELD:
                        this.updateState15();
                        break;
                     case EXPLODE:

                        this.updateState12();

                        break;
                     case DONE:
                        this.updateState4();
                  }

                  return;
               }
            }

            return;
         }
      }

      this.updateState4();
   }

   @Override
   protected void updateState10() {
      ActionSchedulers.updateState4(this);

      this.longState = (-9223372036854775808L);
      setAnchorActionState(this, AnchorActionState.NONE);
      setAnchorPlacementCandidate(this, null);
      if (getBooleanState2(this)) {
         HotbarSwapCoordinator.updateState4(this);
      }

      this.booleanState2 = false;
   }

   private BlockFaceCandidate computeBlockFaceCandidateForBlockPos(BlockPos blockPos3, Vec3d vec3d3) {
      BlockFaceCandidate blockFaceCandidate = null;
      double blockInteractionRange = CombatPlayerAccess.getPlayer(mc).getBlockInteractionRange();
      double doubleValue = blockInteractionRange * blockInteractionRange;

      for (Direction direction : Direction.values()) {
         BlockPos blockPos4 = blockPos3.offset(direction.getOpposite());
         if (!blockPos4.equals(this.blockPos2)) {
            if (mc.world.getBlockEntity(blockPos4) == null) {
               BlockState blockState = mc.world.getBlockState(blockPos4);
               if (!blockState.isAir()) {
                  if (!blockState.isLiquid() && !blockState.isReplaceable() && blockState.isSolidBlock(mc.world, blockPos4)) {
                     Vec3d vec3d4 = this.computeVec3dForBlockPos(blockPos4, direction);
                     if (!(vec3d3.squaredDistanceTo(vec3d4) > doubleValue)) {
                        BlockHitResult blockHitResult = CombatPlayerAccess.getWorld(mc).raycast(new RaycastContext(vec3d3, vec3d4, CombatPlayerAccess.getCOLLIDER(), FluidHandling.NONE, CombatPlayerAccess.getPlayer(mc)));
                        if (blockHitResult.getType() != CombatPlayerAccess.getMISS()) {
                           if (!blockHitResult.getBlockPos().equals(blockPos4)) {
                              continue;
                           }

                           if (blockHitResult.getSide() != direction) {
                              continue;
                           }
                        } else {
                           ThreadLocalRandom.current().nextInt(5);
                        }

                        double doubleValue2 = vec3d3.squaredDistanceTo(vec3d4);
                        if (direction == Direction.UP) {
                           doubleValue2 -= 0.25;
                        } else {
                           ThreadLocalRandom.current().nextInt(10);
                           if (direction == CombatPlayerAccess.getDOWN()) {
                              doubleValue2 += (0.5);
                           }
                        }

                        if (blockFaceCandidate == null || doubleValue2 < blockFaceCandidate.getScore()) {
                           blockFaceCandidate = new BlockFaceCandidate(blockPos4, direction, vec3d4, doubleValue2);
                        }
                     }
                  }
               }
            }
         }
      }

      return blockFaceCandidate;
   }

   private void updateState15() {
      this.anchorPlacementCandidate = this.computeAnchorPlacementCandidate();
      AnchorPlacementCandidate anchorPlacementCandidate2 = getAnchorPlacementCandidate(this);
      int intState22 = this.computeIntForItem(Items.GLOWSTONE);
      if (anchorPlacementCandidate2 != null) {
         if (!anchorPlacementCandidate2.getAlreadyPlaced()) {
            if (intState22 >= 0 && !this.checkCondition7((long)getShieldTimeoutMsSetting(this).getValue())) {
               this.updateStateForVec3d2(anchorPlacementCandidate2.getAimPoint());
               if (System.currentTimeMillis() >= getDeadlineMillis(this)) {
                  if (CombatTickBudget.checkCondition4()) {
                     if (this.computeBlockHitTargetForAnchorPlacementCandidate(anchorPlacementCandidate2, mc.player.getInventory().getStack(intState22)) != null) {
                        this.updateStateForRunnable(intState22, () -> this.updateStateForAnchorPlacementCandidate(anchorPlacementCandidate2));
                        return;
                     }
                  }
               }

               return;
            }
         }
      }

      long longValue = Math.max(0L, getDeadlineMillis(this) - System.currentTimeMillis());
      this.updateStateForAnchorActionState(AnchorActionState.EXPLODE, Math.max((double)longValue, this.explodeDelayMsSetting.getValue()));
      this.updateState12();
   }

   public static AnchorPlacementCandidate getAnchorPlacementCandidate(SilentSafeAnchorModule silentSafeAnchorModule) {
      return silentSafeAnchorModule.anchorPlacementCandidate;
   }

   private boolean testBlockState(BlockState blockState) {
      if (!blockState.isReplaceable()) {
         if (!blockState.isOf(Blocks.FIRE)) {
            if (!blockState.isOf(CombatPlayerAccess.getSOUL_FIRE())) {
               ThreadLocalRandom.current().nextInt(8);

               return false;
            }
         }
      }

      return true;
   }

   public static AnchorActionState getDONE() {
      return AnchorActionState.DONE;
   }

   @Override
   protected boolean checkCondition5() {
      byte byteValue;
      if (getAnchorActionState(this) != AnchorActionState.NONE) {
         byteValue = 1;
      } else {
         byteValue = 20;
         ThreadLocalRandom.current().nextInt(12);

         byteValue = 0;
      }

      return (byteValue != 0);
   }

   public static boolean getBooleanState2(SilentSafeAnchorModule silentSafeAnchorModule) {
      return silentSafeAnchorModule.booleanState2;
   }

   private AnchorActionState computeAnchorActionState() {
      return getGlowstoneShieldSetting(this).isOn() ? AnchorActionState.SHIELD : AnchorActionState.EXPLODE;
   }

   private BlockHitResult computeBlockHitResult2() {
      ClientPlayerEntity player = mc.player;
      Vec3d vec3d3 = this.computeVec3d2();
      Vec3d vec3d4 = BlockInteractUtils.computeVec3d(player.getPitch(), player.getYaw());
      double blockInteractionRange = player.getBlockInteractionRange();
      BlockHitResult blockHitResult = mc.world.raycast(new RaycastContext(vec3d3, vec3d3.add(vec3d4.multiply(blockInteractionRange)), ShapeType.OUTLINE, CombatPlayerAccess.getNONE(), player));
      if (blockHitResult instanceof BlockHitResult) {
         BlockHitResult blockHitResult2 = blockHitResult;
         if (blockHitResult.getType() == CombatPlayerAccess.getBLOCK()) {
            if (!blockHitResult2.isInsideBlock()) {
               if (blockHitResult2.getBlockPos().equals(this.blockPos2)) {
                  Vec3d vec3d5 = vec3d3.add(vec3d4.multiply(Math.min(player.getEntityInteractionRange(), vec3d3.distanceTo(blockHitResult2.getPos()))));
                  if (ProjectileUtil.getEntityCollision(CombatPlayerAccess.getWorld(mc), player, vec3d3, vec3d5, new Box(vec3d3, vec3d5).expand(1.0), entity -> testClientPlayerEntity(player, (Entity)entity), 0.0F)
                     != null) {
                     return null;
                  }

                  return blockHitResult2;
               }
            } else {
               ThreadLocalRandom.current().nextInt(5);
            }
         }
      }

      return null;
   }

   @Override
   protected boolean checkCondition4() {
      return true;
   }

   private void updateStateForClientPlayerEntity(ClientPlayerEntity clientPlayerEntity, long longValue, int intValue, Runnable runnable) {
      setLongState(this, Long.MIN_VALUE);
      if (this.isEnabled()) {
         if (mc.player == clientPlayerEntity) {
            if (CombatPlayerAccess.getInteractionManager(mc) != null) {
               if (ActionSchedulers.getCurrentTick22() == longValue && InventoryUtils.computeInt() == intValue) {
                  if (!clientPlayerEntity.isUsingItem()) {
                     if (this.blockPos2 != null) {
                        if (CombatTickBudget.checkCondition4()) {
                           runnable.run();
                        }
                     }
                  }
               }
            } else {
               ThreadLocalRandom.current().nextInt(7);
            }
         }
      }
   }

   private void setLongState32() {
      setLongState(this, Long.MIN_VALUE);
   }

   @Override
   public void onEnable() {
      this.booleanState3 = false;
      super.onEnable();
   }

   @Override
   protected void updateState11() {
      this.vec3d = null;
      RotationManager.updateState9(this);
   }

   private Vec3d getVec3d4() {
      return this.vec3d;
   }

   public static void setAnchorPlacementCandidate(SilentSafeAnchorModule silentSafeAnchorModule, AnchorPlacementCandidate anchorPlacementCandidate2) {
      silentSafeAnchorModule.anchorPlacementCandidate = anchorPlacementCandidate2;
   }

   @Override
   protected boolean isAimEnabled() {
      return true;
   }

   private void updateState16() {
      this.counter2++;
      this.anchorActionState = AnchorActionState.DONE;
   }

   private void updateState17() {
      this.updateStateForAnchorActionState(this.computeAnchorActionState(), this.computeDouble2());
   }

   @EventHandler
   private void onAfterMovement(MovementSendEvent.After after) {
      this.floatState = after.yaw();
      this.floatState2 = after.pitch();
      this.vec3d2 = after.sentEye();
      this.booleanState3 = true;
   }

   @Override
   protected double computeDouble() {
      return this.rotationSpeedSetting.getValue() / 60.0;
   }

   private void updateStateForRunnable3(int intState22, Runnable runnable) {
      this.updateStateForVec3d2(this.computeVec3d());
      if (System.currentTimeMillis() >= this.deadlineMillis) {
         if (CombatTickBudget.checkCondition4()) {
            if (this.computeBlockHitResult2() != null) {
               this.updateStateForRunnable(intState22, () -> this.updateStateForRunnable2(runnable));
               return;
            }
         } else {
            ThreadLocalRandom.current().nextInt(6);
         }
      }
   }

   private void updateStateForVec3d2(Vec3d vec3d3) {
      this.vec3d = vec3d3;
      RotationManager.updateStateForActionPriority(this, ActionPriority.HIGH, () -> this.getVec3d4(), this.computeRotationProfile());
      if (RotationManager.computeVec3d(this) != null) {
         RotationManager.updateState11(this, this.floatState, this.floatState2);
      }
   }

   private void updateStateForBlockHitResult2(BlockHitResult blockHitResult) {
      boolean booleanValue = false /* VF: Semaphore variable */;

      ActionResult actionResult;
      try {
         booleanValue = true;
         booleanState = true;
         actionResult = mc.interactionManager.interactBlock(CombatPlayerAccess.getPlayer(mc), CombatPlayerAccess.getMAIN_HAND(), blockHitResult);
         booleanValue = false;
      } finally {
         if (booleanValue) {
            booleanState = false;
         }
      }

      booleanState = false;
      if (actionResult instanceof Success) {
         Success actionResult2 = (Success)actionResult;
         if (actionResult2.swingSource() == SwingSource.CLIENT) {
            mc.player.swingHand(CombatPlayerAccess.getMAIN_HAND());
         }
      }
   }
}
