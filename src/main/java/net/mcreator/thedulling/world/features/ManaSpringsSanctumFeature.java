package net.mcreator.thedulling.world.features;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.block.SecurityBlockBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.registries.ForgeRegistries;

public class ManaSpringsSanctumFeature extends Feature<NoneFeatureConfiguration> {
   private static final int BASE_SIZE = 27;
   private static final int BASE_HALF = 13;
   private static final int WORK_SIZE = 43;
   private static final int WORK_HALF = 21;
   private static final int BASE_MIN = 8;
   private static final int BASE_MAX = 34;
   private static final int MIN_SECURITY_DIST_SQ = 49;
   private static final String ID_TRAVERTINE = "thedulling:travertine";
   private static final String ID_ARCANE_TRAVERTINE = "thedulling:arcane_travertine";
   private static final String ID_POLISHED_TRAVERTINE = "thedulling:polished_travertine";
   private static final String ID_TRAVERTINE_BRICKS = "thedulling:travertine_bricks";
   private static final String ID_SYMBOLIC_TRAVERTINE = "thedulling:symbolic_travertine";
   private static final String ID_THULITE_CLUSTER = "thedulling:thulite_cluster";
   private static final String ID_TRAVERTINE_BRICK_STAIRS = "thedulling:travertine_brick_stairs";
   private static final String ID_TRAVERTINE_BRICK_WALL = "thedulling:travertine_brick_wall";
   private static final String ID_TRAVERTINE_BRICK_SLAB = "thedulling:travertine_brick_slab";
   private static final String ID_SECURITY_BLOCK = "thedulling:security_block";
   private static final String ID_ELDRITCH_NYLIUM = "thedulling:eldritch_nylium";
   private static final String ID_ELDRITCH_VINES = "thedulling:eldritch_vines";
   private static final String ID_ELDRITCH_FUNGUS = "thedulling:eldritch_fungus";

   public ManaSpringsSanctumFeature(Codec<NoneFeatureConfiguration> codec) {
      super(codec);
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
      WorldGenLevel level = context.level();
      RandomSource random = context.random();
      BlockPos anchor = this.findAnchor(level, context.origin());
      if (anchor == null) {
         return false;
      } else {
         BlockState[][][] blocks = new BlockState[43][43][43];
         boolean[][][] reserved = new boolean[43][43][43];
         boolean[][][] touched = new boolean[43][43][43];

         for (int x = 0; x < 43; x++) {
            for (int y = 0; y < 43; y++) {
               for (int z = 0; z < 43; z++) {
                  blocks[x][y][z] = Blocks.AIR.defaultBlockState();
               }
            }
         }

         for (int x = 8; x <= 34; x++) {
            for (int y = 8; y <= 34; y++) {
               for (int z = 8; z <= 34; z++) {
                  blocks[x][y][z] = this.pickBaseBlock(random);
                  touched[x][y][z] = true;
               }
            }
         }

         List<ManaSpringsSanctumFeature.Room> rooms = new ArrayList<>();
         List<int[]> securityPositions = new ArrayList<>();
         List<int[]> securityBlockPositions = new ArrayList<>();
         List<int[]> libraryChestPositions = new ArrayList<>();
         List<int[]> waterPositions = new ArrayList<>();
         ManaSpringsSanctumFeature.Room hub = this.carveHub(blocks, touched, random);
         rooms.add(hub);

         for (Direction dir : this.getStartDirections(random)) {
            this.carveBranch(blocks, touched, reserved, rooms, hub, dir, random);
         }

         for (ManaSpringsSanctumFeature.Room room : rooms) {
            if (room.extendsOutsideBaseCube()) {
               this.addExteriorMassAroundRoom(blocks, touched, room, random);
            }
         }

         this.decorateRooms(blocks, reserved, rooms, securityPositions, securityBlockPositions, libraryChestPositions, waterPositions, random);
         BlockPos min = anchor.offset(-21, 0, -21);
         MutableBlockPos placePos = new MutableBlockPos();

         for (int x = 0; x < 43; x++) {
            for (int y = 0; y < 43; y++) {
               for (int z = 0; z < 43; z++) {
                  if (touched[x][y][z]) {
                     placePos.set(min.getX() + x, min.getY() + y, min.getZ() + z);
                     if (!level.getBlockState(placePos).is(Blocks.BEDROCK)) {
                        level.setBlock(placePos, blocks[x][y][z], 3);
                     }
                  }
               }
            }
         }

         this.applyPostPlacementData(level, min, libraryChestPositions, waterPositions, securityBlockPositions, random);
         return true;
      }
   }

   private BlockPos findAnchor(WorldGenLevel level, BlockPos origin) {
      int maxY = Math.min(level.getMaxBuildHeight() - 43 - 2, origin.getY() + 20);
      int minY = level.getMinBuildHeight() + 8;
      MutableBlockPos pos = new MutableBlockPos(origin.getX(), maxY, origin.getZ());

      for (int y = maxY; y >= minY; y--) {
         pos.setY(y);
         BlockPos below = pos.below();
         BlockState belowState = level.getBlockState(below);
         if (!belowState.isAir() && belowState.getFluidState().isEmpty() && belowState.isSolidRender(level, below)) {
            return pos.immutable();
         }
      }

      return null;
   }

