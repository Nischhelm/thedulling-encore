package net.mcreator.thedulling;

import java.lang.reflect.Field;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.block.SeamlessPortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.registries.ForgeRegistries;

public class PortalTacticsGoal extends Goal {
   protected static final int PORTAL_DURATION_TICKS = 200;
   protected static final int PORTAL_REUSE_WINDOW_TICKS = 200;
   protected static final int PORTAL_STEP_COOLDOWN_TICKS = 100;
   protected static final int ESCAPE_PORTAL_COOLDOWN_TICKS = 220;
   protected static final double ESCAPE_HEALTH_THRESHOLD = 10.0;
   protected static final double ENTRY_SEARCH_RADIUS = 2.0;
   protected static final int EXIT_NEAR_TARGET_RADIUS = 2;
   protected static final int ESCAPE_MIN_DISTANCE = 18;
   protected static final int ESCAPE_MAX_DISTANCE = 26;
   protected static final double ENTRY_WALK_SPEED = 1.45;
   protected static final double ENTRY_PASS_DISTANCE = 1.05;
   protected static final double ENTRY_DIRECT_PUSH = 0.105;
   protected static final double ENTRY_REACHED_DISTANCE_SQR = 1.0;
   protected static final int RAYCAST_INTERVAL_TICKS = 5;
   protected static final int GROUP_STALE_TICKS = 20;
   private static final Map<UUID, PortalTacticsGoal.TargetGroup> GROUPS_BY_TARGET = new HashMap<>();
   protected final Mob mob;
   protected PortalTacticsGoal.State state = PortalTacticsGoal.State.IDLE;
   protected PortalTacticsGoal.State pendingStart = PortalTacticsGoal.State.IDLE;
   protected int stateTicks = 0;
   protected int portalStepCooldown = 0;
   protected int escapeCooldown = 0;
   protected int lastRaycastTick = -999999;
   protected LivingEntity lastRayTarget = null;
   protected boolean cachedTargetRayBlocked = false;
   protected PortalTacticsGoal.PortalPlacement cachedTargetExit = null;
   protected BlockPos entryPortalPos = null;
   protected BlockPos exitPortalPos = null;
   protected LivingEntity chaseTarget = null;
   protected boolean escapeSequence = false;

