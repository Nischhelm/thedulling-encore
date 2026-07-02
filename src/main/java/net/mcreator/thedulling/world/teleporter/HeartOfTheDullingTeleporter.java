package net.mcreator.thedulling.world.teleporter;

import com.google.common.collect.ImmutableSet;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.Function;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.BlockUtil;
import net.minecraft.BlockUtil.FoundRectangle;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.ForgeRegistries.Keys;

@EventBusSubscriber(
   bus = Bus.MOD
)
public class HeartOfTheDullingTeleporter implements ITeleporter {
   public static final TicketType<BlockPos> CUSTOM_PORTAL = TicketType.create("heart_of_the_dulling_portal", Vec3i::compareTo, 300);
   public static Holder<PoiType> poi = null;
   private static final int MAX_TARGET_Y = 300;
   private static final int MIN_OUTER = 4;
   private static final int MAX_OUTER = 16;
   private static final int MAX_INNER = 14;
   private final ServerLevel level;
   private final BlockPos entityEnterPos;

   @SubscribeEvent
   public static void registerPointOfInterest(RegisterEvent event) {
      event.register(
         Keys.POI_TYPES,
         registerHelper -> {
            PoiType poiType = new PoiType(
               ImmutableSet.copyOf(((Block)ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get()).getStateDefinition().getPossibleStates()), 0, 1
            );
            registerHelper.register("heart_of_the_dulling_portal", poiType);
            poi = (Holder<PoiType>)ForgeRegistries.POI_TYPES.getHolder(poiType).get();
         }
      );
   }

   public HeartOfTheDullingTeleporter(ServerLevel worldServer, BlockPos entityEnterPos) {
      this.level = worldServer;
      this.entityEnterPos = entityEnterPos;
   }

   private int getTargetTopY(ServerLevel lvl, BlockPos refXZ) {
      int logicalTop = Math.min(lvl.getMaxBuildHeight(), lvl.getMinBuildHeight() + lvl.getLogicalHeight()) - 1;
      if (lvl.dimensionType().hasCeiling()) {
         int minY = lvl.getMinBuildHeight();
         int y = logicalTop;

         while (y >= minY && lvl.getBlockState(new BlockPos(refXZ.getX(), y, refXZ.getZ())).is(Blocks.BEDROCK)) {
            y--;
         }

         logicalTop = Math.min(logicalTop, y);
      }

      return Math.min(logicalTop, 299);
   }

   private int findGroundShelfY(BlockPos xz, int minY, int topY) {
      for (int y = topY; y >= minY + 3; y--) {
         BlockPos floor = new BlockPos(xz.getX(), y - 1, xz.getZ());
         if (this.level.getBlockState(floor).isSolid()
            && this.isReplaceableAir(xz.getX(), y, xz.getZ())
            && this.isReplaceableAir(xz.getX(), y + 1, xz.getZ())
            && this.isReplaceableAir(xz.getX(), y + 2, xz.getZ())) {
            return y;
         }
      }

      int hm = this.level.getHeight(Types.MOTION_BLOCKING, xz.getX(), xz.getZ());
      return Mth.clamp(hm, minY + 3, topY - 1);
   }

   private boolean isReplaceableAir(int x, int y, int z) {
      BlockState s = this.level.getBlockState(new BlockPos(x, y, z));
      return s.canBeReplaced() && s.getFluidState().isEmpty();
   }

   public Optional<FoundRectangle> findPortalAround(BlockPos queryXZ, boolean smallRadius, WorldBorder border) {
      PoiManager poiManager = this.level.getPoiManager();
      int search = smallRadius ? 16 : 128;
      poiManager.ensureLoadedAndValid(this.level, queryXZ, search);
      int safeTop = this.getTargetTopY(this.level, queryXZ);
      Optional<PoiRecord> optional = poiManager.getInSquare(rec -> poi != null && rec.is((ResourceKey)poi.unwrapKey().get()), queryXZ, search, Occupancy.ANY)
         .filter(rec -> border.isWithinBounds(rec.getPos()))
         .filter(rec -> rec.getPos().getY() <= safeTop)
         .sorted(Comparator.<PoiRecord>comparingDouble(rec -> rec.getPos().distSqr(queryXZ)).thenComparingInt(rec -> rec.getPos().getY()))
         .filter(rec -> this.level.getBlockState(rec.getPos()).hasProperty(BlockStateProperties.HORIZONTAL_AXIS))
         .findFirst();
      return optional.map(rec -> {
         BlockPos portalPos = rec.getPos();
         this.level.getChunkSource().addRegionTicket(CUSTOM_PORTAL, new ChunkPos(portalPos), 3, portalPos);
         BlockState s = this.level.getBlockState(portalPos);
         Axis axis = (Axis)s.getValue(BlockStateProperties.HORIZONTAL_AXIS);
         return BlockUtil.getLargestRectangleAround(portalPos, axis, 14, Axis.Y, 14, p -> this.level.getBlockState(p) == s);
      });
   }