   private BlockState pickBaseBlock(RandomSource random) {
      int roll = random.nextInt(100);
      if (roll < 25) {
         return this.state("thedulling:travertine", Blocks.CALCITE);
      } else if (roll < 38) {
         return this.state("thedulling:arcane_travertine", Blocks.QUARTZ_BLOCK);
      } else if (roll < 50) {
         return this.state("thedulling:polished_travertine", Blocks.SMOOTH_QUARTZ);
      } else if (roll < 58) {
         return Blocks.AIR.defaultBlockState();
      } else if (roll < 60) {
         return Blocks.GLOWSTONE.defaultBlockState();
      } else if (roll < 80) {
         return this.state("thedulling:travertine_bricks", Blocks.STONE_BRICKS);
      } else {
         return roll < 82
            ? this.state("thedulling:thulite_cluster", Blocks.AMETHYST_CLUSTER)
            : this.state("thedulling:symbolic_travertine", Blocks.CHISELED_QUARTZ_BLOCK);
      }
   }

   private ManaSpringsSanctumFeature.Room carveHub(BlockState[][][] blocks, boolean[][][] touched, RandomSource random) {
      int w = 7 + random.nextInt(4);
      int d = 7 + random.nextInt(4);
      int h = 5 + random.nextInt(3);
      int minX = 21 - w / 2;
      int maxX = minX + w - 1;
      int minZ = 21 - d / 2;
      int maxZ = minZ + d - 1;
      int minY = 19 + random.nextInt(3);
      int maxY = minY + h - 1;
      this.carveBox(blocks, touched, minX, minY, minZ, maxX, maxY, maxZ);
      return new ManaSpringsSanctumFeature.Room(minX, minY, minZ, maxX, maxY, maxZ);
   }

   private List<Direction> getStartDirections(RandomSource random) {
      List<Direction> dirs = new ArrayList<>();
      dirs.add(Direction.NORTH);
      dirs.add(Direction.SOUTH);
      dirs.add(Direction.EAST);
      dirs.add(Direction.WEST);
      if (random.nextFloat() < 0.65F) {
         dirs.add(random.nextBoolean() ? Direction.UP : Direction.DOWN);
      }

      for (int i = dirs.size() - 1; i > 0; i--) {
         int j = random.nextInt(i + 1);
         Direction tmp = dirs.get(i);
         dirs.set(i, dirs.get(j));
         dirs.set(j, tmp);
      }

      return dirs;
   }

   private void carveBranch(
      BlockState[][][] blocks,
      boolean[][][] touched,
      boolean[][][] reserved,
      List<ManaSpringsSanctumFeature.Room> rooms,
      ManaSpringsSanctumFeature.Room from,
      Direction dir,
      RandomSource random
   ) {
      int x = from.centerX();
      int y = from.centerY();
      int z = from.centerZ();
      switch (dir) {
         case EAST:
            x = from.maxX + 1;
            break;
         case WEST:
            x = from.minX - 1;
            break;
         case SOUTH:
            z = from.maxZ + 1;
            break;
         case NORTH:
            z = from.minZ - 1;
            break;
         case UP:
            y = from.maxY + 1;
            break;
         case DOWN:
            y = from.minY - 1;
      }

      Direction current = dir;
      int segments = 3 + random.nextInt(3);

      for (int s = 0; s < segments; s++) {
         int width = 1 + random.nextInt(3);
         int height = 2 + random.nextInt(3);
         int length = 5 + random.nextInt(7);
         if (s == segments - 1 && random.nextFloat() < 0.35F) {
            length = Math.max(length, this.distanceToBoundary(x, y, z, current));
         }

         ManaSpringsSanctumFeature.CorridorEnd end = this.carveCorridor(blocks, touched, reserved, x, y, z, current, width, height, length);
         x = end.x;
         y = end.y;
         z = end.z;
         ManaSpringsSanctumFeature.Room room = this.carveAttachedRoom(blocks, touched, reserved, x, y, z, current, width, height, random);
         if (room != null) {
            rooms.add(room);
         }

         if (random.nextFloat() < 0.45F) {
            Direction side = this.pickPerpendicular(current, random);
            ManaSpringsSanctumFeature.Room sideRoom = this.carveAttachedRoom(blocks, touched, reserved, x, y, z, side, Math.max(1, width - 1), height, random);
            if (sideRoom != null) {
               rooms.add(sideRoom);
            }
         }

         if (s < segments - 1) {
            current = this.nextDirection(current, random);
         }
      }
   }

   private ManaSpringsSanctumFeature.CorridorEnd carveCorridor(
      BlockState[][][] blocks, boolean[][][] touched, boolean[][][] reserved, int x, int y, int z, Direction dir, int width, int height, int length
   ) {
      int halfW0 = (width - 1) / 2;
      int halfW1 = width / 2;
      int cx = x;
      int cy = y;
      int cz = z;

      for (int i = 0; i < length; i++) {
         int bx = x + dir.getStepX() * i;
         int by = y + dir.getStepY() * i;
         int bz = z + dir.getStepZ() * i;
         cx = bx;
         cy = by;
         cz = bz;
         if (dir.getAxis() == Axis.X) {
            for (int yy = by; yy < by + height; yy++) {
               for (int zz = bz - halfW0; zz <= bz + halfW1; zz++) {
                  this.setAir(blocks, touched, bx, yy, zz);
                  this.setReserved(reserved, bx, yy, zz);
               }
            }
         } else if (dir.getAxis() == Axis.Z) {
            for (int yy = by; yy < by + height; yy++) {
               for (int xx = bx - halfW0; xx <= bx + halfW1; xx++) {
                  this.setAir(blocks, touched, xx, yy, bz);
                  this.setReserved(reserved, xx, yy, bz);
               }
            }
         } else {
            for (int yy = by; yy < by + Math.max(2, height); yy++) {
               for (int xx = bx - halfW0; xx <= bx + halfW1; xx++) {
                  for (int zz = bz - halfW0; zz <= bz + halfW1; zz++) {
                     this.setAir(blocks, touched, xx, yy, zz);
                     this.setReserved(reserved, xx, yy, zz);
                  }
               }
            }
         }
      }

      return new ManaSpringsSanctumFeature.CorridorEnd(cx, cy, cz);
   }

