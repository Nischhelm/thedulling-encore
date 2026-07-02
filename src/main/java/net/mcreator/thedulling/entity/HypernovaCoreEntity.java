package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

public class HypernovaCoreEntity extends Projectile {
   private static final int CHARGE_TICKS = 80;
   private static final int MAX_LIFETIME = 400;
   private static final EntityDataAccessor<Float> LAUNCH_DX = SynchedEntityData.defineId(HypernovaCoreEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> LAUNCH_DY = SynchedEntityData.defineId(HypernovaCoreEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Float> LAUNCH_DZ = SynchedEntityData.defineId(HypernovaCoreEntity.class, EntityDataSerializers.FLOAT);

   public HypernovaCoreEntity(EntityType<? extends HypernovaCoreEntity> type, Level level) {
      super(type, level);
      this.blocksBuilding = true;
   }

   public HypernovaCoreEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends HypernovaCoreEntity>)ThedullingModEntities.HYPERNOVA_CORE.get(), level);
   }

   public HypernovaCoreEntity(Level level, LivingEntity owner) {
      this((EntityType<? extends HypernovaCoreEntity>)ThedullingModEntities.HYPERNOVA_CORE.get(), level);
      this.setOwner(owner);
   }

   protected void defineSynchedData() {
      this.entityData.define(LAUNCH_DX, 0.0F);
      this.entityData.define(LAUNCH_DY, 0.0F);
      this.entityData.define(LAUNCH_DZ, 0.0F);
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public boolean ignoreExplosion() {
      return true;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public void push(double x, double y, double z) {
   }

   public void push(Entity entity) {
   }

   public void setLaunchVelocity(Vec3 velocity) {
      this.entityData.set(LAUNCH_DX, (float)velocity.x);
      this.entityData.set(LAUNCH_DY, (float)velocity.y);
      this.entityData.set(LAUNCH_DZ, (float)velocity.z);
   }

   public Vec3 getLaunchVelocity() {
      return new Vec3(
         (double)((Float)this.entityData.get(LAUNCH_DX)).floatValue(),
         (double)((Float)this.entityData.get(LAUNCH_DY)).floatValue(),
         (double)((Float)this.entityData.get(LAUNCH_DZ)).floatValue()
      );
   }

   public float getVisualScale(float partialTick) {
      float t = Mth.clamp(((float)this.tickCount + partialTick) / 80.0F, 0.0F, 1.0F);
      float eased = 1.0F - (float)Math.pow((double)(1.0F - t), 3.0);
      return Mth.lerp(eased, 0.01F, 1.0F);
   }

   public void tick() {
      this.baseTick();
      if (!this.level().isClientSide && this.tickCount == 1) {
         this.level()
            .playSound(
               null,
               this.getX(),
               this.getY(),
               this.getZ(),
               (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "energycharge")),
               SoundSource.HOSTILE,
               6.0F,
               0.6F
            );
      }

      if (this.tickCount <= 80) {
         this.setDeltaMovement(Vec3.ZERO);
      } else {
         Vec3 lockedVelocity = this.getLaunchVelocity();
         if (lockedVelocity.lengthSqr() <= 1.0E-7) {
            this.discard();
         } else {
            this.setDeltaMovement(lockedVelocity);
            HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hitResult.getType() != Type.MISS) {
               this.onHit(hitResult);
               if (this.isRemoved()) {
                  return;
               }
            }

            Vec3 motion = this.getDeltaMovement();
            this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
            this.checkInsideBlocks();
            ProjectileUtil.rotateTowardsMovement(this, 1.0F);
            if (this.tickCount > 400) {
               this.discard();
            }
         }
      }
   }

   protected boolean canHitEntity(Entity target) {
      Entity owner = this.getOwner();
      return target == owner && this.tickCount < 20 ? false : super.canHitEntity(target);
   }

   protected void onHit(HitResult result) {
      if (!this.level().isClientSide) {
         HypernovaExplosionEntity explosion = new HypernovaExplosionEntity(
            (EntityType<? extends HypernovaExplosionEntity>)ThedullingModEntities.HYPERNOVA_EXPLOSION.get(), this.level()
         );
         explosion.moveTo(this.getX(), this.getY(), this.getZ(), 0.0F, 0.0F);
         if (this.getOwner() instanceof LivingEntity living) {
            explosion.setExplosionOwner(living);
         }

         this.level().addFreshEntity(explosion);
      }

      this.discard();
   }

   public boolean isNoGravity() {
      return true;
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      Vec3 v = this.getLaunchVelocity();
      tag.putDouble("LaunchDX", v.x);
      tag.putDouble("LaunchDY", v.y);
      tag.putDouble("LaunchDZ", v.z);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      this.setLaunchVelocity(new Vec3(tag.getDouble("LaunchDX"), tag.getDouble("LaunchDY"), tag.getDouble("LaunchDZ")));
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return true;
   }
}
