package net.mcreator.thedulling;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.world.VanityRumbleManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class DullingSpawnEventManager {
   private static final ArrayDeque<DullingSpawnEventManager.SpawnEvent> PENDING = new ArrayDeque<>();
   private static final ArrayList<DullingSpawnEventManager.SpawnEvent> ACTIVE = new ArrayList<>();

   private DullingSpawnEventManager() {
   }

   public static void schedule(ServerLevel level, BlockPos center, int rumbleRadius, int rumbleDurationTicks, List<EntityType<? extends Mob>> toSpawn) {
      if (level != null && center != null && toSpawn != null && !toSpawn.isEmpty()) {
         BlockPos snapped = snapCenterToGround(level, center);
         PENDING.add(new DullingSpawnEventManager.SpawnEvent(level, snapped.immutable(), rumbleRadius, rumbleDurationTicks, new ArrayList<>(toSpawn)));
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         while (!PENDING.isEmpty()) {
            DullingSpawnEventManager.SpawnEvent next = PENDING.poll();
            if (next != null) {
               ACTIVE.add(next);
            }
         }

         ArrayList<DullingSpawnEventManager.SpawnEvent> finished = new ArrayList<>();

         for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            DullingSpawnEventManager.SpawnEvent se = ACTIVE.get(i);
            if (se != null && se.level != null) {
               if (!se.startedRumble) {
                  se.startedRumble = true;
                  VanityRumbleManager.Settings s = VanityRumbleManager.Settings.defaults()
                     .radius(se.rumbleRadius)
                     .durationTicks(se.rumbleDurationTicks)
                     .jitterY(0.03F, 0.16F)
                     .horizJitter(0.02F)
                     .updateEveryTicks(2)
                     .interpTicks(2, 6)
                     .initSpawnsPerTick(180);
                  VanityRumbleManager.start(se.level, se.center, s);
                  playQuakeSound(se.level, se.center);
                  se.startedAtGameTime = se.level.getGameTime();
               }

               long now = se.level.getGameTime();
               if (now >= se.startedAtGameTime + (long)se.rumbleDurationTicks) {
                  spawnGroup(se.level, se.center, se.rumbleRadius, se.toSpawn);
                  finished.add(se);
               }
            } else {
               finished.add(se);
            }
         }

         if (!finished.isEmpty()) {
            ACTIVE.removeAll(finished);
         }
      }
   }

   private static void playQuakeSound(ServerLevel level, BlockPos pos) {
      SoundEvent evt = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "quake"));
      if (evt != null) {
         level.playSound(null, pos, evt, SoundSource.HOSTILE, 1.0F, 0.9F + level.getRandom().nextFloat() * 0.2F);
      }
   }

   private static void spawnGroup(ServerLevel level, BlockPos center, int radius, List<EntityType<? extends Mob>> toSpawn) {
      RandomSource rand = level.getRandom();

      for (EntityType<? extends Mob> type : toSpawn) {
         Mob mob = (Mob)type.create(level);
         if (mob != null) {
            boolean spawned = false;

            for (int tries = 0; tries < 18 && !spawned; tries++) {
               int dx = rand.nextInt(radius * 2 + 1) - radius;
               int dz = rand.nextInt(radius * 2 + 1) - radius;
               BlockPos base = center.offset(dx, 0, dz);
               BlockPos spawnPos = findSpawnPosNear(level, base, 3, 3);
               if (spawnPos != null) {
                  mob.moveTo((double)spawnPos.getX() + 0.5, (double)spawnPos.getY(), (double)spawnPos.getZ() + 0.5, rand.nextFloat() * 360.0F, 0.0F);
                  if (level.noCollision(mob)) {
                     mob.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.EVENT, null, new CompoundTag());
                     level.addFreshEntity(mob);
                     spawned = true;
                  }
               }
            }
         }
      }
   }

   private static BlockPos snapCenterToGround(ServerLevel level, BlockPos start) {
      if (level != null && start != null) {
         BlockPos chk = new BlockPos(start.getX(), Mth.clamp(start.getY(), level.getMinBuildHeight(), level.getMaxBuildHeight() - 1), start.getZ());
         if (!level.hasChunkAt(chk)) {
            return start;
         } else {
            int x = start.getX();
            int z = start.getZ();
            int y = Mth.clamp(start.getY(), level.getMinBuildHeight() + 1, level.getMaxBuildHeight() - 2);
            int minY = level.getMinBuildHeight();

            for (int yy = y; yy >= minY; yy--) {
               BlockPos solidPos = new BlockPos(x, yy, z);
               BlockState st = level.getBlockState(solidPos);
               if (!st.isAir() && st.getFluidState().isEmpty() && !st.hasBlockEntity() && !st.getCollisionShape(level, solidPos).isEmpty()) {
                  BlockPos above = solidPos.above();
                  BlockState aboveSt = level.getBlockState(above);
                  if (aboveSt.getCollisionShape(level, above).isEmpty() && level.getFluidState(above).isEmpty()) {
                     return solidPos;
                  }
               }
            }

            return start;
         }
      } else {
         return start;
      }
   }

   private static BlockPos findSpawnPosNear(ServerLevel level, BlockPos base, int down, int up) {
      if (!level.hasChunkAt(base)) {
         return null;
      } else {
         int x = base.getX();
         int z = base.getZ();
         int y0 = base.getY();

         for (int d = 0; d <= Math.max(down, up); d++) {
            if (d <= up) {
               BlockPos pu = new BlockPos(x, y0 + d, z);
               BlockPos r = trySpawnOnTop(level, pu);
               if (r != null) {
                  return r;
               }
            }

            if (d <= down && d != 0) {
               BlockPos pd = new BlockPos(x, y0 - d, z);
               BlockPos r = trySpawnOnTop(level, pd);
               if (r != null) {
                  return r;
               }
            }
         }

         return null;
      }
   }

   private static BlockPos trySpawnOnTop(ServerLevel level, BlockPos solidPos) {
      if (!level.hasChunkAt(solidPos)) {
         return null;
      } else {
         BlockState st = level.getBlockState(solidPos);
         if (st.isAir()) {
            return null;
         } else if (!st.getFluidState().isEmpty()) {
            return null;
         } else if (st.hasBlockEntity()) {
            return null;
         } else {
            BlockPos above = solidPos.above();
            if (!level.hasChunkAt(above)) {
               return null;
            } else if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
               return null;
            } else {
               return !level.getFluidState(above).isEmpty() ? null : above;
            }
         }
      }
   }

   private static class SpawnEvent {
      final ServerLevel level;
      final BlockPos center;
      final int rumbleRadius;
      final int rumbleDurationTicks;
      final List<EntityType<? extends Mob>> toSpawn;
      boolean startedRumble = false;
      long startedAtGameTime = 0L;

      SpawnEvent(ServerLevel level, BlockPos center, int rumbleRadius, int rumbleDurationTicks, List<EntityType<? extends Mob>> toSpawn) {
         this.level = level;
         this.center = center;
         this.rumbleRadius = Math.max(0, rumbleRadius);
         this.rumbleDurationTicks = Math.max(1, rumbleDurationTicks);
         this.toSpawn = toSpawn;
      }
   }
}
