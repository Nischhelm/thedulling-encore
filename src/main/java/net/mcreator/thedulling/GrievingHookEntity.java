package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.item.GrievingHookItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;

public class GrievingHookEntity extends Projectile {
   private static final byte STATE_FLYING = 0;
   private static final byte STATE_LATCHED_BLOCK = 1;
   private static final byte STATE_LATCHED_ENTITY = 2;
   private boolean swingMode = false;
   private int swingPacketAge = 0;
   private double swingRopeLen = 0.0;
   private static final EntityDataAccessor<Integer> DATA_OWNER_ID = SynchedEntityData.defineId(GrievingHookEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(GrievingHookEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<BlockPos> DATA_LATCHED_BLOCK = SynchedEntityData.defineId(GrievingHookEntity.class, EntityDataSerializers.BLOCK_POS);
   private static final EntityDataAccessor<Integer> DATA_LATCHED_ENTITY_ID = SynchedEntityData.defineId(GrievingHookEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Byte> DATA_HAND = SynchedEntityData.defineId(GrievingHookEntity.class, EntityDataSerializers.BYTE);
   private double launchX;
   private double launchY;
   private double launchZ;
   private boolean costPaid = false;

   public GrievingHookEntity(EntityType<? extends GrievingHookEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_OWNER_ID, -1);
      this.entityData.define(DATA_STATE, (byte)0);
      this.entityData.define(DATA_LATCHED_BLOCK, BlockPos.ZERO);
      this.entityData.define(DATA_LATCHED_ENTITY_ID, -1);
      this.entityData.define(DATA_HAND, (byte)0);
   }

   public void initFromShooter(Player owner, InteractionHand hand, Vec3 shootDir, double speed) {
      this.entityData.set(DATA_OWNER_ID, owner.getId());
      this.entityData.set(DATA_HAND, (byte)(hand == InteractionHand.OFF_HAND ? 1 : 0));
      this.launchX = this.getX();
      this.launchY = this.getY();
      this.launchZ = this.getZ();
      this.setDeltaMovement(shootDir.normalize().scale(speed));
   }

   public void initFromShooter(Player owner, Vec3 shootDir, double speed) {
      this.initFromShooter(owner, InteractionHand.MAIN_HAND, shootDir, speed);
   }

   private void applySwingConstraint(Player owner, Vec3 anchor) {
      Vec3 ownerCenter = owner.position().add(0.0, (double)owner.getBbHeight() * 0.5, 0.0);
      Vec3 r = ownerCenter.subtract(anchor);
      double dist = r.length();
      if (!(dist < 1.0E-4)) {
         double R = this.swingRopeLen > 0.01 ? this.swingRopeLen : dist;
         Vec3 radial = r.scale(1.0 / dist);
         Vec3 v = owner.getDeltaMovement();
         double vRad = v.dot(radial);
         if (dist >= R - 0.05 && vRad > 0.0) {
            v = v.subtract(radial.scale(vRad));
            vRad = 0.0;
         }

         if (dist > R) {
            double error = dist - R;
            double pull = Math.min(1.4, 0.35 + error * 0.9);
            v = v.subtract(radial.scale(pull));
         }

         v = v.scale(0.995);
         double max = 2.3;
         if (v.lengthSqr() > max * max) {
            v = v.normalize().scale(max);
         }

         owner.setDeltaMovement(v);
         owner.hurtMarked = true;
         owner.fallDistance = 0.0F;
      }
   }

   public void setSwingMode(boolean swinging) {
      if (!this.level().isClientSide) {
         if ((Byte)this.entityData.get(DATA_STATE) != 1) {
            this.swingMode = false;
            this.swingRopeLen = 0.0;
            this.swingPacketAge = 0;
         } else {
            if (swinging && !this.swingMode && this.getOwnerEntity() instanceof Player owner) {
               Vec3 anchor = this.position();
               Vec3 ownerCenter = owner.position().add(0.0, (double)owner.getBbHeight() * 0.5, 0.0);
               this.swingRopeLen = ownerCenter.distanceTo(anchor);
            }

            this.swingMode = swinging;
            this.swingPacketAge = 0;
         }
      }
   }

   public boolean isLatchedToBlock() {
      return (Byte)this.entityData.get(DATA_STATE) == 1;
   }

   public Entity getOwnerEntity() {
      int id = (Integer)this.entityData.get(DATA_OWNER_ID);
      return id >= 0 ? this.level().getEntity(id) : null;
   }

   public boolean isOwnedBy(Player player) {
      return player.getId() == (Integer)this.entityData.get(DATA_OWNER_ID);
   }

   public boolean isLatched() {
      return (Byte)this.entityData.get(DATA_STATE) != 0;
   }

   public void retractNow(boolean stopMotion) {
      if (!this.level().isClientSide) {
         Entity owner = this.getOwnerEntity();
         Entity latched = this.getLatchedEntity();
         if (stopMotion) {
            if (owner != null) {
               owner.setDeltaMovement(Vec3.ZERO);
               owner.hurtMarked = true;
               if (owner instanceof LivingEntity le) {
                  le.fallDistance = 0.0F;
               }
            }

            if (latched != null) {
               latched.setDeltaMovement(Vec3.ZERO);
               latched.hurtMarked = true;
               if (latched instanceof LivingEntity le) {
                  le.fallDistance = 0.0F;
               }
            }
         }

         this.discard();
      }
   }

   private Entity getLatchedEntity() {
      int id = (Integer)this.entityData.get(DATA_LATCHED_ENTITY_ID);
      return id >= 0 ? this.level().getEntity(id) : null;
   }

   private boolean ownerStillUsingHook(Player owner) {
      if (!owner.isUsingItem()) {
         return false;
      } else {
         ItemStack using = owner.getUseItem();
         if (!(using.getItem() instanceof GrievingHookItem)) {
            return false;
         } else {
            byte hand = (Byte)this.entityData.get(DATA_HAND);
            InteractionHand usedHand = owner.getUsedItemHand();
            return hand == 1 && usedHand != InteractionHand.OFF_HAND ? false : hand != 0 || usedHand == InteractionHand.MAIN_HAND;
         }
      }
   }

   private boolean ownerStillHoldingHook(Player player) {
      ItemStack main = player.getMainHandItem();
      ItemStack off = player.getOffhandItem();
      return main.getItem() instanceof GrievingHookItem || off.getItem() instanceof GrievingHookItem;
   }

   private boolean removeOneRope(Player player) {
      Item ropeItem = (Item)ThedullingModItems.GRIEVING_ROPE.get();
      Item loomItem = (Item)ThedullingModItems.GRIEVING_LOOM.get();

      for (ItemStack s : player.getInventory().items) {
         if (!s.isEmpty() && s.is(loomItem)) {
            return true;
         }
      }

      for (ItemStack sx : player.getInventory().offhand) {
         if (!sx.isEmpty() && sx.is(loomItem)) {
            return true;
         }
      }

      for (ItemStack sxx : player.getInventory().items) {
         if (!sxx.isEmpty() && sxx.is(ropeItem)) {
            sxx.shrink(1);
            return true;
         }
      }

      for (ItemStack sxxx : player.getInventory().offhand) {
         if (!sxxx.isEmpty() && sxxx.is(ropeItem)) {
            sxxx.shrink(1);
            return true;
         }
      }

      return false;
   }

   private void damageHookInHands(Player player) {
      ItemStack main = player.getMainHandItem();
      ItemStack off = player.getOffhandItem();
      if (main.getItem() instanceof GrievingHookItem) {
         main.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
      } else if (off.getItem() instanceof GrievingHookItem) {
         off.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.OFF_HAND));
      }
   }

