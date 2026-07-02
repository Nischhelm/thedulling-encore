package net.mcreator.thedulling;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.entity.EnergyVortexEntity;
import net.mcreator.thedulling.entity.FirstbornAvatarEntity;
import net.mcreator.thedulling.entity.HypernovaCoreEntity;
import net.mcreator.thedulling.entity.LightningOrbEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.world.DarkEnergyAttackManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public final class FirstbornLaterPhaseAttackCycleManager {
   private static final int PHASE_2_BETWEEN_ATTACK_COOLDOWN = 35;
   private static final int PHASE_3_BETWEEN_ATTACK_COOLDOWN = 25;
   private static final int PHASE_2_ATTACK_COUNT = 4;
   private static final int PHASE_3_ATTACK_COUNT = 5;
   private static final String TAG_PHASE_3_HALF_MINIONS_SUMMONED = "FirstbornPhase3HalfMinionsSummoned";
   private static final String TAG_PHASE_3_LEFT_LEADER_UUID = "FirstbornPhase3LeftKeresLeaderUUID";
   private static final String TAG_PHASE_3_RIGHT_LEADER_UUID = "FirstbornPhase3RightKeresLeaderUUID";
   private static final String TAG_PHASE_3_LEADER_OWNER_UUID = "FirstbornPhase3LeaderOwnerUUID";
   private static final Map<UUID, FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttackState> PHASE_2_STATES = new HashMap<>();
   private static final Map<UUID, FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttackState> PHASE_3_STATES = new HashMap<>();

   private FirstbornLaterPhaseAttackCycleManager() {
   }

   public static void tickPhaseTwo(FirstbornAvatarEntity firstborn) {
      if (firstborn != null && !firstborn.level().isClientSide && firstborn.isAlive() && !firstborn.isRemoved()) {
         if (!FirstbornPhaseManager.isReadyForPhaseTwoAttacks(firstborn)) {
            clearPhaseTwo(firstborn);
         } else {
            LivingEntity target = firstborn.getTarget();
            if (!isValidPlayerTarget(target)) {
               clearPhaseTwo(firstborn);
            } else {
               FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttackState state = PHASE_2_STATES.computeIfAbsent(
                  firstborn.getUUID(), uuid -> new FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttackState(35)
               );
               if (state.activeAttack != null) {
                  boolean stillRunning = state.activeAttack.tick(firstborn);
                  if (!stillRunning) {
                     state.activeAttack.stop(firstborn);
                     FirstbornPhaseManager.resetLeashActiveIfPresent(firstborn);
                     state.activeAttack = null;
                     state.cooldown = 35;
                     firstborn.endManagedFirstbornAttack();
                     firstborn.applyDefaultHoverForCurrentPhase();
                     firstborn.useDefaultIdleAnim();
                  }
               } else if (state.cooldown > 0) {
                  state.cooldown--;
               } else {
                  state.activeAttack = createNextPhaseTwoAttack(state);
                  state.activeAttack.start(firstborn);
               }
            }
         }
      }
   }

   public static void tickPhaseThree(FirstbornAvatarEntity firstborn) {
      if (firstborn != null && !firstborn.level().isClientSide && firstborn.isAlive() && !firstborn.isRemoved()) {
         if (!FirstbornPhaseManager.isReadyForPhaseThreeAttacks(firstborn)) {
            clearPhaseThree(firstborn);
         } else {
            LivingEntity target = firstborn.getTarget();
            if (!isValidPlayerTarget(target)) {
               clearPhaseThree(firstborn);
            } else {
               tryTriggerPhaseThreeHalfHealthSummon(firstborn, target);
               FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttackState state = PHASE_3_STATES.computeIfAbsent(
                  firstborn.getUUID(), uuid -> new FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttackState(25)
               );
               if (state.activeAttack != null) {
                  boolean stillRunning = state.activeAttack.tick(firstborn);
                  if (!stillRunning) {
                     state.activeAttack.stop(firstborn);
                     FirstbornPhaseManager.resetLeashActiveIfPresent(firstborn);
                     state.activeAttack = null;
                     state.cooldown = 25;
                     firstborn.endManagedFirstbornAttack();
                     firstborn.useDefaultIdleAnim();
                  }
               } else if (state.cooldown > 0) {
                  state.cooldown--;
               } else {
                  state.activeAttack = createNextPhaseThreeAttack(state);
                  state.activeAttack.start(firstborn);
               }
            }
         }
      }
   }

   public static void clearFirstborn(FirstbornAvatarEntity firstborn) {
      clearPhaseTwo(firstborn);
      clearPhaseThree(firstborn);
   }

   private static void clearPhaseTwo(FirstbornAvatarEntity firstborn) {
      if (firstborn != null) {
         FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttackState removed = PHASE_2_STATES.remove(firstborn.getUUID());
         if (removed != null && removed.activeAttack != null) {
            removed.activeAttack.stop(firstborn);
            FirstbornPhaseManager.resetLeashActiveIfPresent(firstborn);
            firstborn.endManagedFirstbornAttack();
            firstborn.applyDefaultHoverForCurrentPhase();
            firstborn.useDefaultIdleAnim();
         }
      }
   }

   private static void clearPhaseThree(FirstbornAvatarEntity firstborn) {
      if (firstborn != null) {
         FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttackState removed = PHASE_3_STATES.remove(firstborn.getUUID());
         if (removed != null && removed.activeAttack != null) {
            removed.activeAttack.stop(firstborn);
            FirstbornPhaseManager.resetLeashActiveIfPresent(firstborn);
            firstborn.endManagedFirstbornAttack();
            firstborn.useDefaultIdleAnim();
         }
      }
   }

   private static FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack createNextPhaseTwoAttack(
      FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttackState state
   ) {
      state.nextAttackIndex = (state.nextAttackIndex + 1) % 4;

      return (FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack)(switch (state.nextAttackIndex) {
         case 0 -> new FirstbornLaterPhaseAttackCycleManager.PhaseTwoNullifierRainAttack();
         case 1 -> new FirstbornLaterPhaseAttackCycleManager.PhaseTwoSpiralOrbStreamAttack();
         case 2 -> new FirstbornLaterPhaseAttackCycleManager.PhaseTwoVortexSummonAttack();
         default -> new FirstbornLaterPhaseAttackCycleManager.PhaseTwoHypernovaCoreAttack();
      });
   }

   private static FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack createNextPhaseThreeAttack(
      FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttackState state
   ) {
      state.nextAttackIndex = (state.nextAttackIndex + 1) % 5;

      return (FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack)(switch (state.nextAttackIndex) {
         case 0 -> new FirstbornLaterPhaseAttackCycleManager.PhaseThreeUniverseBeamHideAttack();
         case 1 -> new FirstbornLaterPhaseAttackCycleManager.PhaseThreeDarkLanceVolleyAttack();
         case 2 -> new FirstbornLaterPhaseAttackCycleManager.PhaseThreeFastHypernovaCoreAttack();
         case 3 -> new FirstbornLaterPhaseAttackCycleManager.PhaseThreeLightningOrbRingAttack();
         default -> new FirstbornLaterPhaseAttackCycleManager.PhaseThreeDarkEnergyAirStrikeAttack();
      });
   }

   private static boolean isValidPlayerTarget(LivingEntity target) {
      return !(target instanceof Player player) ? false : player.isAlive() && !player.isSpectator() && !player.isCreative();
   }

   private static void tryTriggerPhaseThreeHalfHealthSummon(FirstbornAvatarEntity firstborn, LivingEntity target) {
      if (firstborn != null && target != null) {
         if (firstborn.level() instanceof ServerLevel level) {
            if (firstborn.getFirstbornPhase() >= 3) {
               if (!firstborn.getPersistentData().getBoolean("FirstbornPhase3HalfMinionsSummoned")) {
                  if (!(firstborn.getHealth() > firstborn.getMaxHealth() * 0.5F)) {
                     firstborn.getPersistentData().putBoolean("FirstbornPhase3HalfMinionsSummoned", true);
                     DullingChargeSystem.addCharge(firstborn);
                     EnragementManager.start(firstborn);
                     Vec3 center = firstbornCenter(firstborn);
                     Vec3 targetPos = targetCenter(target);
                     Vec3 forward = targetPos.subtract(center);
                     forward = new Vec3(forward.x, 0.0, forward.z);
                     if (forward.lengthSqr() < 1.0E-7) {
                        forward = firstborn.getLookAngle();
                        forward = new Vec3(forward.x, 0.0, forward.z);
                     }

                     if (forward.lengthSqr() < 1.0E-7) {
                        forward = new Vec3(0.0, 0.0, 1.0);
                     }

                     forward = forward.normalize();
                     Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
                     if (right.lengthSqr() < 1.0E-7) {
                        right = new Vec3(1.0, 0.0, 0.0);
                     } else {
                        right = right.normalize();
                     }

                     Entity leftLeader = spawnChargedEnragedLeader(level, firstborn, center.add(right.scale(10.0)), target);
                     Entity rightLeader = spawnChargedEnragedLeader(level, firstborn, center.add(right.scale(-10.0)), target);
                     CompoundTag data = firstborn.getPersistentData();
                     if (leftLeader != null) {
                        data.putUUID("FirstbornPhase3LeftKeresLeaderUUID", leftLeader.getUUID());
                     }

                     if (rightLeader != null) {
                        data.putUUID("FirstbornPhase3RightKeresLeaderUUID", rightLeader.getUUID());
                     }
                  }
               }
            }
         }
      }
   }

   private static Entity spawnChargedEnragedLeader(ServerLevel level, FirstbornAvatarEntity firstborn, Vec3 pos, LivingEntity target) {
      if (level != null && firstborn != null && pos != null) {
         Entity entity = ((EntityType)ThedullingModEntities.KERES_LEADER.get()).create(level);
         if (entity == null) {
            return null;
         } else {
            entity.getPersistentData().putUUID("FirstbornPhase3LeaderOwnerUUID", firstborn.getUUID());
            entity.moveTo(pos.x, pos.y, pos.z, level.random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(entity);
            if (entity instanceof LivingEntity living) {
               DullingChargeSystem.addCharge(living);
               EnragementManager.start(living);
            }

            if (entity instanceof Mob mob && target != null) {
               mob.setTarget(target);
            }

            return entity;
         }
      } else {
         return null;
      }
   }

   public static void cleanupPhaseThreeHalfHealthSummons(FirstbornAvatarEntity firstborn) {
      if (firstborn != null && !firstborn.level().isClientSide) {
         if (firstborn.level() instanceof ServerLevel level) {
            CompoundTag var6 = firstborn.getPersistentData();
            discardTrackedKeresLeader(level, var6, "FirstbornPhase3LeftKeresLeaderUUID");
            discardTrackedKeresLeader(level, var6, "FirstbornPhase3RightKeresLeaderUUID");

            for (Entity entity : level.getAllEntities()) {
               if (entity != null && !entity.isRemoved() && entity.getType() == ThedullingModEntities.KERES_LEADER.get()) {
                  CompoundTag entityData = entity.getPersistentData();
                  if (entityData.hasUUID("FirstbornPhase3LeaderOwnerUUID") && entityData.getUUID("FirstbornPhase3LeaderOwnerUUID").equals(firstborn.getUUID())) {
                     entity.discard();
                  }
               }
            }

            var6.remove("FirstbornPhase3LeftKeresLeaderUUID");
            var6.remove("FirstbornPhase3RightKeresLeaderUUID");
         }
      }
   }

   private static void discardTrackedKeresLeader(ServerLevel level, CompoundTag data, String uuidTag) {
      if (level != null && data != null && uuidTag != null) {
         if (data.hasUUID(uuidTag)) {
            Entity entity = level.getEntity(data.getUUID(uuidTag));
            if (entity != null && !entity.isRemoved()) {
               entity.discard();
            }

            data.remove(uuidTag);
         }
      }
   }

   private static Vec3 randomTargetLevelRingOrigin(FirstbornAvatarEntity firstborn, LivingEntity target, double minDistance, double maxDistance, double yOffset) {
      double angle = firstborn.getRandom().nextDouble() * Math.PI * 2.0;
      double dist = minDistance + firstborn.getRandom().nextDouble() * Math.max(0.0, maxDistance - minDistance);
      double x = target.getX() + Math.cos(angle) * dist;
      double z = target.getZ() + Math.sin(angle) * dist;
      double y = target.getY() + yOffset;
      return new Vec3(x, y, z);
   }

   private static Vec3 randomAirPositionAroundTarget(
      FirstbornAvatarEntity firstborn, LivingEntity target, double minDistance, double maxDistance, double minYAboveTarget, double extraYRandom
   ) {
      double angle = firstborn.getRandom().nextDouble() * Math.PI * 2.0;
      double dist = minDistance + firstborn.getRandom().nextDouble() * Math.max(0.0, maxDistance - minDistance);
      double x = target.getX() + Math.cos(angle) * dist;
      double z = target.getZ() + Math.sin(angle) * dist;
      double y = target.getY() + minYAboveTarget + firstborn.getRandom().nextDouble() * Math.max(0.0, extraYRandom);
      return new Vec3(x, y, z);
   }

   private static Vec3 randomPositionAroundTarget(FirstbornAvatarEntity firstborn, LivingEntity target, double horizontalRadius, double verticalHalfRange) {
      double angle = firstborn.getRandom().nextDouble() * Math.PI * 2.0;
      double dist = Math.sqrt(firstborn.getRandom().nextDouble()) * horizontalRadius;
      double x = target.getX() + Math.cos(angle) * dist;
      double z = target.getZ() + Math.sin(angle) * dist;
      double y = target.getY() + (double)target.getBbHeight() * 0.5 + (firstborn.getRandom().nextDouble() * 2.0 - 1.0) * verticalHalfRange;
      return new Vec3(x, y, z);
   }

   private static Vec3 firstbornCenter(FirstbornAvatarEntity firstborn) {
      return firstborn.position().add(0.0, (double)firstborn.getBbHeight() * 0.5, 0.0);
   }

   private static Vec3 targetCenter(LivingEntity target) {
      return target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
   }

   private static void playSound(ServerLevel level, Vec3 pos, String soundName, float volume, float pitch) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", soundName));
      if (sound != null) {
         level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.HOSTILE, volume, Mth.clamp(pitch, 0.1F, 2.0F));
      }
   }

   private interface LaterPhaseAttack {
      void start(FirstbornAvatarEntity var1);

      boolean tick(FirstbornAvatarEntity var1);

      void stop(FirstbornAvatarEntity var1);
   }

   private static final class LaterPhaseAttackState {
      FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack activeAttack = null;
      int cooldown;
      int nextAttackIndex = -1;

      LaterPhaseAttackState(int startingCooldown) {
         this.cooldown = startingCooldown;
      }
   }

   private static final class PhaseThreeDarkEnergyAirStrikeAttack implements FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack {
      private static final int TOTAL_TICKS = 100;
      private static final int ATTACKS = 5;
      private static final double MIN_XZ_DISTANCE = 8.0;
      private static final double MAX_XZ_DISTANCE = 16.0;
      private static final double MIN_Y_ABOVE_TARGET = 5.0;
      private static final double EXTRA_Y_RANDOM = 8.0;
      private final int[] scheduleTicks = new int[5];
      private final boolean[] scheduled = new boolean[5];
      private int tick = 0;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;

         for (int i = 0; i < 5; i++) {
            this.scheduled[i] = false;
         }

         this.fillRandomSchedule(firstborn);
         firstborn.beginManagedFirstbornAttack(34, "idlecasting");
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (firstborn.level() instanceof ServerLevel level) {
            LivingEntity target = firstborn.getTarget();
            if (!FirstbornLaterPhaseAttackCycleManager.isValidPlayerTarget(target)) {
               return false;
            } else {
               firstborn.tickManagedFirstbornAttack(this.tick);
               firstborn.useCastingIdleAnim();

               for (int i = 0; i < 5; i++) {
                  if (!this.scheduled[i] && this.tick >= this.scheduleTicks[i]) {
                     this.scheduled[i] = true;
                     startDarkEnergyAttack(level, firstborn, target);
                  }
               }

               this.tick++;
               return this.tick < 100;
            }
         } else {
            return false;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
      }

      private void fillRandomSchedule(FirstbornAvatarEntity firstborn) {
         boolean[] used = new boolean[100];

         for (int i = 0; i < 5; i++) {
            int chosen = firstborn.getRandom().nextInt(100);
            int guard = 0;

            while (used[chosen] && guard++ < 200) {
               chosen = firstborn.getRandom().nextInt(100);
            }

            used[chosen] = true;
            this.scheduleTicks[i] = chosen;
         }

         Arrays.sort(this.scheduleTicks);
      }

      private static void startDarkEnergyAttack(ServerLevel level, FirstbornAvatarEntity firstborn, LivingEntity target) {
         Vec3 origin = FirstbornLaterPhaseAttackCycleManager.randomAirPositionAroundTarget(firstborn, target, 8.0, 16.0, 5.0, 8.0);
         DarkEnergyAttackManager.start(
            level,
            origin,
            new DarkEnergyAttackManager.Settings()
               .owner(firstborn)
               .introTicks(5)
               .firingTicks(50)
               .outroTicks(10)
               .projectileCount(5)
               .projectileIntervalTicks(10)
               .sphereRadius(1.75)
               .projectileSpeed(1.15)
               .originController(DarkEnergyAttackManager.fixedOrigin(origin))
               .targetController(DarkEnergyAttackManager.trackEntity(target))
         );
      }
   }

   private static final class PhaseThreeDarkLanceVolleyAttack implements FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack {
      private static final int TOTAL_TICKS = 40;
      private int tick = 0;
      private boolean startedVolley = false;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.startedVolley = false;
         firstborn.beginManagedFirstbornAttack(31, "idlecasting");
         if (firstborn.level() instanceof ServerLevel level) {
            FirstbornLaterPhaseAttackCycleManager.playSound(
               level, FirstbornLaterPhaseAttackCycleManager.firstbornCenter(firstborn), "hungryfirstborn", 2.0F, 1.0F
            );
         }
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (!(firstborn.level() instanceof ServerLevel)) {
            return false;
         } else {
            LivingEntity target = firstborn.getTarget();
            if (!FirstbornLaterPhaseAttackCycleManager.isValidPlayerTarget(target)) {
               return false;
            } else {
               firstborn.tickManagedFirstbornAttack(this.tick);
               firstborn.useCastingIdleAnim();
               if (!this.startedVolley) {
                  this.startedVolley = true;
                  DarkLanceVolleyAttackManager.start(firstborn, target);
               }

               this.tick++;
               return this.tick < 40;
            }
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
      }
   }

   private static final class PhaseThreeFastHypernovaCoreAttack implements FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack {
      private static final int ADJUST_TICKS = 20;
      private static final int CAST_TICKS = 60;
      private static final int TOTAL_TICKS = 80;
      private static final int CORE_INTERVAL_TICKS = 10;
      private static final int MAX_CORES = 6;
      private static final double EXTRA_XZ_RADIUS = 20.0;
      private static final double HYPERNOVA_SPEED = 0.72;
      private int tick = 0;
      private int coresFired = 0;
      private double oldXZRadius = 32.0;
      private double oldYOffset = 7.0;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.coresFired = 0;
         this.oldXZRadius = firstborn.preferredTargetXZRadius;
         this.oldYOffset = firstborn.preferredTargetYOffset;
         firstborn.beginManagedFirstbornAttack(32, "idle");
         firstborn.setHoverParameters(this.oldXZRadius + 20.0, this.oldYOffset);
         firstborn.randomizeHoverOffsetNow();
         if (firstborn.level() instanceof ServerLevel level) {
            FirstbornLaterPhaseAttackCycleManager.playSound(
               level, FirstbornLaterPhaseAttackCycleManager.firstbornCenter(firstborn), "firstbornhyper", 2.0F, 0.6F
            );
         }
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (firstborn.level() instanceof ServerLevel level) {
            LivingEntity target = firstborn.getTarget();
            if (!FirstbornLaterPhaseAttackCycleManager.isValidPlayerTarget(target)) {
               return false;
            } else {
               firstborn.tickManagedFirstbornAttack(this.tick);
               firstborn.setHoverParameters(this.oldXZRadius + 20.0, this.oldYOffset);
               if (this.tick >= 20) {
                  firstborn.useCastingIdleAnim();
                  int castElapsed = this.tick - 20;
                  if (this.coresFired < 6 && castElapsed >= this.coresFired * 10) {
                     fireHypernovaCore(level, firstborn, target);
                     this.coresFired++;
                  }
               } else {
                  firstborn.useDefaultIdleAnim();
               }

               this.tick++;
               return this.tick < 80;
            }
         } else {
            return false;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
         firstborn.setHoverParameters(this.oldXZRadius, this.oldYOffset);
         firstborn.randomizeHoverOffsetNow();
      }

      private static void fireHypernovaCore(ServerLevel level, FirstbornAvatarEntity firstborn, LivingEntity target) {
         Vec3 origin = FirstbornLaterPhaseAttackCycleManager.firstbornCenter(firstborn);
         Vec3 targetPos = FirstbornLaterPhaseAttackCycleManager.targetCenter(target);
         Vec3 direction = targetPos.subtract(origin);
         if (direction.lengthSqr() < 1.0E-7) {
            direction = firstborn.getLookAngle();
         }

         if (direction.lengthSqr() < 1.0E-7) {
            direction = new Vec3(0.0, 0.0, 1.0);
         }

         direction = direction.normalize();
         double muzzleDistance = Math.max(3.0, (double)firstborn.getVortexRadius() * 1.05);
         Vec3 spawnPos = origin.add(direction.scale(muzzleDistance));
         HypernovaCoreEntity core = new HypernovaCoreEntity(level, firstborn);
         core.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, (float)(Mth.atan2(direction.x, direction.z) * (180.0 / Math.PI)), 0.0F);
         core.setLaunchVelocity(direction.scale(0.72));
         level.addFreshEntity(core);
      }
   }

   private static final class PhaseThreeLightningOrbRingAttack implements FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack {
      private static final int TOTAL_TICKS = 100;
      private static final int RING_INTERVAL_TICKS = 20;
      private static final int RINGS = 5;
      private static final int ORBS_PER_RING = 8;
      private static final int SHOT_STAGGER_TICKS = 2;
      private static final double MIN_XZ_DISTANCE = 16.0;
      private static final double MAX_XZ_DISTANCE = 24.0;
      private static final double TARGET_Y_OFFSET = 1.0;
      private int tick = 0;
      private int ringsStarted = 0;
      private int activeRingStartTick = -9999;
      private int activeRingShotIndex = 0;
      private Vec3 activeRingOrigin = null;
      private double activeRingAngleOffset = 0.0;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.ringsStarted = 0;
         this.activeRingStartTick = -9999;
         this.activeRingShotIndex = 0;
         this.activeRingOrigin = null;
         this.activeRingAngleOffset = 0.0;
         firstborn.beginManagedFirstbornAttack(33, "idlecasting");
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (firstborn.level() instanceof ServerLevel level) {
            LivingEntity target = firstborn.getTarget();
            if (!FirstbornLaterPhaseAttackCycleManager.isValidPlayerTarget(target)) {
               return false;
            } else {
               firstborn.tickManagedFirstbornAttack(this.tick);
               firstborn.useCastingIdleAnim();
               if (this.ringsStarted < 5 && this.tick % 20 == 0) {
                  this.activeRingOrigin = FirstbornLaterPhaseAttackCycleManager.randomTargetLevelRingOrigin(firstborn, target, 16.0, 24.0, 1.0);
                  this.activeRingStartTick = this.tick;
                  this.activeRingShotIndex = 0;
                  this.activeRingAngleOffset = firstborn.getRandom().nextDouble() * Math.PI * 2.0;
                  this.ringsStarted++;
                  FirstbornLaterPhaseAttackCycleManager.playSound(
                     level, this.activeRingOrigin, "electricity", 1.5F, 0.82F + firstborn.getRandom().nextFloat() * 0.36F
                  );
               }

               if (this.activeRingOrigin != null && this.activeRingShotIndex < 8) {
                  int ringElapsed = this.tick - this.activeRingStartTick;
                  if (ringElapsed >= this.activeRingShotIndex * 2) {
                     shootRingOrb(level, firstborn, this.activeRingOrigin, this.activeRingShotIndex, this.activeRingAngleOffset);
                     this.activeRingShotIndex++;
                     if (this.activeRingShotIndex >= 8) {
                        this.activeRingOrigin = null;
                     }
                  }
               }

               this.tick++;
               return this.tick < 100;
            }
         } else {
            return false;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
      }

      private static void shootRingOrb(ServerLevel level, FirstbornAvatarEntity firstborn, Vec3 origin, int shotIndex, double angleOffset) {
         double angle = angleOffset + (Math.PI * 2) * (double)shotIndex / 8.0;
         Vec3 direction = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
         if (direction.lengthSqr() < 1.0E-7) {
            direction = new Vec3(1.0, 0.0, 0.0);
         } else {
            direction = direction.normalize();
         }

         LightningOrbEntity.shoot(level, firstborn, origin, direction);
      }
   }

   private static final class PhaseThreeUniverseBeamHideAttack implements FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack {
      private static final int REPOSITION_TICKS = 50;
      private static final int WAIT_AFTER_BEAM_START_TICKS = 500;
      private static final int TOTAL_TICKS = 550;
      private static final double EXTRA_XZ_RADIUS = 40.0;
      private static final double TARGET_LEVEL_Y_OFFSET = 0.0;
      private static final float HIDDEN_VORTEX_RADIUS = 0.1F;
      private static final int VORTEX_SHRINK_TICKS = 50;
      private static final int VORTEX_RESTORE_TICKS = 30;
      private int tick = 0;
      private boolean beamStarted = false;
      private double oldXZRadius = 32.0;
      private double oldYOffset = 7.0;
      private float oldVortexRadius = 5.0F;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.beamStarted = false;
         this.oldXZRadius = firstborn.preferredTargetXZRadius;
         this.oldYOffset = firstborn.preferredTargetYOffset;
         this.oldVortexRadius = Math.max(0.1F, firstborn.getVortexRadius());
         firstborn.beginManagedFirstbornAttack(30, "idleconcealed");
         firstborn.useConcealedIdleAnim();
         firstborn.setVortexRadiusOverTime(0.1F, 50);
         firstborn.setHoverParameters(this.oldXZRadius + 40.0, 0.0);
         firstborn.randomizeHoverOffsetNow();
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (firstborn.level() instanceof ServerLevel level) {
            LivingEntity target = firstborn.getTarget();
            if (!FirstbornLaterPhaseAttackCycleManager.isValidPlayerTarget(target)) {
               return false;
            } else {
               firstborn.tickManagedFirstbornAttack(this.tick);
               firstborn.useConcealedIdleAnim();
               firstborn.setHoverParameters(this.oldXZRadius + 40.0, 0.0);
               if (!this.beamStarted && this.tick >= 50) {
                  this.beamStarted = true;
                  UniverseBeamAttack.start(level, FirstbornLaterPhaseAttackCycleManager.firstbornCenter(firstborn), target);
               }

               this.tick++;
               return this.tick < 550;
            }
         } else {
            return false;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
         firstborn.setHoverParameters(this.oldXZRadius, this.oldYOffset);
         firstborn.randomizeHoverOffsetNow();
         firstborn.setVortexRadiusOverTime(Math.max(0.1F, this.oldVortexRadius), 30);
      }
   }

   private static final class PhaseTwoHypernovaCoreAttack implements FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack {
      private static final int ADJUST_TICKS = 20;
      private static final int CAST_TICKS = 60;
      private static final int TOTAL_TICKS = 80;
      private static final double EXTRA_XZ_RADIUS = 20.0;
      private static final double HYPERNOVA_SPEED = 0.72;
      private int tick = 0;
      private int coresFired = 0;
      private double oldXZRadius = 30.0;
      private double oldYOffset = 6.0;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.coresFired = 0;
         this.oldXZRadius = firstborn.preferredTargetXZRadius;
         this.oldYOffset = firstborn.preferredTargetYOffset;
         firstborn.beginManagedFirstbornAttack(23, "idle");
         firstborn.setHoverParameters(this.oldXZRadius + 20.0, this.oldYOffset);
         firstborn.randomizeHoverOffsetNow();
         if (firstborn.level() instanceof ServerLevel level) {
            FirstbornLaterPhaseAttackCycleManager.playSound(
               level, FirstbornLaterPhaseAttackCycleManager.firstbornCenter(firstborn), "firstbornhyper", 2.0F, 0.9F + firstborn.getRandom().nextFloat() * 0.2F
            );
         }
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (firstborn.level() instanceof ServerLevel level) {
            LivingEntity target = firstborn.getTarget();
            if (!FirstbornLaterPhaseAttackCycleManager.isValidPlayerTarget(target)) {
               return false;
            } else {
               firstborn.tickManagedFirstbornAttack(this.tick);
               firstborn.setHoverParameters(this.oldXZRadius + 20.0, this.oldYOffset);
               if (this.tick >= 20) {
                  firstborn.useCastingIdleAnim();
                  int castElapsed = this.tick - 20;
                  if (this.coresFired < 3 && castElapsed >= this.coresFired * 20) {
                     fireHypernovaCore(level, firstborn, target);
                     this.coresFired++;
                  }
               } else {
                  firstborn.useDefaultIdleAnim();
               }

               this.tick++;
               return this.tick < 80;
            }
         } else {
            return false;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
         firstborn.setHoverParameters(this.oldXZRadius, this.oldYOffset);
         firstborn.randomizeHoverOffsetNow();
      }

      private static void fireHypernovaCore(ServerLevel level, FirstbornAvatarEntity firstborn, LivingEntity target) {
         Vec3 origin = FirstbornLaterPhaseAttackCycleManager.firstbornCenter(firstborn);
         Vec3 targetPos = FirstbornLaterPhaseAttackCycleManager.targetCenter(target);
         Vec3 direction = targetPos.subtract(origin);
         if (direction.lengthSqr() < 1.0E-7) {
            direction = firstborn.getLookAngle();
         }

         if (direction.lengthSqr() < 1.0E-7) {
            direction = new Vec3(0.0, 0.0, 1.0);
         }

         direction = direction.normalize();
         double muzzleDistance = Math.max(3.0, (double)firstborn.getVortexRadius() * 1.05);
         Vec3 spawnPos = origin.add(direction.scale(muzzleDistance));
         HypernovaCoreEntity core = new HypernovaCoreEntity(level, firstborn);
         core.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, (float)(Mth.atan2(direction.x, direction.z) * (180.0 / Math.PI)), 0.0F);
         core.setLaunchVelocity(direction.scale(0.72));
         level.addFreshEntity(core);
      }
   }

   private static final class PhaseTwoNullifierRainAttack implements FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack {
      private static final int ADJUST_TICKS = 20;
      private static final int CAST_TICKS = 60;
      private static final int TOTAL_TICKS = 80;
      private static final double EXTRA_XZ_RADIUS = 10.0;
      private static final double EXTRA_Y_OFFSET = 5.0;
      private static final double TARGET_HORIZONTAL_RADIUS = 12.0;
      private static final double TARGET_VERTICAL_HALF_RANGE = 3.0;
      private int tick = 0;
      private int nextNullifierTick = 20;
      private double oldXZRadius = 30.0;
      private double oldYOffset = 6.0;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.nextNullifierTick = 20;
         this.oldXZRadius = firstborn.preferredTargetXZRadius;
         this.oldYOffset = firstborn.preferredTargetYOffset;
         firstborn.beginManagedFirstbornAttack(20, "idle");
         firstborn.setHoverParameters(this.oldXZRadius + 10.0, this.oldYOffset + 5.0);
         firstborn.randomizeHoverOffsetNow();
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (firstborn.level() instanceof ServerLevel level) {
            LivingEntity target = firstborn.getTarget();
            if (!FirstbornLaterPhaseAttackCycleManager.isValidPlayerTarget(target)) {
               return false;
            } else {
               firstborn.tickManagedFirstbornAttack(this.tick);
               firstborn.setHoverParameters(this.oldXZRadius + 10.0, this.oldYOffset + 5.0);
               if (this.tick >= 20) {
                  firstborn.useCastingIdleAnim();
                  if (this.tick >= this.nextNullifierTick) {
                     Vec3 pos = FirstbornLaterPhaseAttackCycleManager.randomPositionAroundTarget(firstborn, target, 12.0, 3.0);
                     NullifierCollapseAttackHelper.start(level, firstborn, pos);
                     this.nextNullifierTick = this.tick + 5 + firstborn.getRandom().nextInt(4);
                  }
               } else {
                  firstborn.useDefaultIdleAnim();
               }

               this.tick++;
               return this.tick < 80;
            }
         } else {
            return false;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
         firstborn.setHoverParameters(this.oldXZRadius, this.oldYOffset);
         firstborn.randomizeHoverOffsetNow();
      }
   }

   private static final class PhaseTwoSpiralOrbStreamAttack implements FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack {
      private static final int ADJUST_TICKS = 20;
      private static final int CAST_TICKS = 80;
      private static final int TOTAL_TICKS = 100;
      private static final double EXTRA_XZ_RADIUS = 15.0;
      private static final double TARGET_LEVEL_Y_OFFSET = 0.0;
      private static final double SPIRAL_TILT = 0.24;
      private static final double SPIRAL_ANGLE_STEP = 0.82;
      private int tick = 0;
      private int nextShotTick = 20;
      private int shotIndex = 0;
      private double oldXZRadius = 30.0;
      private double oldYOffset = 6.0;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.nextShotTick = 20;
         this.shotIndex = 0;
         this.oldXZRadius = firstborn.preferredTargetXZRadius;
         this.oldYOffset = firstborn.preferredTargetYOffset;
         firstborn.beginManagedFirstbornAttack(21, "idle");
         firstborn.setHoverParameters(this.oldXZRadius + 15.0, 0.0);
         firstborn.randomizeHoverOffsetNow();
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (firstborn.level() instanceof ServerLevel level) {
            LivingEntity target = firstborn.getTarget();
            if (!FirstbornLaterPhaseAttackCycleManager.isValidPlayerTarget(target)) {
               return false;
            } else {
               firstborn.tickManagedFirstbornAttack(this.tick);
               firstborn.setHoverParameters(this.oldXZRadius + 15.0, 0.0);
               if (this.tick >= 20) {
                  firstborn.useCastingIdleAnim();
                  if (this.tick >= this.nextShotTick) {
                     shootSpiralLightningOrb(level, firstborn, target, this.shotIndex);
                     this.shotIndex++;
                     int castElapsed = this.tick - 20;
                     this.nextShotTick = this.tick + getShotInterval(castElapsed);
                  }
               } else {
                  firstborn.useDefaultIdleAnim();
               }

               this.tick++;
               return this.tick < 100;
            }
         } else {
            return false;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
         firstborn.setHoverParameters(this.oldXZRadius, this.oldYOffset);
         firstborn.randomizeHoverOffsetNow();
      }

      private static int getShotInterval(int castElapsed) {
         if (castElapsed >= 60) {
            return 2;
         } else {
            return castElapsed >= 30 ? 3 : 4;
         }
      }

      private static void shootSpiralLightningOrb(ServerLevel level, FirstbornAvatarEntity firstborn, LivingEntity target, int shotIndex) {
         Vec3 origin = FirstbornLaterPhaseAttackCycleManager.firstbornCenter(firstborn);
         Vec3 targetPos = FirstbornLaterPhaseAttackCycleManager.targetCenter(target);
         Vec3 forward = targetPos.subtract(origin);
         if (forward.lengthSqr() < 1.0E-7) {
            forward = firstborn.getLookAngle();
         }

         if (forward.lengthSqr() < 1.0E-7) {
            forward = new Vec3(0.0, 0.0, 1.0);
         }

         forward = forward.normalize();
         Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
         if (right.lengthSqr() < 1.0E-7) {
            right = new Vec3(1.0, 0.0, 0.0);
         } else {
            right = right.normalize();
         }

         Vec3 up = right.cross(forward);
         if (up.lengthSqr() < 1.0E-7) {
            up = new Vec3(0.0, 1.0, 0.0);
         } else {
            up = up.normalize();
         }

         double angle = (double)shotIndex * 0.82;
         Vec3 spiralOffset = right.scale(Math.cos(angle) * 0.24).add(up.scale(Math.sin(angle) * 0.24));
         Vec3 shotDirection = forward.add(spiralOffset);
         if (shotDirection.lengthSqr() < 1.0E-7) {
            shotDirection = forward;
         } else {
            shotDirection = shotDirection.normalize();
         }

         double muzzleDistance = Math.max(2.5, (double)firstborn.getVortexRadius() * 0.9);
         Vec3 muzzle = origin.add(shotDirection.scale(muzzleDistance));
         LightningOrbEntity.shoot(level, firstborn, muzzle, shotDirection);
      }
   }

   private static final class PhaseTwoVortexSummonAttack implements FirstbornLaterPhaseAttackCycleManager.LaterPhaseAttack {
      private static final int SUMMON_TICKS = 40;
      private static final double SUMMON_XZ_RADIUS = 10.0;
      private static final double TARGET_LEVEL_Y_OFFSET = 0.0;
      private static final int VORTEX_LIFE_TICKS = 220;
      private static final float VORTEX_HEIGHT = 28.0F;
      private static final float VORTEX_RADIUS = 5.5F;
      private int tick = 0;
      private boolean spawned = false;
      private double oldXZRadius = 30.0;
      private double oldYOffset = 6.0;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.spawned = false;
         this.oldXZRadius = firstborn.preferredTargetXZRadius;
         this.oldYOffset = firstborn.preferredTargetYOffset;
         firstborn.beginManagedFirstbornAttack(22, "idleconcealed");
         firstborn.setHoverParameters(10.0, 0.0);
         firstborn.randomizeHoverOffsetNow();
         if (firstborn.level() instanceof ServerLevel level) {
            FirstbornLaterPhaseAttackCycleManager.playSound(
               level,
               FirstbornLaterPhaseAttackCycleManager.firstbornCenter(firstborn),
               "hungryfirstborn",
               2.0F,
               0.9F + firstborn.getRandom().nextFloat() * 0.2F
            );
         }
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (firstborn.level() instanceof ServerLevel level) {
            LivingEntity target = firstborn.getTarget();
            if (!FirstbornLaterPhaseAttackCycleManager.isValidPlayerTarget(target)) {
               return false;
            } else {
               firstborn.tickManagedFirstbornAttack(this.tick);
               firstborn.useConcealedIdleAnim();
               firstborn.setHoverParameters(10.0, 0.0);
               if (!this.spawned && this.tick >= 39) {
                  this.spawned = true;
                  spawnEnergyVortex(level, firstborn);
               }

               this.tick++;
               return this.tick < 40;
            }
         } else {
            return false;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
         firstborn.setHoverParameters(this.oldXZRadius, this.oldYOffset);
         firstborn.randomizeHoverOffsetNow();
      }

      private static void spawnEnergyVortex(ServerLevel level, FirstbornAvatarEntity firstborn) {
         EnergyVortexEntity vortex = new EnergyVortexEntity((EntityType<? extends EnergyVortexEntity>)ThedullingModEntities.ENERGY_VORTEX.get(), level);
         Vec3 pos = firstborn.position();
         vortex.moveTo(pos.x, pos.y, pos.z, firstborn.getYRot(), 0.0F);
         vortex.setup(220, 28.0F, 5.5F, firstborn.getUUID());
         level.addFreshEntity(vortex);
      }
   }
}