   private Optional<FoundRectangle> createPortal(BlockPos near, Axis axis, int outer) {
      outer = Mth.clamp(outer, 4, 16);
      WorldBorder worldborder = this.level.getWorldBorder();
      int minY = this.level.getMinBuildHeight();
      int topY = this.getTargetTopY(this.level, near);
      int centerY = this.findGroundShelfY(near, minY, topY);
      BlockPos center = new BlockPos(near.getX(), centerY, near.getZ());
      if (!worldborder.isWithinBounds(center)) {
         return Optional.empty();
      } else {
         int half = outer / 2;
         BlockPos min = new BlockPos(center.getX() - (half - 1), center.getY() - (half - 1), center.getZ() - (half - 1));
         BlockPos max = min.offset(outer - 1, outer - 1, outer - 1);
         if (this.canBuildCubeAt(min, max)) {
            this.buildCubeFrame(min, max);
            BlockState portal = (BlockState)((Block)ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get())
               .defaultBlockState()
               .setValue(NetherPortalBlock.AXIS, axis);
            this.fillPortalCavity(min, max, portal);
            BlockPos anyPortal = new BlockPos(min.getX() + 1, min.getY() + 1, min.getZ() + 1);
            return Optional.of(BlockUtil.getLargestRectangleAround(anyPortal, axis, 14, Axis.Y, 14, p -> this.level.getBlockState(p) == portal));
         } else {
            BlockPos bestMin = null;
            double bestD2 = Double.MAX_VALUE;

            for (MutableBlockPos cursor : BlockPos.spiralAround(near, 16, Direction.EAST, Direction.SOUTH)) {
               if (worldborder.isWithinBounds(cursor)) {
                  int yShelf = this.findGroundShelfY(cursor, minY, topY);
                  BlockPos c = new BlockPos(cursor.getX(), yShelf, cursor.getZ());
                  int half2 = outer / 2;
                  BlockPos trialMin = new BlockPos(c.getX() - (half2 - 1), c.getY() - (half2 - 1), c.getZ() - (half2 - 1));
                  BlockPos trialMax = trialMin.offset(outer - 1, outer - 1, outer - 1);
                  if (this.canBuildCubeAt(trialMin, trialMax)) {
                     double d2 = near.distSqr(cursor);
                     if (d2 < bestD2) {
                        bestD2 = d2;
                        bestMin = trialMin;
                     }
                  }
               }
            }

            if (bestMin != null) {
               BlockPos bestMax = bestMin.offset(outer - 1, outer - 1, outer - 1);
               this.buildCubeFrame(bestMin, bestMax);
               BlockState portal = (BlockState)((Block)ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get())
                  .defaultBlockState()
                  .setValue(NetherPortalBlock.AXIS, axis);
               this.fillPortalCavity(bestMin, bestMax, portal);
               BlockPos anyPortal = new BlockPos(bestMin.getX() + 1, bestMin.getY() + 1, bestMin.getZ() + 1);
               return Optional.of(BlockUtil.getLargestRectangleAround(anyPortal, axis, 14, Axis.Y, 14, p -> this.level.getBlockState(p) == portal));
            } else {
               BlockPos forcedMin = this.forceBuildCube(near, axis, outer);
               BlockPos forcedMax = forcedMin.offset(outer - 1, outer - 1, outer - 1);
               BlockPos anyPortal = new BlockPos(forcedMin.getX() + 1, forcedMin.getY() + 1, forcedMin.getZ() + 1);
               BlockState portal = (BlockState)((Block)ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get())
                  .defaultBlockState()
                  .setValue(NetherPortalBlock.AXIS, axis);
               return Optional.of(BlockUtil.getLargestRectangleAround(anyPortal, axis, 14, Axis.Y, 14, p -> this.level.getBlockState(p) == portal));
            }
         }
      }
   }