   private void payCostOnce(Player player) {
      if (!this.costPaid) {
         if (!player.isCreative() && !this.removeOneRope(player)) {
            this.retractNow(false);
         } else {
            this.damageHookInHands(player);
            this.costPaid = true;
         }
      }
   }

   private static void pullEntityToward(Entity mover, Vec3 target, double maxSpeed) {
      Vec3 delta = target.subtract(mover.position());
      double dist = delta.length();
      if (dist < 1.0) {
         if (mover instanceof LivingEntity le) {
            le.fallDistance = 0.0F;
         }
      } else {
         double speed = Math.min(maxSpeed, 0.2 + dist * 0.12);
         Vec3 vel = delta.normalize().scale(speed);
         mover.setDeltaMovement(vel);
         mover.hurtMarked = true;
         if (mover instanceof LivingEntity le) {
            le.fallDistance = 0.0F;
         }
      }
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         if (!(this.getOwnerEntity() instanceof Player owner) || !owner.isAlive()) {
            this.discard();
            return;
         }

         if (!this.ownerStillUsingHook(owner)) {
            this.discard();
         } else {
            if (this.swingMode && ++this.swingPacketAge > 10) {
               this.swingMode = false;
               this.swingPacketAge = 0;
            }

            if (this.tickCount > 200) {
               this.discard();
            } else {
               double dx = this.getX() - this.launchX;
               double dy = this.getY() - this.launchY;
               double dz = this.getZ() - this.launchZ;
               if (dx * dx + dy * dy + dz * dz > 4096.0) {
                  this.discard();
               } else {
                  byte state = (Byte)this.entityData.get(DATA_STATE);
                  if (state == 0) {
                     HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
                     if (hit.getType() != Type.MISS) {
                        this.handleHit(hit, owner);
                     }

                     Vec3 motion = this.getDeltaMovement();
                     this.move(MoverType.SELF, motion);
                     this.setDeltaMovement(motion.scale(0.99));
                  } else if (state == 1) {
                     this.payCostOnce(owner);
                     Vec3 anchor = this.position();
                     if (this.swingMode) {
                        this.applySwingConstraint(owner, anchor);
                     } else {
                        pullEntityToward(owner, anchor, 1.6);
                        if (owner.position().distanceTo(anchor) < 1.7) {
                           this.retractNow(false);
                        }
                     }
                  } else {
                     if (state == 2) {
                        Entity latched = this.getLatchedEntity();
                        if (latched == null || !latched.isAlive()) {
                           this.retractNow(false);
                           return;
                        }

                        this.setPos(latched.getX(), latched.getY() + (double)latched.getBbHeight() * 0.5, latched.getZ());
                        this.payCostOnce(owner);
                        double kbRes = 0.0;
                        if (latched instanceof LivingEntity le) {
                           kbRes = le.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                        }

                        if (kbRes >= 1.0) {
                           Vec3 target = latched.position().add(0.0, (double)latched.getBbHeight() * 0.5, 0.0);
                           pullEntityToward(owner, target, 1.6);
                           if ((double)owner.distanceTo(latched) < 2.2) {
                              this.retractNow(false);
                           }
                        } else {
                           Vec3 target = owner.position().add(0.0, (double)owner.getBbHeight() * 0.5, 0.0);
                           pullEntityToward(latched, target, 1.3);
                           if ((double)owner.distanceTo(latched) < 2.2) {
                              this.retractNow(false);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   protected boolean canHitEntity(Entity e) {
      Entity owner = this.getOwnerEntity();
      if (e == owner) {
         return false;
      } else {
         return !e.isAlive() ? false : !e.isSpectator();
      }
   }

   private void handleHit(HitResult hit, Player owner) {
      if (hit instanceof EntityHitResult ehr) {
         Entity target = ehr.getEntity();
         if (target != null && target != owner) {
            this.entityData.set(DATA_STATE, (byte)2);
            this.entityData.set(DATA_LATCHED_ENTITY_ID, target.getId());
            this.setDeltaMovement(Vec3.ZERO);
         }
      } else {
         if (hit instanceof BlockHitResult bhr) {
            BlockPos pos = bhr.getBlockPos();
            BlockState state = this.level().getBlockState(pos);
            if (state.getCollisionShape(this.level(), pos).isEmpty()) {
               return;
            }

            this.entityData.set(DATA_STATE, (byte)1);
            this.entityData.set(DATA_LATCHED_BLOCK, pos);
            Vec3 loc = bhr.getLocation();
            this.setPos(loc.x, loc.y, loc.z);
            this.setDeltaMovement(Vec3.ZERO);
         }
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putInt("OwnerId", (Integer)this.entityData.get(DATA_OWNER_ID));
      tag.putByte("State", (Byte)this.entityData.get(DATA_STATE));
      tag.putInt("LatchedEntityId", (Integer)this.entityData.get(DATA_LATCHED_ENTITY_ID));
      tag.putLong("LatchedBlock", ((BlockPos)this.entityData.get(DATA_LATCHED_BLOCK)).asLong());
      tag.putDouble("LaunchX", this.launchX);
      tag.putDouble("LaunchY", this.launchY);
      tag.putDouble("LaunchZ", this.launchZ);
      tag.putBoolean("CostPaid", this.costPaid);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.entityData.set(DATA_OWNER_ID, tag.getInt("OwnerId"));
      this.entityData.set(DATA_STATE, tag.getByte("State"));
      this.entityData.set(DATA_LATCHED_ENTITY_ID, tag.getInt("LatchedEntityId"));
      this.entityData.set(DATA_LATCHED_BLOCK, BlockPos.of(tag.getLong("LatchedBlock")));
      this.launchX = tag.getDouble("LaunchX");
      this.launchY = tag.getDouble("LaunchY");
      this.launchZ = tag.getDouble("LaunchZ");
      this.costPaid = tag.getBoolean("CostPaid");
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
