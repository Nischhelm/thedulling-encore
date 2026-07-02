package net.mcreator.thedulling.event;

import java.util.HashSet;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.ChunkEvent.Load;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DullingWorldMaintenanceEvents {
   @SubscribeEvent
   public static void onChunkLoad(Load event) {
      if (event.getLevel() instanceof ServerLevel level) {
         if (event.getChunk() instanceof LevelChunk chunk) {
            DullingWorldData.get(level).onChunkLoad(level, chunk);
         }
      }
   }

   @SubscribeEvent
   public static void onExplosionDetonate(Detonate event) {
      if (event.getLevel() instanceof ServerLevel level) {
         DullingWorldData var7 = DullingWorldData.get(level);
         HashSet<Long> uniqueChunks = new HashSet<>();

         for (BlockPos pos : event.getAffectedBlocks()) {
            uniqueChunks.add(new ChunkPos(pos).toLong());
         }

         for (long key : uniqueChunks) {
            var7.markChunkDirty(level, key);
         }
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            DullingWorldData.get(level).tickMaintenance(level);
         }
      }
   }
}
