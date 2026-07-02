package net.mcreator.thedulling.entity;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.util.ShadowOrbDamageHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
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
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import org.jetbrains.annotations.Nullable;

public class ShadowOrbEntity extends Entity {
   public static final int STATE_ORB = 0;
   public static final int STATE_IMPLODING = 1;
   public static final int STATE_EXPLODING = 2;
   private static final int ORB_FADE_TICKS = 5;
   private static final double PULL_RADIUS = 8.0;
   private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(ShadowOrbEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> DATA_MAX_RADIUS = SynchedEntityData.defineId(ShadowOrbEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> DATA_LIFETIME_TICKS = SynchedEntityData.defineId(ShadowOrbEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_EXPLOSION_TICKS = SynchedEntityData.defineId(ShadowOrbEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> DATA_EXPLOSION_RADIUS = SynchedEntityData.defineId(ShadowOrbEntity.class, EntityDataSerializers.FLOAT);
   private static final ResourceKey<DamageType> RICOCHET_DAMAGE_TYPE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "ricochet_damage")
   );
   private int phaseTicks = 0;
   private float storedDamage = 0.0F;
   private UUID ownerUUID;
   private final Set<UUID> alreadyHit = new HashSet<>();

   public ShadowOrbEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends ShadowOrbEntity>)ThedullingModEntities.SHADOW_ORB.get(), level);
   }

   public ShadowOrbEntity(EntityType<? extends ShadowOrbEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_STATE, 0);
      this.entityData.define(DATA_MAX_RADIUS, 1.85F);
      this.entityData.define(DATA_LIFETIME_TICKS, 200);
      this.entityData.define(DATA_EXPLOSION_TICKS, 12);
      this.entityData.define(DATA_EXPLOSION_RADIUS, 6.0F);
   }

   public void tick() {
      super.tick();
      this.noPhysics = true;
      this.setNoGravity(true);
      this.setDeltaMovement(Vec3.ZERO);
      int state = this.getState();
      if (state == 0) {
         if (!this.level().isClientSide) {
            this.captureNearbyProjectiles();
         }

         if (this.tickCount >= this.getLifetimeTicks() - 5) {
            this.setState(1);
            this.phaseTicks = 0;
         }
      } else if (state == 1) {
         if (!this.level().isClientSide) {
            this.captureNearbyProjectiles();
         }

         this.phaseTicks++;
         if (this.phaseTicks >= 5) {
            this.triggerExplosion();
         }
      } else {
         if (state == 2) {
            this.phaseTicks++;
            if (!this.level().isClientSide) {
               this.damageEntitiesInExplosionRing();
            }

            if (this.phaseTicks >= this.getExplosionTicks()) {
               this.discard();
            }
         }
      }
   }

   private void triggerExplosion() {
      if (this.getState() != 2) {
         this.setState(2);
         this.phaseTicks = 0;
         this.alreadyHit.clear();
         if (!this.level().isClientSide) {
            float pitch1 = 0.5F + this.random.nextFloat() * 0.1F;
            float pitch2 = 0.5F + this.random.nextFloat() * 0.1F;
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLAZE_DEATH, SoundSource.HOSTILE, 1.25F, pitch1);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PHANTOM_DEATH, SoundSource.HOSTILE, 1.25F, pitch2);
         }
      }
   }

   private void captureNearbyProjectiles() {
      AABB box = this.getBoundingBox().inflate(8.0);
      List<Projectile> projectiles = this.level().getEntitiesOfClass(Projectile.class, box, p -> p.isAlive() && p.getDeltaMovement().lengthSqr() > 0.01);
      Vec3 center = this.position();

      for (Projectile projectile : projectiles) {
         Vec3 toCenter = center.subtract(projectile.position());
         double dist = toCenter.length();
         if (!(dist > 8.0) && !(dist < 1.0E-4)) {
            if (dist <= 0.35) {
               float gained = ShadowOrbDamageHelper.resolveDamage(projectile);
               if (gained > 0.0F) {
                  this.storedDamage += gained;
               }

               this.level()
                  .playSound(
                     null, this.getX(), this.getY(), this.getZ(), SoundEvents.PHANTOM_HURT, SoundSource.HOSTILE, 1.0F, 0.5F + this.random.nextFloat() * 0.1F
                  );
               projectile.discard();
            } else {
               Vec3 dir = toCenter.normalize();
               double closeness = 1.0 - dist / 8.0;
               double strength = 0.4 + closeness * 1.1;
               Vec3 newMotion = projectile.getDeltaMovement().scale(0.6).add(dir.scale(strength));
               projectile.setDeltaMovement(newMotion);
               projectile.setNoGravity(true);
               projectile.hurtMarked = true;
            }
         }
      }
   }

   private void damageEntitiesInExplosionRing() {
      if (!(this.storedDamage <= 0.0F)) {
         float previousRadius = this.getExplosionRadiusAtTick(this.phaseTicks - 1);
         float currentRadius = this.getExplosionRadiusAtTick(this.phaseTicks);
         AABB box = this.getBoundingBox().inflate((double)this.getExplosionRadius() + 1.0);
         List<LivingEntity> list = this.level().getEntitiesOfClass(LivingEntity.class, box, livingx -> livingx.isAlive());
         DamageSource source = this.makeRicochetDamageSource();

         for (LivingEntity living : list) {
            if (!living.getUUID().equals(this.ownerUUID) && !this.alreadyHit.contains(living.getUUID())) {
               double dist = living.position().distanceTo(this.position());
               if (dist > (double)previousRadius && dist <= (double)currentRadius) {
                  this.alreadyHit.add(living.getUUID());
                  living.hurt(source, this.storedDamage);
               }
            }
         }
      }
   }

   private DamageSource makeRicochetDamageSource() {
      Registry<DamageType> registry = this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
      Holder<DamageType> holder = registry.getHolderOrThrow(RICOCHET_DAMAGE_TYPE);
      Entity owner = this.getOwnerEntity();
      return owner != null ? new DamageSource(holder, this, owner) : new DamageSource(holder, this);
   }

   @Nullable
   public Entity getOwnerEntity() {
      if (this.ownerUUID == null) {
         return null;
      } else {
         return this.level() instanceof ServerLevel serverLevel ? serverLevel.getEntity(this.ownerUUID) : null;
      }
   }

   public void setOwnerEntity(@Nullable Entity owner) {
      this.ownerUUID = owner != null ? owner.getUUID() : null;
   }

   public int getState() {
      return (Integer)this.entityData.get(DATA_STATE);
   }

   private void setState(int state) {
      this.entityData.set(DATA_STATE, state);
   }

   public float getMaxRadius() {
      return (Float)this.entityData.get(DATA_MAX_RADIUS);
   }

   public void setMaxRadius(float radius) {
      this.entityData.set(DATA_MAX_RADIUS, Math.max(0.1F, radius));
   }

   public int getLifetimeTicks() {
      return (Integer)this.entityData.get(DATA_LIFETIME_TICKS);
   }

   public void setLifetimeTicks(int ticks) {
      this.entityData.set(DATA_LIFETIME_TICKS, Math.max(10, ticks));
   }

   public int getExplosionTicks() {
      return (Integer)this.entityData.get(DATA_EXPLOSION_TICKS);
   }

   public void setExplosionTicks(int ticks) {
      this.entityData.set(DATA_EXPLOSION_TICKS, Math.max(4, ticks));
   }

   public float getExplosionRadius() {
      return (Float)this.entityData.get(DATA_EXPLOSION_RADIUS);
   }

   public void setExplosionRadius(float radius) {
      this.entityData.set(DATA_EXPLOSION_RADIUS, Math.max(0.5F, radius));
   }

   public float getStoredDamage() {
      return this.storedDamage;
   }

   public double getPullRadius() {
      return 8.0;
   }

   public int getPhaseTicks() {
      return this.phaseTicks;
   }

   public float getOrbVisualRadius(float partialTick) {
      if (this.getState() == 0) {
         if (this.tickCount < 5) {
            float t = Mth.clamp(((float)this.tickCount + partialTick) / 5.0F, 0.0F, 1.0F);
            return this.getMaxRadius() * easeOutCubic(t);
         } else {
            return this.getMaxRadius();
         }
      } else if (this.getState() == 1) {
         float t = Mth.clamp(((float)this.phaseTicks + partialTick) / 5.0F, 0.0F, 1.0F);
         return this.getMaxRadius() * (1.0F - t * t * t);
      } else {
         return 0.0F;
      }
   }

   public float getExplosionVisualRadius(float partialTick) {
      if (this.getState() != 2) {
         return 0.0F;
      } else {
         float t = Mth.clamp(((float)this.phaseTicks + partialTick) / (float)this.getExplosionTicks(), 0.0F, 1.0F);
         return this.getExplosionRadius() * easeOutCubic(t);
      }
   }

   public float getExplosionVisualAlpha(float partialTick) {
      if (this.getState() != 2) {
         return 0.0F;
      } else {
         float t = Mth.clamp(((float)this.phaseTicks + partialTick) / (float)this.getExplosionTicks(), 0.0F, 1.0F);
         float eased = easeOutCubic(t);
         return 1.0F - eased;
      }
   }

   private float getExplosionRadiusAtTick(int tick) {
      if (tick <= 0) {
         return 0.0F;
      } else {
         float t = Mth.clamp((float)tick / (float)this.getExplosionTicks(), 0.0F, 1.0F);
         return this.getExplosionRadius() * easeOutCubic(t);
      }
   }

   private static float easeOutCubic(float t) {
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
      super.onSyncedDataUpdated(key);
      if (DATA_STATE.equals(key)) {
         this.phaseTicks = 0;
      }
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.contains("State")) {
         this.setState(tag.getInt("State"));
      }

      if (tag.contains("MaxRadius")) {
         this.setMaxRadius(tag.getFloat("MaxRadius"));
      }

      if (tag.contains("LifetimeTicks")) {
         this.setLifetimeTicks(tag.getInt("LifetimeTicks"));
      }

      if (tag.contains("ExplosionTicks")) {
         this.setExplosionTicks(tag.getInt("ExplosionTicks"));
      }

      if (tag.contains("ExplosionRadius")) {
         this.setExplosionRadius(tag.getFloat("ExplosionRadius"));
      }

      if (tag.contains("StoredDamage")) {
         this.storedDamage = Math.max(0.0F, tag.getFloat("StoredDamage"));
      }

      if (tag.contains("PhaseTicks")) {
         this.phaseTicks = Math.max(0, tag.getInt("PhaseTicks"));
      }

      if (tag.hasUUID("OwnerUUID")) {
         this.ownerUUID = tag.getUUID("OwnerUUID");
      }
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putInt("State", this.getState());
      tag.putFloat("MaxRadius", this.getMaxRadius());
      tag.putInt("LifetimeTicks", this.getLifetimeTicks());
      tag.putInt("ExplosionTicks", this.getExplosionTicks());
      tag.putFloat("ExplosionRadius", this.getExplosionRadius());
      tag.putFloat("StoredDamage", this.storedDamage);
      tag.putInt("PhaseTicks", this.phaseTicks);
      if (this.ownerUUID != null) {
         tag.putUUID("OwnerUUID", this.ownerUUID);
      }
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

   protected void doWaterSplashEffect() {
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public PushReaction getPistonPushReaction() {
      return PushReaction.IGNORE;
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      double max = Math.max(this.getPullRadius(), (double)this.getExplosionRadius()) + 16.0;
      return distance < max * max * 8.0;
   }

   public AABB getBoundingBoxForCulling() {
      double r = Math.max(this.getPullRadius(), (double)this.getExplosionRadius()) + 2.0;
      return new AABB(this.getX() - r, this.getY() - r, this.getZ() - r, this.getX() + r, this.getY() + r, this.getZ() + r);
   }
}
