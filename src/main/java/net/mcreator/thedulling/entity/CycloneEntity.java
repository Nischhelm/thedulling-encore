package net.mcreator.thedulling.entity;

import javax.annotation.Nullable;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class CycloneEntity extends Projectile {
   private static final ResourceKey<DamageType> CYCLONE_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "cyclone_damage")
   );
   private static final double SPEED = 0.75;
   private static final int LIFETIME_TICKS = 40;
   private static final double HIT_RADIUS = 0.75;

   public CycloneEntity(EntityType<? extends CycloneEntity> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
      this.noPhysics = true;
   }

   public CycloneEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends CycloneEntity>)ThedullingModEntities.CYCLONE.get(), level);
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public void shootFlat(Vec3 lookDir, @Nullable Entity owner) {
      this.setOwner(owner);
      Vec3 flat = new Vec3(lookDir.x, 0.0, lookDir.z);
      if (flat.lengthSqr() < 1.0E-6 && owner != null) {
         flat = Vec3.directionFromRotation(0.0F, owner.getYRot());
      }

      flat = flat.normalize().scale(0.75);
      this.setDeltaMovement(flat.x, 0.0, flat.z);
   }

   public float getVisualScale(float partialTicks) {
      float age = (float)this.tickCount + partialTicks;
      float in = Mth.clamp(age / 4.0F, 0.0F, 1.0F);
      float out = Mth.clamp((40.0F - age) / 4.0F, 0.0F, 1.0F);
      return Math.min(in, out);
   }

   public float getMaxHeight() {
      return 2.0F;
   }

   public float getMaxRadius() {
      return 0.65F;
   }

   public void tick() {
      super.tick();
      if (this.tickCount >= 40) {
         this.discard();
      } else {
         Vec3 motion = this.getDeltaMovement();
         motion = new Vec3(motion.x, 0.0, motion.z);
         if (motion.lengthSqr() < 1.0E-6) {
            this.discard();
         } else {
            Vec3 start = this.position();
            Vec3 end = start.add(motion);
            BlockHitResult blockHit = this.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, this));
            if (blockHit.getType() != Type.MISS) {
               this.discard();
            } else {
               this.setPos(end.x, end.y, end.z);
               this.setDeltaMovement(motion);
               if (!this.level().isClientSide() && this.tickCount % 2 == 0) {
                  ServerLevel serverLevel = (ServerLevel)this.level();
                  Entity owner = this.getOwner();
                  AABB hitBox = this.getBoundingBox().inflate(0.75, 0.2, 0.75);

                  for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, hitBox, e -> e.isAlive() && e != owner)) {
                     DamageSource source = new DamageSource(
                        serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(CYCLONE_DAMAGE), this, owner
                     );
                     target.hurt(source, 3.0F);
                     double angle = this.random.nextDouble() * (float) (Math.PI * 2);
                     double horiz = 0.35 + this.random.nextDouble() * 0.18;
                     double yBoost = 0.22 + this.random.nextDouble() * 0.08;
                     target.push(Math.cos(angle) * horiz, yBoost, Math.sin(angle) * horiz);
                     target.hasImpulse = true;
                  }
               }
            }
         }
      }
   }

   protected boolean canHitEntity(Entity entity) {
      return false;
   }

   public boolean isPickable() {
      return false;
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 4096.0;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
