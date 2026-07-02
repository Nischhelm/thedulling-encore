package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.block.SeamlessPortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class SeamlessPortalEvents {
   private static final int PLAYER_TELEPORT_COOLDOWN_TICKS = 3;
   private static final int NON_PLAYER_TELEPORT_COOLDOWN_TICKS = 9;
   private static final double PORTAL_SCAN_PADDING = 8.0;
   private static final double EXIT_EPSILON = 0.18;
   private static final double NON_PLAYER_EXIT_POSITION_SHOVE = 0.42;
   private static final double NON_PLAYER_EXIT_VELOCITY_SHOVE = 0.2;
   private static final double TOUCH_ENTRY_MARGIN = 0.32;
   private static final double MIN_ENTRY_DOT = 5.0E-4;
   private static final Map<UUID, Integer> teleportCooldowns = new HashMap<>();
   private static final Map<UUID, Vec3> previousReferences = new HashMap<>();
   private static final Map<UUID, Vec3> seenReferencesThisTick = new HashMap<>();
   private static final Set<UUID> teleportedThisTick = new HashSet<>();

   private SeamlessPortalEvents() {
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            tickCooldowns();
            seenReferencesThisTick.clear();
            teleportedThisTick.clear();
            SeamlessPortalData data = SeamlessPortalData.get(server);

            for (ServerLevel level : server.getAllLevels()) {
               Set<String> checkedDirections = new HashSet<>();

               for (Entry<SeamlessPortalData.PortalRef, SeamlessPortalData.PortalRef> link : data.linksInDimension(level.dimension().location())) {
                  BlockPos a = link.getKey().pos();
                  BlockPos b = link.getValue().pos();
                  if (isValidPortalBlock(level, a) && isValidPortalBlock(level, b)) {
                     checkDirectionalLink(level, a, b, checkedDirections, data);
                     checkDirectionalLink(level, b, a, checkedDirections, data);
                  }
               }
            }

            commitSeenReferences();
            cleanupPreviousReferences(server);
            seenReferencesThisTick.clear();
            teleportedThisTick.clear();
         }
      }
   }

   private static void checkDirectionalLink(ServerLevel level, BlockPos fromPos, BlockPos toPos, Set<String> checkedDirections, SeamlessPortalData data) {
      String key = level.dimension().location() + ":" + fromPos.asLong() + ">" + toPos.asLong();
      if (checkedDirections.add(key)) {
         checkPortal(level, fromPos, toPos, data);
      }
   }

   private static void checkPortal(ServerLevel level, BlockPos fromPos, BlockPos toPos, SeamlessPortalData data) {
      SeamlessPortalMath.PortalPose fromPose = SeamlessPortalMath.poseFromBlock(level, fromPos);
      SeamlessPortalMath.PortalPose toPose = SeamlessPortalMath.poseFromBlock(level, toPos);
      boolean privatePortal = data.isPrivate(level, fromPos) || data.isPrivate(level, toPos);
      AABB scanBox = SeamlessPortalMath.portalAabb(fromPose, 8.0);

      for (ServerPlayer player : level.players()) {
         if (scanBox.intersects(player.getBoundingBox())) {
            tryTeleportEntity(level, player, fromPose, toPose, privatePortal);
         }
      }

      for (Entity entity : level.getEntitiesOfClass(Entity.class, scanBox, entityx -> !(entityx instanceof ServerPlayer))) {
         tryTeleportEntity(level, entity, fromPose, toPose, privatePortal);
      }
   }

   private static void tryTeleportEntity(
      ServerLevel level, Entity entity, SeamlessPortalMath.PortalPose fromPose, SeamlessPortalMath.PortalPose toPose, boolean privatePortal
   ) {
      if (canTeleportEntity(entity, privatePortal)) {
         UUID uuid = entity.getUUID();
         Vec3 currentReference = entityReference(entity);
         if (!teleportedThisTick.contains(uuid)) {
            seenReferencesThisTick.put(uuid, currentReference);
         }

         if (!teleportCooldowns.containsKey(uuid)) {
            Vec3 previousReference = previousReferences.get(uuid);
            if (previousReference == null) {
               previousReference = fallbackPreviousReference(entity, currentReference);
            }

            SeamlessPortalEvents.Crossing crossing = findCrossing(entity, fromPose, previousReference, currentReference);
            if (crossing != null) {
               teleportEntity(level, entity, fromPose, toPose, previousReference, currentReference, crossing);
            }
         }
      }
   }

   private static Vec3 entityReference(Entity entity) {
      AABB box = entity.getBoundingBox();
      return new Vec3((box.minX + box.maxX) * 0.5, (box.minY + box.maxY) * 0.5, (box.minZ + box.maxZ) * 0.5);
   }

   private static Vec3 fallbackPreviousReference(Entity entity, Vec3 currentReference) {
      Vec3 currentBase = entity.position();
      Vec3 currentOffset = currentReference.subtract(currentBase);
      Vec3 oldBase = new Vec3(entity.xo, entity.yo, entity.zo);
      if (oldBase.distanceToSqr(currentBase) > 1.0E-7) {
         return oldBase.add(currentOffset);
      } else {
         Vec3 velocity = entity.getDeltaMovement();
         return velocity.lengthSqr() > 1.0E-7 ? currentReference.subtract(velocity) : currentReference;
      }
   }

   private static SeamlessPortalEvents.Crossing findCrossing(Entity entity, SeamlessPortalMath.PortalPose pose, Vec3 previousReference, Vec3 currentReference) {
      Vec3 movement = currentReference.subtract(previousReference);
      SeamlessPortalEvents.Crossing exactCrossing = findExactPlaneCrossing(pose, previousReference, currentReference, movement);
      return exactCrossing != null ? exactCrossing : findTouchEntryCrossing(entity, pose, currentReference, movement);
   }

   private static SeamlessPortalEvents.Crossing findExactPlaneCrossing(
      SeamlessPortalMath.PortalPose pose, Vec3 previousReference, Vec3 currentReference, Vec3 movement
   ) {
      if (movement.lengthSqr() < 1.0E-7) {
         return null;
      } else {
         double planeMovement = movement.dot(pose.normal());
         if (Math.abs(planeMovement) < 5.0E-4) {
            return null;
         } else {
            double previousSide = pose.signedDistance(previousReference);
            double currentSide = pose.signedDistance(currentReference);
            boolean crossedPlane = previousSide > 0.0 && currentSide <= 0.0 || previousSide < 0.0 && currentSide >= 0.0;
            boolean endedVeryCloseToPlane = Math.abs(currentSide) <= 0.16 && Math.abs(planeMovement) >= 5.0E-4;
            if (!crossedPlane && !endedVeryCloseToPlane) {
               return null;
            } else {
               double denominator = previousSide - currentSide;
               double t = Math.abs(denominator) < 1.0E-5 ? 1.0 : previousSide / denominator;
               if (!(t < -0.35) && !(t > 1.35)) {
                  t = clamp(t, 0.0, 1.0);
                  Vec3 crossingReference = previousReference.lerp(currentReference, t);
                  Vec3 localHit = pose.worldToLocalPosition(crossingReference);
                  return !isInsidePortalBounds(pose, localHit, 0.35)
                     ? null
                     : new SeamlessPortalEvents.Crossing(crossingReference, currentReference.subtract(crossingReference));
               } else {
                  return null;
               }
            }
         }
      }
   }

   private static SeamlessPortalEvents.Crossing findTouchEntryCrossing(Entity entity, SeamlessPortalMath.PortalPose pose, Vec3 currentReference, Vec3 movement) {
      double currentSide = pose.signedDistance(currentReference);
      double side = Math.signum(currentSide);
      if (side == 0.0) {
         side = 1.0;
      }

      double halfExtent = halfExtentAlongNormal(entity.getBoundingBox(), pose.normal());
      if (Math.abs(currentSide) > halfExtent + 0.32) {
         return null;
      } else {
         Vec3 planePoint = currentReference.subtract(pose.normal().scale(currentSide));
         Vec3 localHit = pose.worldToLocalPosition(planePoint);
         if (!isInsidePortalBounds(pose, localHit, 0.42)) {
            return null;
         } else if (!isActivelyMovingIntoPortal(entity, pose, side, movement)) {
            return null;
         } else {
            Vec3 syntheticPostCrossing = pose.normal().scale(-side * Math.min(0.24, Math.abs(currentSide) + 0.1));
            return new SeamlessPortalEvents.Crossing(planePoint, syntheticPostCrossing);
         }
      }
   }

   private static boolean isActivelyMovingIntoPortal(Entity entity, SeamlessPortalMath.PortalPose pose, double side, Vec3 movement) {
      if (movement.lengthSqr() > 1.0E-7) {
         double movementDot = movement.dot(pose.normal());
         if (movementDot * side < -5.0E-4) {
            return true;
         }
      }

      Vec3 velocity = entity.getDeltaMovement();
      if (velocity.lengthSqr() > 1.0E-7) {
         double velocityDot = velocity.dot(pose.normal());
         if (velocityDot * side < -5.0E-4) {
            return true;
         }
      }

      return false;
   }

   private static boolean isInsidePortalBounds(SeamlessPortalMath.PortalPose pose, Vec3 localHit, double margin) {
      return Math.abs(localHit.x) <= pose.width() * 0.5 + margin && Math.abs(localHit.y) <= pose.height() * 0.5 + margin;
   }

   private static double halfExtentAlongNormal(AABB box, Vec3 normal) {
      double hx = (box.maxX - box.minX) * 0.5;
      double hy = (box.maxY - box.minY) * 0.5;
      double hz = (box.maxZ - box.minZ) * 0.5;
      return Math.abs(normal.x) * hx + Math.abs(normal.y) * hy + Math.abs(normal.z) * hz;
   }

   private static void teleportEntity(
      ServerLevel level,
      Entity entity,
      SeamlessPortalMath.PortalPose fromPose,
      SeamlessPortalMath.PortalPose toPose,
      Vec3 previousReference,
      Vec3 currentReference,
      SeamlessPortalEvents.Crossing crossing
   ) {
      Vec3 oldBasePosition = entity.position();
      Vec3 referenceOffset = currentReference.subtract(oldBasePosition);
      Vec3 oldVelocity = entity.getDeltaMovement();
      Vec3 transformedCrossingReference = SeamlessPortalMath.transformPosition(crossing.crossingReference(), fromPose, toPose);
      Vec3 transformedPostCrossingMovement = SeamlessPortalMath.transformDirection(crossing.postCrossingMovement(), fromPose, toPose);
      Vec3 newReference = transformedCrossingReference.add(transformedPostCrossingMovement);
      Vec3 transformedFrameMovement = SeamlessPortalMath.transformDirection(currentReference.subtract(previousReference), fromPose, toPose);
      Vec3 newVelocity = SeamlessPortalMath.transformDirection(oldVelocity, fromPose, toPose);
      Vec3 exitDirection = transformedFrameMovement;
      if (transformedFrameMovement.lengthSqr() < 1.0E-6) {
         exitDirection = transformedPostCrossingMovement;
      }

      if (exitDirection.lengthSqr() < 1.0E-6) {
         exitDirection = newVelocity;
      }

      if (exitDirection.lengthSqr() < 1.0E-6) {
         exitDirection = toPose.normal();
      }

      exitDirection = exitDirection.normalize();
      newReference = newReference.add(exitDirection.scale(0.18));
      if (!(entity instanceof ServerPlayer)) {
         newReference = newReference.add(exitDirection.scale(0.42));
         newVelocity = newVelocity.add(exitDirection.scale(0.2));
      }

      Vec3 newBasePosition = newReference.subtract(referenceOffset);
      Vec3 newAim;
      if (entity instanceof Projectile) {
         newAim = newVelocity.lengthSqr() > 1.0E-6 ? newVelocity.normalize() : exitDirection;
      } else {
         newAim = SeamlessPortalMath.transformDirection(entity.getLookAngle(), fromPose, toPose);
         if (newAim.lengthSqr() < 1.0E-6) {
            newAim = exitDirection;
         }

         newAim = newAim.normalize();
      }

      float newYaw = SeamlessPortalMath.yawFromLookVector(newAim);
      float newPitch = SeamlessPortalMath.pitchFromLookVector(newAim);
      entity.fallDistance = 0.0F;
      entity.setOnGround(false);
      if (entity instanceof ServerPlayer player) {
         player.teleportTo(level, newBasePosition.x, newBasePosition.y, newBasePosition.z, newYaw, newPitch);
         player.setDeltaMovement(newVelocity);
         player.hurtMarked = true;
         player.connection.send(new ClientboundSetEntityMotionPacket(player));
      } else {
         entity.moveTo(newBasePosition.x, newBasePosition.y, newBasePosition.z, newYaw, newPitch);
         entity.setDeltaMovement(newVelocity);
         entity.hurtMarked = true;
      }

      entity.xo = newBasePosition.x;
      entity.yo = newBasePosition.y;
      entity.zo = newBasePosition.z;
      entity.setYRot(newYaw);
      entity.setXRot(newPitch);
      entity.yRotO = newYaw;
      entity.xRotO = newPitch;
      if (entity instanceof LivingEntity living) {
         living.setYHeadRot(newYaw);
         living.setYBodyRot(newYaw);
      }

      teleportCooldowns.put(entity.getUUID(), entity instanceof ServerPlayer ? 3 : 9);
      teleportedThisTick.add(entity.getUUID());
      seenReferencesThisTick.remove(entity.getUUID());
      previousReferences.put(entity.getUUID(), entityReference(entity));
   }

   private static boolean canTeleportEntity(Entity entity, boolean privatePortal) {
      if (!entity.isAlive()) {
         return false;
      } else if (!SeamlessPortalPermissions.canUsePortals(entity)) {
         return false;
      } else if (privatePortal && !SeamlessPortalPermissions.canUsePrivatePortal(entity)) {
         return false;
      } else if (entity.isPassenger() || entity.isVehicle()) {
         return false;
      } else {
         return entity.isSpectator() ? false : entity instanceof LivingEntity || entity instanceof Projectile;
      }
   }

   private static boolean isValidPortalBlock(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return state.getBlock() instanceof SeamlessPortalBlock;
   }

   private static void tickCooldowns() {
      Iterator<Entry<UUID, Integer>> iterator = teleportCooldowns.entrySet().iterator();

      while (iterator.hasNext()) {
         Entry<UUID, Integer> entry = iterator.next();
         int remaining = entry.getValue() - 1;
         if (remaining <= 0) {
            iterator.remove();
         } else {
            entry.setValue(remaining);
         }
      }
   }

   private static void commitSeenReferences() {
      for (Entry<UUID, Vec3> entry : seenReferencesThisTick.entrySet()) {
         if (!teleportedThisTick.contains(entry.getKey())) {
            previousReferences.put(entry.getKey(), entry.getValue());
         }
      }
   }

   private static void cleanupPreviousReferences(MinecraftServer server) {
      previousReferences.entrySet().removeIf(entry -> server.getPlayerList().getPlayer(entry.getKey()) == null && !isEntityUuidLoaded(server, entry.getKey()));
   }

   private static boolean isEntityUuidLoaded(MinecraftServer server, UUID uuid) {
      for (ServerLevel level : server.getAllLevels()) {
         Entity entity = level.getEntity(uuid);
         if (entity != null && entity.isAlive()) {
            return true;
         }
      }

      return false;
   }

   private static double clamp(double value, double min, double max) {
      return Math.max(min, Math.min(max, value));
   }

   private static record Crossing(Vec3 crossingReference, Vec3 postCrossingMovement) {
   }
}