   private int distanceToBoundary(int x, int y, int z, Direction dir) {
      return switch (dir) {
         case EAST -> Math.max(1, 42 - x);
         case WEST -> Math.max(1, x);
         case SOUTH -> Math.max(1, 42 - z);
         case NORTH -> Math.max(1, z);
         case UP -> Math.max(1, 42 - y);
         case DOWN -> Math.max(1, y);
         default -> throw new IncompatibleClassChangeError();
      };
   }

   private Direction pickPerpendicular(Direction dir, RandomSource random) {
      if (dir.getAxis() == Axis.X) {
         return random.nextBoolean() ? Direction.NORTH : Direction.SOUTH;
      } else if (dir.getAxis() == Axis.Z) {
         return random.nextBoolean() ? Direction.EAST : Direction.WEST;
      } else {
         return switch (random.nextInt(4)) {
            case 0 -> Direction.NORTH;
            case 1 -> Direction.SOUTH;
            case 2 -> Direction.EAST;
            default -> Direction.WEST;
         };
      }
   }

   private Direction nextDirection(Direction current, RandomSource random) {
      List<Direction> options = new ArrayList<>();
      if (current.getAxis() == Axis.X) {
         options.add(Direction.NORTH);
         options.add(Direction.SOUTH);
         options.add(Direction.EAST);
         options.add(Direction.WEST);
         if (random.nextFloat() < 0.35F) {
            options.add(Direction.UP);
            options.add(Direction.DOWN);
         }
      } else if (current.getAxis() == Axis.Z) {
         options.add(Direction.EAST);
         options.add(Direction.WEST);
         options.add(Direction.NORTH);
         options.add(Direction.SOUTH);
         if (random.nextFloat() < 0.35F) {
            options.add(Direction.UP);
            options.add(Direction.DOWN);
         }
      } else {
         options.add(Direction.NORTH);
         options.add(Direction.SOUTH);
         options.add(Direction.EAST);
         options.add(Direction.WEST);
      }

      Direction chosen = options.get(random.nextInt(options.size()));
      return chosen == current.getOpposite() ? current : chosen;
   }

   private ManaSpringsSanctumFeature.Room carveAttachedRoom(
      BlockState[][][] blocks,
      boolean[][][] touched,
      boolean[][][] reserved,
      int x,
      int y,
      int z,
      Direction entryDir,
      int hallWidth,
      int hallHeight,
      RandomSource random
   ) {
      int sx = 5 + random.nextInt(6);
      int sy = 4 + random.nextInt(4);
      int sz = 5 + random.nextInt(6);
      int minX;
      int maxX;
      int minY;
      int maxY;
      int minZ;
      int maxZ;
      if (entryDir == Direction.EAST) {
         minX = x + 1;
         maxX = minX + sx - 1;
         minY = y - random.nextInt(Math.max(1, sy - 1));
         maxY = minY + sy - 1;
         minZ = z - sz / 2;
         maxZ = minZ + sz - 1;
      } else if (entryDir == Direction.WEST) {
         maxX = x - 1;
         minX = maxX - sx + 1;
         minY = y - random.nextInt(Math.max(1, sy - 1));
         maxY = minY + sy - 1;
         minZ = z - sz / 2;
         maxZ = minZ + sz - 1;
      } else if (entryDir == Direction.SOUTH) {
         minZ = z + 1;
         maxZ = minZ + sz - 1;
         minY = y - random.nextInt(Math.max(1, sy - 1));
         maxY = minY + sy - 1;
         minX = x - sx / 2;
         maxX = minX + sx - 1;
      } else if (entryDir == Direction.NORTH) {
         maxZ = z - 1;
         minZ = maxZ - sz + 1;
         minY = y - random.nextInt(Math.max(1, sy - 1));
         maxY = minY + sy - 1;
         minX = x - sx / 2;
         maxX = minX + sx - 1;
      } else if (entryDir == Direction.UP) {
         minY = y + 1;
         maxY = minY + sy - 1;
         minX = x - sx / 2;
         maxX = minX + sx - 1;
         minZ = z - sz / 2;
         maxZ = minZ + sz - 1;
      } else {
         maxY = y - 1;
         minY = maxY - sy + 1;
         minX = x - sx / 2;
         maxX = minX + sx - 1;
         minZ = z - sz / 2;
         maxZ = minZ + sz - 1;
      }

      if (minX >= 1 && minY >= 1 && minZ >= 1 && maxX <= 41 && maxY <= 41 && maxZ <= 41) {
         ManaSpringsSanctumFeature.Room room = new ManaSpringsSanctumFeature.Room(minX, minY, minZ, maxX, maxY, maxZ);
         if (!room.centerInsideBaseCube()) {
            return null;
         } else {
            int shape = random.nextInt(3);
            if (shape == 0) {
               this.carveBox(blocks, touched, minX, minY, minZ, maxX, maxY, maxZ);
            } else if (shape == 1) {
               this.carvePyramidRoom(blocks, touched, minX, minY, minZ, maxX, maxY, maxZ);
            } else {
               this.carveTrapezoidRoom(blocks, touched, minX, minY, minZ, maxX, maxY, maxZ, entryDir);
            }

            this.markThroughProjection(reserved, room, entryDir, x, y, z, hallWidth, hallHeight);
            return room;
         }
      } else {
         return null;
      }
   }

