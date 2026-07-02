package net.mcreator.thedulling.event;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.item.BreacherPickaxeItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class BreacherPickaxeTunnelEvents {
   private static final int EXTRA_BREAKS = 5;
   private static final int BREAK_INTERVAL_TICKS = 1;
   private static final long FACE_MEMORY_TICKS = 40L;
   private static final Map<UUID, BreacherPickaxeTunnelEvents.FaceMemory> LAST_FACE = new HashMap<>();
   private static final ArrayDeque<BreacherPickaxeTunnelEvents.TunnelJob> PENDING = new ArrayDeque<>();
   private static final ArrayList<BreacherPickaxeTunnelEvents.TunnelJob> ACTIVE = new ArrayList<>();
   private static final HashSet<UUID> CHAIN_BREAKING = new HashSet<>();

   @SubscribeEvent
   public static void onLeftClickBlock(LeftClickBlock event) {
      if (!event.getLevel().isClientSide()) {
         if (event.getEntity() instanceof ServerPlayer sp) {
            if (event.getFace() != null) {
               LAST_FACE.put(
                  sp.getUUID(), new BreacherPickaxeTunnelEvents.FaceMemory(event.getPos().immutable(), event.getFace(), sp.serverLevel().getGameTime())
               );
            }
         }
      }
   }

   @SubscribeEvent
   public static void onBlockBreak(BreakEvent event) {
      if (event.getPlayer() instanceof ServerPlayer sp) {
         if (!CHAIN_BREAKING.contains(sp.getUUID())) {
            if (sp.isShiftKeyDown()) {
               if (sp.gameMode != null && sp.gameMode.getGameModeForPlayer() == GameType.SURVIVAL) {
                  if (sp.getMainHandItem().getItem() instanceof BreacherPickaxeItem) {
                     Direction hitFace = resolveHitFace(sp, event.getPos());
                     if (hitFace != null) {
                        Direction tunnelDir = hitFace.getOpposite();
                        BlockPos start = event.getPos().relative(tunnelDir);
                        PENDING.add(new BreacherPickaxeTunnelEvents.TunnelJob(sp.serverLevel(), sp.getUUID(), start.immutable(), tunnelDir, 5));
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
         while (!PENDING.isEmpty()) {
            ACTIVE.add(PENDING.poll());
         }

         for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            BreacherPickaxeTunnelEvents.TunnelJob job = ACTIVE.get(i);
            ServerPlayer sp = job.level.getServer().getPlayerList().getPlayer(job.playerId);
            if (sp == null || sp.isRemoved() || sp.serverLevel() != job.level) {
               ACTIVE.remove(i);
            } else if (--job.ticksUntilNext <= 0) {
               job.ticksUntilNext = 1;
               if (job.step >= job.maxSteps) {
                  ACTIVE.remove(i);
               } else if (!(sp.getMainHandItem().getItem() instanceof BreacherPickaxeItem)) {
                  ACTIVE.remove(i);
               } else {
                  BlockPos target = job.start.relative(job.dir, job.step);
                  job.step++;
                  if (job.level.hasChunkAt(target) && !job.level.isEmptyBlock(target)) {
                     if (!canBreacherTunnelBreak(job.level, sp, target)) {
                        ACTIVE.remove(i);
                     } else {
                        CHAIN_BREAKING.add(sp.getUUID());

                        boolean success;
                        try {
                           success = sp.gameMode.destroyBlock(target);
                        } finally {
                           CHAIN_BREAKING.remove(sp.getUUID());
                        }

                        if (!success && !job.level.isEmptyBlock(target)) {
                           ACTIVE.remove(i);
                        }
                     }
                  } else if (job.step >= job.maxSteps) {
                     ACTIVE.remove(i);
                  }
               }
            }
         }
      }
   }

   private static boolean canBreacherTunnelBreak(ServerLevel level, ServerPlayer sp, BlockPos pos) {
      if (sp.gameMode == null || sp.gameMode.getGameModeForPlayer() != GameType.SURVIVAL) {
         return false;
      } else if (level.hasChunkAt(pos) && !level.isEmptyBlock(pos)) {
         BlockState state = level.getBlockState(pos);
         if (state.getDestroySpeed(level, pos) < 0.0F) {
            return false;
         } else {
            ItemStack held = sp.getMainHandItem();
            return !state.requiresCorrectToolForDrops() || held.isCorrectToolForDrops(state);
         }
      } else {
         return false;
      }
   }

   private static Direction resolveHitFace(ServerPlayer sp, BlockPos brokenPos) {
      BreacherPickaxeTunnelEvents.FaceMemory mem = LAST_FACE.get(sp.getUUID());
      long now = sp.serverLevel().getGameTime();
      if (mem != null) {
         if (now - mem.gameTime <= 40L && mem.pos.equals(brokenPos)) {
            return mem.face;
         }

         if (now - mem.gameTime > 40L) {
            LAST_FACE.remove(sp.getUUID());
         }
      }

      if (sp.pick(6.0, 0.0F, false) instanceof BlockHitResult bhr && bhr.getBlockPos().equals(brokenPos)) {
         return bhr.getDirection();
      }

      return null;
   }

   private static class FaceMemory {
      final BlockPos pos;
      final Direction face;
      final long gameTime;

      FaceMemory(BlockPos pos, Direction face, long gameTime) {
         this.pos = pos;
         this.face = face;
         this.gameTime = gameTime;
      }
   }

   private static class TunnelJob {
      final ServerLevel level;
      final UUID playerId;
      final BlockPos start;
      final Direction dir;
      final int maxSteps;
      int step = 0;
      int ticksUntilNext = 1;

      TunnelJob(ServerLevel level, UUID playerId, BlockPos start, Direction dir, int maxSteps) {
         this.level = level;
         this.playerId = playerId;
         this.start = start;
         this.dir = dir;
         this.maxSteps = maxSteps;
      }
   }
}
