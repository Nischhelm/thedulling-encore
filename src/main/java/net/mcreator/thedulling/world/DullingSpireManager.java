package net.mcreator.thedulling.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.registries.ForgeRegistries;

public class DullingSpireManager {
   public static int SPIRE_GROWTH_INTERVAL_TICKS = 20;
   public static int SPIRE_EXPANSION_BLOCKS_PER_INTERVAL = 4;
   public static int SPIRE_REPAIR_BLOCKS_PER_INTERVAL = 1;
   private static final int MAX_SPIRE_GROWTH_MULTIPLIER = 64;
   public static int SPIRE_FORCELOAD_CHUNK_RADIUS = 2;
   private static final int SURFACE_MIN_Y = 60;
   private static final int SURFACE_CHECK_INTERVAL_TICKS = 1200;
   private static final int CYLINDER_RADIUS_SEARCH = 22;
   private static final int CYLINDER_DECOR_RADIUS_SEARCH = 36;
   private static final int CROWN_SCAN_BOUND_RADIUS = 58;
   private static final int CROWN_HOLE_COUNT = 48;
   private static final int CROWN_SECONDARY_SPIKE_COUNT = 48;
   private static final int MAX_CROWN_POSITION_TESTS_PER_GROWTH = 9000;
   private static final int CROWN_LAYER_PERMUTE_STEP_BASE = 7919;
   private static final int BRIDGE_BASE_WIDTH = 3;
   private static final Set<String> SPIRE_STRUCTURE_BLOCK_NAMES = new HashSet<>(
      Arrays.asList(
         "spirestone",
         "spirestone_tiles",
         "polished_spirestone",
         "spirestone_bricks",
         "chiseled_spirestone",
         "spire_lantern",
         "ker_metal_ore",
         "cobbled_spirestone_stairs",
         "cobbled_spirestone_slab",
         "cobbled_spirestone_wall",
         "spirestone_brick_stairs",
         "spirestone_brick_slab",
         "spirestone_brick_wall",
         "spirestone_tile_stairs",
         "spirestone_tile_slab",
         "spirestone_tile_wall"
      )
   );