   private void carvePyramidRoom(BlockState[][][] blocks, boolean[][][] touched, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
      int layers = Math.max(1, maxY - minY + 1);

      for (int i = 0; i < layers; i++) {
         int shrink = i / 2;
         int x1 = minX + shrink;
         int x2 = maxX - shrink;
         int z1 = minZ + shrink;
         int z2 = maxZ - shrink;
         if (x1 > x2 || z1 > z2) {
            break;
         }

         this.carveBox(blocks, touched, x1, minY + i, z1, x2, minY + i, z2);
      }
   }

   private void carveTrapezoidRoom(BlockState[][][] blocks, boolean[][][] touched, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, Direction bias) {
      int layers = Math.max(1, maxY - minY + 1);

      for (int i = 0; i < layers; i++) {
         int x1 = minX;
         int x2 = maxX;
         int z1 = minZ;
         int z2 = maxZ;
         int shrink = i / 2;
         switch (bias) {
            case EAST:
               x1 = minX + shrink;
               break;
            case WEST:
               x2 = maxX - shrink;
               break;
            case SOUTH:
               z1 = minZ + shrink;
               break;
            case NORTH:
               z2 = maxZ - shrink;
               break;
            default:
               x1 = minX + shrink;
               x2 = maxX - shrink;
         }

         if (x1 > x2 || z1 > z2) {
            break;
         }

         this.carveBox(blocks, touched, x1, minY + i, z1, x2, minY + i, z2);
      }
   }

   private void addExteriorMassAroundRoom(BlockState[][][] blocks, boolean[][][] touched, ManaSpringsSanctumFeature.Room room, RandomSource random) {
      for (int x = room.minX - 2; x <= room.maxX + 2; x++) {
         for (int y = room.minY - 2; y <= room.maxY + 2; y++) {
            for (int z = room.minZ - 2; z <= room.maxZ + 2; z++) {
               if (this.inBounds(x, y, z) && !this.insideRoom(room, x, y, z)) {
                  int dx = this.distanceOutsideRange(x, room.minX, room.maxX);
                  int dy = this.distanceOutsideRange(y, room.minY, room.maxY);
                  int dz = this.distanceOutsideRange(z, room.minZ, room.maxZ);
                  int dist = Math.max(dx, Math.max(dy, dz));
                  if (dist >= 1 && dist <= 2 && blocks[x][y][z].isAir()) {
                     float chance = dist == 1 ? 0.88F : 0.42F;
                     if (random.nextFloat() < chance) {
                        blocks[x][y][z] = this.pickBaseBlock(random);
                        touched[x][y][z] = true;
                     }
                  }
               }
            }
         }
      }
   }

   private int distanceOutsideRange(int value, int min, int max) {
      if (value < min) {
         return min - value;
      } else {
         return value > max ? value - max : 0;
      }
   }

   private void markThroughProjection(
      boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, Direction axis, int cx, int cy, int cz, int width, int height
   ) {
      int halfW0 = (width - 1) / 2;
      int halfW1 = width / 2;
      if (axis.getAxis() == Axis.X) {
         for (int x = room.minX; x <= room.maxX; x++) {
            for (int y = cy; y < cy + height; y++) {
               for (int z = cz - halfW0; z <= cz + halfW1; z++) {
                  this.setReserved(reserved, x, y, z);
               }
            }
         }
      } else if (axis.getAxis() == Axis.Z) {
         for (int z = room.minZ; z <= room.maxZ; z++) {
            for (int y = cy; y < cy + height; y++) {
               for (int x = cx - halfW0; x <= cx + halfW1; x++) {
                  this.setReserved(reserved, x, y, z);
               }
            }
         }
      } else {
         for (int y = room.minY; y <= room.maxY; y++) {
            for (int x = cx - halfW0; x <= cx + halfW1; x++) {
               for (int z = cz - halfW0; z <= cz + halfW1; z++) {
                  this.setReserved(reserved, x, y, z);
               }
            }
         }
      }
   }

