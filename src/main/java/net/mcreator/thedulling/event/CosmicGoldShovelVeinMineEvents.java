package net.mcreator.thedulling.event;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class CosmicGoldShovelVeinMineEvents {
   private static final int MAX_BLOCKS = 64;
   private static final int BLOCKS_PER_TICK = 4;
   private static final Map<ResourceKey<Level>, List<CosmicGoldShovelVeinMineEvents.ActiveVein>> ACTIVE_VEINS = new HashMap<>();
   private static final Set<CosmicGoldShovelVeinMineEvents.BreakKey> INTERNAL_BREAKS = new HashSet<>();

   private CosmicGoldShovelVeinMineEvents() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onBlockBreak(BreakEvent event) {
      if (event.getPlayer() instanceof ServerPlayer player) {
         if (player.level() instanceof ServerLevel level) {
            if (!event.isCanceled()) {
               BlockPos origin = event.getPos().immutable();
               CosmicGoldShovelVeinMineEvents.BreakKey breakKey = new CosmicGoldShovelVeinMineEvents.BreakKey(level.dimension(), origin);
               if (!INTERNAL_BREAKS.contains(breakKey)) {
                  ItemStack held = player.getMainHandItem();
                  if (held.getItem() == ThedullingModItems.COSMIC_GOLD_SHOVEL.get()) {
                     if (player.isCrouching()) {
                        BlockState originState = event.getState();
                        if (originState.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
                           List<BlockPos> ordered = collectConnectedShovelBlocks(level, origin);
                           if (ordered.size() > 1) {
                              if (!ordered.isEmpty() && ordered.get(0).equals(origin)) {
                                 ordered.remove(0);
                              }

                              if (!ordered.isEmpty()) {
                                 List<CosmicGoldShovelVeinMineEvents.ActiveVein> list = ACTIVE_VEINS.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
                                 list.removeIf(v -> v.playerUuid.equals(player.getUUID()));
                                 list.add(new CosmicGoldShovelVeinMineEvents.ActiveVein(player.getUUID(), new ArrayDeque<>(ordered)));
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         Iterator<Entry<ResourceKey<Level>, List<CosmicGoldShovelVeinMineEvents.ActiveVein>>> mapIt = ACTIVE_VEINS.entrySet().iterator();

         while (mapIt.hasNext()) {
            Entry<ResourceKey<Level>, List<CosmicGoldShovelVeinMineEvents.ActiveVein>> entry = mapIt.next();
            ServerLevel level = event.getServer().getLevel(entry.getKey());
            if (level == null) {
               mapIt.remove();
            } else {
               List<CosmicGoldShovelVeinMineEvents.ActiveVein> veins = entry.getValue();
               Iterator<CosmicGoldShovelVeinMineEvents.ActiveVein> veinIt = veins.iterator();

               while (veinIt.hasNext()) {
                  CosmicGoldShovelVeinMineEvents.ActiveVein vein = veinIt.next();
                  ServerPlayer player = event.getServer().getPlayerList().getPlayer(vein.playerUuid);
                  if (player == null || !player.isAlive()) {
                     veinIt.remove();
                  } else if (player.level() != level) {
                     veinIt.remove();
                  } else {
                     int brokenThisTick = 0;

                     while (brokenThisTick < 4 && !vein.remaining.isEmpty()) {
                        BlockPos pos = vein.remaining.removeFirst();
                        BlockState state = level.getBlockState(pos);
                        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL) && !(state.getDestroySpeed(level, pos) < 0.0F)) {
                           CosmicGoldShovelVeinMineEvents.BreakKey key = new CosmicGoldShovelVeinMineEvents.BreakKey(level.dimension(), pos.immutable());
                           INTERNAL_BREAKS.add(key);

                           try {
                              player.gameMode.destroyBlock(pos);
                           } finally {
                              INTERNAL_BREAKS.remove(key);
                           }

                           brokenThisTick++;
                        }
                     }

                     if (vein.remaining.isEmpty()) {
                        veinIt.remove();
                     }
                  }
               }

               if (veins.isEmpty()) {
                  mapIt.remove();
               }
            }
         }
      }
   }

   private static List<BlockPos> collectConnectedShovelBlocks(ServerLevel level, BlockPos origin) {
      List<BlockPos> ordered = new ArrayList<>();
      Deque<BlockPos> queue = new ArrayDeque<>();
      Set<BlockPos> seen = new HashSet<>();
      BlockPos start = origin.immutable();
      queue.add(start);
      seen.add(start);

      while (!queue.isEmpty() && ordered.size() < 64) {
         BlockPos current = queue.removeFirst();
         BlockState state = level.getBlockState(current);
         if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            ordered.add(current);

            for (Direction dir : Direction.values()) {
               BlockPos next = current.relative(dir).immutable();
               if (!seen.contains(next)) {
                  BlockState nextState = level.getBlockState(next);
                  if (nextState.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
                     seen.add(next);
                     queue.addLast(next);
                  }
               }
            }
         }
      }

      return ordered;
   }

   private static final class ActiveVein {
      private final UUID playerUuid;
      private final Deque<BlockPos> remaining;

      private ActiveVein(UUID playerUuid, Deque<BlockPos> remaining) {
         this.playerUuid = playerUuid;
         this.remaining = remaining;
      }
   }

   private static record BreakKey(ResourceKey<Level> dimension, BlockPos pos) {
   }
}
