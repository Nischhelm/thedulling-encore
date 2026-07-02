package net.mcreator.thedulling.world;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class VanityRumbleManager {
   private static final ArrayDeque<VanityRumbleManager.Rumble> PENDING = new ArrayDeque<>();
   private static final ArrayList<VanityRumbleManager.Rumble> ACTIVE = new ArrayList<>();
   private static final int HARD_MAX_LIVE_DISPLAYS = 4000;
   private static int LIVE_DISPLAYS = 0;

   public static void start(LevelAccessor world, BlockPos origin) {
      start(world, origin, null);
   }

   public static void start(LevelAccessor world, BlockPos origin, VanityRumbleManager.Settings settings) {
      if (world instanceof ServerLevel sl) {
         start(sl, origin, settings);
      }
   }

   public static void start(ServerLevel level, BlockPos origin, VanityRumbleManager.Settings settings) {
      if (level != null && origin != null) {
         VanityRumbleManager.Settings s = settings == null ? VanityRumbleManager.Settings.defaults() : settings.copy();
         PENDING.add(new VanityRumbleManager.Rumble(level, origin.immutable(), s));
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         while (!PENDING.isEmpty()) {
            ACTIVE.add(PENDING.poll());
         }

         for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            VanityRumbleManager.Rumble r = ACTIVE.get(i);
            if (r.level == null) {
               ACTIVE.remove(i);
            } else if (r.age >= r.durationTicks) {
               r.cleanup();
               ACTIVE.remove(i);
            } else {
               r.spawnStep();
               r.updateStep();
               r.age++;
            }
         }
      }
   }

   private static BlockPos findSolidNearY(ServerLevel level, BlockPos base, int down, int up) {
      if (!level.hasChunkAt(base)) {
         return null;
      } else {
         int x = base.getX();
         int z = base.getZ();
         int y0 = base.getY();
         BlockPos p0 = new BlockPos(x, y0, z);
         if (isSolidCandidate(level, p0)) {
            return p0;
         } else {
            for (int d = 1; d <= Math.max(down, up); d++) {
               if (d <= up) {
                  BlockPos pu = new BlockPos(x, y0 + d, z);
                  if (level.hasChunkAt(pu) && isSolidCandidate(level, pu)) {
                     return pu;
                  }
               }

               if (d <= down) {
                  BlockPos pd = new BlockPos(x, y0 - d, z);
                  if (level.hasChunkAt(pd) && isSolidCandidate(level, pd)) {
                     return pd;
                  }
               }
            }

            return null;
         }
      }
   }

   private static boolean isSolidCandidate(ServerLevel level, BlockPos pos) {
      BlockState st = level.getBlockState(pos);
      if (st.isAir()) {
         return false;
      } else {
         return !st.getFluidState().isEmpty() ? false : !st.hasBlockEntity();
      }
   }

   private static boolean canRumble(ServerLevel level, BlockPos pos, BlockState st, boolean requireSturdyBelow) {
      if (st.getDestroySpeed(level, pos) < 0.0F) {
         return false;
      } else if (!st.is(Blocks.BEDROCK) && !st.is(Blocks.BARRIER) && !st.is(Blocks.END_PORTAL_FRAME)) {
         if (requireSturdyBelow) {
            BlockPos belowPos = pos.below();
            if (!level.hasChunkAt(belowPos)) {
               return false;
            }

            BlockState below = level.getBlockState(belowPos);
            if (below.isAir()) {
               return false;
            }

            if (!below.isFaceSturdy(level, belowPos, Direction.UP)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static BlockDisplay spawnDisplay(ServerLevel level, BlockPos pos, BlockState state, float baseY, float scale, float spawnLift, float viewRange) {
      if (state.isAir()) {
         return null;
      } else if (!state.getFluidState().isEmpty()) {
         return null;
      } else if (state.hasBlockEntity()) {
         return null;
      } else {
         CompoundTag baseTransform = makeTransformTag(-0.5F, baseY - spawnLift, -0.5F, scale, scale, scale);
         CompoundTag entityTag = new CompoundTag();
         entityTag.putString("id", "minecraft:block_display");
         entityTag.put("block_state", NbtUtils.writeBlockState(state));
         entityTag.put("transformation", baseTransform);
         entityTag.putInt("interpolation_duration", 0);
         entityTag.putInt("start_interpolation", 0);
         entityTag.putFloat("view_range", viewRange);
         entityTag.putFloat("shadow_radius", 0.0F);
         entityTag.putFloat("shadow_strength", 0.0F);
         if (EntityType.loadEntityRecursive(entityTag, level, ent -> {
            ent.moveTo((double)pos.getX() + 0.5, (double)((float)pos.getY() + spawnLift), (double)pos.getZ() + 0.5, 0.0F, 0.0F);
            return ent;
         }) instanceof BlockDisplay bd) {
            level.addFreshEntity(bd);
            bd.addTag("thedulling_vanity_rumble");
            return bd;
         } else {
            return null;
         }
      }
   }

   private static void applyDisplayTransform(BlockDisplay bd, CompoundTag transformTag, int durationTicks) {
      CompoundTag full = new CompoundTag();
      bd.saveWithoutId(full);
      full.put("transformation", transformTag);
      full.putInt("interpolation_duration", Math.max(0, durationTicks));
      full.putInt("start_interpolation", -1);
      bd.load(full);
   }

   private static CompoundTag makeTransformTag(float tx, float ty, float tz, float sx, float sy, float sz) {
      CompoundTag t = new CompoundTag();
      t.put("left_rotation", floatList(0.0F, 0.0F, 0.0F, 1.0F));
      t.put("right_rotation", floatList(0.0F, 0.0F, 0.0F, 1.0F));
      t.put("translation", floatList(tx, ty, tz));
      t.put("scale", floatList(sx, sy, sz));
      return t;
   }

   private static ListTag floatList(float a, float b, float c) {
      ListTag list = new ListTag();
      list.add(FloatTag.valueOf(a));
      list.add(FloatTag.valueOf(b));
      list.add(FloatTag.valueOf(c));
      return list;
   }

   private static ListTag floatList(float a, float b, float c, float d) {
      ListTag list = new ListTag();
      list.add(FloatTag.valueOf(a));
      list.add(FloatTag.valueOf(b));
      list.add(FloatTag.valueOf(c));
      list.add(FloatTag.valueOf(d));
      return list;
   }

   private static float lerp(float a, float b, float t) {
      return a + (b - a) * t;
   }

   private static class Rumble {
      final ServerLevel level;
      final BlockPos origin;
      final int radius;
      final int durationTicks;
      final int findSolidDown;
      final int findSolidUp;
      final float baseY;
      final float scale;
      final float spawnLift;
      final float viewRange;
      final boolean requireSturdyBelow;
      final float minJitterY;
      final float maxJitterY;
      final float horizJitter;
      final int updateEveryTicks;
      final int interpMinTicks;
      final int interpMaxTicks;
      final int initSpawnsPerTick;
      final BiPredicate<ServerLevel, BlockPos> popFilter;
      int spawnDx;
      int spawnDz;
      final int radiusSq;
      boolean finishedSpawning = false;
      boolean hitGlobalCap = false;
      final LongOpenHashSet usedPositions = new LongOpenHashSet();
      final List<VanityRumbleManager.RumbleBlock>[] buckets;
      int age = 0;
      final Random rand;

      Rumble(ServerLevel level, BlockPos origin, VanityRumbleManager.Settings s) {
         this.level = level;
         this.origin = origin;
         this.radius = Math.max(0, s.radius);
         this.durationTicks = Math.max(1, s.durationTicks);
         this.findSolidDown = Math.max(0, s.findSolidDown);
         this.findSolidUp = Math.max(0, s.findSolidUp);
         this.baseY = s.baseY;
         this.scale = s.scale;
         this.spawnLift = s.spawnLift;
         this.viewRange = s.viewRange;
         this.requireSturdyBelow = s.requireSturdyBelow;
         this.minJitterY = Math.max(0.0F, s.minJitterY);
         this.maxJitterY = Math.max(this.minJitterY, s.maxJitterY);
         this.horizJitter = Math.max(0.0F, s.horizJitter);
         this.updateEveryTicks = Math.max(1, s.updateEveryTicks);
         this.interpMinTicks = Math.max(0, s.interpMinTicks);
         this.interpMaxTicks = Math.max(this.interpMinTicks, s.interpMaxTicks);
         this.initSpawnsPerTick = Math.max(1, s.initSpawnsPerTick);
         this.popFilter = s.popFilter;
         this.radiusSq = this.radius * this.radius;
         this.spawnDx = -this.radius;
         this.spawnDz = -this.radius;
         this.buckets = new ArrayList[this.updateEveryTicks];

         for (int i = 0; i < this.buckets.length; i++) {
            this.buckets[i] = new ArrayList<>();
         }

         this.rand = new Random(level.getGameTime() ^ origin.asLong() ^ System.nanoTime());
      }

      void spawnStep() {
         if (!this.finishedSpawning) {
            int spawnedThisTick = 0;

            while (spawnedThisTick < this.initSpawnsPerTick) {
               if (this.spawnDx > this.radius) {
                  this.finishedSpawning = true;
                  return;
               }

               int dx = this.spawnDx;
               int dz = this.spawnDz++;
               if (this.spawnDz > this.radius) {
                  this.spawnDz = -this.radius;
                  this.spawnDx++;
               }

               if (dx * dx + dz * dz <= this.radiusSq) {
                  BlockPos base = this.origin.offset(dx, 0, dz);
                  BlockPos pos = VanityRumbleManager.findSolidNearY(this.level, base, this.findSolidDown, this.findSolidUp);
                  if (pos != null && this.level.hasChunkAt(pos)) {
                     BlockState st = this.level.getBlockState(pos);
                     if (VanityRumbleManager.canRumble(this.level, pos, st, this.requireSturdyBelow)
                        && (this.popFilter == null || this.popFilter.test(this.level, pos))
                        && this.usedPositions.add(pos.asLong())) {
                        if (VanityRumbleManager.LIVE_DISPLAYS >= 4000) {
                           this.hitGlobalCap = true;
                           this.finishedSpawning = true;
                           return;
                        }

                        BlockDisplay bd = VanityRumbleManager.spawnDisplay(this.level, pos, st, this.baseY, this.scale, this.spawnLift, this.viewRange);
                        if (bd != null) {
                           VanityRumbleManager.LIVE_DISPLAYS++;
                           int bucketIndex = this.rand.nextInt(this.updateEveryTicks);
                           VanityRumbleManager.RumbleBlock rb = new VanityRumbleManager.RumbleBlock(pos, bd, bucketIndex);
                           this.buckets[bucketIndex].add(rb);
                           this.applyRandomJitter(rb, true);
                           spawnedThisTick++;
                        }
                     }
                  }
               }
            }
         }
      }

      void updateStep() {
         int bucketIndex = this.age % this.updateEveryTicks;
         List<VanityRumbleManager.RumbleBlock> bucket = this.buckets[bucketIndex];

         for (int i = bucket.size() - 1; i >= 0; i--) {
            VanityRumbleManager.RumbleBlock rb = bucket.get(i);
            if (rb.display != null && !rb.display.isRemoved()) {
               this.applyRandomJitter(rb, false);
            } else {
               bucket.remove(i);
            }
         }
      }

      void cleanup() {
         for (List<VanityRumbleManager.RumbleBlock> bucket : this.buckets) {
            for (int i = bucket.size() - 1; i >= 0; i--) {
               VanityRumbleManager.RumbleBlock rb = bucket.get(i);
               if (rb.display != null && !rb.display.isRemoved()) {
                  rb.display.discard();
               }

               bucket.remove(i);
            }
         }
      }

      private void applyRandomJitter(VanityRumbleManager.RumbleBlock rb, boolean firstKick) {
         float yJitter = VanityRumbleManager.lerp(this.minJitterY, this.maxJitterY, this.rand.nextFloat());
         if (!firstKick && this.rand.nextFloat() < 0.18F) {
            yJitter = 0.0F;
         }

         if (!firstKick && this.rand.nextFloat() < 0.25F) {
            yJitter *= 0.35F;
         }

         float xJ = this.horizJitter <= 0.0F ? 0.0F : VanityRumbleManager.lerp(-this.horizJitter, this.horizJitter, this.rand.nextFloat());
         float zJ = this.horizJitter <= 0.0F ? 0.0F : VanityRumbleManager.lerp(-this.horizJitter, this.horizJitter, this.rand.nextFloat());
         int interp = this.interpMinTicks;
         if (this.interpMaxTicks > this.interpMinTicks) {
            interp = this.interpMinTicks + this.rand.nextInt(this.interpMaxTicks - this.interpMinTicks + 1);
         }

         float ty = this.baseY + yJitter - this.spawnLift;
         CompoundTag transform = VanityRumbleManager.makeTransformTag(-0.5F + xJ, ty, -0.5F + zJ, this.scale, this.scale, this.scale);
         VanityRumbleManager.applyDisplayTransform(rb.display, transform, interp);
      }
   }

   private static class RumbleBlock {
      final BlockPos pos;
      final BlockDisplay display;
      final int bucketIndex;

      RumbleBlock(BlockPos pos, BlockDisplay display, int bucketIndex) {
         this.pos = pos;
         this.display = display;
         this.bucketIndex = bucketIndex;
      }
   }

   public static class Settings {
      public int radius = 6;
      public int durationTicks = 60;
      public int findSolidDown = 1;
      public int findSolidUp = 1;
      public float baseY = 0.01F;
      public float scale = 1.01F;
      public float spawnLift = 2.0F;
      public float viewRange = 64.0F;
      public boolean requireSturdyBelow = true;
      public float minJitterY = 0.03F;
      public float maxJitterY = 0.18F;
      public float horizJitter = 0.02F;
      public int updateEveryTicks = 3;
      public int interpMinTicks = 2;
      public int interpMaxTicks = 6;
      public int initSpawnsPerTick = 220;
      public BiPredicate<ServerLevel, BlockPos> popFilter = null;

      public static VanityRumbleManager.Settings defaults() {
         return new VanityRumbleManager.Settings();
      }

      public VanityRumbleManager.Settings copy() {
         VanityRumbleManager.Settings s = new VanityRumbleManager.Settings();
         s.radius = this.radius;
         s.durationTicks = this.durationTicks;
         s.findSolidDown = this.findSolidDown;
         s.findSolidUp = this.findSolidUp;
         s.baseY = this.baseY;
         s.scale = this.scale;
         s.spawnLift = this.spawnLift;
         s.viewRange = this.viewRange;
         s.requireSturdyBelow = this.requireSturdyBelow;
         s.minJitterY = this.minJitterY;
         s.maxJitterY = this.maxJitterY;
         s.horizJitter = this.horizJitter;
         s.updateEveryTicks = this.updateEveryTicks;
         s.interpMinTicks = this.interpMinTicks;
         s.interpMaxTicks = this.interpMaxTicks;
         s.initSpawnsPerTick = this.initSpawnsPerTick;
         s.popFilter = this.popFilter;
         return s;
      }

      public VanityRumbleManager.Settings radius(int v) {
         this.radius = v;
         return this;
      }

      public VanityRumbleManager.Settings durationTicks(int v) {
         this.durationTicks = v;
         return this;
      }

      public VanityRumbleManager.Settings findSolidRange(int down, int up) {
         this.findSolidDown = down;
         this.findSolidUp = up;
         return this;
      }

      public VanityRumbleManager.Settings transform(float baseY, float scale, float spawnLift) {
         this.baseY = baseY;
         this.scale = scale;
         this.spawnLift = spawnLift;
         return this;
      }

      public VanityRumbleManager.Settings viewRange(float v) {
         this.viewRange = v;
         return this;
      }

      public VanityRumbleManager.Settings requireSturdyBelow(boolean v) {
         this.requireSturdyBelow = v;
         return this;
      }

      public VanityRumbleManager.Settings jitterY(float min, float max) {
         this.minJitterY = min;
         this.maxJitterY = max;
         return this;
      }

      public VanityRumbleManager.Settings horizJitter(float v) {
         this.horizJitter = v;
         return this;
      }

      public VanityRumbleManager.Settings updateEveryTicks(int v) {
         this.updateEveryTicks = v;
         return this;
      }

      public VanityRumbleManager.Settings interpTicks(int min, int max) {
         this.interpMinTicks = min;
         this.interpMaxTicks = max;
         return this;
      }

      public VanityRumbleManager.Settings initSpawnsPerTick(int v) {
         this.initSpawnsPerTick = v;
         return this;
      }

      public VanityRumbleManager.Settings popFilter(BiPredicate<ServerLevel, BlockPos> f) {
         this.popFilter = f;
         return this;
      }
   }
}
