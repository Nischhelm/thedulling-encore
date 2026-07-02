package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class ArcaneOrbEntity extends Projectile {
   private static final double SPEED = 0.85;
   private static final int MAX_LIFETIME = 120;
   private static final float DAMAGE = 5.0F;

   public ArcaneOrbEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends ArcaneOrbEntity>)ThedullingModEntities.ARCANE_ORB.get(), level);
   }

   public ArcaneOrbEntity(EntityType<? extends ArcaneOrbEntity> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void shoot(Vec3 direction) {
      if (direction.lengthSqr() <= 1.0E-7) {
         this.setDeltaMovement(Vec3.ZERO);
      } else {
         Vec3 vel = direction.normalize().scale(0.85);
         this.setDeltaMovement(vel);
         this.updateRotationFromVelocity();
      }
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
         motion = motion.normalize().scale(0.85);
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
      } else {
         return entity == this.getOwner() ? false : !(entity instanceof Projectile);
      }
   }

   protected void onHitEntity(EntityHitResult hitResult) {
      super.onHitEntity(hitResult);
      if (!this.level().isClientSide) {
         if (hitResult.getEntity() instanceof LivingEntity living) {
            Vec3 oldMotion = living.getDeltaMovement();
            boolean hurt = living.hurt(this.createDamageSource(), 5.0F);
            if (hurt) {
               living.setDeltaMovement(oldMotion);
               living.hasImpulse = false;
               living.hurtMarked = true;
            }

            this.discard();
         } else {
            this.discard();
         }
      }
   }

   protected void onHitBlock(BlockHitResult hitResult) {
      super.onHitBlock(hitResult);
      this.discard();
   }

   private DamageSource createDamageSource() {
      Entity owner = this.getOwner();
      return new DamageSource(
         this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MAGIC),
         (Entity)(owner != null ? owner : this),
         this
      );
   }

   private void updateRotationFromVelocity() {
      Vec3 motion = this.getDeltaMovement();
      double horiz = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
      this.setYRot((float)(Mth.atan2(motion.x, motion.z) * 180.0F / (float)Math.PI));
      this.setXRot((float)(Mth.atan2(motion.y, horiz) * 180.0F / (float)Math.PI));
      this.yRotO = this.getYRot();
      this.xRotO = this.getXRot();
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }
}
