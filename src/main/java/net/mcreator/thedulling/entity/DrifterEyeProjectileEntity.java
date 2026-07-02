package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

public class DrifterEyeProjectileEntity extends ThrowableItemProjectile {
   private static final ResourceLocation DRIFTER_WARP_PARTICLE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "drifterwarp");
   private static final ResourceLocation DRIFTER_TELEPORT_SOUND_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "drifterteleport");
   private boolean returnToOwner = true;
   private boolean thrownFromOffhand = false;

   public DrifterEyeProjectileEntity(EntityType<? extends DrifterEyeProjectileEntity> type, Level level) {
      super(type, level);
   }

   public DrifterEyeProjectileEntity(Level level, LivingEntity owner) {
      super((EntityType)ThedullingModEntities.DRIFTER_EYE_PROJECTILE.get(), owner, level);
   }

   public DrifterEyeProjectileEntity(Level level, double x, double y, double z) {
      super((EntityType)ThedullingModEntities.DRIFTER_EYE_PROJECTILE.get(), x, y, z, level);
   }

   public void setReturnToOwner(boolean returnToOwner) {
      this.returnToOwner = returnToOwner;
   }

   public void setThrownFromOffhand(boolean thrownFromOffhand) {
      this.thrownFromOffhand = thrownFromOffhand;
   }

   protected Item getDefaultItem() {
      return (Item)ThedullingModItems.DRIFTER_EYE.get();
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void tick() {
      super.tick();
      if (this.level() instanceof ServerLevel serverLevel) {
         this.spawnTrailParticles(serverLevel);
      }
   }

   protected void onHitEntity(EntityHitResult result) {
      super.onHitEntity(result);
      if (this.level() instanceof ServerLevel serverLevel) {
         Entity var12 = this.getOwner();
         Entity target = result.getEntity();
         if (target != var12) {
            this.spawnBurstParticles(serverLevel, this.getX(), this.getY(), this.getZ(), 32);
            this.playTeleportSound(serverLevel, this.getX(), this.getY(), this.getZ());
            if (var12 != null && !var12.isRemoved()) {
               double oldX = target.getX();
               double oldY = target.getY();
               double oldZ = target.getZ();
               target.stopRiding();
               target.ejectPassengers();
               if (target instanceof ServerPlayer serverPlayer) {
                  serverPlayer.connection.teleport(var12.getX(), var12.getY(), var12.getZ(), target.getYRot(), target.getXRot());
               } else {
                  target.teleportTo(var12.getX(), var12.getY(), var12.getZ());
               }

               target.setDeltaMovement(Vec3.ZERO);
               target.hasImpulse = true;
               this.spawnBurstParticles(serverLevel, oldX, oldY + (double)target.getBbHeight() * 0.5, oldZ, 32);
               this.spawnBurstParticles(serverLevel, var12.getX(), var12.getY() + (double)var12.getBbHeight() * 0.5, var12.getZ(), 48);
               this.playTeleportSound(serverLevel, oldX, oldY, oldZ);
               this.playTeleportSound(serverLevel, var12.getX(), var12.getY(), var12.getZ());
            }

            this.discard();
         }
      }
   }

   protected void onHit(HitResult result) {
      if (result.getType() == Type.BLOCK) {
         if (this.level() instanceof ServerLevel serverLevel) {
            this.spawnBurstParticles(serverLevel, this.getX(), this.getY(), this.getZ(), 48);
            this.playTeleportSound(serverLevel, this.getX(), this.getY(), this.getZ());
            this.returnEyeToOwnerOrDrop(serverLevel);
            Entity owner = this.getOwner();
            if (owner != null) {
               this.spawnBurstParticles(serverLevel, owner.getX(), owner.getY() + (double)owner.getBbHeight() * 0.5, owner.getZ(), 24);
               this.playTeleportSound(serverLevel, owner.getX(), owner.getY(), owner.getZ());
            }

            this.discard();
         }
      } else {
         super.onHit(result);
      }
   }

   private void returnEyeToOwnerOrDrop(ServerLevel level) {
      if (this.returnToOwner) {
         ItemStack returned = new ItemStack((ItemLike)ThedullingModItems.DRIFTER_EYE.get());
         if (this.getOwner() instanceof Player player && !player.isRemoved()) {
            InteractionHand preferredHand = this.thrownFromOffhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            if (player.getItemInHand(preferredHand).isEmpty()) {
               player.setItemInHand(preferredHand, returned);
               return;
            }

            if (player.addItem(returned)) {
               return;
            }

            player.drop(returned, false);
            return;
         }

         ItemEntity item = new ItemEntity(level, this.getX(), this.getY(), this.getZ(), returned);
         item.setDefaultPickUpDelay();
         level.addFreshEntity(item);
      }
   }

   private void spawnTrailParticles(ServerLevel level) {
      SimpleParticleType particle = getDrifterWarpParticle();
      if (particle != null) {
         Vec3 velocity = this.getDeltaMovement();
         level.sendParticles(particle, this.getX(), this.getY(), this.getZ(), 2, 0.04, 0.04, 0.04, 0.01);
         level.sendParticles(
            particle, this.getX() - velocity.x * 0.5, this.getY() - velocity.y * 0.5, this.getZ() - velocity.z * 0.5, 1, 0.025, 0.025, 0.025, 0.005
         );
      }
   }

   private void spawnBurstParticles(ServerLevel level, double x, double y, double z, int count) {
      SimpleParticleType particle = getDrifterWarpParticle();
      if (particle != null) {
         level.sendParticles(particle, x, y, z, count, 0.55, 0.55, 0.55, 0.16);
      }
   }

   private void playTeleportSound(ServerLevel level, double x, double y, double z) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(DRIFTER_TELEPORT_SOUND_ID);
      if (sound != null) {
         float pitch = 0.75F + this.random.nextFloat() * 0.55F;
         level.playSound(null, x, y, z, sound, SoundSource.PLAYERS, 0.9F, pitch);
      }
   }

   private static SimpleParticleType getDrifterWarpParticle() {
      ParticleType<?> type = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(DRIFTER_WARP_PARTICLE_ID);
      return type instanceof SimpleParticleType ? (SimpleParticleType)type : null;
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putBoolean("ReturnToOwner", this.returnToOwner);
      tag.putBoolean("ThrownFromOffhand", this.thrownFromOffhand);
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.returnToOwner = tag.getBoolean("ReturnToOwner");
      this.thrownFromOffhand = tag.getBoolean("ThrownFromOffhand");
   }
}
