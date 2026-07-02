package net.mcreator.thedulling.handlers;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.item.DestroyerPickaxeItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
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
public class DestroyerPickaxeHandler {
   private static final int BLOCKS_PER_TICK = 8;
   private static final long FACE_MEMORY_TICKS = 40L;
   private static final Map<UUID, DestroyerPickaxeHandler.FaceMemory> LAST_FACE = new HashMap<>();
   private static final ArrayDeque<DestroyerPickaxeHandler.BreakJob> PENDING = new ArrayDeque<>();
   private static final ArrayList<DestroyerPickaxeHandler.BreakJob> ACTIVE = new ArrayList<>();
   private static final HashSet<UUID> CHAIN_BREAKING = new HashSet<>();

   @SubscribeEvent
   public static void onLeftClickBlock(LeftClickBlock event) {
      if (!event.getLevel().isClientSide()) {
         if (event.getEntity() instanceof ServerPlayer sp) {
            if (event.getFace() != null) {
               ItemStack held = sp.getMainHandItem();
               if (held.getItem() instanceof DestroyerPickaxeItem) {
                  LAST_FACE.put(
                     sp.getUUID(), new DestroyerPickaxeHandler.FaceMemory(event.getPos().immutable(), event.getFace(), sp.serverLevel().getGameTime())
                  );
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onBlockBreak(BreakEvent event) {
      if (event.getLevel() instanceof ServerLevel sl) {
         if (event.getPlayer() instanceof ServerPlayer sp) {
            if (!CHAIN_BREAKING.contains(sp.getUUID())) {
               if (sp.isShiftKeyDown()) {
                  if (sp.gameMode != null && sp.gameMode.getGameModeForPlayer() == GameType.SURVIVAL) {
                     ItemStack held = sp.getMainHandItem();
                     if (held.getItem() instanceof DestroyerPickaxeItem) {
                        BlockPos origin = event.getPos();
                        Direction face = resolveHitFace(sp, origin);
                        if (face == null) {
                           face = sp.getDirection();
                        }

                        List<BlockPos> toBreak = collectAlignedCube5Ordered(origin, face);
                        toBreak.remove(origin);
                        if (!toBreak.isEmpty()) {
                           PENDING.add(new DestroyerPickaxeHandler.BreakJob(sl, sp.getUUID(), toBreak));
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
         while (!PENDING.isEmpty()) {
            ACTIVE.add(PENDING.poll());
         }

         for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            DestroyerPickaxeHandler.BreakJob job = ACTIVE.get(i);
            ServerPlayer sp = job.level.getServer().getPlayerList().getPlayer(job.playerId);
            if (sp == null || sp.isRemoved() || sp.serverLevel() != job.level) {
               ACTIVE.remove(i);
            } else if (!(sp.getMainHandItem().getItem() instanceof DestroyerPickaxeItem)) {
               ACTIVE.remove(i);
            } else {
               int processed = 0;

               while (processed < 8 && job.index < job.targets.size()) {
                  BlockPos bp = job.targets.get(job.index++);
                  processed++;
                  if (job.level.hasChunkAt(bp) && !job.level.isEmptyBlock(bp)) {
                     BlockState st = job.level.getBlockState(bp);
                     if (!(st.getDestroySpeed(job.level, bp) < 0.0F) && (!st.requiresCorrectToolForDrops() || sp.getMainHandItem().isCorrectToolForDrops(st))) {
                        CHAIN_BREAKING.add(sp.getUUID());

                        try {
                           sp.gameMode.destroyBlock(bp);
                        } finally {
                           CHAIN_BREAKING.remove(sp.getUUID());
                        }
                     }
                  }
               }

               if (job.index >= job.targets.size()) {
                  ACTIVE.remove(i);
               }
            }
         }
      }
   }

   private static Direction resolveHitFace(ServerPlayer sp, BlockPos brokenPos) {
      DestroyerPickaxeHandler.FaceMemory mem = LAST_FACE.get(sp.getUUID());
      long now = sp.serverLevel().getGameTime();
      if (mem != null) {
         if (now - mem.gameTime <= 40L && mem.pos.equals(brokenPos)) {
            return mem.face;
         }

         if (now - mem.gameTime > 40L) {
            LAST_FACE.remove(sp.getUUID());
         }
      }

      if (sp.pick(6.0, 0.0F, false) instanceof BlockHitResult bhr && bhr.getType() == Type.BLOCK && bhr.getBlockPos().equals(brokenPos)) {
         return bhr.getDirection();
      }

      return null;
   }

   private static List<BlockPos> collectAlignedCube5Ordered(BlockPos origin, Direction face) {
      List<BlockPos> out = new ArrayList<>(125);
      switch (face) {
         case UP:
            for (int dy = 0; dy >= -4; dy--) {
               for (int dx = -2; dx <= 2; dx++) {
                  for (int dz = -2; dz <= 2; dz++) {
                     out.add(origin.offset(dx, dy, dz));
                  }
               }
            }
            break;
         case DOWN:
            for (int dy = 0; dy <= 4; dy++) {
               for (int dx = -2; dx <= 2; dx++) {
                  for (int dz = -2; dz <= 2; dz++) {
                     out.add(origin.offset(dx, dy, dz));
                  }
               }
            }
            break;
         case NORTH:
            for (int dz = 0; dz <= 4; dz++) {
               for (int dx = -2; dx <= 2; dx++) {
                  for (int dy = -2; dy <= 2; dy++) {
                     out.add(origin.offset(dx, dy, dz));
                  }
               }
            }
            break;
         case SOUTH:
            for (int dz = 0; dz >= -4; dz--) {
               for (int dx = -2; dx <= 2; dx++) {
                  for (int dy = -2; dy <= 2; dy++) {
                     out.add(origin.offset(dx, dy, dz));
                  }
               }
            }
            break;
         case WEST:
            for (int dx = 0; dx <= 4; dx++) {
               for (int dz = -2; dz <= 2; dz++) {
                  for (int dy = -2; dy <= 2; dy++) {
                     out.add(origin.offset(dx, dy, dz));
                  }
               }
            }
            break;
         case EAST:
            for (int dx = 0; dx >= -4; dx--) {
               for (int dz = -2; dz <= 2; dz++) {
                  for (int dy = -2; dy <= 2; dy++) {
                     out.add(origin.offset(dx, dy, dz));
                  }
               }
            }
      }

      out.sort(
         Comparator.<BlockPos>comparingInt(p -> inwardDepth5(origin, p, face))
            .thenComparingInt(p -> lateralManhattan5(origin, p, face))
            .thenComparingInt(p -> lateralChebyshev5(origin, p, face))
      );
      return out;
   }

   private static int inwardDepth5(BlockPos origin, BlockPos pos, Direction face) {
      return switch (face) {
         case UP -> origin.getY() - pos.getY();
         case DOWN -> pos.getY() - origin.getY();
         case NORTH -> pos.getZ() - origin.getZ();
         case SOUTH -> origin.getZ() - pos.getZ();
         case WEST -> pos.getX() - origin.getX();
         case EAST -> origin.getX() - pos.getX();
         default -> throw new IncompatibleClassChangeError();
      };
   }

   private static int lateralManhattan5(BlockPos origin, BlockPos pos, Direction face) {
      return switch (face) {
         case UP, DOWN -> Math.abs(pos.getX() - origin.getX()) + Math.abs(pos.getZ() - origin.getZ());
         case NORTH, SOUTH -> Math.abs(pos.getX() - origin.getX()) + Math.abs(pos.getY() - origin.getY());
         case WEST, EAST -> Math.abs(pos.getZ() - origin.getZ()) + Math.abs(pos.getY() - origin.getY());
         default -> throw new IncompatibleClassChangeError();
      };
   }

   private static int lateralChebyshev5(BlockPos origin, BlockPos pos, Direction face) {
      return switch (face) {
         case UP, DOWN -> Math.max(Math.abs(pos.getX() - origin.getX()), Math.abs(pos.getZ() - origin.getZ()));
         case NORTH, SOUTH -> Math.max(Math.abs(pos.getX() - origin.getX()), Math.abs(pos.getY() - origin.getY()));
         case WEST, EAST -> Math.max(Math.abs(pos.getZ() - origin.getZ()), Math.abs(pos.getY() - origin.getY()));
         default -> throw new IncompatibleClassChangeError();
      };
   }

   private static class BreakJob {
      final ServerLevel level;
      final UUID playerId;
      final List<BlockPos> targets;
      int index = 0;

      BreakJob(ServerLevel level, UUID playerId, List<BlockPos> targets) {
         this.level = level;
         this.playerId = playerId;
         this.targets = targets;
      }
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
}
