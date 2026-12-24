package cc.mochi;

import cc.mochi.event.impl.network.DisconnectEvent;
import cc.mochi.event.impl.player.MovementSendEvent;
import cc.mochi.event.impl.player.TickEndEvent;
import cc.mochi.event.impl.player.TickEvent;
import cc.mochi.event.impl.world.WorldChangeEvent;
import cc.mochi.mixin.ClientPlayerInteractionManagerMixin;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.block.AbstractRailBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.enums.RailShape;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.component.type.ChargedProjectilesComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult.Success;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

public final class XbowCartModule extends Module {
   private XbowCartState xbowCartState;

   private int intState;
   private Vec3d vec3d;

   private float pitch2;

   private long longState;

   private final DoubleSetting doubleSetting;

   private final KeybindSetting activationKeySetting;

   private final ChoiceSetting modeSetting = new ChoiceSetting("Mode", "Silent", "Silent", "Legit");

   private int intState2;
   private ShotAngle shotAngle;

   private final BooleanSetting silentSwapSetting;
   private Vec3d vec3d2;

   private long currentTick222;

   private boolean booleanState;

   private final BooleanSetting safeFallbackSetting;

   private BlockPos blockPos;

   private BlockPos blockPos2;

   private final BooleanSetting safeModeSetting;

   private long longState2;

   private int intState3;

   private final List<Integer> integerList;
   private Vec3d vec3d3;

   private ClientWorld clientWorld;

   private BlockPlacementPlan blockPlacementPlan;

   private int intState4;

   private ClientPlayerEntity clientPlayerEntity;
   private RotationProfile rotationProfile;

   private boolean on2;

   private float yaw2;
   private Item item;

   private long currentTick223;

   private boolean testItemStack(ItemStack itemStack) {
      if (getItem(this) != null) {
         if (itemStack.isOf(this.item)) {
            return true;
         }

         ThreadLocalRandom.current().nextInt(4);
      } else {
         ThreadLocalRandom.current().nextInt(17);
      }

      return false;
   }

   public static XbowCartState getXbowCartState(XbowCartModule xbowCartModule) {
      return xbowCartModule.xbowCartState;
   }

   public static KeybindSetting getActivationKeySetting(XbowCartModule xbowCartModule) {
      return xbowCartModule.activationKeySetting;
   }

   public static XbowCartState getFIRE() {
      return XbowCartState.FIRE;
   }

   public static BlockPos getBlockPos(XbowCartModule xbowCartModule) {
      return xbowCartModule.blockPos;
   }

   private boolean checkCondition() {
      ThreadLocalRandom.current().nextInt(12);

      if (this.computeItemStack2() != null) {
         if (mc.world.getBlockState(this.blockPos).isReplaceable()) {
            return false;
         }
      }

      return true;
   }

   public static BlockPos getBlockPos2(XbowCartModule xbowCartModule) {
      return xbowCartModule.blockPos2;
   }

   private int computeIntForPredicate(Predicate predicate, boolean booleanValue) {
      int intValue = InventoryUtils.computeInt();
      if (intValue >= 0) {
         if (predicate.test(MinecraftClientAccess53.getPlayer(mc).getInventory().getStack(intValue))) {
            return intValue;
         }
      }

      if (booleanValue) {
         return InventoryUtils.computeIntForPredicate(predicate);
      } else {
         return InventoryUtils.computeIntForPredicate2(predicate);
      }
   }

   private BlockHitResult computeBlockHitResultForXbowCartState(XbowCartState xbowCartState2) {
      ThreadLocalRandom.current().nextInt(10);

      BlockHitResult blockHitResult;
      switch (xbowCartState2) {
         case RAIL:

            blockHitResult = this.computeBlockHitResult3();
            break;
         case CART:

            blockHitResult = this.computeBlockHitResult4();
            break;
         case SLAB:

            blockHitResult = this.computeBlockHitResult();
            break;
         case FIRE:

            blockHitResult = this.computeBlockHitResult2();
            break;
         default:

            blockHitResult = null;
      }

      return blockHitResult;
   }

   private void updateStateForXbowCartState(XbowCartState xbowCartState2, long longState3) {
      ClientPlayerEntity player = mc.player;
      if (this.isEnabled()) {
         if (this.getCurrentTick22() == longState3) {
            if (this.longState2 == longState3) {
               if (this.xbowCartState == xbowCartState2) {
                  if (this.checkCondition10()) {
                     if (this.checkCondition3() && RotationManager.computeVec3d(this) != null && !player.isUsingItem() && InventoryUtils.computeInt() == getIntState(this)) {
                        if (this.computePredicateForXbowCartState(xbowCartState2).test(player.getMainHandStack())) {
                           if (CombatTickBudget.checkCondition4()) {
                              if (!CombatTickBudget.getBooleanState5() && this.testXbowCartState2(xbowCartState2)) {
                                 boolean booleanValue;
                                 if (xbowCartState2 == XbowCartState.SHOOT) {
                                    ThreadLocalRandom.current().nextInt(6);
                                    booleanValue = this.checkCondition2();
                                 } else {
                                    booleanValue = this.testXbowCartState(xbowCartState2);
                                 }

                                 boolean booleanValue2 = (boolean)booleanValue;

                                 setLongState2(this, Long.MIN_VALUE);
                                 if (!booleanValue2) {
                                    return;
                                 }

                                 this.longState = longState3;
                                 XbowCartState xbowCartState3;
                                 switch (xbowCartState2) {
                                    case RAIL:
                                       xbowCartState3 = XbowCartState.CART;
                                       break;
                                    case CART:
                                       xbowCartState3 = this.computeXbowCartState();
                                       break;
                                    case SLAB:
                                       xbowCartState3 = XbowCartState.FIRE;
                                       break;
                                    case FIRE:
                                       xbowCartState3 = XbowCartState.SHOOT;
                                       break;
                                    default:
                                       xbowCartState3 = XbowCartState.DONE;
                                 }

                                 this.updateStateForXbowCartState3(xbowCartState3);
                                 return;
                              }
                           }
                        }
                     }
                  }
               }
            } else {
               ThreadLocalRandom.current().nextInt(12);
            }
         }
      }

      this.longState2 = (-9223372036854775808L);
   }

   public static ClientWorld getClientWorld(XbowCartModule xbowCartModule) {
      return xbowCartModule.clientWorld;
   }

   public static void setShotAngle(XbowCartModule xbowCartModule, ShotAngle shotAngle2) {
      xbowCartModule.shotAngle = shotAngle2;
   }

   public static void setLongState2(XbowCartModule xbowCartModule, long longState22) {
      xbowCartModule.longState2 = longState22;
   }

   public static XbowCartState getRAIL() {
      return XbowCartState.RAIL;
   }

   public static XbowCartState getIDLE() {
      return XbowCartState.IDLE;
   }

   private Vec3d computeVec3d() {
      ClientPlayerEntity player = mc.player;
      return CartExplosionPlanner.computeVec3dForVec3d(new Vec3d(player.getX(), player.getY(), player.getZ()), (double)player.getEyeHeight(player.getPose()));
   }

