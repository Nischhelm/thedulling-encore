package net.mcreator.thedulling.event;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.entity.IceSpikeEntity;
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
public class IceSpikeScheduler {
   private static final List<IceSpikeScheduler.PendingSpike> PENDING = new ArrayList<>();

   public static void queue(ServerLevel level, double x, int groundY, double z, Entity owner, int delayTicks) {
      PENDING.add(new IceSpikeScheduler.PendingSpike(level.dimension(), x, groundY, z, owner != null ? owner.getUUID() : null, Math.max(0, delayTicks), true));
   }

   public static void queue(ServerLevel level, double x, int groundY, double z, Entity owner, int delayTicks, boolean protectPlayerAllies) {
      PENDING.add(
         new IceSpikeScheduler.PendingSpike(
            level.dimension(), x, groundY, z, owner != null ? owner.getUUID() : null, Math.max(0, delayTicks), protectPlayerAllies
         )
      );
   }

   public static void queueTracked(ServerLevel level, LivingEntity target, Entity owner, int delayTicks) {
      if (target != null) {
         PENDING.add(
            new IceSpikeScheduler.PendingSpike(
               level.dimension(), target.getUUID(), 0.0, 0.0, owner != null ? owner.getUUID() : null, Math.max(0, delayTicks), true
            )
         );
      }
   }

   public static void queueTracked(ServerLevel level, LivingEntity target, Entity owner, int delayTicks, boolean protectPlayerAllies) {
      if (target != null) {
         PENDING.add(
            new IceSpikeScheduler.PendingSpike(
               level.dimension(), target.getUUID(), 0.0, 0.0, owner != null ? owner.getUUID() : null, Math.max(0, delayTicks), protectPlayerAllies
            )
         );
      }
   }

   public static void queueTrackedOffset(
      ServerLevel level, LivingEntity target, double offsetX, double offsetZ, Entity owner, int delayTicks, boolean protectPlayerAllies
   ) {
      if (target != null) {
         PENDING.add(
            new IceSpikeScheduler.PendingSpike(
               level.dimension(), target.getUUID(), offsetX, offsetZ, owner != null ? owner.getUUID() : null, Math.max(0, delayTicks), protectPlayerAllies
            )
         );
      }
   }

   private static Integer findGroundYBelow(ServerLevel level, double x, double z, double startY) {
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);
      int yStart = Mth.floor(startY);
      int minY = level.getMinBuildHeight();

      for (int y = yStart; y >= minY; y--) {
         BlockPos pos = new BlockPos(bx, y, bz);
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
            Iterator<IceSpikeScheduler.PendingSpike> it = PENDING.iterator();

            while (it.hasNext()) {
               IceSpikeScheduler.PendingSpike pending = it.next();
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

                        spawnX = living.getX() + pending.offsetX;
                        spawnZ = living.getZ() + pending.offsetZ;
                        Integer trackedGroundY = findGroundYBelow(level, spawnX, spawnZ, living.getBoundingBox().minY - 0.2);
                        if (trackedGroundY == null) {
                           it.remove();
                           continue;
                        }

                        spawnGroundY = trackedGroundY;
                     }

                     BlockPos supportPos = BlockPos.containing(spawnX, (double)spawnGroundY, spawnZ);
                     BlockState supportState = level.getBlockState(supportPos);
                     if (!supportState.isAir() && supportState.isCollisionShapeFullBlock(level, supportPos)) {
                        IceSpikeEntity spike = new IceSpikeEntity((EntityType<? extends IceSpikeEntity>)ThedullingModEntities.ICE_SPIKE.get(), level);
                        spike.setOrigin(spawnX, spawnGroundY, spawnZ);
                        spike.setProtectPlayerAllies(pending.protectPlayerAllies);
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
      final boolean trackTarget;
      final double offsetX;
      final double offsetZ;
      final boolean protectPlayerAllies;
      int delay;

      PendingSpike(ResourceKey<Level> dimension, double x, int groundY, double z, UUID ownerUUID, int delay, boolean protectPlayerAllies) {
         this.dimension = dimension;
         this.x = x;
         this.groundY = groundY;
         this.z = z;
         this.targetUUID = null;
         this.ownerUUID = ownerUUID;
         this.trackTarget = false;
         this.offsetX = 0.0;
         this.offsetZ = 0.0;
         this.protectPlayerAllies = protectPlayerAllies;
         this.delay = delay;
      }

      PendingSpike(ResourceKey<Level> dimension, UUID targetUUID, double offsetX, double offsetZ, UUID ownerUUID, int delay, boolean protectPlayerAllies) {
         this.dimension = dimension;
         this.x = 0.0;
         this.groundY = 0;
         this.z = 0.0;
         this.targetUUID = targetUUID;
         this.ownerUUID = ownerUUID;
         this.trackTarget = true;
         this.offsetX = offsetX;
         this.offsetZ = offsetZ;
         this.protectPlayerAllies = protectPlayerAllies;
         this.delay = delay;
      }
   }
}