   public PortalTacticsGoal(Mob mob) {
      this.mob = mob;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.TARGET));
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public boolean isInterruptable() {
      return this.state == PortalTacticsGoal.State.IDLE || this.state == PortalTacticsGoal.State.CORRIDOR_SHRINK;
   }

   public boolean canUse() {
      if (this.mob.level() instanceof ServerLevel level) {
         if (!this.mob.isAlive()) {
            return false;
         } else {
            this.tickPassiveCooldowns();
            cleanupGroups(level.getGameTime());
            if (this.state != PortalTacticsGoal.State.IDLE) {
               return true;
            } else if (this.isPortalEscapist() && (double)this.mob.getHealth() <= 10.0 && this.escapeCooldown <= 0) {
               this.pendingStart = PortalTacticsGoal.State.SHRINKING_FOR_ESCAPE;
               return true;
            } else {
               LivingEntity target = this.mob.getTarget();
               if (target != null && target.isAlive()) {
                  PortalTacticsGoal.TargetGroup group = this.registerInGroup(level, target);
                  this.refreshTargetRaycast(level, target);
                  if (!this.cachedTargetRayBlocked) {
                     return false;
                  } else if (this.hasAccessibleGroupPortal(level, group)) {
                     this.pendingStart = PortalTacticsGoal.State.SHRINKING_FOR_CHASE;
                     return true;
                  } else if (this.isPortalBum()) {
                     return false;
                  } else if (this.isPortalCrowd() && group.activeCount(level.getGameTime()) < 4) {
                     return false;
                  } else if (!group.isVolunteer(this, level.getGameTime())) {
                     return false;
                  } else if (this.portalStepCooldown <= 0 && this.cachedTargetExit != null) {
                     this.pendingStart = PortalTacticsGoal.State.SHRINKING_FOR_CHASE;
                     return true;
                  } else if (this.usesSizeChangingForCorridors()) {
                     this.pendingStart = PortalTacticsGoal.State.CORRIDOR_SHRINK;
                     return true;
                  } else {
                     return false;
                  }
               } else {
                  return false;
               }
            }
         }
      } else {
         return false;
      }
   }

   public boolean canContinueToUse() {
      return this.mob.isAlive() && this.state != PortalTacticsGoal.State.IDLE;
   }

   public void start() {
      this.state = this.pendingStart;
      this.pendingStart = PortalTacticsGoal.State.IDLE;
      this.stateTicks = 0;
      if (this.state == PortalTacticsGoal.State.SHRINKING_FOR_ESCAPE) {
         this.beginEscape();
      } else if (this.state == PortalTacticsGoal.State.SHRINKING_FOR_CHASE) {
         this.beginChasePortal();
      } else if (this.state == PortalTacticsGoal.State.CORRIDOR_SHRINK) {
         this.chaseTarget = this.mob.getTarget();
         this.requestSmall(20);
      }
   }

   public void stop() {
      if (this.state != PortalTacticsGoal.State.MOVING_TO_ENTRY && this.state != PortalTacticsGoal.State.EXPANDING_AFTER_EXIT) {
         this.stopSmall();
         this.chaseTarget = null;
      }

      if (this.state != PortalTacticsGoal.State.MOVING_TO_ENTRY && this.state != PortalTacticsGoal.State.EXPANDING_AFTER_EXIT) {
         this.state = PortalTacticsGoal.State.IDLE;
         this.pendingStart = PortalTacticsGoal.State.IDLE;
         this.stateTicks = 0;
      }
   }

   public void tick() {
      if (this.mob.level() instanceof ServerLevel level) {
         this.tickPassiveCooldowns();
         cleanupGroups(level.getGameTime());
         this.stateTicks++;
         if (this.state != PortalTacticsGoal.State.SHRINKING_FOR_ESCAPE
            && this.state != PortalTacticsGoal.State.MOVING_TO_ENTRY
            && this.state != PortalTacticsGoal.State.EXPANDING_AFTER_EXIT
            && this.isPortalEscapist()
            && (double)this.mob.getHealth() <= 10.0
            && this.escapeCooldown <= 0) {
            this.beginEscape();
         }

         switch (this.state) {
            case IDLE:
            default:
               break;
            case CORRIDOR_SHRINK:
               this.tickCorridorShrink(level);
               break;
            case SHRINKING_FOR_CHASE:
               this.tickShrinking(level, false);
               break;
            case SHRINKING_FOR_ESCAPE:
               this.tickShrinking(level, true);
               break;
            case MOVING_TO_ENTRY:
               this.tickMovingToEntry(level);
               break;
            case EXPANDING_AFTER_EXIT:
               this.tickExpandingAfterExit(level);
         }
      }
   }

   protected void tickPassiveCooldowns() {
      if (this.portalStepCooldown > 0) {
         this.portalStepCooldown--;
      }

      if (this.escapeCooldown > 0) {
         this.escapeCooldown--;
      }
   }

   protected void tickCorridorShrink(ServerLevel level) {
      LivingEntity target = this.chaseTarget != null && this.chaseTarget.isAlive() ? this.chaseTarget : this.mob.getTarget();
      if (target != null && target.isAlive()) {
         this.chaseTarget = target;
         PortalTacticsGoal.TargetGroup group = this.registerInGroup(level, target);
         this.refreshTargetRaycast(level, target);
         if (!this.cachedTargetRayBlocked) {
            this.stopSmall();
            this.state = PortalTacticsGoal.State.IDLE;
            this.chaseTarget = null;
         } else {
            this.requestSmall(20);
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.isSmallEnough()) {
               this.mob.getNavigation().moveTo(target, 1.18);
            }

            if (this.hasAccessibleGroupPortal(level, group)) {
               this.beginChasePortal();
            } else {
               if (!this.isPortalBum() && group.isVolunteer(this, level.getGameTime()) && this.portalStepCooldown <= 0 && this.cachedTargetExit != null) {
                  this.beginChasePortal();
               }
            }
         }
      } else {
         this.resetToIdle();
      }
   }

   protected void refreshTargetRaycast(ServerLevel level, LivingEntity target) {
      if (this.lastRayTarget != target || this.mob.tickCount - this.lastRaycastTick >= 5) {
         this.lastRayTarget = target;
         this.lastRaycastTick = this.mob.tickCount;
         this.cachedTargetRayBlocked = this.isRayBlockedByTerrain(level, target);
         this.cachedTargetExit = this.cachedTargetRayBlocked ? this.findTargetExitPlacement(level, target) : null;
      }
   }

   protected boolean isRayBlockedByTerrain(ServerLevel level, LivingEntity target) {
      Vec3 from = this.mob.getEyePosition();
      Vec3 to = target.getEyePosition();
      HitResult hit = level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, this.mob));
      return hit.getType() == Type.MISS ? false : hit.getLocation().distanceToSqr(to) > 2.25;
   }

   protected void beginChasePortal() {
      this.chaseTarget = this.mob.getTarget();
      this.state = PortalTacticsGoal.State.SHRINKING_FOR_CHASE;
      this.stateTicks = 0;
      this.escapeSequence = false;
      this.requestSmall(20);
      this.mob.getNavigation().stop();
   }

   protected void beginEscape() {
      this.chaseTarget = null;
      this.mob.setTarget(null);
      this.mob.getNavigation().stop();
      this.state = PortalTacticsGoal.State.SHRINKING_FOR_ESCAPE;
      this.stateTicks = 0;
      this.escapeSequence = true;
      this.onEscapeBegin();
      this.requestSmall(20);
   }

   protected void tickShrinking(ServerLevel level, boolean escape) {
      this.requestSmall(8);
      this.mob.getNavigation().stop();
      if (!escape && this.chaseTarget != null) {
         this.mob.getLookControl().setLookAt(this.chaseTarget, 30.0F, 30.0F);
      }

      if (this.isSmallEnough() || this.stateTicks >= 16) {
         boolean ready;
         if (escape) {
            ready = this.createEscapePortals(level);
         } else {
            ready = this.acquireOrCreateGroupChasePortal(level);
         }

         if (!ready) {
            this.resetAfterFailure();
         } else {
            this.portalStepCooldown = 100;
            this.state = PortalTacticsGoal.State.MOVING_TO_ENTRY;
            this.stateTicks = 0;
         }
      }
   }

   protected boolean acquireOrCreateGroupChasePortal(ServerLevel level) {
      LivingEntity target = this.chaseTarget != null && this.chaseTarget.isAlive() ? this.chaseTarget : this.mob.getTarget();
      if (target != null && target.isAlive()) {
         PortalTacticsGoal.TargetGroup group = this.registerInGroup(level, target);
         if (this.hasAccessibleGroupPortal(level, group)) {
            this.entryPortalPos = group.entryPortalPos;
            this.exitPortalPos = group.exitPortalPos;
            return true;
         } else if (this.isPortalBum()) {
            return false;
         } else if (this.isPortalCrowd() && group.activeCount(level.getGameTime()) < 4) {
            return false;
         } else if (!group.isVolunteer(this, level.getGameTime())) {
            return false;
         } else {
            return this.portalStepCooldown <= 0 && this.cachedTargetExit != null ? this.createChasePortals(level, group, target) : false;
         }
      } else {
         return false;
      }
   }

   protected boolean createChasePortals(ServerLevel level, PortalTacticsGoal.TargetGroup group, LivingEntity target) {
      PortalTacticsGoal.PortalPlacement entry = this.findEntryPlacement(level);
      PortalTacticsGoal.PortalPlacement exit = this.cachedTargetExit != null ? this.cachedTargetExit : this.findTargetExitPlacement(level, target);
      if (entry != null && exit != null) {
         this.chaseTarget = target;
         boolean created = this.createTimedPortalPair(level, entry, exit, false);
         if (created) {
            group.setSharedPortal(entry.pos(), exit.pos(), level.getGameTime() + 200L);
         }

         return created;
      } else {
         return false;
      }
   }

   protected boolean createEscapePortals(ServerLevel level) {
      PortalTacticsGoal.PortalPlacement entry = this.findEntryPlacement(level);
      PortalTacticsGoal.PortalPlacement exit = this.findEscapeExitPlacement(level);
      return entry != null && exit != null ? this.createTimedPortalPair(level, entry, exit, true) : false;
   }

   protected boolean createTimedPortalPair(
      ServerLevel level, PortalTacticsGoal.PortalPlacement entry, PortalTacticsGoal.PortalPlacement exit, boolean escapePortal
   ) {
      SeamlessPortalManager.Result result = SeamlessPortalManager.createLinkedPair(
         level,
         SeamlessPortalManager.PortalSpec.of(entry.pos(), entry.facing(), Direction.NORTH),
         SeamlessPortalManager.PortalSpec.of(exit.pos(), exit.facing(), Direction.NORTH),
         SeamlessPortalManager.Settings.temporary(200L)
            .replaceNonPortalBlocks(false)
            .replaceExistingPortals(true)
            .clearExistingLinks(true)
            .privatePortals(this.shouldCreatePrivatePortals())
      );
      if (!result.success()) {
         return false;
      } else {
         this.entryPortalPos = entry.pos();
         this.exitPortalPos = exit.pos();
         this.playPortalSound(level, entry.pos());
         this.playPortalSound(level, exit.pos());
         return true;
      }
   }

   protected void tickMovingToEntry(ServerLevel level) {
      this.requestSmall(8);
      this.mob.setTarget(null);
      this.mob.getNavigation().stop();
      if (this.entryPortalPos == null || this.exitPortalPos == null) {
         this.resetAfterFailure();
      } else if (this.hasExitedPortal()) {
         this.stopSmall();
         this.mob.getNavigation().stop();
         this.onAfterPortalExit(level, this.escapeSequence);
         this.state = PortalTacticsGoal.State.EXPANDING_AFTER_EXIT;
         this.stateTicks = 0;
      } else if (this.stateTicks > 140) {
         this.resetAfterFailure();
      } else {
         SeamlessPortalMath.PortalPose entryPose = SeamlessPortalMath.poseFromBlock(level, this.entryPortalPos);
         Vec3 passThroughPoint = entryPose.center().subtract(entryPose.normal().scale(1.05));
         Vec3 walkPoint = new Vec3(passThroughPoint.x, this.mob.getY(), passThroughPoint.z);
         this.mob.getLookControl().setLookAt(passThroughPoint.x, passThroughPoint.y, passThroughPoint.z, 30.0F, 30.0F);
         this.mob.getMoveControl().setWantedPosition(walkPoint.x, walkPoint.y, walkPoint.z, 1.45);
         this.forceDirectEntryMotion(walkPoint);
      }
   }

   protected void forceDirectEntryMotion(Vec3 walkPoint) {
      Vec3 delta = walkPoint.subtract(this.mob.position());
      Vec3 flat = new Vec3(delta.x, 0.0, delta.z);
      if (flat.lengthSqr() < 1.0) {
         SeamlessPortalMath.PortalPose entryPose = null;
         if (this.mob.level() instanceof ServerLevel level && this.entryPortalPos != null) {
            entryPose = SeamlessPortalMath.poseFromBlock(level, this.entryPortalPos);
         }

         if (entryPose != null) {
            flat = entryPose.normal().scale(-1.0);
         }
      }

      if (!(flat.lengthSqr() < 1.0E-4)) {
         Vec3 dir = flat.normalize();
         Vec3 old = this.mob.getDeltaMovement();
         double newX = old.x * 0.45 + dir.x * 0.105;
         double newZ = old.z * 0.45 + dir.z * 0.105;
         this.mob.setDeltaMovement(newX, old.y, newZ);
         this.mob.hurtMarked = true;
      }
   }

   protected boolean hasExitedPortal() {
      if (this.exitPortalPos == null) {
         return false;
      } else {
         Vec3 exitCenter = Vec3.atCenterOf(this.exitPortalPos);
         return this.mob.position().distanceToSqr(exitCenter) <= 25.0 && this.stateTicks > 4;
      }
   }

   protected void tickExpandingAfterExit(ServerLevel level) {
      this.stopSmall();
      this.mob.getNavigation().stop();
      if (this.isFullSizeAgain()) {
         this.onExpandFinished(level, this.escapeSequence);
         if (!this.escapeSequence && this.chaseTarget != null && this.chaseTarget.isAlive()) {
            this.mob.setTarget(this.chaseTarget);
         }

         this.escapeCooldown = 220;
         this.resetToIdle();
      }
   }

   protected void resetAfterFailure() {
      this.stopSmall();
      this.mob.getNavigation().stop();
      if (!this.escapeSequence && this.chaseTarget != null && this.chaseTarget.isAlive()) {
         this.mob.setTarget(this.chaseTarget);
      }

      this.portalStepCooldown = 60;
      this.escapeCooldown = 80;
      this.resetToIdle();
   }

   protected void resetToIdle() {
      this.state = PortalTacticsGoal.State.IDLE;
      this.pendingStart = PortalTacticsGoal.State.IDLE;
      this.stateTicks = 0;
      this.entryPortalPos = null;
      this.exitPortalPos = null;
      this.chaseTarget = null;
      this.escapeSequence = false;
   }

   protected PortalTacticsGoal.PortalPlacement findEntryPlacement(ServerLevel level) {
      BlockPos origin = this.mob.blockPosition();
      PortalTacticsGoal.PortalPlacement best = null;
      double bestDistance = Double.MAX_VALUE;
      int r = (int)Math.ceil(2.0);

      for (int y = -1; y <= 1; y++) {
         for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
               BlockPos pos = origin.offset(x, y, z);
               if (!pos.equals(origin) && !(pos.distSqr(origin) > 5.0) && this.canPlaceUprightPortalAt(level, pos) && this.canReachBlock(pos)) {
                  Direction facing = this.horizontalDirectionFromTo(Vec3.atCenterOf(pos), this.mob.position());
                  double distance = pos.distSqr(origin);
                  if (distance < bestDistance) {
                     bestDistance = distance;
                     best = new PortalTacticsGoal.PortalPlacement(pos.immutable(), facing);
                  }
               }
            }
         }
      }

      return best;
   }

   protected PortalTacticsGoal.PortalPlacement findTargetExitPlacement(ServerLevel level, LivingEntity target) {
      BlockPos origin = target.blockPosition();
      PortalTacticsGoal.PortalPlacement best = null;
      double bestDistance = Double.MAX_VALUE;

      for (int y = -2; y <= 2; y++) {
         for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
               BlockPos pos = origin.offset(x, y, z);
               if (this.canPlaceUprightPortalAt(level, pos)) {
                  Direction facing = this.horizontalDirectionFromTo(Vec3.atCenterOf(pos), target.position());
                  double distance = pos.distSqr(origin);
                  if (distance < bestDistance) {
                     bestDistance = distance;
                     best = new PortalTacticsGoal.PortalPlacement(pos.immutable(), facing);
                  }
               }
            }
         }
      }

      return best;
   }

   protected PortalTacticsGoal.PortalPlacement findEscapeExitPlacement(ServerLevel level) {
      BlockPos origin = this.mob.blockPosition();
      Vec3 originCenter = Vec3.atCenterOf(origin);
      double minSqr = 324.0;
      double maxSqr = 676.0;

      for (int attempt = 0; attempt < 96; attempt++) {
         double angle = this.mob.getRandom().nextDouble() * Math.PI * 2.0;
         double distance = 18.0 + this.mob.getRandom().nextDouble() * 8.0;
         int x = origin.getX() + (int)Math.round(Math.cos(angle) * distance);
         int z = origin.getZ() + (int)Math.round(Math.sin(angle) * distance);
         BlockPos found = this.findStandableNearY(level, x, z, origin.getY());
         if (found != null) {
            Vec3 foundCenter = Vec3.atCenterOf(found);
            double horizontalDistanceSqr = horizontalDistanceSqr(originCenter, foundCenter);
            if (!(horizontalDistanceSqr < minSqr) && !(horizontalDistanceSqr > maxSqr + 4.0)) {
               Direction facing = this.horizontalDirectionFromVector(foundCenter.subtract(originCenter));
               return new PortalTacticsGoal.PortalPlacement(found.immutable(), facing);
            }
         }
      }

      return null;
   }

   protected BlockPos findStandableNearY(ServerLevel level, int x, int z, int yCenter) {
      for (int dy = 8; dy >= -8; dy--) {
         BlockPos pos = new BlockPos(x, yCenter + dy, z);
         if (this.canPlaceUprightPortalAt(level, pos)) {
            return pos;
         }
      }

      return null;
   }

   protected boolean canPlaceUprightPortalAt(ServerLevel level, BlockPos pos) {
      if (!level.isLoaded(pos)) {
         return false;
      } else {
         BlockState below = level.getBlockState(pos.below());
         if (!below.isFaceSturdy(level, pos.below(), Direction.UP)) {
            return false;
         } else if (!level.getBlockState(pos).isAir()) {
            return false;
         } else {
            return !level.getBlockState(pos.above()).isAir() ? false : this.hasOneBlockMotionClearance(level, pos);
         }
      }
   }

   protected boolean hasOneBlockMotionClearance(ServerLevel level, BlockPos pos) {
      for (int y = 0; y <= 1; y++) {
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               if (dx != 0 || dz != 0) {
                  BlockPos check = pos.offset(dx, y, dz);
                  if (this.isMotionBlocking(level, check)) {
                     return false;
                  }
               }
            }
         }
      }

      return true;
   }

   protected boolean isMotionBlocking(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return !state.getCollisionShape(level, pos).isEmpty();
   }

   protected boolean canReachBlock(BlockPos pos) {
      if (this.mob.blockPosition().distSqr(pos) <= 8.0) {
         return true;
      } else {
         Path path = this.mob.getNavigation().createPath(pos, 0);
         return path != null && path.canReach();
      }
   }

   protected boolean hasAccessibleGroupPortal(ServerLevel level, PortalTacticsGoal.TargetGroup group) {
      return group != null && group.hasActivePortal(level, level.getGameTime()) && this.canReachBlock(group.entryPortalPos);
   }

   protected PortalTacticsGoal.TargetGroup registerInGroup(ServerLevel level, LivingEntity target) {
      PortalTacticsGoal.TargetGroup group = GROUPS_BY_TARGET.computeIfAbsent(target.getUUID(), PortalTacticsGoal.TargetGroup::new);
      group.register(this, target, level.getGameTime());
      return group;
   }

   protected static void cleanupGroups(long gameTime) {
      Iterator<Entry<UUID, PortalTacticsGoal.TargetGroup>> iterator = GROUPS_BY_TARGET.entrySet().iterator();

      while (iterator.hasNext()) {
         PortalTacticsGoal.TargetGroup group = iterator.next().getValue();
         group.cleanup(gameTime);
         if (group.members.isEmpty() && (group.entryPortalPos == null || gameTime > group.sharedPortalExpireAt)) {
            iterator.remove();
         }
      }
   }

   protected boolean isPortalEscapist() {
      return this.getPublicBoolean("PortalEscapist", true);
   }

   protected boolean isPortalCrowd() {
      return this.getPublicBoolean("PortalCrowd", false);
   }

   protected boolean isPortalBum() {
      return this.getPublicBoolean("PortalBum", false);
   }

   protected boolean getPublicBoolean(String fieldName, boolean defaultValue) {
      try {
         Field field = this.mob.getClass().getField(fieldName);
         if (field.getType() == boolean.class) {
            return field.getBoolean(this.mob);
         } else if (field.getType() == Boolean.class) {
            Boolean value = (Boolean)field.get(this.mob);
            return value == null ? defaultValue : value;
         } else {
            return defaultValue;
         }
      } catch (NoSuchFieldException var5) {
         return defaultValue;
      } catch (IllegalAccessException var6) {
         return defaultValue;
      }
   }

   protected boolean canVolunteerForGroup(PortalTacticsGoal.TargetGroup group, long gameTime) {
      if (this.isPortalBum()) {
         return false;
      } else {
         return this.isPortalCrowd() && group.activeCount(gameTime) < 4
            ? false
            : !this.shouldCreatePrivatePortals() || !group.hasMemberThatCannotUsePrivatePortal(gameTime);
      }
   }

   protected boolean usesSizeChangingForCorridors() {
      return false;
   }

   protected void requestSmall(int ticks) {
   }

   protected void stopSmall() {
   }

   protected boolean isSmallEnough() {
      return true;
   }

   protected boolean isFullSizeAgain() {
      return true;
   }

   protected boolean shouldCreatePrivatePortals() {
      return false;
   }

   protected void onEscapeBegin() {
   }

   protected void onAfterPortalExit(ServerLevel level, boolean escape) {
   }

   protected void onExpandFinished(ServerLevel level, boolean escape) {
   }

   protected static double horizontalDistanceSqr(Vec3 a, Vec3 b) {
      double dx = a.x - b.x;
      double dz = a.z - b.z;
      return dx * dx + dz * dz;
   }

   protected Direction horizontalDirectionFromTo(Vec3 from, Vec3 to) {
      return this.horizontalDirectionFromVector(to.subtract(from));
   }

   protected Direction horizontalDirectionFromVector(Vec3 vector) {
      if (Math.abs(vector.x) >= Math.abs(vector.z)) {
         return vector.x >= 0.0 ? Direction.EAST : Direction.WEST;
      } else {
         return vector.z >= 0.0 ? Direction.SOUTH : Direction.NORTH;
      }
   }

   protected void playPortalSound(ServerLevel level, BlockPos pos) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "portal"));
      if (sound != null) {
         float pitch = 0.9F + this.mob.getRandom().nextFloat() * 0.2F;
         level.playSound(null, pos, sound, SoundSource.HOSTILE, 1.25F, pitch);
      }
   }

   protected static record PortalPlacement(BlockPos pos, Direction facing) {
   }

   protected static enum State {
      IDLE,
      CORRIDOR_SHRINK,
      SHRINKING_FOR_CHASE,
      SHRINKING_FOR_ESCAPE,
      MOVING_TO_ENTRY,
      EXPANDING_AFTER_EXIT;
   }

   protected static final class TargetGroup {
      private final UUID targetUuid;
      private final Map<Integer, PortalTacticsGoal.TargetGroup.MemberRecord> members = new HashMap<>();
      private BlockPos entryPortalPos = null;
      private BlockPos exitPortalPos = null;
      private long sharedPortalExpireAt = -1L;

      private TargetGroup(UUID targetUuid) {
         this.targetUuid = targetUuid;
      }

      private void register(PortalTacticsGoal goal, LivingEntity target, long gameTime) {
         if (target != null && target.isAlive() && target.getUUID().equals(this.targetUuid)) {
            this.members.put(goal.mob.getId(), new PortalTacticsGoal.TargetGroup.MemberRecord(goal, gameTime));
            this.cleanup(gameTime);
         }
      }

      private void cleanup(long gameTime) {
         Iterator<Entry<Integer, PortalTacticsGoal.TargetGroup.MemberRecord>> iterator = this.members.entrySet().iterator();

         while (iterator.hasNext()) {
            PortalTacticsGoal.TargetGroup.MemberRecord record = iterator.next().getValue();
            PortalTacticsGoal goal = record.goal();
            if (gameTime - record.lastSeenGameTime() <= 20L && goal != null && goal.mob.isAlive()) {
               LivingEntity target = goal.mob.getTarget();
               if (goal.state != PortalTacticsGoal.State.MOVING_TO_ENTRY
                  && goal.state != PortalTacticsGoal.State.EXPANDING_AFTER_EXIT
                  && goal.state != PortalTacticsGoal.State.SHRINKING_FOR_CHASE
                  && (target == null || !target.isAlive() || !target.getUUID().equals(this.targetUuid))) {
                  iterator.remove();
               }
            } else {
               iterator.remove();
            }
         }
      }

      private int activeCount(long gameTime) {
         this.cleanup(gameTime);
         return this.members.size();
      }

      private boolean isVolunteer(PortalTacticsGoal goal, long gameTime) {
         this.cleanup(gameTime);
         PortalTacticsGoal chosen = null;
         int bestId = Integer.MAX_VALUE;

         for (PortalTacticsGoal.TargetGroup.MemberRecord record : this.members.values()) {
            PortalTacticsGoal candidate = record.goal();
            if (candidate != null && candidate.canVolunteerForGroup(this, gameTime)) {
               int id = candidate.mob.getId();
               if (id < bestId) {
                  bestId = id;
                  chosen = candidate;
               }
            }
         }

         return chosen == goal;
      }

      private boolean hasMemberThatCannotUsePrivatePortal(long gameTime) {
         this.cleanup(gameTime);

         for (PortalTacticsGoal.TargetGroup.MemberRecord record : this.members.values()) {
            PortalTacticsGoal goal = record.goal();
            if (goal != null && !SeamlessPortalPermissions.canUsePrivatePortal(goal.mob)) {
               return true;
            }
         }

         return false;
      }

      private void setSharedPortal(BlockPos entry, BlockPos exit, long expireAtGameTime) {
         this.entryPortalPos = entry.immutable();
         this.exitPortalPos = exit.immutable();
         this.sharedPortalExpireAt = expireAtGameTime;
      }

      private boolean hasActivePortal(ServerLevel level, long gameTime) {
         if (this.entryPortalPos == null || this.exitPortalPos == null) {
            return false;
         } else {
            return gameTime > this.sharedPortalExpireAt
               ? false
               : this.isPortalBlock(level, this.entryPortalPos) && this.isPortalBlock(level, this.exitPortalPos);
         }
      }

      private boolean isPortalBlock(ServerLevel level, BlockPos pos) {
         return pos != null && level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof SeamlessPortalBlock;
      }

      private static record MemberRecord(PortalTacticsGoal goal, long lastSeenGameTime) {
      }
   }
}