   private BlockPos forceBuildCube(BlockPos near, Axis axis, int outer) {
      WorldBorder worldborder = this.level.getWorldBorder();
      int minY = this.level.getMinBuildHeight();
      int topY = this.getTargetTopY(this.level, near);
      int yShelf = this.findGroundShelfY(near, minY, topY);
      BlockPos center = new BlockPos(near.getX(), yShelf, near.getZ());
      if (!worldborder.isWithinBounds(center)) {
         center = worldborder.clampToBounds((double)center.getX(), (double)center.getY(), (double)center.getZ());
      }

      int half = outer / 2;
      BlockPos min = new BlockPos(center.getX() - (half - 1), center.getY() - (half - 1), center.getZ() - (half - 1));
      BlockPos max = min.offset(outer - 1, outer - 1, outer - 1);
      BlockPos platY = min.below();

      for (int x = min.getX(); x <= max.getX(); x++) {
         for (int z = min.getZ(); z <= max.getZ(); z++) {
            this.level.setBlock(new BlockPos(x, platY.getY(), z), ((Block)ThedullingModBlocks.DULLSTONE_BRICKS.get()).defaultBlockState(), 3);
         }
      }

      this.buildCubeFrame(min, max);
      BlockState portalState = (BlockState)((Block)ThedullingModBlocks.HEART_OF_THE_DULLING_PORTAL.get())
         .defaultBlockState()
         .setValue(NetherPortalBlock.AXIS, axis);
      this.fillPortalCavity(min, max, portalState);
      return min;
   }

   private boolean canBuildCubeAt(BlockPos min, BlockPos max) {
      if (max.getY() >= 300) {
         return false;
      } else {
         BlockPos floorY = min.below();

         for (int x = min.getX(); x <= max.getX(); x++) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
               if ((x == min.getX() || x == max.getX() || z == min.getZ() || z == max.getZ())
                  && !this.level.getBlockState(new BlockPos(x, floorY.getY(), z)).isSolid()) {
                  return false;
               }
            }
         }

         for (int x = min.getX(); x <= max.getX(); x++) {
            for (int y = min.getY(); y <= max.getY(); y++) {
               for (int zx = min.getZ(); zx <= max.getZ(); zx++) {
                  int ex = x != min.getX() && x != max.getX() ? 0 : 1;
                  int ey = y != min.getY() && y != max.getY() ? 0 : 1;
                  int ez = zx != min.getZ() && zx != max.getZ() ? 0 : 1;
                  if (ex + ey + ez < 2) {
                     BlockPos p = new BlockPos(x, y, zx);
                     BlockState s = this.level.getBlockState(p);
                     if (!s.canBeReplaced() || !s.getFluidState().isEmpty()) {
                        return false;
                     }
                  }
               }
            }
         }

