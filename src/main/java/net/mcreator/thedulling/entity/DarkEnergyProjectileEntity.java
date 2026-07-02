package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class DarkEnergyProjectileEntity extends ThrowableProjectile {
   private boolean impactHandled = false;
   private Vec3 lockedMotion = null;

   public DarkEnergyProjectileEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends DarkEnergyProjectileEntity>)ThedullingModEntities.DARK_ENERGY_PROJECTILE.get(), level);
   }

   public DarkEnergyProjectileEntity(EntityType<? extends DarkEnergyProjectileEntity> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
   }

   public DarkEnergyProjectileEntity(Level level, LivingEntity owner) {
      this((EntityType<? extends DarkEnergyProjectileEntity>)ThedullingModEntities.DARK_ENERGY_PROJECTILE.get(), level);
      this.setOwner(owner);
   }

   protected void defineSynchedData() {
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public boolean isNoGravity() {
      return true;
   }

   public void tick() {
      super.tick();
      this.setNoGravity(true);
      Vec3 motion = this.getDeltaMovement();
      if (this.lockedMotion == null && motion.lengthSqr() > 1.0E-8) {
         this.lockedMotion = motion;
      }

      if (this.lockedMotion != null) {
         this.setDeltaMovement(this.lockedMotion);
      }

      if (!this.level().isClientSide && this.tickCount > 120) {
         this.discard();
      }
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putBoolean("ImpactHandled", this.impactHandled);
      if (this.lockedMotion != null) {
         tag.putDouble("LockedMotionX", this.lockedMotion.x);
         tag.putDouble("LockedMotionY", this.lockedMotion.y);
         tag.putDouble("LockedMotionZ", this.lockedMotion.z);
      }
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.contains("ImpactHandled")) {
         this.impactHandled = tag.getBoolean("ImpactHandled");
      }

      if (tag.contains("LockedMotionX") && tag.contains("LockedMotionY") && tag.contains("LockedMotionZ")) {
         this.lockedMotion = new Vec3(tag.getDouble("LockedMotionX"), tag.getDouble("LockedMotionY"), tag.getDouble("LockedMotionZ"));
      }
   }

   protected boolean canHitEntity(Entity entity) {
      if (!super.canHitEntity(entity)) {
         return false;
      } else {
         return entity == this.getOwner() ? false : !entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull")));
      }
   }

   protected void onHitEntity(EntityHitResult hitResult) {
      super.onHitEntity(hitResult);
   }

   protected void onHit(HitResult result) {
      super.onHit(result);
      if (!this.level().isClientSide && result.getType() != Type.MISS) {
         this.doImpact();
      }
   }

   private void doImpact() {
      if (!this.impactHandled && !this.isRemoved()) {
         this.impactHandled = true;
         if (this.level() instanceof ServerLevel level) {
            this.drainNearbyPlayersMana(level);
            level.explode(this, this.getX(), this.getY(), this.getZ(), 5.0F, ExplosionInteraction.MOB);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PHANTOM_DEATH, SoundSource.HOSTILE, 2.0F, 0.2F);
            this.discard();
         }
      }
   }

   private void drainNearbyPlayersMana(ServerLevel level) {
      double radius = 3.0;
      double radiusSqr = radius * radius;
      AABB area = this.getBoundingBox().inflate(radius);

      for (ServerPlayer player : level.getEntitiesOfClass(
         ServerPlayer.class, area, p -> p.isAlive() && p.distanceToSqr(this.getX(), this.getY(), this.getZ()) <= radiusSqr
      )) {
         int currentMana = ManaPlayerData.getCurrentMana(player);
         int drain = currentMana / 2;
         if (drain > 0) {
            ManaPlayerData.setCurrentMana(player, currentMana - drain);
         }
      }
   }
}
