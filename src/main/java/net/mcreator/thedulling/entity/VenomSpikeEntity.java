package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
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
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

public class VenomSpikeEntity extends AbstractArrow {
   private static final EntityDataAccessor<Boolean> SPENT = SynchedEntityData.defineId(VenomSpikeEntity.class, EntityDataSerializers.BOOLEAN);

   public VenomSpikeEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends VenomSpikeEntity>)ThedullingModEntities.VENOM_SPIKE.get(), level);
   }

   public VenomSpikeEntity(EntityType<? extends VenomSpikeEntity> type, Level level) {
      super(type, level);
      this.initVenomSpike();
   }

   public VenomSpikeEntity(Level level, LivingEntity shooter) {
      super((EntityType)ThedullingModEntities.VENOM_SPIKE.get(), shooter, level);
      this.initVenomSpike();
   }

   public VenomSpikeEntity(Level level, double x, double y, double z) {
      super((EntityType)ThedullingModEntities.VENOM_SPIKE.get(), x, y, z, level);
      this.initVenomSpike();
   }

   private void initVenomSpike() {
      this.pickup = Pickup.DISALLOWED;
      this.setBaseDamage(4.0);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SPENT, false);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public boolean isSpent() {
      return (Boolean)this.entityData.get(SPENT);
   }

   private void setSpent(boolean spent) {
      this.entityData.set(SPENT, spent);
      if (spent) {
         this.setBaseDamage(0.0);
      }
   }

   protected ItemStack getPickupItem() {
      return ItemStack.EMPTY;
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putBoolean("Spent", this.isSpent());
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.contains("Spent")) {
         this.setSpent(tag.getBoolean("Spent"));
      }
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide && !this.isSpent() && !this.inGround) {
         this.spawnTrailParticles((ServerLevel)this.level());
      }
   }

   private void spawnTrailParticles(ServerLevel serverLevel) {
      Vec3 motion = this.getDeltaMovement();
      double px = this.getX() - motion.x * 0.25;
      double py = this.getY() + 0.1 - motion.y * 0.25;
      double pz = this.getZ() - motion.z * 0.25;
      serverLevel.sendParticles((SimpleParticleType)ThedullingModParticleTypes.PLAGUE_SPORE.get(), px, py, pz, 2, 0.04, 0.04, 0.04, 0.0);
   }

   protected boolean canHitEntity(Entity entity) {
      return !this.isSpent() && super.canHitEntity(entity);
   }

   protected void onHitBlock(BlockHitResult hitResult) {
      if (!this.level().isClientSide && !this.isSpent()) {
         Vec3 impactPos = hitResult.getLocation();
         this.doLandingBurst(impactPos);
         if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.MYCELIUM, impactPos.x, impactPos.y, impactPos.z, 24, 0.25, 0.25, 0.25, 0.03);
         }

         this.setSpent(true);
         this.discard();
      }
   }

   protected void onHitEntity(EntityHitResult hitResult) {
      if (!this.level().isClientSide && !this.isSpent()) {
         Entity target = hitResult.getEntity();
         Entity owner = this.getOwner();
         float damage = 4.0F + this.random.nextFloat() * 4.0F;
         target.hurt(this.damageSources().arrow(this, (Entity)(owner != null ? owner : this)), damage);
         this.doLandingBurst(hitResult.getLocation());
         this.setSpent(true);
         if (this.level() instanceof ServerLevel serverLevel) {
            Vec3 impactPos = hitResult.getLocation();
            serverLevel.sendParticles(ParticleTypes.MYCELIUM, impactPos.x, impactPos.y, impactPos.z, 24, 0.25, 0.25, 0.25, 0.03);
         }

         this.discard();
      }
   }

   private void doLandingBurst(Vec3 impactPos) {
      if (this.level() instanceof ServerLevel serverLevel) {
         SoundEvent splash = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "acidsplash"));
         if (splash != null) {
            serverLevel.playSound(null, impactPos.x, impactPos.y, impactPos.z, splash, SoundSource.HOSTILE, 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
         }

         serverLevel.sendParticles(
            (SimpleParticleType)ThedullingModParticleTypes.PLAGUE_SPORE.get(), impactPos.x, impactPos.y, impactPos.z, 28, 0.22, 0.22, 0.22, 0.04
         );
         double radius = 1.5;
         AABB area = new AABB(
            impactPos.x - radius, impactPos.y - radius, impactPos.z - radius, impactPos.x + radius, impactPos.y + radius, impactPos.z + radius
         );

         for (LivingEntity living : serverLevel.getEntitiesOfClass(
            LivingEntity.class, area, e -> e.isAlive() && e.distanceToSqr(impactPos.x, impactPos.y, impactPos.z) <= radius * radius
         )) {
            living.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.VIRAL_PLAGUE.get(), 600, 1, false, true, true));
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 300, 0, false, true, true));
            this.halveBeneficialEffects(living);
         }
      }
   }

   private void halveBeneficialEffects(LivingEntity living) {
      for (MobEffectInstance instance : new ArrayList<>(living.getActiveEffects())) {
         if (instance.getEffect().getCategory() == MobEffectCategory.BENEFICIAL) {
            int halvedDuration = Math.max(1, instance.getDuration() / 2);
            living.removeEffect(instance.getEffect());
            living.addEffect(
               new MobEffectInstance(
                  instance.getEffect(), halvedDuration, instance.getAmplifier(), instance.isAmbient(), instance.isVisible(), instance.showIcon()
               )
            );
         }
      }
   }
}
