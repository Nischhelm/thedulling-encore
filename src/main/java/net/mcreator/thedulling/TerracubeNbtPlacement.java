package net.mcreator.thedulling;

import java.util.Optional;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class TerracubeNbtPlacement {
   private static final boolean TEST_FORCE_ALWAYS_TRY = false;
   private static final boolean TEST_LENIENT_SPACE = true;
   private static final int CHANCE_DENOM = 8;
   private static final int MAX_ATTEMPTS = 64;
   private static final ResourceLocation[] STRUCTURES = new ResourceLocation[]{
      ResourceLocation.fromNamespaceAndPath("thedulling", "bishop_sanctuary"),
      ResourceLocation.fromNamespaceAndPath("thedulling", "apostle_spawner"),
      ResourceLocation.fromNamespaceAndPath("thedulling", "dullingshrine"),
      ResourceLocation.fromNamespaceAndPath("thedulling", "dulling_portal"),
      ResourceLocation.fromNamespaceAndPath("thedulling", "dullnode_platform"),
      ResourceLocation.fromNamespaceAndPath("thedulling", "diamond_pyramid"),
      ResourceLocation.fromNamespaceAndPath("thedulling", "darkslate_vault"),
      ResourceLocation.fromNamespaceAndPath("thedulling", "darkslate_pillar"),
      ResourceLocation.fromNamespaceAndPath("thedulling", "reverend_spawner"),
      ResourceLocation.fromNamespaceAndPath("thedulling", "prosecutor_temple")
   };

   private TerracubeNbtPlacement() {
   }

   public static void tryPlacePostSpreadStructure(ServerLevel level, BlockPos origin, int radius) {
      tryPlacePostSpreadStructure(level, origin, radius, 0);
   }

   public static void tryPlacePostSpreadStructure(ServerLevel level, BlockPos origin, int radius, int paletteMode) {
      if (paletteMode != 3) {
         DullingWorldData data = DullingWorldData.get(level);
         if (data.getInfectionTier(level) >= 2) {
            RandomSource random = level.getRandom();
            if (random.nextInt(8) == 0) {
               ResourceLocation chosen = STRUCTURES[random.nextInt(STRUCTURES.length)];
               tryPlaceStructure(level, origin, radius, chosen, random);
            }
         }
      }
   }

   private static boolean tryPlaceStructure(ServerLevel level, BlockPos origin, int radius, ResourceLocation id, RandomSource random) {
      StructureTemplateManager mgr = level.getStructureManager();
      Optional<StructureTemplate> opt = mgr.get(id);
      if (opt.isEmpty()) {
         return false;
      } else if (TerracubeUtil.hasThoriumCoreInRadius(level, origin, radius)) {
         return false;
      } else {
         StructureTemplate template = opt.get();
         StructurePlaceSettings settings = new StructurePlaceSettings().setIgnoreEntities(true).setMirror(Mirror.NONE).setRotation(Rotation.NONE);
         Vec3i size = template.getSize();
         if (size.getX() > 0 && size.getY() > 0 && size.getZ() > 0) {
            for (int attempt = 0; attempt < 64; attempt++) {
               int dx = random.nextInt(radius * 2 + 1) - radius;
               int dz = random.nextInt(radius * 2 + 1) - radius;
               if (dx * dx + dz * dz <= radius * radius) {
                  BlockPos start = origin.offset(dx, 12, dz);
                  BlockPos anchor = TerracubeStructures.findAnchorAboveSolid(level, start, 48);
                  if (anchor != null) {
                     BlockPos below = anchor.below();
                     if (level.isLoaded(below)) {
                        BlockState belowState = level.getBlockState(below);
                        VoxelShape belowShape = belowState.getCollisionShape(level, below);
                        if (!belowShape.isEmpty()) {
                           BlockPos max = anchor.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1);
                           if (level.isLoaded(anchor) && level.isLoaded(max)) {
                              int minY = level.getMinBuildHeight();
                              int maxY = level.getMaxBuildHeight() - 1;
                              if (anchor.getY() >= minY && max.getY() <= maxY && isAreaSafeOnly(level, anchor, max, random)) {
                                 template.placeInWorld(level, anchor, anchor, settings, random, 2);
                                 return true;
                              }
                           }
                        }
                     }
                  }
               }
            }

            return false;
         } else {
            return false;
         }
      }
   }

   private static boolean isAreaSafeOnly(ServerLevel level, BlockPos min, BlockPos max, RandomSource random) {
      int sx = max.getX() - min.getX() + 1;
      int sy = max.getY() - min.getY() + 1;
      int sz = max.getZ() - min.getZ() + 1;
      long volume = (long)sx * (long)sy * (long)sz;
      if (volume <= 0L) {
         return false;
      } else {
         int samples = (int)Math.min(8000L, Math.max(1200L, volume / 20L));

         for (int i = 0; i < samples; i++) {
            int x = min.getX() + random.nextInt(sx);
            int y = min.getY() + random.nextInt(sy);
            int z = min.getZ() + random.nextInt(sz);
            BlockPos pos = new BlockPos(x, y, z);
            BlockState st = level.getBlockState(pos);
            if (TerracubeUtil.hasInventory(level, pos, st)) {
               return false;
            }

            if (!st.isAir() && st.getDestroySpeed(level, pos) == -1.0F) {
               return false;
            }
         }

         return true;
      }
   }
}