         return true;
      }
   }

   private void buildCubeFrame(BlockPos min, BlockPos max) {
      for (int x = min.getX(); x <= max.getX(); x++) {
         for (int y = min.getY(); y <= max.getY(); y++) {
            for (int z = min.getZ(); z <= max.getZ(); z++) {
               int ex = x != min.getX() && x != max.getX() ? 0 : 1;
               int ey = y != min.getY() && y != max.getY() ? 0 : 1;
               int ez = z != min.getZ() && z != max.getZ() ? 0 : 1;
               BlockPos p = new BlockPos(x, y, z);
               if (ex + ey + ez >= 2) {
                  this.level.setBlock(p, ((Block)ThedullingModBlocks.DULLSTONE_BRICKS.get()).defaultBlockState(), 3);
               } else {
                  this.level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
               }
            }
         }
      }
   }

   private void fillPortalCavity(BlockPos min, BlockPos max, BlockState portalState) {
      for (int x = min.getX() + 1; x <= max.getX() - 1; x++) {
         for (int y = min.getY() + 1; y <= max.getY() - 1; y++) {
            for (int z = min.getZ() + 1; z <= max.getZ() - 1; z++) {
               BlockPos p = new BlockPos(x, y, z);
               this.level.setBlock(p, portalState, 18);
               if (poi != null) {
                  this.level.getPoiManager().add(p, poi);
               }
            }
         }
      }
   }

   public Entity placeEntity(Entity entity, ServerLevel currentWorld, ServerLevel server, float yaw, Function<Boolean, Entity> repositionEntity) {
      PortalInfo info = this.getPortalInfo(entity, server);
      int minY = server.getMinBuildHeight();
      BlockPos dstXZ = BlockPos.containing(info.pos);
      int topY = Math.min(this.getTargetTopY(server, dstXZ), 299);
      double clampedY = Mth.clamp(info.pos.y, (double)(minY + 1), (double)topY);
      Vec3 safePos = new Vec3(info.pos.x, clampedY, info.pos.z);
      if (entity instanceof ServerPlayer player) {
         player.setServerLevel(server);
         server.addDuringPortalTeleport(player);
         player.connection.teleport(safePos.x, safePos.y, safePos.z, info.yRot, info.xRot);
         player.connection.resetPosition();
         CriteriaTriggers.CHANGED_DIMENSION.trigger(player, currentWorld.dimension(), server.dimension());
         return entity;
      } else {
         Entity copy = entity.getType().create(server);
         if (copy != null) {
            copy.restoreFrom(entity);
            copy.moveTo(safePos.x, safePos.y, safePos.z, info.yRot, entity.getXRot());
            copy.setDeltaMovement(info.speed);
            server.addDuringTeleport(copy);
         }

         return copy;
      }
   }

   private int getEnteringOuterSize(Entity entity) {
      try {
         BlockState entering = entity.level().getBlockState(this.entityEnterPos);
         Axis axis = entering.getOptionalValue(NetherPortalBlock.AXIS).orElse(Axis.X);
         Optional<HeartOfTheDullingPortalShape> shape = HeartOfTheDullingPortalShape.findPortalShape(
            entity.level(), this.entityEnterPos, HeartOfTheDullingPortalShape::isValid, axis
         );
         if (shape.isPresent()) {
            int outer = shape.get().getOuterSize();
            if (outer >= 4 && outer <= 16) {
               return outer;
            }
         }
      } catch (Throwable var6) {
      }

      return 4;
   }

   private PortalInfo getPortalInfo(Entity entity, ServerLevel server) {
      WorldBorder border = server.getWorldBorder();
      double scale = DimensionType.getTeleportationScale(entity.level().dimensionType(), server.dimensionType());
      BlockPos clamped = border.clampToBounds(entity.getX() * scale, entity.getY(), entity.getZ() * scale);
      return this.getExitPortal(entity, clamped, border)
         .map(
            rect -> {
               BlockState entering = entity.level().getBlockState(this.entityEnterPos);
               Axis axis;
               Vec3 relative;
               if (entering.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) {
                  axis = (Axis)entering.getValue(BlockStateProperties.HORIZONTAL_AXIS);
                  FoundRectangle face = BlockUtil.getLargestRectangleAround(
                     this.entityEnterPos, axis, 14, Axis.Y, 14, pos -> entity.level().getBlockState(pos) == entering
                  );
                  relative = HeartOfTheDullingPortalShape.getRelativePosition(face, axis, entity.position(), entity.getDimensions(entity.getPose()));
               } else {
                  axis = Axis.X;
                  relative = new Vec3(0.5, 0.0, 0.0);
               }

               PortalInfo info = HeartOfTheDullingPortalShape.createPortalInfo(
                  server, rect, axis, relative, entity, entity.getDeltaMovement(), entity.getYRot(), entity.getXRot()
               );
               double ySafe = Math.min(info.pos.y, 299.0);
               return new PortalInfo(new Vec3(info.pos.x, ySafe, info.pos.z), info.speed, info.yRot, info.xRot);
            }
         )
         .orElseGet(() -> {
            int minY = server.getMinBuildHeight();
            int topY = this.getTargetTopY(server, clamped);
            int yShelf = this.findGroundShelfY(clamped, minY, topY);
            double ySafe = Math.min((double)yShelf + 0.5, 299.0);
            return new PortalInfo(new Vec3((double)clamped.getX() + 0.5, ySafe, (double)clamped.getZ() + 0.5), Vec3.ZERO, entity.getYRot(), entity.getXRot());
         });
   }

   protected Optional<FoundRectangle> getExitPortal(Entity entity, BlockPos pos, WorldBorder border) {
      Optional<FoundRectangle> found = this.findPortalAround(pos, false, border);
      if (entity instanceof ServerPlayer) {
         if (found.isPresent()) {
            return found;
         } else {
            Axis axis = entity.level().getBlockState(this.entityEnterPos).getOptionalValue(NetherPortalBlock.AXIS).orElse(Axis.X);
            int outerToBuild = this.getEnteringOuterSize(entity);
            return this.createPortal(pos, axis, outerToBuild);
         }
      } else {
         return found;
      }
   }

   private boolean canPortalReplaceBlock(MutableBlockPos pos) {
      BlockState s = this.level.getBlockState(pos);
      return s.canBeReplaced() && s.getFluidState().isEmpty();
   }
}
