package net.mcreator.thedulling.world;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber
public class RodOfEarthWaveManager {
   private static final ArrayDeque<RodOfEarthWaveManager.Wave> PENDING = new ArrayDeque<>();
   private static final ArrayList<RodOfEarthWaveManager.Wave> ACTIVE = new ArrayList<>();
   private static final ArrayDeque<RodOfEarthWaveManager.PopAnim> POP_PENDING = new ArrayDeque<>();
   private static final ArrayList<RodOfEarthWaveManager.PopAnim> POP_ACTIVE = new ArrayList<>();

   public static void start(ServerLevel level, ServerPlayer player, BlockPos origin) {
      PENDING.add(new RodOfEarthWaveManager.Wave(level, player.getUUID(), origin.immutable(), 3));
   }

   public static void startMountains(ServerLevel level, ServerPlayer player, BlockPos origin) {
      PENDING.add(new RodOfEarthWaveManager.Wave(level, player.getUUID(), origin.immutable(), 6));
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         while (!PENDING.isEmpty()) {
            ACTIVE.add(PENDING.poll());
         }

         for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            RodOfEarthWaveManager.Wave w = ACTIVE.get(i);
            if (w.level == null) {
               ACTIVE.remove(i);
            } else if (--w.ticksUntilNextRing <= 0) {
               w.ticksUntilNextRing = 1;
               w.ring++;
               if (w.ring > w.maxRing) {
                  ACTIVE.remove(i);
               } else {
                  ServerPlayer player = w.level.getServer().getPlayerList().getPlayer(w.owner);
                  if (player == null) {
                     ACTIVE.remove(i);
                  } else {
                     List<BlockPos> ringPositions = squareRing(w.origin, w.ring);
                     double upVel = Mth.clamp(0.35, 0.18, 0.7);

                     for (BlockPos p : ringPositions) {
                        if (!p.equals(w.origin)) {
                           BlockPos popPos = findSolidNearY(w.level, p, 1, 1);
                           if (popPos != null && canPop(w.level, popPos) && w.popped.add(popPos.asLong())) {
                              popBlockVisual(w.level, popPos, upVel);
                           }
                        }
                     }

                     hitEntitiesOnRing(w, player);
                  }
               }
            }
         }

         while (!POP_PENDING.isEmpty()) {
            POP_ACTIVE.add(POP_PENDING.poll());
         }

         for (int ix = POP_ACTIVE.size() - 1; ix >= 0; ix--) {
            RodOfEarthWaveManager.PopAnim px = POP_ACTIVE.get(ix);
            if (px.display != null && !px.display.isRemoved()) {
               px.age++;
               if (!px.startedUp && px.age >= px.startDelayTicks) {
                  px.startedUp = true;
                  applyDisplayTransform(px.display, px.upTransformTag, px.upTicks);
               }

               if (px.startedUp && !px.startedDown && px.age >= px.startDelayTicks + px.upTicks + px.peakHoldTicks) {
                  px.startedDown = true;
                  applyDisplayTransform(px.display, px.baseTransformTag, px.downTicks);
               }

               int doneAt = px.startDelayTicks + px.upTicks + px.peakHoldTicks + px.downTicks + 2;
               if (px.age >= doneAt) {
                  px.display.discard();
                  POP_ACTIVE.remove(ix);
               }
            } else {
               POP_ACTIVE.remove(ix);
            }
         }
      }
   }

   private static void hitEntitiesOnRing(RodOfEarthWaveManager.Wave w, Player player) {
      AABB box = new AABB(w.origin).inflate((double)w.ring + 1.5, 2.0, (double)w.ring + 1.5);
      List<LivingEntity> entities = w.level
         .getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != player && !(e instanceof Player) && !e.isAlliedTo(player));
      double ox = (double)w.origin.getX() + 0.5;
      double oz = (double)w.origin.getZ() + 0.5;

      for (LivingEntity le : entities) {
         int id = le.getId();
         if (!w.hitEntityIds.contains(id)) {
            double dx = le.getX() - ox;
            double dz = le.getZ() - oz;
            double cheb = Math.max(Math.abs(dx), Math.abs(dz));
            if (cheb <= (double)w.ring + 0.6 && cheb > (double)w.ring - 0.6) {
               w.hitEntityIds.add(id);
               DamageSource src = w.level.damageSources().playerAttack(player);
               le.hurt(src, 10.0F);
               double kx = player.getX() - le.getX();
               double kz = player.getZ() - le.getZ();
               double len = Math.sqrt(kx * kx + kz * kz);
               if (len < 1.0E-4) {
                  len = 1.0;
               }

               le.knockback(2.35, kx / len, kz / len);
            }
         }
      }
   }

   private static List<BlockPos> squareRing(BlockPos origin, int r) {
      List<BlockPos> out = new ArrayList<>();
      int y = origin.getY();

      for (int dx = -r; dx <= r; dx++) {
         out.add(new BlockPos(origin.getX() + dx, y, origin.getZ() - r));
         out.add(new BlockPos(origin.getX() + dx, y, origin.getZ() + r));
      }

      for (int dz = -r + 1; dz <= r - 1; dz++) {
         out.add(new BlockPos(origin.getX() - r, y, origin.getZ() + dz));
         out.add(new BlockPos(origin.getX() + r, y, origin.getZ() + dz));
      }

      return out;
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

   private static void popBlockVisual(ServerLevel level, BlockPos pos, double upVel) {
      BlockState state = level.getBlockState(pos);
      if (!state.isAir()) {
         if (state.getFluidState().isEmpty()) {
            if (!state.hasBlockEntity()) {
               float baseY = 0.01F;
               float scale = 1.01F;
               float height = (float)Mth.clamp(upVel * 1.25, 0.25, 0.75);
               float spawnLift = 2.0F;
               CompoundTag baseTransform = makeTransformTag(-0.5F, baseY - 2.0F, -0.5F, scale, scale, scale);
               CompoundTag upTransform = makeTransformTag(-0.5F, baseY + height - 2.0F, -0.5F, scale, scale, scale);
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
                  ent.moveTo((double)pos.getX() + 0.5, (double)((float)pos.getY() + 2.0F), (double)pos.getZ() + 0.5, 0.0F, 0.0F);
                  return ent;
               }) instanceof BlockDisplay bd) {
                  level.addFreshEntity(bd);
                  POP_PENDING.add(new RodOfEarthWaveManager.PopAnim(bd, baseTransform, upTransform, 1, 3, 1, 5));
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

   private static class Wave {
      final ServerLevel level;
      final UUID owner;
      final BlockPos origin;
      final int maxRing;
      final int stepTicks = 1;
      final double baseUpVel = 0.35;
      int ring = 0;
      int ticksUntilNextRing = 0;
      final HashSet<Integer> hitEntityIds = new HashSet<>();
      final LongOpenHashSet popped = new LongOpenHashSet();

      Wave(ServerLevel level, UUID owner, BlockPos origin, int maxRing) {
         this.level = level;
         this.owner = owner;
         this.origin = origin;
         this.maxRing = maxRing;
      }
   }
}