   private void decorateRooms(
      BlockState[][][] blocks,
      boolean[][][] reserved,
      List<ManaSpringsSanctumFeature.Room> rooms,
      List<int[]> securityPositions,
      List<int[]> securityBlockPositions,
      List<int[]> libraryChestPositions,
      List<int[]> waterPositions,
      RandomSource random
   ) {
      for (ManaSpringsSanctumFeature.Room room : rooms) {
         int floorY = room.minY;
         boolean didSpecial = false;
         if (room.volume() >= 260 && random.nextFloat() < 0.2F) {
            didSpecial = this.tryGreenRoom(blocks, reserved, room, floorY, random);
         }

         if (!didSpecial && room.volume() >= 220 && random.nextFloat() < 0.22F) {
            didSpecial = this.tryEnchantRoom(blocks, reserved, room, floorY, libraryChestPositions, random);
         }

         if (!didSpecial && room.volume() >= 180 && random.nextFloat() < 0.2F) {
            didSpecial = this.tryWaterFeature(blocks, reserved, room, floorY, waterPositions, random);
         }

         int decorations = 3 + random.nextInt(5);

         for (int i = 0; i < decorations; i++) {
            int x = this.randomBetween(random, room.minX + 1, room.maxX - 1);
            int z = this.randomBetween(random, room.minZ + 1, room.maxZ - 1);
            switch (random.nextInt(6)) {
               case 0:
                  this.tryBookshelfColumn(blocks, reserved, room, x, floorY, z, random);
                  break;
               case 1:
                  this.tryWallRun(blocks, reserved, room, x, floorY, z, random);
                  break;
               case 2:
                  this.trySlabPatch(blocks, reserved, room, x, floorY, z);
                  break;
               case 3:
                  this.tryRamp(blocks, reserved, room, x, floorY, z, random);
                  break;
               case 4:
                  this.tryWallPillar(blocks, reserved, room, x, z);
                  break;
               default:
                  this.tryAngularCornerSupport(blocks, reserved, room, floorY, random);
            }
         }

         if (room.height() >= 6 && room.width() >= 5 && room.depth() >= 5 && random.nextFloat() < 0.22F) {
            this.trySpiralStair(blocks, reserved, room);
         }

         if (random.nextFloat() < 0.7F) {
            this.trySecurityBlock(blocks, reserved, room, floorY, securityPositions, securityBlockPositions, random);
         }
      }
   }

   private void tryBookshelfColumn(
      BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, int x, int y, int z, RandomSource random
   ) {
      int height = 2 + random.nextInt(2);
      if (this.canPlaceColumnAt(blocks, reserved, room, x, y, z, height)) {
         for (int yy = y; yy < y + height; yy++) {
            blocks[x][yy][z] = Blocks.BOOKSHELF.defaultBlockState();
         }
      }
   }

   private void tryWallRun(BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, int x, int y, int z, RandomSource random) {
      Direction dir = random.nextBoolean() ? Direction.NORTH : Direction.EAST;
      int len = 2 + random.nextInt(3);

      for (int i = 0; i < len; i++) {
         int xx = x + dir.getStepX() * i;
         int zz = z + dir.getStepZ() * i;
         if (!this.canPlaceStandingAt(blocks, reserved, room, xx, y, zz)) {
            return;
         }
      }

      BlockState wall = this.state("thedulling:travertine_brick_wall", Blocks.STONE_BRICK_WALL);

      for (int ix = 0; ix < len; ix++) {
         int xx = x + dir.getStepX() * ix;
         int zz = z + dir.getStepZ() * ix;
         blocks[xx][y][zz] = wall;
      }
   }

   private void trySlabPatch(BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, int x, int y, int z) {
      for (int dx = 0; dx <= 1; dx++) {
         for (int dz = 0; dz <= 1; dz++) {
            int xx = x + dx;
            int zz = z + dz;
            if (!this.canPlaceStandingAt(blocks, reserved, room, xx, y, zz)) {
               return;
            }
         }
      }

      BlockState slab = this.state("thedulling:travertine_brick_slab", Blocks.STONE_BRICK_SLAB);
      if (slab.hasProperty(BlockStateProperties.SLAB_TYPE)) {
         slab = (BlockState)slab.setValue(BlockStateProperties.SLAB_TYPE, SlabType.BOTTOM);
      }

      for (int dx = 0; dx <= 1; dx++) {
         for (int dzx = 0; dzx <= 1; dzx++) {
            int xx = x + dx;
            int zz = z + dzx;
            blocks[xx][y][zz] = slab;
         }
      }
   }

   private void tryRamp(BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, int x, int y, int z, RandomSource random) {
      Direction dir = switch (random.nextInt(4)) {
         case 0 -> Direction.NORTH;
         case 1 -> Direction.SOUTH;
         case 2 -> Direction.EAST;
         default -> Direction.WEST;
      };
      int len = 2 + random.nextInt(2);
      int i = 0;

      while (i < len) {
         int xx = x + dir.getStepX() * i;
         int yy = y + i;
         int zz = z + dir.getStepZ() * i;
         if (this.insideRoom(room, xx, yy, zz) && !reserved[xx][yy][zz] && blocks[xx][yy][zz].isAir()) {
            if (yy - 1 >= 0 && !reserved[xx][yy - 1][zz]) {
               i++;
               continue;
            }

            return;
         }

         return;
      }

      BlockState brick = this.state("thedulling:travertine_bricks", Blocks.STONE_BRICKS);
      BlockState stair = this.stairState(dir);

      for (int ix = 0; ix < len; ix++) {
         int xx = x + dir.getStepX() * ix;
         int yy = y + ix;
         int zz = z + dir.getStepZ() * ix;
         if (blocks[xx][yy - 1][zz].isAir()) {
            blocks[xx][yy - 1][zz] = brick;
         }

         blocks[xx][yy][zz] = stair;
      }
   }

   private void trySecurityBlock(
      BlockState[][][] blocks,
      boolean[][][] reserved,
      ManaSpringsSanctumFeature.Room room,
      int floorY,
      List<int[]> securityPositions,
      List<int[]> securityBlockPositions,
      RandomSource random
   ) {
      BlockState security = this.state("thedulling:security_block", Blocks.IRON_BLOCK);

      for (int attempt = 0; attempt < 16; attempt++) {
         int x = this.randomBetween(random, room.minX + 1, room.maxX - 1);
         int z = this.randomBetween(random, room.minZ + 1, room.maxZ - 1);
         if (this.canPlaceStandingAt(blocks, reserved, room, x, floorY, z)) {
            boolean tooClose = false;

            for (int[] p : securityPositions) {
               if (this.distSq(x, floorY, z, p[0], p[1], p[2]) < 49) {
                  tooClose = true;
                  break;
               }
            }

            if (!tooClose) {
               blocks[x][floorY][z] = security;
               securityPositions.add(new int[]{x, floorY, z});
               securityBlockPositions.add(new int[]{x, floorY, z});
               return;
            }
         }
      }
   }

