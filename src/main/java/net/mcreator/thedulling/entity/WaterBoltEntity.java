package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class WaterBoltEntity extends ThrowableProjectile {
   public WaterBoltEntity(EntityType<? extends WaterBoltEntity> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
   }

   public WaterBoltEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends WaterBoltEntity>)ThedullingModEntities.WATER_BOLT.get(), level);
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 4096.0;
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide()) {
         this.spawnTrailParticles();
      }
   }

   private void spawnTrailParticles() {
      Vec3 motion = this.getDeltaMovement();
      if (!(motion.lengthSqr() < 1.0E-6)) {
         Vec3 dir = motion.normalize();
         Vec3 ref = Math.abs(dir.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
         Vec3 right = dir.cross(ref).normalize();
         Vec3 up = right.cross(dir).normalize();
         double spin = ((double)this.tickCount + (double)this.level().getGameTime() * 0.0) * 0.95;

         for (int i = 0; i < 4; i++) {
            double angle = spin + (float) (Math.PI / 2) * (double)i;
            double radius = 0.13 + 0.015 * (double)(i % 2);
            double back = 0.08 + 0.05 * (double)i;
            Vec3 offset = right.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));
            Vec3 pos = this.position().subtract(dir.scale(back)).add(offset);
            if ((i & 1) == 0) {
               this.level().addParticle(ParticleTypes.SPLASH, pos.x, pos.y, pos.z, 0.0, 0.0, 0.0);
            } else {
               this.level().addParticle(ParticleTypes.BUBBLE, pos.x, pos.y, pos.z, 0.0, 0.0, 0.0);
            }
         }
      }
   }

   protected void onHitEntity(EntityHitResult result) {
      super.onHitEntity(result);
      if (!this.level().isClientSide()) {
         if (result.getEntity() instanceof LivingEntity target) {
            Entity var4 = this.getOwner();
            target.hurt(this.damageSources().indirectMagic(this, (Entity)(var4 == null ? this : var4)), 4.0F);
            target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.ARMOR_CRUSH.get(), 200, 0, false, true));
            this.spawnImpactParticles();
            this.discard();
         } else {
            this.discard();
         }
      }
   }

   protected void onHitBlock(BlockHitResult result) {
      super.onHitBlock(result);
      if (!this.level().isClientSide()) {
         this.spawnImpactParticles();
      }

      this.discard();
   }

   private void spawnImpactParticles() {
      if (this.level() instanceof ServerLevel serverLevel) {
         serverLevel.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY(), this.getZ(), 12, 0.15, 0.15, 0.15, 0.04);
         serverLevel.sendParticles(ParticleTypes.BUBBLE, this.getX(), this.getY(), this.getZ(), 10, 0.12, 0.12, 0.12, 0.03);
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