   private boolean testBlockHitResult(BlockHitResult blockHitResult, BlockPos blockPos3) {
      if (blockHitResult != null) {
         if (blockHitResult.getType() == MinecraftClientAccess53.getBLOCK()) {
            if (blockHitResult.getBlockPos().equals(blockPos3)) {
               if (blockHitResult.getSide() == Direction.UP) {
                  if (getBlockPos2(this).equals(BlockInteractUtils.computeBlockPosForBlockHitResult(blockHitResult))) {
                     ThreadLocalRandom.current().nextInt(9);

                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   public static BlockPlacementPlan getBlockPlacementPlan(XbowCartModule xbowCartModule) {
      return xbowCartModule.blockPlacementPlan;
   }

   public static int getIntState3(XbowCartModule xbowCartModule) {
      return xbowCartModule.intState3;
   }

   @EventHandler
   private void onDisconnect(DisconnectEvent disconnectEvent) {
      this.updateState5(true);

      setCurrentTick222(this, (-9223372036854775808L));
   }

   public static float getPitch2(XbowCartModule xbowCartModule) {
      return xbowCartModule.pitch2;
   }

   @Override
   public void onEnable() {
      this.updateState4();

      this.currentTick222 = Long.MIN_VALUE;
      this.booleanState = this.checkCondition5();
   }

   @EventHandler(
      priority = -100
   )
   private void onTick(TickEvent tickEvent) {
      if (HotbarSelectionManager.getBooleanState32()) {
         HotbarSelectionManager.updateState2();
      }

      boolean booleanState2;
      byte byteValue;
      label168: {
         booleanState2 = this.checkCondition5();
         if (booleanState2) {
            if (!this.booleanState) {
               byteValue = 1;
               break label168;
            }
         }

         byteValue = 0;
      }

      byte byteValue2 = byteValue;
      this.booleanState = booleanState2;
      if (getXbowCartState(this) == XbowCartState.IDLE) {
         if (byteValue2 == 0) {
            return;
         }

         if (!this.checkCondition3() || RotationManager.computeVec3d(this) != null || HotbarSwapSession.checkCondition()) {
            return;
         }

         this.updateState2();
         if (getXbowCartState(this) == XbowCartState.IDLE) {
            return;
         }
      }

      if (this.checkCondition10()) {
         if (mc.player.isAlive()) {
            if (getXbowCartState(this) == XbowCartState.DONE) {
               long longValue = this.getCurrentTick22() - this.currentTick223;

               if (longValue <= 6L && this.checkCondition3() && this.testBlockPos2(getBlockPos2(this))) {
                  this.vec3d3 = CartExplosionPlanner.computeBoxForWorld(MinecraftClientAccess53.getWorld(mc), this.blockPos2).getCenter();
                  this.updateStateForList(ProjectileAimPlanner.computeListForWorld3(MinecraftClientAccess53.getWorld(mc), MinecraftClientAccess53.getPlayer(mc), 1, this.yaw2), true);
                  return;
               }

               this.updateState6();
               return;
            }

            long currentTick22 = this.getCurrentTick22();

            if (this.longState2 != Long.MIN_VALUE) {
               if (this.longState2 < currentTick22) {
                  setLongState2(this, Long.MIN_VALUE);
               }
            }

            if (currentTick22 - this.currentTick223 <= (long)this.computeInt2() && this.checkCondition3()) {
               if (!mc.player.isUsingItem() && InventoryUtils.computeInt() == this.intState) {
                  this.updateState();
                  if (getXbowCartState(this) == XbowCartState.SHOOT) {
                     if (InventoryUtils.computeIntForPredicate(objectValue -> testItemStack2((ItemStack)objectValue)) < 0) {
                        this.updateState6();
                        return;
                     }

                     byteValue = 10;
                     ThreadLocalRandom.current().nextInt(3);
                  }

                  List list = ProjectileAimPlanner.computeListForWorld3(MinecraftClientAccess53.getWorld(mc), mc.player, 1, this.yaw2);
                  if (!this.testList(list)) {
                     this.updateState6();
                     return;
                  }

                  int intValue = this.computeInt();
                  if (intValue >= 0 && !this.computePredicateForXbowCartState(this.xbowCartState).test(MinecraftClientAccess53.getPlayer(mc).getInventory().getStack(intValue))) {
                     HotbarSelectionManager.updateState(this);
                     return;
                  }

                  HotbarSelectionManager.updateState3(this);
                  if (this.xbowCartState != XbowCartState.SHOOT) {
                     this.updateStateForList(list, true);
                  } else {
                     if (!this.testVec3d(new Vec3d(mc.player.getX(), MinecraftClientAccess53.getPlayer(mc).getY(), MinecraftClientAccess53.getPlayer(mc).getZ()))) {
                        int intValue2 = list.size();

                        this.updateStateForBox((Box)list.get(Math.min(1, intValue2 - 1)));
                     }
                  }

                  return;
               }
            }

            this.updateState6();
            return;
         }
      }

      this.updateState5(true);
   }

   private boolean testBlockPos(BlockPos blockPos3) {
      Box box = new Box(blockPos3);
      Iterator iterator = this.computeList().iterator();

      while (iterator.hasNext()) {
         ThreadLocalRandom.current().nextInt(16);
         Box box2 = (Box)iterator.next();
         if (box.intersects(box2)) {
            return true;
         }
      }

      return false;
   }

   private BlockHitResult computeBlockHitResult() {
      ItemStack itemStack = this.computeItemStack2();
      if (itemStack != null && itemStack.getItem() instanceof BlockItem var2) {
         BlockHitResult blockHitResult = BlockInteractUtils.computeBlockHitResult2();
         if (testBlockHitResult2(blockHitResult)) {
            if (CartExplosionPlanner.testWorld4(mc.world, MinecraftClientAccess53.getPlayer(mc), var2, itemStack, getBlockPos(this), blockHitResult)) {
               BlockState blockState = MinecraftClientAccess53.getWorld(mc).getBlockState(blockHitResult.getBlockPos());
               if (!blockState.hasBlockEntity()) {
                  if (!blockState.isIn(MinecraftClientAccess53.getRAILS())) {
                     double x = (double)getBlockPos(this).getX();
                     double y = (double)getBlockPos(this).getY();
                     double z = (double)this.blockPos.getZ();
                     double doubleValue = (double)(this.blockPos.getX() + 1);
                     double y2 = (double)this.blockPos.getY();

                     Box box = new Box(
                        x,
                        y,
                        z,
                        doubleValue,
                        y2 + (0.5),
                        (double)(getBlockPos(this).getZ() + 1)
                     );
                     Box boundingBox = MinecraftClientAccess53.getPlayer(mc).getBoundingBox();
                     Box box2 = boundingBox.offset(MinecraftClientAccess53.getPlayer(mc).lastX - mc.player.getX(), MinecraftClientAccess53.getPlayer(mc).lastY - MinecraftClientAccess53.getPlayer(mc).getY(), MinecraftClientAccess53.getPlayer(mc).lastZ - mc.player.getZ());
                     if (!box.intersects(boundingBox)) {
                        if (!box.intersects(box2)) {
                           return blockHitResult;
                        }
                     }

                     return null;
                  }
               }

               return null;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   @EventHandler
   private void onWorldChange(WorldChangeEvent worldChangeEvent) {
      this.updateState5(true);

      setCurrentTick222(this, (-9223372036854775808L));
   }

   public static XbowCartState getDONE() {
      return XbowCartState.DONE;
   }

   private static boolean isOf(ItemStack itemStack) {
      return itemStack.isOf(Items.TNT_MINECART);
   }

   private boolean checkCondition2() {
      ClientPlayerEntity player13 = MinecraftClientAccess53.getPlayer(mc);
      ItemStack mainHandStack = player13.getMainHandStack();
      if (testItemStack2(mainHandStack) && !player13.getItemCooldownManager().isCoolingDown(mainHandStack)) {
         ActionResult actionResult = mc.interactionManager.interactItem(player13, MinecraftClientAccess53.getMAIN_HAND());
         CombatTickBudget.enableBooleanState4();
         if (!(actionResult instanceof Success)) {
            return false;
         } else {
            updateStateForActionResult(actionResult);
            return true;
         }
      } else {
         return false;
      }
   }

   @EventHandler
   private void onTickEnd(TickEndEvent tickEndEvent) {
      if (this.checkCondition8() && this.checkCondition10()) {
         int intState22 = this.computeInt();
         if (!(intState22 < 0)) {
            Predicate predicate = this.computePredicateForXbowCartState(getXbowCartState(this));
            if (!predicate.test(mc.player.getInventory().getStack(intState22))) {
               if (HotbarSelectionManager.checkCondition2() && !CombatTickBudget.checkCondition()) {
                  if (!mc.player.isUsingItem()) {
                     if (InventoryUtils.computeInt() == intState22) {
                        int intValue2 = InventoryUtils.computeIntForPredicate(predicate);
                        if (intValue2 >= 0) {
                           if (intValue2 != intState22) {
                              if (InventoryUtils.checkCondition2(intValue2, intState22)) {
                                 getIntegerList(this).add(intValue2);
                                 setIntState2(this, intState22);
                              }

                              return;
                           }
                        }

                        return;
                     }
                  } else {
                     ThreadLocalRandom.current().nextInt(15);
                  }
               }
            }
         }
      }
   }

   public static ShotAngle getShotAngle(XbowCartModule xbowCartModule) {
      return xbowCartModule.shotAngle;
   }

   public static void setIntState4(XbowCartModule xbowCartModule, int intState42) {
      xbowCartModule.intState4 = intState42;
   }

   private static boolean testItemStack2(ItemStack itemStack) {
      if (!itemStack.isOf(Items.CROSSBOW)) {
         return false;
      } else {
         ChargedProjectilesComponent chargedProjectilesComponent = (ChargedProjectilesComponent)itemStack.get(MinecraftClientAccess53.getCHARGED_PROJECTILES());
         if (chargedProjectilesComponent != null) {
            ThreadLocalRandom.current().nextInt(13);

            if (!chargedProjectilesComponent.isEmpty()) {
               if (!chargedProjectilesComponent.contains(MinecraftClientAccess53.getFIREWORK_ROCKET())) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   public static Item getItem(XbowCartModule xbowCartModule) {
      return xbowCartModule.item;
   }

   public static int getIntState(XbowCartModule xbowCartModule) {
      return xbowCartModule.intState;
   }

   private void updateState() {
      while (true) {
         XbowCartState cart;
         switch (getXbowCartState(this)) {
            case RAIL:

               if (this.testBlockPos3(this.blockPos2)) {
                  ThreadLocalRandom.current().nextInt(16);

                  cart = XbowCartState.CART;
               } else {
                  cart = null;
               }
               break;
            case CART:
               if (this.testBlockPos2(getBlockPos2(this))) {
                  cart = this.computeXbowCartState();
               } else {
                  cart = null;
               }
               break;
            case SLAB:

               cart = CartExplosionPlanner.testWorld3(mc.world, this.blockPos) ? XbowCartState.FIRE : null;
               break;
            case FIRE:

               cart = MinecraftClientAccess53.getWorld(mc).getBlockState(this.blockPlacementPlan.getCell2()).isIn(BlockTags.FIRE) ? XbowCartState.SHOOT : null;
               break;
            default:
               cart = null;
         }

         XbowCartState cart2 = cart;
         if (cart2 == null) {
            return;
         }

         this.updateStateForXbowCartState3(cart2);
      }
   }

   private static boolean isOf2(ItemStack itemStack) {
      return itemStack.isOf(Items.FLINT_AND_STEEL);
   }

   private ItemStack computeItemStack(boolean booleanValue) {
      ItemStack stack2 = null;
      byte byteValue;
      if (booleanValue) {
         byteValue = 36;
      } else {
         byteValue = 9;
      }

      byte byteValue2 = byteValue;

      for (int intValue = 0; intValue < byteValue2; intValue++) {
         ItemStack stack = mc.player.getInventory().getStack(intValue);
         if (stack.isIn(MinecraftClientAccess53.getWOODEN_SLABS())) {
            if (stack.getItem() instanceof BlockItem var6) {
               if (CartExplosionPlanner.testBlockState(var6.getBlock().getDefaultState())) {
                  return stack;
               }

               if (stack2 == null) {
                  stack2 = stack;
               }
            } else {
               byteValue = 4;
               ThreadLocalRandom.current().nextInt(3);
            }
         }
      }

      return stack2;
   }

   public static long getLongState2(XbowCartModule xbowCartModule) {
      return xbowCartModule.longState2;
   }

   private boolean testBlockPos2(BlockPos blockPos3) {
      return (!MinecraftClientAccess53.getWorld(mc).getEntitiesByClass(TntMinecartEntity.class, new Box(blockPos3).expand(0.05), tntMinecartEntity -> ((Entity)((TntMinecartEntity)tntMinecartEntity)).isAlive()).isEmpty()
         );
   }

   private ItemStack computeItemStack2() {
      Predicate predicate = this.computePredicateForXbowCartState(XbowCartState.SLAB);

      int intValue = this.computeIntForPredicate(predicate, false);
      if (intValue < 0) {
         return null;
      } else {
         return mc.player.getInventory().getStack(intValue);
      }
   }

   private boolean checkCondition3() {
      if (mc.player != null) {
         if (MinecraftClientAccess53.getWorld(mc) != null) {
            if (mc.interactionManager != null && MinecraftClientAccess53.getCurrentScreen(mc) == null && !mc.isPaused() && MinecraftClientAccess53.getPlayer(mc).isAlive()) {
               if (!mc.player.hasVehicle()) {
                  if (mc.interactionManager.getCurrentGameMode() != GameMode.SPECTATOR) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   private boolean testList(List list) {
      ClientPlayerEntity player16 = MinecraftClientAccess53.getPlayer(mc);

      Vec3d vec3d4 = ProjectileAimPlanner.createVec3d(player16, (Box)list.get(Math.min(1, list.size() - 1)));
      Box box = CartExplosionPlanner.computeBoxForBlockPos(this.blockPos2);
      if (this.xbowCartState == XbowCartState.SLAB && this.checkCondition()) {
         ThreadLocalRandom.current().nextInt(3);
         if (this.checkCondition4()) {
            return this.testList(list);
         }
      }

      BlockAim blockAim;
      switch (getXbowCartState(this)) {
         case RAIL:
            blockAim = !ProjectileAimPlanner.testWorld(MinecraftClientAccess53.getWorld(mc), getBlockPos2(this)) ? null : ProjectileAimPlanner.computeBlockAimForWorld3(mc.world, player16, vec3d4, getBlockPos2(this).down(), Direction.UP, this.blockPos2, this.yaw2);
            break;
         case CART:

            if (!this.testBlockPos3(getBlockPos2(this))) {
               blockAim = null;
            } else {
               ClientWorld world = mc.world;
               BlockPos blockPos22 = this.blockPos2;

               blockAim = ProjectileAimPlanner.computeBlockAimForWorld2(world, player16, vec3d4, blockPos22, (0.0625), getYaw2(this));
            }
            break;
         case SLAB:
            ItemStack itemStack = this.computeItemStack2();
            if (itemStack != null && mc.world.getBlockState(this.blockPos).isReplaceable()) {
               blockAim = CartExplosionPlanner.computeBlockAimForWorld(mc.world, player16, vec3d4, getBlockPos(this), itemStack, getYaw2(this), List.of(box));
            } else {
               blockAim = null;
            }
            break;
         case FIRE:
            if (!this.checkCondition7() && !this.checkCondition9()) {
               blockAim = null;
            } else {
               blockAim = CartExplosionPlanner.computeBlockAimForWorld2(mc.world, player16, vec3d4, this.blockPlacementPlan, getYaw2(this), List.of(box));
            }
            break;
         default:
            blockAim = null;
      }

      BlockAim blockAim2 = blockAim;
      if (getXbowCartState(this) == XbowCartState.SHOOT) {
         if (!mc.world.getBlockState(this.blockPlacementPlan.getCell2()).isIn(MinecraftClientAccess53.getFIRE())) {
            this.updateStateForXbowCartState3(XbowCartState.FIRE);
            return this.testList(list);
         } else {
            return true;
         }
      } else {
         if (blockAim2 != null) {
            setVec3d3(this, blockAim2.getPoint2());
         }

         if (this.xbowCartState == XbowCartState.SLAB) {
            this.intState4 = blockAim2 != null ? 0 : this.intState4 + 1;
            if (getIntState4(this) >= 6) {
               if (this.checkCondition4()) {
                  return this.testList(list);
               }
            } else {
               ThreadLocalRandom.current().nextInt(16);
            }
         }

         return ((blockAim2 == null && !this.checkCondition6() ? 0 : 1) != 0);
      }
   }

   private boolean checkCondition4() {
      if (!this.safeFallbackSetting.isOn()) {
         return false;
      } else {
         BlockPos blockPos9 = getBlockPos(this);
         Item item2 = getItem(this);
         this.blockPos = null;
         setItem(this, null);
         if (!this.checkCondition9()) {
            setBlockPos(this, blockPos9);
            setItem(this, item2);
            return false;
         } else {
            this.updateStateForXbowCartState3(XbowCartState.FIRE);
            return true;
         }
      }
   }

   private void updateState2() {
      ClientPlayerEntity clientPlayerEntity2 = mc.player;

      if (this.currentTick222 == Long.MIN_VALUE) {
         this.yaw2 = clientPlayerEntity2.getYaw();
         this.pitch2 = clientPlayerEntity2.getPitch();
      }

      BlockPos blockPos22 = this.computeBlockPos();
      if (blockPos22 != null) {
         boolean booleanValue = this.testBlockPos3(blockPos22);
         if (!booleanValue) {
            if (!ProjectileAimPlanner.testWorld(mc.world, blockPos22) || ProjectileAimPlanner.computeBlockAimForWorld3(mc.world, clientPlayerEntity2, clientPlayerEntity2.getEyePos(), blockPos22.down(), MinecraftClientAccess53.getUP(), blockPos22, this.yaw2) == null) {
               return;
            }
         }

         boolean booleanValue2 = this.testBlockPos2(blockPos22);
         List list = this.computeList();
         Box box = CartExplosionPlanner.computeBoxForBlockPos(blockPos22);

         for (Box box2 : (java.lang.Iterable<Box>)(java.lang.Iterable<?>)(list)) {
            if (box2.intersects(box)) {
               ThreadLocalRandom.current().nextInt(10);
               return;
            }
         }

         if (booleanValue || this.computeIntForBlockPos(blockPos22) >= 0) {
            if (!booleanValue2) {
               Predicate predicate = objectValue -> isOf((ItemStack)objectValue);

               if (this.computeIntForPredicate(predicate, false) < 0) {
                  return;
               }
            }

            if (this.computeIntForPredicate(objectValue2 -> isOf2((ItemStack)objectValue2), false) >= 0) {
               this.item = null;
               boolean on = getSafeModeSetting(this).isOn();
               ItemStack itemStack = on ? this.computeItemStack(false) : null;
               CartCollisionScene cartCollisionScene = new CartCollisionScene(blockPos22, null, null, box, list);
               CartExplosionPlan cartExplosionPlan = on && itemStack == null ? null : CartExplosionPlanner.computeCartExplosionPlanForWorld(MinecraftClientAccess53.getWorld(mc), clientPlayerEntity2, cartCollisionScene, itemStack, this.computeVec3d(), clientPlayerEntity2.getEyePos(), this.yaw2);
               if (cartExplosionPlan == null && on && this.safeFallbackSetting.isOn()) {
                  itemStack = null;
                  cartExplosionPlan = CartExplosionPlanner.computeCartExplosionPlanForWorld(mc.world, clientPlayerEntity2, cartCollisionScene, null, this.computeVec3d(), clientPlayerEntity2.getEyePos(), this.yaw2);
               }

               if (cartExplosionPlan == null) {
                  return;
               }

               if (itemStack != null) {
                  setItem(this, itemStack.getItem());
               }

               this.clientPlayerEntity = clientPlayerEntity2;
               setClientWorld(this, MinecraftClientAccess53.getWorld(mc));
               this.blockPos2 = blockPos22;
               setBlockPos(this, cartExplosionPlan.getSlab() == null ? null : cartExplosionPlan.getSlab().getCell2());
               setBlockPlacementPlan(this, cartExplosionPlan.getFire2());
               this.on2 = this.silentSwapSetting.isOn();
               int intState32 = InventoryUtils.computeInt();
               setIntState(this, intState32);
               this.intState3 = intState32;
               if (this.on2) {
                  HotbarSwapCoordinator.updateStateForClientPlayerEntity(this, clientPlayerEntity2, getClientWorld(this), this.intState3);
               }

               getIntegerList(this).clear();

               this.longState2 = Long.MIN_VALUE;

               this.longState = Long.MIN_VALUE;
               RotationProfile rotationProfile2 = RotationProfile.createRotationProfile();
               double doubleValue = RotationSpeedScale.toPercentage(this.doubleSetting.getValue());

               RotationProfile rotationProfile3 = rotationProfile2.withMaxRotationSpeed(doubleValue * (21.6)).computeRotationProfile10(1.0).withSilentAim(this.modeSetting.equals("Silent"));

               RotationProfile rotationProfile4 = rotationProfile3.computeRotationProfile7(true);

               this.rotationProfile = rotationProfile4.computeRotationProfile4((0.0)).computeRotationProfile3(0.0).computeRotationProfile9(0L);
               this.updateStateForXbowCartState3(booleanValue ? (booleanValue2 ? this.computeXbowCartState() : XbowCartState.CART) : XbowCartState.RAIL);
               return;
            }
         }
      }
   }

   private int computeInt() {
      if (getXbowCartState(this) == XbowCartState.SHOOT) {
         if (InventoryUtils.computeIntForPredicate2(objectValue -> testItemStack2((ItemStack)objectValue)) < 0) {
            return getIntState(this);
         }
      }

      return -1;
   }

   public static List<Integer> getIntegerList(XbowCartModule xbowCartModule) {
      return xbowCartModule.integerList;
   }

   private int computeInt2() {
      double doubleValue = Math.max((1.0), RotationSpeedScale.toPercentage(getDoubleSetting(this).getValue()) * 21.6 * 0.05);
      return 12 + (int)Math.ceil(180.0 / doubleValue) + (getXbowCartState(this) == XbowCartState.SHOOT ? 12 : 0);
   }

   public static XbowCartState getSHOOT() {
      return XbowCartState.SHOOT;
   }

   public static RotationProfile getRotationProfile(XbowCartModule xbowCartModule) {
      return xbowCartModule.rotationProfile;
   }

   public static ClientPlayerEntity getClientPlayerEntity(XbowCartModule xbowCartModule) {
      return xbowCartModule.clientPlayerEntity;
   }

   public static void setVec3d(XbowCartModule xbowCartModule, Vec3d vec3d4) {
      xbowCartModule.vec3d = vec3d4;
   }

   private static float computeFloat() {
      return RotationMath.computeFloat2((Double)mc.options.getMouseSensitivity().getValue());
   }

   private boolean checkCondition5() {
      int keyCode = getActivationKeySetting(this).getKeyCode();
      if (keyCode != -1) {
         if (keyCode != 0) {
            if (mc.currentScreen == null) {
               return KeybindUtils.checkCondition2(keyCode);
            }
         }
      }

      return false;
   }

   private static boolean testBlockHitResult2(BlockHitResult blockHitResult) {
      ThreadLocalRandom.current().nextInt(15);
      if (blockHitResult != null) {
         if (blockHitResult.getType() == Type.BLOCK) {
            if (BlockInteractUtils.computeHitResult2() instanceof BlockHitResult var1) {
               if (var1.getType() == MinecraftClientAccess53.getBLOCK()) {
                  if (var1.getBlockPos().equals(blockHitResult.getBlockPos())) {
                     if (var1.getSide() == blockHitResult.getSide()) {
                        return true;
                     }
                  }
               }
            }
         }
      }

      return false;
   }

   public static void setCurrentTick222(XbowCartModule xbowCartModule, long currentTick2222) {
      xbowCartModule.currentTick222 = currentTick2222;
   }

   public static float getYaw2(XbowCartModule xbowCartModule) {
      return xbowCartModule.yaw2;
   }

   @Override
   public void onDisable() {
      if (getXbowCartState(this) != XbowCartState.IDLE) {
         ThreadLocalRandom.current().nextInt(3);

         this.updateState6();
      } else {
         this.updateState5(false);

         ThreadLocalRandom.current().nextInt(9);
      }
   }

   private long getCurrentTick22() {
      return ActionSchedulers.getCurrentTick22();
   }

   public static long getLongState(XbowCartModule xbowCartModule) {
      return xbowCartModule.longState;
   }

   public static void setItem(XbowCartModule xbowCartModule, Item item2) {
      xbowCartModule.item = item2;
   }

   private boolean checkCondition6() {
      int intValue;
      switch (this.xbowCartState) {
         case RAIL:

            intValue = (ProjectileAimPlanner.testWorld(mc.world, this.blockPos2)) ? 1 : 0;
            break;
         case CART:

            intValue = (this.testBlockPos3(this.blockPos2)) ? 1 : 0;
            break;
         case SLAB:
            intValue = 17;
            ThreadLocalRandom.current().nextInt(9);

            intValue = (mc.world.getBlockState(getBlockPos(this)).isReplaceable()) ? 1 : 0;
            break;
         case FIRE:

            intValue = (this.checkCondition7()) ? 1 : 0;
            break;
         default:

            intValue = 1;
      }

      return (intValue != 0);
   }

   private boolean checkCondition7() {
      if (AbstractFireBlock.canPlaceAt(MinecraftClientAccess53.getWorld(mc), getBlockPlacementPlan(this).getCell2(), MinecraftClientAccess53.getPlayer(mc).getHorizontalFacing())) {
         if (!this.testBlockPos(this.blockPlacementPlan.getCell2())) {
            return true;
         }

         ThreadLocalRandom.current().nextInt(7);
      }

      ThreadLocalRandom.current().nextInt(7);
      return false;
   }

   private void updateStateForBox(Box box) {
      ClientPlayerEntity player = mc.player;
      if (MinecraftClientAccess53.getWorld(mc).getBlockState(getBlockPlacementPlan(this).getCell2()).isIn(BlockTags.FIRE)) {
         double doubleValue = (MinecraftClientAccess53.getMinX(box) + MinecraftClientAccess53.getMaxX(box)) / 2.0;
         double minY = box.minY;
         double doubleValue2 = box.minZ + box.maxZ;

         Vec3d vec3d4 = new Vec3d(doubleValue, minY, doubleValue2 / (2.0));
         Vec3d vec3d5 = CartExplosionPlanner.computeVec3dForVec3d(vec3d4, (double)player.getEyeHeight(player.getPose()));
         RotationStep rotationStep = new RotationStep(getYaw2(this), getPitch2(this), computeFloat());
         setShotAngle(this, CartExplosionPlanner.computeShotAngleForWorld(mc.world, player, vec3d5, this.blockPos2, this.blockPlacementPlan.getCell2(), null, this.yaw2, rotationStep));
         Vec3d vec3d6;
         if (this.shotAngle != null) {
            vec3d6 = CartExplosionPlanner.computeVec3d(this.shotAngle.getYaw(), this.shotAngle.getPitch());
         } else {
            vec3d6 = CartExplosionPlanner.computeBoxForWorld(mc.world, getBlockPos2(this)).getCenter().subtract(player.getEyePos()).normalize();
         }

         Vec3d vec3d62 = vec3d6;
         setVec3d(this, vec3d62);
         RotationManager.updateStateForActionPriority(this, ActionPriority.HIGH, () -> computeVec3dForVec3d(vec3d62), this.rotationProfile);
         RotationManager.updateState11(this, this.yaw2, this.pitch2);
      }
   }

   private boolean testXbowCartState(XbowCartState xbowCartState2) {
      BlockHitResult blockHitResult = this.computeBlockHitResultForXbowCartState(xbowCartState2);
      if (blockHitResult == null) {
         ThreadLocalRandom.current().nextInt(13);

         return false;
      } else {
         int intValue = 19;
         ThreadLocalRandom.current().nextInt(16);

         Item item2 = mc.player.getMainHandStack().getItem();
         ActionResult actionResult = MinecraftClientAccess53.getInteractionManager(mc).interactBlock(mc.player, MinecraftClientAccess53.getMAIN_HAND(), blockHitResult);
         switch (xbowCartState2) {
            case RAIL:
               if (item2 instanceof BlockItem var6 && MinecraftClientAccess53.getWorld(mc).getBlockState(this.blockPos2).isOf(var6.getBlock())) {
                  intValue = 1;
                  break;
               }

               intValue = 0;
               break;
            case SLAB:
               intValue = (CartExplosionPlanner.testWorld3(MinecraftClientAccess53.getWorld(mc), getBlockPos(this))) ? 1 : 0;
               break;
            case FIRE:

               intValue = (MinecraftClientAccess53.getWorld(mc).getBlockState(this.blockPlacementPlan.getCell2()).isIn(BlockTags.FIRE)) ? 1 : 0;
               break;
            default:

            case CART:
               intValue = 1;
         }

         int intValue2 = intValue;
         if (actionResult.isAccepted()) {
            if (intValue2 != 0) {
               updateStateForActionResult(actionResult);
               return true;
            }

            intValue = 10;
            ThreadLocalRandom.current().nextInt(4);
         }

         return false;
      }
   }

   @EventHandler
   private void onAfterMovement(MovementSendEvent.After after) {
      this.currentTick222 = this.getCurrentTick22();
      setYaw2(this, after.yaw());
      setPitch2(this, after.pitch());
   }

   private boolean testBlockPos3(BlockPos blockPos3) {
      BlockState blockState = mc.world.getBlockState(blockPos3);
      Block block = blockState.getBlock();
      if (block instanceof AbstractRailBlock) {
         AbstractRailBlock block2 = (AbstractRailBlock)block;
         if (!((RailShape)blockState.get(block2.getShapeProperty())).isAscending()) {
            ThreadLocalRandom.current().nextInt(4);

            return true;
         }
      }

      return false;
   }

   public XbowCartModule() {
      super("Xbow Cart", "Places a rail, TNT minecart and fire where you look, then fires a loaded crossbow through the fire into the cart", ModuleCategory.COMBAT);
      this.activationKeySetting = new KeybindSetting("Activation Key", -1, false);

      this.doubleSetting = new NormalizedRotationSpeedSetting(this, "Rotation Speed", (1.0), 10.0, (10.0), (1.0));
      this.safeModeSetting = new BooleanSetting("Safe Mode", false);
      this.safeFallbackSetting = new BooleanSetting("Safe Fallback", true);
      this.silentSwapSetting = new BooleanSetting("Silent Swap", false);
      this.xbowCartState = XbowCartState.IDLE;

      this.longState = (-9223372036854775808L);

      this.longState2 = (-9223372036854775808L);

      this.intState2 = -1;

      this.intState3 = -1;
      this.intState = -1;
      this.integerList = new ArrayList<>();

      this.currentTick222 = (-9223372036854775808L);
      Setting[] settingArray = new Setting[]{this.modeSetting, this.activationKeySetting, this.doubleSetting, null, null, null};

      settingArray[3] = this.safeModeSetting;

      settingArray[4] = this.safeFallbackSetting;
      settingArray[5] = this.silentSwapSetting;
      this.addSettings(settingArray);
      this.safeFallbackSetting.setVisibility(() -> this.safeModeSetting.isOn());
   }

   public static BooleanSetting getSafeModeSetting(XbowCartModule xbowCartModule) {
      return xbowCartModule.safeModeSetting;
   }

   private static void updateStateForActionResult(ActionResult actionResult) {
      if (actionResult instanceof Success) {
         Success actionResult2 = (Success)actionResult;
         if (actionResult2.swingSource() == MinecraftClientAccess53.getCLIENT()) {
            MinecraftClientAccess53.getPlayer(mc).swingHand(Hand.MAIN_HAND);

            ThreadLocalRandom.current().nextInt(9);
         }
      }
   }

   private static Vec3d computeVec3dForVec3d(Vec3d vec3d4) {
      Vec3d eyePos;
      if (mc.player == null) {
         eyePos = null;
      } else {
         eyePos = MinecraftClientAccess53.getPlayer(mc).getEyePos();

         eyePos = eyePos.add(vec3d4.multiply((10.0)));
      }

      return eyePos;
   }

   public static void setPitch2(XbowCartModule xbowCartModule, float pitch22) {
      xbowCartModule.pitch2 = pitch22;
   }

   private static void updateState3(int intState5) {
      if (CombatTickBudget.checkCondition2()) {
         if (mc.interactionManager != null) {
            InventoryUtils.updateState3(intState5);
            ((ClientPlayerInteractionManagerMixin.ClientPlayerInteractionManagerAccessor)mc.interactionManager).mochi$syncSelectedSlot();
            CombatTickBudget.setBooleanState222();

            return;
         }
      }

      CombatTickBudget.updateState6(intState5);
   }

   private static boolean returnFalse(ItemStack itemStack) {
      return false;
   }

   private boolean testXbowCartState2(XbowCartState xbowCartState2) {
      int intValue;
      if (xbowCartState2 == XbowCartState.SHOOT) {
         intValue = (this.testVec3d(new Vec3d(MinecraftClientAccess53.getPlayer(mc).lastX, MinecraftClientAccess53.getPlayer(mc).lastY, MinecraftClientAccess53.getPlayer(mc).lastZ))) ? 1 : 0;
      } else {
         intValue = 9;
         ThreadLocalRandom.current().nextInt(8);

         if (this.computeBlockHitResultForXbowCartState(xbowCartState2) != null) {
            intValue = 1;
         } else {
            intValue = 0;
         }
      }

      return (intValue != 0);
   }

   private boolean checkCondition8() {
      if (getXbowCartState(this) != XbowCartState.RAIL) {
         if (this.xbowCartState != XbowCartState.CART) {
            if (getXbowCartState(this) != XbowCartState.SLAB) {
               if (getXbowCartState(this) != XbowCartState.FIRE && getXbowCartState(this) != XbowCartState.SHOOT) {
                  return false;
               }
            } else {
               ThreadLocalRandom.current().nextInt(17);
            }
         }
      }

      return true;
   }

   public static void setBlockPlacementPlan(XbowCartModule xbowCartModule, BlockPlacementPlan blockPlacementPlan2) {
      xbowCartModule.blockPlacementPlan = blockPlacementPlan2;
   }

   public static int getIntState4(XbowCartModule xbowCartModule) {
      return xbowCartModule.intState4;
   }

   public static void setYaw2(XbowCartModule xbowCartModule, float yaw22) {
      xbowCartModule.yaw2 = yaw22;
   }

   private XbowCartState computeXbowCartState() {
      XbowCartState xbowCartState2;
      if (getBlockPos(this) != null) {
         xbowCartState2 = XbowCartState.SLAB;

         ThreadLocalRandom.current().nextInt(14);
      } else {
         xbowCartState2 = XbowCartState.FIRE;
      }

      return xbowCartState2;
   }

   private void updateState4() {
      this.xbowCartState = XbowCartState.IDLE;
      this.clientPlayerEntity = null;
      this.clientWorld = null;
      setBlockPos(this, null);
      this.blockPos2 = null;
      setBlockPlacementPlan(this, null);
      setItem(this, null);
      this.vec3d3 = this.vec3d2 = this.vec3d = null;
      setShotAngle(this, null);
      this.rotationProfile = null;
      this.on2 = false;

      setIntState2(this, -1);
      setIntState3(this, this.intState = -1);
      getIntegerList(this).clear();

      setLongState2(this, this.longState = (-9223372036854775808L));
   }

   private List computeList() {
      ThreadLocalRandom.current().nextInt(10);
      List list = ProjectileAimPlanner.computeListForWorld3(mc.world, MinecraftClientAccess53.getPlayer(mc), 8, getYaw2(this));
      ArrayList arrayList = new ArrayList();
      byte byteValue = 0;

      while (byteValue < list.size()) {
         ThreadLocalRandom.current().nextInt(11);
         arrayList.add((Box)list.get(byteValue));
         byteValue += 2;
      }

      return arrayList;
   }

   public static boolean getOn2(XbowCartModule xbowCartModule) {
      return xbowCartModule.on2;
   }

   private void updateState5(boolean booleanValue) {
      ActionSchedulers.updateState4(this);
      if (booleanValue) {
         RotationManager.updateState(this);
      }

      HotbarSwapCoordinator.updateState(this);
      HotbarSelectionManager.updateState3(this);
      this.updateState4();
   }

   @EventHandler
   private void onBeforeMovement(MovementSendEvent.Before before) {
      long currentTick22 = this.getCurrentTick22();
      if (this.checkCondition8()) {
         if (this.checkCondition10()) {
            int intValue = 16;
            ThreadLocalRandom.current().nextInt(8);
            if (getLongState2(this) != currentTick22) {
               if (getLongState(this) != currentTick22) {
                  if (this.checkCondition3()) {
                     if (RotationManager.computeVec3d(this) != null) {
                        if (!mc.player.isUsingItem()) {
                           XbowCartState xbowCartState2 = getXbowCartState(this);
                           Predicate predicate = this.computePredicateForXbowCartState(xbowCartState2);
                           if (xbowCartState2 == XbowCartState.RAIL) {
                              intValue = this.computeIntForBlockPos(this.blockPos2);
                           } else {
                              intValue = this.computeIntForPredicate(predicate, false);
                           }

                           int intState5 = intValue;
                           if (xbowCartState2 == XbowCartState.SHOOT) {
                              if (intState5 < 0) {
                                 return;
                              }

                              if (!this.testVec3d(new Vec3d(MinecraftClientAccess53.getPlayer(mc).lastX, mc.player.lastY, mc.player.lastZ))) {
                                 return;
                              }
                           } else {
                              ThreadLocalRandom.current().nextInt(13);
                              if (!this.testXbowCartState2(xbowCartState2)) {
                                 return;
                              }
                           }

                           ThreadLocalRandom.current().nextInt(5);
                           if (intState5 < 0) {
                              return;
                           }

                           if (InventoryUtils.computeInt() != intState5) {
                              if (!CombatTickBudget.checkCondition2()) {
                                 return;
                              }

                              InventoryUtils.updateState3(intState5);
                              ((ClientPlayerInteractionManagerMixin.ClientPlayerInteractionManagerAccessor)mc.interactionManager).mochi$syncSelectedSlot();
                              CombatTickBudget.setBooleanState222();
                           }

                           this.intState = intState5;
                           if (getOn2(this)) {
                              HotbarSwapCoordinator.updateState3(this, intState5);

                              ThreadLocalRandom.current().nextInt(16);
                           }

                           setLongState2(this, currentTick22);
                           ActionSchedulers.schedule2(this, () -> this.updateStateForXbowCartState2(xbowCartState2, currentTick22), () -> this.updateState7(currentTick22));
                           return;
                        }
                     }
                  }

                  return;
               }
            } else {
               ThreadLocalRandom.current().nextInt(10);
            }
         }
      }
   }

   public static void setIntState(XbowCartModule xbowCartModule, int intState5) {
      xbowCartModule.intState = intState5;
   }

   private BlockHitResult computeBlockHitResult2() {
      BlockHitResult blockHitResult = BlockInteractUtils.computeBlockHitResult2();
      if (testBlockHitResult2(blockHitResult)) {
         if (blockHitResult.getBlockPos().equals(getBlockPlacementPlan(this).getSupport2())) {
            if (blockHitResult.getSide() == this.blockPlacementPlan.getFace()) {
               if (CartExplosionPlanner.testBlockState2(MinecraftClientAccess53.getWorld(mc).getBlockState(blockHitResult.getBlockPos()))) {
                  if (AbstractFireBlock.canPlaceAt(mc.world, getBlockPlacementPlan(this).getCell2(), mc.player.getHorizontalFacing()) && !this.testBlockPos(getBlockPlacementPlan(this).getCell2())) {
                     return blockHitResult;
                  }
               }
            }
         }
      }

      return null;
   }

   public static void setIntState2(XbowCartModule xbowCartModule, int intState22) {
      xbowCartModule.intState2 = intState22;
   }

   private void updateStateForList(List list, boolean booleanValue) {
      ThreadLocalRandom.current().nextInt(13);
      if (this.vec3d3 != null) {
         Box box = (Box)list.get(0);
         Box box2 = (Box)list.get(Math.min(1, list.size() - 1));
         this.vec3d2 = getVec3d3(this).subtract(box2.minX - MinecraftClientAccess53.getMinX(box), box2.minY - MinecraftClientAccess53.getMinY(box), MinecraftClientAccess53.getMinZ(box2) - box.minZ);
         RotationManager.updateStateForActionPriority(this, ActionPriority.HIGH, () -> this.getVec3d2(), getRotationProfile(this));

         if (booleanValue) {
            RotationManager.updateState11(this, this.yaw2, getPitch2(this));
         }
      }
   }

   private void updateStateForXbowCartState2(XbowCartState xbowCartState2, long longState3) {
      label21: {
         try {
            this.updateStateForXbowCartState(xbowCartState2, longState3);
         } catch (RuntimeException failure) {
            setLongState2(this, Long.MIN_VALUE);

            break label21;
         }
      }
   }

   public static Vec3d getVec3d3(XbowCartModule xbowCartModule) {
      return xbowCartModule.vec3d3;
   }

   private void updateState6() {
      ActionSchedulers.updateState4(this);
      RotationManager.updateState9(this);
      if (this.checkCondition10()) {
         if (!this.integerList.isEmpty()) {
            HotbarSwapSession.updateStateForClientPlayerEntity(this, getClientPlayerEntity(this), this.clientWorld, this.intState2, getIntegerList(this));
         }

         ThreadLocalRandom.current().nextInt(17);
         if (this.intState3 >= 0) {
            ThreadLocalRandom.current().nextInt(9);
            if (this.intState3 != getIntState(this)) {
               if (InventoryUtils.computeInt() == getIntState(this)) {
                  updateState3(getIntState3(this));
               }
            }
         }
      }

      label56: {
         if (!this.integerList.isEmpty()) {
            if (this.checkCondition10()) {
               break label56;
            }
         }

         HotbarSwapCoordinator.updateState4(this);
      }

      HotbarSelectionManager.updateState3(this);
      this.updateState4();
   }

   private boolean checkCondition9() {
      CartCollisionScene cartCollisionScene = new CartCollisionScene(this.blockPos2, getBlockPos(this), this.blockPos == null ? null : mc.world.getBlockState(this.blockPos), CartExplosionPlanner.computeBoxForBlockPos(getBlockPos2(this)), this.computeList());
      CartExplosionPlan cartExplosionPlan = CartExplosionPlanner.computeCartExplosionPlanForWorld2(mc.world, mc.player, cartCollisionScene, this.computeVec3d(), MinecraftClientAccess53.getPlayer(mc).getEyePos(), this.yaw2);
      if (cartExplosionPlan == null) {
         return false;
      } else {
         this.blockPlacementPlan = cartExplosionPlan.getFire2();
         setVec3d3(this, null);
         return true;
      }
   }

   public static void setClientWorld(XbowCartModule xbowCartModule, ClientWorld clientWorld2) {
      xbowCartModule.clientWorld = clientWorld2;
   }

   private void updateState7(long longValue) {
      if (getLongState2(this) == longValue) {
         setLongState2(this, Long.MIN_VALUE);
      }
   }

   public static void setBlockPos(XbowCartModule xbowCartModule, BlockPos blockPos3) {
      xbowCartModule.blockPos = blockPos3;
   }

   public static DoubleSetting getDoubleSetting(XbowCartModule xbowCartModule) {
      return xbowCartModule.doubleSetting;
   }

   private BlockPos computeBlockPos() {
      HitResult crosshairTarget = mc.crosshairTarget;
      if (crosshairTarget instanceof EntityHitResult) {
         EntityHitResult crosshairTarget2 = (EntityHitResult)crosshairTarget;
         if (crosshairTarget2.getEntity() instanceof TntMinecartEntity var3) {
            BlockPos blockPos3 = var3.getBlockPos();
            return mc.world.getBlockState(blockPos3).isIn(BlockTags.RAILS) ? blockPos3 : null;
         }
      }

      if (crosshairTarget instanceof BlockHitResult) {
         BlockHitResult crosshairTarget3 = (BlockHitResult)crosshairTarget;
         if (crosshairTarget3.getType() == Type.BLOCK) {
            if (MinecraftClientAccess53.getWorld(mc).getBlockState(crosshairTarget3.getBlockPos()).isIn(MinecraftClientAccess53.getRAILS())) {
               return crosshairTarget3.getBlockPos();
            }

            return BlockInteractUtils.computeBlockPosForBlockHitResult(crosshairTarget3);
         }
      }

      return null;
   }

   private boolean testItemStack3(ItemStack itemStack) {
      return ProjectileAimPlanner.testWorld2(mc.world, itemStack.getItem(), this.blockPos2);
   }

   public static void setIntState3(XbowCartModule xbowCartModule, int intState32) {
      xbowCartModule.intState3 = intState32;
   }

   public static XbowCartState getCART() {
      return XbowCartState.CART;
   }

   private Predicate computePredicateForXbowCartState(XbowCartState xbowCartState2) {
      Predicate predicate;
      switch (xbowCartState2) {
         case RAIL:

            predicate = objectValue -> this.testItemStack3((ItemStack)objectValue);
            break;
         case CART:

            predicate = objectValue2 -> isOf((ItemStack)objectValue2);
            break;
         case SLAB:

            predicate = objectValue3 -> this.testItemStack((ItemStack)objectValue3);
            break;
         case FIRE:

            predicate = objectValue4 -> isOf2((ItemStack)objectValue4);
            break;
         case SHOOT:
            predicate = objectValue5 -> testItemStack2((ItemStack)objectValue5);
            break;
         default:

            predicate = objectValue6 -> returnFalse((ItemStack)objectValue6);
      }

      return predicate;
   }

   private BlockHitResult computeBlockHitResult3() {
      BlockPos blockPos3 = getBlockPos2(this).down();
      BlockHitResult blockHitResult = BlockInteractUtils.computeBlockHitResultForBlockPos2(getBlockPos2(this));
      if (this.testBlockHitResult(blockHitResult, blockPos3)) {
         if (BlockInteractUtils.computeHitResult2() instanceof BlockHitResult var3) {
            if (this.testBlockHitResult(var3, blockPos3)) {
               int intValue = this.computeIntForBlockPos(this.blockPos2);
               if (intValue >= 0) {
                  if (MinecraftClientAccess53.getPlayer(mc).getInventory().getStack(intValue).getItem() instanceof BlockItem var5) {
                     ItemPlacementContext itemPlacementContext = new ItemPlacementContext(mc.player, Hand.MAIN_HAND, var5.getDefaultStack(), blockHitResult);
                     if (itemPlacementContext.getBlockPos().equals(this.blockPos2)) {
                        ThreadLocalRandom.current().nextInt(13);

                        if (itemPlacementContext.canPlace()) {
                           if (mc.world.getBlockState(this.blockPos2).canReplace(itemPlacementContext)) {
                              if (ProjectileAimPlanner.testWorld(MinecraftClientAccess53.getWorld(mc), this.blockPos2)) {
                                 if (mc.world.canPlace(var5.getBlock().getDefaultState(), getBlockPos2(this), ShapeContext.of(mc.player))) {
                                    return blockHitResult;
                                 }
                              } else {
                                 ThreadLocalRandom.current().nextInt(3);
                              }
                           }
                        }
                     }

                     return null;
                  }
               }

               return null;
            }
         }
      }

      return null;
   }

   private Vec3d getVec3d2() {
      return this.vec3d2;
   }

   private boolean checkCondition10() {
      if (this.clientPlayerEntity != null) {
         if (this.clientWorld != null) {
            if (mc.player == this.clientPlayerEntity) {
               ThreadLocalRandom.current().nextInt(10);
               if (mc.world == getClientWorld(this)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private int computeIntForBlockPos(BlockPos blockPos3) {
      int intValue = InventoryUtils.computeInt();
      if (intValue >= 0) {
         ThreadLocalRandom.current().nextInt(6);

         if (ProjectileAimPlanner.testWorld2(mc.world, mc.player.getInventory().getStack(intValue).getItem(), blockPos3)) {
            return intValue;
         }
      }

      return ProjectileAimPlanner.computeIntForWorld(MinecraftClientAccess53.getWorld(mc), blockPos3);
   }

   public static XbowCartState getSLAB() {
      return XbowCartState.SLAB;
   }

   private BlockHitResult computeBlockHitResult4() {
      BlockHitResult blockHitResult = BlockInteractUtils.computeBlockHitResultForBlockPos3(this.blockPos2);
      if (blockHitResult != null) {
         if (BlockInteractUtils.computeHitResult2() instanceof BlockHitResult var2) {
            if (var2.getType() == Type.BLOCK) {
               if (var2.getBlockPos().equals(this.blockPos2)) {
                  if (this.testBlockPos3(this.blockPos2) && !this.testBlockPos2(getBlockPos2(this))) {
                     return blockHitResult;
                  }
               }
            }
         } else {
            ThreadLocalRandom.current().nextInt(16);
         }
      }

      return null;
   }

   private boolean testVec3d(Vec3d vec3d4) {
      int intValue;

      ClientPlayerEntity player19 = MinecraftClientAccess53.getPlayer(mc);
      if (getShotAngle(this) != null) {
         long currentTick2222 = this.currentTick222;
         long currentTick22 = this.getCurrentTick22();

         if (currentTick2222 == currentTick22 - (1L) && MinecraftClientAccess53.getWorld(mc).getBlockState(getBlockPlacementPlan(this).getCell2()).isIn(MinecraftClientAccess53.getFIRE())) {
            if (CartExplosionPlanner.testWorld2(MinecraftClientAccess53.getWorld(mc), getBlockPos2(this))) {
               float yaw;
               float pitch;
               double doubleValue;
               label76: {
                  yaw = player19.getYaw();
                  pitch = player19.getPitch();
                  Vec3d vec3d5 = CartExplosionPlanner.computeVec3dForVec3d(vec3d4, (double)player19.getEyeHeight(player19.getPose()));
                  doubleValue = CartExplosionPlanner.computeDoubleForWorld(MinecraftClientAccess53.getWorld(mc), player19, vec3d5, yaw, pitch, this.blockPos2, this.blockPlacementPlan.getCell2());
                  if (yaw == getYaw2(this)) {
                     ThreadLocalRandom.current().nextInt(14);
                     if (pitch == this.pitch2) {
                        break label76;
                     }
                  }

                  doubleValue = Math.min(doubleValue, CartExplosionPlanner.computeDoubleForWorld(mc.world, player19, vec3d5, getYaw2(this), this.pitch2, getBlockPos2(this), this.blockPlacementPlan.getCell2()));
               }

               if (doubleValue < 0.03) {
                  return false;
               }

               label69: {
                  float floatValue = Math.abs(MathHelper.wrapDegrees(yaw - getShotAngle(this).getYaw()));

                  currentTick22 = 3554866723L;
                  if (floatValue < (0.01F)) {
                     if (Math.abs(pitch - this.shotAngle.getPitch()) < 0.01F) {
                        intValue = 1;
                        break label69;
                     }
                  }

                  intValue = 0;
               }

               int intValue2 = intValue;
               return !(intValue2 == 0 && !(doubleValue >= this.shotAngle.getMargin()));
            }
         }
      }

      return false;
   }

   private void updateStateForXbowCartState3(XbowCartState xbowCartState2) {
      this.xbowCartState = xbowCartState2;
      this.currentTick223 = this.getCurrentTick22();
      this.vec3d3 = this.vec3d = null;
      this.shotAngle = null;
      setIntState4(this, 0);
   }

   public static void setVec3d3(XbowCartModule xbowCartModule, Vec3d vec3d32) {
      xbowCartModule.vec3d3 = vec3d32;
   }

}