   private boolean tryWallPillar(BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, int x, int z) {
      int height = room.maxY - room.minY + 1;
      if (!this.canPlaceColumnAt(blocks, reserved, room, x, room.minY, z, height)) {
         return false;
      } else {
         BlockState wall = this.state("thedulling:travertine_brick_wall", Blocks.STONE_BRICK_WALL);

         for (int y = room.minY; y <= room.maxY; y++) {
            blocks[x][y][z] = wall;
         }

         return true;
      }
   }

   private boolean tryAngularCornerSupport(
      BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, int floorY, RandomSource random
   ) {
      int which = random.nextInt(4);
      int x = which != 0 && which != 2 ? room.maxX - 1 : room.minX + 1;
      int z = which != 0 && which != 1 ? room.maxZ - 1 : room.minZ + 1;
      Direction fx = x == room.minX + 1 ? Direction.EAST : Direction.WEST;
      Direction fz = z == room.minZ + 1 ? Direction.SOUTH : Direction.NORTH;
      if (!this.canOccupyAir(room, reserved, blocks, x, floorY, z)) {
         return false;
      } else {
         int x2 = x + (x == room.minX + 1 ? 1 : -1);
         int z2 = z + (z == room.minZ + 1 ? 1 : -1);
         if (this.canOccupyAir(room, reserved, blocks, x2, floorY, z) && this.canOccupyAir(room, reserved, blocks, x, floorY, z2)) {
            blocks[x][floorY][z] = this.state("thedulling:travertine_bricks", Blocks.STONE_BRICKS);
            blocks[x2][floorY][z] = this.stairState(fx);
            blocks[x][floorY][z2] = this.stairState(fz);
            return true;
         } else {
            return false;
         }
      }
   }

   private boolean trySpiralStair(BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room) {
      int cx = room.centerX();
      int cz = room.centerZ();
      int steps = Math.min(room.height() - 1, 8);
      Direction[] ring = new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
      BlockState core = this.state("thedulling:travertine_brick_wall", Blocks.STONE_BRICK_WALL);

      for (int i = 0; i < steps; i++) {
         Direction d = ring[i % 4];
         int xx = cx + d.getStepX();
         int zz = cz + d.getStepZ();
         int yy = room.minY + i;
         if (!this.canOccupyAir(room, reserved, blocks, xx, yy, zz)) {
            return false;
         }

         if (!this.insideRoom(room, cx, yy, cz) || reserved[cx][yy][cz] || !blocks[cx][yy][cz].isAir() && yy != room.minY) {
            return false;
         }
      }

      for (int i = 0; i < steps; i++) {
         Direction dx = ring[i % 4];
         int xxx = cx + dx.getStepX();
         int zzx = cz + dx.getStepZ();
         int yyx = room.minY + i;
         blocks[cx][yyx][cz] = core;
         blocks[xxx][yyx][zzx] = this.stairState(dx.getClockWise());
      }

      return true;
   }

