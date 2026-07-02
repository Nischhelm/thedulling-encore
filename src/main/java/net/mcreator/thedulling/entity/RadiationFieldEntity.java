package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class RadiationFieldEntity extends Entity {
   private static final EntityDataAccessor<Float> DATA_MAX_RADIUS = SynchedEntityData.defineId(RadiationFieldEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> DATA_LIFETIME_TICKS = SynchedEntityData.defineId(RadiationFieldEntity.class, EntityDataSerializers.INT);
   private static final int FADE_TICKS = 20;
   private static final TagKey<EntityType<?>> STONY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "stony"));

   public RadiationFieldEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends RadiationFieldEntity>)ThedullingModEntities.RADIATION_FIELD.get(), level);
   }

   public RadiationFieldEntity(EntityType<? extends RadiationFieldEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_MAX_RADIUS, 4.5F);
      this.entityData.define(DATA_LIFETIME_TICKS, 400);
   }

   public void tick() {
      super.tick();
      this.noPhysics = true;
      this.setNoGravity(true);
      this.setDeltaMovement(Vec3.ZERO);
      if (!this.level().isClientSide) {
         this.applyFieldEffects();
      }

      if (this.tickCount >= this.getLifetimeTicks()) {
         this.discard();
      }
   }

   private void applyFieldEffects() {
      float radius = this.getCurrentLogicalRadius();
      if (!(radius <= 0.05F)) {
         AABB box = this.getBoundingBox().inflate((double)radius);

         for (LivingEntity living : this.level().getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            if (living.getType().is(STONY_TAG)) {
               double dist = living.position().distanceTo(this.position());
               if (!(dist > (double)radius)) {
                  living.setSecondsOnFire(1);
                  MobEffectInstance slow = living.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
                  if (slow == null || slow.getAmplifier() < 1 || slow.getDuration() <= 40) {
                     living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1, false, true, true));
                  }

                  MobEffectInstance weak = living.getEffect(MobEffects.WEAKNESS);
                  if (weak == null || weak.getAmplifier() < 0 || weak.getDuration() <= 40) {
                     living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0, false, true, true));
                  }
               }
            }
         }
      }
   }

   public float getMaxRadius() {
      return (Float)this.entityData.get(DATA_MAX_RADIUS);
   }

   public void setMaxRadius(float radius) {
      this.entityData.set(DATA_MAX_RADIUS, Math.max(0.5F, radius));
   }

   public int getLifetimeTicks() {
      return (Integer)this.entityData.get(DATA_LIFETIME_TICKS);
   }

   public void setLifetimeTicks(int ticks) {
      this.entityData.set(DATA_LIFETIME_TICKS, Math.max(40, ticks));
   }

   public float getOuterVisualRadius(float partialTick) {
      float scale = getFadeScale((float)this.tickCount + partialTick, this.getLifetimeTicks());
      float pulse = 1.0F
         + 0.045F * Mth.sin(((float)this.tickCount + partialTick) * 0.27F)
         + 0.02F * Mth.sin(((float)this.tickCount + partialTick) * 0.63F + 1.8F);
      return this.getMaxRadius() * scale * pulse;
   }

   public float getInnerVisualRadius(float partialTick) {
      return Math.max(0.05F, this.getOuterVisualRadius(partialTick) - 0.5F);
   }

   public float getVisualAlpha(float partialTick) {
      return getFadeScale((float)this.tickCount + partialTick, this.getLifetimeTicks());
   }

   public float getCurrentLogicalRadius() {
      float scale = getFadeScale((float)this.tickCount, this.getLifetimeTicks());
      float pulse = 1.0F + 0.045F * Mth.sin((float)this.tickCount * 0.27F) + 0.02F * Mth.sin((float)this.tickCount * 0.63F + 1.8F);
      return this.getMaxRadius() * scale * pulse;
   }

   private static float getFadeScale(float age, int lifetime) {
      if (age < 20.0F) {
         return easeOutCubic(Mth.clamp(age / 20.0F, 0.0F, 1.0F));
      } else if (age > (float)(lifetime - 20)) {
         float remaining = Mth.clamp(((float)lifetime - age) / 20.0F, 0.0F, 1.0F);
         return easeOutCubic(remaining);
      } else {
         return 1.0F;
      }
   }

   private static float easeOutCubic(float t) {
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.contains("MaxRadius")) {
         this.setMaxRadius(tag.getFloat("MaxRadius"));
      }

      if (tag.contains("LifetimeTicks")) {
         this.setLifetimeTicks(tag.getInt("LifetimeTicks"));
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putFloat("MaxRadius", this.getMaxRadius());
      tag.putInt("LifetimeTicks", this.getLifetimeTicks());
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public boolean isAttackable() {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public PushReaction getPistonPushReaction() {
      return PushReaction.IGNORE;
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      double max = (double)this.getMaxRadius() + 16.0;
      return distance < max * max * 8.0;
   }

   public AABB getBoundingBoxForCulling() {
      double r = (double)this.getMaxRadius() + 3.0;
      return new AABB(this.getX() - r, this.getY() - r, this.getZ() - r, this.getX() + r, this.getY() + r, this.getZ() + r);
   }
}
