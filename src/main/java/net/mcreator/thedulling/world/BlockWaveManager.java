package net.mcreator.thedulling.world;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber
public class BlockWaveManager {
   private static final ArrayDeque<BlockWaveManager.BlockWave> PENDING = new ArrayDeque<>();
   private static final ArrayList<BlockWaveManager.BlockWave> ACTIVE = new ArrayList<>();
   private static final ArrayDeque<BlockWaveManager.PopAnim> POP_PENDING = new ArrayDeque<>();
   private static final ArrayList<BlockWaveManager.PopAnim> POP_ACTIVE = new ArrayList<>();

   public static void startWave(
      ServerLevel level, BlockPos origin, int maxRadius, int stepTicks, double baseUpVel, double upFalloff, int ySearchDown, int ySearchUp
   ) {
      if (maxRadius > 0) {
         if (stepTicks <= 0) {
            stepTicks = 1;
         }

         PENDING.add(new BlockWaveManager.BlockWave(level, origin.immutable(), maxRadius, stepTicks, baseUpVel, upFalloff, ySearchDown, ySearchUp));
      }
   }

   public static void startWave(ServerLevel level, BlockPos origin, int maxRadius) {
      startWave(level, origin, maxRadius, 1, 0.4, 0.02, 2, 2);
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            while (!PENDING.isEmpty()) {
               ACTIVE.add(PENDING.poll());
            }

            for (int i = ACTIVE.size() - 1; i >= 0; i--) {
               BlockWaveManager.BlockWave wave = ACTIVE.get(i);
               if (wave.level == null || wave.level.getServer() != server) {
                  ACTIVE.remove(i);
               } else if (--wave.ticksUntilNextRing <= 0) {
                  wave.ticksUntilNextRing = wave.stepTicks;
                  wave.radius++;
                  if (wave.radius > wave.maxRadius) {
                     ACTIVE.remove(i);
                  } else {
                     spawnRing(wave);
                  }
               }
            }

            while (!POP_PENDING.isEmpty()) {
               POP_ACTIVE.add(POP_PENDING.poll());
            }

            for (int ix = POP_ACTIVE.size() - 1; ix >= 0; ix--) {
               BlockWaveManager.PopAnim p = POP_ACTIVE.get(ix);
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
   }

   private static void spawnRing(BlockWaveManager.BlockWave wave) {
      ServerLevel level = wave.level;
      int r = wave.radius;
      double vy = wave.baseUpVel + (double)(wave.maxRadius - r) * wave.upFalloff;
      vy = Mth.clamp(vy, 0.18, 0.7);

      for (BlockPos baseXZ : ringPositions(wave.origin, r)) {
         BlockPos popPos = findSolidNearY(level, baseXZ, wave.ySearchDown, wave.ySearchUp);
         if (popPos != null && canPop(level, popPos) && wave.popped.add(popPos.asLong())) {
            popBlock(level, popPos, vy);
         }
      }
   }

   private static List<BlockPos> ringPositions(BlockPos origin, int radius) {
      if (radius <= 0) {
         List<BlockPos> one = new ArrayList<>(1);
         one.add(origin);
         return one;
      } else {
         int samples = Math.max(12, (int)Math.ceil((Math.PI * 2) * (double)radius * 1.25));
         LongOpenHashSet set = new LongOpenHashSet(samples * 2);

         for (int i = 0; i < samples; i++) {
            double ang = (Math.PI * 2) * ((double)i / (double)samples);
            int dx = (int)Math.round(Math.cos(ang) * (double)radius);
            int dz = (int)Math.round(Math.sin(ang) * (double)radius);
            BlockPos p = origin.offset(dx, 0, dz);
            set.add(p.asLong());
         }

         List<BlockPos> out = new ArrayList<>(set.size());
         LongIterator it = set.iterator();

         while (it.hasNext()) {
            out.add(BlockPos.of(it.nextLong()));
         }

         return out;
      }
   }

   private static BlockPos findSolidNearY(ServerLevel level, BlockPos base, int down, int up) {
      if (!level.hasChunkAt(base)) {
         return null;
      } else {
         int y0 = base.getY();
         BlockPos p0 = new BlockPos(base.getX(), y0, base.getZ());
         if (isSolidCandidate(level, p0)) {
            return p0;
         } else {
            int max = Math.max(down, up);

            for (int d = 1; d <= max; d++) {
               if (d <= up) {
                  BlockPos pu = new BlockPos(base.getX(), y0 + d, base.getZ());
                  if (level.hasChunkAt(pu) && isSolidCandidate(level, pu)) {
                     return pu;
                  }
               }

               if (d <= down) {
                  BlockPos pd = new BlockPos(base.getX(), y0 - d, base.getZ());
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

   private static boolean canPop(ServerLevel level, BlockPos pos) {
      BlockState st = level.getBlockState(pos);
      if (st.getDestroySpeed(level, pos) < 0.0F) {
         return false;
      } else if (!st.is(Blocks.BEDROCK) && !st.is(Blocks.BARRIER) && !st.is(Blocks.END_PORTAL_FRAME)) {
         BlockPos belowPos = pos.below();
         if (!level.hasChunkAt(belowPos)) {
            return false;
         } else {
            BlockState below = level.getBlockState(belowPos);
            return below.isAir() ? false : below.isFaceSturdy(level, belowPos, Direction.UP);
         }
      } else {
         return false;
      }
   }

   private static void popBlock(ServerLevel level, BlockPos pos, double upVel) {
      BlockState state = level.getBlockState(pos);
      if (!state.isAir()) {
         if (state.getFluidState().isEmpty()) {
            if (!state.hasBlockEntity()) {
               float baseY = 0.01F;
               float scale = 1.01F;
               float height = (float)Mth.clamp(upVel * 1.25, 0.25, 0.75);
               CompoundTag baseTransform = makeTransformTag(-0.5F, baseY, -0.5F, scale, scale, scale);
               CompoundTag upTransform = makeTransformTag(-0.5F, baseY + height, -0.5F, scale, scale, scale);
               CompoundTag entityTag = new CompoundTag();
               entityTag.putString("id", "minecraft:block_display");
               entityTag.put("block_state", NbtUtils.writeBlockState(state));
               entityTag.put("transformation", baseTransform);
               entityTag.putInt("interpolation_duration", 0);
               entityTag.putInt("start_interpolation", 0);
               entityTag.putFloat("view_range", 64.0F);
               entityTag.putFloat("shadow_radius", 0.0F);
               entityTag.putFloat("shadow_strength", 0.0F);
               if (EntityType.loadEntityRecursive(entityTag, level, ent -> {
                  ent.moveTo((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, 0.0F, 0.0F);
                  return ent;
               }) instanceof BlockDisplay bd) {
                  level.addFreshEntity(bd);
                  POP_PENDING.add(new BlockWaveManager.PopAnim(bd, baseTransform, upTransform, 1, 3, 1, 5));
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

   private static class BlockWave {
      final LongOpenHashSet popped = new LongOpenHashSet();
      final ServerLevel level;
      final BlockPos origin;
      final int maxRadius;
      final int stepTicks;
      final double baseUpVel;
      final double upFalloff;
      final int ySearchDown;
      final int ySearchUp;
      int radius = 0;
      int ticksUntilNextRing = 0;

      BlockWave(ServerLevel level, BlockPos origin, int maxRadius, int stepTicks, double baseUpVel, double upFalloff, int ySearchDown, int ySearchUp) {
         this.level = level;
         this.origin = origin;
         this.maxRadius = maxRadius;
         this.stepTicks = stepTicks;
         this.baseUpVel = baseUpVel;
         this.upFalloff = upFalloff;
         this.ySearchDown = ySearchDown;
         this.ySearchUp = ySearchUp;
      }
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
}
