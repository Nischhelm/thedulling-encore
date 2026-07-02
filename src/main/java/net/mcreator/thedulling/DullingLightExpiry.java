package net.mcreator.thedulling;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   bus = Bus.FORGE
)
public class DullingLightExpiry {
   private static final ResourceKey<Level> HEART_DIM = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("thedulling", "heart_of_the_dulling"));
   private static final int MIN_LIFETIME_TICKS = 3200;
   private static final int MAX_LIFETIME_TICKS = 5200;
   private static final int MAX_EXPIRE_PER_TICK = 64;
   private static final RandomSource RNG = RandomSource.createNewThreadLocalInstance();
   private static final Map<BlockPos, Long> EXPIRY_BY_POS = new HashMap<>();
   private static final PriorityQueue<DullingLightExpiry.Entry> QUEUE = new PriorityQueue<>(Comparator.comparingLong(e -> e.expireTick));

   @SubscribeEvent
   public static void onPlace(EntityPlaceEvent e) {
      if (e.getLevel() instanceof ServerLevel level) {
         if (level.dimension().equals(HEART_DIM)) {
            BlockPos pos = e.getPos().immutable();
            Block placed = e.getPlacedBlock().getBlock();
            if (!isTorchOrLantern(placed)) {
               EXPIRY_BY_POS.remove(pos);
            } else {
               long now = level.getGameTime();
               int lifetime = 3200 + RNG.nextInt(2001);
               long expireTick = now + (long)lifetime;
               EXPIRY_BY_POS.put(pos, expireTick);
               QUEUE.add(new DullingLightExpiry.Entry(pos, expireTick));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onBreak(BreakEvent e) {
      if (e.getLevel() instanceof ServerLevel level) {
         if (level.dimension().equals(HEART_DIM)) {
            EXPIRY_BY_POS.remove(e.getPos());
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent e) {
      if (e.phase == Phase.END) {
         if (!QUEUE.isEmpty()) {
            ServerLevel level = e.getServer().getLevel(HEART_DIM);
            if (level != null) {
               long now = level.getGameTime();
               int processed = 0;

               while (processed < 64 && !QUEUE.isEmpty()) {
                  DullingLightExpiry.Entry next = QUEUE.peek();
                  if (next.expireTick > now) {
                     break;
                  }

                  QUEUE.poll();
                  processed++;
                  Long currentExpire = EXPIRY_BY_POS.get(next.pos);
                  if (currentExpire != null && currentExpire == next.expireTick) {
                     Block current = level.getBlockState(next.pos).getBlock();
                     if (!isTorchOrLantern(current)) {
                        EXPIRY_BY_POS.remove(next.pos);
                     } else {
                        EXPIRY_BY_POS.remove(next.pos);
                        level.destroyBlock(next.pos, true);
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isTorchOrLantern(Block b) {
      return b == Blocks.TORCH
         || b == Blocks.WALL_TORCH
         || b == Blocks.SOUL_TORCH
         || b == Blocks.SOUL_WALL_TORCH
         || b == Blocks.LANTERN
         || b == Blocks.SOUL_LANTERN;
   }

   private static final class Entry {
      final BlockPos pos;
      final long expireTick;

      Entry(BlockPos pos, long expireTick) {
         this.pos = pos;
         this.expireTick = expireTick;
      }
   }
}
