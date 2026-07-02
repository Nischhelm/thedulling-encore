package net.mcreator.thedulling;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.entity.KeresLeaderEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class MarkOfTheKeresSummonManager {
   private static final List<MarkOfTheKeresSummonManager.SummonEntry> PENDING = new LinkedList<>();
   private static final int DELAY_TICKS = 40;
   private static final double MIN_DISTANCE = 5.0;
   private static final double MAX_DISTANCE = 6.0;
   private static final double SPAWN_Y_OFFSET = 5.0;

   private MarkOfTheKeresSummonManager() {
   }

   public static void schedule(UUID playerId) {
      if (playerId != null) {
         PENDING.add(new MarkOfTheKeresSummonManager.SummonEntry(playerId, 40));
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         if (!PENDING.isEmpty()) {
            MinecraftServer server = event.getServer();
            Iterator<MarkOfTheKeresSummonManager.SummonEntry> iterator = PENDING.iterator();

            while (iterator.hasNext()) {
               MarkOfTheKeresSummonManager.SummonEntry entry = iterator.next();
               entry.ticksLeft--;
               if (entry.ticksLeft <= 0) {
                  iterator.remove();
                  ServerPlayer player = server.getPlayerList().getPlayer(entry.playerId);
                  if (player != null && player.isAlive() && player.level() instanceof ServerLevel level) {
                     spawnLeader(level, player);
                  }
               }
            }
         }
      }
   }

   private static void spawnLeader(ServerLevel level, ServerPlayer player) {
      KeresLeaderEntity leader = (KeresLeaderEntity)((EntityType)ThedullingModEntities.KERES_LEADER.get()).create(level);
      if (leader != null) {
         double angle = level.random.nextDouble() * Math.PI * 2.0;
         double distance = 5.0 + level.random.nextDouble() * 1.0;
         double x = player.getX() + Math.cos(angle) * distance;
         double y = player.getY() + 5.0;
         double z = player.getZ() + Math.sin(angle) * distance;
         BlockPos spawnPos = BlockPos.containing(x, y, z);
         leader.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
         leader.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.MOB_SUMMONED, null, null);
         leader.setTarget(player);
         level.addFreshEntity(leader);
      }
   }

   private static final class SummonEntry {
      private final UUID playerId;
      private int ticksLeft;

      private SummonEntry(UUID playerId, int ticksLeft) {
         this.playerId = playerId;
         this.ticksLeft = ticksLeft;
      }
   }
}
