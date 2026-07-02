package net.mcreator.thedulling.entity;

import java.util.UUID;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.KerAttackUtil;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class DarkLanceEntity extends Entity {
   private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(DarkLanceEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Boolean> IMPACTED = SynchedEntityData.defineId(DarkLanceEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> OUTRO_TICKS = SynchedEntityData.defineId(DarkLanceEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> INDEX = SynchedEntityData.defineId(DarkLanceEntity.class, EntityDataSerializers.INT);
   private static final TagKey<EntityType<?>> STONY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "stony"));
   private static final double SCREEN_SHAKE_RANGE = 72.0;
   private UUID ownerId;
   private UUID targetId;
   private Vec3 startPos = Vec3.ZERO;
   private Vec3 hoverPos = Vec3.ZERO;
   private Vec3 lockedAim = Vec3.ZERO;
   private int localTick = 0;
   private int captureTick = 34;
   private int throwTick = 42;
   private boolean capturedAim = false;
   private boolean launched = false;
   private boolean didImpact = false;
   private float explosionPower = 3.25F;
   private float directHitDamage = 14.0F;

   public DarkLanceEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends DarkLanceEntity>)ThedullingModEntities.DARK_LANCE.get(), level);
   }

   public DarkLanceEntity(EntityType<? extends DarkLanceEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
      this.entityData.define(SCALE, 1.0F);
      this.entityData.define(IMPACTED, false);
      this.entityData.define(OUTRO_TICKS, 0);
      this.entityData.define(INDEX, 0);
   }

   public void initDarkVolley(LivingEntity owner, LivingEntity target, int index, Vec3 start, Vec3 hover, int captureTick, int throwTick) {
      this.ownerId = owner.getUUID();
      this.targetId = target.getUUID();
      this.startPos = start;
      this.hoverPos = hover;
      this.lockedAim = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
      this.captureTick = Math.max(1, captureTick);
      this.throwTick = Math.max(this.captureTick + 1, throwTick);
      this.entityData.set(SCALE, 1.0F);
      this.entityData.set(IMPACTED, false);
      this.entityData.set(OUTRO_TICKS, 0);
      this.entityData.set(INDEX, index);
      this.setPos(start);
      this.updateRotation(new Vec3(0.0, 1.0, 0.0));
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         if ((Boolean)this.entityData.get(IMPACTED)) {
            int outro = (Integer)this.entityData.get(OUTRO_TICKS) + 1;
            this.entityData.set(OUTRO_TICKS, outro);
            if (outro >= 5) {
               this.discard();
            }
         } else {
            this.localTick++;
            LivingEntity target = this.getTarget();
            if (this.localTick > 24) {
               if (!this.capturedAim && this.localTick >= this.captureTick) {
                  this.capturedAim = true;
                  if (target != null && target.isAlive()) {
                     this.lockedAim = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
                  }
               }

               if (!this.launched && this.localTick >= this.throwTick) {
                  this.launched = true;
                  Vec3 dir = this.lockedAim.subtract(this.position());
                  if (dir.lengthSqr() < 1.0E-6) {
                     dir = this.getViewVector(1.0F);
                  }

                  dir = dir.normalize();
                  this.setDeltaMovement(dir.scale(2.15));
                  this.updateRotation(dir);
               }

               if (this.launched) {
                  this.moveProjectile();
               } else {
                  this.setPos(this.hoverPos);
                  Vec3 dir = this.lockedAim.subtract(this.position());
                  if (dir.lengthSqr() > 1.0E-6) {
                     this.updateRotation(dir.normalize());
                  }
               }
            } else {
               float t = smooth((float)this.localTick / 24.0F);
               Vec3 pos = this.startPos.lerp(this.hoverPos, (double)t);
               this.setPos(pos);
               Vec3 aim = target != null && target.isAlive()
                  ? target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0)
                  : this.hoverPos.add(0.0, 0.0, 8.0);
               Vec3 up = new Vec3(0.0, 1.0, 0.0);
               Vec3 toTarget = aim.subtract(pos);
               if (toTarget.lengthSqr() < 1.0E-6) {
                  toTarget = up;
               }

               Vec3 visual = up.lerp(toTarget.normalize(), (double)t);
               this.updateRotation(visual);
            }
         }
      }
   }

   private void moveProjectile() {
      if (this.level() instanceof ServerLevel level) {
         Vec3 var7 = this.position();
         Vec3 motion = this.getDeltaMovement();
         if (!(motion.lengthSqr() < 1.0E-8)) {
            Vec3 next = var7.add(motion);
            BlockHitResult blockHit = level.clip(new ClipContext(var7, next, Block.COLLIDER, Fluid.NONE, this));
            if (blockHit.getType() == Type.BLOCK) {
               this.impact(blockHit.getLocation());
            } else {
               LivingEntity entityHit = this.findEntityHit(var7, next);
               if (entityHit != null) {
                  entityHit.hurt(KerAttackUtil.plasmaDamage(level, this.getOwnerEntity()), this.directHitDamage);
                  this.impact(entityHit.position().add(0.0, (double)entityHit.getBbHeight() * 0.5, 0.0));
               } else {
                  this.setPos(next);
                  if (this.position().distanceToSqr(this.lockedAim) < 1.0) {
                     this.impact(this.lockedAim);
                  }

                  if (this.localTick > 145) {
                     this.impact(this.position());
                  }
               }
            }
         }
      }
   }

   private LivingEntity findEntityHit(Vec3 old, Vec3 next) {
      AABB scan = new AABB(old, next).inflate(0.85);

      for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, scan, e -> e != null && e.isAlive())) {
         if (this.isValidVictim(entity)) {
            AABB hitbox = entity.getBoundingBox().inflate(0.42);
            if (hitbox.contains(next) || hitbox.clip(old, next).isPresent()) {
               return entity;
            }
         }
      }

      return null;
   }

   private boolean isValidVictim(LivingEntity entity) {
      if (entity != null && entity.isAlive()) {
         Entity owner = this.getOwnerEntity();
         if (entity == owner) {
            return false;
         } else if (entity instanceof KerEntity) {
            return false;
         } else {
            return entity.getType().is(STONY_TAG) ? false : !KerAttackUtil.isDullAlly(entity);
         }
      } else {
         return false;
      }
   }

   private Entity getOwnerEntity() {
      if (this.ownerId != null && this.level() instanceof ServerLevel serverLevel) {
         Entity entity = serverLevel.getEntity(this.ownerId);
         if (entity != null) {
            return entity;
         }
      }

      return this;
   }

   private LivingEntity getTarget() {
      if (this.targetId != null && this.level() instanceof ServerLevel serverLevel) {
         Entity entity = serverLevel.getEntity(this.targetId);
         if (entity instanceof LivingEntity) {
            return (LivingEntity)entity;
         }
      }

      return null;
   }

   private void impact(Vec3 pos) {
      if (!this.didImpact) {
         this.didImpact = true;
         this.entityData.set(IMPACTED, true);
         this.entityData.set(OUTRO_TICKS, 0);
         this.setDeltaMovement(Vec3.ZERO);
         this.setPos(pos);
         if (this.level() instanceof ServerLevel level) {
            sendShakeNearby(level, pos, 24, 1.55F);
            KerAttackUtil.lanceImpact(level, this.getOwnerEntity(), pos, this.explosionPower, false);
            KerAttackUtil.damageNearby(level, this.getOwnerEntity(), pos, 3.25, 8.0F);
         }
      }
   }

   private static void sendShakeNearby(ServerLevel level, Vec3 pos, int ticks, float intensity) {
      if (DullingNetwork.CHANNEL != null) {
         double rangeSqr = 5184.0;

         for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos.x, pos.y, pos.z) <= rangeSqr) {
               DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(ticks, intensity));
            }
         }
      }
   }

   private void updateRotation(Vec3 dir) {
      if (!(dir.lengthSqr() < 1.0E-8)) {
         dir = dir.normalize();
         double horizontal = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
         float yaw = (float)(Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90.0F;
         float pitch = -((float)(Mth.atan2(dir.y, horizontal) * (180.0 / Math.PI)));
         this.setYRot(yaw);
         this.setXRot(pitch);
      }
   }

   private static float smooth(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   public float getRenderScale() {
      return (Float)this.entityData.get(SCALE);
   }

   public boolean isImpactOutro() {
      return (Boolean)this.entityData.get(IMPACTED);
   }

   public int getOutroTicks() {
      return (Integer)this.entityData.get(OUTRO_TICKS);
   }

   public int getDarkLanceIndex() {
      return (Integer)this.entityData.get(INDEX);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.localTick = tag.getInt("LocalTick");
      this.entityData.set(SCALE, tag.getFloat("Scale"));
      this.entityData.set(IMPACTED, tag.getBoolean("Impacted"));
      this.entityData.set(OUTRO_TICKS, tag.getInt("OutroTicks"));
      this.entityData.set(INDEX, tag.getInt("Index"));
      this.explosionPower = tag.contains("ExplosionPower") ? tag.getFloat("ExplosionPower") : 3.25F;
      this.directHitDamage = tag.contains("DirectHitDamage") ? tag.getFloat("DirectHitDamage") : 14.0F;
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putInt("LocalTick", this.localTick);
      tag.putFloat("Scale", (Float)this.entityData.get(SCALE));
      tag.putBoolean("Impacted", (Boolean)this.entityData.get(IMPACTED));
      tag.putInt("OutroTicks", (Integer)this.entityData.get(OUTRO_TICKS));
      tag.putInt("Index", (Integer)this.entityData.get(INDEX));
      tag.putFloat("ExplosionPower", this.explosionPower);
      tag.putFloat("DirectHitDamage", this.directHitDamage);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
