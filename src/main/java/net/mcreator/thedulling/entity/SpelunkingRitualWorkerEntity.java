package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.common.Tags.Blocks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class SpelunkingRitualWorkerEntity extends Entity {
   private static final int SCAN_BUDGET_PER_TICK = 1200;
   private static final int MOVE_BUDGET_PER_TICK = 24;
   private static final int SURFACE_SEARCH_UP = 8;
   private BlockPos center = BlockPos.ZERO;
   private int radius = 64;
   private int cursor = 0;
   private int movedThisTick = 0;

   public SpelunkingRitualWorkerEntity(EntityType<?> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public SpelunkingRitualWorkerEntity(SpawnEntity packet, Level level) {
      this((EntityType<?>)ThedullingModEntities.SPELUNKING_WORKER.get(), level);
   }

   public void init(BlockPos center, int radius) {
      this.center = center.immutable();
      this.radius = Mth.clamp(radius, 1, 128);
      this.cursor = 0;
   }

   protected void defineSynchedData() {
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         if (this.level() instanceof ServerLevel sl) {
            int r = this.radius;
            int size = r * 2 + 1;
            long total = (long)size * (long)size * (long)size;
            this.movedThisTick = 0;
            int scanned = 0;

            while (scanned < 1200 && (long)this.cursor < total) {
               BlockPos pos = indexToPos((long)this.cursor, this.center, r, size);
               this.cursor++;
               scanned++;
               int dx = pos.getX() - this.center.getX();
               int dy = pos.getY() - this.center.getY();
               int dz = pos.getZ() - this.center.getZ();
               if (dx * dx + dy * dy + dz * dz <= r * r && sl.hasChunkAt(pos)) {
                  BlockState state = sl.getBlockState(pos);
                  if (!state.isAir() && isOre(state)) {
                     if (this.movedThisTick >= 24) {
                        break;
                     }

                     if (this.tryLiftOre(sl, pos, state)) {
                        this.movedThisTick++;
                     }
                  }
               }
            }

            if ((long)this.cursor >= total) {
               this.discard();
            }
         }
      }
   }

   private static BlockPos indexToPos(long index, BlockPos center, int r, int size) {
      int area = size * size;
      int oy = (int)(index / (long)area);
      int rem = (int)(index % (long)area);
      int oz = rem / size;
      int ox = rem % size;
      int x = center.getX() + (ox - r);
      int y = center.getY() + (oy - r);
      int z = center.getZ() + (oz - r);
      return new BlockPos(x, y, z);
   }

   private static boolean isOre(BlockState state) {
      if (state.is(Blocks.ORES)) {
         return true;
      } else {
         return state.is(BlockTags.create(ResourceLocation.fromNamespaceAndPath("minecraft", "ores")))
            ? true
            : state.is(BlockTags.create(ResourceLocation.fromNamespaceAndPath("forge", "ores")));
      }
   }

   private boolean tryLiftOre(ServerLevel sl, BlockPos orePos, BlockState oreState) {
      int x = orePos.getX();
      int z = orePos.getZ();
      int surfaceY = sl.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
      BlockPos base = new BlockPos(x, surfaceY + 1, z);

      for (int i = 0; i <= 8; i++) {
         BlockPos target = base.above(i);
         if (sl.hasChunkAt(target)) {
            BlockState tState = sl.getBlockState(target);
            if (tState.isAir() && sl.getFluidState(target).isEmpty()) {
               BlockPos below = target.below();
               if (sl.getBlockState(below).isFaceSturdy(sl, below, Direction.UP)) {
                  sl.setBlock(target, oreState, 3);
                  sl.setBlock(orePos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                  return true;
               }
            }
         }
      }

      return false;
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.contains("C")) {
         this.center = BlockPos.of(tag.getLong("C"));
      }

      this.radius = tag.getInt("R");
      this.cursor = tag.getInt("I");
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      tag.putLong("C", this.center.asLong());
      tag.putInt("R", this.radius);
      tag.putInt("I", this.cursor);
   }

   public boolean isPickable() {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }
}
