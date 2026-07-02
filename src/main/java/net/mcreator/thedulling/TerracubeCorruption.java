package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class TerracubeCorruption {
   private TerracubeCorruption() {
   }

   public static void convertOnePosition(ServerLevel level, BlockPos pos, boolean isOverworld, RandomSource random) {
      convertOnePosition(level, pos, isOverworld, random, 0);
   }

   private static boolean isExcludedChunkDimension(ServerLevel level) {
      ResourceLocation id = level.dimension().location();
      String p = id.getPath();
      return "lost_interfold".equals(p) || "heart_of_the_dulling".equals(p);
   }

   private static void notifyWorldData(ServerLevel level, BlockPos pos, BlockState oldState, BlockState newState) {
      if (!isExcludedChunkDimension(level)) {
         DullingWorldData.get(level).onBlockChanged(level, pos, oldState, newState);
      }
   }

   public static void convertOnePosition(ServerLevel level, BlockPos pos, boolean isOverworld, RandomSource random, int paletteMode) {
      BlockState state = level.getBlockState(pos);
      if (!state.isAir()) {
         if (!TerracubeUtil.isCorruptionImmune(state)) {
            if (!TerracubeUtil.isThoriumProtected(level, pos)) {
               if (!TerracubeUtil.isProtectedInteractable(level, pos, state)) {
                  if (state.is(BlockTags.LEAVES)) {
                     BlockState newState = Blocks.AIR.defaultBlockState();
                     level.setBlock(pos, newState, 3);
                     notifyWorldData(level, pos, state, newState);
                  } else {
                     Block block = state.getBlock();
                     if (block instanceof BushBlock
                        || block instanceof CropBlock
                        || state.is(BlockTags.CROPS)
                        || state.is(BlockTags.FLOWERS)
                        || state.is(BlockTags.TALL_FLOWERS)) {
                        BlockState newState = Blocks.AIR.defaultBlockState();
                        level.setBlock(pos, newState, 3);
                        notifyWorldData(level, pos, state, newState);
                     } else if (!state.getFluidState().isEmpty()) {
                        if (paletteMode != 3 || !state.getFluidState().is(FluidTags.WATER)) {
                           if (state.getFluidState().isSource()) {
                              Block currentBlock = state.getBlock();
                              Block dullgelBlock = (Block)ThedullingModBlocks.DULLGEL.get();
                              if (currentBlock != dullgelBlock) {
                                 BlockState dullgelState = dullgelBlock.defaultBlockState();
                                 level.setBlock(pos, dullgelState, 3);
                                 notifyWorldData(level, pos, state, dullgelState);
                              }
                           } else {
                              BlockState newState = Blocks.AIR.defaultBlockState();
                              level.setBlock(pos, newState, 3);
                              notifyWorldData(level, pos, state, newState);
                           }
                        }
                     } else if (state.is(Blocks.END_STONE) || state.is(Blocks.END_STONE_BRICKS)) {
                        Block blockToPlace = random.nextFloat() < 0.4F
                           ? (Block)ThedullingModBlocks.ENDULLSTONE_BRICKS.get()
                           : (Block)ThedullingModBlocks.ENDULLSTONE.get();
                        BlockState dullEnd = blockToPlace.defaultBlockState();
                        if (state.hasProperty(BlockStateProperties.WATERLOGGED) && dullEnd.hasProperty(BlockStateProperties.WATERLOGGED)) {
                           dullEnd = (BlockState)dullEnd.setValue(BlockStateProperties.WATERLOGGED, (Boolean)state.getValue(BlockStateProperties.WATERLOGGED));
                        }

                        level.setBlock(pos, dullEnd, 3);
                        notifyWorldData(level, pos, state, dullEnd);
                     } else if (state.is(Blocks.CHORUS_PLANT)) {
                        BlockState newState = ((Block)ThedullingModBlocks.ENDULLURGH.get()).defaultBlockState();
                        if (state.hasProperty(BlockStateProperties.WATERLOGGED) && newState.hasProperty(BlockStateProperties.WATERLOGGED)) {
                           newState = (BlockState)newState.setValue(BlockStateProperties.WATERLOGGED, (Boolean)state.getValue(BlockStateProperties.WATERLOGGED));
                        }

                        level.setBlock(pos, newState, 3);
                        notifyWorldData(level, pos, state, newState);
                     } else if (state.is(Blocks.CHORUS_FLOWER)) {
                        BlockState newState = ((Block)ThedullingModBlocks.ENTROPITE_BLOCK.get()).defaultBlockState();
                        if (state.hasProperty(BlockStateProperties.WATERLOGGED) && newState.hasProperty(BlockStateProperties.WATERLOGGED)) {
                           newState = (BlockState)newState.setValue(BlockStateProperties.WATERLOGGED, (Boolean)state.getValue(BlockStateProperties.WATERLOGGED));
                        }

                        level.setBlock(pos, newState, 3);
                        notifyWorldData(level, pos, state, newState);
                     } else if (!TerracubeUtil.isCorruptionImmune(state)) {
                        if (state.getDestroySpeed(level, pos) != -1.0F) {
                           VoxelShape shape = state.getCollisionShape(level, pos);
                           if (shape.isEmpty()) {
                              BlockState newState = Blocks.AIR.defaultBlockState();
                              level.setBlock(pos, newState, 3);
                              notifyWorldData(level, pos, state, newState);
                           } else {
                              Block blockToPlace;
                              if (paletteMode == 3) {
                                 float r = random.nextFloat();
                                 if (r < 0.6F) {
                                    blockToPlace = (Block)ThedullingModBlocks.MARINESTONE.get();
                                 } else if (r < 0.8F) {
                                    blockToPlace = (Block)ThedullingModBlocks.DARKSLATE.get();
                                 } else {
                                    blockToPlace = (Block)ThedullingModBlocks.DULLSLAG.get();
                                 }
                              } else if (paletteMode == 1) {
                                 float r = random.nextFloat();
                                 if (r < 0.6F) {
                                    blockToPlace = (Block)ThedullingModBlocks.DARKSLATE.get();
                                 } else if (r < 0.8F) {
                                    blockToPlace = (Block)ThedullingModBlocks.POLISHED_DARKSLATE.get();
                                 } else {
                                    blockToPlace = (Block)ThedullingModBlocks.FORAMINITE.get();
                                 }
                              } else if (paletteMode == 2) {
                                 blockToPlace = random.nextFloat() < 0.4F
                                    ? (Block)ThedullingModBlocks.SMOOTH_THEOLITH.get()
                                    : (Block)ThedullingModBlocks.DULLSOIL.get();
                              } else {
                                 blockToPlace = random.nextFloat() < 0.4F
                                    ? (Block)ThedullingModBlocks.DULLSTONE_BRICKS.get()
                                    : (Block)ThedullingModBlocks.DULLSTONE.get();
                              }

                              BlockState dull = blockToPlace.defaultBlockState();
                              if (state.hasProperty(BlockStateProperties.WATERLOGGED) && dull.hasProperty(BlockStateProperties.WATERLOGGED)) {
                                 dull = (BlockState)dull.setValue(BlockStateProperties.WATERLOGGED, (Boolean)state.getValue(BlockStateProperties.WATERLOGGED));
                              }

                              level.setBlock(pos, dull, 3);
                              notifyWorldData(level, pos, state, dull);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static void placeVeinPosition(ServerLevel level, BlockPos pos, boolean isOverworld, RandomSource random, int paletteMode) {
      if (level.isLoaded(pos)) {
         int minY = level.getMinBuildHeight();
         int maxY = level.getMaxBuildHeight();
         if (pos.getY() >= minY && pos.getY() <= maxY) {
            if (!TerracubeUtil.isThoriumProtected(level, pos)) {
               BlockState state = level.getBlockState(pos);
               if (state.isAir() || !TerracubeUtil.isCorruptionImmune(state)) {
                  if (!TerracubeUtil.isProtectedInteractable(level, pos, state)) {
                     if (!state.isAir()) {
                        convertOnePosition(level, pos, isOverworld, random, paletteMode);
                     } else if (hasNeighborSupport(level, pos)) {
                        Block blockToPlace;
                        if (paletteMode == 3) {
                           float r = random.nextFloat();
                           if (r < 0.6F) {
                              blockToPlace = (Block)ThedullingModBlocks.MARINESTONE.get();
                           } else if (r < 0.8F) {
                              blockToPlace = (Block)ThedullingModBlocks.DARKSLATE.get();
                           } else {
                              blockToPlace = (Block)ThedullingModBlocks.OOZING_MARINESTONE.get();
                           }
                        } else if (paletteMode == 1) {
                           float r = random.nextFloat();
                           if (r < 0.6F) {
                              blockToPlace = (Block)ThedullingModBlocks.DARKSLATE.get();
                           } else if (r < 0.8F) {
                              blockToPlace = (Block)ThedullingModBlocks.POLISHED_DARKSLATE.get();
                           } else {
                              blockToPlace = (Block)ThedullingModBlocks.FORAMINITE.get();
                           }
                        } else if (paletteMode == 2) {
                           blockToPlace = random.nextFloat() < 0.4F
                              ? (Block)ThedullingModBlocks.SMOOTH_THEOLITH.get()
                              : (Block)ThedullingModBlocks.DULLSOIL.get();
                        } else {
                           blockToPlace = random.nextFloat() < 0.4F
                              ? (Block)ThedullingModBlocks.DULLSTONE_BRICKS.get()
                              : (Block)ThedullingModBlocks.DULLSTONE.get();
                        }

                        BlockState placed = blockToPlace.defaultBlockState();
                        level.setBlock(pos, placed, 3);
                        notifyWorldData(level, pos, state, placed);
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean hasNeighborSupport(ServerLevel level, BlockPos pos) {
      for (Direction dir : Direction.values()) {
         BlockPos n = pos.relative(dir);
         if (level.isLoaded(n)) {
            BlockState ns = level.getBlockState(n);
            if (!ns.getCollisionShape(level, n).isEmpty()) {
               return true;
            }
         }
      }

      return false;
   }

   public static void placeDullstone(ServerLevel level, BlockPos pos) {
      if (level.isLoaded(pos)) {
         int minY = level.getMinBuildHeight();
         int maxY = level.getMaxBuildHeight();
         if (pos.getY() >= minY && pos.getY() <= maxY) {
            if (!TerracubeUtil.isThoriumProtected(level, pos)) {
               BlockState existing = level.getBlockState(pos);
               if (!TerracubeUtil.isProtectedInteractable(level, pos, existing)) {
                  if (!TerracubeUtil.isCorruptionImmune(existing)) {
                     if (existing.isAir() || existing.getDestroySpeed(level, pos) != -1.0F) {
                        BlockState dull = ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState();
                        if (existing.hasProperty(BlockStateProperties.WATERLOGGED) && dull.hasProperty(BlockStateProperties.WATERLOGGED)) {
                           dull = (BlockState)dull.setValue(BlockStateProperties.WATERLOGGED, (Boolean)existing.getValue(BlockStateProperties.WATERLOGGED));
                        }

                        level.setBlock(pos, dull, 3);
                        notifyWorldData(level, pos, existing, dull);
                     }
                  }
               }
            }
         }
      }
   }
}
