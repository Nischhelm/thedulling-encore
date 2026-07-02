package net.mcreator.thedulling;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.phys.Vec3;

public class FollowYourLeaderGoal extends Goal {
   private final Mob mob;
   private final double speedModifier;
   private final double minFollowDistance;
   private final double leaderSearchRadius;
   private LivingEntity leader;
   private boolean defendingObjective = false;
   private FollowYourLeaderGoal.ObjectiveMode objectiveMode = FollowYourLeaderGoal.ObjectiveMode.NONE;
   private DullingLeaderFollowerManager.KaiserDanceSession kaiserDanceSession = null;
   private LivingEntity danceTurnTarget = null;
   private int repathCooldown = 0;
   private int retargetCooldown = 0;
   private int leaderRecheckCooldown = 0;
   private int danceTargetRecheckCooldown = 0;
   private int dancePathCheckCooldown = 0;
   private int danceDirectAttackCooldown = 0;
   private Vec3 lastPathTarget = null;
   public int pathUpdateTicks = 10;
   public int targetCopyTicks = 5;
   public int leaderRecheckTicks = 60;
   public double injectorProtectionTargetSearchRadius = 32.0;
   public int marchLaneCount = 3;
   public double marchLaneSpacing = 1.65;
   public double marchRowSpacing = 2.25;
   public double marchSpacingPadding = 0.55;
   public double marchArrivalDistance = 1.25;
   public double marchPathRefreshDistance = 0.85;
   public double injectorCircleMinRadius = 3.25;
   public double injectorCirclePadding = 0.85;
   public double injectorCircleArrivalDistance = 1.25;
   public double injectorCirclePathRefreshDistance = 0.85;
   public double kaiserDanceCircleMinRadius = 5.0;
   public double kaiserDanceCirclePadding = 1.05;
   public double kaiserDanceCircleOuterPadding = 1.75;
   public double kaiserDanceCirclePathRefreshDistance = 0.65;
   public double kaiserDanceCircleAngularSpeed = 0.045;
   public double kaiserDanceCircleOrbitLeadTicks = 8.0;
   public double kaiserDanceTargetSearchRadius = 32.0;
   public int kaiserDancePathCheckTicks = 20;
   public int kaiserDanceDirectAttackCooldownTicks = 20;
   public double kaiserDanceAttackSpeedMultiplier = 1.15;

   public FollowYourLeaderGoal(Mob mob) {
      this(mob, 1.0);
   }

   public FollowYourLeaderGoal(Mob mob, double speedModifier) {
      this(mob, speedModifier, 4.0, 48.0);
   }

