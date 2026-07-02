package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class PlasmaSphereEntity extends Projectile {
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final ResourceKey<DamageType> PLASMA_DAMAGE_KEY = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "plasma_damage")
   );
   private static final ResourceKey<DamageType> CURSED_DAMAGE_KEY = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "cursed_damage")
   );
   private static final EntityDataAccessor<Integer> TEXTURE_VARIANT = SynchedEntityData.defineId(PlasmaSphereEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> IGNITES_ENTITIES = SynchedEntityData.defineId(PlasmaSphereEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> IGNITES_BLOCKS = SynchedEntityData.defineId(PlasmaSphereEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> PASSTHROUGH_DULL = SynchedEntityData.defineId(PlasmaSphereEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> CURSED_DAMAGE = SynchedEntityData.defineId(PlasmaSphereEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Float> BONUS_MAX_DAMAGE = SynchedEntityData.defineId(PlasmaSphereEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> SPEED_MULTIPLIER = SynchedEntityData.defineId(PlasmaSphereEntity.class, EntityDataSerializers.FLOAT);
   public static final int TEXTURE_DEFAULT = 0;
   public static final int TEXTURE_FRIENDLY = 1;
   public static final int TEXTURE_CURSED = 2;
   private static final double SPEED = 1.15;
   private static final int MAX_LIFETIME = 120;
   private static final ResourceLocation DEFAULT_TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/item/plasmaball.png");
   private static final ResourceLocation FRIENDLY_TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/item/friendlyplasmaball.png");
   private static final ResourceLocation CURSED_TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/item/cursedplasmaball.png");

   public PlasmaSphereEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends PlasmaSphereEntity>)ThedullingModEntities.PLASMA_SPHERE.get(), level);
   }

   public PlasmaSphereEntity(EntityType<? extends PlasmaSphereEntity> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
      this.entityData.define(TEXTURE_VARIANT, 0);
      this.entityData.define(IGNITES_ENTITIES, true);
      this.entityData.define(IGNITES_BLOCKS, true);
      this.entityData.define(PASSTHROUGH_DULL, true);
      this.entityData.define(CURSED_DAMAGE, false);
      this.entityData.define(BONUS_MAX_DAMAGE, 0.0F);
      this.entityData.define(SPEED_MULTIPLIER, 1.0F);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void shoot(Vec3 direction) {
      if (direction.lengthSqr() <= 1.0E-7) {
         this.setDeltaMovement(Vec3.ZERO);
      } else {
         Vec3 vel = direction.normalize().scale(this.getCurrentSpeed());
         this.setDeltaMovement(vel);
         this.updateRotationFromVelocity();
      }
   }

   public void setArmCannonConfig(boolean blazing, boolean cursed, float overclockBonusMaxDamage, float speedMultiplier) {
      this.setTextureVariant(cursed ? 2 : 1);
      this.setIgnitesEntities(blazing);
      this.setIgnitesBlocks(blazing);
      this.setPassthroughDull(false);
      this.setCursedDamage(cursed);
      this.setBonusMaxDamage(Math.max(0.0F, overclockBonusMaxDamage));
      this.setSpeedMultiplier(Math.max(0.05F, speedMultiplier));
   }

   public ResourceLocation getTextureResource() {
      return switch (this.getTextureVariant()) {
         case 1 -> FRIENDLY_TEXTURE;
         case 2 -> CURSED_TEXTURE;
         default -> DEFAULT_TEXTURE;
      };
   }

   public boolean isNoGravity() {
      return true;
   }

   public void tick() {
      super.tick();
      Vec3 motion = this.getDeltaMovement();
      if (motion.lengthSqr() <= 1.0E-7) {
         this.discard();
      } else {
         motion = motion.normalize().scale(this.getCurrentSpeed());
         this.setDeltaMovement(motion);
         this.updateRotationFromVelocity();
         HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
         if (hit.getType() != Type.MISS) {
            this.onHit(hit);
         }

         if (!this.isRemoved()) {
            Vec3 nextPos = this.position().add(this.getDeltaMovement());
            this.setPos(nextPos.x, nextPos.y, nextPos.z);
         }

         this.checkInsideBlocks();
         if (this.tickCount >= 120) {
            this.discard();
         }
      }
   }

   protected boolean canHitEntity(Entity entity) {
      if (!super.canHitEntity(entity)) {
         return false;
      } else if (entity == this.getOwner()) {
         return false;
      } else {
         return entity instanceof Projectile ? false : !entity.getType().is(DULL_TAG) || !this.hasPassthroughDull();
      }
   }

   protected void onHitEntity(EntityHitResult hitResult) {
      super.onHitEntity(hitResult);
      if (!this.level().isClientSide) {
         Entity hit = hitResult.getEntity();
         if (!hit.getType().is(DULL_TAG) || !this.hasPassthroughDull()) {
            hit.hurt(this.createDamageSource(), this.rollDamage());
            if (this.shouldIgniteEntities()) {
               hit.setSecondsOnFire(2);
            }

            this.discard();
         }
      }
   }

   protected void onHitBlock(BlockHitResult hitResult) {
      super.onHitBlock(hitResult);
      if (!this.level().isClientSide && this.shouldIgniteBlocks()) {
         this.tryPlaceFire(hitResult);
      }

      this.discard();
   }

   private void tryPlaceFire(BlockHitResult hitResult) {
      if (this.level() instanceof ServerLevel serverLevel) {
         Direction var6 = hitResult.getDirection();
         BlockPos placePos = hitResult.getBlockPos().relative(var6);
         if (serverLevel.isEmptyBlock(placePos)) {
            BlockState fireState = BaseFireBlock.getState(serverLevel, placePos);
            if (fireState.canSurvive(serverLevel, placePos)) {
               serverLevel.setBlock(placePos, fireState, 11);
            }
         }
      }
   }

   private DamageSource createDamageSource() {
      ResourceKey<DamageType> key = this.dealsCursedDamage() ? CURSED_DAMAGE_KEY : PLASMA_DAMAGE_KEY;
      Entity owner = this.getOwner();
      return new DamageSource(
         this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key), (Entity)(owner != null ? owner : this), this
      );
   }

   private float rollDamage() {
      float bonusMax = this.getBonusMaxDamage();
      return bonusMax <= 0.0F ? 1.0F + (float)this.random.nextInt(2) : 1.0F + this.random.nextFloat() * (1.0F + bonusMax);
   }

   private void updateRotationFromVelocity() {
      Vec3 motion = this.getDeltaMovement();
      double horiz = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
      this.setYRot((float)(Mth.atan2(motion.x, motion.z) * 180.0F / (float)Math.PI));
      this.setXRot((float)(Mth.atan2(motion.y, horiz) * 180.0F / (float)Math.PI));
      this.yRotO = this.getYRot();
      this.xRotO = this.getXRot();
   }

   private double getCurrentSpeed() {
      return 1.15 * (double)this.getSpeedMultiplier();
   }

   private int getTextureVariant() {
      return (Integer)this.entityData.get(TEXTURE_VARIANT);
   }

   private void setTextureVariant(int variant) {
      this.entityData.set(TEXTURE_VARIANT, variant);
   }

   private boolean shouldIgniteEntities() {
      return (Boolean)this.entityData.get(IGNITES_ENTITIES);
   }

   private void setIgnitesEntities(boolean value) {
      this.entityData.set(IGNITES_ENTITIES, value);
   }

   private boolean shouldIgniteBlocks() {
      return (Boolean)this.entityData.get(IGNITES_BLOCKS);
   }

   private void setIgnitesBlocks(boolean value) {
      this.entityData.set(IGNITES_BLOCKS, value);
   }

   private boolean hasPassthroughDull() {
      return (Boolean)this.entityData.get(PASSTHROUGH_DULL);
   }

   private void setPassthroughDull(boolean value) {
      this.entityData.set(PASSTHROUGH_DULL, value);
   }

   private boolean dealsCursedDamage() {
      return (Boolean)this.entityData.get(CURSED_DAMAGE);
   }

   private void setCursedDamage(boolean value) {
      this.entityData.set(CURSED_DAMAGE, value);
   }

   private float getBonusMaxDamage() {
      return (Float)this.entityData.get(BONUS_MAX_DAMAGE);
   }

   private void setBonusMaxDamage(float value) {
      this.entityData.set(BONUS_MAX_DAMAGE, value);
   }

   private float getSpeedMultiplier() {
      return (Float)this.entityData.get(SPEED_MULTIPLIER);
   }

   private void setSpeedMultiplier(float value) {
      this.entityData.set(SPEED_MULTIPLIER, value);
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putInt("TextureVariant", this.getTextureVariant());
      tag.putBoolean("IgnitesEntities", this.shouldIgniteEntities());
      tag.putBoolean("IgnitesBlocks", this.shouldIgniteBlocks());
      tag.putBoolean("PassthroughDull", this.hasPassthroughDull());
      tag.putBoolean("CursedDamage", this.dealsCursedDamage());
      tag.putFloat("BonusMaxDamage", this.getBonusMaxDamage());
      tag.putFloat("SpeedMultiplier", this.getSpeedMultiplier());
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.contains("TextureVariant")) {
         this.setTextureVariant(tag.getInt("TextureVariant"));
      }

      if (tag.contains("IgnitesEntities")) {
         this.setIgnitesEntities(tag.getBoolean("IgnitesEntities"));
      }

      if (tag.contains("IgnitesBlocks")) {
         this.setIgnitesBlocks(tag.getBoolean("IgnitesBlocks"));
      }

      if (tag.contains("PassthroughDull")) {
         this.setPassthroughDull(tag.getBoolean("PassthroughDull"));
      }

      if (tag.contains("CursedDamage")) {
         this.setCursedDamage(tag.getBoolean("CursedDamage"));
      }

      if (tag.contains("BonusMaxDamage")) {
         this.setBonusMaxDamage(tag.getFloat("BonusMaxDamage"));
      }

      if (tag.contains("SpeedMultiplier")) {
         this.setSpeedMultiplier(tag.getFloat("SpeedMultiplier"));
      }
   }
}
