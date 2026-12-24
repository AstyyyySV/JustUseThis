package cc.mochi;

import cc.mochi.event.impl.network.DisconnectEvent;
import cc.mochi.event.impl.network.PacketEvent;
import cc.mochi.event.impl.player.ItemUseEvent;
import cc.mochi.event.impl.player.MovementSendEvent;
import cc.mochi.event.impl.player.TickEvent;
import cc.mochi.event.impl.render.Render2DEvent;
import cc.mochi.event.impl.world.WorldChangeEvent;
import cc.mochi.event.types.TransferOrder;
import cc.mochi.mixin.ClientPlayerInteractionManagerMixin;
import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.HandSwingC2SPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult.Success;
import net.minecraft.util.ActionResult.SwingSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class ScaffoldModule extends Module implements HudElement {
   private final ArrayDeque<Long> longArrayDeque;

   private float floatState;

   private final BooleanSetting diagonalTellySetting;

   private Set<String> stringSet;

   private boolean booleanState;

   private float floatState2;

   private final ChoiceSetting iceSetting;

   private final DoubleSetting iceMotionThresholdSetting;

   private int intState;

   private long longState;

   private final Map<BlockPos, Integer> integerByBlockPos;

   private float floatState3;

   private float floatState4;

   private final DoubleSetting longTurnDelaySetting;

   private final DoubleSetting edgeDistanceSetting;

   private String string;

   private final BooleanSetting movementFixSetting;

   private int intState2;

   private float yaw2;

   private boolean booleanState2;
   private final BooleanSetting restoreSlotSetting;

   private final ChoiceSetting tellyStyleSetting;

   private final BooleanSetting autoJumpSetting;

   private boolean booleanState3;

   private boolean booleanState4;

   private int intState3;

   private final ChoiceSetting blocksSetting;

   private Direction direction;

   private final BooleanSetting tellyOnlyHoldingJumpSetting;

   private boolean booleanState5;

   private long longState2;

   private float yaw3;

   private BlockPos blockPos;

   private ClientPlayerEntity clientPlayerEntity;

   private final BooleanSetting pauseJumpWithBoostSetting;

   private boolean booleanState6;

   private final Set<BlockPos> blockPosSet;

   private String string2;

   private final StringSetting blockListSetting;

   private final DoubleSetting placeDelaySetting;

   private boolean booleanState7;

   private Vec3d vec3d;

   private Double doubleValue;

   private int intState4;

   private final DoubleSetting rotationSpeedSetting;

   private final BooleanSetting keepYSetting;

   private final List<BlockPos> blockPosList;

   private long longState3;

   private final DoubleSetting smoothingSetting;

   private final DoubleSetting humanizationSetting;

   private final ChoiceSetting swingSetting;
   private final BooleanSetting edgeSneakSetting;

   private final ChoiceSetting keepYModeSetting;

   private final HumanizedRandom humanizedRandom;

   private final BooleanSetting keepYHoldingUseSetting;
   private final BooleanSetting blockCounterSetting;

   private boolean booleanState8;

   private float floatState5;

   private final Map<BlockPos, Long> longByBlockPos;
   private final BooleanSetting diagnosticsSetting;
   private final BooleanSetting placementPreviewSetting;

   private boolean booleanState9;

   private final DoubleSetting shortTurnDelaySetting;

   private int intState5;

   private final HudLayout hudLayout;

   private float floatState6;

   private final DoubleSetting lowStockSetting;

   private final ChoiceSetting modeSetting;

   private final ChoiceSetting rotationSetting;

   private int intState6;

   private int intState7;

   private BlockPos blockPos2;

   private float floatState7;

   private final Set<BlockPos> blockPosSet2;

   private final Map<BlockPos, Long> longByBlockPos2;

   private double z2;

   private long longState4;

   private float floatState8;

   private long longState5;

   private final DoubleSetting maxPlacesPerSecondSetting;

   private double x4;

   private ScaffoldMode scaffoldMode;

   private ClientWorld clientWorld;
   private final DoubleSetting sneakReleaseSetting;

   private int intState8;

   private final ChoiceSetting sprintSetting;

   private ScaffoldPlacement scaffoldPlacement;

   private final BooleanSetting silentItemDisplaySetting;

   public static ChoiceSetting getRotationSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.rotationSetting;
   }

   public static float getFloatState7(ScaffoldModule scaffoldModule) {
      return scaffoldModule.floatState7;
   }

   public static boolean getBooleanState6(ScaffoldModule scaffoldModule) {
      return scaffoldModule.booleanState6;
   }

   public static void setBooleanState3(ScaffoldModule scaffoldModule, boolean booleanState32) {
      scaffoldModule.booleanState3 = booleanState32;
   }

   private static int computeInt(boolean booleanValue, boolean booleanValue2) {
      byte byteValue;
      if (booleanValue == booleanValue2) {
         byteValue = 0;
      } else {
         if (booleanValue) {
            byteValue = 1;

            ThreadLocalRandom.current().nextInt(8);
         } else {
            byteValue = -1;
         }
      }

      return byteValue;
   }

   public static ScaffoldMode getNORMAL() {
      return ScaffoldMode.NORMAL;
   }

   private void updateState2(boolean booleanValue) {
      this.updateState3("");
      RotationManager.updateState9(this);
      ClientPlayerEntity player = mc.player;
      if (booleanValue) {
         if (player != null) {
            if (player == this.clientPlayerEntity && mc.world == getClientWorld(this)) {
               if (player.isAlive()) {
                  if (getRestoreSlotSetting(this).getValue()) {
                     if (this.intState3 >= 0) {
                        if (this.intState6 >= 0 && getIntState6(this) != getIntState3(this)) {
                           if (cc.mochi.InventoryUtils.computeInt() == getIntState3(this) && cc.mochi.WorldRenderAccess.getInteractionManager(mc) != null) {
                              if (CombatTickBudget.checkCondition2()) {
                                 ThreadLocalRandom.current().nextInt(9);
                                 cc.mochi.InventoryUtils.updateState3(getIntState6(this));
                                 ((ClientPlayerInteractionManagerMixin.ClientPlayerInteractionManagerAccessor)mc.interactionManager).mochi$syncSelectedSlot();
                                 CombatTickBudget.setBooleanState222();
                              } else {
                                 CombatTickBudget.updateState6(this.intState6);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      if (getBooleanState(this)) {
         HotbarSwapCoordinator.updateState4(this);
         this.booleanState = false;
      } else {
         ThreadLocalRandom.current().nextInt(12);
      }
   }

   public static BooleanSetting getMovementFixSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.movementFixSetting;
   }

   private boolean testClientPlayerEntity(ClientPlayerEntity clientPlayerEntity2, PredictedEntityPath predictedEntityPath, float floatValue, long longValue) {
      int intValue = 0;
      double x = clientPlayerEntity2.getX();
      double z = clientPlayerEntity2.getZ();
      Box box = predictedEntityPath.computeBox();

      for (BlockPos blockPos3 : (java.lang.Iterable<BlockPos>)(java.lang.Iterable<?>)(this.computeListForBox(x, z, box, floatValue, (0.0)))) {
         if (this.testBlockPos(blockPos3)) {
            intValue++;
         }
      }

      if (intValue == 0) {
         return true;
      } else {
         double doubleValue2 = (double)Math.abs(MathHelper.wrapDegrees(floatValue));

         double doubleValue3 = doubleValue2 % (90.0);
         if (Math.min(doubleValue3, 90.0 - doubleValue3) > 10.0) {
            intValue++;
         }

         int intValue2 = predictedEntityPath.getLandTick() < 0 ? 40 : predictedEntityPath.getLandTick();
         float floatValue2 = this.computeFloat();

         float floatValue3 = floatValue + (180.0F);
         float floatState52 = this.floatState5;
         double value = this.rotationSpeedSetting.getValue();

         int intValue3 = BlockPlacementUtils.max(floatValue, floatValue2, floatValue3, floatState52, value * (0.05));
         int intValue4 = this.computeInt3(longValue);
         ArrayList arrayList = new ArrayList<>(getLongArrayDeque(this));
         long longValue4 = getLongState4(this);

         int intValue5 = 0;

         int intValue6 = 1 + intValue3;

         for (; intValue6 < intValue2 && intValue5 < intValue; intValue6++) {
            long longValue2 = longValue + (long)intValue6;

            if (longValue4 != Long.MIN_VALUE) {
               if (longValue2 - longValue4 <= (long)this.placeDelaySetting.intValue()) {
                  continue;
               }

               ThreadLocalRandom.current().nextInt(7);
            }

            int intValue7 = 0;
            Iterator iterator = arrayList.iterator();

            while (iterator.hasNext()) {
               long longValue3 = (Long)iterator.next();

               if (longValue3 > longValue2 - 20L) {
                  intValue7++;
               }
            }

            if (!(intValue7 >= intValue4)) {
               arrayList.add(longValue2);
               longValue4 = longValue2;
               intValue5++;
            }
         }

         return ((intValue5 >= intValue ? 1 : 0) != 0);
      }
   }

   public static void setString2(ScaffoldModule scaffoldModule, String string22) {
      scaffoldModule.string2 = string22;
   }

   public static StringSetting getBlockListSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.blockListSetting;
   }

   private float computeFloat() {
      float floatState52;
      if (getRotationSetting(this).equals("Silent")) {
         ThreadLocalRandom.current().nextInt(16);

         floatState52 = MathHelper.clamp(RotationManager.computeFloat(), ((-30.0F)), (75.0F));
      } else {
         floatState52 = getFloatState5(this);
      }

      return floatState52;
   }

   public static BooleanSetting getRestoreSlotSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.restoreSlotSetting;
   }

   public static boolean getBooleanState7(ScaffoldModule scaffoldModule) {
      return scaffoldModule.booleanState7;
   }

   public static void setBooleanState4(ScaffoldModule scaffoldModule, boolean booleanState42) {
      scaffoldModule.booleanState4 = booleanState42;
   }

   public static void setFloatState3(ScaffoldModule scaffoldModule, float floatState32) {
      scaffoldModule.floatState3 = floatState32;
   }

   @Override
   public void onDisable() {
      this.updateState2(true);
   }

   public static void setClientWorld(ScaffoldModule scaffoldModule, ClientWorld clientWorld2) {
      scaffoldModule.clientWorld = clientWorld2;
   }

   public static void setYaw2(ScaffoldModule scaffoldModule, float yaw22) {
      scaffoldModule.yaw2 = yaw22;
   }

   public static boolean getBooleanState(ScaffoldModule scaffoldModule) {
      return scaffoldModule.booleanState;
   }

   public static void setScaffoldPlacement(ScaffoldModule scaffoldModule, ScaffoldPlacement scaffoldPlacement2) {
      scaffoldModule.scaffoldPlacement = scaffoldPlacement2;
   }

   @Override
   public HudLayout computeHudLayout() {
      return this.hudLayout;
   }

   private BlockHitTarget computeBlockHitTargetForClientPlayerEntity(ClientPlayerEntity clientPlayerEntity2, Vec3d vec3d2, ItemStack itemStack) {
      if (!this.testItemStack(itemStack)) {
         return null;
      } else {
         BlockHitTarget blockHitTarget = InteractionActions.computeBlockHitTargetForWorld(cc.mochi.WorldRenderAccess.getWorld(mc), clientPlayerEntity2, vec3d2, this.floatState6, this.floatState7, itemStack);
         if (blockHitTarget != null) {
            if (this.blockPosSet2.contains(blockHitTarget.getCell())) {
               ThreadLocalRandom.current().nextInt(14);
               if (this.testBlockPos(blockHitTarget.getCell())) {
                  if (!BlockPlacementUtils.testWorld2(mc.world, blockHitTarget.getState2(), blockHitTarget.getCell())) {
                     setString2(this, "block gives no footing");
                     return null;
                  }

                  return blockHitTarget;
               }
            }
         }

         return null;
      }
   }

   public static boolean getBooleanState9(ScaffoldModule scaffoldModule) {
      return scaffoldModule.booleanState9;
   }

   public static ScaffoldPlacement getScaffoldPlacement(ScaffoldModule scaffoldModule) {
      return scaffoldModule.scaffoldPlacement;
   }

   private boolean testClientPlayerEntity2(ClientPlayerEntity clientPlayerEntity2, float floatValue) {
      double doubleValue2 = getRotationSpeedSetting(this).getValue() * 0.05;
      if (getBooleanState6(this)) {
         if (getBooleanState9(this)) {
            if (this.checkCondition6()) {
               if (!this.testClientPlayerEntity3(clientPlayerEntity2) && !this.testClientPlayerEntity5(clientPlayerEntity2)) {
                  ThreadLocalRandom.current().nextInt(6);
                  if ((double)Math.abs(cc.mochi.RotationMath.wrapDegrees(getFloatState6(this), floatValue)) <= doubleValue2 + 12.0) {
                     return true;
                  }
               }
            }
         }
      }

      ThreadLocalRandom.current().nextInt(17);
      return false;
   }

   public static float getYaw3(ScaffoldModule scaffoldModule) {
      return scaffoldModule.yaw3;
   }

   public static void setBooleanState6(ScaffoldModule scaffoldModule, boolean booleanState62) {
      scaffoldModule.booleanState6 = booleanState62;
   }

   public static void setBooleanState5(ScaffoldModule scaffoldModule, boolean booleanState52) {
      scaffoldModule.booleanState5 = booleanState52;
   }

   public static ScaffoldMode getScaffoldMode(ScaffoldModule scaffoldModule) {
      return scaffoldModule.scaffoldMode;
   }

   public static void setLongState4(ScaffoldModule scaffoldModule, long longState42) {
      scaffoldModule.longState4 = longState42;
   }

   private void updateState3(String string22) {
      this.string2 = string22;
      ActionSchedulers.updateState4(this);

      this.longState = (-9223372036854775808L);
      getBlockPosList(this).clear();
      this.blockPosSet2.clear();
      this.blockPosSet.clear();
      setScaffoldPlacement(this, null);
      this.blockPos = null;
      if (getBooleanState3(this)) {
         this.updateState13();
      }

      MovementInputOverride.updateState(this);
      this.scaffoldMode = ScaffoldMode.NORMAL;

      this.booleanState5 = false;
   }

   public static List<BlockPos> getBlockPosList(ScaffoldModule scaffoldModule) {
      return scaffoldModule.blockPosList;
   }

   public static Double getDoubleValue(ScaffoldModule scaffoldModule) {
      return scaffoldModule.doubleValue;
   }

   public static boolean getBooleanState8(ScaffoldModule scaffoldModule) {
      return scaffoldModule.booleanState8;
   }

   public static void setIntState7(ScaffoldModule scaffoldModule, int intState72) {
      scaffoldModule.intState7 = intState72;
   }

   public static ScaffoldMode getGROUND() {
      return ScaffoldMode.GROUND;
   }

   private boolean testPredictedEntityPath(PredictedEntityPath predictedEntityPath) {
      int landTick;
      ThreadLocalRandom.current().nextInt(16);
      landTick = (((byte)11));
      ThreadLocalRandom.current().nextInt(10);
      if (predictedEntityPath.getLandTick() < 0) {
         landTick = predictedEntityPath.getBoxes22().size();

         landTick -= 1;
      } else {
         landTick = predictedEntityPath.getLandTick();
      }

      int landTick2 = landTick;

      int intValue = 1;

      while (true) {
         if (intValue > landTick2) {
            return false;
         }

         Box box = (Box)predictedEntityPath.getBoxes22().get(intValue);
         if (!BlockPlacementUtils.testWorld5(cc.mochi.WorldRenderAccess.getWorld(mc), box, this.doubleValue) && this.testBlockPos(BlockPlacementUtils.createBlockPos(box.getCenter().x, box.getCenter().z, this.doubleValue))) {
            return true;
         }

         intValue++;
      }
   }

   public static HudLayout getHudLayout(ScaffoldModule scaffoldModule) {
      return scaffoldModule.hudLayout;
   }

   public static int getIntState5(ScaffoldModule scaffoldModule) {
      return scaffoldModule.intState5;
   }

   public static long getLongState5(ScaffoldModule scaffoldModule) {
      return scaffoldModule.longState5;
   }

   public static void setBooleanState7(ScaffoldModule scaffoldModule, boolean booleanState72) {
      scaffoldModule.booleanState7 = booleanState72;
   }

   public static void setScaffoldMode(ScaffoldModule scaffoldModule, ScaffoldMode scaffoldMode2) {
      scaffoldModule.scaffoldMode = scaffoldMode2;
   }

   private void updateState9(float floatValue, boolean booleanValue, boolean booleanValue2, long longValue) {
      if (this.equals2()) {
         if (booleanValue) {
            double doubleValue2 = Math.toRadians((double)floatValue);
            double doubleValue3 = 7.2 * (Math.abs(Math.sin(doubleValue2)) + Math.abs(Math.cos(doubleValue2)));
            if (getDiagonalTellySetting(this).getValue() && doubleValue3 > (double)this.maxPlacesPerSecondSetting.intValue()) {
               setLongState2(this, longValue + (20L));
            }

            if (!booleanValue2) {
               return;
            }

            double doubleValue4 = (double)this.computeInt3(longValue);
            if (doubleValue3 > doubleValue4) {
               this.booleanState8 = true;
            } else {
               if (doubleValue3 < doubleValue4 - 0.3) {
                  setBooleanState8(this, false);
               }
            }

            return;
         }
      }

      setBooleanState8(this, false);
   }

   public static BooleanSetting getBlockCounterSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.blockCounterSetting;
   }

   public static ScaffoldMode getTURN() {
      return ScaffoldMode.TURN;
   }

   public static Set<BlockPos> getBlockPosSet(ScaffoldModule scaffoldModule) {
      return scaffoldModule.blockPosSet;
   }

   public static void setFloatState5(ScaffoldModule scaffoldModule, float floatState52) {
      scaffoldModule.floatState5 = floatState52;
   }

   private Set computeSet() {
      String value3;
      if (getBlockListSetting(this).getValue3() == null) {
         value3 = "";
      } else {
         value3 = getBlockListSetting(this).getValue3();
      }

      String string3 = value3;
      if (!string3.equals(getString(this))) {
         HashSet stringSet2 = new HashSet();
         String[] stringArray = string3.split("[,;\\s]+");
         int length = stringArray.length;
         int intValue = 0;

         ThreadLocalRandom.current().nextInt(11);

         for (; intValue < length; intValue++) {
            String string4 = stringArray[intValue];
            String string5 = string4.trim().toLowerCase(Locale.ROOT);
            if (string5.isEmpty()) {
               ThreadLocalRandom.current().nextInt(11);
            } else {
               ThreadLocalRandom.current().nextInt(7);
               String string52;
               if (string5.contains(":")) {
                  ThreadLocalRandom.current().nextInt(4);
                  string52 = string5;
               } else {
                  string52 = "minecraft:" + string5;
               }

               stringSet2.add(string52);
            }
         }

         setStringSet(this, stringSet2);
         this.string = string3;
      }

      return getStringSet(this);
   }

   public static DoubleSetting getRotationSpeedSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.rotationSpeedSetting;
   }

   private void updateStateForClientPlayerEntity(ClientPlayerEntity clientPlayerEntity2, boolean booleanValue, boolean booleanValue2) {
      if (!booleanValue) {
         setScaffoldMode(this, ScaffoldMode.NORMAL);
         setIntState8(this, 0);
         setBooleanState5(this, false);
      } else {
         if (booleanValue2) {
            setScaffoldMode(this, ScaffoldMode.GROUND);

            setIntState8(this, 0);
            this.booleanState5 = false;
         } else {
            label61: {
               if (this.scaffoldMode != ScaffoldMode.GROUND) {
                  ThreadLocalRandom.current().nextInt(11);
                  if (this.scaffoldMode != ScaffoldMode.NORMAL) {
                     break label61;
                  }
               }

               double y5 = cc.mochi.WorldRenderAccess.getY(clientPlayerEntity2.getVelocity());

               ScaffoldMode scaffoldMode2;
               if (y5 > (0.05)) {
                  scaffoldMode2 = ScaffoldMode.FORWARD;

                  ThreadLocalRandom.current().nextInt(6);
               } else {
                  ThreadLocalRandom.current().nextInt(9);
                  scaffoldMode2 = ScaffoldMode.TURN;
               }

               this.scaffoldMode = scaffoldMode2;
               setIntState8(this, 0);
               setBooleanState5(this, this.booleanState3);
               HumanizedRandom humanizedRandom2 = this.humanizedRandom;
               double doubleValue2 = 0.4 * getHumanizationSetting(this).getValue();

               setIntState4(this, humanizedRandom2.checkCondition(doubleValue2 / (100.0)) ? 1 : 0);
            }

            setIntState8(this, this.intState8 + 1);
         }
      }
   }

   public static Set<BlockPos> getBlockPosSet2(ScaffoldModule scaffoldModule) {
      return scaffoldModule.blockPosSet2;
   }

   public static void setIntState8(ScaffoldModule scaffoldModule, int intState82) {
      scaffoldModule.intState8 = intState82;
   }

   private void updateStateForColor(Color color) {
      Box box = new Box(this.blockPos);
      Color color2 = LegacyUiTheme.createColor(color, 0.588F);

      updateStateForBox(box, color2, (1.2F));
      if (getBlockPos2(this) != null) {
         if (this.direction != null) {
            Box box2 = computeBoxForBlockPos(getBlockPos2(this), getDirection(this));
            updateStateForBox(box2, LegacyUiTheme.createColor(color, (1.0F)), (2.0F));
         }
      } else {
         ThreadLocalRandom.current().nextInt(7);
      }
   }

   public static DoubleSetting getPlaceDelaySetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.placeDelaySetting;
   }

   private void updateStateForClientPlayerEntity2(ClientPlayerEntity clientPlayerEntity2, boolean booleanValue, boolean booleanValue2, Vec3d vec3d2, boolean booleanValue3) {
      double doubleValue2 = clientPlayerEntity2.getY();
      if (this.doubleValue != null) {
         if (!booleanValue) {
            byte byteValue;
            label83: {
               label92: {
                  label80:
                  if (this.keepYSetting.getValue()) {
                     if (this.keepYHoldingUseSetting.getValue()) {
                        if (!mc.options.useKey.isPressed()) {
                           break label80;
                        }
                     }

                     if (booleanValue2) {
                        break label92;
                     }

                     byteValue = 15;
                     ThreadLocalRandom.current().nextInt(12);
                     if (this.keepYModeSetting.equals("Always")) {
                        break label92;
                     }
                  }

                  byteValue = 0;
                  break label83;
               }

               byteValue = 1;
            }

            byte byteValue2 = byteValue;
            if (byteValue2 == 0 && doubleValue2 >= this.doubleValue + 1.0) {
               this.doubleValue = getDoubleValue(this) + 1.0;
            }

            double doubleValue3 = this.doubleValue;

            if (doubleValue2 < doubleValue3 - (0.001)) {
               byteValue = 8;
               ThreadLocalRandom.current().nextInt(7);
               double y6 = cc.mochi.WorldRenderAccess.getY(clientPlayerEntity2.getVelocity());

               if (y6 <= (0.0)) {
                  Double objectValue = this.computeDoubleForClientPlayerEntity(clientPlayerEntity2, vec3d2, booleanValue3);
                  this.doubleValue = objectValue != null ? objectValue : (double)MathHelper.floor(doubleValue2 - 0.001);
               } else {
                  byteValue = 12;
                  ThreadLocalRandom.current().nextInt(8);
               }
            }

            return;
         }
      }

      this.doubleValue = doubleValue2;
   }

   public static ChoiceSetting getTellyStyleSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.tellyStyleSetting;
   }

   private void updateStateForClientPlayerEntity3(ClientPlayerEntity clientPlayerEntity2, int intState32, Vec3d vec3d2, long longState43, boolean booleanValue) {
      if (this.longState4 != longState43) {
         if (this.longState != longState43) {
            long longState42 = getLongState4(this);

            if (longState42 != Long.MIN_VALUE) {
               if (longState43 - this.longState4 <= (long)getPlaceDelaySetting(this).intValue()) {
                  this.string2 = "place delay";
                  return;
               }
            }

            if (!clientPlayerEntity2.isUsingItem()) {
               if (mc.interactionManager != null) {
                  if (RotationManager.getBooleanState() && RotationManager.computeVec3d(this) == null) {
                     this.string2 = "rotation held elsewhere";
                     return;
                  }

                  BlockHitTarget blockHitTarget = this.computeBlockHitTargetForClientPlayerEntity(clientPlayerEntity2, vec3d2, clientPlayerEntity2.getInventory().getStack(intState32));
                  if (blockHitTarget == null) {
                     return;
                  }

                  if (this.scaffoldMode == ScaffoldMode.NORMAL && !getBlockPosSet(this).contains(blockHitTarget.getCell())) {
                     if (getLongState3(this) != longState43 - 1L) {
                        HumanizedRandom humanizedRandom2 = this.humanizedRandom;

                        double doubleValue2 = (0.15) * this.humanizationSetting.getValue();

                        if (humanizedRandom2.checkCondition(doubleValue2 / (100.0))) {
                           this.longState3 = longState43;
                           setString2(this, "hesitating");
                           return;
                        }
                     }
                  }

                  if (!this.checkCondition3(longState43)) {
                     this.string2 = "place rate";
                     return;
                  }

                  ThreadLocalRandom.current().nextInt(7);
                  if (!CombatTickBudget.checkCondition4()) {
                     this.string2 = "action order";
                     return;
                  }

                  if (!booleanValue && cc.mochi.InventoryUtils.computeInt() == intState32) {
                     this.updateStateForClientPlayerEntity5(clientPlayerEntity2, blockHitTarget, longState43);
                     return;
                  }

                  if (!booleanValue) {
                     if (!CombatTickBudget.checkCondition2()) {
                        this.string2 = "slot switch next tick";
                        return;
                     }

                     this.updateState12(intState32);
                  }

                  this.longState = longState43;
                  BlockPos cell = blockHitTarget.getCell();
                  Box boundingBox = clientPlayerEntity2.getBoundingBox();
                  ActionSchedulers.schedule2(this, () -> this.updateStateForVec3d2(longState43, intState32, vec3d2, boundingBox, cell), () -> this.updateState14(longState43));
                  return;
               }

               ThreadLocalRandom.current().nextInt(11);
            }

            return;
         }
      }
   }

   public static boolean getBooleanState2(ScaffoldModule scaffoldModule) {
      return scaffoldModule.booleanState2;
   }

   @Override
   public String computeString() {
      return "Scaffold Blocks";
   }

   public static int getIntState8(ScaffoldModule scaffoldModule) {
      return scaffoldModule.intState8;
   }

   public static String getString2(ScaffoldModule scaffoldModule) {
      return scaffoldModule.string2;
   }

   public static long getLongState4(ScaffoldModule scaffoldModule) {
      return scaffoldModule.longState4;
   }

   public static HumanizedRandom getHumanizedRandom(ScaffoldModule scaffoldModule) {
      return scaffoldModule.humanizedRandom;
   }

   public static int getIntState(ScaffoldModule scaffoldModule) {
      return scaffoldModule.intState;
   }

   private boolean testBlockPos(BlockPos blockPos3) {
      if (!BlockPlacementUtils.isReplaceable(mc.world, blockPos3)) {
         return false;
      } else {
         ThreadLocalRandom.current().nextInt(14);
         Long objectValue = getLongByBlockPos22(this).get(blockPos3);
         if (objectValue != null) {
            if (objectValue > ActionSchedulers.getCurrentTick22()) {
               return false;
            }
         }

         return true;
      }
   }

   private boolean testItemStack(ItemStack itemStack) {
      if (!itemStack.isEmpty()) {
         if (itemStack.getItem() instanceof BlockItem) {
            ThreadLocalRandom.current().nextInt(4);
            boolean booleanValue = this.blocksSetting.equals("Whitelist");
            boolean booleanValue2 = this.computeSet().contains(toString(itemStack));
            if (booleanValue) {
               if (!booleanValue2) {
                  ThreadLocalRandom.current().nextInt(8);

                  return false;
               }
            }

            int intValue = !getIceSetting(this).equals("Off") ? 1 : 0;
            return BlockPlacementUtils.testItemStack(itemStack, (intValue != 0), booleanValue2 && !this.blocksSetting.equals("Safe"));
         }
      }

      return false;
   }

   public static int getIntState2(ScaffoldModule scaffoldModule) {
      return scaffoldModule.intState2;
   }

   public static void setBooleanState8(ScaffoldModule scaffoldModule, boolean booleanState82) {
      scaffoldModule.booleanState8 = booleanState82;
   }

   public static float getFloatState6(ScaffoldModule scaffoldModule) {
      return scaffoldModule.floatState6;
   }

   private void updateStateForClientPlayerEntity4(ClientPlayerEntity clientPlayerEntity2) {
      if (getClientPlayerEntity(this) == null) {
         setClientPlayerEntity(this, clientPlayerEntity2);
         setClientWorld(this, cc.mochi.WorldRenderAccess.getWorld(mc));
         this.intState6 = cc.mochi.InventoryUtils.computeInt();
         this.intState3 = -1;
         setYaw3(this, clientPlayerEntity2.getYaw());
         this.x4 = clientPlayerEntity2.getX();
         this.z2 = clientPlayerEntity2.getZ();
         if (getSilentItemDisplaySetting(this).getValue()) {
            HotbarSwapCoordinator.updateStateForClientPlayerEntity(this, clientPlayerEntity2, mc.world, this.intState6);
            this.booleanState = true;
         }
      } else if (getIntState3(this) >= 0) {
         ThreadLocalRandom.current().nextInt(7);
         if (cc.mochi.InventoryUtils.computeInt() != getIntState3(this)) {
            setIntState6(this, cc.mochi.InventoryUtils.computeInt());

            setIntState3(this, -1);
         }
      }
   }

   private int computeIntForClientPlayerEntity(ClientPlayerEntity clientPlayerEntity2) {
      boolean booleanValue = this.testClientPlayerEntity4(clientPlayerEntity2);
      Set set = this.computeSet();
      int intValue = cc.mochi.InventoryUtils.computeInt();
      int intValue32 = -1;
      int minValue = Integer.MIN_VALUE;
      int intValue3 = 0;

      do {
         ItemStack stack = clientPlayerEntity2.getInventory().getStack(intValue3);
         if ((this.testItemStack(stack))) {
            boolean booleanValue2 = BlockPlacementUtils.testBlock(((BlockItem)stack.getItem()).getBlock());
            boolean booleanValue3 = set.contains(toString(stack));
            int count = stack.getCount();
            if (this.blocksSetting.equals("Prefer Listed")) {
               ThreadLocalRandom.current().nextInt(16);
               if (booleanValue3) {
                  count += 1000;
               }
            }

            if (booleanValue && booleanValue2) {
               count += 2000;
            }

            if (!booleanValue) {
               if (booleanValue2) {
                  count -= 2000;
               }
            }

            if (intValue3 == intValue) {
               count += 50;
            }

            if (intValue3 == this.intState3) {
               count += 25;
            }

            if (count > minValue) {
               minValue = count;
               intValue32 = intValue3;
            } else {
               ThreadLocalRandom.current().nextInt(16);
            }
         }
      } while (++intValue3 < 9);

      return intValue32;
   }

   public static BooleanSetting getAutoJumpSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.autoJumpSetting;
   }

   private boolean checkCondition3(long longValue) {
      while (!getLongArrayDeque(this).isEmpty()) {
         long longValue2 = getLongArrayDeque(this).peekFirst();

         if (longValue2 > longValue - 20L) {
            break;
         }

         getLongArrayDeque(this).pollFirst();
      }

      return (this.longArrayDeque.size() < this.computeInt3(longValue));
   }

   @EventHandler
   private void onWorldChange(WorldChangeEvent worldChangeEvent) {
      this.updateState2(false);
      this.updateState15();
   }

   private void updateStateForClientPlayerEntity5(ClientPlayerEntity clientPlayerEntity2, BlockHitTarget blockHitTarget, long longState42) {
      setLongState4(this, longState42);
      this.longArrayDeque.addLast(longState42);
      if (this.booleanState7) {
         this.floatState2 = getFloatState(this);

         this.booleanState7 = false;
      }

      ActionResult actionResult = mc.interactionManager.interactBlock(clientPlayerEntity2, Hand.MAIN_HAND, blockHitTarget.getHit2());
      BlockPos blockPos3 = blockHitTarget.getCell().toImmutable();
      getLongByBlockPos(this).put(blockPos3, longState42);
      if (!actionResult.isAccepted()) {
         setString2(this, "click refused");
      } else {
         this.string2 = "placed";
         this.updateStateForClientPlayerEntity9(clientPlayerEntity2, actionResult);
         this.blockPosList.remove(blockPos3);
         this.blockPosSet2.remove(blockPos3);
         this.blockPosSet.remove(blockPos3);
      }
   }

   public static float getYaw2(ScaffoldModule scaffoldModule) {
      return scaffoldModule.yaw2;
   }

   public static double getX4(ScaffoldModule scaffoldModule) {
      return scaffoldModule.x4;
   }

   public static Map<BlockPos, Long> getLongByBlockPos(ScaffoldModule scaffoldModule) {
      return scaffoldModule.longByBlockPos;
   }

   public static void setIntState4(ScaffoldModule scaffoldModule, int intState42) {
      scaffoldModule.intState4 = intState42;
   }

   public static float getFloatState4(ScaffoldModule scaffoldModule) {
      return scaffoldModule.floatState4;
   }

   public static void setIntState5(ScaffoldModule scaffoldModule, int intState52) {
      scaffoldModule.intState5 = intState52;
   }

   @EventHandler
   private void onPacket(PacketEvent packetEvent) {
      if (packetEvent.getOrder() == TransferOrder.RECEIVE) {
         if (packetEvent.getPacket() instanceof PlayerPositionLookS2CPacket) {
            ActionSchedulers.updateState4(this);

            this.longState = Long.MIN_VALUE;
            getLongByBlockPos(this).clear();
            this.blockPosList.clear();
            this.blockPosSet2.clear();
            this.blockPosSet.clear();
            this.scaffoldPlacement = null;
            setVec3d(this, null);
            if (this.scaffoldMode != ScaffoldMode.NORMAL) {
               setScaffoldMode(this, ScaffoldMode.GROUND);
            } else {
               ThreadLocalRandom.current().nextInt(15);
            }

            return;
         }

         ThreadLocalRandom.current().nextInt(16);
      }
   }

   public ScaffoldModule() {
      super("Scaffold", "Places blocks under your path so you can walk, sprint and telly across gaps", ModuleCategory.MOVEMENT);
      String[] stringArray = new String[]{"Normal", null};

      stringArray[1] = "Telly";
      this.modeSetting = new ChoiceSetting("Mode", "Normal", stringArray);

      stringArray = new String[]{"Short", null};

      stringArray[1] = "Long";
      this.tellyStyleSetting = new ChoiceSetting("Telly Style", "Short", stringArray);

      this.shortTurnDelaySetting = new DoubleSetting("Short Turn Delay", (0.0), (6.0), 1.0, 1.0);

      this.longTurnDelaySetting = new DoubleSetting("Long Turn Delay", 1.0, (10.0), 4.0, 1.0);

      this.tellyOnlyHoldingJumpSetting = new BooleanSetting("Telly Only Holding Jump", false);
      this.diagonalTellySetting = new BooleanSetting("Diagonal Telly", false);

      this.autoJumpSetting = new BooleanSetting("Auto Jump", true);
      this.pauseJumpWithBoostSetting = new BooleanSetting("Pause Jump With Boost", false);

      this.keepYSetting = new BooleanSetting("Keep Y", true);

      this.keepYModeSetting = new ChoiceSetting("Keep Y Mode", "Always", "Always", "Adaptive");
      this.keepYHoldingUseSetting = new BooleanSetting("Keep Y Holding Use", false);
      stringArray = new String[]{"Silent", null};

      stringArray[1] = "Legit";
      this.rotationSetting = new ChoiceSetting("Rotation", "Silent", stringArray);

      this.rotationSpeedSetting = new DoubleSetting("Rotation Speed", (180.0), 3600.0, (1800.0), 30.0);

      this.smoothingSetting = new DoubleSetting("Smoothing", (0.0), 0.9, 0.35, 0.05);

      this.humanizationSetting = new DoubleSetting("Humanization", 0.0, 100.0, (50.0), 1.0);
      this.movementFixSetting = new BooleanSetting("Movement Fix", true);
      stringArray = new String[]{"Auto", "Vanilla", null};

      stringArray[2] = "Off";
      this.sprintSetting = new ChoiceSetting("Sprint", "Auto", stringArray);

      this.placeDelaySetting = new DoubleSetting("Place Delay", (0.0), 5.0, (0.0), (1.0));
      this.maxPlacesPerSecondSetting = new DoubleSetting("Max Places Per Second", 4.0, 20.0, 8.0, 1.0);
      this.swingSetting = new ChoiceSetting("Swing", "Visible", "Visible", "Hidden");
      stringArray = new String[3];

      stringArray[0] = "Safe";
      stringArray[1] = "Prefer Listed";

      stringArray[2] = "Whitelist";
      this.blocksSetting = new ChoiceSetting("Blocks", "Safe", stringArray);
      this.blockListSetting = new StringSetting("Block List", "minecraft:cobblestone, minecraft:stone");
      stringArray = new String[]{"Off", null, null};

      stringArray[1] = "Grounded";
      stringArray[2] = "Vertical Motion";
      this.iceSetting = new ChoiceSetting("Ice", "Off", stringArray);

      this.iceMotionThresholdSetting = new DoubleSetting("Ice Motion Threshold", (0.0), (0.5), 0.08, 0.01);
      this.silentItemDisplaySetting = new BooleanSetting("Silent Item Display", false);
      this.restoreSlotSetting = new BooleanSetting("Restore Slot", true);
      this.edgeSneakSetting = new BooleanSetting("Edge Sneak", false);

      this.edgeDistanceSetting = new DoubleSetting("Edge Distance", 0.05, (0.6), (0.2), (0.05));

      this.sneakReleaseSetting = new DoubleSetting("Sneak Release", 0.0, 10.0, 2.0, (1.0));

      this.blockCounterSetting = new BooleanSetting("Block Counter", true);

      this.lowStockSetting = new DoubleSetting("Low Stock", (4.0), 64.0, 16.0, 1.0);
      this.placementPreviewSetting = new BooleanSetting("Placement Preview", true);

      this.diagnosticsSetting = new BooleanSetting("Diagnostics", false);
      this.intState6 = -1;
      this.intState3 = -1;
      this.scaffoldMode = ScaffoldMode.NORMAL;
      this.booleanState9 = true;

      this.longState2 = Long.MIN_VALUE;
      this.floatState5 = 80.0F;
      this.yaw2 = Float.NaN;
      this.blockPosList = new ArrayList<>();
      this.blockPosSet2 = new HashSet<>();
      this.blockPosSet = new HashSet<>();
      this.floatState2 = Float.NaN;

      this.longState4 = (-9223372036854775808L);

      this.longState = (-9223372036854775808L);

      this.intState7 = Integer.MIN_VALUE;
      this.longByBlockPos = new HashMap<>();
      this.integerByBlockPos = new HashMap<>();
      this.longByBlockPos2 = new HashMap<>();
      this.string2 = "";
      this.humanizedRandom = new HumanizedRandom();
      this.floatState8 = 1.0F;

      this.longState3 = Long.MIN_VALUE;
      this.longArrayDeque = new ArrayDeque<>();

      this.hudLayout = new HudLayout(0.0F, 0.0F, (92.0F), (30.0F));
      this.stringSet = Set.of();

      Setting[] settingArray = new Setting[33];

      settingArray[0] = this.modeSetting;
      settingArray[1] = this.tellyStyleSetting;

      settingArray[2] = this.shortTurnDelaySetting;

      settingArray[3] = this.longTurnDelaySetting;
      settingArray[4] = this.tellyOnlyHoldingJumpSetting;

      settingArray[5] = this.diagonalTellySetting;
      settingArray[6] = this.autoJumpSetting;

      settingArray[7] = this.pauseJumpWithBoostSetting;
      settingArray[8] = this.keepYSetting;
      settingArray[9] = this.keepYModeSetting;
      settingArray[10] = this.keepYHoldingUseSetting;
      settingArray[11] = this.rotationSetting;

      settingArray[12] = this.rotationSpeedSetting;
      settingArray[13] = this.smoothingSetting;
      settingArray[14] = this.humanizationSetting;
      settingArray[15] = this.movementFixSetting;
      settingArray[16] = this.sprintSetting;

      settingArray[17] = this.placeDelaySetting;
      settingArray[18] = this.maxPlacesPerSecondSetting;
      settingArray[19] = this.swingSetting;
      settingArray[20] = this.blocksSetting;
      settingArray[21] = this.blockListSetting;
      settingArray[22] = this.iceSetting;

      settingArray[23] = this.iceMotionThresholdSetting;
      settingArray[24] = this.silentItemDisplaySetting;

      settingArray[25] = this.restoreSlotSetting;

      settingArray[26] = this.edgeSneakSetting;

      settingArray[27] = this.edgeDistanceSetting;
      settingArray[28] = this.sneakReleaseSetting;
      settingArray[29] = this.blockCounterSetting;
      settingArray[30] = this.lowStockSetting;
      settingArray[31] = this.placementPreviewSetting;
      settingArray[32] = this.diagnosticsSetting;
      this.addSettings(settingArray);
      this.tellyStyleSetting.setVisibility(() -> this.equals2());
      this.shortTurnDelaySetting.setVisibility(() -> this.computeBoolean2());
      this.longTurnDelaySetting.setVisibility(() -> this.computeBoolean());
      this.tellyOnlyHoldingJumpSetting.setVisibility(() -> this.equals2());
      this.diagonalTellySetting.setVisibility(() -> this.equals2());
      this.autoJumpSetting.setVisibility(() -> this.equals2());
      this.pauseJumpWithBoostSetting.setVisibility(() -> this.computeBoolean3());
      this.keepYModeSetting.setVisibility(() -> this.keepYSetting.getValue());
      this.keepYHoldingUseSetting.setVisibility(() -> this.keepYSetting.getValue());
      this.blockListSetting.setVisibility(() -> this.valueOf());
      this.iceMotionThresholdSetting.setVisibility(() -> this.equals());
      this.edgeDistanceSetting.setVisibility(() -> this.edgeSneakSetting.getValue());
      this.sneakReleaseSetting.setVisibility(() -> this.edgeSneakSetting.getValue());
      this.lowStockSetting.setVisibility(() -> this.blockCounterSetting.getValue());
   }

   public static ArrayDeque<Long> getLongArrayDeque(ScaffoldModule scaffoldModule) {
      return scaffoldModule.longArrayDeque;
   }

   private void updateStateForPredictedEntityPath(PredictedEntityPath predictedEntityPath, float floatValue) {
      Iterator iterator = this.computeListForBox(getX4(this), this.z2, predictedEntityPath.computeBox(), floatValue, 0.3).iterator();

      while (iterator.hasNext()) {
         BlockPos blockPos3 = (BlockPos)iterator.next();
         this.updateStateForBlockPos(blockPos3, false);
         if (this.blockPosList.size() >= 10) {
            return;
         }
      }
   }

   public static void setLongState3(ScaffoldModule scaffoldModule, long longState32) {
      scaffoldModule.longState3 = longState32;
   }

   private Vec3d computeVec3dForClientPlayerEntity(ClientPlayerEntity clientPlayerEntity2) {
      if (this.vec3d != null) {
         return getVec3d(this);
      } else {
         return clientPlayerEntity2.getEyePos();
      }
   }

   public static int getIntState3(ScaffoldModule scaffoldModule) {
      return scaffoldModule.intState3;
   }

   public static void setStringSet(ScaffoldModule scaffoldModule, Set stringSet2) {
      scaffoldModule.stringSet = stringSet2;
   }

   private boolean testClientPlayerEntity3(ClientPlayerEntity clientPlayerEntity2) {
      if (getPauseJumpWithBoostSetting(this).getValue()) {
         if (clientPlayerEntity2.hasStatusEffect(cc.mochi.WorldRenderAccess.getJUMP_BOOST())) {
            return true;
         }
      }

      return false;
   }

   @Override
   public boolean checkCondition() {
      return false;
   }

   @EventHandler
   private void onItemUse(ItemUseEvent itemUseEvent) {
      if (this.booleanState3) {
         if (!this.isWorldUnavailable()) {
            ThreadLocalRandom.current().nextInt(14);
            if (mc.player.getMainHandStack().getItem() instanceof BlockItem) {
               itemUseEvent.cancel();
            }

            return;
         }
      } else {
         ThreadLocalRandom.current().nextInt(13);
      }
   }

   private boolean checkCondition4(int intValue, Integer integer, Integer integer2) {
      BlockPos blockPos3 = new BlockPos(integer, intValue, integer2);
      if (!this.blockPosSet2.contains(blockPos3)) {
         if (!BlockPlacementUtils.testWorld(cc.mochi.WorldRenderAccess.getWorld(mc), blockPos3)) {
            return false;
         }
      }

      return true;
   }

   public static void setVec3d(ScaffoldModule scaffoldModule, Vec3d vec3d2) {
      scaffoldModule.vec3d = vec3d2;
   }

   public static void setLongState2(ScaffoldModule scaffoldModule, long longState22) {
      scaffoldModule.longState2 = longState22;
   }

   public static void setBlockPos(ScaffoldModule scaffoldModule, BlockPos blockPos3) {
      scaffoldModule.blockPos = blockPos3;
   }

   public static ChoiceSetting getIceSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.iceSetting;
   }

   public static float getFloatState(ScaffoldModule scaffoldModule) {
      return scaffoldModule.floatState;
   }

   public static void setFloatState7(ScaffoldModule scaffoldModule, float floatState72) {
      scaffoldModule.floatState7 = floatState72;
   }

   private void updateState10(long longValue) {
      Iterator iterator = getLongByBlockPos(this).entrySet().iterator();

      while (iterator.hasNext()) {
         ThreadLocalRandom.current().nextInt(14);
         Entry entry = (Entry)iterator.next();
         long longValue2 = longValue - (Long)entry.getValue();

         if (longValue2 < 2L) {
         } else if (BlockPlacementUtils.isReplaceable(cc.mochi.WorldRenderAccess.getWorld(mc), (BlockPos)entry.getKey())) {
            int intValue = getIntegerByBlockPos(this).merge((BlockPos)entry.getKey(), 1, (integer, integer2) -> Integer.sum(integer, integer2));
            if (intValue >= 3) {
               Map longByBlockPos22 = getLongByBlockPos22(this);
               BlockPos key = (BlockPos)entry.getKey();

               longByBlockPos22.put(key, longValue + (40L));
               this.integerByBlockPos.remove(entry.getKey());
            }

            iterator.remove();
         } else {
            if (longValue2 >= (20L)) {
               this.integerByBlockPos.remove(entry.getKey());
               iterator.remove();
            }
         }
      }

      this.longByBlockPos2.values().removeIf(objectValue -> checkCondition5(longValue, objectValue));
   }

   public static ClientWorld getClientWorld(ScaffoldModule scaffoldModule) {
      return scaffoldModule.clientWorld;
   }

   public static float getFloatState8(ScaffoldModule scaffoldModule) {
      return scaffoldModule.floatState8;
   }

   private float[] computeFloatArrayForClientPlayerEntity(ClientPlayerEntity clientPlayerEntity2, PredictedEntityPath predictedEntityPath, float floatValue) {
      int intValue;

      float[] floatArray = new float[]{floatValue, 0.0F};

      floatArray[1] = this.computeFloat();
      float[] floatArray2 = floatArray;
      if (getScaffoldPlacement(this) != null) {
         floatArray = new float[]{this.scaffoldPlacement.getYaw(), 0.0F};

         floatArray[1] = this.scaffoldPlacement.getPitch2();
      } else {
         floatArray = null;
      }

      float[] floatArray3 = floatArray;
      if (this.scaffoldMode == ScaffoldMode.GROUND) {
         label162: {
            if (getBooleanState6(this)) {
               if (!getBooleanState9(this)) {
                  intValue = 1;
                  break label162;
               }
            } else {
               ThreadLocalRandom.current().nextInt(17);
            }

            intValue = 0;
         }

         int intValue2 = intValue;
         if (floatArray3 != null) {
            if ((intValue2 != 0 || this.blockPosSet.contains(getScaffoldPlacement(this).getCell2())) && !this.testClientPlayerEntity2(clientPlayerEntity2, floatValue)) {
               this.string2 = intValue2 != 0 ? "pacing takeoff" : "placing before takeoff";
               return floatArray3;
            }
         }

         return floatArray2;
      } else {
         double doubleValue2 = getRotationSpeedSetting(this).getValue() * 0.05;
         int intValue3 = predictedEntityPath != null && predictedEntityPath.getLandTick() >= 0 ? predictedEntityPath.getLandTick() : 40;
         if (getScaffoldMode(this) == ScaffoldMode.FORWARD) {
            if (getBlockPosList(this).isEmpty() || floatArray3 == null) {
               this.string2 = this.blockPosList.isEmpty() ? "landing covered" : "no face in reach yet";
               return floatArray2;
            }

            int intValue4 = this.computeInt2();
            float floatState62 = this.floatState6;
            float floatState72 = getFloatState7(this);
            float floatValue2 = floatArray3[0];

            int intValue5 = BlockPlacementUtils.max(floatState62, floatState72, floatValue2, floatArray3[1], doubleValue2) + intValue4;
            float floatValue3 = floatArray3[0];

            floatState72 = floatArray3[1];
            float floatValue4 = floatArray2[0];

            int intValue6 = BlockPlacementUtils.max(floatValue3, floatState72, floatValue4, floatArray2[1], doubleValue2) + intValue4;
            int intValue7 = intValue5 + 1;
            int intValue8 = this.blockPosList.size();
            int intValue9 = this.placeDelaySetting.intValue();

            int intValue10 = BlockPlacementUtils.computeInt(intValue3, intValue7, intValue8, intValue9, intValue6, 1);
            int intValue11;
            if (getTellyStyleSetting(this).equals("Short")) {
               intValue11 = getShortTurnDelaySetting(this).intValue();
            } else {
               intValue11 = getLongTurnDelaySetting(this).intValue();
            }

            int intValue112 = intValue11;
            if (this.intState8 < intValue112 + getIntState4(this) && intValue10 > 0) {
               String string3 = intValue10 < intValue112 - getIntState8(this) ? " (early turn)" : "";
               int intState82 = getIntState8(this);
               setString2(this, "forward " + intState82 + "/" + intValue112 + string3);
               return floatArray2;
            }

            setScaffoldMode(this, ScaffoldMode.TURN);
         }

         if (this.scaffoldMode == ScaffoldMode.RETURN && !getBlockPosList(this).isEmpty() && floatArray3 != null) {
            setScaffoldMode(this, ScaffoldMode.TURN);
         }

         if (this.scaffoldMode == ScaffoldMode.TURN) {
            if (!getBlockPosList(this).isEmpty()) {
               if (floatArray3 != null) {
                  ThreadLocalRandom.current().nextInt(8);
                  if (getScaffoldPlacement(this).getReady2()) {
                     setFloatState5(this, MathHelper.clamp(getScaffoldPlacement(this).getPitch2(), (60.0F), 88.0F));
                  }

                  return floatArray3;
               }

               ThreadLocalRandom.current().nextInt(11);
            }

            if (!getBlockPosList(this).isEmpty()) {
               setString2(this, "no face in reach");
            }

            setScaffoldMode(this, ScaffoldMode.RETURN);
         }

         return floatArray2;
      }
   }

   private static Vec3d createVec3d(ClientPlayerEntity clientPlayerEntity2, Box box) {
      return new Vec3d(cc.mochi.WorldRenderAccess.getX(box.getCenter()), cc.mochi.WorldRenderAccess.getMinY(box) + (clientPlayerEntity2.getEyeY() - clientPlayerEntity2.getY()), box.getCenter().z);
   }

   private boolean testClientPlayerEntity4(ClientPlayerEntity clientPlayerEntity2) {
      String selected = getIceSetting(this).getSelected();
      switch (selected.hashCode()) {
         case -1330760800:
            if (selected.equals("Vertical Motion")) {
               return (Math.abs(cc.mochi.WorldRenderAccess.getY(clientPlayerEntity2.getVelocity())) <= this.iceMotionThresholdSetting.getValue());
            }

            break;
         case 570950790:

            if (selected.equals("Grounded")) {
               return clientPlayerEntity2.isOnGround();
            }
      }

      ThreadLocalRandom.current().nextInt(7);
      return false;
   }

   private Double computeDoubleForClientPlayerEntity(ClientPlayerEntity clientPlayerEntity2, Vec3d vec3d2, boolean booleanValue) {
      ClientWorld world15 = cc.mochi.WorldRenderAccess.getWorld(mc);

      List boxes22 = BlockPlacementUtils.computePredictedEntityPathForClientPlayerEntity(clientPlayerEntity2, world15, vec3d2, booleanValue, false, (0.0F), (Double.NaN), 40).getBoxes22();
      int intValue = MathHelper.floor(clientPlayerEntity2.getY() - 0.001);
      int intValue2 = intValue;

      while (true) {
         if (intValue2 < intValue - 6) {
            ThreadLocalRandom.current().nextInt(5);

            return null;
         }

         ThreadLocalRandom.current().nextInt(17);

         int intValue3 = 1;

         while (true) {
            if (intValue3 >= boxes22.size()) {
               return (double)intValue2;
            }

            double minY = ((Box)boxes22.get(intValue3)).minY;
            double intValue22 = (double)intValue2;

            if (minY < intValue22 - (1.0E-6)) {
               if (intValue3 < 0) {
                  return (double)intValue2;
               }

               Vec3d center = ((Box)boxes22.get(intValue3)).getCenter();

               BlockPos blockPos3 = BlockPos.ofFloored(center.x, (double)(intValue2 - 1), cc.mochi.WorldRenderAccess.getZ(center));
               ClientWorld world3 = cc.mochi.WorldRenderAccess.getWorld(mc);

               List list = BlockPlacementUtils.computeListForWorld(world3, blockPos3, 3, objectValue -> this.testBlockPos((BlockPos)objectValue), Set.of());
               if (!list.isEmpty()) {
                  if (list.size() + 1 <= intValue3) {
                     return (double)intValue2;
                  }

                  ThreadLocalRandom.current().nextInt(4);
               }

               intValue2--;
               break;
            }

            intValue3++;
         }
      }
   }

   public static String getLabel(ScaffoldMode scaffoldMode2) {
      return scaffoldMode2.label;
   }

   private Vec3d computeVec3dForBox(Box box) {
      Vec3d center = box.getCenter();
      int intValue = BlockPlacementUtils.floor(this.doubleValue);
      if (BlockPlacementUtils.testWorld(cc.mochi.WorldRenderAccess.getWorld(mc), BlockPos.ofFloored(center.x, (double)intValue, cc.mochi.WorldRenderAccess.getZ(center)))) {
         return center;
      } else {
         Vec3d vec3d2 = center;

         double doubleValue52 = (1.7976931348623157E308);
         double[] doubleArray = new double[]{box.minX + 0.001, cc.mochi.WorldRenderAccess.getMaxX(box) - 0.001};
         int length = doubleArray.length;
         int intValue2 = 0;

         while (intValue2 < length) {
            double doubleValue3 = doubleArray[intValue2];
            double[] doubleArray2 = new double[]{box.minZ + 0.001, 0.0};

            double maxZ = cc.mochi.WorldRenderAccess.getMaxZ(box);

            doubleArray2[1] = maxZ - (0.001);
            double[] doubleArray22 = doubleArray2;
            int length2 = doubleArray22.length;

            for (int intValue3 = 0; intValue3 < length2; intValue3++) {
               double doubleValue4 = doubleArray22[intValue3];
               BlockPos blockPos3 = BlockPos.ofFloored(doubleValue3, (double)intValue, doubleValue4);
               if (BlockPlacementUtils.testWorld(mc.world, blockPos3)) {
                  double x = (double)blockPos3.getX();

                  Vec3d vec3d3 = new Vec3d(x + (0.5), cc.mochi.WorldRenderAccess.getY(center), (double)blockPos3.getZ() + 0.5);
                  double doubleValue5 = vec3d3.squaredDistanceTo(center);
                  if (doubleValue5 < doubleValue52) {
                     doubleValue52 = doubleValue5;
                     vec3d2 = vec3d3;
                  }
               }
            }

            intValue2++;

            ThreadLocalRandom.current().nextInt(3);
         }

         return vec3d2;
      }
   }

   private void updateStateForBlockPos(BlockPos blockPos3, boolean booleanValue) {
      if (this.blockPosSet2.contains(blockPos3)) {
         if (booleanValue) {
            this.blockPosSet.add(blockPos3);
         }
      } else {
         ClientWorld world12 = cc.mochi.WorldRenderAccess.getWorld(mc);

         for (Iterator iterator = BlockPlacementUtils.computeListForWorld(world12, blockPos3, 3, objectValue -> this.testBlockPos((BlockPos)objectValue), this.blockPosSet2).iterator(); iterator.hasNext(); ) {
            BlockPos blockPos4 = (BlockPos)iterator.next();
            if (getBlockPosSet2(this).add(blockPos4)) {
               getBlockPosList(this).add(blockPos4);
            }

            if (booleanValue) {
               getBlockPosSet(this).add(blockPos4);
            }
         }
      }
   }

   public static BlockPos getBlockPos2(ScaffoldModule scaffoldModule) {
      return scaffoldModule.blockPos2;
   }

   private float[] computeFloatArray() {
      if (this.scaffoldPlacement != null) {
         if (this.scaffoldPlacement.getReady2()) {
            setFloatState5(this, MathHelper.clamp(getScaffoldPlacement(this).getPitch2(), 60.0F, 88.0F));
         }

         return new float[]{this.scaffoldPlacement.getYaw(), getScaffoldPlacement(this).getPitch2()};
      } else {
         float[] floatArray;
         if (this.booleanState3) {
            floatArray = new float[]{this.floatState6, this.floatState7};

            ThreadLocalRandom.current().nextInt(6);
         } else {
            floatArray = null;
         }

         return floatArray;
      }
   }

   public static DoubleSetting getHumanizationSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.humanizationSetting;
   }

   @EventHandler
   private void onDisconnect(DisconnectEvent disconnectEvent) {
      this.updateState2(false);
      this.updateState15();
   }

   public static void setYaw3(ScaffoldModule scaffoldModule, float yaw32) {
      scaffoldModule.yaw3 = yaw32;
   }

   private int computeInt2() {
      double value = this.smoothingSetting.getValue();

      byte byteValue;
      if (value > (0.0)) {
         byteValue = 1;
      } else {
         byteValue = 0;
      }

      return byteValue + (this.humanizationSetting.getValue() > 0.0 ? 1 : 0);
   }

   public static int getIntState4(ScaffoldModule scaffoldModule) {
      return scaffoldModule.intState4;
   }

   @Override
   public void onEnable() {
      this.updateState15();
   }

   public static DoubleSetting getShortTurnDelaySetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.shortTurnDelaySetting;
   }

   public static boolean getBooleanState3(ScaffoldModule scaffoldModule) {
      return scaffoldModule.booleanState3;
   }

   public static float getFloatState2(ScaffoldModule scaffoldModule) {
      return scaffoldModule.floatState2;
   }

   private void updateStateForPredictedEntityPath2(PredictedEntityPath predictedEntityPath, int intValue, boolean booleanValue) {
      List boxes22 = predictedEntityPath.getBoxes22();
      int intValue2 = BlockPlacementUtils.floor(getDoubleValue(this));
      Vec3d center2 = this.computeVec3dForBox((Box)boxes22.get(0));

      int intValue3 = 0;

      for (; intValue3 <= intValue && intValue3 < boxes22.size(); intValue3++) {
         ThreadLocalRandom.current().nextInt(5);
         Box box = (Box)boxes22.get(intValue3);
         double minY5 = cc.mochi.WorldRenderAccess.getMinY(box);
         double doubleValue2 = this.doubleValue;

         if (minY5 < doubleValue2 - (0.001)) {
            break;
         }

         Vec3d center = box.getCenter();
         if (BlockPlacementUtils.testWorld5(cc.mochi.WorldRenderAccess.getWorld(mc), box, getDoubleValue(this))) {
            center2 = this.computeVec3dForBox(box);
         } else {
            for (int[] intArray : (java.lang.Iterable<int[]>)(java.lang.Iterable<?>)(BlockPlacementUtils.computeList(center2.x, cc.mochi.WorldRenderAccess.getZ(center2), cc.mochi.WorldRenderAccess.getX(center), cc.mochi.WorldRenderAccess.getZ(center)))) {
               int intValue4 = intArray[0];

               BlockPos blockPos3 = new BlockPos(intValue4, intValue2, intArray[1]);
               if (!(BlockPlacementUtils.testWorld(mc.world, blockPos3))) {
                  this.updateStateForBlockPos(blockPos3, booleanValue);
                  int intValue5 = this.blockPosList.size();

                  if (intValue5 >= 10) {
                     return;
                  }
               }
            }

            center2 = center;
         }
      }
   }

   private void updateState11(boolean booleanValue) {
      if (booleanValue && !this.blockPosList.isEmpty()) {
         if (getScaffoldPlacement(this) != null) {
            setBlockPos(this, getScaffoldPlacement(this).getCell2());
            this.blockPos2 = getScaffoldPlacement(this).getSupport2();
            this.direction = this.scaffoldPlacement.getFace();
         } else {
            ThreadLocalRandom.current().nextInt(7);
         }
      } else {
         setBlockPos(this, null);
      }
   }

   @EventHandler(
      priority = -50
   )
   private void onTick(TickEvent tickEvent) {
      int intValue;
      int intValue2;

      if (!this.isWorldUnavailable()) {
         ClientPlayerEntity player = mc.player;
         if (this.clientPlayerEntity != null && (player != this.clientPlayerEntity || cc.mochi.WorldRenderAccess.getWorld(mc) != this.clientWorld)) {
            this.updateState2(false);
            this.updateState15();
         }

         int intValue3 = getIntState(this);

         this.intState = intValue3 + 1;
         if (player.isAlive() && !player.isSpectator() && !player.getAbilities().flying && !player.hasVehicle()) {
            if (cc.mochi.WorldRenderAccess.getCurrentScreen(mc) == null) {
               long currentTick22 = ActionSchedulers.getCurrentTick22();
               if (!getBooleanState2(this)) {
                  setFloatState6(this, player.getYaw());
                  setFloatState7(this, player.getPitch());
               }

               long longState6 = this.longState;

               if (longState6 != (-9223372036854775808L) && getLongState(this) < currentTick22) {
                  this.longState = Long.MIN_VALUE;
               }

               this.updateState10(currentTick22);
               int intState32 = this.computeIntForClientPlayerEntity(player);
               if (intState32 < 0) {
                  this.updateState3("no usable blocks");
                  return;
               }

               ThreadLocalRandom.current().nextInt(11);
               ItemStack stack = player.getInventory().getStack(intState32);
               this.updateStateForClientPlayerEntity4(player);
               this.updateStateForClientPlayerEntity6(player);
               int intValue5 = computeInt(cc.mochi.WorldRenderAccess.getOptions(mc).forwardKey.isPressed(), cc.mochi.WorldRenderAccess.getOptions(mc).backKey.isPressed());
               int intValue6 = computeInt(cc.mochi.WorldRenderAccess.getLeftKey(mc.options).isPressed(), cc.mochi.WorldRenderAccess.getRightKey(cc.mochi.WorldRenderAccess.getOptions(mc)).isPressed());
               int intValue7 = intValue5 == 0 && intValue6 == 0 ? 0 : 1;
               float floatValue = this.computeFloatForClientPlayerEntity(player);
               float floatValue2 = MovementInputOverride.computeFloat(floatValue, intValue5, intValue6);
               Vec3d vec3d2 = BlockPlacementUtils.computeVec3d(floatValue, intValue5, intValue6);
               boolean onGround = player.isOnGround();
               if (onGround) {
                  ThreadLocalRandom.current().nextInt(9);
                  this.x4 = player.getX();
                  this.z2 = player.getZ();
               } else {
                  ThreadLocalRandom.current().nextInt(14);
               }

               float yaw = player.getYaw();
               int[] intArray;
               if (intValue7 != 0 && getMovementFixSetting(this).getValue() && RotationManager.computeVec3d(this) != null) {
                  intArray = MovementInputOverride.computeIntArray(floatValue, intValue5, intValue6, yaw);
               } else {
                  intArray = new int[2];

                  intArray[0] = intValue5;

                  intArray[1] = intValue6;
               }

               Vec3d vec3d3;
               label456: {
                  int[] intArray2 = intArray;

                  vec3d3 = BlockPlacementUtils.computeVec3d(yaw, intArray2[0], intArray2[1]);
                  if (player.isSprinting()) {
                     if (intArray2[0] > 0) {
                        intValue = 1;
                        break label456;
                     }
                  }

                  intValue = 0;
               }

               int intValue4 = intValue;
               this.updateStateForClientPlayerEntity2(player, onGround, (intValue7 != 0), vec3d3, (intValue4 != 0));
               boolean pressed = cc.mochi.WorldRenderAccess.getJumpKey(mc.options).isPressed();
               this.updateState9(floatValue2, (intValue7 != 0), onGround, currentTick22);
               int intValue9 = this.equals2() && intValue7 != 0 && (!this.tellyOnlyHoldingJumpSetting.getValue() || pressed) && !getBooleanState8(this) ? 1 : 0;
               this.updateStateForClientPlayerEntity(player, (intValue9 != 0), onGround);
               Vec3d vec3d4 = this.computeVec3dForClientPlayerEntity(player);
               getBlockPosList(this).clear();
               getBlockPosSet2(this).clear();
               this.blockPosSet.clear();
               setScaffoldPlacement(this, null);
               setBooleanState6(this, false);
               this.booleanState9 = true;
               PredictedEntityPath predictedEntityPath = null;
               if (intValue9 != 0 && getScaffoldMode(this) != ScaffoldMode.GROUND) {
                  predictedEntityPath = BlockPlacementUtils.computePredictedEntityPathForClientPlayerEntity(player, mc.world, vec3d3, (intValue4 != 0), false, (0.0F), getDoubleValue(this), 40);
                  this.updateStateForPredictedEntityPath(predictedEntityPath, floatValue2);
               }

               PredictedEntityPath predictedEntityPath2;
               if (predictedEntityPath != null) {
                  predictedEntityPath2 = predictedEntityPath;
               } else {
                  ClientWorld world = cc.mochi.WorldRenderAccess.getWorld(mc);
                  double doubleValue3 = getDoubleValue(this);

                  predictedEntityPath2 = BlockPlacementUtils.computePredictedEntityPathForClientPlayerEntity(player, world, vec3d3, (intValue4 != 0), false, 0.0F, doubleValue3, 7);
               }

               PredictedEntityPath predictedEntityPath22 = predictedEntityPath2;
               if (predictedEntityPath == null) {
                  this.updateStateForPredictedEntityPath2(predictedEntityPath22, 3, true);
                  this.updateStateForPredictedEntityPath2(predictedEntityPath22, 7, false);
               } else {
                  getBlockPosSet(this).addAll(this.blockPosList);
               }

               if (intValue9 != 0 && this.scaffoldMode == ScaffoldMode.GROUND && intValue7 != 0) {
                  ClientWorld world2 = mc.world;

                  double doubleValue5 = getDoubleValue(this);

                  PredictedEntityPath predictedEntityPath4 = BlockPlacementUtils.computePredictedEntityPathForClientPlayerEntity(player, world2, vec3d2, true, true, floatValue2, doubleValue5, 40);
                  setBooleanState6(this, this.testPredictedEntityPath(predictedEntityPath4));
                  this.booleanState9 = ((getBooleanState6(this) && !this.testClientPlayerEntity(player, predictedEntityPath4, floatValue2, currentTick22) ? 0 : 1) != 0);
               }

               int byteValue3;
               if (intValue9 == 0) {
                  byteValue3 = !this.blockPosList.isEmpty() ? 1 : 0;
               } else if (this.scaffoldMode == ScaffoldMode.GROUND) {
                  byte byteValue;
                  if (!getBooleanState6(this) && this.blockPosSet.isEmpty()) {
                     byteValue = 0;
                  } else {
                     byteValue = 1;

                     ThreadLocalRandom.current().nextInt(9);
                  }

                  byteValue3 = byteValue;
               } else {
                  byteValue3 = !getBooleanState5(this) && getBlockPosList(this).isEmpty() ? 0 : 1;
               }

               label414: {
                  setIntState2(this, byteValue3 != 0 ? 0 : this.intState2 + 1);
                  if (byteValue3 == 0) {
                     if (!this.booleanState3 || getIntState2(this) > 3) {
                        intValue2 = 0;
                        break label414;
                     }
                  }

                  intValue2 = 1;
               }

               int intValue22 = intValue2;

               longState6 = 1251755345L;

               intValue3 = 1251755345;
               byte byteValue2 = 0;
               if (intValue22 != 0 && cc.mochi.InventoryUtils.computeInt() != intState32 && cc.mochi.WorldRenderAccess.getInteractionManager(mc) != null && CombatTickBudget.checkCondition2()) {
                  this.updateState12(intState32);

                  longState6 = 100160797L;
                  byteValue2 = 1;
               }

               int intValue12 = getBooleanState7(this) && this.floatState > 2.0F && !Float.isNaN(getFloatState2(this)) && Math.abs(this.floatState - this.floatState2) < 0.001F ? 1 : 0;
               this.string2 = "";
               if (intValue22 != 0 && !this.blockPosList.isEmpty()) {
                  if (intValue12 != 0) {
                     this.string2 = "varying the turn";
                  } else {
                     this.updateStateForClientPlayerEntity3(player, intState32, vec3d4, currentTick22, (byteValue2 != 0));
                  }
               }

               Vec3d vec3d5 = createVec3d(player, predictedEntityPath22.get(1));
               float floatValue3 = intValue7 != 0 && getMovementFixSetting(this).getValue() ? floatValue2 : (Float.NaN);
               if (intValue22 != 0 && !this.blockPosList.isEmpty()) {
                  this.scaffoldPlacement = this.computeScaffoldPlacementForClientPlayerEntity(player, vec3d5, stack, floatValue3);
               }

               if (this.string2.isEmpty()) {
                  String string22;
                  if (intValue22 == 0) {
                     string22 = "no gap ahead";
                  } else if (getBlockPosList(this).isEmpty()) {
                     string22 = "footing ok";
                  } else if (this.scaffoldPlacement == null) {
                     string22 = "no face to place against";
                  } else if (getScaffoldPlacement(this).getReady2()) {
                     ThreadLocalRandom.current().nextInt(12);
                     string22 = "aim set";
                  } else {
                     string22 = "turning to the face";
                  }

                  setString2(this, string22);
               }

               double doubleValue2 = getHumanizationSetting(this).getValue() / 100.0;
               if (!this.blockPosSet.isEmpty()) {
                  this.intState5 = 0;
               } else if (intValue22 != 0 && !this.booleanState4 && !getBooleanState3(this) && doubleValue2 > 0.0) {
                  double doubleValue4 = (double)this.humanizedRandom.computeLong3(40.0, 40.0 + 200.0 * doubleValue2);

                  setIntState5(this, (int)Math.round(doubleValue4 / (50.0)));
               }

               setBooleanState4(this, (intValue22 != 0));
               float[] floatArray = null;
               if (intValue22 != 0 && getIntState5(this) > 0) {
                  intValue3 = getIntState5(this);

                  setIntState5(this, intValue3 - 1);
                  this.string2 = "reacting";
               } else if (intValue22 != 0) {
                  floatArray = intValue9 != 0 ? this.computeFloatArrayForClientPlayerEntity(player, predictedEntityPath, floatValue2) : this.computeFloatArray();
               }

               if (floatArray != null) {
                  BlockPos blockPos3 = getScaffoldPlacement(this) != null && getScaffoldPlacement(this).getReady2() ? this.scaffoldPlacement.getCell2() : null;
                  BiPredicate biPredicate = (objectValue, objectValue2) -> this.testBlockPos2(blockPos3, player, vec3d5, stack, (Float)objectValue, (Float)objectValue2);
                  float floatValue4 = floatArray[0];

                  this.updateStateForClientPlayerEntity7(player, floatValue4, floatArray[1], ((getScaffoldPlacement(this) != null && this.blockPosSet.contains(getScaffoldPlacement(this).getCell2()) ? 1 : 0) != 0), (intValue12 != 0), biPredicate);
               } else if (this.booleanState3 && (intValue22 == 0 || getIntState5(this) <= 0)) {
                  this.updateState13();
               }

               this.updateState11((intValue22 != 0));
               this.updateStateForClientPlayerEntity8(player, (intValue9 != 0), onGround, (intValue7 != 0), floatValue2, vec3d2, (intValue22 != 0));
               return;
            }
         }

         this.updateState3("paused");
      }
   }

   private void updateStateForVec3d(long longState42, int intValue, Vec3d vec3d2, Box box, BlockPos blockPos3) {
      ClientPlayerEntity player = mc.player;
      if (this.isEnabled()) {
         ThreadLocalRandom.current().nextInt(10);

         if (player != null) {
            if (player == this.clientPlayerEntity) {
               if (mc.world == getClientWorld(this) && ActionSchedulers.getCurrentTick22() == longState42) {
                  if (cc.mochi.WorldRenderAccess.getCurrentScreen(mc) == null) {
                     if (mc.interactionManager != null) {
                        if (player.isAlive() && !player.isUsingItem() && cc.mochi.InventoryUtils.computeInt() == intValue && RotationManager.computeVec3d(this) != null) {
                           if (CombatTickBudget.checkCondition4()) {
                              if (box.union(player.getBoundingBox()).intersects(new Box(blockPos3))) {
                                 setString2(this, "next tick (cell in this tick's motion)");
                                 return;
                              }

                              BlockHitTarget blockHitTarget = this.computeBlockHitTargetForClientPlayerEntity(player, vec3d2, player.getMainHandStack());
                              if (blockHitTarget != null) {
                                 if (blockHitTarget.getCell().equals(blockPos3)) {
                                    this.updateStateForClientPlayerEntity5(player, blockHitTarget, longState42);
                                    return;
                                 }
                              }

                              return;
                           }
                        }
                     }
                  } else {
                     ThreadLocalRandom.current().nextInt(5);
                  }
               }
            }
         }
      }
   }

   private static Vec3d computeVec3dForVec3d(Vec3d vec3d2) {
      return vec3d2;
   }

   public static void setIntState3(ScaffoldModule scaffoldModule, int intState32) {
      scaffoldModule.intState3 = intState32;
   }

   private void updateStateForClientPlayerEntity6(ClientPlayerEntity clientPlayerEntity2) {
      if (getRotationSetting(this).equals("Legit")) {
         if (this.booleanState3) {
            if (!Float.isNaN(this.yaw2)) {
               this.yaw3 = this.yaw3 + cc.mochi.RotationMath.wrapDegrees(getYaw2(this), clientPlayerEntity2.getYaw());
               return;
            }
         }

         this.yaw3 = clientPlayerEntity2.getYaw();
      }
   }

   public static Map<BlockPos, Long> getLongByBlockPos22(ScaffoldModule scaffoldModule) {
      return scaffoldModule.longByBlockPos2;
   }

   public static BooleanSetting getDiagonalTellySetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.diagonalTellySetting;
   }

   public static long getLongState(ScaffoldModule scaffoldModule) {
      return scaffoldModule.longState;
   }

   public static DoubleSetting getLowStockSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.lowStockSetting;
   }

   public static void setClientPlayerEntity(ScaffoldModule scaffoldModule, ClientPlayerEntity clientPlayerEntity2) {
      scaffoldModule.clientPlayerEntity = clientPlayerEntity2;
   }

   private static boolean checkCondition5(long longValue, Long objectValue) {
      byte byteValue;
      if (objectValue <= longValue) {
         byteValue = 1;
      } else {
         byteValue = 0;

         ThreadLocalRandom.current().nextInt(17);

         ThreadLocalRandom.current().nextInt(12);
      }

      return (byteValue != 0);
   }

   public static void setFloatState4(ScaffoldModule scaffoldModule, float floatState42) {
      scaffoldModule.floatState4 = floatState42;
   }

   public static void setFloatState6(ScaffoldModule scaffoldModule, float floatState62) {
      scaffoldModule.floatState6 = floatState62;
   }

   public static void setIntState2(ScaffoldModule scaffoldModule, int intState22) {
      scaffoldModule.intState2 = intState22;
   }

   private float computeFloatForClientPlayerEntity(ClientPlayerEntity clientPlayerEntity2) {
      if (this.rotationSetting.equals("Silent")) {
         float yaw;
         if (RotationManager.computeVec3d(this) != null) {
            yaw = RotationManager.computeFloat6();
         } else {
            ThreadLocalRandom.current().nextInt(3);
            yaw = clientPlayerEntity2.getYaw();
         }

         return yaw;
      } else {
         return this.yaw3;
      }
   }

   public static String getString(ScaffoldModule scaffoldModule) {
      return scaffoldModule.string;
   }

   @Override
   public float getFloatConstant2() {
      return (92.0F);
   }

   public static Set<String> getStringSet(ScaffoldModule scaffoldModule) {
      return scaffoldModule.stringSet;
   }

   @Override
   public void updateState() {
      HudLayout hudLayout2 = getHudLayout(this);

      hudLayout2.setAlignmentAndInsets(HudHorizontalAlignment.CENTRE, HudVerticalAlignment.BOTTOM, (0.0F), 64.0F);
   }

   public static BooleanSetting getSilentItemDisplaySetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.silentItemDisplaySetting;
   }

   public static boolean getBooleanState5(ScaffoldModule scaffoldModule) {
      return scaffoldModule.booleanState5;
   }

   @EventHandler
   private void onAfterMovement(MovementSendEvent.After after) {
      label34:
      if (getBooleanState2(this)) {
         if (after.yaw() == this.floatState6) {
            ThreadLocalRandom.current().nextInt(8);
            if (after.pitch() == getFloatState7(this)) {
               break label34;
            }
         }

         this.floatState = Math.abs(after.yaw() - this.floatState6);

         setBooleanState7(this, true);
      }

      this.booleanState2 = true;
      this.floatState6 = after.yaw();
      this.floatState7 = after.pitch();
      this.vec3d = after.sentEye();
   }

   public static Vec3d getVec3d(ScaffoldModule scaffoldModule) {
      return scaffoldModule.vec3d;
   }

   @Override
   public float getFloatConstant() {
      return 30.0F;
   }

   public static ClientPlayerEntity getClientPlayerEntity(ScaffoldModule scaffoldModule) {
      return scaffoldModule.clientPlayerEntity;
   }

   private boolean testBlockPos2(BlockPos blockPos3, ClientPlayerEntity clientPlayerEntity2, Vec3d vec3d2, ItemStack itemStack, Float objectValue, Float objectValue2) {
      if (blockPos3 != null) {
         if (!this.testClientPlayerEntity6(clientPlayerEntity2, vec3d2, itemStack, objectValue, objectValue2, blockPos3)) {
            return false;
         }
      }

      return true;
   }

   public static int getIntState6(ScaffoldModule scaffoldModule) {
      return scaffoldModule.intState6;
   }

   private void updateStateForClientPlayerEntity7(ClientPlayerEntity clientPlayerEntity2, float floatValue, float floatValue2, boolean booleanValue, boolean booleanValue2, BiPredicate biPredicate) {
      float floatValue3 = cc.mochi.RotationMath.wrapDegrees(this.floatState6, floatValue);
      float floatValue4 = floatValue2 - this.floatState7;
      double doubleValue2 = Math.hypot((double)floatValue3, (double)floatValue4);
      double value;
      if (booleanValue) {
         value = 0.0;
      } else {
         value = this.humanizationSetting.getValue() / 100.0;

         ThreadLocalRandom.current().nextInt(4);
      }

      double value3 = value;
      double doubleValue3 = Math.hypot((double)getFloatState3(this), (double)getFloatState4(this));
      double doubleValue52 = 1.0;
      if (!booleanValue) {
         value = this.smoothingSetting.getValue();

         if (value > (0.0)) {
            double value2 = getSmoothingSetting(this).getValue();
            HumanizedRandom humanizedRandom2 = this.humanizedRandom;

            double doubleValue5 = 1.0 - value2 * humanizedRandom2.computeDouble4((0.82), (1.0), 0.05);
            if (doubleValue2 * (1.0 - doubleValue5) > 15.0) {
               doubleValue52 = doubleValue5;
            }
         }
      }

      if (value3 > 0.0) {
         if (doubleValue2 > (0.001)) {
            double doubleValue6 = Math.max(doubleValue3 * (2.6), 30.0 + (1.0 - value3) * 60.0);
            doubleValue52 = Math.min(doubleValue52, doubleValue6 / doubleValue2);
         }
      }

      float floatState32 = (float)((double)floatValue3 * doubleValue52);
      float floatState42 = (float)((double)floatValue4 * doubleValue52);

      if (value3 > (0.0)) {
         if (doubleValue2 > 30.0 && doubleValue3 < 1.0) {
            this.floatState8 = this.humanizedRandom.checkCondition(0.5) ? (1.0F) : ((-1.0F));
         }

         value = doubleValue2 * ((1.0) - doubleValue52);

         if (value > (4.0)) {
            double floatState82 = (double)getFloatState8(this);

            floatState42 += (float)(floatState82 * Math.min((3.0), (double)Math.abs(floatState32) * 0.05) * value3);
         } else {
            if (doubleValue2 < (0.5)) {
               double doubleValue7 = (double)System.currentTimeMillis() / 1000.0;
               float floatValue7 = (float)(getHumanizedRandom(this).sample(doubleValue7 * 1.3) * 0.35 * value3);
               float floatValue8 = (float)(getHumanizedRandom(this).sample(doubleValue7 * 1.7 + 40.0) * 0.35 * 0.7 * value3);
               if (biPredicate.test(getFloatState6(this) + floatState32 + floatValue7, this.floatState7 + floatState42 + floatValue8)) {
                  floatState32 += floatValue7;
                  floatState42 += floatValue8;
               }
            }
         }
      }

      setFloatState3(this, floatState32);
      setFloatState4(this, floatState42);
      floatState32 += this.floatState6;
      floatState42 = cc.mochi.RotationMath.clamp(this.floatState7 + floatState42);
      if (booleanValue2 && Math.abs(floatState32 - this.floatState6) < (0.01F) && Math.abs(floatState42 - getFloatState7(this)) < 0.01F) {
         float floatValue9 = cc.mochi.RotationMath.computeFloat2((Double)mc.options.getMouseSensitivity().getValue());
         HumanizedRandom humanizedRandom3 = getHumanizedRandom(this);

         floatState32 += humanizedRandom3.checkCondition((0.5)) ? floatValue9 : -floatValue9;
      }

      Vec3d eyePos = clientPlayerEntity2.getEyePos();
      Vec3d vec3d2 = cc.mochi.RotationMath.computeVec3d(floatState32, floatState42);

      Vec3d vec3d3 = eyePos.add(vec3d2.multiply((8.0)));
      ActionPriority high = ActionPriority.HIGH;
      Supplier supplier = () -> computeVec3dForVec3d(vec3d3);
      RotationProfile rotationProfile = RotationProfile.createRotationProfile().withMaxRotationSpeed(getRotationSpeedSetting(this).getValue()).withSilentAim(getRotationSetting(this).equals("Silent"));

      RotationProfile rotationProfile2 = rotationProfile.computeRotationProfile7(true);

      RotationProfile rotationProfile3 = rotationProfile2.computeRotationProfile4((0.0));

      RotationManager.updateStateForActionPriority(this, high, supplier, rotationProfile3.computeRotationProfile3((0.0)).computeRotationProfile9(0L));
      setBooleanState3(this, ((RotationManager.computeVec3d(this) != null && !RotationManager.checkCondition() ? 1 : 0) != 0));
      if (getBooleanState3(this)) {
         RotationManager.updateState11(this, getFloatState6(this), this.floatState7);
         this.yaw2 = clientPlayerEntity2.getYaw();
      }
   }

   private static void updateStateForBox(Box box, Color color, float thickness) {
      double[] doubleArray = new double[]{cc.mochi.WorldRenderAccess.getMinX(box), cc.mochi.WorldRenderAccess.getMaxX(box)};
      double[] doubleArray2 = new double[2];

      doubleArray2[0] = box.minY;
      doubleArray2[1] = cc.mochi.WorldRenderAccess.getMaxY(box);
      double[] doubleArray22 = doubleArray2;

      doubleArray2 = new double[]{box.minZ, 0.0};

      doubleArray2[1] = box.maxZ;
      double[] doubleArray23 = doubleArray2;
      Vec3d[] vec3dArray = new Vec3d[8];
      int intValue = 0;

      do {
         double doubleValue2 = doubleArray[(1 | ~intValue) - ~intValue];

         int intValue2 = intValue >> 1;

         vec3dArray[intValue] = ProjectionMatrices.computeVec3dForVec3d(new Vec3d(doubleValue2, doubleArray22[intValue2 & 1], doubleArray23[intValue >> 2 & 1]));
      } while (++intValue < 8);

      int[][] intArrayArray = new int[12][];
      int[] intArray = new int[2];

      intArray[0] = 0;
      intArray[1] = 1;
      intArrayArray[0] = intArray;
      int[] intArray2 = new int[2];

      intArray2[0] = 2;

      intArray2[1] = 3;
      intArrayArray[1] = intArray2;

      int[] intArray3 = new int[]{4, 0};

      intArray3[1] = 5;
      intArrayArray[2] = intArray3;

      int[] intArray4 = new int[2];

      intArray4[0] = 6;

      intArray4[1] = 7;
      intArrayArray[3] = intArray4;

      int[] intArray5 = new int[]{0, 0};

      intArray5[1] = 2;
      intArrayArray[4] = intArray5;

      intArrayArray[5] = new int[]{1, 3};

      int[] intArray6 = new int[2];

      intArray6[0] = 4;

      intArray6[1] = 6;
      intArrayArray[6] = intArray6;

      int[] intArray7 = new int[2];

      intArray7[0] = 5;

      intArray7[1] = 7;
      intArrayArray[7] = intArray7;
      int[] intArray8 = new int[2];

      intArray8[0] = 0;

      intArray8[1] = 4;
      intArrayArray[8] = intArray8;
      int[] intArray9 = new int[2];

      intArray9[0] = 1;
      intArray9[1] = 5;
      intArrayArray[9] = intArray9;
      int[] intArray10 = new int[2];

      intArray10[0] = 2;
      intArray10[1] = 6;
      intArrayArray[10] = intArray10;

      int[] intArray11 = new int[2];

      intArray11[0] = 3;
      intArray11[1] = 7;
      intArrayArray[11] = intArray11;
      int[][] intArrayArray2 = intArrayArray;
      int[][] intArrayArray22 = intArrayArray2;
      int length = intArrayArray2.length;

      int intValue3 = 0;

      for (; intValue3 < length; intValue3++) {
         int[] intArray12 = intArrayArray22[intValue3];
         Vec3d vec3d2 = vec3dArray[intArray12[0]];
         Vec3d vec3d3 = vec3dArray[intArray12[1]];
         if (testVec3d(vec3d2)) {
            if (!testVec3d(vec3d3)) {
               ThreadLocalRandom.current().nextInt(7);
            } else {
               cc.mochi.HudBloomRenderer.drawLine((float)vec3d2.x, (float)cc.mochi.WorldRenderAccess.getY(vec3d2), (float)cc.mochi.WorldRenderAccess.getX(vec3d3), (float)cc.mochi.WorldRenderAccess.getY(vec3d3), thickness, color);
            }
         }
      }
   }

   private void updateState12(int intState32) {
      cc.mochi.InventoryUtils.updateState3(intState32);
      ((ClientPlayerInteractionManagerMixin.ClientPlayerInteractionManagerAccessor)mc.interactionManager).mochi$syncSelectedSlot();
      CombatTickBudget.setBooleanState222();
      this.intState3 = intState32;
      if (this.booleanState) {
         HotbarSwapCoordinator.updateState3(this, intState32);
      }
   }

   public static DoubleSetting getSmoothingSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.smoothingSetting;
   }

   private Boolean equals() {
      return getIceSetting(this).equals("Vertical Motion");
   }

   public static Map<BlockPos, Integer> getIntegerByBlockPos(ScaffoldModule scaffoldModule) {
      return scaffoldModule.integerByBlockPos;
   }

   private boolean testClientPlayerEntity5(ClientPlayerEntity clientPlayerEntity2) {
      Box boundingBox = clientPlayerEntity2.getBoundingBox();
      int amplifier;
      if (clientPlayerEntity2.hasStatusEffect(StatusEffects.JUMP_BOOST)) {
         amplifier = clientPlayerEntity2.getStatusEffect(cc.mochi.WorldRenderAccess.getJUMP_BOOST()).getAmplifier();

         amplifier += 1;
      } else {
         amplifier = 0;
      }

      double doubleValue2 = 1.25 + 0.1 * (double)amplifier;
      return (!mc.world
         .isSpaceEmpty(clientPlayerEntity2, new Box(cc.mochi.WorldRenderAccess.getMinX(boundingBox), cc.mochi.WorldRenderAccess.getMaxY(boundingBox), boundingBox.minZ, cc.mochi.WorldRenderAccess.getMaxX(boundingBox), boundingBox.maxY + doubleValue2, cc.mochi.WorldRenderAccess.getMaxZ(boundingBox))));
   }

   public static long getLongState3(ScaffoldModule scaffoldModule) {
      return scaffoldModule.longState3;
   }

   private Boolean computeBoolean() {
      if (this.equals2()) {
         if (getTellyStyleSetting(this).equals("Long")) {
            return true;
         }
      }

      return false;
   }

   private void updateStateForThemeSnapshot(ThemeSnapshot themeSnapshot) {
      int intValue = this.computeIntForClientPlayerEntity2(mc.player);

      String text = String.valueOf(intValue);
      String label;
      if (intValue == 1) {
         ThreadLocalRandom.current().nextInt(10);

         label = "block";
      } else {
         label = "blocks";
      }

      String label2 = label;
      if (this.diagnosticsSetting.getValue()) {
         label = getLabel(getScaffoldMode(this));
         String string5;
         if (getString2(this).isEmpty()) {
            string5 = "";
         } else {
            String string22 = this.string2;
            string5 = " - " + string22;
         }

         String string52 = string5;
         String label3 = label;
         label = label3 + string52;
      } else {
         label = null;
      }

      String label4 = label;
      float floatValue = cc.mochi.HudBloomRenderer.measureText(text, (12.0F), FontFace.SEMIBOLD);
      float floatValue2 = cc.mochi.HudBloomRenderer.measureText(label2, (10.0F), FontFace.MEDIUM);
      float floatValue3;
      if (label4 == null) {
         floatValue3 = 0.0F;
      } else {
         floatValue3 = cc.mochi.HudBloomRenderer.measureText(label4, (8.0F), FontFace.MEDIUM);
      }

      float floatValue32 = floatValue3;
      float floatValue5 = Math.max(floatValue + 4.0F + floatValue2, floatValue32);

      float width = floatValue5 + (10.0F);

      float floatValue6 = cc.mochi.HudBloomRenderer.measureFontHeight((12.0F), FontFace.SEMIBOLD);
      float height = floatValue6 + 10.0F + (label4 == null ? 0.0F : cc.mochi.HudBloomRenderer.measureFontHeight((8.0F), FontFace.MEDIUM) + 2.0F);
      this.updateState4(width, height);
      float x3 = this.hudLayout.getX();
      float y3 = getHudLayout(this).getY();

      LegacyUiTheme.updateStateForThemeSnapshot(x3, y3, width, height, 180, false, true, false, false, themeSnapshot);
      int intValue2 = getLowStockSetting(this).intValue();
      Color color;
      if (intValue <= 0) {
         color = new Color(255, 70, 70);
      } else if (intValue < intValue2) {
         color = new Color(255, 90, 80);
      } else {
         float floatValue7 = (float)intValue / (float)(intValue2 * 4);

         color = LegacyUiTheme.computeColorForThemeSnapshot(themeSnapshot, MathHelper.clamp(floatValue7, (0.0F), (1.0F)));
      }

      Color color2 = color;
      cc.mochi.HudBloomRenderer.drawText(text, x3 + 5.0F, y3 + 5.0F, (12.0F), color2, FontFace.SEMIBOLD);
      float x = x3 + 5.0F + floatValue + (4.0F);
      float y = y3 + 5.0F + 1.5F;

      cc.mochi.HudBloomRenderer.drawText(label2, x, y, (10.0F), LegacyUiTheme.createColor(Color.WHITE, (0.824F)), FontFace.MEDIUM);
      if (label4 != null) {
         ThreadLocalRandom.current().nextInt(4);
         float x2 = x3 + 5.0F;
         float floatValue8 = y3 + 5.0F + floatValue6;

         float y2 = floatValue8 + (2.0F);

         Color white = cc.mochi.WorldRenderAccess.getWHITE();

         cc.mochi.HudBloomRenderer.drawText(label4, x2, y2, (8.0F), LegacyUiTheme.createColor(white, (0.667F)), FontFace.MEDIUM);
      }
   }

   private void updateState13() {
      setFloatState4(this, (0.0F));
      this.floatState3 = (0.0F);
      RotationManager.updateState9(this);
      setBooleanState3(this, false);
      setYaw2(this, Float.NaN);
   }

   private int computeIntForClientPlayerEntity2(ClientPlayerEntity clientPlayerEntity2) {
      int intValue = 0;
      int intValue2 = 0;

      while (true) {
         if (intValue2 >= 9) {
            return intValue;
         }

         ItemStack stack = clientPlayerEntity2.getInventory().getStack(intValue2);
         if (this.testItemStack(stack)) {
            intValue += stack.getCount();
         }

         intValue2++;
      }
   }

   public static float getFloatState5(ScaffoldModule scaffoldModule) {
      return scaffoldModule.floatState5;
   }

   public static int getIntState72(ScaffoldModule scaffoldModule) {
      return scaffoldModule.intState7;
   }

   private static boolean testVec3d(Vec3d vec3d2) {
      if (vec3d2 != null) {
         if (Double.isFinite(cc.mochi.WorldRenderAccess.getX(vec3d2)) && Double.isFinite(vec3d2.y) && vec3d2.z >= 0.0) {
            if (cc.mochi.WorldRenderAccess.getZ(vec3d2) < 1.0) {
               return true;
            }
         }
      }

      return false;
   }

   private void updateState14(long longValue) {
      if (this.longState == longValue) {
         this.longState = (-9223372036854775808L);
      }
   }

   private Boolean valueOf() {
      return Boolean.valueOf((!getBlocksSetting(this).equals("Safe")));
   }

   public static DoubleSetting getLongTurnDelaySetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.longTurnDelaySetting;
   }

   private void updateState15() {
      setClientPlayerEntity(this, null);
      setClientWorld(this, null);

      this.intState6 = this.intState3 = -1;
      this.booleanState = false;
      this.doubleValue = null;
      setScaffoldMode(this, ScaffoldMode.NORMAL);
      setIntState8(this, 0);
      setBooleanState5(this, false);

      setBooleanState6(this, false);
      setBooleanState8(this, false);

      this.longState2 = Long.MIN_VALUE;
      setFloatState5(this, 80.0F);
      this.booleanState3 = false;

      this.yaw2 = (Float.NaN);
      this.intState2 = 0;
      this.blockPosList.clear();
      getBlockPosSet2(this).clear();
      this.blockPosSet.clear();
      this.scaffoldPlacement = null;
      setBlockPos(this, this.blockPos2 = null);
      this.direction = null;
      this.booleanState2 = false;
      setVec3d(this, null);

      this.booleanState7 = false;

      this.floatState2 = (Float.NaN);

      this.longState4 = this.longState = Long.MIN_VALUE;
      getLongArrayDeque(this).clear();

      this.longState5 = this.humanizedRandom.computeLong2(0L, Long.MAX_VALUE);

      this.floatState3 = this.floatState4 = (0.0F);

      this.intState5 = 0;

      setBooleanState4(this, false);

      setIntState4(this, 0);

      setLongState3(this, Long.MIN_VALUE);

      this.intState7 = Integer.MIN_VALUE;
      this.longByBlockPos.clear();
      this.integerByBlockPos.clear();
      this.longByBlockPos2.clear();
      this.string2 = "";
   }

   private boolean equals2() {
      return this.modeSetting.equals("Telly");
   }

   public static ChoiceSetting getBlocksSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.blocksSetting;
   }

   public static Direction getDirection(ScaffoldModule scaffoldModule) {
      return scaffoldModule.direction;
   }

   private void updateStateForClientPlayerEntity8(ClientPlayerEntity clientPlayerEntity2, boolean booleanValue4, boolean booleanValue5, boolean booleanValue6, float floatValue, Vec3d vec3d2, boolean booleanValue7) {
      java.lang.Boolean objectValue;
      int intValue;

      Boolean booleanValue;
      int intValue2;
      booleanValue = null;

      intValue2 = 0;
      label250:
      if (this.booleanState8 && booleanValue5 && booleanValue6 && booleanValue7) {
         booleanValue = cc.mochi.WorldRenderAccess.getFALSE();
         if (!getString2(this).isEmpty()) {
            if (!getString2(this).equals("aim set")) {
               break label250;
            }
         }

         this.string2 = "diagonal: sprint bridging";
      }

      if (booleanValue4) {
         if (this.scaffoldMode == ScaffoldMode.GROUND && booleanValue7) {
            byte byteValue;
            if (Math.abs(cc.mochi.RotationMath.wrapDegrees(clientPlayerEntity2.getYaw(), floatValue)) <= 12.0F) {
               byteValue = 1;
            } else {
               byteValue = 0;
            }

            byte byteValue2;
            label236: {
               byteValue2 = byteValue;
               if (byteValue2 != 0 && booleanValue5 && booleanValue6 && this.booleanState6 && this.booleanState9) {
                  if (!this.testClientPlayerEntity5(clientPlayerEntity2)) {
                     if (!this.testClientPlayerEntity3(clientPlayerEntity2)) {
                        intValue = 1;
                        break label236;
                     }
                  }
               }

               intValue = 0;
            }

            int intValue3 = intValue;
            if (getAutoJumpSetting(this).getValue()) {
               booleanValue = Boolean.valueOf((intValue3 != 0));
            } else if (mc.options.jumpKey.isPressed()) {
               booleanValue = intValue3 != 0 ? null : Boolean.FALSE;
            }

            intValue2 = intValue3 != 0 && this.checkCondition6() ? 1 : 0;
            if (intValue3 == 0 && getBooleanState6(this)) {
               this.string2 = !this.booleanState9 ? "pacing takeoff" : (byteValue2 != 0 ? getString2(this) : "aligning takeoff");
            }
         }
      }

      Boolean booleanValue3 = null;
      if (getEdgeSneakSetting(this).getValue()) {
         if (booleanValue5) {
            if (booleanValue6 && intValue2 == 0 && (!booleanValue4 || getScaffoldMode(this) == ScaffoldMode.GROUND)) {
               double value = this.edgeDistanceSetting.getValue();
               Box box = clientPlayerEntity2.getBoundingBox().offset(vec3d2.x * value, 0.0, vec3d2.z * value);
               if (!BlockPlacementUtils.testWorld5(cc.mochi.WorldRenderAccess.getWorld(mc), box, getDoubleValue(this))) {
                  setIntState7(this, getIntState(this) + this.sneakReleaseSetting.intValue());
               }

               if (getIntState(this) <= getIntState72(this)) {
                  booleanValue3 = Boolean.TRUE;
               }
            }
         } else {
            ThreadLocalRandom.current().nextInt(17);
         }
      }

      if (intValue2 != 0) {
         booleanValue3 = Boolean.FALSE;
      }

      Boolean booleanValue2 = null;
      if (booleanValue7) {
         label207: {
            String selected = getSprintSetting(this).getSelected();

            switch (selected.hashCode()) {
               case 79183:
                  if (selected.equals("Off")) {
                     objectValue = Boolean.FALSE;
                     break label207;
                  }
                  break;
               case 2052559:
                  if (selected.equals("Auto")) {
                     objectValue = cc.mochi.WorldRenderAccess.getTRUE();
                     break label207;
                  }
            }

            objectValue = null;
         }

         booleanValue2 = objectValue;
         if (this.sprintSetting.equals("Off") && clientPlayerEntity2.isSprinting()) {
            clientPlayerEntity2.setSprinting(false);
         }
      }

      Float objectValue2 = null;
      if (getMovementFixSetting(this).getValue() && RotationManager.computeVec3d(this) != null) {
         objectValue2 = this.rotationSetting.equals("Silent") ? RotationManager.computeFloat6() : getYaw3(this);
      }

      MovementInputOverride.checkCondition2(this, booleanValue, booleanValue3, booleanValue2, objectValue2);
   }

   public static void setIntState6(ScaffoldModule scaffoldModule, int intState62) {
      scaffoldModule.intState6 = intState62;
   }

   private static String toString(ItemStack itemStack) {
      return Registries.ITEM.getId(itemStack.getItem()).toString();
   }

   @EventHandler
   private void onRender2D(Render2DEvent render2DEvent) {
      java.lang.Throwable throwable;

      if (this.isWorldUnavailable()) {
         ThreadLocalRandom.current().nextInt(3);
      } else if (cc.mochi.WorldRenderAccess.getCurrentScreen(mc) == null || cc.mochi.WorldRenderAccess.getCurrentScreen(mc) instanceof ChatScreen) {
         byte byteValue;
         label131: {
            if (getBlockCounterSetting(this).getValue()) {
               if (!GlCapabilities.checkCondition3()) {
                  byteValue = 1;
                  break label131;
               }
            }

            byteValue = 0;
         }

         byte byteValue2;
         label126: {
            byteValue2 = byteValue;
            if (this.placementPreviewSetting.getValue()) {
               if (this.blockPos != null && !GlCapabilities.checkCondition5()) {
                  byteValue = 1;
                  break label126;
               }
            } else {
               byteValue = 25;
               ThreadLocalRandom.current().nextInt(17);
            }

            byteValue = 0;
         }

         byte byteValue3 = byteValue;
         if (byteValue2 != 0 || byteValue3 != 0) {
            ThemeSnapshot themeSnapshot = ClickGuiModule.computeThemeSnapshot();
            UiRenderBackend uiRenderBackend = cc.mochi.HudBloomRenderer.computeUiRenderBackendForRender2DEvent(render2DEvent);

            label137: {
               label139: {
                  label114: {
                     try {
                        if (byteValue3 == 0) {
                           break label114;
                        }
                     } catch (Throwable failure) {
                        throwable = failure;

                        break label139;
                     }

                     try {
                        this.updateStateForColor(LegacyUiTheme.computeColorForThemeSnapshot2(themeSnapshot));
                     } catch (Throwable failure2) {
                        throwable = failure2;

                        break label139;
                     }
                  }

                  try {
                     if (byteValue2 == 0) {
                        break label137;
                     }
                  } catch (Throwable failure3) {
                     throwable = failure3;

                     break label139;
                  }

                  try {
                     this.updateStateForThemeSnapshot(themeSnapshot);
                     break label137;
                  } catch (Throwable failure4) {
                     throwable = failure4;
                  }
               }

               Throwable throwable2;
               throwable2 = throwable;
               label98:
               if (uiRenderBackend != null) {
                  try {
                     uiRenderBackend.close();
                  } catch (Throwable failure5) {
                     throwable2.addSuppressed(failure5);

                     break label98;
                  }
               } else {
                  byteValue = 19;
                  ThreadLocalRandom.current().nextInt(11);
               }

               throw UncheckedExceptions.rethrow(throwable2);
            }

            if (uiRenderBackend != null) {
               uiRenderBackend.close();
            }
         }
      }
   }

   public static ChoiceSetting getSprintSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.sprintSetting;
   }

   private void updateStateForVec3d2(long longState42, int intValue, Vec3d vec3d2, Box box, BlockPos blockPos3) {
      try {
         this.updateStateForVec3d(longState42, intValue, vec3d2, box, blockPos3);
      } catch (Throwable failure) {
         Throwable throwable = failure;

         Throwable throwable2;
         while (true) {
            try {
               throwable2 = throwable;
               break;
            } catch (Throwable failure2) {
               throwable = failure2;

               continue;
            }
         }

         this.longState = (-9223372036854775808L);
         throw UncheckedExceptions.rethrow(throwable2);
      }

      this.longState = (-9223372036854775808L);
   }

   private Boolean computeBoolean2() {
      if (this.equals2()) {
         if (getTellyStyleSetting(this).equals("Short")) {
            return true;
         }
      }

      return false;
   }

   private boolean testClientPlayerEntity6(ClientPlayerEntity clientPlayerEntity2, Vec3d vec3d2, ItemStack itemStack, float floatValue, float floatValue2, BlockPos blockPos3) {
      ThreadLocalRandom.current().nextInt(7);
      BlockHitTarget blockHitTarget = InteractionActions.computeBlockHitTargetForWorld(cc.mochi.WorldRenderAccess.getWorld(mc), clientPlayerEntity2, vec3d2, floatValue, floatValue2, itemStack);
      if (blockHitTarget != null) {
         if (blockHitTarget.getCell().equals(blockPos3)) {
            if (BlockPlacementUtils.testWorld2(mc.world, blockHitTarget.getState2(), blockPos3)) {
               return true;
            }
         }
      }

      return false;
   }

   private int computeInt3(long longValue) {
      int intValue = this.maxPlacesPerSecondSetting.intValue();
      if (longValue <= this.longState2) {
         return Math.max(intValue, 11);
      } else {
         return intValue;
      }
   }

   private void updateStateForClientPlayerEntity9(ClientPlayerEntity clientPlayerEntity2, ActionResult actionResult) {
      if (actionResult instanceof Success var3) {
         if (var3.swingSource() == SwingSource.CLIENT) {
            if (this.swingSetting.equals("Hidden")) {
               if (mc.getNetworkHandler() != null) {
                  mc.getNetworkHandler().sendPacket(new HandSwingC2SPacket(cc.mochi.WorldRenderAccess.getMAIN_HAND()));
                  return;
               }
            }

            clientPlayerEntity2.swingHand(cc.mochi.WorldRenderAccess.getMAIN_HAND());

            return;
         }
      }
   }

   public static BooleanSetting getEdgeSneakSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.edgeSneakSetting;
   }

   private ScaffoldPlacement computeScaffoldPlacementForClientPlayerEntity(ClientPlayerEntity clientPlayerEntity2, Vec3d vec3d2, ItemStack itemStack, float floatValue) {
      ScaffoldPlacement scaffoldPlacement2;
      label82: {
         BlockHitTarget blockHitTarget = InteractionActions.computeBlockHitTargetForWorld(cc.mochi.WorldRenderAccess.getWorld(mc), clientPlayerEntity2, vec3d2, this.floatState6, this.floatState7, itemStack);
         if (blockHitTarget != null) {
            ThreadLocalRandom.current().nextInt(9);
            if (getBlockPosSet2(this).contains(blockHitTarget.getCell())) {
               if (BlockPlacementUtils.testWorld2(mc.world, blockHitTarget.getState2(), blockHitTarget.getCell())) {
                  BlockPos cell = blockHitTarget.getCell();
                  BlockPos blockPos3 = blockHitTarget.getHit2().getBlockPos();
                  Direction side = blockHitTarget.getHit2().getSide();
                  Vec3d pos = blockHitTarget.getHit2().getPos();

                  scaffoldPlacement2 = new ScaffoldPlacement(cell, blockPos3, side, pos, this.floatState6, this.floatState7, true);
                  break label82;
               }
            }
         }

         scaffoldPlacement2 = null;
      }

      ScaffoldPlacement scaffoldPlacement22 = scaffoldPlacement2;
      if (scaffoldPlacement22 != null) {
         double doubleValue2 = BlockPlacementUtils.computeDouble3(this.floatState6, floatValue);

         if (doubleValue2 <= (4.0)) {
            return scaffoldPlacement22;
         }
      }

      ScaffoldPlacement scaffoldPlacement52 = null;

      for (BlockPos blockPos4 : getBlockPosList(this)) {
         if (BlockPlacementUtils.testWorld3(cc.mochi.WorldRenderAccess.getWorld(mc), blockPos4)) {
            ClientWorld world10 = cc.mochi.WorldRenderAccess.getWorld(mc);
            float floatState62 = this.floatState6;
            float floatState72 = this.floatState7;

            ScaffoldPlacement scaffoldPlacement5 = BlockPlacementUtils.computeScaffoldPlacementForWorld(world10, clientPlayerEntity2, vec3d2, blockPos4, itemStack, floatState62, floatState72, (0.2), getLongState5(this), floatValue);
            if (scaffoldPlacement5 != null) {
               if (scaffoldPlacement5.getReady2()) {
                  if (scaffoldPlacement22 != null) {
                     float floatState63 = getFloatState6(this);
                     float floatValue2 = getFloatState7(this);

                     double doubleValue3 = BlockPlacementUtils.computeDouble2(floatState63, floatValue2, new float[]{getFloatState6(this), getFloatState7(this)}, floatValue);
                     floatValue2 = getFloatState6(this);
                     float floatState73 = this.floatState7;

                     float[] floatArray = new float[]{scaffoldPlacement5.getYaw(), 0.0F};

                     floatArray[1] = scaffoldPlacement5.getPitch2();
                     if (doubleValue3 <= BlockPlacementUtils.computeDouble2(floatValue2, floatState73, floatArray, floatValue)) {
                        return scaffoldPlacement22;
                     }
                  }

                  return scaffoldPlacement5;
               }

               if (scaffoldPlacement52 == null) {
                  scaffoldPlacement52 = scaffoldPlacement5;
               }
            }
         }
      }

      return scaffoldPlacement22 != null ? scaffoldPlacement22 : scaffoldPlacement52;
   }

   private static Box computeBoxForBlockPos(BlockPos blockPos3, Direction direction2) {
      Box box = new Box(blockPos3);
      Box box2;
      switch (ScaffoldDirectionSwitchMap.intArray2[direction2.ordinal()]) {
         case 1:
            box2 = new Box(box.minX, box.maxY, cc.mochi.WorldRenderAccess.getMinZ(box), box.maxX, box.maxY + 0.002, cc.mochi.WorldRenderAccess.getMaxZ(box));
            break;
         case 2:

            box2 = new Box(box.minX, box.minY - 0.002, box.minZ, box.maxX, box.minY, box.maxZ);
            break;
         case 3:
            box2 = new Box(box.minX, cc.mochi.WorldRenderAccess.getMinY(box), box.minZ - 0.002, cc.mochi.WorldRenderAccess.getMaxX(box), cc.mochi.WorldRenderAccess.getMaxY(box), box.minZ);
            break;
         case 4:

            box2 = new Box(box.minX, cc.mochi.WorldRenderAccess.getMinY(box), cc.mochi.WorldRenderAccess.getMaxZ(box), cc.mochi.WorldRenderAccess.getMaxX(box), box.maxY, box.maxZ + 0.002);
            break;
         case 5:

            box2 = new Box(cc.mochi.WorldRenderAccess.getMinX(box) - 0.002, box.minY, cc.mochi.WorldRenderAccess.getMinZ(box), cc.mochi.WorldRenderAccess.getMinX(box), cc.mochi.WorldRenderAccess.getMaxY(box), box.maxZ);
            break;
         case 6:

            box2 = new Box(
               cc.mochi.WorldRenderAccess.getMaxX(box), cc.mochi.WorldRenderAccess.getMinY(box), cc.mochi.WorldRenderAccess.getMinZ(box), cc.mochi.WorldRenderAccess.getMaxX(box) + 0.002, cc.mochi.WorldRenderAccess.getMaxY(box), box.maxZ
            );
            break;
         default:
            throw new MatchException(null, null);
      }

      return box2;
   }

   private boolean checkCondition6() {
      ThreadLocalRandom.current().nextInt(5);

      if (!getAutoJumpSetting(this).getValue()) {
         if (!cc.mochi.WorldRenderAccess.getJumpKey(mc.options).isPressed()) {
            return false;
         }
      }

      return true;
   }

   private Boolean computeBoolean3() {
      if (this.equals2()) {
         if (getAutoJumpSetting(this).getValue()) {
            return true;
         }
      }

      return false;
   }

   public static BooleanSetting getPauseJumpWithBoostSetting(ScaffoldModule scaffoldModule) {
      return scaffoldModule.pauseJumpWithBoostSetting;
   }

   public static float getFloatState3(ScaffoldModule scaffoldModule) {
      return scaffoldModule.floatState3;
   }

   private List computeListForBox(double doubleValue2, double doubleValue3, Box box, float floatValue, double doubleValue4) {
      Vec3d vec3d2 = Vec3d.fromPolar((0.0F), floatValue).multiply(doubleValue4);
      int intValue = BlockPlacementUtils.floor(this.doubleValue);
      ArrayList arrayList = new ArrayList();
      BiPredicate biPredicate = (objectValue, objectValue2) -> this.checkCondition4(intValue, (Integer)objectValue, (Integer)objectValue2);

      for (int[] intArray : (java.lang.Iterable<int[]>)(java.lang.Iterable<?>)(BlockPlacementUtils.computeListForBiPredicate(doubleValue2, doubleValue3, box.getCenter().x + cc.mochi.WorldRenderAccess.getX(vec3d2), cc.mochi.WorldRenderAccess.getZ(box.getCenter()) + vec3d2.z, biPredicate))) {
         BlockPos blockPos3 = new BlockPos(intArray[0], intValue, intArray[1]);
         if (!BlockPlacementUtils.testWorld(mc.world, blockPos3)) {
            arrayList.add(blockPos3);
         }
      }

      return arrayList;
   }

}