   public FollowYourLeaderGoal(Mob mob, double speedModifier, double minFollowDistance, double leaderSearchRadius) {
      this.mob = mob;
      this.speedModifier = speedModifier;
      this.minFollowDistance = minFollowDistance;
      this.leaderSearchRadius = leaderSearchRadius;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean canUse() {
      return this.chooseBestObjective();
   }

   public boolean canContinueToUse() {
      if (!(this.mob.level() instanceof ServerLevel serverLevel)) {
         return false;
      } else if (this.objectiveMode == FollowYourLeaderGoal.ObjectiveMode.KAISER_DANCE) {
         if (this.kaiserDanceSession != null) {
            DullingLeaderFollowerManager.KaiserDanceSession refreshed = DullingLeaderFollowerManager.getKaiserDanceSession(
               serverLevel, this.kaiserDanceSession.sessionId
            );
            if (refreshed != null) {
               this.kaiserDanceSession = refreshed;
               return true;
            }
         }

         DullingLeaderFollowerManager.unregisterFollower(this.mob);
         return this.chooseBestObjective();
      } else {
         DullingLeaderFollowerManager.KaiserDanceSession dance = DullingLeaderFollowerManager.chooseKaiserDanceSession(this.mob, this.leaderSearchRadius);
         if (dance != null) {
            DullingLeaderFollowerManager.unregisterFollower(this.mob);
            this.switchToKaiserDance(dance);
            return true;
         } else if (this.defendingObjective) {
            if (this.leader == null || !DullingLeaderFollowerManager.isDefenseObjective(this.leader)) {
               DullingLeaderFollowerManager.unregisterFollower(this.mob);
               this.leader = DullingLeaderFollowerManager.chooseDefenseObjectiveToProtect(this.mob, this.leaderSearchRadius);
               if (this.leader != null) {
                  this.switchToDefenseObjective(this.leader);
                  return true;
               }

               this.leader = DullingLeaderFollowerManager.chooseLeaderFor(this.mob, this.leaderSearchRadius);
               if (this.leader != null) {
                  this.switchToLeader(this.leader);
               }
            }

            return this.leader != null;
         } else {
            LivingEntity defenseObjective = DullingLeaderFollowerManager.chooseDefenseObjectiveToProtect(this.mob, this.leaderSearchRadius);
            if (defenseObjective != null) {
               DullingLeaderFollowerManager.unregisterFollower(this.mob);
               this.switchToDefenseObjective(defenseObjective);
               return true;
            } else {
               if (this.leader == null || !DullingLeaderFollowerManager.isViableLeader(this.leader)) {
                  DullingLeaderFollowerManager.unregisterFollower(this.mob);
                  this.leader = DullingLeaderFollowerManager.chooseLeaderFor(this.mob, this.leaderSearchRadius);
                  if (this.leader != null) {
                     this.switchToLeader(this.leader);
                  }
               }

               return this.leader != null;
            }
         }
      }
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public boolean isInterruptable() {
      return true;
   }

   public void start() {
      this.repathCooldown = 0;
      this.retargetCooldown = 0;
      this.danceTargetRecheckCooldown = 0;
      this.dancePathCheckCooldown = 0;
      this.danceDirectAttackCooldown = 0;
      this.lastPathTarget = null;
      this.leaderRecheckCooldown = this.mob.getRandom().nextInt(Math.max(1, this.leaderRecheckTicks));
      this.registerCurrentObjective();
   }

   public void stop() {
      DullingLeaderFollowerManager.unregisterFollower(this.mob);
      this.leader = null;
      this.defendingObjective = false;
      this.kaiserDanceSession = null;
      this.danceTurnTarget = null;
      this.objectiveMode = FollowYourLeaderGoal.ObjectiveMode.NONE;
      this.lastPathTarget = null;
      this.mob.getNavigation().stop();
   }

   public void tick() {
      if (this.leaderRecheckCooldown > 0) {
         this.leaderRecheckCooldown--;
      }

      if (this.leaderRecheckCooldown <= 0) {
         this.leaderRecheckCooldown = Math.max(1, this.leaderRecheckTicks);
         this.recheckObjective();
      }

      if (this.objectiveMode == FollowYourLeaderGoal.ObjectiveMode.KAISER_DANCE) {
         this.tickKaiserDanceObjective();
      } else if (this.leader != null) {
         if (this.defendingObjective) {
            this.copyDefenseObjectiveProtectionTarget();
         } else {
            this.copyLeaderTarget();
         }

         this.mob.getLookControl().setLookAt(this.leader, 20.0F, 20.0F);
         this.moveInFormation();
      }
   }

   private boolean chooseBestObjective() {
      DullingLeaderFollowerManager.KaiserDanceSession dance = DullingLeaderFollowerManager.chooseKaiserDanceSession(this.mob, this.leaderSearchRadius);
      if (dance != null) {
         this.switchToKaiserDance(dance);
         return true;
      } else {
         LivingEntity defenseObjective = DullingLeaderFollowerManager.chooseDefenseObjectiveToProtect(this.mob, this.leaderSearchRadius);
         if (defenseObjective != null) {
            this.switchToDefenseObjective(defenseObjective);
            return true;
         } else {
            LivingEntity chosenLeader = DullingLeaderFollowerManager.chooseLeaderFor(this.mob, this.leaderSearchRadius);
            if (chosenLeader != null) {
               this.switchToLeader(chosenLeader);
               return true;
            } else {
               this.objectiveMode = FollowYourLeaderGoal.ObjectiveMode.NONE;
               this.leader = null;
               this.kaiserDanceSession = null;
               this.defendingObjective = false;
               return false;
            }
         }
      }
   }

   private void recheckObjective() {
      if (this.mob.level() instanceof ServerLevel serverLevel) {
         DullingLeaderFollowerManager.KaiserDanceSession dance = DullingLeaderFollowerManager.chooseKaiserDanceSession(this.mob, this.leaderSearchRadius);
         if (dance != null) {
            if (this.objectiveMode != FollowYourLeaderGoal.ObjectiveMode.KAISER_DANCE
               || this.kaiserDanceSession == null
               || !this.kaiserDanceSession.sessionId.equals(dance.sessionId)) {
               DullingLeaderFollowerManager.unregisterFollower(this.mob);
               this.switchToKaiserDance(dance);
            }
         } else if (this.objectiveMode == FollowYourLeaderGoal.ObjectiveMode.KAISER_DANCE) {
            DullingLeaderFollowerManager.unregisterFollower(this.mob);
            this.chooseBestObjective();
         } else {
            LivingEntity defenseObjective = DullingLeaderFollowerManager.chooseDefenseObjectiveToProtect(this.mob, this.leaderSearchRadius);
            if (defenseObjective == null) {
               if (this.defendingObjective) {
                  DullingLeaderFollowerManager.unregisterFollower(this.mob);
                  LivingEntity chosenLeader = DullingLeaderFollowerManager.chooseLeaderFor(this.mob, this.leaderSearchRadius);
                  if (chosenLeader != null) {
                     this.switchToLeader(chosenLeader);
                  } else {
                     this.objectiveMode = FollowYourLeaderGoal.ObjectiveMode.NONE;
                     this.leader = null;
                  }
               } else {
                  LivingEntity betterLeader = DullingLeaderFollowerManager.chooseLeaderFor(this.mob, this.leaderSearchRadius);
                  if (betterLeader != null && betterLeader != this.leader) {
                     DullingLeaderFollowerManager.unregisterFollower(this.mob);
                     this.switchToLeader(betterLeader);
                  }
               }
            } else {
               if (!this.defendingObjective || defenseObjective != this.leader) {
                  DullingLeaderFollowerManager.unregisterFollower(this.mob);
                  this.switchToDefenseObjective(defenseObjective);
               }
            }
         }
      }
   }

   private void switchToKaiserDance(DullingLeaderFollowerManager.KaiserDanceSession session) {
      this.objectiveMode = FollowYourLeaderGoal.ObjectiveMode.KAISER_DANCE;
      this.kaiserDanceSession = session;
      this.leader = null;
      this.defendingObjective = false;
      this.danceTurnTarget = null;
      this.repathCooldown = 0;
      this.lastPathTarget = null;
      DullingLeaderFollowerManager.registerKaiserDanceFollower(this.mob, session);
   }

   private void switchToDefenseObjective(LivingEntity defenseObjective) {
      this.objectiveMode = FollowYourLeaderGoal.ObjectiveMode.DEFENSE;
      this.leader = defenseObjective;
      this.defendingObjective = true;
      this.kaiserDanceSession = null;
      this.danceTurnTarget = null;
      this.repathCooldown = 0;
      this.lastPathTarget = null;
      DullingLeaderFollowerManager.registerFollower(this.mob, defenseObjective);
   }

   private void switchToLeader(LivingEntity leader) {
      this.objectiveMode = FollowYourLeaderGoal.ObjectiveMode.LEADER;
      this.leader = leader;
      this.defendingObjective = false;
      this.kaiserDanceSession = null;
      this.danceTurnTarget = null;
      this.repathCooldown = 0;
      this.lastPathTarget = null;
      DullingLeaderFollowerManager.registerFollower(this.mob, leader);
   }

   private void registerCurrentObjective() {
      if (this.objectiveMode == FollowYourLeaderGoal.ObjectiveMode.KAISER_DANCE && this.kaiserDanceSession != null) {
         DullingLeaderFollowerManager.registerKaiserDanceFollower(this.mob, this.kaiserDanceSession);
      } else if (this.leader != null) {
         DullingLeaderFollowerManager.registerFollower(this.mob, this.leader);
      }
   }

   private void tickKaiserDanceObjective() {
      if (this.mob.level() instanceof ServerLevel serverLevel) {
         if (this.kaiserDanceSession == null) {
            this.chooseBestObjective();
         } else {
            DullingLeaderFollowerManager.KaiserDanceSession refreshed = DullingLeaderFollowerManager.getKaiserDanceSession(
               serverLevel, this.kaiserDanceSession.sessionId
            );
            if (refreshed == null) {
               DullingLeaderFollowerManager.unregisterFollower(this.mob);
               this.chooseBestObjective();
            } else {
               this.kaiserDanceSession = refreshed;
               DullingLeaderFollowerManager.registerKaiserDanceFollower(this.mob, this.kaiserDanceSession);
               this.mob.setTarget(null);
               if (this.danceTargetRecheckCooldown > 0) {
                  this.danceTargetRecheckCooldown--;
               }

               if (this.danceTurnTarget == null
                  || !DullingLeaderFollowerManager.isValidCopiedTarget(this.mob, this.danceTurnTarget)
                  || this.danceTargetRecheckCooldown <= 0) {
                  this.danceTargetRecheckCooldown = Math.max(1, this.targetCopyTicks);
                  this.danceTurnTarget = DullingLeaderFollowerManager.claimKaiserDanceTurnTarget(
                     this.mob, this.kaiserDanceSession, this.kaiserDanceTargetSearchRadius
                  );
               }

               if (this.danceTurnTarget == null || !DullingLeaderFollowerManager.isValidCopiedTarget(this.mob, this.danceTurnTarget)) {
                  this.mob.setAggressive(false);
                  this.moveInKaiserDanceCircle(serverLevel);
               } else if (!this.canReachDanceTurnTarget(this.danceTurnTarget)) {
                  DullingLeaderFollowerManager.releaseKaiserDanceTurnTarget(this.mob, this.danceTurnTarget, true);
                  this.danceTurnTarget = null;
                  this.mob.setAggressive(false);
                  this.moveInKaiserDanceCircle(serverLevel);
               } else {
                  this.chaseAndDirectAttackDanceTarget(this.danceTurnTarget);
               }
            }
         }
      }
   }

   private boolean canReachDanceTurnTarget(LivingEntity target) {
      if (target == null) {
         return false;
      } else if (this.mob.distanceToSqr(target) <= 16.0) {
         return true;
      } else if (this.dancePathCheckCooldown > 0) {
         this.dancePathCheckCooldown--;
         return true;
      } else {
         this.dancePathCheckCooldown = Math.max(1, this.kaiserDancePathCheckTicks);
         return this.mob.getNavigation().createPath(target, 0) != null;
      }
   }

   private void chaseAndDirectAttackDanceTarget(LivingEntity target) {
      this.mob.setAggressive(true);
      this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
      this.mob.getNavigation().moveTo(target, this.speedModifier * this.kaiserDanceAttackSpeedMultiplier);
      if (this.danceDirectAttackCooldown > 0) {
         this.danceDirectAttackCooldown--;
      }

      double reachSqr = this.getDirectAttackReachSqr(target);
      if (this.mob.distanceToSqr(target) <= reachSqr && this.danceDirectAttackCooldown <= 0) {
         this.danceDirectAttackCooldown = Math.max(1, this.kaiserDanceDirectAttackCooldownTicks);
         this.mob.swing(InteractionHand.MAIN_HAND);
         this.mob.doHurtTarget(target);
      }

      if (!target.isAlive()) {
         DullingLeaderFollowerManager.releaseKaiserDanceTurnTarget(this.mob, target, false);
         this.danceTurnTarget = null;
         this.mob.setAggressive(false);
      }
   }

   private double getDirectAttackReachSqr(LivingEntity target) {
      double reach = (double)this.mob.getBbWidth() * 2.0 + (double)target.getBbWidth();
      return reach * reach;
   }

   private void moveInFormation() {
      if (this.mob.level() instanceof ServerLevel serverLevel) {
         Vec3 destination = this.defendingObjective ? this.computeDefenseCircleDestination(serverLevel) : this.computeMarchDestination(serverLevel);
         if (destination == null) {
            if (this.leader != null) {
               this.mob.getNavigation().moveTo(this.leader, this.speedModifier);
            }
         } else {
            double arrival = this.defendingObjective ? this.injectorCircleArrivalDistance : this.marchArrivalDistance;
            double refreshDistance = this.defendingObjective ? this.injectorCirclePathRefreshDistance : this.marchPathRefreshDistance;
            if (this.mob.position().distanceToSqr(destination) <= arrival * arrival) {
               if (!this.mob.getNavigation().isDone()) {
                  this.mob.getNavigation().stop();
               }

               this.lastPathTarget = destination;
            } else if (this.repathCooldown > 0
               && this.lastPathTarget != null
               && this.lastPathTarget.distanceToSqr(destination) <= refreshDistance * refreshDistance) {
               this.repathCooldown--;
            } else {
               this.repathCooldown = Math.max(1, this.pathUpdateTicks);
               this.lastPathTarget = destination;
               this.mob.getNavigation().moveTo(destination.x, destination.y, destination.z, this.speedModifier);
            }
         }
      } else {
         if (this.leader != null) {
            this.mob.getNavigation().moveTo(this.leader, this.speedModifier);
         }
      }
   }

   private void moveInKaiserDanceCircle(ServerLevel serverLevel) {
      Vec3 destination = this.computeKaiserDanceCircleDestination(serverLevel);
      if (destination != null) {
         if (this.repathCooldown > 0
            && this.lastPathTarget != null
            && this.lastPathTarget.distanceToSqr(destination) <= this.kaiserDanceCirclePathRefreshDistance * this.kaiserDanceCirclePathRefreshDistance) {
            this.repathCooldown--;
         } else {
            this.repathCooldown = Math.max(1, Math.max(2, this.pathUpdateTicks / 2));
            this.lastPathTarget = destination;
            this.mob.getNavigation().moveTo(destination.x, destination.y, destination.z, this.speedModifier);
         }
      }
   }

   private Vec3 computeMarchDestination(ServerLevel serverLevel) {
      List<Mob> followers = DullingLeaderFollowerManager.getRegisteredFollowers(serverLevel, this.leader);
      if (followers.isEmpty()) {
         return this.leader.position();
      } else {
         int index = this.indexOfSelf(followers);
         if (index < 0) {
            DullingLeaderFollowerManager.registerFollower(this.mob, this.leader);
            followers = DullingLeaderFollowerManager.getRegisteredFollowers(serverLevel, this.leader);
            index = this.indexOfSelf(followers);
            if (index < 0) {
               return this.leader.position();
            }
         }

         int lanes = Math.max(1, this.marchLaneCount);
         int lane = index % lanes;
         int row = index / lanes;
         double laneOffset = (double)lane - (double)(lanes - 1) * 0.5;
         Entity anchor = this.leader;
         int predecessorIndex = index - lanes;
         if (predecessorIndex >= 0 && predecessorIndex < followers.size()) {
            Mob predecessor = followers.get(predecessorIndex);
            if (predecessor != null && predecessor.isAlive() && !predecessor.isRemoved()) {
               anchor = predecessor;
            }
         }

         Vec3 forward = this.flatForward(anchor);
         Vec3 side = new Vec3(-forward.z, 0.0, forward.x);
         double rowSpacing = Math.max(this.marchRowSpacing, (double)(anchor.getBbWidth() + this.mob.getBbWidth()) * 0.5 + this.marchSpacingPadding);
         double laneSpacing = Math.max(this.marchLaneSpacing, (double)this.mob.getBbWidth() + this.marchSpacingPadding);
         if (row == 0) {
            rowSpacing += Math.max(0.0, (double)this.leader.getBbWidth() * 0.45);
         }

         Vec3 anchorPos = anchor.position();
         Vec3 destination = anchorPos.subtract(forward.scale(rowSpacing)).add(side.scale(laneOffset * laneSpacing));
         return new Vec3(destination.x, anchor.getY(), destination.z);
      }
   }

   private Vec3 computeDefenseCircleDestination(ServerLevel serverLevel) {
      List<Mob> followers = DullingLeaderFollowerManager.getRegisteredFollowers(serverLevel, this.leader);
      if (followers.isEmpty()) {
         return this.leader.position();
      } else {
         int index = this.indexOfSelf(followers);
         if (index < 0) {
            DullingLeaderFollowerManager.registerFollower(this.mob, this.leader);
            followers = DullingLeaderFollowerManager.getRegisteredFollowers(serverLevel, this.leader);
            index = this.indexOfSelf(followers);
            if (index < 0) {
               return this.leader.position();
            }
         }

         int count = Math.max(1, followers.size());
         double circumference = 0.0;

         for (Mob follower : followers) {
            if (follower != null && follower.isAlive()) {
               circumference += (double)Math.max(this.mob.getBbWidth(), follower.getBbWidth()) + this.injectorCirclePadding;
            }
         }

         double radius = Math.max(this.injectorCircleMinRadius, circumference / (Math.PI * 2));
         radius = Math.max(radius, (double)(this.leader.getBbWidth() + this.mob.getBbWidth()) * 0.5 + 1.25);
         Vec3 forward = this.flatForward(this.leader);
         double baseAngle = Math.atan2(forward.z, forward.x);
         double angle = baseAngle + (Math.PI * 2) * (double)index / (double)count;
         double x = this.leader.getX() + Math.cos(angle) * radius;
         double z = this.leader.getZ() + Math.sin(angle) * radius;
         return new Vec3(x, this.leader.getY(), z);
      }
   }

   private Vec3 computeKaiserDanceCircleDestination(ServerLevel serverLevel) {
      if (this.kaiserDanceSession == null) {
         return null;
      } else {
         List<Mob> followers = DullingLeaderFollowerManager.getRegisteredKaiserDanceFollowers(serverLevel, this.kaiserDanceSession);
         if (followers.isEmpty()) {
            return this.kaiserDanceSession.center;
         } else {
            int index = this.indexOfSelf(followers);
            if (index < 0) {
               DullingLeaderFollowerManager.registerKaiserDanceFollower(this.mob, this.kaiserDanceSession);
               followers = DullingLeaderFollowerManager.getRegisteredKaiserDanceFollowers(serverLevel, this.kaiserDanceSession);
               index = this.indexOfSelf(followers);
               if (index < 0) {
                  return this.kaiserDanceSession.center;
               }
            }

            int count = Math.max(1, followers.size());
            double circumference = 0.0;

            for (Mob follower : followers) {
               if (follower != null && follower.isAlive()) {
                  circumference += (double)Math.max(this.mob.getBbWidth(), follower.getBbWidth()) + this.kaiserDanceCirclePadding;
               }
            }

            double radius = Math.max(this.kaiserDanceCircleMinRadius, circumference / (Math.PI * 2));
            radius = Math.max(radius, this.kaiserDanceSession.enclosingRadius + this.kaiserDanceCircleOuterPadding);
            double time = (double)serverLevel.getGameTime();
            double baseAngle = (Math.PI * 2) * (double)index / (double)count;
            double angle = baseAngle + (time + this.kaiserDanceCircleOrbitLeadTicks) * this.kaiserDanceCircleAngularSpeed;
            double x = this.kaiserDanceSession.center.x + Math.cos(angle) * radius;
            double z = this.kaiserDanceSession.center.z + Math.sin(angle) * radius;
            return new Vec3(x, this.kaiserDanceSession.center.y, z);
         }
      }
   }

   private int indexOfSelf(List<Mob> followers) {
      for (int i = 0; i < followers.size(); i++) {
         if (followers.get(i).getUUID().equals(this.mob.getUUID())) {
            return i;
         }
      }

      return -1;
   }

   private Vec3 flatForward(Entity entity) {
      Vec3 look = entity.getLookAngle();
      Vec3 flat = new Vec3(look.x, 0.0, look.z);
      if (flat.lengthSqr() < 1.0E-6) {
         Vec3 motion = entity.getDeltaMovement();
         flat = new Vec3(motion.x, 0.0, motion.z);
      }

      if (flat.lengthSqr() < 1.0E-6 && entity != this.leader && this.leader != null) {
         Vec3 toLeader = this.leader.position().subtract(entity.position());
         flat = new Vec3(toLeader.x, 0.0, toLeader.z);
      }

      if (flat.lengthSqr() < 1.0E-6) {
         flat = new Vec3(0.0, 0.0, 1.0);
      }

      return flat.normalize();
   }

   private void copyLeaderTarget() {
      if (this.retargetCooldown > 0) {
         this.retargetCooldown--;
      } else {
         this.retargetCooldown = Math.max(1, this.targetCopyTicks);
         if (this.leader instanceof Mob leaderMob) {
            LivingEntity var3 = leaderMob.getTarget();
            if (DullingLeaderFollowerManager.isValidCopiedTarget(this.mob, var3) && this.mob.getTarget() != var3) {
               this.mob.setTarget(var3);
               this.mob.setAggressive(true);
            }
         }
      }
   }

   private void copyDefenseObjectiveProtectionTarget() {
      if (this.retargetCooldown > 0) {
         this.retargetCooldown--;
      } else {
         this.retargetCooldown = Math.max(1, this.targetCopyTicks);
         LivingEntity threat = DullingLeaderFollowerManager.getDefenseObjectiveProtectionTarget(
            this.mob, this.leader, this.injectorProtectionTargetSearchRadius
         );
         if (DullingLeaderFollowerManager.isValidCopiedTarget(this.mob, threat) && this.mob.getTarget() != threat) {
            this.mob.setTarget(threat);
            this.mob.setAggressive(true);
         }
      }
   }

   private static enum ObjectiveMode {
      NONE,
      KAISER_DANCE,
      DEFENSE,
      LEADER;
   }
}
