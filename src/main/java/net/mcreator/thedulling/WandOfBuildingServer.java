package net.mcreator.thedulling;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.item.WandOfBuildingItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class WandOfBuildingServer {
   private static final int BLOCKS_PER_TICK = 12;
   private static final Map<UUID, WandOfBuildingServer.Selection> SELECTIONS = new HashMap<>();
   private static final List<WandOfBuildingServer.PlacementJob> JOBS = new ArrayList<>();

   private WandOfBuildingServer() {
   }

   public static void arm(Player player, ItemStack stack, BlockPos origin, BlockState state) {
      if (player instanceof ServerPlayer serverPlayer) {
         if (state.isAir()) {
            serverPlayer.displayClientMessage(Component.literal("Pick a real block."), true);
         } else if (state.hasBlockEntity()) {
            serverPlayer.displayClientMessage(Component.literal("Block-entities are not supported by this wand."), true);
         } else if (state.getBlock().asItem() == Items.AIR) {
            serverPlayer.displayClientMessage(Component.literal("That block cannot be copied by this wand."), true);
         } else {
            SELECTIONS.put(serverPlayer.getUUID(), new WandOfBuildingServer.Selection(serverPlayer.level().dimension(), origin.immutable(), state));
            WandOfBuildingData.setArmed(stack, true);
            WandOfBuildingData.setOrigin(stack, origin);
            serverPlayer.displayClientMessage(Component.literal("Block selected."), true);
         }
      }
   }

   public static void clearSelection(Player player, ItemStack stack, boolean notify) {
      SELECTIONS.remove(player.getUUID());
      WandOfBuildingData.clear(stack);
      if (notify && player instanceof ServerPlayer serverPlayer) {
         serverPlayer.displayClientMessage(Component.literal("Cancelled."), true);
      }
   }

   public static void confirm(ServerPlayer player, InteractionHand hand, Axis axis, BlockPos corner) {
      ItemStack stack = player.getItemInHand(hand);
      if (stack.getItem() instanceof WandOfBuildingItem && WandOfBuildingData.isArmed(stack)) {
         WandOfBuildingServer.Selection selection = SELECTIONS.get(player.getUUID());
         if (selection != null && selection.dimension == player.level().dimension()) {
            BlockPos origin = selection.origin;
            int length = axisDistance(origin, corner, axis);
            if (!player.getAbilities().instabuild && length > 64) {
               player.displayClientMessage(Component.literal("Range is limited to 64 blocks in Survival."), true);
            } else {
               List<BlockPos> toPlace = buildPlaceList(player.serverLevel(), origin, corner, axis, selection.state);
               if (toPlace.isEmpty()) {
                  player.displayClientMessage(Component.literal("Nothing to place."), true);
                  clearSelection(player, stack, false);
               } else {
                  Item requiredItem = selection.state.getBlock().asItem();
                  if (requiredItem == Items.AIR) {
                     player.displayClientMessage(Component.literal("That block has no item."), true);
                     clearSelection(player, stack, false);
                  } else {
                     if (!player.getAbilities().instabuild) {
                        int needed = toPlace.size();
                        int have = countMatchingBlocks(player.getInventory(), requiredItem);
                        if (have < needed) {
                           player.displayClientMessage(Component.literal("Need " + needed + " matching blocks, found " + have + "."), true);
                           return;
                        }

                        removeMatchingBlocks(player.getInventory(), requiredItem, needed);
                     }

                     JOBS.add(new WandOfBuildingServer.PlacementJob(player.level().dimension(), selection.state, toPlace));
                     clearSelection(player, stack, false);
                     player.displayClientMessage(Component.literal("Queued " + toPlace.size() + " block" + (toPlace.size() == 1 ? "" : "s") + "."), true);
                  }
               }
            }
         } else {
            clearSelection(player, stack, false);
            player.displayClientMessage(Component.literal("Selection expired."), true);
         }
      }
   }

   private static List<BlockPos> buildPlaceList(ServerLevel level, BlockPos origin, BlockPos corner, Axis axis, BlockState state) {
      int minX = Math.min(origin.getX(), corner.getX());
      int minY = Math.min(origin.getY(), corner.getY());
      int minZ = Math.min(origin.getZ(), corner.getZ());
      int maxX = Math.max(origin.getX(), corner.getX());
      int maxY = Math.max(origin.getY(), corner.getY());
      int maxZ = Math.max(origin.getZ(), corner.getZ());
      List<BlockPos> list = new ArrayList<>();

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               BlockPos pos = new BlockPos(x, y, z);
               if (!pos.equals(origin) && level.isInWorldBounds(pos) && level.isEmptyBlock(pos) && state.canSurvive(level, pos)) {
                  list.add(pos.immutable());
               }
            }
         }
      }

      list.sort(
         Comparator.<BlockPos>comparingInt(posx -> axisDistance(origin, posx, axis))
            .thenComparingInt(Vec3i::getY)
            .thenComparingInt(Vec3i::getX)
            .thenComparingInt(Vec3i::getZ)
      );
      return list;
   }

   private static int axisDistance(BlockPos a, BlockPos b, Axis axis) {
      return switch (axis) {
         case X -> Math.abs(a.getX() - b.getX());
         case Y -> Math.abs(a.getY() - b.getY());
         case Z -> Math.abs(a.getZ() - b.getZ());
         default -> throw new IncompatibleClassChangeError();
      };
   }

   private static int countMatchingBlocks(Inventory inventory, Item item) {
      int total = 0;

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         ItemStack stack = inventory.getItem(i);
         if (!stack.isEmpty() && stack.getItem() == item) {
            total += stack.getCount();
         }
      }

      return total;
   }

   private static void removeMatchingBlocks(Inventory inventory, Item item, int count) {
      int remaining = count;

      for (int i = 0; i < inventory.getContainerSize() && remaining > 0; i++) {
         ItemStack stack = inventory.getItem(i);
         if (!stack.isEmpty() && stack.getItem() == item) {
            int take = Math.min(remaining, stack.getCount());
            stack.shrink(take);
            if (stack.isEmpty()) {
               inventory.setItem(i, ItemStack.EMPTY);
            }

            remaining -= take;
         }
      }

      inventory.setChanged();
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null && !JOBS.isEmpty()) {
            Iterator<WandOfBuildingServer.PlacementJob> it = JOBS.iterator();

            while (it.hasNext()) {
               WandOfBuildingServer.PlacementJob job = it.next();
               if (job.tick(server)) {
                  it.remove();
               }
            }
         }
      }
   }

   private static final class PlacementJob {
      private final ResourceKey<Level> dimension;
      private final BlockState state;
      private final ArrayDeque<BlockPos> queue;

      private PlacementJob(ResourceKey<Level> dimension, BlockState state, List<BlockPos> positions) {
         this.dimension = dimension;
         this.state = state;
         this.queue = new ArrayDeque<>(positions);
      }

      private boolean tick(MinecraftServer server) {
         ServerLevel level = server.getLevel(this.dimension);
         if (level == null) {
            return true;
         } else {
            int placed = 0;

            while (placed < 12 && !this.queue.isEmpty()) {
               BlockPos pos = this.queue.removeFirst();
               if (level.isInWorldBounds(pos)
                  && level.hasChunkAt(pos)
                  && level.isEmptyBlock(pos)
                  && this.state.canSurvive(level, pos)
                  && level.setBlock(pos, this.state, 3)) {
                  placed++;
               }
            }

            return this.queue.isEmpty();
         }
      }
   }

   private static record Selection(ResourceKey<Level> dimension, BlockPos origin, BlockState state) {
   }
}
