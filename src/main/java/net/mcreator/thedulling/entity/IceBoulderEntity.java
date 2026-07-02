package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class IceBoulderEntity extends ThrowableProjectile {
   private static final double SNOW_SPHERE_RADIUS = 2.5;

   public IceBoulderEntity(EntityType<? extends IceBoulderEntity> type, Level level) {
      super(type, level);
   }

   public IceBoulderEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends IceBoulderEntity>)ThedullingModEntities.ICE_BOULDER.get(), level);
   }

   protected void defineSynchedData() {
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected float getGravity() {
      return 0.09F;
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         this.spawnTrailParticles();
      }
   }

   private void spawnTrailParticles() {
      Vec3 motion = this.getDeltaMovement();

      for (int i = 0; i < 4; i++) {
         double px = this.getX() + (this.random.nextDouble() - 0.5) * 0.6;
         double py = this.getY() + (this.random.nextDouble() - 0.5) * 0.6;
         double pz = this.getZ() + (this.random.nextDouble() - 0.5) * 0.6;
         double vx = -motion.x * 0.15 + (this.random.nextDouble() - 0.5) * 0.04;
         double vy = -motion.y * 0.15 + (this.random.nextDouble() - 0.5) * 0.04;
         double vz = -motion.z * 0.15 + (this.random.nextDouble() - 0.5) * 0.04;
         this.level().addParticle(ParticleTypes.SNOWFLAKE, px, py, pz, vx, vy, vz);
      }
   }

   protected void onHit(HitResult result) {
      super.onHit(result);
      if (!this.level().isClientSide) {
         this.explodeAndPlaceSnow(result);
         this.discard();
      }
   }

   private void explodeAndPlaceSnow(HitResult result) {
      Vec3 hit = result.getLocation();
      Entity source = (Entity)(this.getOwner() != null ? this.getOwner() : this);
      this.level().explode(source, hit.x, hit.y, hit.z, 2.0F, ExplosionInteraction.MOB);
      if (this.level() instanceof ServerLevel serverLevel) {
         BlockPos center = this.findSnowSphereCenter(serverLevel, BlockPos.containing(hit));
         if (center != null) {
            this.placeRoughPowderSnowSphere(serverLevel, center, 2.5);
         }
      }
   }

   private BlockPos findSnowSphereCenter(ServerLevel level, BlockPos start) {
      for (int y = 1; y >= -6; y--) {
         for (int r = 0; r <= 2; r++) {
            for (int x = -r; x <= r; x++) {
               for (int z = -r; z <= r; z++) {
                  BlockPos pos = start.offset(x, y, z);
                  if (this.canUseAsSphereCenter(level, pos)) {
                     return pos;
                  }
               }
            }
         }
      }

      return level.isInWorldBounds(start) ? start : null;
   }

   private boolean canUseAsSphereCenter(ServerLevel level, BlockPos pos) {
      if (!level.isInWorldBounds(pos)) {
         return false;
      } else if (!level.getBlockState(pos).canBeReplaced()) {
         return false;
      } else {
         BlockPos below = pos.below();
         BlockState belowState = level.getBlockState(below);
         return belowState.isAir() ? false : belowState.isFaceSturdy(level, below, Direction.UP);
      }
   }

   private void placeRoughPowderSnowSphere(ServerLevel level, BlockPos center, double radius) {
      int ir = Mth.ceil(radius);

      for (int x = -ir; x <= ir; x++) {
         for (int y = -ir; y <= ir; y++) {
            for (int z = -ir; z <= ir; z++) {
               double dist = Math.sqrt((double)(x * x + y * y + z * z));
               if (!(dist > radius + 0.35) && (!(dist > radius - 0.45) || !(level.random.nextFloat() < 0.35F))) {
                  BlockPos pos = center.offset(x, y, z);
                  if (this.canPlacePowderSnow(level, pos)) {
                     level.setBlock(pos, Blocks.POWDER_SNOW.defaultBlockState(), 3);
                  }
               }
            }
         }
      }
   }

   private boolean canPlacePowderSnow(ServerLevel level, BlockPos pos) {
      return !level.isInWorldBounds(pos) ? false : level.getBlockState(pos).canBeReplaced();
   }
}
