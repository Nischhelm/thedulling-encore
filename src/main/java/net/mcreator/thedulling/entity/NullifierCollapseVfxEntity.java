package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class NullifierCollapseVfxEntity extends Entity {
   public static final EntityDataAccessor<Float> MAX_RADIUS = SynchedEntityData.defineId(NullifierCollapseVfxEntity.class, EntityDataSerializers.FLOAT);
   public static final EntityDataAccessor<Integer> EXPAND_TICKS_DATA = SynchedEntityData.defineId(NullifierCollapseVfxEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Integer> IMPLODE_TICKS_DATA = SynchedEntityData.defineId(NullifierCollapseVfxEntity.class, EntityDataSerializers.INT);
   public static final EntityDataAccessor<Integer> EXPLODE_TICKS_DATA = SynchedEntityData.defineId(NullifierCollapseVfxEntity.class, EntityDataSerializers.INT);
   public static final int EXPAND_TICKS = 30;
   public static final int IMPLODE_TICKS = 3;
   public static final int EXPLODE_TICKS = 10;
   public static final int TOTAL_LIFETIME = 43;
   public static final int STATE_EXPANDING = 0;
   public static final int STATE_IMPLODING = 1;
   public static final int STATE_EXPLODING = 2;

   public NullifierCollapseVfxEntity(SpawnEntity packet, Level world) {
      this((EntityType<NullifierCollapseVfxEntity>)ThedullingModEntities.NULLIFIER_COLLAPSE_VFX.get(), world);
   }

   public NullifierCollapseVfxEntity(EntityType<NullifierCollapseVfxEntity> type, Level world) {
      super(type, world);
      this.noPhysics = true;
   }

   protected void defineSynchedData() {
      this.entityData.define(MAX_RADIUS, 3.0F);
      this.entityData.define(EXPAND_TICKS_DATA, 30);
      this.entityData.define(IMPLODE_TICKS_DATA, 3);
      this.entityData.define(EXPLODE_TICKS_DATA, 10);
   }

   public void configureCoreOnly(float maxRadius, int expandTicks, int implodeTicks) {
      this.entityData.set(MAX_RADIUS, Math.max(0.01F, maxRadius));
      this.entityData.set(EXPAND_TICKS_DATA, Math.max(1, expandTicks));
      this.entityData.set(IMPLODE_TICKS_DATA, Math.max(1, implodeTicks));
      this.entityData.set(EXPLODE_TICKS_DATA, 0);
   }

   public float getConfiguredMaxRadius() {
      return (Float)this.entityData.get(MAX_RADIUS);
   }

   public int getExpandTicks() {
      return Math.max(1, (Integer)this.entityData.get(EXPAND_TICKS_DATA));
   }

   public int getImplodeTicks() {
      return Math.max(1, (Integer)this.entityData.get(IMPLODE_TICKS_DATA));
   }

   public int getExplodeTicks() {
      return Math.max(0, (Integer)this.entityData.get(EXPLODE_TICKS_DATA));
   }

   public int getTotalLifetime() {
      return this.getExpandTicks() + this.getImplodeTicks() + this.getExplodeTicks();
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void tick() {
      super.tick();
      this.noPhysics = true;
      this.setDeltaMovement(0.0, 0.0, 0.0);
      if (!this.level().isClientSide && this.tickCount >= this.getTotalLifetime()) {
         this.discard();
      }
   }

   public int getVisualState() {
      if (this.tickCount < 30) {
         return 0;
      } else {
         return this.tickCount < 33 ? 1 : 2;
      }
   }

   public float getCoreVisualRadius(float partialTick) {
      float age = (float)this.tickCount + partialTick;
      int expandTicks = this.getExpandTicks();
      int implodeTicks = this.getImplodeTicks();
      float maxRadius = this.getConfiguredMaxRadius();
      if (age < (float)expandTicks) {
         float p = age / (float)expandTicks;
         p = smoothOut(p);
         return maxRadius * (0.03F + 0.97F * p);
      } else if (age < (float)(expandTicks + implodeTicks)) {
         float p = (age - (float)expandTicks) / (float)implodeTicks;
         p = clamp01(p);
         float inv = 1.0F - p;
         return maxRadius * inv * inv;
      } else {
         return 0.0F;
      }
   }

   public float getExplosionVisualRadius(float partialTick) {
      int explodeTicks = this.getExplodeTicks();
      if (explodeTicks <= 0) {
         return 0.0F;
      } else {
         float age = (float)this.tickCount + partialTick;
         float explosionAge = age - (float)this.getExpandTicks() - (float)this.getImplodeTicks();
         if (explosionAge < 0.0F) {
            return 0.0F;
         } else {
            float p = clamp01(explosionAge / (float)explodeTicks);
            float maxRadius = this.getConfiguredMaxRadius();
            return maxRadius * (0.05F + 1.28F * smoothOut(p));
         }
      }
   }

   public float getExplosionVisualAlpha(float partialTick) {
      int explodeTicks = this.getExplodeTicks();
      if (explodeTicks <= 0) {
         return 0.0F;
      } else {
         float age = (float)this.tickCount + partialTick;
         float explosionAge = age - (float)this.getExpandTicks() - (float)this.getImplodeTicks();
         if (explosionAge < 0.0F) {
            return 0.0F;
         } else {
            float p = clamp01(explosionAge / (float)explodeTicks);
            float alpha = 1.0F - p;
            return alpha * alpha;
         }
      }
   }

   private static float smoothOut(float p) {
      p = clamp01(p);
      return 1.0F - (1.0F - p) * (1.0F - p);
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   protected void readAdditionalSaveData(CompoundTag compound) {
   }

   protected void addAdditionalSaveData(CompoundTag compound) {
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isAttackable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public boolean shouldBeSaved() {
      return false;
   }

   public EntityDimensions getDimensions(Pose pose) {
      return EntityDimensions.scalable(0.1F, 0.1F);
   }
}
