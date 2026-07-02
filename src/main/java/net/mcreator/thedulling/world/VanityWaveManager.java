package net.mcreator.thedulling.world;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber
public class VanityWaveManager {
   private static final ArrayDeque<VanityWaveManager.Wave> PENDING = new ArrayDeque<>();
   private static final ArrayList<VanityWaveManager.Wave> ACTIVE = new ArrayList<>();
   private static final ArrayDeque<VanityWaveManager.PopAnim> POP_PENDING = new ArrayDeque<>();
   private static final ArrayList<VanityWaveManager.PopAnim> POP_ACTIVE = new ArrayList<>();

   public static void start(LevelAccessor world, BlockPos origin) {
      start(world, origin, null);
   }

   public static void start(LevelAccessor world, BlockPos origin, VanityWaveManager.Settings settings) {
      if (world instanceof ServerLevel sl) {
         start(sl, origin, settings);
      }
   }

   public static void start(ServerLevel level, BlockPos origin, VanityWaveManager.Settings settings) {
      if (level != null && origin != null) {
         VanityWaveManager.Settings s = settings == null ? VanityWaveManager.Settings.defaults() : settings.copy();
         PENDING.add(new VanityWaveManager.Wave(level, origin.immutable(), s));
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         while (!PENDING.isEmpty()) {
            ACTIVE.add(PENDING.poll());
         }

         for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            VanityWaveManager.Wave w = ACTIVE.get(i);
            if (w.level == null) {
               ACTIVE.remove(i);
            } else {
               w.ageTicks++;
               int attempts = 0;
               int spawned = 0;
               int maxAttempts = Math.max(16, w.maxPopsPerTick * 4);

               while (w.nextEventIndex < w.events.size()) {
                  VanityWaveManager.WaveEvent waveEvent = w.events.get(w.nextEventIndex);
                  if (waveEvent.delayTicks > w.ageTicks || attempts >= maxAttempts || spawned >= w.maxPopsPerTick) {
                     break;
                  }

                  w.nextEventIndex++;
                  attempts++;
                  if (tryPopEvent(w, waveEvent)) {
                     spawned++;
                  }
               }

               if (w.nextEventIndex >= w.events.size()) {
                  ACTIVE.remove(i);
               }
            }
         }

         while (!POP_PENDING.isEmpty()) {
            POP_ACTIVE.add(POP_PENDING.poll());
         }

         for (int ix = POP_ACTIVE.size() - 1; ix >= 0; ix--) {
            VanityWaveManager.PopAnim p = POP_ACTIVE.get(ix);
            if (p.display != null && !p.display.isRemoved()) {
               p.age++;
               if (!p.startedUp && p.age >= p.startDelayTicks) {
                  p.startedUp = true;
                  applyDisplayTransform(p.display, p.upTransformTag, p.upTicks);
               }

               if (p.startedUp && !p.startedDown && p.age >= p.startDelayTicks + p.upTicks + p.peakHoldTicks) {
                  p.startedDown = true;
                  applyDisplayTransform(p.display, p.baseTransformTag, p.downTicks);
               }

               int doneAt = p.startDelayTicks + p.upTicks + p.peakHoldTicks + p.downTicks + 2;
               if (p.age >= doneAt) {
                  p.display.discard();
                  POP_ACTIVE.remove(ix);
               }
            } else {
               POP_ACTIVE.remove(ix);
            }
         }
      }
   }

   private static List<VanityWaveManager.WaveEvent> buildWaveEvents(ServerLevel level, BlockPos origin, VanityWaveManager.Settings s) {
      ArrayList<VanityWaveManager.WaveEvent> events = new ArrayList<>();
      LongOpenHashSet scheduled = new LongOpenHashSet();
      int radius = Math.max(0, s.maxRing);
      int horizontalLimit = Mth.ceil((float)radius + s.sphereFeather);

      for (int dx = -horizontalLimit; dx <= horizontalLimit; dx++) {
         for (int dz = -horizontalLimit; dz <= horizontalLimit; dz++) {
            if (s.includeOrigin || dx != 0 || dz != 0) {
               double horizontalDistance = Math.sqrt((double)(dx * dx + dz * dz));
               if (!(horizontalDistance > (double)((float)radius + s.sphereFeather))) {
                  BlockPos base = new BlockPos(origin.getX() + dx, origin.getY(), origin.getZ() + dz);
                  BlockPos popPos = findSolidNearY(level, origin, base, s);
                  if (popPos != null && scheduled.add(popPos.asLong())) {
                     double dy = (double)(popPos.getY() - origin.getY());
                     double trueDistance = Math.sqrt((double)(dx * dx) + dy * dy + (double)(dz * dz));
                     if (!(trueDistance > (double)((float)radius + s.sphereFeather))) {
                        int delay = computeDelayTicks(dx, dz, trueDistance, s);
                        events.add(new VanityWaveManager.WaveEvent(popPos.immutable(), delay, trueDistance));
                     }
                  }
               }
            }
         }
      }

      events.sort((a, b) -> {
         if (a.delayTicks != b.delayTicks) {
            return Integer.compare(a.delayTicks, b.delayTicks);
         } else {
            int d = Double.compare(a.distanceFromOrigin, b.distanceFromOrigin);
            if (d != 0) {
               return d;
            } else if (a.pos.getX() != b.pos.getX()) {
               return Integer.compare(a.pos.getX(), b.pos.getX());
            } else {
               return a.pos.getZ() != b.pos.getZ() ? Integer.compare(a.pos.getZ(), b.pos.getZ()) : Integer.compare(a.pos.getY(), b.pos.getY());
            }
         }
      });
      return events;
   }

   private static int computeDelayTicks(int dx, int dz, double distance, VanityWaveManager.Settings s) {
      double distanceDelay = distance * Math.max(0.0, (double)s.stepTicks);
      double polePhase = cardinalToDiagonalPhase(dx, dz);
      double poleDelay = polePhase * (double)Math.max(0, s.poleToDiagonalDelayTicks);
      return Math.max(0, Mth.floor(distanceDelay + poleDelay));
   }

   private static double cardinalToDiagonalPhase(int dx, int dz) {
      int ax = Math.abs(dx);
      int az = Math.abs(dz);
      int max = Math.max(ax, az);
      if (max <= 0) {
         return 0.0;
      } else {
         int min = Math.min(ax, az);
         return Mth.clamp((double)min / (double)max, 0.0, 1.0);
      }
   }

   private static BlockPos findSolidNearY(ServerLevel level, BlockPos origin, BlockPos base, VanityWaveManager.Settings s) {
      if (!level.hasChunkAt(base)) {
         return null;
      } else {
         int maxOffset = Math.max(Math.max(0, s.findSolidDown), Math.max(0, s.findSolidUp));
         if (isValidPopPosition(level, origin, base, s)) {
            return base;
         } else {
            for (int d = 1; d <= maxOffset; d++) {
               if (d <= s.findSolidUp) {
                  BlockPos up = base.above(d);
                  if (isValidPopPosition(level, origin, up, s)) {
                     return up;
                  }
               }

               if (d <= s.findSolidDown) {
                  BlockPos down = base.below(d);
                  if (isValidPopPosition(level, origin, down, s)) {
                     return down;
                  }
               }
            }

            return null;
         }
      }
   }

   private static boolean isValidPopPosition(ServerLevel level, BlockPos origin, BlockPos pos, VanityWaveManager.Settings s) {
      if (pos != null && level.hasChunkAt(pos)) {
         if (s.sphericalTerrainFollow) {
            double dx = (double)(pos.getX() - origin.getX());
            double dy = (double)(pos.getY() - origin.getY());
            double dz = (double)(pos.getZ() - origin.getZ());
            double distSq = dx * dx + dy * dy + dz * dz;
            double maxDist = (double)((float)s.maxRing + s.sphereFeather);
            if (distSq > maxDist * maxDist) {
               return false;
            }
         }

         BlockState st = level.getBlockState(pos);
         if (!isSolidCandidate(level, pos, st)) {
            return false;
         } else {
            return !canPop(level, pos, st, s.requireSturdyBelow, s.requireClearAbove) ? false : s.popFilter == null || s.popFilter.test(level, pos);
         }
      } else {
         return false;
      }
   }

   private static boolean isSolidCandidate(ServerLevel level, BlockPos pos, BlockState st) {
      if (st.isAir()) {
         return false;
      } else {
         return !st.getFluidState().isEmpty() ? false : !st.hasBlockEntity();
      }
   }

   private static boolean canPop(ServerLevel level, BlockPos pos, BlockState st, boolean requireSturdyBelow, boolean requireClearAbove) {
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

         if (requireClearAbove) {
            BlockPos abovePos = pos.above();
            if (!level.hasChunkAt(abovePos)) {
               return false;
            }

            BlockState above = level.getBlockState(abovePos);
            if (!above.getFluidState().isEmpty()) {
               return false;
            }

            if (!above.getCollisionShape(level, abovePos).isEmpty()) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static boolean tryPopEvent(VanityWaveManager.Wave w, VanityWaveManager.WaveEvent waveEvent) {
      if (waveEvent != null && waveEvent.pos != null) {
         ServerLevel level = w.level;
         BlockPos pos = waveEvent.pos;
         if (!level.hasChunkAt(pos)) {
            return false;
         } else {
            BlockState state = level.getBlockState(pos);
            if (!isSolidCandidate(level, pos, state)) {
               return false;
            } else if (!canPop(level, pos, state, w.requireSturdyBelow, w.requireClearAbove)) {
               return false;
            } else if (w.popFilter != null && !w.popFilter.test(level, pos)) {
               return false;
            } else if (!w.popped.add(pos.asLong())) {
               return false;
            } else {
               double upVel = w.baseUpVel - w.upVelFalloffPerRing * Math.max(0.0, waveEvent.distanceFromOrigin - 1.0);
               upVel = Mth.clamp(upVel, w.minUpVel, w.maxUpVel);
               popBlockVisual(level, pos, state, w, waveEvent.distanceFromOrigin, upVel);
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static void popBlockVisual(ServerLevel level, BlockPos pos, BlockState state, VanityWaveManager.Wave w, double distanceFromOrigin, double upVel) {
      if (!state.isAir()) {
         if (state.getFluidState().isEmpty()) {
            if (!state.hasBlockEntity()) {
               float baseY = w.baseY;
               float scale = w.scale;
               float height;
               if (w.popHeight >= 0.0F) {
                  height = w.popHeight;
               } else {
                  height = (float)Mth.clamp(upVel * (double)w.heightFromVelMul, (double)w.minHeight, (double)w.maxHeight);
               }

               height -= (float)(Math.max(0.0, distanceFromOrigin) * (double)w.heightFalloffPerBlock);
               height = Mth.clamp(height, w.minHeight, w.maxHeight);
               float spawnLift = w.spawnLift;
               CompoundTag baseTransform = makeTransformTag(-0.5F, baseY - spawnLift, -0.5F, scale, scale, scale);
               CompoundTag upTransform = makeTransformTag(-0.5F, baseY + height - spawnLift, -0.5F, scale, scale, scale);
               CompoundTag entityTag = new CompoundTag();
               entityTag.putString("id", "minecraft:block_display");
               entityTag.put("block_state", NbtUtils.writeBlockState(state));
               entityTag.put("transformation", baseTransform);
               entityTag.putInt("interpolation_duration", 0);
               entityTag.putInt("start_interpolation", 0);
               entityTag.putFloat("view_range", w.viewRange);
               entityTag.putFloat("shadow_radius", 0.0F);
               entityTag.putFloat("shadow_strength", 0.0F);
               if (EntityType.loadEntityRecursive(entityTag, level, ent -> {
                  ent.moveTo((double)pos.getX() + 0.5, (double)((float)pos.getY() + spawnLift), (double)pos.getZ() + 0.5, 0.0F, 0.0F);
                  return ent;
               }) instanceof BlockDisplay bd) {
                  level.addFreshEntity(bd);
                  POP_PENDING.add(
                     new VanityWaveManager.PopAnim(bd, baseTransform, upTransform, w.animStartDelayTicks, w.animUpTicks, w.animPeakHoldTicks, w.animDownTicks)
                  );
               }
            }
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

   private static class PopAnim {
      final BlockDisplay display;
      final CompoundTag baseTransformTag;
      final CompoundTag upTransformTag;
      final int startDelayTicks;
      final int upTicks;
      final int peakHoldTicks;
      final int downTicks;
      int age = 0;
      boolean startedUp = false;
      boolean startedDown = false;

      PopAnim(
         BlockDisplay display, CompoundTag baseTransformTag, CompoundTag upTransformTag, int startDelayTicks, int upTicks, int peakHoldTicks, int downTicks
      ) {
         this.display = display;
         this.baseTransformTag = baseTransformTag;
         this.upTransformTag = upTransformTag;
         this.startDelayTicks = startDelayTicks;
         this.upTicks = upTicks;
         this.peakHoldTicks = peakHoldTicks;
         this.downTicks = downTicks;
      }
   }

   public static class Settings {
      public int maxRing = 3;
      public int stepTicks = 2;
      public int poleToDiagonalDelayTicks = 2;
      public int maxPopsPerTick = 128;
      public int findSolidDown = 2;
      public int findSolidUp = 2;
      public float sphereFeather = 0.75F;
      public boolean sphericalTerrainFollow = true;
      public boolean includeOrigin = false;
      public double baseUpVel = 0.8;
      public double upVelFalloffPerRing = 0.03;
      public double minUpVel = 0.36;
      public double maxUpVel = 1.4;
      public float popHeight = -1.0F;
      public float heightFromVelMul = 1.35F;
      public float minHeight = 0.18F;
      public float maxHeight = 0.85F;
      public float heightFalloffPerBlock = 0.06F;
      public float baseY = 0.01F;
      public float scale = 1.01F;
      public float spawnLift = 2.0F;
      public float viewRange = 64.0F;
      public boolean requireSturdyBelow = true;
      public boolean requireClearAbove = true;
      public int animStartDelayTicks = 1;
      public int animUpTicks = 3;
      public int animPeakHoldTicks = 1;
      public int animDownTicks = 5;
      public BiPredicate<ServerLevel, BlockPos> popFilter = null;

      public static VanityWaveManager.Settings defaults() {
         return new VanityWaveManager.Settings();
      }

      public VanityWaveManager.Settings copy() {
         VanityWaveManager.Settings s = new VanityWaveManager.Settings();
         s.maxRing = this.maxRing;
         s.stepTicks = this.stepTicks;
         s.poleToDiagonalDelayTicks = this.poleToDiagonalDelayTicks;
         s.maxPopsPerTick = this.maxPopsPerTick;
         s.findSolidDown = this.findSolidDown;
         s.findSolidUp = this.findSolidUp;
         s.sphereFeather = this.sphereFeather;
         s.sphericalTerrainFollow = this.sphericalTerrainFollow;
         s.includeOrigin = this.includeOrigin;
         s.baseUpVel = this.baseUpVel;
         s.upVelFalloffPerRing = this.upVelFalloffPerRing;
         s.minUpVel = this.minUpVel;
         s.maxUpVel = this.maxUpVel;
         s.popHeight = this.popHeight;
         s.heightFromVelMul = this.heightFromVelMul;
         s.minHeight = this.minHeight;
         s.maxHeight = this.maxHeight;
         s.heightFalloffPerBlock = this.heightFalloffPerBlock;
         s.baseY = this.baseY;
         s.scale = this.scale;
         s.spawnLift = this.spawnLift;
         s.viewRange = this.viewRange;
         s.requireSturdyBelow = this.requireSturdyBelow;
         s.requireClearAbove = this.requireClearAbove;
         s.animStartDelayTicks = this.animStartDelayTicks;
         s.animUpTicks = this.animUpTicks;
         s.animPeakHoldTicks = this.animPeakHoldTicks;
         s.animDownTicks = this.animDownTicks;
         s.popFilter = this.popFilter;
         return s;
      }

      public VanityWaveManager.Settings maxRing(int v) {
         this.maxRing = v;
         return this;
      }

      public VanityWaveManager.Settings stepTicks(int v) {
         this.stepTicks = v;
         return this;
      }

      public VanityWaveManager.Settings poleToDiagonalDelayTicks(int v) {
         this.poleToDiagonalDelayTicks = v;
         return this;
      }

      public VanityWaveManager.Settings maxPopsPerTick(int v) {
         this.maxPopsPerTick = Math.max(1, v);
         return this;
      }

      public VanityWaveManager.Settings findSolidRange(int down, int up) {
         this.findSolidDown = Math.max(0, down);
         this.findSolidUp = Math.max(0, up);
         return this;
      }

      public VanityWaveManager.Settings sphereFeather(float v) {
         this.sphereFeather = Math.max(0.0F, v);
         return this;
      }

      public VanityWaveManager.Settings sphericalTerrainFollow(boolean v) {
         this.sphericalTerrainFollow = v;
         return this;
      }

      public VanityWaveManager.Settings includeOrigin(boolean v) {
         this.includeOrigin = v;
         return this;
      }

      public VanityWaveManager.Settings baseUpVel(double v) {
         this.baseUpVel = v;
         return this;
      }

      public VanityWaveManager.Settings upVelFalloffPerRing(double v) {
         this.upVelFalloffPerRing = v;
         return this;
      }

      public VanityWaveManager.Settings upVelClamp(double min, double max) {
         this.minUpVel = min;
         this.maxUpVel = max;
         return this;
      }

      public VanityWaveManager.Settings popHeight(float v) {
         this.popHeight = v;
         return this;
      }

      public VanityWaveManager.Settings heightFromVel(float mul, float minH, float maxH) {
         this.heightFromVelMul = mul;
         this.minHeight = minH;
         this.maxHeight = maxH;
         return this;
      }

      public VanityWaveManager.Settings heightFalloffPerBlock(float v) {
         this.heightFalloffPerBlock = Math.max(0.0F, v);
         return this;
      }

      public VanityWaveManager.Settings transform(float baseY, float scale, float spawnLift) {
         this.baseY = baseY;
         this.scale = scale;
         this.spawnLift = spawnLift;
         return this;
      }

      public VanityWaveManager.Settings viewRange(float v) {
         this.viewRange = v;
         return this;
      }

      public VanityWaveManager.Settings requireSturdyBelow(boolean v) {
         this.requireSturdyBelow = v;
         return this;
      }

      public VanityWaveManager.Settings requireClearAbove(boolean v) {
         this.requireClearAbove = v;
         return this;
      }

      public VanityWaveManager.Settings anim(int startDelay, int upTicks, int peakHold, int downTicks) {
         this.animStartDelayTicks = startDelay;
         this.animUpTicks = upTicks;
         this.animPeakHoldTicks = peakHold;
         this.animDownTicks = downTicks;
         return this;
      }

      public VanityWaveManager.Settings popFilter(BiPredicate<ServerLevel, BlockPos> f) {
         this.popFilter = f;
         return this;
      }
   }

   private static class Wave {
      final ServerLevel level;
      final BlockPos origin;
      final List<VanityWaveManager.WaveEvent> events;
      final int maxRing;
      final int stepTicks;
      final int poleToDiagonalDelayTicks;
      final int maxPopsPerTick;
      final int findSolidDown;
      final int findSolidUp;
      final float sphereFeather;
      final boolean sphericalTerrainFollow;
      final boolean includeOrigin;
      final double baseUpVel;
      final double upVelFalloffPerRing;
      final double minUpVel;
      final double maxUpVel;
      final float popHeight;
      final float heightFromVelMul;
      final float minHeight;
      final float maxHeight;
      final float heightFalloffPerBlock;
      final float baseY;
      final float scale;
      final float spawnLift;
      final float viewRange;
      final boolean requireSturdyBelow;
      final boolean requireClearAbove;
      final int animStartDelayTicks;
      final int animUpTicks;
      final int animPeakHoldTicks;
      final int animDownTicks;
      final BiPredicate<ServerLevel, BlockPos> popFilter;
      int ageTicks = 0;
      int nextEventIndex = 0;
      final LongOpenHashSet popped = new LongOpenHashSet();

      Wave(ServerLevel level, BlockPos origin, VanityWaveManager.Settings s) {
         this.level = level;
         this.origin = origin;
         this.maxRing = s.maxRing;
         this.stepTicks = s.stepTicks;
         this.poleToDiagonalDelayTicks = s.poleToDiagonalDelayTicks;
         this.maxPopsPerTick = s.maxPopsPerTick;
         this.findSolidDown = s.findSolidDown;
         this.findSolidUp = s.findSolidUp;
         this.sphereFeather = s.sphereFeather;
         this.sphericalTerrainFollow = s.sphericalTerrainFollow;
         this.includeOrigin = s.includeOrigin;
         this.baseUpVel = s.baseUpVel;
         this.upVelFalloffPerRing = s.upVelFalloffPerRing;
         this.minUpVel = s.minUpVel;
         this.maxUpVel = s.maxUpVel;
         this.popHeight = s.popHeight;
         this.heightFromVelMul = s.heightFromVelMul;
         this.minHeight = s.minHeight;
         this.maxHeight = s.maxHeight;
         this.heightFalloffPerBlock = s.heightFalloffPerBlock;
         this.baseY = s.baseY;
         this.scale = s.scale;
         this.spawnLift = s.spawnLift;
         this.viewRange = s.viewRange;
         this.requireSturdyBelow = s.requireSturdyBelow;
         this.requireClearAbove = s.requireClearAbove;
         this.animStartDelayTicks = s.animStartDelayTicks;
         this.animUpTicks = s.animUpTicks;
         this.animPeakHoldTicks = s.animPeakHoldTicks;
         this.animDownTicks = s.animDownTicks;
         this.popFilter = s.popFilter;
         this.events = VanityWaveManager.buildWaveEvents(level, origin, s);
      }
   }

   private static class WaveEvent {
      final BlockPos pos;
      final int delayTicks;
      final double distanceFromOrigin;

      WaveEvent(BlockPos pos, int delayTicks, double distanceFromOrigin) {
         this.pos = pos;
         this.delayTicks = delayTicks;
         this.distanceFromOrigin = distanceFromOrigin;
      }
   }
}
