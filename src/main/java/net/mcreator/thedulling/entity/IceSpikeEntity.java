package net.mcreator.thedulling.entity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

public class IceSpikeEntity extends Entity {
   private static final EntityDataAccessor<Float> ORIGIN_X = SynchedEntityData.defineId(IceSpikeEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> GROUND_Y = SynchedEntityData.defineId(IceSpikeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Float> ORIGIN_Z = SynchedEntityData.defineId(IceSpikeEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Boolean> PROTECT_PLAYER_ALLIES = SynchedEntityData.defineId(IceSpikeEntity.class, EntityDataSerializers.BOOLEAN);
   private static final int RISE_TICKS = 10;
   private static final int STAY_AFTER_RISE_TICKS = 5;
   private static final int DESCEND_TICKS = 5;
   private final Set<UUID> hitEntities = new HashSet<>();
   private UUID ownerUUID;

   public IceSpikeEntity(EntityType<? extends IceSpikeEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   public void setOrigin(double x, int groundY, double z) {
      this.entityData.set(ORIGIN_X, (float)x);
      this.entityData.set(GROUND_Y, groundY);
      this.entityData.set(ORIGIN_Z, (float)z);
      this.updatePositionFromAge(0);
   }

   public void setOwner(Entity owner) {
      this.ownerUUID = owner != null ? owner.getUUID() : null;
   }

   public Entity getOwnerEntity() {
      return this.ownerUUID != null && this.level() instanceof ServerLevel serverLevel ? serverLevel.getEntity(this.ownerUUID) : null;
   }

   public void setProtectPlayerAllies(boolean protectPlayerAllies) {
      this.entityData.set(PROTECT_PLAYER_ALLIES, protectPlayerAllies);
   }

   public boolean shouldProtectPlayerAllies() {
      return (Boolean)this.entityData.get(PROTECT_PLAYER_ALLIES);
   }

   private double getOriginX() {
      return (double)((Float)this.entityData.get(ORIGIN_X)).floatValue();
   }

   private int getGroundY() {
      return (Integer)this.entityData.get(GROUND_Y);
   }

   private double getOriginZ() {
      return (double)((Float)this.entityData.get(ORIGIN_Z)).floatValue();
   }

   private boolean hasValidSupportBlock() {
      BlockPos pos = BlockPos.containing(this.getOriginX(), (double)this.getGroundY(), this.getOriginZ());
      BlockState state = this.level().getBlockState(pos);
      return !state.isAir() && state.isCollisionShapeFullBlock(this.level(), pos);
   }

   private void updatePositionFromAge(int age) {
      double finalBaseY = (double)this.getGroundY() + 1.0;
      double startBaseY = finalBaseY - 4.0;
      double currentBaseY;
      if (age <= 10) {
         double progress = Mth.clamp((double)age / 10.0, 0.0, 1.0);
         currentBaseY = Mth.lerp(progress, startBaseY, finalBaseY);
      } else if (age <= 15) {
         currentBaseY = finalBaseY;
      } else {
         int descendAge = age - 15;
         double progress = Mth.clamp((double)descendAge / 5.0, 0.0, 1.0);
         currentBaseY = Mth.lerp(progress, finalBaseY, startBaseY);
      }

      this.setPos(this.getOriginX(), currentBaseY, this.getOriginZ());
   }

   private DamageSource freezeDamageSource() {
      return new DamageSource(
         this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.FREEZE), this, this.getOwnerEntity()
      );
   }

   private void spawnHitParticles(LivingEntity target) {
      if (this.level() instanceof ServerLevel server) {
         AABB var11 = target.getBoundingBox();

         for (int i = 0; i < 8; i++) {
            double px = Mth.lerp(this.random.nextDouble(), var11.minX, var11.maxX);
            double py = Mth.lerp(this.random.nextDouble(), var11.minY, var11.maxY);
            double pz = Mth.lerp(this.random.nextDouble(), var11.minZ, var11.maxZ);
            server.sendParticles((SimpleParticleType)ThedullingModParticleTypes.FROST_WAVE.get(), px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
         }
      }
   }

   private void damageEntitiesInSpike() {
      AABB box = this.getBoundingBox().inflate(0.05);
      Entity owner = this.getOwnerEntity();

      for (LivingEntity living : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
         if (living.isAlive()
            && !this.hitEntities.contains(living.getUUID())
            && (owner == null || living != owner)
            && (!this.shouldProtectPlayerAllies() || !(owner instanceof Player) || !(living instanceof Player))) {
            this.hitEntities.add(living.getUUID());
            living.hurt(this.freezeDamageSource(), 12.0F);
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2, false, true));
            this.spawnHitParticles(living);
         }
      }
   }

   protected void defineSynchedData() {
      this.entityData.define(ORIGIN_X, 0.0F);
      this.entityData.define(GROUND_Y, 0);
      this.entityData.define(ORIGIN_Z, 0.0F);
      this.entityData.define(PROTECT_PLAYER_ALLIES, true);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.contains("OriginX")) {
         this.entityData.set(ORIGIN_X, tag.getFloat("OriginX"));
      }

      if (tag.contains("GroundY")) {
         this.entityData.set(GROUND_Y, tag.getInt("GroundY"));
      }

      if (tag.contains("OriginZ")) {
         this.entityData.set(ORIGIN_Z, tag.getFloat("OriginZ"));
      }

      if (tag.hasUUID("Owner")) {
         this.ownerUUID = tag.getUUID("Owner");
      }

      if (tag.contains("ProtectPlayerAllies")) {
         this.entityData.set(PROTECT_PLAYER_ALLIES, tag.getBoolean("ProtectPlayerAllies"));
      }

      this.updatePositionFromAge(this.tickCount);
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putFloat("OriginX", (Float)this.entityData.get(ORIGIN_X));
      tag.putInt("GroundY", (Integer)this.entityData.get(GROUND_Y));
      tag.putFloat("OriginZ", (Float)this.entityData.get(ORIGIN_Z));
      if (this.ownerUUID != null) {
         tag.putUUID("Owner", this.ownerUUID);
      }

      tag.putBoolean("ProtectPlayerAllies", (Boolean)this.entityData.get(PROTECT_PLAYER_ALLIES));
   }

   public void tick() {
      super.tick();
      this.noPhysics = true;
      this.setNoGravity(true);
      this.setDeltaMovement(Vec3.ZERO);
      this.updatePositionFromAge(this.tickCount);
      if (!this.level().isClientSide) {
         if (this.tickCount == 1) {
            if (!this.hasValidSupportBlock()) {
               this.discard();
               return;
            }

            SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "icespike"));
            if (sound != null) {
               this.level().playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.HOSTILE, 1.0F, 1.0F);
            }
         }

         this.damageEntitiesInSpike();
         if (this.tickCount >= 20) {
            this.discard();
         }
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public void push(Entity entity) {
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