   private boolean tryEnchantRoom(
      BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, int floorY, List<int[]> libraryChestPositions, RandomSource random
   ) {
      if (room.width() >= 7 && room.depth() >= 7 && room.height() >= 4) {
         int minCx = room.minX + 3;
         int maxCx = room.maxX - 3;
         int minCz = room.minZ + 3;
         int maxCz = room.maxZ - 3;
         if (minCx <= maxCx && minCz <= maxCz) {
            for (int attempt = 0; attempt < 12; attempt++) {
               int cx = this.randomBetween(random, minCx, maxCx);
               int cz = this.randomBetween(random, minCz, maxCz);
               if (this.canPlaceStandingAt(blocks, reserved, room, cx, floorY, cz)) {
                  int[][] shelves = new int[][]{
                     {cx - 2, cz - 1},
                     {cx - 2, cz},
                     {cx - 2, cz + 1},
                     {cx + 2, cz - 1},
                     {cx + 2, cz},
                     {cx + 2, cz + 1},
                     {cx - 1, cz - 2},
                     {cx, cz - 2},
                     {cx + 1, cz - 2},
                     {cx - 1, cz + 2},
                     {cx, cz + 2},
                     {cx + 1, cz + 2}
                  };
                  boolean valid = true;

                  for (int[] p : shelves) {
                     if (!this.canPlaceStandingAt(blocks, reserved, room, p[0], floorY, p[1])) {
                        valid = false;
                        break;
                     }
                  }

                  if (valid) {
                     blocks[cx][floorY][cz] = Blocks.ENCHANTING_TABLE.defaultBlockState();

                     for (int[] px : shelves) {
                        blocks[px[0]][floorY][px[1]] = Blocks.BOOKSHELF.defaultBlockState();
                     }

                     int[][] chestCandidates = new int[][]{
                        {room.minX + 1, room.minZ + 1}, {room.maxX - 1, room.minZ + 1}, {room.minX + 1, room.maxZ - 1}, {room.maxX - 1, room.maxZ - 1}
                     };
                     int placed = 0;

                     for (int[] px : chestCandidates) {
                        if (placed >= 2) {
                           break;
                        }

                        if (this.canPlaceStandingAt(blocks, reserved, room, px[0], floorY, px[1])) {
                           Direction facing = switch (random.nextInt(4)) {
                              case 0 -> Direction.NORTH;
                              case 1 -> Direction.SOUTH;
                              case 2 -> Direction.EAST;
                              default -> Direction.WEST;
                           };
                           blocks[px[0]][floorY][px[1]] = (BlockState)Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
                           libraryChestPositions.add(new int[]{px[0], floorY, px[1]});
                           placed++;
                        }
                     }

                     return true;
                  }
               }
            }

            return false;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean tryGreenRoom(BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, int floorY, RandomSource random) {
      if (room.width() >= 7 && room.depth() >= 7) {
         BlockState nylium = this.state("thedulling:eldritch_nylium", Blocks.WARPED_NYLIUM);
         BlockState vines = this.state("thedulling:eldritch_vines", Blocks.WEEPING_VINES);
         BlockState fungus = this.state("thedulling:eldritch_fungus", Blocks.WARPED_FUNGUS);

         for (int x = room.minX + 1; x <= room.maxX - 1; x++) {
            for (int z = room.minZ + 1; z <= room.maxZ - 1; z++) {
               if (!reserved[x][floorY][z]) {
                  if (blocks[x][floorY][z].isAir()) {
                     blocks[x][floorY][z] = nylium;
                  }

                  if (random.nextFloat() < 0.12F && this.canOccupyAir(room, reserved, blocks, x, floorY + 1, z)) {
                     int h = 2 + random.nextInt(Math.max(1, Math.min(4, room.height() - 2)));

                     for (int i = 1; i <= h && floorY + i <= room.maxY && this.canOccupyAir(room, reserved, blocks, x, floorY + i, z); i++) {
                        blocks[x][floorY + i][z] = vines;
                     }
                  } else if (random.nextFloat() < 0.07F && this.canOccupyAir(room, reserved, blocks, x, floorY + 1, z)) {
                     blocks[x][floorY + 1][z] = fungus;
                  }
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private boolean tryWaterFeature(
      BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, int floorY, List<int[]> waterPositions, RandomSource random
   ) {
      if (room.width() >= 6 && room.depth() >= 6) {
         return random.nextBoolean()
            ? this.tryContainedPool(blocks, reserved, room, floorY, waterPositions, random)
            : this.tryWallWaterfall(blocks, reserved, room, floorY, waterPositions, random);
      } else {
         return false;
      }
   }

   private boolean tryContainedPool(
      BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, int floorY, List<int[]> waterPositions, RandomSource random
   ) {
      int px = this.randomBetween(random, room.minX + 2, room.maxX - 3);
      int pz = this.randomBetween(random, room.minZ + 2, room.maxZ - 3);

      for (int x = px - 1; x <= px + 2; x++) {
         for (int z = pz - 1; z <= pz + 2; z++) {
            if (!this.insideRoom(room, x, floorY, z) || reserved[x][floorY][z]) {
               return false;
            }
         }
      }

      BlockState brick = this.state("thedulling:travertine_bricks", Blocks.STONE_BRICKS);

      for (int x = px - 1; x <= px + 2; x++) {
         for (int zx = pz - 1; zx <= pz + 2; zx++) {
            boolean inner = x >= px && x <= px + 1 && zx >= pz && zx <= pz + 1;
            if (inner) {
               blocks[x][floorY][zx] = Blocks.WATER.defaultBlockState();
               waterPositions.add(new int[]{x, floorY, zx});
            } else {
               blocks[x][floorY][zx] = brick;
            }
         }
      }

      return true;
   }

   private boolean tryWallWaterfall(
      BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, int floorY, List<int[]> waterPositions, RandomSource random
   ) {
      Direction wall = switch (random.nextInt(4)) {
         case 0 -> Direction.NORTH;
         case 1 -> Direction.SOUTH;
         case 2 -> Direction.EAST;
         default -> Direction.WEST;
      };
      int wx = room.centerX();
      int wz = room.centerZ();
      if (wall == Direction.NORTH) {
         wz = room.minZ + 1;
      }

      if (wall == Direction.SOUTH) {
         wz = room.maxZ - 1;
      }

      if (wall == Direction.EAST) {
         wx = room.maxX - 1;
      }

      if (wall == Direction.WEST) {
         wx = room.minX + 1;
      }

      int sourceY = Math.min(room.maxY - 1, floorY + 3);
      if (!this.canOccupyAir(room, reserved, blocks, wx, sourceY, wz)) {
         return false;
      } else {
         BlockState brick = this.state("thedulling:travertine_bricks", Blocks.STONE_BRICKS);
         if (this.canPlaceStandingAt(blocks, reserved, room, wx, floorY, wz)) {
            blocks[wx][floorY][wz] = Blocks.WATER.defaultBlockState();
            waterPositions.add(new int[]{wx, floorY, wz});
         }

         blocks[wx][sourceY][wz] = Blocks.WATER.defaultBlockState();
         waterPositions.add(new int[]{wx, sourceY, wz});
         int bx = wx + wall.getOpposite().getStepX();
         int bz = wz + wall.getOpposite().getStepZ();
         if (this.insideRoom(room, bx, floorY, bz) && !reserved[bx][floorY][bz]) {
            blocks[bx][floorY][bz] = brick;
         }

         return true;
      }
   }

   private boolean canPlaceStandingAt(BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, int x, int y, int z) {
      return this.insideRoom(room, x, y, z) && !reserved[x][y][z] && blocks[x][y][z].isAir() && y > 0 && !blocks[x][y - 1][z].isAir();
   }

   private boolean canPlaceColumnAt(BlockState[][][] blocks, boolean[][][] reserved, ManaSpringsSanctumFeature.Room room, int x, int y, int z, int height) {
      if (!this.canPlaceStandingAt(blocks, reserved, room, x, y, z)) {
         return false;
      } else {
         for (int yy = y + 1; yy < y + height; yy++) {
            if (!this.insideRoom(room, x, yy, z) || reserved[x][yy][z] || !blocks[x][yy][z].isAir()) {
               return false;
            }
         }

         return true;
      }
   }

   private boolean canOccupyAir(ManaSpringsSanctumFeature.Room room, boolean[][][] reserved, BlockState[][][] blocks, int x, int y, int z) {
      return this.insideRoom(room, x, y, z) && !reserved[x][y][z] && blocks[x][y][z].isAir();
   }

   private boolean insideRoom(ManaSpringsSanctumFeature.Room room, int x, int y, int z) {
      return x >= room.minX && x <= room.maxX && y >= room.minY && y <= room.maxY && z >= room.minZ && z <= room.maxZ;
   }

   private void carveBox(BlockState[][][] blocks, boolean[][][] touched, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               this.setAir(blocks, touched, x, y, z);
            }
         }
      }
   }

   private void setAir(BlockState[][][] blocks, boolean[][][] touched, int x, int y, int z) {
      if (this.inBounds(x, y, z)) {
         blocks[x][y][z] = Blocks.AIR.defaultBlockState();
         touched[x][y][z] = true;
      }
   }

   private boolean inBounds(int x, int y, int z) {
      return x >= 0 && x < 43 && y >= 0 && y < 43 && z >= 0 && z < 43;
   }

   private void setReserved(boolean[][][] reserved, int x, int y, int z) {
      if (this.inBounds(x, y, z)) {
         reserved[x][y][z] = true;
      }
   }

   private int randomBetween(RandomSource random, int min, int max) {
      return max <= min ? min : min + random.nextInt(max - min + 1);
   }

   private int distSq(int x1, int y1, int z1, int x2, int y2, int z2) {
      int dx = x1 - x2;
      int dy = y1 - y2;
      int dz = z1 - z2;
      return dx * dx + dy * dy + dz * dz;
   }

   private void applyPostPlacementData(
      WorldGenLevel level, BlockPos min, List<int[]> libraryChestPositions, List<int[]> waterPositions, List<int[]> securityBlockPositions, RandomSource random
   ) {
      for (int[] p : libraryChestPositions) {
         BlockPos worldPos = min.offset(p[0], p[1], p[2]);
         if (level.getBlockEntity(worldPos) instanceof RandomizableContainerBlockEntity container) {
            container.setLootTable(BuiltInLootTables.STRONGHOLD_LIBRARY, random.nextLong());
            container.setChanged();
         }
      }

      for (int[] px : waterPositions) {
         BlockPos worldPos = min.offset(px[0], px[1], px[2]);
         level.scheduleTick(worldPos, Fluids.WATER, 0);
      }

      for (int[] px : securityBlockPositions) {
         BlockPos worldPos = min.offset(px[0], px[1], px[2]);
         BlockState placed = level.getBlockState(worldPos);
         if (placed.getBlock() instanceof SecurityBlockBlock block) {
            level.scheduleTick(worldPos, block, 1 + random.nextInt(5));
         }
      }
   }

   private BlockState stairState(Direction dir) {
      BlockState state = this.state("thedulling:travertine_brick_stairs", Blocks.STONE_BRICK_STAIRS);
      if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
         state = (BlockState)state.setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
      }

      return state;
   }

   private BlockState state(String id, Block fallback) {
      ResourceLocation rl = ResourceLocation.tryParse(id);
      Block block = rl == null ? null : (Block)ForgeRegistries.BLOCKS.getValue(rl);
      if (block == null) {
         block = fallback;
      }

      return block.defaultBlockState();
   }

   private static final class CorridorEnd {
      final int x;
      final int y;
      final int z;

      CorridorEnd(int x, int y, int z) {
         this.x = x;
         this.y = y;
         this.z = z;
      }
   }

   private static final class Room {
      final int minX;
      final int minY;
      final int minZ;
      final int maxX;
      final int maxY;
      final int maxZ;

      Room(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
         this.minX = minX;
         this.minY = minY;
         this.minZ = minZ;
         this.maxX = maxX;
         this.maxY = maxY;
         this.maxZ = maxZ;
      }

      int centerX() {
         return (this.minX + this.maxX) / 2;
      }

      int centerY() {
         return (this.minY + this.maxY) / 2;
      }

      int centerZ() {
         return (this.minZ + this.maxZ) / 2;
      }

      int width() {
         return this.maxX - this.minX + 1;
      }

      int height() {
         return this.maxY - this.minY + 1;
      }

      int depth() {
         return this.maxZ - this.minZ + 1;
      }

      int volume() {
         return this.width() * this.height() * this.depth();
      }

      boolean centerInsideBaseCube() {
         int cx = this.centerX();
         int cy = this.centerY();
         int cz = this.centerZ();
         return cx >= 8 && cx <= 34 && cy >= 8 && cy <= 34 && cz >= 8 && cz <= 34;
      }

      boolean extendsOutsideBaseCube() {
         return this.minX < 8 || this.maxX > 34 || this.minY < 8 || this.maxY > 34 || this.minZ < 8 || this.maxZ > 34;
      }
   }
}
