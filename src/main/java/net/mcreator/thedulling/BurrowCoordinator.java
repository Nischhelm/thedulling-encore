package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class BurrowCoordinator {
   private static final Map<BurrowCoordinator.TargetKey, ArrayList<BurrowCoordinator.Reservation>> RESERVATIONS = new HashMap<>();

   private BurrowCoordinator() {
   }

   public static void prune(ServerLevel level) {
      if (level != null) {
         long now = level.getGameTime();
         Iterator<Entry<BurrowCoordinator.TargetKey, ArrayList<BurrowCoordinator.Reservation>>> iterator = RESERVATIONS.entrySet().iterator();

         while (iterator.hasNext()) {
            Entry<BurrowCoordinator.TargetKey, ArrayList<BurrowCoordinator.Reservation>> entry = iterator.next();
            entry.getValue().removeIf(reservation -> reservation.expireTick <= now);
            if (entry.getValue().isEmpty()) {
               iterator.remove();
            }
         }
      }
   }

   public static void clearOwner(UUID ownerUuid) {
      if (ownerUuid != null) {
         Iterator<Entry<BurrowCoordinator.TargetKey, ArrayList<BurrowCoordinator.Reservation>>> iterator = RESERVATIONS.entrySet().iterator();

         while (iterator.hasNext()) {
            Entry<BurrowCoordinator.TargetKey, ArrayList<BurrowCoordinator.Reservation>> entry = iterator.next();
            entry.getValue().removeIf(reservation -> ownerUuid.equals(reservation.ownerUuid));
            if (entry.getValue().isEmpty()) {
               iterator.remove();
            }
         }
      }
   }

   public static BurrowCoordinator.Plan reserve(
      ServerLevel level, Entity owner, LivingEntity target, List<BlockPos> candidateGrounds, int telegraphTicks, int chainBufferTicks, int separationBlocks
   ) {
      if (level != null && owner != null && target != null && candidateGrounds != null && !candidateGrounds.isEmpty()) {
         prune(level);
         long now = level.getGameTime();
         UUID ownerUuid = owner.getUUID();
         BurrowCoordinator.TargetKey key = new BurrowCoordinator.TargetKey(level, target);
         ArrayList<BurrowCoordinator.Reservation> list = RESERVATIONS.computeIfAbsent(key, unused -> new ArrayList<>());

         for (BurrowCoordinator.Reservation reservation : list) {
            if (ownerUuid.equals(reservation.ownerUuid) && now <= reservation.emergeTick) {
               int delay = (int)Math.max(0L, reservation.telegraphStartTick - now);
               return new BurrowCoordinator.Plan(true, reservation.ground, delay);
            }
         }

         for (BlockPos candidate : candidateGrounds) {
            if (candidate != null && !hasNearbyReservation(list, ownerUuid, candidate, separationBlocks)) {
               return addReservation(list, ownerUuid, candidate, now, 0, telegraphTicks, chainBufferTicks);
            }
         }

         BlockPos bestGround = candidateGrounds.get(0);
         long bestAllowedStart = Long.MAX_VALUE;

         for (BlockPos candidatex : candidateGrounds) {
            if (candidatex != null) {
               long allowedStart = now;

               for (BurrowCoordinator.Reservation reservationx : list) {
                  if (!ownerUuid.equals(reservationx.ownerUuid) && tooClose(candidatex, reservationx.ground, separationBlocks)) {
                     allowedStart = Math.max(allowedStart, reservationx.emergeTick + (long)chainBufferTicks);
                  }
               }

               if (allowedStart < bestAllowedStart) {
                  bestAllowedStart = allowedStart;
                  bestGround = candidatex;
               }
            }
         }

         int delay = (int)Math.max(1L, bestAllowedStart - now);
         return addReservation(list, ownerUuid, bestGround, now, delay, telegraphTicks, chainBufferTicks);
      } else {
         return BurrowCoordinator.Plan.FAIL;
      }
   }

   private static BurrowCoordinator.Plan addReservation(
      ArrayList<BurrowCoordinator.Reservation> list, UUID ownerUuid, BlockPos ground, long now, int delayTicks, int telegraphTicks, int chainBufferTicks
   ) {
      long telegraphStart = now + (long)Math.max(0, delayTicks);
      long emergeTick = telegraphStart + (long)Math.max(1, telegraphTicks);
      long expireTick = emergeTick + (long)Math.max(1, chainBufferTicks) + 40L;
      list.add(new BurrowCoordinator.Reservation(ownerUuid, ground, telegraphStart, emergeTick, expireTick));
      return new BurrowCoordinator.Plan(true, ground.immutable(), Math.max(0, delayTicks));
   }

   private static boolean hasNearbyReservation(ArrayList<BurrowCoordinator.Reservation> list, UUID ownerUuid, BlockPos candidate, int separationBlocks) {
      for (BurrowCoordinator.Reservation reservation : list) {
         if (!ownerUuid.equals(reservation.ownerUuid) && tooClose(candidate, reservation.ground, separationBlocks)) {
            return true;
         }
      }

      return false;
   }

   private static boolean tooClose(BlockPos a, BlockPos b, int separationBlocks) {
      if (a != null && b != null) {
         int separation = Math.max(1, separationBlocks);
         int dx = a.getX() - b.getX();
         int dz = a.getZ() - b.getZ();
         return dx * dx + dz * dz <= separation * separation;
      } else {
         return false;
      }
   }

   public static final class Plan {
      public static final BurrowCoordinator.Plan FAIL = new BurrowCoordinator.Plan(false, null, 0);
      public final boolean success;
      public final BlockPos ground;
      public final int delayTicks;

      private Plan(boolean success, BlockPos ground, int delayTicks) {
         this.success = success;
         this.ground = ground;
         this.delayTicks = delayTicks;
      }
   }

   private static final class Reservation {
      private final UUID ownerUuid;
      private final BlockPos ground;
      private final long telegraphStartTick;
      private final long emergeTick;
      private final long expireTick;

      private Reservation(UUID ownerUuid, BlockPos ground, long telegraphStartTick, long emergeTick, long expireTick) {
         this.ownerUuid = ownerUuid;
         this.ground = ground.immutable();
         this.telegraphStartTick = telegraphStartTick;
         this.emergeTick = emergeTick;
         this.expireTick = expireTick;
      }
   }

   private static final class TargetKey {
      private final ResourceLocation dimension;
      private final UUID targetUuid;

      private TargetKey(ServerLevel level, LivingEntity target) {
         this.dimension = level.dimension().location();
         this.targetUuid = target.getUUID();
      }

      @Override
      public boolean equals(Object obj) {
         if (this == obj) {
            return true;
         } else {
            return !(obj instanceof BurrowCoordinator.TargetKey other)
               ? false
               : Objects.equals(this.dimension, other.dimension) && Objects.equals(this.targetUuid, other.targetUuid);
         }
      }

      @Override
      public int hashCode() {
         return Objects.hash(this.dimension, this.targetUuid);
      }
   }
}