   public static void tick(ServerLevel level) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         DullingWorldData data = DullingWorldData.get(level);
         if (data.isSpireActive()) {
            if (data.isSpireChunkSelected()) {
               if (level.getGameTime() % 200L == 0L) {
                  forceLoadSpireChunks(level, data);
               }

               int growthMultiplier = getSpireGrowthMultiplier(level);
               if (growthMultiplier != 0) {
                  long now = level.getGameTime();
                  long last = data.getSpireLastGrowthGameTime();
                  long interval = getEffectiveSpireGrowthIntervalTicks(growthMultiplier);
                  if (last <= 0L || now - last >= interval) {
                     data.setSpireLastGrowthGameTime(now);
                     int repairBudget = scaleSpireBudget(SPIRE_REPAIR_BLOCKS_PER_INTERVAL, growthMultiplier);
                     int expansionBudget = scaleSpireBudget(SPIRE_EXPANSION_BLOCKS_PER_INTERVAL, growthMultiplier);
                     runSelfRepair(level, data, repairBudget);
                     int stage = data.getSpireStage();
                     if (stage == 1) {
                        runCylinderGrowth(level, data, expansionBudget);
                     } else if (stage == 2) {
                        runCrownGrowth(level, data, expansionBudget);
                     }
                  }
               }
            }
         }
      }
   }

   private static int getSpireGrowthMultiplier(ServerLevel level) {
      int value = level.getGameRules().getInt(ThedullingModGameRules.SPIRE_GROWTH_SPEED);
      if (value > 64) {
         return 64;
      } else {
         return value < -64 ? -64 : value;
      }
   }

   private static long getEffectiveSpireGrowthIntervalTicks(int growthMultiplier) {
      int baseInterval = Math.max(1, SPIRE_GROWTH_INTERVAL_TICKS);
      if (growthMultiplier > 0) {
         return (long)baseInterval;
      } else {
         int divisor = Math.max(1, Math.abs(growthMultiplier));
         return Math.max(1L, (long)baseInterval * (long)divisor);
      }
   }

   private static int scaleSpireBudget(int baseBudget, int growthMultiplier) {
      if (baseBudget <= 0) {
         return 0;
      } else {
         return growthMultiplier > 0 ? Math.max(0, baseBudget * growthMultiplier) : baseBudget;
      }
   }

   public static void forceLoadSpireChunks(ServerLevel level, DullingWorldData data) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         if (data.isSpireChunkSelected()) {
            ChunkPos center = new ChunkPos(data.getSpireChunkKey());
            int r = Math.max(1, SPIRE_FORCELOAD_CHUNK_RADIUS);
            BlockPos ownerPos = getSpireForceLoadOwnerPos(level, data);

            for (int dx = -r; dx <= r; dx++) {
               for (int dz = -r; dz <= r; dz++) {
                  ForgeChunkManager.forceChunk(level, "thedulling", ownerPos, center.x + dx, center.z + dz, true, true);
               }
            }
         }
      }
   }

   public static void releaseSpireChunks(ServerLevel level, DullingWorldData data) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         if (data.isSpireChunkSelected()) {
            ChunkPos center = new ChunkPos(data.getSpireChunkKey());
            int r = Math.max(1, SPIRE_FORCELOAD_CHUNK_RADIUS);
            BlockPos ownerPos = getSpireForceLoadOwnerPos(level, data);

            for (int dx = -r; dx <= r; dx++) {
               for (int dz = -r; dz <= r; dz++) {
                  ForgeChunkManager.forceChunk(level, "thedulling", ownerPos, center.x + dx, center.z + dz, false, true);
               }
            }
         }
      }
   }

   private static BlockPos getSpireForceLoadOwnerPos(ServerLevel level, DullingWorldData data) {
      return new BlockPos(data.getSpireCenterX(), level.getMinBuildHeight(), data.getSpireCenterZ());
   }

   private static void runCylinderGrowth(ServerLevel level, DullingWorldData data, int budget) {
      if (budget > 0) {
         int y = data.getSpireCurrentY();
         int cursor = data.getSpireCylinderCursor();
         int minY = level.getMinBuildHeight();
         int maxY = level.getMaxBuildHeight() - 1;
         if (y < minY) {
            y = minY;
         }

         if (cursor < 0) {
            cursor = 0;
         }

         int placed = 0;

         while (placed < budget && y <= maxY) {
            List<int[]> layer = buildCylinderOffsets(data.getSpireSeed(), y, false);
            if (layer.isEmpty()) {
               cursor = 0;
               y++;
            } else if (cursor >= layer.size()) {
               cursor = 0;
               if (++y > 60) {
                  data.setSpireCylinderProgress(y, cursor);
                  data.enterSpireCrownStage(level, y);
                  return;
               }
            } else {
               int[] off = layer.get(cursor);
               cursor++;
               int x = data.getSpireCenterX() + off[0];
               int z = data.getSpireCenterZ() + off[1];
               DullingSpireManager.SpirePlacementKind kind = getCylinderPlacementKind(data.getSpireSeed(), off[0], y, off[1]);
               if (kind != null) {
                  BlockPos pos = new BlockPos(x, y, z);
                  if (tryPlaceSpireBlock(level, data, pos, kind)) {
                     placed++;
                  }

                  if (cursor >= layer.size()) {
                     cursor = 0;
                     if (++y > 60) {
                        data.setSpireCylinderProgress(y, cursor);
                        data.enterSpireCrownStage(level, y);
                        return;
                     }
                  }
               }
            }
         }

         data.setSpireCylinderProgress(y, cursor);
         if (y > maxY) {
            data.enterSpireCrownStage(level, maxY);
         }
      }
   }

   private static boolean shouldCheckSurface(ServerLevel level, int currentY) {
      return currentY > 60 && level.getGameTime() % 1200L == 0L;
   }

   private static boolean hasBreachedSurface(ServerLevel level, DullingWorldData data) {
      if (data.getSpireCurrentY() <= 60) {
         return false;
      } else {
         List<int[]> ring = buildCylinderOffsets(data.getSpireSeed(), data.getSpireCurrentY(), true);
         if (ring.isEmpty()) {
            return false;
         } else {
            int tested = 0;
            int exposed = 0;

            for (int i = 0; i < ring.size(); i += 2) {
               int[] off = ring.get(i);
               int x = data.getSpireCenterX() + off[0];
               int z = data.getSpireCenterZ() + off[1];
               tested++;
               if (isColumnSpireExposedToSky(level, x, z)) {
                  exposed++;
               }
            }

            return tested > 0 && exposed >= tested / 2;
         }
      }
   }

   private static boolean isColumnSpireExposedToSky(ServerLevel level, int x, int z) {
      MutableBlockPos mp = new MutableBlockPos();
      int minY = level.getMinBuildHeight();
      int maxY = level.getMaxBuildHeight() - 1;

      for (int y = maxY; y >= minY; y--) {
         mp.set(x, y, z);
         BlockState state = level.getBlockState(mp);
         if (!isIgnoredForSkyExposure(state)) {
            return isAnySpireStructureBlock(state);
         }
      }

      return false;
   }

   private static boolean isIgnoredForSkyExposure(BlockState state) {
      if (state.isAir()) {
         return true;
      } else {
         return !state.getFluidState().isEmpty() ? true : state.is((Block)ThedullingModBlocks.DARKNESS.get());
      }
   }

   private static void runSelfRepair(ServerLevel level, DullingWorldData data, int budget) {
      if (budget > 0) {
         if (data.getSpireStage() != 0) {
            int minY = level.getMinBuildHeight();
            int maxReachedY = Math.min(data.getSpireCurrentY(), level.getMaxBuildHeight() - 1);
            if (maxReachedY >= minY) {
               int y = data.getSpireRepairY();
               int cursor = data.getSpireRepairCursor();
               if (y < minY || y > maxReachedY) {
                  y = minY;
               }

               if (cursor < 0) {
                  cursor = 0;
               }

               int placed = 0;
               int totalPositions = Math.max(1, 2025 * Math.max(1, maxReachedY - minY + 1));
               int attempts = 0;
               int maxAttempts = Math.min(totalPositions, 6000);

               while (placed < budget && attempts < maxAttempts) {
                  attempts++;
                  List<int[]> repairRing = buildCylinderOffsets(data.getSpireSeed(), y, true);
                  if (repairRing.isEmpty()) {
                     cursor = 0;
                     if (++y > maxReachedY) {
                        y = minY;
                     }
                  } else if (cursor >= repairRing.size()) {
                     cursor = 0;
                     if (++y > maxReachedY) {
                        y = minY;
                     }
                  } else {
                     int[] off = repairRing.get(cursor);
                     cursor++;
                     BlockPos pos = new BlockPos(data.getSpireCenterX() + off[0], y, data.getSpireCenterZ() + off[1]);
                     BlockState state = level.getBlockState(pos);
                     if (!isAnySpireStructureBlock(state)
                        && canSpireReplace(level, pos, state)
                        && tryPlaceSpireBlock(level, data, pos, DullingSpireManager.SpirePlacementKind.MAIN)) {
                        placed++;
                     }

                     if (cursor >= repairRing.size()) {
                        cursor = 0;
                        if (++y > maxReachedY) {
                           y = minY;
                        }
                     }
                  }
               }

               data.setSpireRepairProgress(y, cursor);
            }
         }
      }
   }

   private static void runCrownGrowth(ServerLevel level, DullingWorldData data, int budget) {
      if (budget > 0) {
         int minY = Math.max(data.getSpireCrownBaseY(), level.getMinBuildHeight());
         int maxY = level.getMaxBuildHeight() - 1;
         int y = data.getSpireCrownY();
         int cursor = data.getSpireCrownCursor();
         if (y < minY) {
            y = minY;
         }

         if (cursor < 0) {
            cursor = 0;
         }

         int span = 117;
         int layerPositions = span * span;
         int placed = 0;
         int tested = 0;

         while (placed < budget && tested < 9000 && y <= maxY) {
            if (cursor >= layerPositions) {
               cursor = 0;
               y++;
            } else {
               int permuted = permutedLayerIndex(data.getSpireSeed(), y, cursor, layerPositions);
               cursor++;
               tested++;
               int localX = permuted % span - 58;
               int localZ = permuted / span - 58;
               int x = data.getSpireCenterX() + localX;
               int z = data.getSpireCenterZ() + localZ;
               DullingSpireManager.SpirePlacementKind kind = getCrownPlacementKind(data, level, x, y, z);
               if (kind != null) {
                  BlockPos pos = new BlockPos(x, y, z);
                  if (tryPlaceSpireBlock(level, data, pos, kind)) {
                     placed++;
                  }
               }
            }
         }

         data.setSpireCrownProgress(y, cursor);
         if (y > maxY) {
            data.completeSpireGrowth(level);
         }
      }
   }

   private static int permutedLayerIndex(long seed, int y, int cursor, int total) {
      int step = 7919 % total;
      if (step <= 0) {
         step = 1;
      }

      while (gcd(step, total) != 1) {
         step++;
      }

      int start = Math.floorMod(mix(seed ^ (long)y * -7046029254386353131L), total);
      return Math.floorMod(start + cursor * step, total);
   }

   private static int gcd(int a, int b) {
      a = Math.abs(a);
      b = Math.abs(b);

      while (b != 0) {
         int t = a % b;
         a = b;
         b = t;
      }

      return a;
   }

   private static boolean tryPlaceSpireBlock(ServerLevel level, DullingWorldData data, BlockPos pos, DullingSpireManager.SpirePlacementKind kind) {
      if (!level.dimension().equals(Level.OVERWORLD)) {
         return false;
      } else if (!level.isLoaded(pos)) {
         return false;
      } else if (level.getBlockEntity(pos) != null) {
         return false;
      } else {
         BlockState oldState = level.getBlockState(pos);
         if (isAnySpireStructureBlock(oldState)) {
            return false;
         } else if (!canSpireReplace(level, pos, oldState)) {
            return false;
         } else {
            Direction facing = horizontalFacingFromCenter(data, pos.getX(), pos.getZ());
            BlockState newState;
            if (kind == DullingSpireManager.SpirePlacementKind.BRIDGE) {
               newState = randomBridgeState(data.getSpireSeed(), pos.getX(), pos.getY(), pos.getZ(), facing);
            } else if (kind == DullingSpireManager.SpirePlacementKind.DECOR) {
               DullingSpireManager.DecorBlock decor = findTemplateDecorBlock(level, data, pos);
               if (decor == null) {
                  return false;
               }

               reinforceDecorationAttachment(level, data, pos, decor);
               String blockName = stairAwareDecorBlockName(decor);
               newState = orientTemplateState(blockState(blockName), decor, data.getSpireSeed(), pos);
            } else {
               newState = randomMainSpireState(data.getSpireSeed(), pos.getX(), pos.getY(), pos.getZ());
            }

            boolean placed = level.setBlock(pos, newState, 2);
            if (placed) {
               data.onBlockChanged(level, pos, oldState, newState);
            }

            return placed;
         }
      }
   }

   private static boolean canSpireReplace(ServerLevel level, BlockPos pos, BlockState state) {
      if (isAnySpireStructureBlock(state)) {
         return false;
      } else if (state.isAir()) {
         return true;
      } else if (!state.getFluidState().isEmpty()) {
         return true;
      } else {
         return state.is(BlockTags.REPLACEABLE) ? true : state.getCollisionShape(level, pos).isEmpty();
      }
   }

   private static BlockState randomMainSpireState(long seed, int x, int y, int z) {
      double r = hash01(seed, x, y + 101, z);
      if (r < 0.3) {
         return blockState("spirestone");
      } else if (r < 0.5) {
         return blockState("spirestone_tiles");
      } else if (r < 0.7) {
         return blockState("polished_spirestone");
      } else {
         return r < 0.9 ? blockState("spirestone_bricks") : blockState("chiseled_spirestone");
      }
   }

   private static BlockState templateDecorState(ServerLevel level, DullingWorldData data, BlockPos pos) {
      DullingSpireManager.DecorBlock decor = findTemplateDecorBlock(level, data, pos);
      if (decor == null) {
         Direction fallback = horizontalFacingFromCenter(data, pos.getX(), pos.getZ());
         return orientDecorState(blockState("polished_spirestone"), fallback, data.getSpireSeed(), pos.getX(), pos.getY(), pos.getZ());
      } else {
         String blockName = stairAwareDecorBlockName(decor);
         return orientTemplateState(blockState(blockName), decor, data.getSpireSeed(), pos);
      }
   }

   private static DullingSpireManager.DecorBlock findTemplateDecorBlock(ServerLevel level, DullingWorldData data, BlockPos pos) {
      DullingSpireManager.DecorBlock decor = null;
      if (data.getSpireStage() == 2 && pos.getY() >= data.getSpireCrownBaseY()) {
         decor = crownTemplateDecorBlock(data, level, pos.getX(), pos.getY(), pos.getZ());
      }

      if (decor == null) {
         int dx = pos.getX() - data.getSpireCenterX();
         int dz = pos.getZ() - data.getSpireCenterZ();
         decor = cylinderTemplateDecorBlock(data.getSpireSeed(), dx, pos.getY(), dz);
      }

      return decor;
   }

   private static void reinforceDecorationAttachment(ServerLevel level, DullingWorldData data, BlockPos pos, DullingSpireManager.DecorBlock decor) {
      if (!isLanternDecorPart(decor.part)) {
         if (shouldFillBackToSpireSurface(decor)) {
            fillBackTowardSpireSurface(level, data, pos, decor);
         }

         if (shouldSupportFromBelow(decor)) {
            BlockPos below = pos.below();
            if (level.isLoaded(below) && !isAnySpireStructureBlock(level.getBlockState(below))) {
               placeSpireSupportBlock(level, data, below);
            }
         }
      }
   }

   private static boolean shouldFillBackToSpireSurface(DullingSpireManager.DecorBlock decor) {
      if (decor.out <= 1) {
         return false;
      } else {
         switch (decor.part) {
            case BALCONY_FLOOR:
            case BALCONY_SUPPORT:
            case DOCK_FLOOR:
            case DOCK_SUPPORT:
            case BUTTRESS_FACE:
            case BUTTRESS_EDGE:
            case BUTTRESS_CAP:
            case ARCH_KEYSTONE:
               return true;
            default:
               return false;
         }
      }
   }

   private static boolean shouldSupportFromBelow(DullingSpireManager.DecorBlock decor) {
      switch (decor.part) {
         case BALCONY_RAIL:
         case BALCONY_POST:
         case DOCK_RAIL:
         case DOCK_POST:
            return true;
         default:
            return false;
      }
   }

   private static String stairAwareDecorBlockName(DullingSpireManager.DecorBlock decor) {
      String name = decor.blockName;
      if (!isStairBlockName(name)) {
         return name;
      } else {
         return !shouldReplaceStairWithSolidBlock(decor) ? name : solidReplacementForStair(name, decor);
      }
   }

   private static boolean isStairBlockName(String name) {
      return name != null && name.endsWith("_stairs");
   }

   private static boolean shouldReplaceStairWithSolidBlock(DullingSpireManager.DecorBlock decor) {
      switch (decor.part) {
         case BUTTRESS_FACE:
            return true;
         case CROWN_BELT:
            return Math.abs(decor.side) >= 2;
         case ARCH_TOP:
            return Math.abs(decor.side) >= 2;
         default:
            return false;
      }
   }

   private static String solidReplacementForStair(String stairName, DullingSpireManager.DecorBlock decor) {
      if (stairName.startsWith("spirestone_tile")) {
         return "spirestone_tiles";
      } else if (stairName.startsWith("spirestone_brick")) {
         return "spirestone_bricks";
      } else {
         return stairName.startsWith("cobbled_spirestone") ? "cobbled_spirestone" : "polished_spirestone";
      }
   }

   private static boolean isLanternDecorPart(DullingSpireManager.DecorPart part) {
      return part == DullingSpireManager.DecorPart.ARCH_LANTERN
         || part == DullingSpireManager.DecorPart.BALCONY_LANTERN
         || part == DullingSpireManager.DecorPart.DOCK_LANTERN
         || part == DullingSpireManager.DecorPart.SHRINE_LANTERN
         || part == DullingSpireManager.DecorPart.CROWN_SHRINE_LANTERN;
   }

   private static void fillBackTowardSpireSurface(ServerLevel level, DullingWorldData data, BlockPos pos, DullingSpireManager.DecorBlock decor) {
      double px = (double)pos.getX() + 0.5;
      double pz = (double)pos.getZ() + 0.5;
      double cx = (double)data.getSpireCenterX() + 0.5;
      double cz = (double)data.getSpireCenterZ() + 0.5;
      double dx = cx - px;
      double dz = cz - pz;
      double len = Math.sqrt(dx * dx + dz * dz);
      if (!(len < 0.001)) {
         dx /= len;
         dz /= len;
         int maxSteps = Math.max(2, decor.out + 4);

         for (int step = 1; step <= maxSteps; step++) {
            int sx = (int)Math.floor(px + dx * (double)step);
            int sz = (int)Math.floor(pz + dz * (double)step);
            BlockPos supportPos = new BlockPos(sx, pos.getY(), sz);
            if (!supportPos.equals(pos) && level.isLoaded(supportPos)) {
               BlockState state = level.getBlockState(supportPos);
               if (isAnySpireStructureBlock(state)) {
                  return;
               }

               placeSpireSupportBlock(level, data, supportPos);
            }
         }
      }
   }

   private static void placeSpireSupportBlock(ServerLevel level, DullingWorldData data, BlockPos pos) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         if (level.isLoaded(pos)) {
            if (level.getBlockEntity(pos) == null) {
               BlockState oldState = level.getBlockState(pos);
               if (!isAnySpireStructureBlock(oldState)) {
                  if (canSpireReplace(level, pos, oldState)) {
                     BlockState newState = randomSolidSupportState(data.getSpireSeed(), pos.getX(), pos.getY(), pos.getZ());
                     boolean placed = level.setBlock(pos, newState, 2);
                     if (placed) {
                        data.onBlockChanged(level, pos, oldState, newState);
                     }
                  }
               }
            }
         }
      }
   }

   private static BlockState randomSolidSupportState(long seed, int x, int y, int z) {
      double r = hash01(seed, x, y + 6161, z);
      if (r < 0.36) {
         return blockState("polished_spirestone");
      } else if (r < 0.68) {
         return blockState("spirestone_bricks");
      } else {
         return r < 0.88 ? blockState("spirestone_tiles") : blockState("spirestone");
      }
   }

   private static BlockState randomBridgeState(long seed, int x, int y, int z, Direction facing) {
      double r = hash01(seed, x, y + 707, z);
      String name;
      if (r < 0.35) {
         name = "spirestone_bricks";
      } else if (r < 0.58) {
         name = "spirestone_tiles";
      } else if (r < 0.72) {
         name = "polished_spirestone";
      } else if (r < 0.84) {
         name = "spirestone_brick_slab";
      } else if (r < 0.94) {
         name = "spirestone_tile_slab";
      } else {
         name = "chiseled_spirestone";
      }

      return orientDecorState(blockState(name), facing, seed, x, y, z);
   }

   private static BlockState orientDecorState(BlockState state, Direction facing, long seed, int x, int y, int z) {
      if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
         state = (BlockState)state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
      }

      if (state.hasProperty(BlockStateProperties.FACING)) {
         state = (BlockState)state.setValue(BlockStateProperties.FACING, facing);
      }

      if (state.hasProperty(BlockStateProperties.STAIRS_SHAPE)) {
         state = (BlockState)state.setValue(BlockStateProperties.STAIRS_SHAPE, StairsShape.STRAIGHT);
      }

      if (state.hasProperty(BlockStateProperties.HALF)) {
         state = (BlockState)state.setValue(BlockStateProperties.HALF, Half.BOTTOM);
      }

      if (state.hasProperty(BlockStateProperties.SLAB_TYPE)) {
         state = (BlockState)state.setValue(BlockStateProperties.SLAB_TYPE, SlabType.BOTTOM);
      }

      if (state.hasProperty(BlockStateProperties.HANGING)) {
         state = (BlockState)state.setValue(BlockStateProperties.HANGING, false);
      }

      if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
         state = (BlockState)state.setValue(BlockStateProperties.WATERLOGGED, false);
      }

      return state;
   }

   private static BlockState orientTemplateState(BlockState state, DullingSpireManager.DecorBlock decor, long seed, BlockPos pos) {
      Direction facing = decor.outward;
      if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
         if (decor.part != DullingSpireManager.DecorPart.ARCH_SHOULDER
            && decor.part != DullingSpireManager.DecorPart.ARCH_TOP
            && decor.part != DullingSpireManager.DecorPart.CROWN_BELT
            && decor.part != DullingSpireManager.DecorPart.BUTTRESS_FACE) {
            state = (BlockState)state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
         } else {
            state = (BlockState)state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing.getOpposite());
         }
      }

      if (state.hasProperty(BlockStateProperties.FACING)) {
         if (decor.part == DullingSpireManager.DecorPart.ARCH_LANTERN
            || decor.part == DullingSpireManager.DecorPart.SHRINE_LANTERN
            || decor.part == DullingSpireManager.DecorPart.CROWN_SHRINE_LANTERN) {
            state = (BlockState)state.setValue(BlockStateProperties.FACING, facing);
         } else if (decor.part != DullingSpireManager.DecorPart.BALCONY_LANTERN && decor.part != DullingSpireManager.DecorPart.DOCK_LANTERN) {
            state = (BlockState)state.setValue(BlockStateProperties.FACING, facing);
         } else {
            state = (BlockState)state.setValue(BlockStateProperties.FACING, facing);
         }
      }

      if (state.hasProperty(BlockStateProperties.STAIRS_SHAPE)) {
         state = (BlockState)state.setValue(BlockStateProperties.STAIRS_SHAPE, StairsShape.STRAIGHT);
      }

      if (state.hasProperty(BlockStateProperties.HALF)) {
         Half half = Half.BOTTOM;
         if (decor.part == DullingSpireManager.DecorPart.ARCH_SHOULDER
            || decor.part == DullingSpireManager.DecorPart.ARCH_TOP
            || decor.part == DullingSpireManager.DecorPart.CROWN_BELT
            || decor.part == DullingSpireManager.DecorPart.BUTTRESS_FACE) {
            half = Half.TOP;
         }

         state = (BlockState)state.setValue(BlockStateProperties.HALF, half);
      }

      if (state.hasProperty(BlockStateProperties.SLAB_TYPE)) {
         SlabType type = SlabType.BOTTOM;
         if (decor.part == DullingSpireManager.DecorPart.BALCONY_FLOOR
            || decor.part == DullingSpireManager.DecorPart.DOCK_FLOOR
            || decor.part == DullingSpireManager.DecorPart.ARCH_CAP
            || decor.part == DullingSpireManager.DecorPart.SHRINE_CAP
            || decor.part == DullingSpireManager.DecorPart.CROWN_SHRINE_CAP) {
            type = SlabType.TOP;
         }

         if (decor.part == DullingSpireManager.DecorPart.PANEL_BELT_TRIM && decor.up >= 22) {
            type = SlabType.TOP;
         }

         state = (BlockState)state.setValue(BlockStateProperties.SLAB_TYPE, type);
      }

      if (state.hasProperty(BlockStateProperties.HANGING)) {
         boolean hanging = decor.part == DullingSpireManager.DecorPart.ARCH_LANTERN
            || decor.part == DullingSpireManager.DecorPart.BALCONY_LANTERN
            || decor.part == DullingSpireManager.DecorPart.DOCK_LANTERN
            || decor.part == DullingSpireManager.DecorPart.SHRINE_LANTERN
            || decor.part == DullingSpireManager.DecorPart.CROWN_SHRINE_LANTERN;
         state = (BlockState)state.setValue(BlockStateProperties.HANGING, hanging);
      }

      if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
         state = (BlockState)state.setValue(BlockStateProperties.WATERLOGGED, false);
      }

      return state;
   }

   private static BlockState blockState(String path) {
      return blockByName(path).defaultBlockState();
   }

   private static Block blockByName(String path) {
      Block block = (Block)ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", path));
      return block != null && block != Blocks.AIR ? block : (Block)ThedullingModBlocks.SPIRESTONE.get();
   }

   private static boolean isAnySpireStructureBlock(BlockState state) {
      ResourceLocation key = ForgeRegistries.BLOCKS.getKey(state.getBlock());
      return key != null && "thedulling".equals(key.getNamespace()) && SPIRE_STRUCTURE_BLOCK_NAMES.contains(key.getPath());
   }

   private static Direction horizontalFacingFromCenter(DullingWorldData data, int x, int z) {
      double dx = (double)x + 0.5 - (double)data.getSpireCenterX();
      double dz = (double)z + 0.5 - (double)data.getSpireCenterZ();
      if (Math.abs(dx) >= Math.abs(dz)) {
         return dx >= 0.0 ? Direction.EAST : Direction.WEST;
      } else {
         return dz >= 0.0 ? Direction.SOUTH : Direction.NORTH;
      }
   }

   private static Direction directionFromAngle(double angle) {
      double x = Math.cos(angle);
      double z = Math.sin(angle);
      if (Math.abs(x) >= Math.abs(z)) {
         return x >= 0.0 ? Direction.EAST : Direction.WEST;
      } else {
         return z >= 0.0 ? Direction.SOUTH : Direction.NORTH;
      }
   }

   private static List<int[]> buildCylinderOffsets(long seed, int y, boolean repairOnly) {
      ArrayList<int[]> list = new ArrayList<>();
      int search = repairOnly ? 22 : 36;

      for (int dx = -search; dx <= search; dx++) {
         for (int dz = -search; dz <= search; dz++) {
            if (repairOnly) {
               if (isCylinderRepairBand(seed, dx, dz)) {
                  list.add(new int[]{dx, dz});
               }
            } else if (getCylinderPlacementKind(seed, dx, y, dz) != null) {
               list.add(new int[]{dx, dz});
            }
         }
      }

      list.sort(Comparator.comparingDouble(a -> hash01(seed, a[0], y + (repairOnly ? 44 : 144), a[1])));
      return list;
   }

   private static DullingSpireManager.SpirePlacementKind getCylinderPlacementKind(long seed, int dx, int y, int dz) {
      if (isCylinderRing(seed, dx, dz)) {
         return DullingSpireManager.SpirePlacementKind.MAIN;
      } else {
         return cylinderTemplateDecorBlock(seed, dx, y, dz) != null ? DullingSpireManager.SpirePlacementKind.DECOR : null;
      }
   }

   private static boolean isCylinderRing(long seed, int dx, int dz) {
      double dist = Math.sqrt((double)(dx * dx + dz * dz));
      double rough = roughness(seed, dx, dz);
      double inner = 13.0 + rough;
      double outer = inner + 3.75 + 0.75 * hash01(seed, dx, 9, dz);
      return dist >= inner && dist <= outer;
   }

   private static boolean isCylinderRepairBand(long seed, int dx, int dz) {
      double dist = Math.sqrt((double)(dx * dx + dz * dz));
      double rough = roughness(seed, dx, dz);
      double inner = 13.0 + rough;
      return dist >= inner && dist <= inner + 2.0;
   }

   private static double cylinderOuterRadiusAtAngle(long seed, double angle) {
      int sx = (int)Math.round(Math.cos(angle) * 16.0);
      int sz = (int)Math.round(Math.sin(angle) * 16.0);
      double rough = roughness(seed, sx, sz);
      double inner = 13.0 + rough;
      return inner + 3.75 + 0.75 * hash01(seed, sx, 9, sz);
   }

   private static DullingSpireManager.DecorBlock cylinderTemplateDecorBlock(long seed, int dx, int y, int dz) {
      double localX = (double)dx;
      double localZ = (double)dz;
      double dist = Math.sqrt(localX * localX + localZ * localZ);
      if (dist < 0.001) {
         return null;
      } else {
         double angle = Math.atan2(localZ, localX);
         double normalized = angle / (Math.PI * 2);
         if (normalized < 0.0) {
            normalized++;
         }

         int sectorCount = 12;
         int sector = (int)Math.floor(normalized * 12.0);
         if (sector >= 12) {
            sector = 11;
         }

         double sectorAngle = ((double)sector + 0.5) / 12.0 * Math.PI * 2.0;
         double radialX = Math.cos(sectorAngle);
         double radialZ = Math.sin(sectorAngle);
         double tangentX = -radialZ;
         double outer = cylinderOuterRadiusAtAngle(seed, sectorAngle);
         double shellX = radialX * outer;
         double shellZ = radialZ * outer;
         double relX = localX - shellX;
         double relZ = localZ - shellZ;
         double outD = relX * radialX + relZ * radialZ;
         double sideD = relX * tangentX + relZ * radialX;
         int out = roundedTemplateCoord(outD);
         int side = roundedTemplateCoord(sideD);
         if (out == Integer.MIN_VALUE || side == Integer.MIN_VALUE) {
            return null;
         } else if (out >= 1 && out <= 9) {
            if (Math.abs(side) > 5) {
               return null;
            } else {
               Direction outward = directionFromAngle(sectorAngle);
               int bandHeight = 24;
               int band = Math.floorDiv(y, 24);
               int up = Math.floorMod(y, 24);
               DullingSpireManager.DecorBlock panel = cylinderPanelTemplate(seed, sector, band, side, up, out, outward);
               if (panel != null) {
                  return panel;
               } else {
                  int featureType = cylinderFeatureType(seed, sector, band);
                  if (featureType == 5) {
                     return colosseumArchTemplate(side, up, out, outward);
                  } else if (featureType == 0) {
                     return archwayTemplate(side, up, out, outward);
                  } else if (featureType == 1) {
                     return balconyTemplate(side, up, out, outward);
                  } else if (featureType == 2) {
                     return dockTemplate(side, up, out, outward);
                  } else {
                     return featureType == 3 ? shrineTemplate(side, up, out, outward) : buttressTemplate(side, up, out, outward);
                  }
               }
            }
         } else {
            return null;
         }
      }
   }

   private static DullingSpireManager.DecorBlock cylinderPanelTemplate(long seed, int sector, int band, int side, int up, int out, Direction outward) {
      if (out != 1) {
         return null;
      } else if (Math.abs(side) == 5 && up >= 0 && up <= 23) {
         return up != 0 && up != 11 && up != 23
            ? decor("spirestone_brick_wall", DullingSpireManager.DecorPart.PANEL_RIB, outward, side, up, out)
            : decor("chiseled_spirestone", DullingSpireManager.DecorPart.PANEL_RIB_CAP, outward, side, up, out);
      } else if ((up == 0 || up == 23) && Math.abs(side) <= 4) {
         return decor("spirestone_tiles", DullingSpireManager.DecorPart.PANEL_BELT, outward, side, up, out);
      } else {
         return (up == 1 || up == 22) && Math.abs(side) <= 4
            ? decor("spirestone_tile_slab", DullingSpireManager.DecorPart.PANEL_BELT_TRIM, outward, side, up, out)
            : null;
      }
   }

   private static int cylinderFeatureType(long seed, int sector, int band) {
      int pair = sector % 6;
      double r = hash01(seed, pair, 7000 + band, 19);
      if (r < 0.22) {
         return 5;
      } else if (r < 0.43) {
         return 0;
      } else if (r < 0.61) {
         return 1;
      } else if (r < 0.74) {
         return 2;
      } else {
         return r < 0.88 ? 3 : 4;
      }
   }

   private static DullingSpireManager.DecorBlock colosseumArchTemplate(int side, int up, int out, Direction outward) {
      if (out >= 1 && out <= 2) {
         DullingSpireManager.DecorBlock lower = colosseumArchRowTemplate(side, up, out, outward, 3, true);
         return lower != null ? lower : colosseumArchRowTemplate(side, up, out, outward, 13, false);
      } else {
         return null;
      }
   }

   private static DullingSpireManager.DecorBlock colosseumArchRowTemplate(int side, int up, int out, Direction outward, int baseY, boolean lowerRow) {
      int localY = up - baseY;
      if (localY >= 0 && localY <= 8) {
         int[] centers = new int[]{-3, 0, 3};

         for (int center : centers) {
            int rel = side - center;
            int absRel = Math.abs(rel);
            if (out == 1) {
               if (localY == 0 && absRel <= 1) {
                  return decor("polished_spirestone", DullingSpireManager.DecorPart.ARCH_BASE, outward, side, up, out);
               }

               if (localY >= 1 && localY <= 5 && absRel == 1) {
                  if (localY != 1 && localY != 5) {
                     return decor("spirestone_brick_wall", DullingSpireManager.DecorPart.ARCH_PILLAR, outward, side, up, out);
                  }

                  return decor("chiseled_spirestone", DullingSpireManager.DecorPart.ARCH_PILLAR, outward, side, up, out);
               }

               if (localY == 6 && absRel == 1) {
                  return decor("spirestone_brick_stairs", DullingSpireManager.DecorPart.ARCH_SHOULDER, outward, side, up, out);
               }

               if (localY == 7 && absRel <= 1) {
                  if (rel == 0) {
                     return decor("chiseled_spirestone", DullingSpireManager.DecorPart.ARCH_KEYSTONE, outward, side, up, out);
                  }

                  return decor("spirestone_brick_stairs", DullingSpireManager.DecorPart.ARCH_TOP, outward, side, up, out);
               }

               if (localY == 8 && absRel <= 1) {
                  return decor("spirestone_brick_slab", DullingSpireManager.DecorPart.ARCH_CAP, outward, side, up, out);
               }
            }

            if (out == 2) {
               if (localY == 7 && rel == 0) {
                  return decor("chiseled_spirestone", DullingSpireManager.DecorPart.ARCH_KEYSTONE, outward, side, up, out);
               }

               boolean lightBay = lowerRow ? center == 0 : center != 0;
               if (lightBay && localY == 4 && rel == 0) {
                  return decor("spire_lantern", DullingSpireManager.DecorPart.ARCH_LANTERN, outward, side, up, out);
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static DullingSpireManager.DecorBlock archwayTemplate(int side, int up, int out, Direction outward) {
      if (out == 1) {
         if (up == 4 && Math.abs(side) <= 3 && (Math.abs(side) == 3 || side == 0)) {
            return decor("polished_spirestone", DullingSpireManager.DecorPart.ARCH_BASE, outward, side, up, out);
         }

         if (up >= 5 && up <= 10 && Math.abs(side) == 3) {
            if (up != 7 && up != 10) {
               return decor("spirestone_brick_wall", DullingSpireManager.DecorPart.ARCH_PILLAR, outward, side, up, out);
            }

            return decor("chiseled_spirestone", DullingSpireManager.DecorPart.ARCH_PILLAR, outward, side, up, out);
         }

         if (up == 11 && Math.abs(side) == 2) {
            return decor("spirestone_brick_stairs", DullingSpireManager.DecorPart.ARCH_SHOULDER, outward, side, up, out);
         }

         if (up == 12 && Math.abs(side) <= 2) {
            if (side == 0) {
               return decor("chiseled_spirestone", DullingSpireManager.DecorPart.ARCH_KEYSTONE, outward, side, up, out);
            }

            return decor("spirestone_brick_stairs", DullingSpireManager.DecorPart.ARCH_TOP, outward, side, up, out);
         }

         if (up == 13 && Math.abs(side) <= 3) {
            return decor("spirestone_brick_slab", DullingSpireManager.DecorPart.ARCH_CAP, outward, side, up, out);
         }
      }

      if (out == 2) {
         if (side == 0 && up == 12) {
            return decor("chiseled_spirestone", DullingSpireManager.DecorPart.ARCH_KEYSTONE, outward, side, up, out);
         }

         if (side == 0 && up == 9) {
            return decor("spire_lantern", DullingSpireManager.DecorPart.ARCH_LANTERN, outward, side, up, out);
         }
      }

      return null;
   }

   private static DullingSpireManager.DecorBlock balconyTemplate(int side, int up, int out, Direction outward) {
      if (out != 1 || up < 9 || up > 13 || Math.abs(side) > 2 || up != 9 && up != 13 && Math.abs(side) != 2) {
         if (up == 10 && out >= 1 && out <= 5 && Math.abs(side) <= 2) {
            return decor("spirestone_brick_slab", DullingSpireManager.DecorPart.BALCONY_FLOOR, outward, side, up, out);
         } else if (up == 11 && out >= 2 && out <= 5 && Math.abs(side) == 2) {
            return decor("spirestone_brick_wall", DullingSpireManager.DecorPart.BALCONY_RAIL, outward, side, up, out);
         } else if (up == 11 && out == 5 && Math.abs(side) <= 2) {
            return decor("spirestone_brick_wall", DullingSpireManager.DecorPart.BALCONY_RAIL, outward, side, up, out);
         } else if (up >= 11 && up <= 13 && out == 5 && Math.abs(side) == 2) {
            return decor("chiseled_spirestone", DullingSpireManager.DecorPart.BALCONY_POST, outward, side, up, out);
         } else if (up == 9 && out == 2 && Math.abs(side) == 2) {
            return decor("cobbled_spirestone_wall", DullingSpireManager.DecorPart.BALCONY_SUPPORT, outward, side, up, out);
         } else if (up == 8 && out == 3 && Math.abs(side) == 1) {
            return decor("cobbled_spirestone_wall", DullingSpireManager.DecorPart.BALCONY_SUPPORT, outward, side, up, out);
         } else if (up == 7 && out == 4 && side == 0) {
            return decor("cobbled_spirestone_wall", DullingSpireManager.DecorPart.BALCONY_SUPPORT, outward, side, up, out);
         } else if (up == 12 && out == 2 && Math.abs(side) == 1) {
            return decor("spire_lantern", DullingSpireManager.DecorPart.BALCONY_LANTERN, outward, side, up, out);
         } else {
            return up == 9 && out == 5 && side == 0 ? decor("spire_lantern", DullingSpireManager.DecorPart.BALCONY_LANTERN, outward, side, up, out) : null;
         }
      } else {
         return decor("polished_spirestone", DullingSpireManager.DecorPart.BALCONY_BACKING, outward, side, up, out);
      }
   }

   private static DullingSpireManager.DecorBlock dockTemplate(int side, int up, int out, Direction outward) {
      if (up == 8 && out >= 1 && out <= 8 && Math.abs(side) <= 1) {
         return decor("spirestone_tile_slab", DullingSpireManager.DecorPart.DOCK_FLOOR, outward, side, up, out);
      } else if (up == 9 && out >= 1 && out <= 8 && Math.abs(side) == 2) {
         return decor("spirestone_tile_wall", DullingSpireManager.DecorPart.DOCK_RAIL, outward, side, up, out);
      } else if (up == 9 && out == 8 && Math.abs(side) <= 2) {
         return decor("spirestone_tile_wall", DullingSpireManager.DecorPart.DOCK_RAIL, outward, side, up, out);
      } else if (up >= 5 && up <= 9 && out == 8 && Math.abs(side) == 2) {
         return decor("cobbled_spirestone_wall", DullingSpireManager.DecorPart.DOCK_POST, outward, side, up, out);
      } else if (up == 7 && (out == 3 || out == 5) && side == 0) {
         return decor("cobbled_spirestone_wall", DullingSpireManager.DecorPart.DOCK_SUPPORT, outward, side, up, out);
      } else {
         return up == 10 && out == 8 && side == 0 ? decor("spire_lantern", DullingSpireManager.DecorPart.DOCK_LANTERN, outward, side, up, out) : null;
      }
   }

   private static DullingSpireManager.DecorBlock shrineTemplate(int side, int up, int out, Direction outward) {
      if (out == 1) {
         if (up >= 6 && up <= 10 && Math.abs(side) == 2) {
            return decor("spirestone_tile_wall", DullingSpireManager.DecorPart.SHRINE_FRAME, outward, side, up, out);
         }

         if ((up == 5 || up == 11) && Math.abs(side) <= 2) {
            return decor("spirestone_tile_slab", DullingSpireManager.DecorPart.SHRINE_CAP, outward, side, up, out);
         }

         if (up == 10 && side == 0) {
            return decor("chiseled_spirestone", DullingSpireManager.DecorPart.SHRINE_KEYSTONE, outward, side, up, out);
         }
      }

      return out == 2 && up == 8 && side == 0 ? decor("spire_lantern", DullingSpireManager.DecorPart.SHRINE_LANTERN, outward, side, up, out) : null;
   }

   private static DullingSpireManager.DecorBlock buttressTemplate(int side, int up, int out, Direction outward) {
      int local = up - 3;
      if (local >= 0 && local <= 13) {
         int maxOut = 6 - local / 3;
         int maxSide = 3 - local / 5;
         if (maxOut < 2) {
            maxOut = 2;
         }

         if (maxSide < 1) {
            maxSide = 1;
         }

         if (out >= 1 && out <= maxOut && Math.abs(side) <= maxSide) {
            boolean edge = out == maxOut || Math.abs(side) == maxSide || local == 13;
            if (!edge) {
               return (local + out + Math.abs(side)) % 3 == 0
                  ? decor("spirestone_tile_stairs", DullingSpireManager.DecorPart.BUTTRESS_FACE, outward, side, up, out)
                  : decor("polished_spirestone", DullingSpireManager.DecorPart.BUTTRESS_FACE, outward, side, up, out);
            } else {
               return local != 13 && (out != maxOut || Math.abs(side) != 0)
                  ? decor("spirestone_bricks", DullingSpireManager.DecorPart.BUTTRESS_EDGE, outward, side, up, out)
                  : decor("chiseled_spirestone", DullingSpireManager.DecorPart.BUTTRESS_CAP, outward, side, up, out);
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static DullingSpireManager.DecorBlock crownTemplateDecorBlock(DullingWorldData data, ServerLevel level, int x, int y, int z) {
      int baseY = data.getSpireCrownBaseY();
      int maxY = level.getMaxBuildHeight() - 1;
      if (y >= baseY && y <= maxY) {
         double height = Math.max(1.0, (double)(maxY - baseY));
         double t = clamp01((double)(y - baseY) / height);
         Vec3 center = mainConeCenter(data, t);
         double localX = (double)x + 0.5 - center.x;
         double localZ = (double)z + 0.5 - center.z;
         double dist = Math.sqrt(localX * localX + localZ * localZ);
         if (dist < 0.001) {
            return null;
         } else {
            double radius = mainConeRadiusAt(t);
            if (dist <= radius - 0.25) {
               return null;
            } else if (dist > radius + 5.5) {
               return null;
            } else if (t < 0.58 && isInsideAnyHoleSphere(data, level, (double)x + 0.5, (double)y + 0.5, (double)z + 0.5)) {
               return null;
            } else {
               double angle = Math.atan2(localZ, localX);
               double normalized = angle / (Math.PI * 2);
               if (normalized < 0.0) {
                  normalized++;
               }

               int sectorCount = 12;
               int sector = (int)Math.floor(normalized * 12.0);
               if (sector >= 12) {
                  sector = 11;
               }

               double sectorAngle = ((double)sector + 0.5) / 12.0 * Math.PI * 2.0;
               double radialX = Math.cos(sectorAngle);
               double radialZ = Math.sin(sectorAngle);
               double tangentX = -radialZ;
               double shellX = radialX * radius;
               double shellZ = radialZ * radius;
               double relX = localX - shellX;
               double relZ = localZ - shellZ;
               double outD = relX * radialX + relZ * radialZ;
               double sideD = relX * tangentX + relZ * radialX;
               int out = roundedTemplateCoord(outD);
               int side = roundedTemplateCoord(sideD);
               if (out == Integer.MIN_VALUE || side == Integer.MIN_VALUE) {
                  return null;
               } else if (out >= 1 && out <= 4) {
                  if (Math.abs(side) > 3) {
                     return null;
                  } else {
                     Direction outward = directionFromAngle(sectorAngle);
                     int yFromBase = y - baseY;
                     int band = Math.floorDiv(yFromBase, 16);
                     int up = Math.floorMod(yFromBase, 16);
                     if (out == 1 && Math.abs(side) == 3 && up >= 0 && up <= 15) {
                        return up != 0 && up != 8 && up != 15
                           ? decor("spirestone_tile_wall", DullingSpireManager.DecorPart.CROWN_RIB, outward, side, up, out)
                           : decor("chiseled_spirestone", DullingSpireManager.DecorPart.CROWN_RIB_CAP, outward, side, up, out);
                     } else if ((up == 0 || up == 15) && out == 1 && Math.abs(side) <= 2) {
                        return decor("spirestone_tile_stairs", DullingSpireManager.DecorPart.CROWN_BELT, outward, side, up, out);
                     } else {
                        boolean shrineBand = hash01(data.getSpireSeed(), sector % 6, 9000 + band, 44) < 0.42;
                        if (shrineBand) {
                           if (out == 1 && up >= 5 && up <= 9 && Math.abs(side) == 1) {
                              return decor("spirestone_tile_wall", DullingSpireManager.DecorPart.CROWN_SHRINE_FRAME, outward, side, up, out);
                           }

                           if (out == 1 && (up == 4 || up == 10) && Math.abs(side) <= 1) {
                              return decor("spirestone_tile_slab", DullingSpireManager.DecorPart.CROWN_SHRINE_CAP, outward, side, up, out);
                           }

                           if (out == 2 && up == 7 && side == 0) {
                              return decor("spire_lantern", DullingSpireManager.DecorPart.CROWN_SHRINE_LANTERN, outward, side, up, out);
                           }
                        }

                        return null;
                     }
                  }
               } else {
                  return null;
               }
            }
         }
      } else {
         return null;
      }
   }

   private static DullingSpireManager.DecorBlock decor(String blockName, DullingSpireManager.DecorPart part, Direction outward, int side, int up, int out) {
      return new DullingSpireManager.DecorBlock(blockName, part, outward, side, up, out);
   }

   private static int roundedTemplateCoord(double value) {
      int rounded = (int)Math.round(value);
      return Math.abs(value - (double)rounded) > 0.52 ? Integer.MIN_VALUE : rounded;
   }

   private static DullingSpireManager.SpirePlacementKind getCrownPlacementKind(DullingWorldData data, ServerLevel level, int x, int y, int z) {
      int baseY = data.getSpireCrownBaseY();
      int maxY = level.getMaxBuildHeight() - 1;
      if (y < baseY || y > maxY) {
         return null;
      } else if (isMainConeShellBlock(data, level, x, y, z)) {
         return DullingSpireManager.SpirePlacementKind.MAIN;
      } else if (isSecondarySpikeShellBlock(data, level, x, y, z)) {
         return DullingSpireManager.SpirePlacementKind.MAIN;
      } else if (isCrownBridgeBlock(data, level, x, y, z)) {
         return DullingSpireManager.SpirePlacementKind.BRIDGE;
      } else {
         return crownTemplateDecorBlock(data, level, x, y, z) != null ? DullingSpireManager.SpirePlacementKind.DECOR : null;
      }
   }

   private static boolean isMainConeShellBlock(DullingWorldData data, ServerLevel level, int x, int y, int z) {
      int baseY = data.getSpireCrownBaseY();
      int maxY = level.getMaxBuildHeight() - 1;
      double height = Math.max(1.0, (double)(maxY - baseY));
      double t = clamp01((double)(y - baseY) / height);
      Vec3 center = mainConeCenter(data, t);
      double px = (double)x + 0.5;
      double py = (double)y + 0.5;
      double pz = (double)z + 0.5;
      double dx = px - center.x;
      double dz = pz - center.z;
      double dist = Math.sqrt(dx * dx + dz * dz);
      double radius = mainConeRadiusAt(t);
      double shell = mainConeShellAt(t);
      boolean inShell = dist <= radius && dist >= Math.max(0.0, radius - shell);
      return !inShell ? false : !(t < 0.58) || !isInsideAnyHoleSphere(data, level, px, py, pz);
   }

   private static boolean isInsideAnyHoleSphere(DullingWorldData data, ServerLevel level, double px, double py, double pz) {
      for (int i = 0; i < 48; i++) {
         DullingSpireManager.Hole h = hole(data, level, i);
         double dx = px - h.x;
         double dy = py - h.y;
         double dz = pz - h.z;
         if (dx * dx + dy * dy + dz * dz <= h.radius * h.radius) {
            return true;
         }
      }

      return false;
   }

   private static boolean isSecondarySpikeShellBlock(DullingWorldData data, ServerLevel level, int x, int y, int z) {
      double px = (double)x + 0.5;
      double py = (double)y + 0.5;
      double pz = (double)z + 0.5;

      for (int i = 0; i < 48; i++) {
         DullingSpireManager.Hole h = hole(data, level, i);
         long seed = data.getSpireSeed();
         double angle = h.angle + lerp(-0.65, 0.65, hash01(seed, i, 91, 0));
         double up = lerp(0.18, 0.68, hash01(seed, i, 92, 0));
         double horizontal = Math.sqrt(Math.max(0.01, 1.0 - up * up));
         double dirX = Math.cos(angle) * horizontal;
         double dirZ = Math.sin(angle) * horizontal;
         double length = lerp(18.0, 52.0, hash01(seed, i, 93, 0));
         double baseRadius = lerp(3.0, 7.5, hash01(seed, i, 94, 0));
         double vx = px - h.x;
         double vy = py - h.y;
         double vz = pz - h.z;
         double s = vx * dirX + vy * up + vz * dirZ;
         if (!(s < 0.0) && !(s > length)) {
            double t = s / length;
            double perpX = -dirZ;
            double perpLen = Math.sqrt(perpX * perpX + dirX * dirX);
            double perpZ;
            if (perpLen < 0.001) {
               perpX = 1.0;
               perpZ = 0.0;
            } else {
               perpX /= perpLen;
               perpZ = dirX / perpLen;
            }

            double phase = hash01(seed, i, 95, 0) * Math.PI * 2.0;
            double warp = Math.sin(t * Math.PI * 4.0 + phase) * lerp(0.0, 5.0, t) * lerp(0.6, 1.2, hash01(seed, i, 96, 0));
            double cx = h.x + dirX * s + perpX * warp;
            double cy = h.y + up * s + Math.sin(t * Math.PI * 3.0 + phase) * 1.25;
            double cz = h.z + dirZ * s + perpZ * warp;
            double dx = px - cx;
            double dy = py - cy;
            double dz = pz - cz;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double radius = lerp(baseRadius, 0.75, t);
            double shell = Math.min(1.75, radius);
            if (dist <= radius && dist >= Math.max(0.0, radius - shell)) {
               return true;
            }
         }
      }

      return false;
   }

   private static boolean isCrownBridgeBlock(DullingWorldData data, ServerLevel level, int x, int y, int z) {
      int baseY = data.getSpireCrownBaseY();
      int maxY = level.getMaxBuildHeight() - 1;
      double crownHeight = Math.max(1.0, (double)(maxY - baseY));
      double px = (double)x + 0.5;
      double pz = (double)z + 0.5;

      for (int i = 0; i < 48; i++) {
         DullingSpireManager.Hole h = hole(data, level, i);
         int bridgeY = (int)Math.floor(h.y - Math.max(1.0, h.radius * 0.35));
         if (y == bridgeY) {
            double t = clamp01((double)(bridgeY - baseY) / crownHeight);
            Vec3 center = mainConeCenter(data, t);
            double dirX = h.x - center.x;
            double dirZ = h.z - center.z;
            double dirLen = Math.sqrt(dirX * dirX + dirZ * dirZ);
            if (!(dirLen < 0.001)) {
               dirX /= dirLen;
               dirZ /= dirLen;
               double perpX = -dirZ;
               double coneRadius = mainConeRadiusAt(t);
               double shell = mainConeShellAt(t);
               double innerRadius = Math.max(3.0, coneRadius - shell - 1.0);
               double relX = px - center.x;
               double relZ = pz - center.z;
               double along = relX * dirX + relZ * dirZ;
               double side = relX * perpX + relZ * dirX;
               int width = 3;
               if (hash01(data.getSpireSeed(), i, 601, 0) < 0.35) {
                  width = 5;
               }

               double halfWidth = (double)width * 0.5;
               return along >= -innerRadius && along <= innerRadius && Math.abs(side) <= halfWidth;
            }
         }
      }

      return false;
   }

   private static DullingSpireManager.Hole hole(DullingWorldData data, ServerLevel level, int i) {
      long seed = data.getSpireSeed();
      int baseY = data.getSpireCrownBaseY();
      int maxY = level.getMaxBuildHeight() - 1;
      double height = Math.max(1.0, (double)(maxY - baseY));
      double t = lerp(0.1, 0.56, hash01(seed, i, 10, 0));
      Vec3 coneCenter = mainConeCenter(data, t);
      double coneRadius = mainConeRadiusAt(t);
      double angle = hash01(seed, i, 11, 0) * Math.PI * 2.0;
      double y = (double)baseY + t * height;
      double radial = coneRadius * lerp(0.76, 1.03, hash01(seed, i, 12, 0));
      double x = coneCenter.x + Math.cos(angle) * radial;
      double z = coneCenter.z + Math.sin(angle) * radial;
      double radius = lerp(3.0, 7.0, hash01(seed, i, 13, 0));
      return new DullingSpireManager.Hole(x, y, z, radius, angle);
   }

   private static Vec3 mainConeCenter(DullingWorldData data, double t) {
      long seed = data.getSpireSeed();
      double phaseA = hash01(seed, 1, 2, 3) * Math.PI * 2.0;
      double phaseB = hash01(seed, 4, 5, 6) * Math.PI * 2.0;
      double falloff = 1.0 - t;
      double offX = Math.sin(t * Math.PI * 5.0 + phaseA) * 3.25 * falloff + Math.sin(t * Math.PI * 11.0 + phaseB) * 1.1 * falloff;
      double offZ = Math.cos(t * Math.PI * 4.5 + phaseB) * 3.25 * falloff + Math.cos(t * Math.PI * 10.0 + phaseA) * 1.1 * falloff;
      return new Vec3((double)data.getSpireCenterX() + offX, 0.0, (double)data.getSpireCenterZ() + offZ);
   }

   private static double mainConeRadiusAt(double t) {
      return lerp(18.0, 1.25, t);
   }

   private static double mainConeShellAt(double t) {
      return lerp(2.75, 1.25, t);
   }

   private static double roughness(long seed, int dx, int dz) {
      double n1 = hash01(seed, dx, 0, dz) - 0.5;
      double n2 = hash01(seed, dx / 2, 1, dz / 2) - 0.5;
      return n1 * 1.15 + n2 * 0.85;
   }

   private static double hash01(long seed, int a, int b, int c) {
      long h = seed ^ (long)a * -7046029254386353131L;
      h ^= (long)b * -4658895280553007687L;
      h ^= (long)c * -7723592293110705685L;
      h = mix(h);
      return (double)(h >>> 11) * 1.110223E-16F;
   }

   private static long mix(long z) {
      z = (z ^ z >>> 30) * -4658895280553007687L;
      z = (z ^ z >>> 27) * -7723592293110705685L;
      return z ^ z >>> 31;
   }

   private static double lerp(double a, double b, double t) {
      return a + (b - a) * t;
   }

   private static double clamp01(double v) {
      if (v < 0.0) {
         return 0.0;
      } else {
         return v > 1.0 ? 1.0 : v;
      }
   }

   private static class DecorBlock {
      final String blockName;
      final DullingSpireManager.DecorPart part;
      final Direction outward;
      final int side;
      final int up;
      final int out;

      DecorBlock(String blockName, DullingSpireManager.DecorPart part, Direction outward, int side, int up, int out) {
         this.blockName = blockName;
         this.part = part;
         this.outward = outward;
         this.side = side;
         this.up = up;
         this.out = out;
      }
   }

   private static enum DecorPart {
      ARCH_BASE,
      ARCH_PILLAR,
      ARCH_SHOULDER,
      ARCH_TOP,
      ARCH_CAP,
      ARCH_KEYSTONE,
      ARCH_LANTERN,
      BALCONY_BACKING,
      BALCONY_FLOOR,
      BALCONY_RAIL,
      BALCONY_POST,
      BALCONY_SUPPORT,
      BALCONY_LANTERN,
      DOCK_FLOOR,
      DOCK_RAIL,
      DOCK_POST,
      DOCK_SUPPORT,
      DOCK_LANTERN,
      SHRINE_FRAME,
      SHRINE_CAP,
      SHRINE_KEYSTONE,
      SHRINE_LANTERN,
      BUTTRESS_FACE,
      BUTTRESS_EDGE,
      BUTTRESS_CAP,
      PANEL_RIB,
      PANEL_RIB_CAP,
      PANEL_BELT,
      PANEL_BELT_TRIM,
      CROWN_RIB,
      CROWN_RIB_CAP,
      CROWN_BELT,
      CROWN_SHRINE_FRAME,
      CROWN_SHRINE_CAP,
      CROWN_SHRINE_LANTERN;
   }

   private static class Hole {
      final double x;
      final double y;
      final double z;
      final double radius;
      final double angle;

      Hole(double x, double y, double z, double radius, double angle) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.radius = radius;
         this.angle = angle;
      }
   }

   private static enum SpirePlacementKind {
      MAIN,
      DECOR,
      BRIDGE;
   }
}
