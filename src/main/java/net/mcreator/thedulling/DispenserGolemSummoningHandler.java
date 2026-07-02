package net.mcreator.thedulling;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.concurrent.ConcurrentHashMap;
import net.mcreator.thedulling.entity.DispenserGolemEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.event.level.ChunkEvent.Load;
import net.minecraftforge.event.level.ChunkEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class DispenserGolemSummoningHandler {
   private static final ConcurrentHashMap<ResourceKey<Level>, LongLinkedOpenHashSet> LOADED_DISPENSERS = new ConcurrentHashMap<>();
   private static final int CHECKS_PER_TICK_PER_DIM = 64;

   private DispenserGolemSummoningHandler() {
   }

   private static LongLinkedOpenHashSet setFor(ServerLevel level) {
      return LOADED_DISPENSERS.computeIfAbsent(level.dimension(), k -> new LongLinkedOpenHashSet());
   }

   @SubscribeEvent
   public static void onChunkLoad(Load event) {
      if (event.getLevel() instanceof ServerLevel level) {
         if (event.getChunk() instanceof LevelChunk chunk) {
            LongLinkedOpenHashSet var8 = setFor(level);

            for (BlockEntity be : chunk.getBlockEntities().values()) {
               if (be instanceof DispenserBlockEntity dbe) {
                  var8.add(dbe.getBlockPos().asLong());
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onChunkUnload(Unload event) {
      if (event.getLevel() instanceof ServerLevel level) {
         if (event.getChunk() instanceof LevelChunk chunk) {
            LongLinkedOpenHashSet set = LOADED_DISPENSERS.get(level.dimension());
            if (set != null && !set.isEmpty()) {
               for (BlockEntity be : chunk.getBlockEntities().values()) {
                  if (be instanceof DispenserBlockEntity dbe) {
                     set.remove(dbe.getBlockPos().asLong());
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onBlockPlaced(EntityPlaceEvent event) {
      if (event.getLevel() instanceof ServerLevel level) {
         if (event.getPlacedBlock().is(Blocks.DISPENSER)) {
            setFor(level).add(event.getPos().asLong());
         }
      }
   }

   @SubscribeEvent
   public static void onBlockBroken(BreakEvent event) {
      if (event.getLevel() instanceof ServerLevel level) {
         LongLinkedOpenHashSet set = LOADED_DISPENSERS.get(level.dimension());
         if (set != null) {
            set.remove(event.getPos().asLong());
         }
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            LongLinkedOpenHashSet set = LOADED_DISPENSERS.get(level.dimension());
            if (set != null && !set.isEmpty()) {
               int checks = Math.min(64, set.size());

               for (int i = 0; i < checks; i++) {
                  LongIterator it = set.iterator();
                  if (!it.hasNext()) {
                     return;
                  }

                  long packed = it.nextLong();
                  it.remove();
                  BlockPos pos = BlockPos.of(packed);
                  if (!level.isLoaded(pos)) {
                     set.add(packed);
                  } else {
                     BlockState state = level.getBlockState(pos);
                     if (state.is(Blocks.DISPENSER)) {
                        if (level.getBlockEntity(pos) instanceof DispenserBlockEntity dbe) {
                           if (shouldSummonFrom(dbe)) {
                              transform(level, pos, dbe);
                           } else {
                              set.add(packed);
                           }
                        } else {
                           set.add(packed);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean shouldSummonFrom(DispenserBlockEntity dbe) {
      int nonEmpty = 0;
      ItemStack catalystStack = ItemStack.EMPTY;

      for (int i = 0; i < dbe.getContainerSize(); i++) {
         ItemStack st = dbe.getItem(i);
         if (!st.isEmpty()) {
            if (++nonEmpty > 1) {
               return false;
            }

            if (!st.is((Item)ThedullingModItems.CONJURING_CATALYST.get())) {
               return false;
            }

            catalystStack = st;
         }
      }

      return nonEmpty == 1 && !catalystStack.isEmpty();
   }

   private static void transform(ServerLevel level, BlockPos pos, DispenserBlockEntity dbe) {
      for (int i = 0; i < dbe.getContainerSize(); i++) {
         dbe.setItem(i, ItemStack.EMPTY);
      }

      dbe.setChanged();
      level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
      DispenserGolemEntity golem = (DispenserGolemEntity)((EntityType)ThedullingModEntities.DISPENSER_GOLEM.get()).create(level);
      if (golem != null) {
         golem.moveTo((double)pos.getX() + 0.5, (double)pos.getY() + 0.01, (double)pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
         golem.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.MOB_SUMMONED, null, null);
         level.addFreshEntity(golem);
      }

      level.levelEvent(2001, pos, Block.getId(Blocks.DISPENSER.defaultBlockState()));
   }
}
