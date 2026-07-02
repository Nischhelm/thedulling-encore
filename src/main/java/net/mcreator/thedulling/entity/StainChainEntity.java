package net.mcreator.thedulling.entity;

import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.item.ChainsOfStainsItem;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class StainChainEntity extends Projectile {
   public static final double CHAIN_SPEED = 1.3;
   public static final double MAX_RANGE = 16.0;
   public static final int MIN_SPAWN_INTERVAL_TICKS = 2;
   private static final int MAX_LIFE_TICKS = 200;
   private static final float SPREAD_MIN_DEG = 5.0F;
   private static final float SPREAD_MAX_DEG = 15.0F;
   private static final int BOUNCE_TICKS = 3;
   private static final double BOUNCE_SPEED = 0.55;
   private static final float BOUNCE_RANDOM_DEG = 25.0F;
   private static final double BOUNCE_DAMPING = 0.6;
   private int bounceTicks = 0;
   private Vec3 bounceVel = Vec3.ZERO;
   private static final String PDATA_LAST_SPAWN = "thedulling_chain_last_spawn";
   private static final String PDATA_PENDING_SPAWN = "thedulling_chain_pending_spawn";
   private static final ResourceKey<DamageType> CHAIN_DAMAGE_KEY = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "chain_damage")
   );
   private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(StainChainEntity.class, EntityDataSerializers.INT);
   private Vec3 fixedDir = Vec3.ZERO;
   private boolean retracting = false;
   private double traveled = 0.0;
   private int life = 0;
   private UUID ownerUUID = null;

   public StainChainEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends StainChainEntity>)ThedullingModEntities.STAIN_CHAIN.get(), world);
   }

   public StainChainEntity(EntityType<? extends StainChainEntity> type, Level world) {
      super(type, world);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
      this.entityData.define(OWNER_ID, 0);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public EntityDimensions getDimensions(Pose pose) {
      return EntityDimensions.scalable(0.25F, 0.25F);
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isAttackable() {
      return false;
   }

   public void initFromShooter(LivingEntity shooter) {
      this.setOwner(shooter);
      this.ownerUUID = shooter.getUUID();
      this.entityData.set(OWNER_ID, shooter.getId());
      Vec3 base = shooter.getLookAngle().normalize();
      this.fixedDir = applyConeSpread(base, shooter.getRandom(), 5.0F, 15.0F);
   }

   private static Vec3 applyConeSpread(Vec3 dir, RandomSource rng, float minDeg, float maxDeg) {
      float thetaDeg = minDeg + rng.nextFloat() * (maxDeg - minDeg);
      double theta = Math.toRadians((double)thetaDeg);
      double phi = rng.nextDouble() * (Math.PI * 2);
      Vec3 up = new Vec3(0.0, 1.0, 0.0);
      if (Math.abs(dir.dot(up)) > 0.98) {
         up = new Vec3(1.0, 0.0, 0.0);
      }

      Vec3 p1 = dir.cross(up).normalize();
      Vec3 p2 = dir.cross(p1).normalize();
      Vec3 radial = p1.scale(Math.cos(phi)).add(p2.scale(Math.sin(phi)));
      Vec3 out = dir.scale(Math.cos(theta)).add(radial.scale(Math.sin(theta)));
      return out.normalize();
   }

   private void beginBounce(Vec3 baseDir) {
      if (baseDir != null && !(baseDir.lengthSqr() < 1.0E-6)) {
         Vec3 dir = baseDir.normalize();
         Vec3 bounced = applyConeSpread(dir, this.random, 0.0F, 25.0F);
         this.bounceVel = bounced.scale(0.55);
         this.bounceTicks = 3;
      }
   }

   private void beginBounceFromBlock(BlockHitResult bhr) {
      Vec3 n = new Vec3((double)bhr.getDirection().getStepX(), (double)bhr.getDirection().getStepY(), (double)bhr.getDirection().getStepZ());
      this.beginBounce(n);
   }

   private void beginBounceFromEntity(LivingEntity target) {
      Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
      Vec3 away = this.position().subtract(targetCenter);
      if (away.lengthSqr() < 1.0E-6) {
         away = this.fixedDir.scale(-1.0);
      }

      this.beginBounce(away);
   }

   public int getOwnerIdSynced() {
      return (Integer)this.entityData.get(OWNER_ID);
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         this.life++;
         if (this.life > 200) {
            this.discard();
         } else {
            LivingEntity owner = this.getOwnerLivingServer();
            if (owner != null && owner.isAlive()) {
               boolean ownerStillUsingChains = this.isOwnerStillUsingChains(owner);
               if (!this.retracting) {
                  Vec3 curr = this.position();
                  Vec3 step = this.fixedDir.scale(1.3);
                  Vec3 next = curr.add(step);
                  BlockHitResult bhr = this.level().clip(new ClipContext(curr, next, Block.COLLIDER, Fluid.NONE, this));
                  if (bhr.getType() != Type.MISS) {
                     this.setPos(bhr.getLocation().x, bhr.getLocation().y, bhr.getLocation().z);
                     this.beginBounceFromBlock(bhr);
                     this.startRetract(owner, ownerStillUsingChains);
                     return;
                  }

                  EntityHitResult ehr = this.findEntityHit(curr, next, owner);
                  if (ehr != null && ehr.getEntity() instanceof LivingEntity target && target.isAlive()) {
                     this.setPos(ehr.getLocation().x, ehr.getLocation().y, ehr.getLocation().z);
                     this.hitEntity(owner, target);
                     this.beginBounceFromEntity(target);
                     this.startRetract(owner, ownerStillUsingChains);
                     return;
                  }

                  this.setPos(next.x, next.y, next.z);
                  this.traveled++;
                  if (this.traveled >= 16.0) {
                     this.startRetract(owner, ownerStillUsingChains);
                     return;
                  }
               } else {
                  Vec3 currx = this.position();
                  if (this.bounceTicks > 0) {
                     Vec3 nextx = currx.add(this.bounceVel);
                     this.setPos(nextx.x, nextx.y, nextx.z);
                     this.bounceVel = this.bounceVel.scale(0.6);
                     this.bounceTicks--;
                     return;
                  }

                  Vec3 target = new Vec3(owner.getX(), owner.getY() + (double)owner.getBbHeight() * 0.75, owner.getZ());
                  Vec3 to = target.subtract(currx);
                  double d = to.length();
                  if (d <= 1.4300000000000002) {
                     this.discard();
                     return;
                  }

                  Vec3 stepx = to.scale(1.3 / d);
                  this.setPos(currx.x + stepx.x, currx.y + stepx.y, currx.z + stepx.z);
               }
            } else {
               this.discard();
            }
         }
      }
   }

   private EntityHitResult findEntityHit(Vec3 curr, Vec3 next, LivingEntity owner) {
      AABB box = this.getBoundingBox().expandTowards(next.subtract(curr)).inflate(0.6);
      return ProjectileUtil.getEntityHitResult(this.level(), this, curr, next, box, e -> {
         if (e instanceof LivingEntity le && le.isAlive() && e != owner) {
            return true;
         }

         return false;
      });
   }

   private void hitEntity(LivingEntity owner, LivingEntity target) {
      DamageSource src = this.makeChainDamage(owner);
      target.hurt(src, 5.0F);
      this.level().playSound(null, target.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 2.0F, 1.0F);
      this.damageOwnerChains(owner);
   }

   private void damageOwnerChains(LivingEntity owner) {
      if (owner instanceof Player player) {
         ItemStack stack = ItemStack.EMPTY;
         InteractionHand hand = InteractionHand.MAIN_HAND;
         if (player.isUsingItem()) {
            ItemStack using = player.getUseItem();
            if (using.getItem() instanceof ChainsOfStainsItem) {
               stack = using;
               hand = player.getUsedItemHand();
            }
         }

         if (stack.isEmpty()) {
            if (player.getMainHandItem().getItem() instanceof ChainsOfStainsItem) {
               stack = player.getMainHandItem();
               hand = InteractionHand.MAIN_HAND;
            } else {
               if (!(player.getOffhandItem().getItem() instanceof ChainsOfStainsItem)) {
                  return;
               }

               stack = player.getOffhandItem();
               hand = InteractionHand.OFF_HAND;
            }
         }

         InteractionHand finalHand = hand;
         stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(finalHand));
      }
   }

   private DamageSource makeChainDamage(LivingEntity owner) {
      Registry<DamageType> reg = this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
      Reference<DamageType> holder = reg.getHolderOrThrow(CHAIN_DAMAGE_KEY);
      return new DamageSource(holder, this, owner);
   }

   private void startRetract(LivingEntity owner, boolean spawnNext) {
      if (!this.retracting) {
         this.retracting = true;
         if (spawnNext && owner instanceof Player p) {
            p.getPersistentData().putBoolean("thedulling_chain_pending_spawn", true);
            this.trySpawnNextChain(owner);
         }
      }
   }

   private void trySpawnNextChain(LivingEntity owner) {
      if (owner instanceof Player player) {
         if (this.level() instanceof ServerLevel sLevel) {
            long var12 = sLevel.getGameTime();
            CompoundTag pData = player.getPersistentData();
            long last = pData.getLong("thedulling_chain_last_spawn");
            if (var12 - last >= 2L) {
               pData.putLong("thedulling_chain_last_spawn", var12);
               pData.putBoolean("thedulling_chain_pending_spawn", false);
               Vec3 chest = new Vec3(player.getX(), player.getY() + (double)player.getBbHeight() * 0.75, player.getZ());
               Vec3 start = chest.add(player.getLookAngle().scale(0.6));
               StainChainEntity chain = new StainChainEntity((EntityType<? extends StainChainEntity>)ThedullingModEntities.STAIN_CHAIN.get(), sLevel);
               chain.setPos(start.x, start.y, start.z);
               chain.initFromShooter(player);
               sLevel.addFreshEntity(chain);
            }
         }
      }
   }

   private boolean isOwnerStillUsingChains(LivingEntity owner) {
      if (owner instanceof Player p) {
         return !p.isUsingItem() ? false : p.getUseItem().getItem() instanceof ChainsOfStainsItem;
      } else {
         return false;
      }
   }

   private LivingEntity getOwnerLivingServer() {
      Entity o = this.getOwner();
      if (o instanceof LivingEntity) {
         return (LivingEntity)o;
      } else {
         if (this.ownerUUID != null && this.level() instanceof ServerLevel sl) {
            Entity e = sl.getEntity(this.ownerUUID);
            if (e instanceof LivingEntity) {
               return (LivingEntity)e;
            }
         }

         return null;
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putBoolean("Retracting", this.retracting);
      tag.putDouble("Traveled", this.traveled);
      tag.putInt("Life", this.life);
      if (this.ownerUUID != null) {
         tag.putUUID("OwnerUUID", this.ownerUUID);
      }

      tag.putDouble("DirX", this.fixedDir.x);
      tag.putDouble("DirY", this.fixedDir.y);
      tag.putDouble("DirZ", this.fixedDir.z);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.retracting = tag.getBoolean("Retracting");
      this.traveled = tag.getDouble("Traveled");
      this.life = tag.getInt("Life");
      if (tag.hasUUID("OwnerUUID")) {
         this.ownerUUID = tag.getUUID("OwnerUUID");
      }

      this.fixedDir = new Vec3(tag.getDouble("DirX"), tag.getDouble("DirY"), tag.getDouble("DirZ"));
   }
}
