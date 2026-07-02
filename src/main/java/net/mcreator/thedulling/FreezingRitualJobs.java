package net.mcreator.thedulling;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class FreezingRitualJobs {
   private static final int BLOCKS_PER_TICK = 2500;
   private static final List<FreezingRitualJobs.Job> JOBS = new LinkedList<>();

   private FreezingRitualJobs() {
   }

   public static void start(ServerLevel level, BlockPos center, int radius) {
      radius = Math.max(1, radius);

      for (FreezingRitualJobs.Job j : JOBS) {
         if (j.dimension == level.dimension() && j.center.equals(center) && j.radius == radius) {
            return;
         }
      }

      JOBS.add(new FreezingRitualJobs.Job(level, center, radius));
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         if (!JOBS.isEmpty()) {
            MinecraftServer server = event.getServer();
            if (server != null) {
               Iterator<FreezingRitualJobs.Job> it = JOBS.iterator();

               while (it.hasNext()) {
                  FreezingRitualJobs.Job job = it.next();
                  ServerLevel level = server.getLevel(job.dimension);
                  if (level == null) {
                     it.remove();
                  } else {
                     int processedThisTick = 0;
                     MutableBlockPos mp = new MutableBlockPos();

                     while (processedThisTick < 2500 && job.index < job.total) {
                        int idx = job.index++;
                        int side = job.side;
                        int xOff = idx % side - job.radius;
                        int yOff = idx / side % side - job.radius;
                        int zOff = idx / (side * side) - job.radius;
                        int x = job.center.getX() + xOff;
                        int y = job.center.getY() + yOff;
                        int z = job.center.getZ() + zOff;
                        if (y >= level.getMinBuildHeight() && y < level.getMaxBuildHeight()) {
                           mp.set(x, y, z);
                           if (!level.hasChunkAt(mp)) {
                              processedThisTick++;
                           } else {
                              BlockState st = level.getBlockState(mp);
                              if (st.is(Blocks.WATER)) {
                                 level.setBlock(mp, Blocks.PACKED_ICE.defaultBlockState(), 2);
                              } else if (st.is(Blocks.LAVA)) {
                                 level.setBlock(mp, Blocks.OBSIDIAN.defaultBlockState(), 2);
                              }

                              processedThisTick++;
                           }
                        } else {
                           processedThisTick++;
                        }
                     }

                     if (job.index >= job.total) {
                        it.remove();
                     }
                  }
               }
            }
         }
      }
   }

   private static final class Job {
      final ResourceKey<Level> dimension;
      final BlockPos center;
      final int radius;
      final int side;
      final int total;
      int index = 0;

      Job(ServerLevel level, BlockPos center, int radius) {
         this.dimension = level.dimension();
         this.center = center.immutable();
         this.radius = radius;
         this.side = radius * 2 + 1;
         this.total = this.side * this.side * this.side;
      }
   }
}
