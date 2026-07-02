package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class HarvestingRitualManager {
   private static final int RADIUS = 64;
   private static final int VERTICAL_RANGE = 12;
   private static final int COLUMNS_PER_TICK = 12;
   private static final Map<ResourceKey<Level>, List<HarvestingRitualManager.Job>> ACTIVE = new HashMap<>();
   private static final List<HarvestingRitualManager.ColumnOffset> ORDERED_OFFSETS = buildOffsets();

   public static void start(ServerLevel level, BlockPos center, Player player) {
      ACTIVE.computeIfAbsent(level.dimension(), k -> new ArrayList<>()).add(new HarvestingRitualManager.Job(center.immutable(), player.getUUID()));
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel sl) {
            List<HarvestingRitualManager.Job> jobs = ACTIVE.get(sl.dimension());
            if (jobs != null && !jobs.isEmpty()) {
               for (int i = jobs.size() - 1; i >= 0; i--) {
                  if (jobs.get(i).tick(sl)) {
                     jobs.remove(i);
                  }
               }

               if (jobs.isEmpty()) {
                  ACTIVE.remove(sl.dimension());
               }
            }
         }
      }
   }

   private static void processColumn(ServerLevel level, BlockPos center, HarvestingRitualManager.ColumnOffset off, ServerPlayer player) {
      int x = center.getX() + off.dx;
      int z = center.getZ() + off.dz;
      int minY = Math.max(level.getMinBuildHeight(), center.getY() - 12);
      int maxY = Math.min(level.getMaxBuildHeight() - 1, center.getY() + 12);
      MutableBlockPos pos = new MutableBlockPos();

      for (int y = minY; y <= maxY; y++) {
         pos.set(x, y, z);
         BlockState state = level.getBlockState(pos);
         Block block = state.getBlock();
         if (block instanceof CropBlock) {
            CropBlock crop = (CropBlock)block;
            if (crop.isMaxAge(state)) {
               harvestAndHandleDrops(level, pos.immutable(), state, player);
            } else {
               trySingleBonemeal(level, pos, state);
            }
         } else if (block instanceof NetherWartBlock && (Integer)state.getValue(NetherWartBlock.AGE) >= 3) {
            harvestAndHandleDrops(level, pos.immutable(), state, player);
         }
      }
   }

   private static void trySingleBonemeal(ServerLevel level, BlockPos pos, BlockState state) {
      if (state.getBlock() instanceof BonemealableBlock growable) {
         if (growable.isValidBonemealTarget(level, pos, state, false)) {
            if (growable.isBonemealSuccess(level, level.random, pos, state)) {
               growable.performBonemeal(level, level.random, pos, state);
               level.levelEvent(1505, pos, 0);
            }
         }
      }
   }

   private static void harvestAndHandleDrops(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
      List<ItemStack> drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos));
      ItemStack replantStack = findReplantableDrop(drops, state.getBlock());
      boolean replanted = consumeOneMatchingDrop(drops, replantStack);
      level.levelEvent(2001, pos, Block.getId(state));
      if (replanted) {
         if (state.getBlock() instanceof CropBlock crop) {
            level.setBlock(pos, crop.getStateForAge(0), 3);
         } else if (state.getBlock() instanceof NetherWartBlock) {
            level.setBlock(pos, Blocks.NETHER_WART.defaultBlockState(), 3);
         } else {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
         }
      } else {
         level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
      }

      for (ItemStack stack : drops) {
         if (!stack.isEmpty()) {
            spawnDropAtPlayer(level, stack, player, pos);
         }
      }
   }

   private static ItemStack findReplantableDrop(List<ItemStack> drops, Block cropBlock) {
      for (ItemStack stack : drops) {
         if (!stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() == cropBlock) {
            return stack.copy();
         }
      }

      return ItemStack.EMPTY;
   }

   private static boolean consumeOneMatchingDrop(List<ItemStack> drops, ItemStack template) {
      if (template.isEmpty()) {
         return false;
      } else {
         for (ItemStack stack : drops) {
            if (!stack.isEmpty() && ItemStack.isSameItemSameTags(stack, template) && stack.getCount() > 0) {
               stack.shrink(1);
               return true;
            }
         }

         return false;
      }
   }

   private static void spawnDropAtPlayer(ServerLevel level, ItemStack stack, ServerPlayer player, BlockPos fallbackPos) {
      double x = player != null ? player.getX() : (double)fallbackPos.getX() + 0.5;
      double y = player != null ? player.getY() + 0.25 : (double)fallbackPos.getY() + 0.5;
      double z = player != null ? player.getZ() : (double)fallbackPos.getZ() + 0.5;
      ItemEntity item = new ItemEntity(level, x, y, z, stack.copy());
      item.setDeltaMovement(0.0, 0.0, 0.0);
      item.setNoPickUpDelay();
      level.addFreshEntity(item);
   }

   private static List<HarvestingRitualManager.ColumnOffset> buildOffsets() {
      List<HarvestingRitualManager.ColumnOffset> list = new ArrayList<>();

      for (int dx = -64; dx <= 64; dx++) {
         for (int dz = -64; dz <= 64; dz++) {
            int dist2 = dx * dx + dz * dz;
            if (dist2 <= 4096) {
               list.add(new HarvestingRitualManager.ColumnOffset(dx, dz, dist2));
            }
         }
      }

      list.sort(Comparator.comparingInt(a -> a.dist2));
      return list;
   }

   private static final class ColumnOffset {
      private final int dx;
      private final int dz;
      private final int dist2;

      private ColumnOffset(int dx, int dz, int dist2) {
         this.dx = dx;
         this.dz = dz;
         this.dist2 = dist2;
      }
   }

   private static final class Job {
      private final BlockPos center;
      private final UUID playerId;
      private int index = 0;

      private Job(BlockPos center, UUID playerId) {
         this.center = center;
         this.playerId = playerId;
      }

      private boolean tick(ServerLevel level) {
         ServerPlayer player = level.getServer().getPlayerList().getPlayer(this.playerId);

         for (int processed = 0; this.index < HarvestingRitualManager.ORDERED_OFFSETS.size() && processed < 12; processed++) {
            HarvestingRitualManager.ColumnOffset off = HarvestingRitualManager.ORDERED_OFFSETS.get(this.index++);
            HarvestingRitualManager.processColumn(level, this.center, off, player);
         }

         if (this.index >= HarvestingRitualManager.ORDERED_OFFSETS.size()) {
            float pitch = 0.7F + level.random.nextFloat() * 0.1F;
            double sx = player != null ? player.getX() : (double)this.center.getX() + 0.5;
            double sy = player != null ? player.getY() : (double)this.center.getY() + 0.5;
            double sz = player != null ? player.getZ() : (double)this.center.getZ() + 0.5;
            level.playSound(null, sx, sy, sz, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0F, pitch);
            return true;
         } else {
            return false;
         }
      }
   }
}
