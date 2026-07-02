package net.mcreator.thedulling.system;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   bus = Bus.FORGE
)
public final class DullstoneRegrowth {
   private static final ResourceKey<Level> DIM_HEART = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("thedulling", "heart_of_the_dulling"));
   private static final int DELAY_MIN_T = 2400;
   private static final int DELAY_MAX_T = 3200;
   private static final int REQUEUE_T = 200;
   private static final int MAX_PER_TICK = 32;
   private static final int WHEEL_SIZE = 8192;
   private static final int WHEEL_MASK = 8191;

   @SubscribeEvent
   public static void onBlockBreak(BreakEvent e) {
      if (e.getLevel() instanceof ServerLevel level) {
         if (level.dimension() == DIM_HEART) {
            BlockState broken = e.getState();
            if (broken.is((Block)ThedullingModBlocks.DULLSTONE.get())) {
               DullstoneRegrowth.DullstoneRegrowthData data = DullstoneRegrowth.DullstoneRegrowthData.get(level);
               int delay = 2400 + level.random.nextInt(801);
               data.schedule(level, e.getPos(), delay);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent e) {
      if (e.phase == Phase.END) {
         if (e.level instanceof ServerLevel level) {
            if (level.dimension() == DIM_HEART) {
               DullstoneRegrowth.DullstoneRegrowthData data = DullstoneRegrowth.DullstoneRegrowthData.get(level);
               data.tick(level);
            }
         }
      }
   }

   static final class DullstoneRegrowthData extends SavedData {
      private final List<ArrayDeque<Long>> wheel;
      private final Set<Long> scheduled;
      private int cursor = 0;

      DullstoneRegrowthData() {
         this.wheel = new ArrayList<>(8192);

         for (int i = 0; i < 8192; i++) {
            this.wheel.add(new ArrayDeque<>());
         }

         this.scheduled = new HashSet<>();
      }

      DullstoneRegrowthData(CompoundTag tag) {
         this();
         this.cursor = Mth.clamp(tag.getInt("cursor"), 0, 8191);
         ListTag wheels = tag.getList("wheel", 9);
         int limit = Math.min(wheels.size(), 8192);

         for (int i = 0; i < limit; i++) {
            ListTag bucket = wheels.getList(i);
            ArrayDeque<Long> q = this.wheel.get(i);

            for (Tag t : bucket) {
               if (t instanceof LongTag lt) {
                  long pos = lt.getAsLong();
                  q.add(pos);
                  this.scheduled.add(pos);
               }
            }
         }
      }

      static DullstoneRegrowth.DullstoneRegrowthData get(ServerLevel level) {
         return (DullstoneRegrowth.DullstoneRegrowthData)level.getDataStorage()
            .computeIfAbsent(DullstoneRegrowth.DullstoneRegrowthData::new, DullstoneRegrowth.DullstoneRegrowthData::new, "thedulling_dullstone_regrowth");
      }

      void schedule(ServerLevel level, BlockPos pos, int delayTicks) {
         long lp = pos.asLong();
         if (this.scheduled.add(lp)) {
            long due = level.getGameTime() + (long)Math.max(1, delayTicks);
            int slot = (int)(due & 8191L);
            this.wheel.get(slot).add(lp);
            this.setDirty();
         }
      }

      void requeue(ServerLevel level, long lp, int delayTicks) {
         long due = level.getGameTime() + (long)Math.max(1, delayTicks);
         int slot = (int)(due & 8191L);
         this.wheel.get(slot).add(lp);
         this.scheduled.add(lp);
         this.setDirty();
      }

      void tick(ServerLevel level) {
         ArrayDeque<Long> q = this.wheel.get(this.cursor);
         if (q.isEmpty()) {
            this.advance();
         } else {
            int processed = 0;

            while (processed < 32 && !q.isEmpty()) {
               long lp = q.pollFirst();
               this.scheduled.remove(lp);
               processed++;
               BlockPos pos = BlockPos.of(lp);
               if (!level.isLoaded(pos)) {
                  this.requeue(level, lp, 200);
               } else {
                  BlockState current = level.getBlockState(pos);
                  if (current.isAir() || current.canBeReplaced()) {
                     BlockState restore = ((Block)ThedullingModBlocks.DULLSTONE.get()).defaultBlockState();
                     level.setBlock(pos, restore, 3);
                     level.sendParticles(
                        ParticleTypes.POOF, (double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0.01
                     );
                  }
               }
            }

            if (q.isEmpty()) {
               this.advance();
            }

            if (processed > 0) {
               this.setDirty();
            }
         }
      }

      private void advance() {
         this.cursor = this.cursor + 1 & 8191;
      }

      public CompoundTag save(CompoundTag tag) {
         tag.putInt("cursor", this.cursor);
         ListTag wheels = new ListTag();

         for (int i = 0; i < 8192; i++) {
            ArrayDeque<Long> q = this.wheel.get(i);
            ListTag bucket = new ListTag();

            for (Long lp : q) {
               bucket.add(LongTag.valueOf(lp));
            }

            wheels.add(bucket);
         }

         tag.put("wheel", wheels);
         return tag;
      }
   }
}
