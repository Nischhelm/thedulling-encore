package net.mcreator.thedulling.entity;

import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

public class BloodVortexEntity extends Entity {
   public static final float BASE_RADIUS = 1.5F;
   public static final double SPEED = 0.38;
   public static final int MAX_LIFE_TICKS = 100;
   public static final int FADE_TICKS = 5;
   public static final int DAMAGE_INTERVAL = 3;
   public static final float DAMAGE_PER_PULSE = 4.0F;
   public static final float REQUIRED_DAMAGE = 40.0F;
   private static final ResourceKey<DamageType> TORTURE_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "torture_damage")
   );
   private UUID ownerUuid;
   private float totalDamageDealt = 0.0F;

   public BloodVortexEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends BloodVortexEntity>)ThedullingModEntities.BLOOD_VORTEX.get(), level);
   }

   public BloodVortexEntity(EntityType<? extends BloodVortexEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void setOwnerPlayer(ServerPlayer player) {
      this.ownerUuid = player.getUUID();
   }

   public UUID getOwnerUuid() {
      return this.ownerUuid;
   }

   public float getTotalDamageDealt() {
      return this.totalDamageDealt;
   }

   public EntityDimensions getDimensions(Pose pose) {
      return EntityDimensions.scalable(3.0F, 3.0F);
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.hasUUID("Owner")) {
         this.ownerUuid = tag.getUUID("Owner");
      }

      this.totalDamageDealt = tag.getFloat("TotalDamageDealt");
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      if (this.ownerUuid != null) {
         tag.putUUID("Owner", this.ownerUuid);
      }

      tag.putFloat("TotalDamageDealt", this.totalDamageDealt);
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public void tick() {
      super.tick();
      this.setOldPosAndRot();
      this.setPos(this.position().add(this.getDeltaMovement()));
      if (this.level() instanceof ServerLevel serverLevel) {
         this.spawnBloodParticles(serverLevel);
         if (this.tickCount % 3 == 0) {
            this.damageOverlappingEntities(serverLevel);
         }

         if (this.tickCount >= 100) {
            this.applyPaybackIfNeeded(serverLevel);
            this.discard();
         }
      }
   }

   private void spawnBloodParticles(ServerLevel level) {
      ParticleType<?> raw = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "blood"));
      if (raw instanceof SimpleParticleType particle) {
         for (int i = 0; i < 10; i++) {
            double vx = (level.random.nextDouble() - 0.5) * 0.42;
            double vy = (level.random.nextDouble() - 0.5) * 0.42;
            double vz = (level.random.nextDouble() - 0.5) * 0.42;
            level.sendParticles(
               particle,
               this.getX() + (level.random.nextDouble() - 0.5) * 1.5 * 1.4,
               this.getY() + (level.random.nextDouble() - 0.5) * 1.5 * 1.4,
               this.getZ() + (level.random.nextDouble() - 0.5) * 1.5 * 1.4,
               1,
               vx,
               vy,
               vz,
               0.0
            );
         }
      }
   }

   private void damageOverlappingEntities(ServerLevel level) {
      float currentRadius = this.getCurrentRenderRadius(0.0F);
      AABB box = this.getBoundingBox().inflate((double)currentRadius);
      List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && !e.isRemoved());
      DamageSource source = this.tortureDamage(level);
      MobEffect bleeding = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "bleeding"));

      for (LivingEntity target : victims) {
         if (this.ownerUuid == null || !this.ownerUuid.equals(target.getUUID())) {
            double distSqr = target.getBoundingBox().getCenter().distanceToSqr(this.position());
            double maxDist = (double)currentRadius + (double)target.getBbWidth() * 0.5;
            if (!(distSqr > maxDist * maxDist)) {
               float before = target.getHealth();
               boolean hurt = target.hurt(source, 4.0F);
               float actual = Math.max(0.0F, before - target.getHealth());
               if (hurt && actual > 0.0F) {
                  this.totalDamageDealt += actual;
                  if (bleeding != null) {
                     target.addEffect(new MobEffectInstance(bleeding, 200, 0, false, false, true));
                  }
               }
            }
         }
      }
   }

   private void applyPaybackIfNeeded(ServerLevel level) {
      float deficit = Math.max(0.0F, 40.0F - this.totalDamageDealt);
      if (!(deficit <= 0.0F) && this.ownerUuid != null) {
         ServerPlayer owner = level.getServer().getPlayerList().getPlayer(this.ownerUuid);
         if (owner != null && owner.isAlive() && !owner.isRemoved()) {
            owner.hurt(this.tortureDamage(level), deficit);
         }
      }
   }

   private DamageSource tortureDamage(ServerLevel level) {
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(TORTURE_DAMAGE));
   }

   public float getCurrentRenderRadius(float partialTick) {
      float age = (float)this.tickCount + partialTick;
      float intro = Math.min(1.0F, age / 5.0F);
      float outro = Math.min(1.0F, (100.0F - age) / 5.0F);
      intro = smooth(intro);
      outro = smooth(Math.max(0.0F, outro));
      return 1.5F * intro * outro;
   }

   private static float smooth(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      return t * t * (3.0F - 2.0F * t);
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 4096.0;
   }
}
