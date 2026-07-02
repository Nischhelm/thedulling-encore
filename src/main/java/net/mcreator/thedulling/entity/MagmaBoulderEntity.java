package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class MagmaBoulderEntity extends ThrowableProjectile {
   private static final double LAVA_RADIUS = 4.0;

   public MagmaBoulderEntity(EntityType<? extends MagmaBoulderEntity> type, Level level) {
      super(type, level);
   }

   public MagmaBoulderEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends MagmaBoulderEntity>)ThedullingModEntities.MAGMA_BOULDER.get(), level);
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
         this.level().addParticle(ParticleTypes.FLAME, px, py, pz, vx, vy, vz);
      }
   }

   protected void onHit(HitResult result) {
      super.onHit(result);
      if (!this.level().isClientSide) {
         this.explodeAndPlaceLava(result);
         this.discard();
      }
   }

   private void explodeAndPlaceLava(HitResult result) {
      Vec3 hit = result.getLocation();
      Entity source = (Entity)(this.getOwner() != null ? this.getOwner() : this);
      this.level().explode(source, hit.x, hit.y, hit.z, 2.0F, ExplosionInteraction.MOB);
      if (this.level() instanceof ServerLevel serverLevel) {
         BlockPos center = this.findLavaFieldCenter(serverLevel, BlockPos.containing(hit));
         if (center != null) {
            this.placeLavaCluster(serverLevel, center, 4.0);
         }
      }
   }

   private BlockPos findLavaFieldCenter(ServerLevel level, BlockPos start) {
      for (int y = 1; y >= -6; y--) {
         for (int r = 0; r <= 2; r++) {
            for (int x = -r; x <= r; x++) {
               for (int z = -r; z <= r; z++) {
                  BlockPos pos = start.offset(x, y, z);
                  if (level.isInWorldBounds(pos)) {
                     return pos;
                  }
               }
            }
         }
      }

      return level.isInWorldBounds(start) ? start : null;
   }

   private void placeLavaCluster(ServerLevel level, BlockPos center, double radius) {
      List<BlockPos> validPositions = new ArrayList<>();
      int ir = Mth.ceil(radius);
      double radiusSq = radius * radius;

      for (int x = -ir; x <= ir; x++) {
         for (int y = -ir; y <= ir; y++) {
            for (int z = -ir; z <= ir; z++) {
               double distSq = (double)(x * x + y * y + z * z);
               if (!(distSq > radiusSq)) {
                  BlockPos pos = center.offset(x, y, z);
                  if (this.canPlaceLavaAt(level, pos)) {
                     validPositions.add(pos.immutable());
                  }
               }
            }
         }
      }

      if (!validPositions.isEmpty()) {
         Collections.shuffle(validPositions);
         int toPlace = validPositions.size() / 2;

         for (int i = 0; i < toPlace; i++) {
            BlockPos pos = validPositions.get(i);
            level.setBlock(pos, Blocks.LAVA.defaultBlockState(), 3);
         }
      }
   }

   private boolean canPlaceLavaAt(ServerLevel level, BlockPos pos) {
      if (!level.isInWorldBounds(pos)) {
         return false;
      } else {
         BlockState state = level.getBlockState(pos);
         if (!state.isAir() && !state.canBeReplaced()) {
            return false;
         } else if (state.getBlock() instanceof LiquidBlock) {
            return false;
         } else {
            for (Direction dir : Direction.values()) {
               BlockPos neighborPos = pos.relative(dir);
               if (level.isInWorldBounds(neighborPos)) {
                  BlockState neighborState = level.getBlockState(neighborPos);
                  if (neighborState.isFaceSturdy(level, neighborPos, dir.getOpposite())) {
                     return true;
                  }
               }
            }

            return false;
         }
      }
   }
}
