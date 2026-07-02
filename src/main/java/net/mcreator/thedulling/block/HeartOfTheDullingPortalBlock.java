package net.mcreator.thedulling.block;

import java.util.ArrayDeque;
import java.util.Optional;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.world.teleporter.HeartOfTheDullingPortalShape;
import net.mcreator.thedulling.world.teleporter.HeartOfTheDullingTeleporter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class HeartOfTheDullingPortalBlock extends NetherPortalBlock {
   private static final int MIN_OUTER = 4;
   private static final int MAX_OUTER = 16;

   public HeartOfTheDullingPortalBlock() {
      super(
         Properties.of().noCollission().randomTicks().pushReaction(PushReaction.BLOCK).strength(-1.0F).sound(SoundType.GLASS).lightLevel(s -> 1).noLootTable()
      );
   }

   public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
      if (!world.isClientSide) {
         if (state.getBlock() == this) {
            if (random.nextInt(4) == 0) {
               if (isAnchorPortalBlock(world, pos)) {
                  this.validatePortalCubeAndKeepIfValid(world, pos);
               }
            }
         }
      }
   }

   private static boolean isAnchorPortalBlock(ServerLevel level, BlockPos pos) {
      BlockState portal = level.getBlockState(pos);
      return portal.getBlock() != ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get()
         ? false
         : level.getBlockState(pos.west()).getBlock() != ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get()
            && level.getBlockState(pos.below()).getBlock() != ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get()
            && level.getBlockState(pos.north()).getBlock() != ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get();
   }

   public static void portalSpawn(Level world, BlockPos pos) {
      Optional<HeartOfTheDullingPortalShape> optional = HeartOfTheDullingPortalShape.findEmptyPortalShape(world, pos, Axis.X);
      if (optional.isEmpty()) {
         optional = HeartOfTheDullingPortalShape.findEmptyPortalShape(world, pos, Axis.Z);
      }

      if (optional.isPresent()) {
         optional.get().createPortalBlocks();
      }
   }

   public BlockState updateShape(
      BlockState state, Direction dirFromNeighbor, BlockState neighborState, LevelAccessor levelAccessor, BlockPos pos, BlockPos neighborPos
   ) {
      BlockState out = super.updateShape(state, dirFromNeighbor, neighborState, levelAccessor, pos, neighborPos);
      if (levelAccessor instanceof ServerLevel level) {
         if (state.getBlock() != this) {
            return out;
         } else if (level.getBlockState(pos).getBlock() != this) {
            return out;
         } else {
            return !this.validatePortalCubeAndKeepIfValid(level, pos) ? Blocks.AIR.defaultBlockState() : out;
         }
      } else {
         return out;
      }
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return Shapes.block();
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return Shapes.empty();
   }

   private boolean validatePortalCubeAndKeepIfValid(ServerLevel level, BlockPos portalPos) {
      HeartOfTheDullingPortalBlock.Cube found = this.findContainingCube(level, portalPos);
      if (found == null) {
         breakConnectedPortals(level, portalPos, 8192);
         return false;
      } else if (!HeartOfTheDullingPortalShape.isValidLitCube(level, found.min, found.outer)) {
         breakCubePortals(level, found.min, found.outer);
         return false;
      } else {
         return true;
      }
   }

   private HeartOfTheDullingPortalBlock.Cube findContainingCube(ServerLevel level, BlockPos portalPos) {
      for (int dx = -15; dx <= 0; dx++) {
         for (int dy = -15; dy <= 0; dy++) {
            for (int dz = -15; dz <= 0; dz++) {
               BlockPos min = new BlockPos(portalPos.getX() + dx, portalPos.getY() + dy, portalPos.getZ() + dz);
               if (isFrame(level.getBlockState(min))) {
                  for (int outer = 16; outer >= 4; outer--) {
                     BlockPos max = min.offset(outer - 1, outer - 1, outer - 1);
                     if (portalPos.getX() >= min.getX() + 1
                        && portalPos.getX() <= max.getX() - 1
                        && portalPos.getY() >= min.getY() + 1
                        && portalPos.getY() <= max.getY() - 1
                        && portalPos.getZ() >= min.getZ() + 1
                        && portalPos.getZ() <= max.getZ() - 1
                        && isValidCubeAllowAir(level, min, outer)) {
                        return new HeartOfTheDullingPortalBlock.Cube(min, outer);
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   private static boolean isFrame(BlockState s) {
      return s.getBlock() == ThedullingModBlocks.DULLSTONE_BRICKS.get() || s.getBlock() == ThedullingModBlocks.WATCHFUL_DULLSTONE_BRICKS.get();
   }

   private static boolean isValidCubeAllowAir(ServerLevel level, BlockPos min, int outer) {
      BlockPos max = min.offset(outer - 1, outer - 1, outer - 1);

      for (int x = min.getX(); x <= max.getX(); x++) {
         for (int y = min.getY(); y <= max.getY(); y++) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
               int ex = x != min.getX() && x != max.getX() ? 0 : 1;
               int ey = y != min.getY() && y != max.getY() ? 0 : 1;
               int ez = z != min.getZ() && z != max.getZ() ? 0 : 1;
               BlockPos p = new BlockPos(x, y, z);
               BlockState s = level.getBlockState(p);
               if (ex + ey + ez >= 2) {
                  if (!isFrame(s)) {
                     return false;
                  }
               } else if (!s.isAir() && s.getBlock() != ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get()) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static void breakCubePortals(ServerLevel level, BlockPos min, int outer) {
      BlockPos max = min.offset(outer - 1, outer - 1, outer - 1);

      for (int x = min.getX() + 1; x <= max.getX() - 1; x++) {
         for (int y = min.getY() + 1; y <= max.getY() - 1; y++) {
            for (int z = min.getZ() + 1; z <= max.getZ() - 1; z++) {
               BlockPos p = new BlockPos(x, y, z);
               if (level.getBlockState(p).getBlock() == ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get()) {
                  level.removeBlock(p, false);
               }
            }
         }
      }
   }

   private static void breakConnectedPortals(ServerLevel level, BlockPos start, int limit) {
      ArrayDeque<BlockPos> q = new ArrayDeque<>();
      q.add(start);
      int seen = 0;

      while (!q.isEmpty()) {
         BlockPos p = q.poll();
         if (seen++ > limit) {
            break;
         }

         if (level.getBlockState(p).getBlock() == ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get()) {
            level.removeBlock(p, false);

            for (Direction d : Direction.values()) {
               BlockPos n = p.relative(d);
               if (level.getBlockState(n).getBlock() == ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get()) {
                  q.add(n);
               }
            }
         }
      }
   }

   @OnlyIn(Dist.CLIENT)
   public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
      for (int i = 0; i < 4; i++) {
         double px = (double)((float)pos.getX() + random.nextFloat());
         double py = (double)((float)pos.getY() + random.nextFloat());
         double pz = (double)((float)pos.getZ() + random.nextFloat());
         double vx = ((double)random.nextFloat() - 0.5) / 2.0;
         double vy = ((double)random.nextFloat() - 0.5) / 2.0;
         double vz = ((double)random.nextFloat() - 0.5) / 2.0;
         int j = random.nextInt(4) - 1;
         if (world.getBlockState(pos.west()).getBlock() != this && world.getBlockState(pos.east()).getBlock() != this) {
            px = (double)pos.getX() + 0.5 + 0.25 * (double)j;
            vx = (double)(random.nextFloat() * 2.0F * (float)j);
         } else {
            pz = (double)pos.getZ() + 0.5 + 0.25 * (double)j;
            vz = (double)(random.nextFloat() * 2.0F * (float)j);
         }

         world.addParticle(ParticleTypes.MYCELIUM, px, py, pz, vx, vy, vz);
      }
   }

   public void entityInside(BlockState state, Level world, BlockPos pos, Entity entity) {
      if (entity.canChangeDimensions() && !entity.level().isClientSide()) {
         if (entity.isOnPortalCooldown()) {
            entity.setPortalCooldown();
         } else if (entity.level().dimension() != ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("thedulling", "heart_of_the_dulling"))) {
            entity.setPortalCooldown();
            this.teleportToDimension(entity, pos, ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("thedulling", "heart_of_the_dulling")));
         } else {
            entity.setPortalCooldown();
            this.teleportToDimension(entity, pos, Level.OVERWORLD);
         }
      }
   }

   private void teleportToDimension(Entity entity, BlockPos pos, ResourceKey<Level> destinationType) {
      entity.changeDimension(entity.getServer().getLevel(destinationType), new HeartOfTheDullingTeleporter(entity.getServer().getLevel(destinationType), pos));
   }

   private static final class Cube {
      final BlockPos min;
      final int outer;

      Cube(BlockPos min, int outer) {
         this.min = min;
         this.outer = outer;
      }
   }
}
