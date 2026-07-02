package net.mcreator.thedulling.event;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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
public class CosmicGoldHoePulseEvents {
   private static final int RADIUS = 9;
   private static final int POSITIONS_PER_TICK = 64;
   private static final Map<ResourceKey<Level>, List<CosmicGoldHoePulseEvents.ActivePulse>> ACTIVE_PULSES = new HashMap<>();

   private CosmicGoldHoePulseEvents() {
   }

   public static void startPulse(ServerPlayer player) {
      ServerLevel level = player.serverLevel();
      BlockPos center = player.blockPosition();
      List<BlockPos> ordered = new ArrayList<>();

      for (int dx = -9; dx <= 9; dx++) {
         for (int dy = -9; dy <= 9; dy++) {
            for (int dz = -9; dz <= 9; dz++) {
               int distSq = dx * dx + dy * dy + dz * dz;
               if (distSq <= 81) {
                  ordered.add(center.offset(dx, dy, dz).immutable());
               }
            }
         }
      }

      ordered.sort(Comparator.comparingInt(pos -> (int)pos.distSqr(center)));
      List<CosmicGoldHoePulseEvents.ActivePulse> list = ACTIVE_PULSES.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
      list.add(new CosmicGoldHoePulseEvents.ActivePulse(player.getUUID(), new ArrayDeque<>(ordered)));
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         Iterator<Entry<ResourceKey<Level>, List<CosmicGoldHoePulseEvents.ActivePulse>>> mapIt = ACTIVE_PULSES.entrySet().iterator();

         while (mapIt.hasNext()) {
            Entry<ResourceKey<Level>, List<CosmicGoldHoePulseEvents.ActivePulse>> entry = mapIt.next();
            ServerLevel level = event.getServer().getLevel(entry.getKey());
            if (level == null) {
               mapIt.remove();
            } else {
               List<CosmicGoldHoePulseEvents.ActivePulse> pulses = entry.getValue();
               Iterator<CosmicGoldHoePulseEvents.ActivePulse> pulseIt = pulses.iterator();

               while (pulseIt.hasNext()) {
                  CosmicGoldHoePulseEvents.ActivePulse pulse = pulseIt.next();
                  ServerPlayer player = event.getServer().getPlayerList().getPlayer(pulse.playerUuid);
                  if (player != null && player.isAlive() && player.level() == level) {
                     for (int processed = 0; processed < 64 && !pulse.positions.isEmpty(); processed++) {
                        BlockPos pos = pulse.positions.removeFirst();
                        tryApplyBonemeal(level, pos);
                     }

                     if (pulse.positions.isEmpty()) {
                        pulseIt.remove();
                     }
                  } else {
                     pulseIt.remove();
                  }
               }

               if (pulses.isEmpty()) {
                  mapIt.remove();
               }
            }
         }
      }
   }

   private static void tryApplyBonemeal(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      boolean success = false;
      if (BoneMealItem.growCrop(ItemStack.EMPTY, level, pos)) {
         success = true;
      } else if (state.is(Blocks.WATER) && level.getBlockState(pos.above()).isAir()) {
         success = BoneMealItem.growWaterPlant(ItemStack.EMPTY, level, pos, Direction.UP);
      }

      if (success) {
         level.levelEvent(1505, pos, 0);
      }
   }

   private static final class ActivePulse {
      private final UUID playerUuid;
      private final Deque<BlockPos> positions;

      private ActivePulse(UUID playerUuid, Deque<BlockPos> positions) {
         this.playerUuid = playerUuid;
         this.positions = positions;
      }
   }
}
