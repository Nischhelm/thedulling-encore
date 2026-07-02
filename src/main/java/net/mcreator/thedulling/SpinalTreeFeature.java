package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class SpinalTreeFeature extends Feature<NoneFeatureConfiguration> {
   public SpinalTreeFeature() {
      super(NoneFeatureConfiguration.CODEC);
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
      LevelAccessor level = ctx.level();
      RandomSource random = ctx.random();
      BlockPos origin = ctx.origin();
      boolean tryHangingFirst = random.nextBoolean();
      return this.tryPlace(level, random, origin, tryHangingFirst) ? true : this.tryPlace(level, random, origin, !tryHangingFirst);
   }

   private boolean tryPlace(LevelAccessor level, RandomSource random, BlockPos origin, boolean hanging) {
      if (hanging) {
         BlockPos ceiling = this.findCeiling(level, origin);
         return ceiling == null ? false : this.placeSpinal(level, random, ceiling, true);
      } else {
         BlockPos floor = this.findFloor(level, origin);
         return floor == null ? false : this.placeSpinal(level, random, floor, false);
      }
   }

   private BlockPos findFloor(LevelAccessor level, BlockPos start) {
      MutableBlockPos pos = new MutableBlockPos(start.getX(), start.getY(), start.getZ());
      int minY = level.getMinBuildHeight() + 1;

      while (pos.getY() > minY) {
         if (!level.isEmptyBlock(pos.below()) && level.isEmptyBlock(pos)) {
            return pos.below();
         }

         pos.move(0, -1, 0);
      }

      return null;
   }

   private BlockPos findCeiling(LevelAccessor level, BlockPos start) {
      MutableBlockPos pos = new MutableBlockPos(start.getX(), start.getY(), start.getZ());
      int maxY = level.getMaxBuildHeight() - 1;

      while (pos.getY() < maxY) {
         if (!level.isEmptyBlock(pos) && level.isEmptyBlock(pos.below())) {
            return pos;
         }

         pos.move(0, 1, 0);
      }

      return null;
   }

   private boolean placeSpinal(LevelAccessor level, RandomSource random, BlockPos anchor, boolean hanging) {
      int minY = level.getMinBuildHeight() + 1;
      int maxY = level.getMaxBuildHeight() - 1;
      int trunkHeight = 14 + random.nextInt(18);
      float roll = random.nextFloat();
      int trunkWidth;
      if (roll < 0.6F) {
         trunkWidth = 1;
      } else if (roll < 0.9F) {
         trunkWidth = 2;
      } else {
         trunkWidth = 4;
      }

      BlockPos startPos;
      if (!hanging) {
         int submerged = Math.max(1, trunkHeight / 5);
         int baseY = anchor.getY() - submerged + 1;
         if (baseY < minY) {
            return false;
         }

         if (baseY + trunkHeight >= maxY) {
            return false;
         }

         startPos = new BlockPos(anchor.getX(), baseY, anchor.getZ());
      } else {
         int topY = anchor.getY();
         int bottomY = topY - (trunkHeight - 1);
         if (bottomY <= minY) {
            return false;
         }

         startPos = anchor;
      }

      if (hanging && !this.hasCeilingSupport(level, startPos, trunkWidth)) {
         return false;
      } else {
         BlockState boneTrunk = (BlockState)Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Y);
         BlockState fleshTrunk = ((Block)ThedullingModBlocks.ANCIENT_FLESH_BLOCK.get()).defaultBlockState();
         int minOffsetX;
         int maxOffsetX;
         int minOffsetZ;
         int maxOffsetZ;
         if (trunkWidth == 1) {
            maxOffsetX = 0;
            minOffsetX = 0;
            maxOffsetZ = 0;
            minOffsetZ = 0;
         } else if (trunkWidth == 2) {
            minOffsetX = 0;
            maxOffsetX = 1;
            minOffsetZ = 0;
            maxOffsetZ = 1;
         } else {
            minOffsetX = -1;
            maxOffsetX = 2;
            minOffsetZ = -1;
            maxOffsetZ = 2;
         }

         int coreX = startPos.getX();
         int coreZ = startPos.getZ();

         for (int i = 0; i < trunkHeight; i++) {
            int y = hanging ? startPos.getY() - i : startPos.getY() + i;
            if (y <= minY || y >= maxY) {
               break;
            }

            for (int dx = minOffsetX; dx <= maxOffsetX; dx++) {
               for (int dz = minOffsetZ; dz <= maxOffsetZ; dz++) {
                  BlockPos p = new BlockPos(coreX + dx, y, coreZ + dz);
                  BlockState state;
                  if (random.nextFloat() < 0.1F) {
                     state = fleshTrunk;
                  } else {
                     state = boneTrunk;
                  }

                  level.setBlock(p, state, 3);
               }
            }

            if (i > 1 && i < trunkHeight - 2 && random.nextFloat() < 0.6F) {
               int branches = 2 + random.nextInt(3);

               for (int b = 0; b < branches; b++) {
                  this.makeBranch(level, random, coreX, y, coreZ, hanging);
               }
            }
         }

         int tipY = hanging ? startPos.getY() - (trunkHeight - 1) : startPos.getY() + (trunkHeight - 1);
         BlockPos tipCenter = new BlockPos(coreX, tipY, coreZ);
         this.addTipShape(level, random, tipCenter, hanging);
         return true;
      }
   }

   private boolean hasCeilingSupport(LevelAccessor level, BlockPos ceiling, int trunkWidth) {
      int minOffsetX;
      int maxOffsetX;
      int minOffsetZ;
      int maxOffsetZ;
      if (trunkWidth == 1) {
         maxOffsetX = 0;
         minOffsetX = 0;
         maxOffsetZ = 0;
         minOffsetZ = 0;
      } else if (trunkWidth == 2) {
         minOffsetX = 0;
         maxOffsetX = 1;
         minOffsetZ = 0;
         maxOffsetZ = 1;
      } else {
         minOffsetX = -1;
         maxOffsetX = 2;
         minOffsetZ = -1;
         maxOffsetZ = 2;
      }

      for (int dx = minOffsetX; dx <= maxOffsetX; dx++) {
         for (int dz = minOffsetZ; dz <= maxOffsetZ; dz++) {
            BlockPos p = ceiling.offset(dx, 0, dz);
            if (level.isEmptyBlock(p)) {
               return false;
            }
         }
      }

      return true;
   }

   private void makeBranch(LevelAccessor level, RandomSource random, int coreX, int y, int coreZ, boolean hanging) {
      BlockState boneSideX = (BlockState)Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.X);
      BlockState boneSideZ = (BlockState)Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Z);
      int dir = random.nextInt(4);
      int len = 2 + random.nextInt(3);
      int stepX = 0;
      int stepZ = 0;
      BlockState sideState;
      switch (dir) {
         case 0:
            stepX = 1;
            sideState = boneSideX;
            break;
         case 1:
            stepX = -1;
            sideState = boneSideX;
            break;
         case 2:
            stepZ = 1;
            sideState = boneSideZ;
            break;
         default:
            stepZ = -1;
            sideState = boneSideZ;
      }

      MutableBlockPos p = new MutableBlockPos(coreX + stepX, y, coreZ + stepZ);

      for (int i = 0; i < len && (level.isEmptyBlock(p) || level.getBlockState(p).canBeReplaced()); i++) {
         level.setBlock(p, sideState, 3);
         int dirY = hanging ? -1 : 1;
         float f = random.nextFloat();
         if (f < 0.3F) {
            p.move(0, dirY, 0);
         } else if (f < 0.5F) {
            p.move(0, -dirY, 0);
         }

         p.move(stepX, 0, stepZ);
      }
   }

   private void addTipShape(LevelAccessor level, RandomSource random, BlockPos tipCenter, boolean hanging) {
      int roll = random.nextInt(4);
      if (roll != 0) {
         if (roll <= 2) {
            this.addPelvisShape(level, random, tipCenter, hanging);
         } else {
            this.addHandShape(level, random, tipCenter, hanging);
         }
      }
   }

   private void addPelvisShape(LevelAccessor level, RandomSource random, BlockPos tipCenter, boolean hanging) {
      BlockState bone = (BlockState)Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Y);
      int dirY = hanging ? -1 : 1;
      int baseY = tipCenter.getY();

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            if (Math.abs(dx) != 0 || Math.abs(dz) != 0) {
               BlockPos p = new BlockPos(tipCenter.getX() + dx, baseY, tipCenter.getZ() + dz);
               if (level.getBlockState(p).canBeReplaced() || level.isEmptyBlock(p)) {
                  level.setBlock(p, bone, 3);
               }
            }
         }
      }

      for (int dx = -1; dx <= 1; dx++) {
         BlockPos p = new BlockPos(tipCenter.getX() + dx, baseY + dirY, tipCenter.getZ());
         if (level.getBlockState(p).canBeReplaced() || level.isEmptyBlock(p)) {
            level.setBlock(p, bone, 3);
         }
      }
   }

   private void addHandShape(LevelAccessor level, RandomSource random, BlockPos tipCenter, boolean hanging) {
      BlockState bone = (BlockState)Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.Y);
      int dirY = hanging ? -1 : 1;
      int fingers = 4 + random.nextInt(2);

      for (int i = 0; i < fingers; i++) {
         Direction horiz = Plane.HORIZONTAL.getRandomDirection(random);
         BlockPos base = tipCenter.relative(horiz);
         int length = 2 + random.nextInt(2);
         MutableBlockPos p = new MutableBlockPos(base.getX(), base.getY(), base.getZ());

         for (int j = 0; j < length; j++) {
            if (level.getBlockState(p).canBeReplaced() || level.isEmptyBlock(p)) {
               level.setBlock(p, bone, 3);
            }

            p.move(0, dirY, 0);
         }
      }
   }
}
