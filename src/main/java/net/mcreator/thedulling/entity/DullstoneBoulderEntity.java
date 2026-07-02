package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class DullstoneBoulderEntity extends ThrowableProjectile {
   public DullstoneBoulderEntity(EntityType<? extends DullstoneBoulderEntity> type, Level level) {
      super(type, level);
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
      BlockState state = ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState();
      Vec3 motion = this.getDeltaMovement();

      for (int i = 0; i < 4; i++) {
         double px = this.getX() + (this.random.nextDouble() - 0.5) * 0.6;
         double py = this.getY() + (this.random.nextDouble() - 0.5) * 0.6;
         double pz = this.getZ() + (this.random.nextDouble() - 0.5) * 0.6;
         double vx = -motion.x * 0.15 + (this.random.nextDouble() - 0.5) * 0.04;
         double vy = -motion.y * 0.15 + (this.random.nextDouble() - 0.5) * 0.04;
         double vz = -motion.z * 0.15 + (this.random.nextDouble() - 0.5) * 0.04;
         this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), px, py, pz, vx, vy, vz);
      }
   }

   protected void onHit(HitResult result) {
      super.onHit(result);
      if (!this.level().isClientSide) {
         this.explodeAndPlace(result);
         this.discard();
      }
   }

   private void explodeAndPlace(HitResult result) {
      Vec3 hit = result.getLocation();
      Entity source = (Entity)(this.getOwner() != null ? this.getOwner() : this);
      this.level().explode(source, hit.x, hit.y, hit.z, 2.0F, ExplosionInteraction.MOB);
      if (this.level() instanceof ServerLevel serverLevel) {
         BlockPos placePos = this.findCraterPlacementPos(serverLevel, BlockPos.containing(hit));
         if (placePos != null) {
            serverLevel.setBlock(placePos, ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState(), 3);
         }
      }
   }

   private BlockPos findCraterPlacementPos(ServerLevel level, BlockPos center) {
      for (int y = 1; y >= -6; y--) {
         for (int r = 0; r <= 2; r++) {
            for (int x = -r; x <= r; x++) {
               for (int z = -r; z <= r; z++) {
                  BlockPos pos = center.offset(x, y, z);
                  if (this.canPlaceCraterBlock(level, pos)) {
                     return pos;
                  }
               }
            }
         }
      }

      return level.getBlockState(center).canBeReplaced() ? center : null;
   }

   private boolean canPlaceCraterBlock(ServerLevel level, BlockPos pos) {
      if (!level.getBlockState(pos).canBeReplaced()) {
         return false;
      } else {
         BlockPos below = pos.below();
         BlockState belowState = level.getBlockState(below);
         if (belowState.isAir()) {
            return false;
         } else {
            return !belowState.isFaceSturdy(level, below, Direction.UP)
               ? false
               : ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState().canSurvive(level, pos);
         }
      }
   }
}
