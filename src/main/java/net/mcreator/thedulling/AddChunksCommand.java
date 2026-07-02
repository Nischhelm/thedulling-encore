package net.mcreator.thedulling;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class AddChunksCommand {
   private static final int TICKS_PER_PLACEMENT = 4;
   private static final int SEARCH_BUDGET_PER_PLACEMENT = 512;
   private static final Deque<AddChunksCommand.PendingAddJob> JOBS = new ArrayDeque<>();
   private static int tickCooldown = 0;

   private AddChunksCommand() {
   }

   @SubscribeEvent
   public static void registerCommand(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingaddchunks").requires(source -> source.hasPermission(2)))
               .then(
                  Commands.argument("amount", IntegerArgumentType.integer(1))
                     .executes(ctx -> run((CommandSourceStack)ctx.getSource(), IntegerArgumentType.getInteger(ctx, "amount")))
               )
         );
   }

   private static int run(CommandSourceStack source, int amount) {
      if (source.getEntity() instanceof ServerPlayer player) {
         ServerLevel var6 = player.serverLevel();
         ChunkPos center = player.chunkPosition();
         AddChunksCommand.PendingAddJob job = new AddChunksCommand.PendingAddJob(player.getUUID(), var6.dimension(), center, amount);
         JOBS.addLast(job);
         source.sendSuccess(
            () -> Component.literal(
                  "Queued "
                     + amount
                     + " chunk claim"
                     + (amount == 1 ? "" : "s")
                     + " starting from chunk ["
                     + center.x
                     + ", "
                     + center.z
                     + "]. Placement is throttled to 1 Dullnode every 4 ticks."
               ),
            true
         );
         return amount;
      } else {
         source.sendFailure(Component.literal("/addchunks must be run by a player."));
         return 0;
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            if (JOBS.isEmpty()) {
               tickCooldown = 0;
            } else if (tickCooldown > 0) {
               tickCooldown--;
            } else {
               while (!JOBS.isEmpty()) {
                  AddChunksCommand.PendingAddJob job = JOBS.peekFirst();
                  ServerLevel level = server.getLevel(job.dimension);
                  if (level == null) {
                     JOBS.removeFirst();
                  } else {
                     if (job.placed < job.requested) {
                        boolean placedThisPass = tryPlaceNextNode(level, job);
                        if (job.placed >= job.requested) {
                           notifyJobFinished(server, job, "Added " + job.placed + " chunk" + (job.placed == 1 ? "" : "s") + ".");
                           JOBS.removeFirst();
                        }

                        if (placedThisPass) {
                           tickCooldown = 3;
                           return;
                        }

                        return;
                     }

                     notifyJobFinished(server, job, "Added " + job.placed + " chunk" + (job.placed == 1 ? "" : "s") + ".");
                     JOBS.removeFirst();
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      JOBS.clear();
      tickCooldown = 0;
   }

   private static boolean tryPlaceNextNode(ServerLevel level, AddChunksCommand.PendingAddJob job) {
      DullingWorldData data = DullingWorldData.get(level);
      BlockState nodeState = ((Block)ThedullingModBlocks.DULLNODE.get()).defaultBlockState();

      for (int i = 0; i < 512; i++) {
         ChunkPos chunkPos = job.cursor.next(job.center);
         if (!data.isChunkDulling(level, chunkPos)) {
            BlockPos placePos = findCheapPlacementPos(level, chunkPos, nodeState);
            if (placePos != null) {
               BlockState oldState = level.getBlockState(placePos);
               if (oldState.canBeReplaced() && nodeState.canSurvive(level, placePos)) {
                  boolean placed = level.setBlock(placePos, nodeState, 3);
                  if (placed) {
                     job.placed++;
                     job.lastPlaced = placePos.immutable();
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   private static BlockPos findCheapPlacementPos(ServerLevel level, ChunkPos chunkPos, BlockState nodeState) {
      level.getChunk(chunkPos.x, chunkPos.z);
      int[][] probes = new int[][]{{8, 8}, {4, 8}, {12, 8}, {8, 4}, {8, 12}};
      int minY = level.getMinBuildHeight();
      int maxY = level.getMaxBuildHeight() - 1;

      for (int[] probe : probes) {
         int x = chunkPos.getMinBlockX() + probe[0];
         int z = chunkPos.getMinBlockZ() + probe[1];
         int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
         if (y < minY) {
            y = minY;
         }

         if (y > maxY) {
            y = maxY;
         }

         BlockPos pos = new BlockPos(x, y, z);
         BlockState oldState = level.getBlockState(pos);
         if (oldState.canBeReplaced() && nodeState.canSurvive(level, pos)) {
            return pos;
         }
      }

      return null;
   }

   private static void notifyJobFinished(MinecraftServer server, AddChunksCommand.PendingAddJob job, String message) {
      ServerPlayer player = server.getPlayerList().getPlayer(job.requester);
      if (player != null) {
         player.sendSystemMessage(Component.literal(message));
      }
   }

   private static final class PendingAddJob {
      private final UUID requester;
      private final ResourceKey<Level> dimension;
      private final ChunkPos center;
      private final int requested;
      private final AddChunksCommand.SpiralCursor cursor = new AddChunksCommand.SpiralCursor();
      private int placed = 0;
      private BlockPos lastPlaced = null;

      private PendingAddJob(UUID requester, ResourceKey<Level> dimension, ChunkPos center, int requested) {
         this.requester = requester;
         this.dimension = dimension;
         this.center = center;
         this.requested = requested;
      }
   }

   private static final class SpiralCursor {
      private int x = 0;
      private int z = 0;
      private int dx = 0;
      private int dz = -1;
      private boolean first = true;

      private ChunkPos next(ChunkPos center) {
         if (this.first) {
            this.first = false;
            return center;
         } else {
            if (this.x == this.z || this.x < 0 && this.x == -this.z || this.x > 0 && this.x == 1 - this.z) {
               int oldDx = this.dx;
               this.dx = -this.dz;
               this.dz = oldDx;
            }

            this.x = this.x + this.dx;
            this.z = this.z + this.dz;
            return new ChunkPos(center.x + this.x, center.z + this.z);
         }
      }
   }
}
