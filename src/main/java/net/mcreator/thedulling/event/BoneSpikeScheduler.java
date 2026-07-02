package net.mcreator.thedulling.event;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.entity.BoneSpikeEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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
public class BoneSpikeScheduler {
   private static final List<BoneSpikeScheduler.PendingSpike> PENDING = new ArrayList<>();

   public static void queue(ServerLevel level, double x, int groundY, double z, Entity owner, int delayTicks) {
      PENDING.add(new BoneSpikeScheduler.PendingSpike(level.dimension(), x, groundY, z, owner != null ? owner.getUUID() : null, Math.max(0, delayTicks), false));
   }

   public static void queue(ServerLevel level, double x, int groundY, double z, Entity owner, int delayTicks, boolean dullingOwned) {
      PENDING.add(
         new BoneSpikeScheduler.PendingSpike(level.dimension(), x, groundY, z, owner != null ? owner.getUUID() : null, Math.max(0, delayTicks), dullingOwned)
      );
   }

   public static void queueTracked(ServerLevel level, LivingEntity target, Entity owner, int delayTicks, boolean dullingOwned) {
      if (target != null) {
         PENDING.add(
            new BoneSpikeScheduler.PendingSpike(
               level.dimension(), target.getUUID(), owner != null ? owner.getUUID() : null, Math.max(0, delayTicks), dullingOwned
            )
         );
      }
   }

   private static Integer findGroundYBelow(ServerLevel level, LivingEntity target) {
      int x = Mth.floor(target.getX());
      int z = Mth.floor(target.getZ());
      int startY = Mth.floor(target.getBoundingBox().minY - 0.2);
      int minY = level.getMinBuildHeight();

      for (int y = startY; y >= minY; y--) {
         BlockPos pos = new BlockPos(x, y, z);
         if (!level.hasChunkAt(pos)) {
            return null;
         }

         BlockState state = level.getBlockState(pos);
         if (!state.isAir() && state.isCollisionShapeFullBlock(level, pos)) {
            return y;
         }
      }

      return null;
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && !PENDING.isEmpty()) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            Iterator<BoneSpikeScheduler.PendingSpike> it = PENDING.iterator();

            while (it.hasNext()) {
               BoneSpikeScheduler.PendingSpike pending = it.next();
               pending.delay--;
               if (pending.delay <= 0) {
                  ServerLevel level = server.getLevel(pending.dimension);
                  if (level != null) {
                     double spawnX = pending.x;
                     int spawnGroundY = pending.groundY;
                     double spawnZ = pending.z;
                     if (pending.trackTarget) {
                        if (!(level.getEntity(pending.targetUUID) instanceof LivingEntity living) || !living.isAlive()) {
                           it.remove();
                           continue;
                        }

                        Integer trackedGroundY = findGroundYBelow(level, living);
                        if (trackedGroundY == null) {
                           it.remove();
                           continue;
                        }

                        spawnX = living.getX();
                        spawnGroundY = trackedGroundY;
                        spawnZ = living.getZ();
                     }

                     BlockPos supportPos = BlockPos.containing(spawnX, (double)spawnGroundY, spawnZ);
                     BlockState supportState = level.getBlockState(supportPos);
                     if (!supportState.isAir() && supportState.isCollisionShapeFullBlock(level, supportPos)) {
                        BoneSpikeEntity spike = new BoneSpikeEntity((EntityType<? extends BoneSpikeEntity>)ThedullingModEntities.BONE_SPIKE.get(), level);
                        spike.setOrigin(spawnX, spawnGroundY, spawnZ);
                        spike.setDullingOwned(pending.dullingOwned);
                        if (pending.ownerUUID != null) {
                           Entity owner = level.getEntity(pending.ownerUUID);
                           if (owner != null) {
                              spike.setOwner(owner);
                           }
                        }

                        level.addFreshEntity(spike);
                     }
                  }

                  it.remove();
               }
            }
         }
      }
   }

   private static class PendingSpike {
      final ResourceKey<Level> dimension;
      final double x;
      final int groundY;
      final double z;
      final UUID targetUUID;
      final UUID ownerUUID;
      final boolean dullingOwned;
      final boolean trackTarget;
      int delay;

      PendingSpike(ResourceKey<Level> dimension, double x, int groundY, double z, UUID ownerUUID, int delay, boolean dullingOwned) {
         this.dimension = dimension;
         this.x = x;
         this.groundY = groundY;
         this.z = z;
         this.targetUUID = null;
         this.ownerUUID = ownerUUID;
         this.delay = delay;
         this.dullingOwned = dullingOwned;
         this.trackTarget = false;
      }

      PendingSpike(ResourceKey<Level> dimension, UUID targetUUID, UUID ownerUUID, int delay, boolean dullingOwned) {
         this.dimension = dimension;
         this.x = 0.0;
         this.groundY = 0;
         this.z = 0.0;
         this.targetUUID = targetUUID;
         this.ownerUUID = ownerUUID;
         this.delay = delay;
         this.dullingOwned = dullingOwned;
         this.trackTarget = true;
      }
   }
}
