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

public class KeresLanceEntity extends Entity {
   private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(KeresLanceEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(KeresLanceEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Boolean> LARGE = SynchedEntityData.defineId(KeresLanceEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> IMPACTED = SynchedEntityData.defineId(KeresLanceEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> OUTRO_TICKS = SynchedEntityData.defineId(KeresLanceEntity.class, EntityDataSerializers.INT);
   public static final int MODE_VOLLEY = 1;
   public static final int MODE_OVERHEAD = 2;
   private static final double SCREEN_SHAKE_RANGE = 56.0;
   private static final TagKey<EntityType<?>> STONY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "stony"));
   private UUID ownerId;
   private UUID targetId;
   private Vec3 startPos = Vec3.ZERO;
   private Vec3 hoverPos = Vec3.ZERO;
   private Vec3 lockedAim = Vec3.ZERO;
   private Vec3 impactPos = Vec3.ZERO;
   private int localTick = 0;
   private int captureTick = 0;
   private int throwTick = 0;
   private int windupTicks = 0;
   private boolean capturedAim = false;
   private boolean launched = false;
   private boolean didImpact = false;
   private float explosionPower = 1.0F;
   private boolean lightning = false;

   private static void sendShakeNearby(ServerLevel level, Vec3 pos, int ticks, float intensity) {
      double rangeSqr = 3136.0;

      for (ServerPlayer player : level.players()) {
         if (player.distanceToSqr(pos.x, pos.y, pos.z) <= rangeSqr) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(ticks, intensity));
         }
      }
   }

   public KeresLanceEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends KeresLanceEntity>)ThedullingModEntities.KERES_LANCE.get(), level);
   }

   public KeresLanceEntity(EntityType<? extends KeresLanceEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
      this.entityData.define(MODE, 0);
      this.entityData.define(SCALE, 1.0F);
      this.entityData.define(LARGE, false);
      this.entityData.define(IMPACTED, false);
      this.entityData.define(OUTRO_TICKS, 0);
   }

   public void initVolley(KerEntity owner, LivingEntity target, int index, Vec3 start, Vec3 hover, int captureTick, int throwTick) {
      this.ownerId = owner.getUUID();
      this.targetId = target.getUUID();
      this.startPos = start;
      this.hoverPos = hover;
      this.lockedAim = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
      this.captureTick = captureTick;
      this.throwTick = throwTick;
      this.explosionPower = 1.0F;
      this.lightning = false;
      this.entityData.set(MODE, 1);
      this.entityData.set(SCALE, 0.85F);
      this.entityData.set(LARGE, false);
      this.setPos(start);
      this.updateRotation(new Vec3(0.0, 1.0, 0.0));
   }

   public void initOverhead(KerEntity owner, LivingEntity target, Vec3 impact, boolean large) {
      this.ownerId = owner.getUUID();
      this.targetId = target.getUUID();
      this.impactPos = impact;
      this.windupTicks = large ? 18 : 5;
      this.explosionPower = large ? 2.0F : 1.0F;
      this.lightning = large;
      double height = large ? 8.5 : 6.0;
      this.startPos = impact.add(0.0, height, 0.0);
      this.hoverPos = this.startPos;
      this.entityData.set(MODE, 2);
      this.entityData.set(SCALE, large ? 1.55F : 1.0F);
      this.entityData.set(LARGE, large);
      this.setPos(this.startPos);
      this.updateRotation(new Vec3(0.0, -1.0, 0.0));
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
            int mode = (Integer)this.entityData.get(MODE);
            if (mode == 1) {
               this.tickVolley();
            } else if (mode == 2) {
               this.tickOverhead();
            } else {
               this.discard();
            }
         }
      }
   }

   private void tickVolley() {
      LivingEntity target = this.getTarget();
      if (this.localTick > 20) {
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
            this.setDeltaMovement(dir.scale(1.65));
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
         float t = smooth((float)this.localTick / 20.0F);
         Vec3 pos = this.startPos.lerp(this.hoverPos, (double)t);
         this.setPos(pos);
         Vec3 aim = target != null && target.isAlive() ? target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0) : this.hoverPos.add(0.0, 0.0, 8.0);
         Vec3 up = new Vec3(0.0, 1.0, 0.0);
         Vec3 toTarget = aim.subtract(pos);
         if (toTarget.lengthSqr() < 1.0E-6) {
            toTarget = up;
         }

         Vec3 visual = up.lerp(toTarget.normalize(), (double)t);
         this.updateRotation(visual);
      }
   }

   private void tickOverhead() {
      if (this.localTick <= this.windupTicks) {
         float t = smooth((float)this.localTick / (float)Math.max(1, this.windupTicks));
         double rise = this.entityData.get(LARGE) ? 2.25 : 0.75;
         Vec3 pos = this.startPos.add(0.0, rise * (double)t, 0.0);
         this.setPos(pos);
         this.updateRotation(new Vec3(0.0, -1.0, 0.0));
      } else {
         Vec3 toImpact = this.impactPos.subtract(this.position());
         if (toImpact.lengthSqr() < 0.45) {
            this.impact(this.impactPos);
         } else {
            Vec3 dir = toImpact.normalize();
            double speed = this.entityData.get(LARGE) ? 2.25 : 1.85;
            this.setDeltaMovement(dir.scale(speed));
            this.updateRotation(dir);
            this.moveProjectile();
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
                  entityHit.hurt(KerAttackUtil.plasmaDamage(level, this.getOwnerEntity()), 10.0F);
                  this.impact(entityHit.position().add(0.0, (double)entityHit.getBbHeight() * 0.5, 0.0));
               } else {
                  this.setPos(next);
                  if (this.launched && this.position().distanceToSqr(this.lockedAim) < 1.0) {
                     this.impact(this.lockedAim);
                  }

                  if (this.localTick > 120) {
                     this.impact(this.position());
                  }
               }
            }
         }
      }
   }

   private LivingEntity findEntityHit(Vec3 old, Vec3 next) {
      AABB scan = new AABB(old, next).inflate(0.75);

      for (LivingEntity entity : this.level().getEntitiesOfClass(LivingEntity.class, scan, e -> e != null && e.isAlive())) {
         if (this.isValidVictim(entity)) {
            AABB hitbox = entity.getBoundingBox().inflate(0.35);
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
            boolean largeImpact = (Boolean)this.entityData.get(LARGE) || this.lightning;
            boolean leaderImpact = this.getOwnerEntity() instanceof KeresLeaderEntity;
            sendShakeNearby(
               level,
               pos,
               leaderImpact ? (largeImpact ? 22 : 14) : (largeImpact ? 16 : 10),
               leaderImpact ? (largeImpact ? 1.45F : 1.15F) : (largeImpact ? 1.05F : 0.85F)
            );
            KerAttackUtil.lanceImpact(level, this.getOwnerEntity(), pos, this.explosionPower, this.lightning);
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

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.localTick = tag.getInt("LocalTick");
      this.entityData.set(MODE, tag.getInt("Mode"));
      this.entityData.set(SCALE, tag.getFloat("Scale"));
      this.entityData.set(LARGE, tag.getBoolean("Large"));
      this.explosionPower = tag.getFloat("ExplosionPower");
      this.lightning = tag.getBoolean("Lightning");
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putInt("LocalTick", this.localTick);
      tag.putInt("Mode", (Integer)this.entityData.get(MODE));
      tag.putFloat("Scale", (Float)this.entityData.get(SCALE));
      tag.putBoolean("Large", (Boolean)this.entityData.get(LARGE));
      tag.putFloat("ExplosionPower", this.explosionPower);
      tag.putBoolean("Lightning", this.lightning);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
