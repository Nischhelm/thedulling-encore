package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.mcreator.thedulling.entity.FirstbornAvatarEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModGameRules;
import net.mcreator.thedulling.network.FirstbornDeathNameS2CPacket;
import net.mcreator.thedulling.world.DullingPointsData;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class FirstbornPhaseManager {
   private static final ResourceKey<Level> EMPTINESS_DIM = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("thedulling", "emptiness"));
   private static final float NON_PLAYER_CONSUME_THRESHOLD = 0.8F;
   private static final float PHASE_2_HEALTH_THRESHOLD = 0.65F;
   private static final float PHASE_3_HEALTH_THRESHOLD = 0.35F;
   private static final int FIRSTBORN_RED = 16719904;
   private static final int PHASE_2_MESSAGE_TWO_TICK = 60;
   private static final int PHASE_2_INTRO_END_TICK = 120;
   private static final int PHASE_3_MESSAGE_TWO_TICK = 60;
   private static final int PHASE_3_MESSAGE_THREE_TICK = 72;
   private static final int PHASE_3_MESSAGE_FOUR_TICK = 84;
   private static final int PHASE_3_MESSAGE_FIVE_TICK = 96;
   private static final int PHASE_3_KIDNAP_TICK = 100;
   private static final int PHASE_3_TRANSFER_TICK = 130;
   private static final double PHASE_2_INTRO_XZ_RADIUS = 24.0;
   private static final double PHASE_2_INTRO_Y_OFFSET = 12.0;
   private static final double PHASE_3_INTRO_XZ_RADIUS = 18.0;
   private static final double PHASE_3_INTRO_Y_OFFSET = 7.0;
   private static final double EMPTINESS_PLAYER_X = 0.0;
   private static final double EMPTINESS_PLAYER_Y = 0.0;
   private static final double EMPTINESS_PLAYER_Z = 0.0;
   private static final double EMPTINESS_FIRSTBORN_X = 64.0;
   private static final double EMPTINESS_FIRSTBORN_Y = 0.0;
   private static final double EMPTINESS_FIRSTBORN_Z = 0.0;
   private static final int NON_PLAYER_CONSUME_COOLDOWN_TICKS = 80;
   private static final int PHASE_3_KIDNAP_EXTEND_TICKS = 8;
   private static final int PHASE_3_KIDNAP_HOLD_TICKS = 2;
   private static final int PHASE_3_KIDNAP_RETRACT_TICKS = 20;
   private static final double PHASE_3_KIDNAP_PULL_DISTANCE = 2.0;
   private static final int DEATH_MESSAGE_TWO_TICK = 80;
   private static final int DEATH_MESSAGE_THREE_TICK = 160;
   private static final int DEATH_CUTSCENE_END_TICK = 240;
   private static final int DEATH_RETURN_DELAY_TICKS = 200;
   private static final int DEATH_FLAIL_TENDRIL_INTERVAL = 5;
   private static final int DEATH_FLAIL_TENDRIL_EXTEND_TICKS = 3;
   private static final int DEATH_FLAIL_TENDRIL_HOLD_TICKS = 0;
   private static final int DEATH_FLAIL_TENDRIL_RETRACT_TICKS = 9;
   private static final double LEASH_TRIGGER_DISTANCE = 96.0;
   private static final double LEASH_TRIGGER_DISTANCE_SQ = 9216.0;
   private static final double LEASH_RETURN_DISTANCE = 30.0;
   private static final int LEASH_EXTEND_TICKS = 4;
   private static final int LEASH_HOLD_TICKS = 1;
   private static final int LEASH_RETRACT_TICKS = 10;
   private static final int LEASH_RETRIGGER_COOLDOWN_TICKS = 20;
   private static final Map<UUID, FirstbornPhaseManager.PhaseState> STATES = new HashMap<>();
   private static final Set<UUID> SUPPRESSED_REMOVAL_CALLBACKS = new HashSet<>();
   private static final Set<UUID> FINAL_DEATH_CUTSCENE_COMPLETED = new HashSet<>();
   private static int pendingEmptinessReturnTicks = -1;

   private FirstbornPhaseManager() {
   }

   public static void tickFirstborn(FirstbornAvatarEntity firstborn) {
      if (firstborn != null && !firstborn.level().isClientSide && firstborn.isAlive() && !firstborn.isRemoved()) {
         FirstbornPhaseManager.PhaseState state = STATES.computeIfAbsent(firstborn.getUUID(), uuid -> new FirstbornPhaseManager.PhaseState(firstborn));
         if (state.deathCutsceneActive) {
            tickFinalDeathCutscene(firstborn, state);
         } else if (state.phaseThreeIntroActive) {
            tickPhaseThreeIntro(firstborn, state);
         } else if (isInEmptiness(firstborn) && firstborn.getFirstbornPhase() >= 3) {
            tickEmptinessPhaseThree(firstborn, state);
         } else if (state.phaseTwoIntroActive) {
            tickPhaseTwoIntro(firstborn, state);
            tickEscapeLeash(firstborn, state);
         } else {
            LivingEntity target = firstborn.getTarget();
            if (!isValidPlayerTarget(firstborn, target)) {
               tickNonPlayerTargetGuard(firstborn, state, target);
            } else if (firstborn.getFirstbornPhase() < 2 && shouldEnterPhaseTwo(firstborn)) {
               startPhaseTwoIntro(firstborn, state);
               tickEscapeLeash(firstborn, state);
            } else if (firstborn.getFirstbornPhase() == 2 && shouldEnterPhaseThree(firstborn)) {
               startPhaseThreeIntro(firstborn, state);
            } else if (firstborn.getFirstbornPhase() < 2) {
               FirstbornPhaseOneAttackCycleManager.tickFirstborn(firstborn);
               tickEscapeLeash(firstborn, state);
            } else if (firstborn.getFirstbornPhase() == 2) {
               FirstbornLaterPhaseAttackCycleManager.tickPhaseTwo(firstborn);
               tickEscapeLeash(firstborn, state);
            } else {
               tickEscapeLeash(firstborn, state);
            }
         }
      }
   }

   public static boolean consumeSuppressedRemovalCallbacks(FirstbornAvatarEntity firstborn) {
      return firstborn == null ? false : SUPPRESSED_REMOVAL_CALLBACKS.remove(firstborn.getUUID());
   }

   public static void clearFirstborn(FirstbornAvatarEntity firstborn) {
      if (firstborn != null) {
         FirstbornPhaseManager.PhaseState removed = STATES.remove(firstborn.getUUID());
         FirstbornPhaseOneAttackCycleManager.clearFirstborn(firstborn);
         FirstbornLaterPhaseAttackCycleManager.clearFirstborn(firstborn);
         if (removed != null && (removed.phaseTwoIntroActive || removed.phaseThreeIntroActive)) {
            firstborn.setHoverParameters(removed.oldTargetXZRadius, removed.oldTargetYOffset);
            firstborn.clearForcedWorldHoverPosition();
         }
      }
   }

   public static void onFirstbornKilled(FirstbornAvatarEntity firstborn) {
      if (firstborn != null && !firstborn.level().isClientSide) {
         if (isInEmptiness(firstborn)) {
            if (FINAL_DEATH_CUTSCENE_COMPLETED.remove(firstborn.getUUID())) {
               MinecraftServer server = firstborn.getServer();
               if (server != null) {
                  scheduleReturnFromEmptiness(server, 200);
               }
            }
         }
      }
   }

   public static void setLeashActive(FirstbornAvatarEntity firstborn, boolean active) {
      if (firstborn != null && !firstborn.level().isClientSide) {
         FirstbornPhaseManager.PhaseState state = STATES.computeIfAbsent(firstborn.getUUID(), uuid -> new FirstbornPhaseManager.PhaseState(firstborn));
         state.leashActive = active;
         if (active) {
            state.leashCooldown = Math.min(state.leashCooldown, 4);
         }
      }
   }

   public static void resetLeashActiveIfPresent(FirstbornAvatarEntity firstborn) {
      if (firstborn != null) {
         FirstbornPhaseManager.PhaseState state = STATES.get(firstborn.getUUID());
         if (state != null) {
            state.leashActive = true;
         }
      }
   }

   public static boolean isFinalDeathCutsceneActive(FirstbornAvatarEntity firstborn) {
      if (firstborn == null) {
         return false;
      } else {
         FirstbornPhaseManager.PhaseState state = STATES.get(firstborn.getUUID());
         return state != null && state.deathCutsceneActive;
      }
   }

   public static boolean tryStartFinalDeathCutscene(FirstbornAvatarEntity firstborn, DamageSource source, float incomingDamage) {
      if (firstborn != null && !firstborn.level().isClientSide) {
         if (isInEmptiness(firstborn) && firstborn.getFirstbornPhase() >= 3) {
            FirstbornPhaseManager.PhaseState state = STATES.computeIfAbsent(firstborn.getUUID(), uuid -> new FirstbornPhaseManager.PhaseState(firstborn));
            if (state.deathCutsceneActive) {
               firstborn.setHealth(1.0F);
               return true;
            } else if (firstborn.getHealth() - Math.max(0.0F, incomingDamage) > 0.0F) {
               return false;
            } else {
               if (source != null && source.getEntity() instanceof Player player) {
                  firstborn.setLastHurtByPlayer(player);
               }

               startFinalDeathCutscene(firstborn, state);
               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean isLeashActive(FirstbornAvatarEntity firstborn) {
      if (firstborn == null) {
         return true;
      } else {
         FirstbornPhaseManager.PhaseState state = STATES.get(firstborn.getUUID());
         return state == null || state.leashActive;
      }
   }

   public static boolean isPhaseTwoIntroActive(FirstbornAvatarEntity firstborn) {
      if (firstborn == null) {
         return false;
      } else {
         FirstbornPhaseManager.PhaseState state = STATES.get(firstborn.getUUID());
         return state != null && state.phaseTwoIntroActive;
      }
   }

   public static boolean isPhaseThreeIntroActive(FirstbornAvatarEntity firstborn) {
      if (firstborn == null) {
         return false;
      } else {
         FirstbornPhaseManager.PhaseState state = STATES.get(firstborn.getUUID());
         return state != null && state.phaseThreeIntroActive;
      }
   }

   public static boolean isReadyForPhaseTwoAttacks(FirstbornAvatarEntity firstborn) {
      if (firstborn != null && firstborn.getFirstbornPhase() == 2) {
         FirstbornPhaseManager.PhaseState state = STATES.get(firstborn.getUUID());
         return state != null && state.deathCutsceneActive ? false : !isPhaseTwoIntroActive(firstborn) && !isPhaseThreeIntroActive(firstborn);
      } else {
         return false;
      }
   }

   public static boolean isReadyForPhaseThreeAttacks(FirstbornAvatarEntity firstborn) {
      if (firstborn != null && firstborn.getFirstbornPhase() >= 3) {
         FirstbornPhaseManager.PhaseState state = STATES.get(firstborn.getUUID());
         return state != null && state.deathCutsceneActive ? false : isInEmptiness(firstborn) && !isPhaseThreeIntroActive(firstborn);
      } else {
         return false;
      }
   }

   private static void tickNonPlayerTargetGuard(FirstbornAvatarEntity firstborn, FirstbornPhaseManager.PhaseState state, LivingEntity target) {
      if (state.nonPlayerConsumeCooldown > 0) {
         state.nonPlayerConsumeCooldown--;
      }

      if (isValidNonPlayerTarget(firstborn, target)) {
         if (firstborn.getFirstbornPhase() <= 1) {
            if (!(firstborn.getHealth() > firstborn.getMaxHealth() * 0.8F)) {
               if (state.nonPlayerConsumeCooldown <= 0) {
                  state.nonPlayerConsumeCooldown = 80;
                  FirstbornVortexTendrilManager.grabAndConsume(firstborn, target, 8, 1, 18, 1.3, firstborn.getMaxHealth());
               }
            }
         }
      }
   }

   private static void tickEscapeLeash(FirstbornAvatarEntity firstborn, FirstbornPhaseManager.PhaseState state) {
      if (state.leashCooldown > 0) {
         state.leashCooldown--;
      }

      if (state.leashActive) {
         if (state.leashCooldown <= 0) {
            if (firstborn.getTarget() instanceof Player player) {
               if (isValidLeashTarget(firstborn, player)) {
                  if (!(firstborn.distanceToSqr(player) <= 9216.0)) {
                     int id = FirstbornVortexTendrilManager.leashTarget(firstborn, player, 4, 1, 10, 30.0);
                     state.leashCooldown = id >= 0 ? 20 : 4;
                  }
               }
            }
         }
      }
   }

   private static void startPhaseTwoIntro(FirstbornAvatarEntity firstborn, FirstbornPhaseManager.PhaseState state) {
      state.phaseTwoIntroActive = true;
      state.phaseTwoIntroTick = 0;
      state.messageOneSent = false;
      state.messageTwoSent = false;
      state.oldTargetXZRadius = firstborn.preferredTargetXZRadius;
      state.oldTargetYOffset = firstborn.preferredTargetYOffset;
      state.leashActive = true;
      state.leashCooldown = 0;
      FirstbornPhaseOneAttackCycleManager.clearFirstborn(firstborn);
      FirstbornLaterPhaseAttackCycleManager.clearFirstborn(firstborn);
      firstborn.setFirstbornPhase(2);
      firstborn.setHoverParameters(24.0, 12.0);
      firstborn.randomizeHoverOffsetNow();
      firstborn.useConcealedIdleAnim();
   }

   private static void tickPhaseTwoIntro(FirstbornAvatarEntity firstborn, FirstbornPhaseManager.PhaseState state) {
      firstborn.setHoverParameters(24.0, 12.0);
      if (!state.messageOneSent) {
         state.messageOneSent = true;
         broadcastFirstbornMessage(firstborn, phaseTwoMessageOne());
      }

      if (!state.messageTwoSent && state.phaseTwoIntroTick >= 60) {
         state.messageTwoSent = true;
         broadcastFirstbornMessage(firstborn, phaseTwoMessageTwo());
         playFirstbornSound(firstborn, "firstbornemerge", 2.0F, 1.0F);
         firstborn.useDefaultIdleAnim();
      }

      if (state.phaseTwoIntroTick >= 120) {
         state.phaseTwoIntroActive = false;
         firstborn.applyDefaultHoverForCurrentPhase();
         firstborn.useDefaultIdleAnim();
      } else {
         state.phaseTwoIntroTick++;
      }
   }

   private static void startPhaseThreeIntro(FirstbornAvatarEntity firstborn, FirstbornPhaseManager.PhaseState state) {
      state.phaseThreeIntroActive = true;
      state.phaseThreeIntroTick = 0;
      state.phaseThreeMessageOneSent = false;
      state.phaseThreeMessageTwoSent = false;
      state.phaseThreeMessageThreeSent = false;
      state.phaseThreeMessageFourSent = false;
      state.phaseThreeMessageFiveSent = false;
      state.phaseThreeKidnapStarted = false;
      state.phaseThreeTransferDone = false;
      state.phaseThreeVictimUuid = null;
      state.oldTargetXZRadius = firstborn.preferredTargetXZRadius;
      state.oldTargetYOffset = firstborn.preferredTargetYOffset;
      state.leashActive = false;
      state.leashCooldown = 0;
      FirstbornPhaseOneAttackCycleManager.clearFirstborn(firstborn);
      FirstbornLaterPhaseAttackCycleManager.clearFirstborn(firstborn);
      firstborn.setFirstbornPhase(3);
      firstborn.setHoverParameters(18.0, 7.0);
      firstborn.randomizeHoverOffsetNow();
      firstborn.useConcealedIdleAnim();
   }

   private static void tickPhaseThreeIntro(FirstbornAvatarEntity firstborn, FirstbornPhaseManager.PhaseState state) {
      firstborn.setHoverParameters(18.0, 7.0);
      firstborn.useConcealedIdleAnim();
      if (firstborn.getTarget() instanceof Player player && isValidPlayerTarget(firstborn, player)) {
         if (!state.phaseThreeMessageOneSent) {
            state.phaseThreeMessageOneSent = true;
            broadcastFirstbornMessage(firstborn, redMessage("Insignificant wretch! I am in control!"));
         }

         if (!state.phaseThreeMessageTwoSent && state.phaseThreeIntroTick >= 60) {
            state.phaseThreeMessageTwoSent = true;
            broadcastFirstbornMessage(firstborn, redMessage("I am perfection! I am absolution!"));
         }

         if (!state.phaseThreeMessageThreeSent && state.phaseThreeIntroTick >= 72) {
            state.phaseThreeMessageThreeSent = true;
            broadcastFirstbornMessage(firstborn, redBoldMessage("I."));
         }

         if (!state.phaseThreeMessageFourSent && state.phaseThreeIntroTick >= 84) {
            state.phaseThreeMessageFourSent = true;
            broadcastFirstbornMessage(firstborn, redBoldMessage("AM."));
         }

         if (!state.phaseThreeMessageFiveSent && state.phaseThreeIntroTick >= 96) {
            state.phaseThreeMessageFiveSent = true;
            broadcastFirstbornMessage(firstborn, godOnlyMessage("GOD."));
         }

         if (!state.phaseThreeKidnapStarted && state.phaseThreeIntroTick >= 100) {
            state.phaseThreeKidnapStarted = true;
            state.phaseThreeVictimUuid = player.getUUID();
            FirstbornVortexTendrilManager.leashTarget(firstborn, player, 8, 2, 20, 2.0);
         }

         if (!state.phaseThreeTransferDone && state.phaseThreeIntroTick >= 130) {
            state.phaseThreeTransferDone = true;
            transferFightToEmptiness(firstborn, player, state);
            return;
         }

         state.phaseThreeIntroTick++;
         return;
      }

      state.phaseThreeIntroActive = false;
      state.leashActive = true;
   }

   private static void transferFightToEmptiness(FirstbornAvatarEntity firstborn, Player chosenVictim, FirstbornPhaseManager.PhaseState oldState) {
      if (firstborn.level() instanceof ServerLevel currentLevel) {
         MinecraftServer server = currentLevel.getServer();
         ServerLevel emptiness = server.getLevel(EMPTINESS_DIM);
         if (emptiness != null) {
            pendingEmptinessReturnTicks = -1;
            FINAL_DEATH_CUTSCENE_COMPLETED.remove(firstborn.getUUID());
            emptiness.getChunk(BlockPos.containing(64.0, 0.0, 0.0));

            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
               if (player != null) {
                  player.teleportTo(emptiness, 0.0, 0.0, 0.0, player.getYRot(), player.getXRot());
                  player.fallDistance = 0.0F;
               }
            }

            FirstbornAvatarEntity emptinessFirstborn = new FirstbornAvatarEntity(
               (EntityType<FirstbornAvatarEntity>)ThedullingModEntities.FIRSTBORN_AVATAR.get(), emptiness
            );
            emptinessFirstborn.moveTo(64.0, 0.0, 0.0, 180.0F, 0.0F);
            emptinessFirstborn.setTexture(firstborn.getTexture());
            emptinessFirstborn.setFirstbornPhase(3);
            emptinessFirstborn.setHealth(emptinessFirstborn.getMaxHealth());
            emptinessFirstborn.setVortexRadiusImmediate(firstborn.getVortexRadius());
            emptinessFirstborn.applyDefaultHoverForCurrentPhase();
            emptinessFirstborn.useDefaultIdleAnim();
            emptinessFirstborn.setFlyingCombat(true);
            emptinessFirstborn.setPersistenceRequired();
            emptinessFirstborn.setNoAi(false);
            emptinessFirstborn.setNoGravity(true);
            emptinessFirstborn.noPhysics = true;
            emptinessFirstborn.setDeltaMovement(Vec3.ZERO);
            emptinessFirstborn.fallDistance = 0.0F;
            boolean spawned = emptiness.addFreshEntity(emptinessFirstborn);
            if (spawned) {
               emptinessFirstborn.setInvulnerable(false);
               emptinessFirstborn.setHealth(emptinessFirstborn.getMaxHealth());
               FINAL_DEATH_CUTSCENE_COMPLETED.remove(emptinessFirstborn.getUUID());
               despawnOlderFirstbornsInEmptiness(emptiness, emptinessFirstborn);
               ServerPlayer phaseThreeTarget = null;
               if (chosenVictim instanceof ServerPlayer serverVictim
                  && serverVictim.level().dimension().equals(EMPTINESS_DIM)
                  && serverVictim.isAlive()
                  && !serverVictim.isSpectator()
                  && !serverVictim.isCreative()) {
                  phaseThreeTarget = serverVictim;
               }

               if (phaseThreeTarget == null) {
                  phaseThreeTarget = findNearestAlivePlayerInEmptiness(emptinessFirstborn, server);
               }

               if (phaseThreeTarget != null) {
                  emptinessFirstborn.setTarget(phaseThreeTarget);
                  emptinessFirstborn.setFlyingCombat(true);
               }

               FirstbornPhaseManager.PhaseState newState = new FirstbornPhaseManager.PhaseState(emptinessFirstborn);
               newState.leashActive = true;
               newState.leashCooldown = 0;
               newState.phaseThreeIntroActive = false;
               newState.emptinessFightActive = true;
               STATES.remove(firstborn.getUUID());
               STATES.put(emptinessFirstborn.getUUID(), newState);
               FirstbornLaterPhaseAttackCycleManager.clearFirstborn(firstborn);
               SUPPRESSED_REMOVAL_CALLBACKS.add(firstborn.getUUID());
               firstborn.discard();
            }
         }
      }
   }

   private static void tickEmptinessPhaseThree(FirstbornAvatarEntity firstborn, FirstbornPhaseManager.PhaseState state) {
      MinecraftServer server = firstborn.getServer();
      if (server != null) {
         firstborn.setFirstbornPhase(3);
         firstborn.setFlyingCombat(true);
         firstborn.useDefaultIdleAnim();
         if (!firstborn.isPerformingAttack()
            && (Math.abs(firstborn.preferredTargetXZRadius - 32.0) > 0.001 || Math.abs(firstborn.preferredTargetYOffset - 7.0) > 0.001)) {
            firstborn.applyDefaultHoverForCurrentPhase();
         }

         ServerPlayer nearestAlivePlayer = findNearestAlivePlayerInEmptiness(firstborn, server);
         if (nearestAlivePlayer == null) {
            SUPPRESSED_REMOVAL_CALLBACKS.add(firstborn.getUUID());
            firstborn.discard();
         } else {
            if (!(firstborn.getTarget() instanceof ServerPlayer targetPlayer)
               || !targetPlayer.level().dimension().equals(EMPTINESS_DIM)
               || !targetPlayer.isAlive()
               || targetPlayer.isSpectator()
               || targetPlayer.isCreative()) {
               firstborn.setTarget(nearestAlivePlayer);
            }

            FirstbornLaterPhaseAttackCycleManager.tickPhaseThree(firstborn);
            tickEscapeLeash(firstborn, state);
         }
      }
   }

   private static ServerPlayer findNearestAlivePlayerInEmptiness(FirstbornAvatarEntity firstborn, MinecraftServer server) {
      ServerPlayer best = null;
      double bestDist = Double.MAX_VALUE;

      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         if (player != null && player.level().dimension().equals(EMPTINESS_DIM) && player.isAlive() && !player.isSpectator() && !player.isCreative()) {
            double dist = firstborn.distanceToSqr(player);
            if (dist < bestDist) {
               bestDist = dist;
               best = player;
            }
         }
      }

      return best;
   }

   private static void returnPlayersFromEmptinessToSpawnpoints(MinecraftServer server) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         if (player != null && player.level().dimension().equals(EMPTINESS_DIM)) {
            teleportPlayerToRespawn(player);
         }
      }
   }

   private static void teleportPlayerToRespawn(ServerPlayer player) {
      MinecraftServer server = player.getServer();
      if (server != null) {
         ResourceKey<Level> respawnDimension = player.getRespawnDimension();
         BlockPos respawnPos = player.getRespawnPosition();
         if (respawnDimension != null && respawnPos != null) {
            ServerLevel respawnLevel = server.getLevel(respawnDimension);
            if (respawnLevel != null) {
               float angle = player.getRespawnAngle();
               Optional<Vec3> respawn = Player.findRespawnPositionAndUseSpawnBlock(respawnLevel, respawnPos, angle, player.isRespawnForced(), true);
               if (respawn.isPresent()) {
                  Vec3 pos = respawn.get();
                  player.teleportTo(respawnLevel, pos.x, pos.y, pos.z, angle, 0.0F);
                  player.fallDistance = 0.0F;
                  return;
               }
            }
         }

         ServerLevel overworld = server.getLevel(Level.OVERWORLD);
         if (overworld != null) {
            BlockPos sharedSpawn = overworld.getSharedSpawnPos();
            player.teleportTo(
               overworld,
               (double)sharedSpawn.getX() + 0.5,
               (double)sharedSpawn.getY() + 0.1,
               (double)sharedSpawn.getZ() + 0.5,
               player.getYRot(),
               player.getXRot()
            );
            player.fallDistance = 0.0F;
         }
      }
   }

   private static boolean shouldEnterPhaseTwo(FirstbornAvatarEntity firstborn) {
      return firstborn.getHealth() <= firstborn.getMaxHealth() * 0.65F;
   }

   private static boolean shouldEnterPhaseThree(FirstbornAvatarEntity firstborn) {
      return firstborn.getHealth() <= firstborn.getMaxHealth() * 0.35F;
   }

   private static boolean isInEmptiness(FirstbornAvatarEntity firstborn) {
      return firstborn != null && firstborn.level().dimension().equals(EMPTINESS_DIM);
   }

   private static boolean isValidPlayerTarget(FirstbornAvatarEntity firstborn, LivingEntity target) {
      return target instanceof Player player ? isValidLeashTarget(firstborn, player) : false;
   }

   private static boolean isValidNonPlayerTarget(FirstbornAvatarEntity firstborn, LivingEntity target) {
      if (firstborn == null || target == null || target == firstborn || !target.isAlive() || target.isRemoved()) {
         return false;
      } else {
         return target instanceof Player ? false : target.level() == firstborn.level();
      }
   }

   private static boolean isValidLeashTarget(FirstbornAvatarEntity firstborn, Player player) {
      if (firstborn != null && player != null && player.isAlive() && !player.isRemoved()) {
         return player.level() != firstborn.level() ? false : !player.isSpectator() && !player.isCreative();
      } else {
         return false;
      }
   }

   private static Component phaseTwoMessageOne() {
      return Component.literal(
            "<???>: Impressive, for a mortal. But don't think this makes a difference. You are an ant to me, scurrying about on the tip of my finger."
         )
         .withStyle(style -> style.withColor(TextColor.fromRgb(16719904)));
   }

   private static Component phaseTwoMessageTwo() {
      MutableComponent base = Component.literal("<???>: I. am. ").withStyle(style -> style.withColor(TextColor.fromRgb(16719904)));
      MutableComponent god = Component.literal("GOD").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD});
      MutableComponent end = Component.literal(".").withStyle(style -> style.withColor(TextColor.fromRgb(16719904)));
      return base.append(god).append(end);
   }

   private static Component redMessage(String text) {
      return Component.literal(text).withStyle(style -> style.withColor(TextColor.fromRgb(16719904)));
   }

   private static Component redBoldMessage(String text) {
      return Component.literal(text).withStyle(style -> style.withColor(TextColor.fromRgb(16719904)).withBold(true));
   }

   private static Component godOnlyMessage(String text) {
      return Component.literal(text).withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD});
   }

   private static void broadcastFirstbornMessage(FirstbornAvatarEntity firstborn, Component message) {
      if (firstborn != null && message != null) {
         if (firstborn.level() instanceof ServerLevel serverLevel) {
            for (ServerPlayer player : serverLevel.players()) {
               if (player != null) {
                  player.sendSystemMessage(message);
               }
            }
         }
      }
   }

   private static void sendPersonalizedDeathMessageThree(FirstbornAvatarEntity firstborn) {
      if (firstborn != null) {
         if (firstborn.level() instanceof ServerLevel serverLevel) {
            boolean var5 = serverLevel.getGameRules().getBoolean(ThedullingModGameRules.STREAMER_MODE);

            for (ServerPlayer player : serverLevel.players()) {
               if (player != null) {
                  DullingNetwork.CHANNEL
                     .send(PacketDistributor.PLAYER.with(() -> player), new FirstbornDeathNameS2CPacket(var5, player.getGameProfile().getName()));
               }
            }
         }
      }
   }

   private static void playFirstbornSound(FirstbornAvatarEntity firstborn, String soundName, float volume, float pitch) {
      if (firstborn != null && !firstborn.level().isClientSide) {
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", soundName));
         if (sound != null) {
            firstborn.level()
               .playSound(
                  null, firstborn.getX(), firstborn.getY() + (double)firstborn.getBbHeight() * 0.5, firstborn.getZ(), sound, SoundSource.HOSTILE, volume, pitch
               );
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && event.getServer() != null) {
         if (pendingEmptinessReturnTicks >= 0) {
            pendingEmptinessReturnTicks--;
            if (pendingEmptinessReturnTicks <= 0) {
               pendingEmptinessReturnTicks = -1;
               returnPlayersFromEmptinessToSpawnpoints(event.getServer());
            }
         }
      }
   }

   private static void scheduleReturnFromEmptiness(MinecraftServer server, int delayTicks) {
      if (server != null) {
         int delay = Math.max(1, delayTicks);
         if (pendingEmptinessReturnTicks < 0 || delay < pendingEmptinessReturnTicks) {
            pendingEmptinessReturnTicks = delay;
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      STATES.clear();
      SUPPRESSED_REMOVAL_CALLBACKS.clear();
      FINAL_DEATH_CUTSCENE_COMPLETED.clear();
      pendingEmptinessReturnTicks = -1;
   }

   private static void cleanupFinalDeathCutsceneStartState(FirstbornAvatarEntity firstborn) {
      if (firstborn != null && !firstborn.level().isClientSide) {
         FirstbornLaterPhaseAttackCycleManager.cleanupPhaseThreeHalfHealthSummons(firstborn);
         DullingChargeSystem.removeCharge(firstborn);
         EnragementManager.stop(firstborn);
         if (firstborn.level() instanceof ServerLevel level && InfectionStateData.isArmageddonActiveGlobal(level)) {
            InfectionStateData.setArmageddonActive(level, false);
            ServerLevel overworld = level.getServer().overworld();
            DullingPointsData pointsData = DullingPointsData.get(overworld);
            int currentPoints = pointsData.getPoints(overworld);
            if (currentPoints > 0) {
               int loss = Math.max(1, (currentPoints + 1) / 2);
               pointsData.removePoints(overworld, loss);
               DullingWorldData.get(overworld).getInfectionTier(overworld);
            }
         }
      }
   }

   private static void startFinalDeathCutscene(FirstbornAvatarEntity firstborn, FirstbornPhaseManager.PhaseState state) {
      state.deathCutsceneActive = true;
      state.deathCutsceneTick = 0;
      state.deathMessageOneSent = false;
      state.deathMessageTwoSent = false;
      state.deathMessageThreeSent = false;
      state.deathEscapePlayed = false;
      state.leashActive = false;
      state.leashCooldown = 0;
      cleanupFinalDeathCutsceneStartState(firstborn);
      FirstbornPhaseOneAttackCycleManager.clearFirstborn(firstborn);
      FirstbornLaterPhaseAttackCycleManager.clearFirstborn(firstborn);
      firstborn.setHealth(1.0F);
      firstborn.setInvulnerable(true);
      firstborn.setDeltaMovement(Vec3.ZERO);
      firstborn.clearForcedWorldHoverPosition();
      firstborn.clearRelativeHoverOffset();
      firstborn.beginManagedFirstbornAttack(40, "idleconcealed");
      firstborn.useConcealedIdleAnim();
      firstborn.setVortexRadiusOverTime(0.15F, 240);
   }

   private static void tickFinalDeathCutscene(FirstbornAvatarEntity firstborn, FirstbornPhaseManager.PhaseState state) {
      firstborn.setHealth(1.0F);
      firstborn.setInvulnerable(true);
      firstborn.useConcealedIdleAnim();
      firstborn.tickManagedFirstbornAttack(state.deathCutsceneTick);
      firstborn.setDeltaMovement(firstborn.getDeltaMovement().scale(0.55));
      if (!state.deathMessageOneSent) {
         state.deathMessageOneSent = true;
         broadcastFirstbornMessage(firstborn, redMessage("ENOUGH! I will tolerate your pestering no longer!"));
      }

      if (!state.deathMessageTwoSent && state.deathCutsceneTick >= 80) {
         state.deathMessageTwoSent = true;
         broadcastFirstbornMessage(
            firstborn,
            redMessage(
               "Your world is not worth my attention anymore! How does that feel, Heretic? That you have only won because I allowed it? And for no other reason!"
            )
         );
      }

      if (!state.deathMessageThreeSent && state.deathCutsceneTick >= 160) {
         state.deathMessageThreeSent = true;
         sendPersonalizedDeathMessageThree(firstborn);
      }

      if (state.deathCutsceneTick % 5 == 0) {
         spawnDeathFlailTendril(firstborn);
      }

      if (state.deathCutsceneTick >= 240) {
         if (!state.deathEscapePlayed) {
            state.deathEscapePlayed = true;
            playFirstbornSound(firstborn, "firstbornescape", 5.0F, 1.0F);
         }

         state.deathCutsceneActive = false;
         FINAL_DEATH_CUTSCENE_COMPLETED.add(firstborn.getUUID());
         firstborn.finishFirstbornCutsceneDeath();
      } else {
         state.deathCutsceneTick++;
      }
   }

   private static void spawnDeathFlailTendril(FirstbornAvatarEntity firstborn) {
      if (firstborn != null && !firstborn.level().isClientSide) {
         Vec3 center = firstborn.position().add(0.0, (double)firstborn.getBbHeight() * 0.5, 0.0);
         double angle = firstborn.getRandom().nextDouble() * Math.PI * 2.0;
         double y = -0.55 + firstborn.getRandom().nextDouble() * 1.1;
         double flat = Math.sqrt(Math.max(0.0, 1.0 - y * y));
         Vec3 direction = new Vec3(Math.cos(angle) * flat, y, Math.sin(angle) * flat);
         if (direction.lengthSqr() < 1.0E-7) {
            direction = new Vec3(1.0, 0.0, 0.0);
         }

         direction = direction.normalize();
         double distance = 8.0 + firstborn.getRandom().nextDouble() * 26.0;
         Vec3 target = center.add(direction.scale(distance));
         FirstbornVortexTendrilManager.extendToPosition(firstborn, target, 3, 0, 9);
      }
   }

   private static Component deathMessageThree() {
      MutableComponent base = Component.literal("May you never rest again, knowing that I am always watching, ")
         .withStyle(style -> style.withColor(TextColor.fromRgb(16719904)));
      MutableComponent player = Component.literal("player").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD});
      MutableComponent end = Component.literal(".").withStyle(style -> style.withColor(TextColor.fromRgb(16719904)));
      return base.append(player).append(end);
   }

   private static void despawnOlderFirstbornsInEmptiness(ServerLevel emptiness, FirstbornAvatarEntity keeper) {
      if (emptiness != null && keeper != null) {
         List<FirstbornAvatarEntity> duplicates = new ArrayList<>();

         for (Entity entity : emptiness.getAllEntities()) {
            if (entity instanceof FirstbornAvatarEntity) {
               FirstbornAvatarEntity other = (FirstbornAvatarEntity)entity;
               if (!other.isRemoved() && !other.getUUID().equals(keeper.getUUID())) {
                  duplicates.add(other);
               }
            }
         }

         for (FirstbornAvatarEntity duplicate : duplicates) {
            quietlyDiscardDuplicateFirstborn(duplicate);
         }
      }
   }

   private static void quietlyDiscardDuplicateFirstborn(FirstbornAvatarEntity duplicate) {
      if (duplicate != null && !duplicate.level().isClientSide && !duplicate.isRemoved()) {
         UUID uuid = duplicate.getUUID();
         STATES.remove(uuid);
         FINAL_DEATH_CUTSCENE_COMPLETED.remove(uuid);
         FirstbornPhaseOneAttackCycleManager.clearFirstborn(duplicate);
         FirstbornLaterPhaseAttackCycleManager.clearFirstborn(duplicate);
         SUPPRESSED_REMOVAL_CALLBACKS.add(uuid);
         duplicate.discard();
      }
   }

   private static final class PhaseState {
      boolean phaseTwoIntroActive = false;
      int phaseTwoIntroTick = 0;
      boolean deathCutsceneActive = false;
      int deathCutsceneTick = 0;
      boolean deathMessageOneSent = false;
      boolean deathMessageTwoSent = false;
      boolean deathMessageThreeSent = false;
      boolean deathEscapePlayed = false;
      boolean messageOneSent = false;
      boolean messageTwoSent = false;
      boolean phaseThreeIntroActive = false;
      int phaseThreeIntroTick = 0;
      boolean phaseThreeMessageOneSent = false;
      boolean phaseThreeMessageTwoSent = false;
      boolean phaseThreeMessageThreeSent = false;
      boolean phaseThreeMessageFourSent = false;
      boolean phaseThreeMessageFiveSent = false;
      boolean phaseThreeKidnapStarted = false;
      boolean phaseThreeTransferDone = false;
      UUID phaseThreeVictimUuid = null;
      boolean emptinessFightActive = false;
      boolean leashActive = true;
      int leashCooldown = 0;
      int nonPlayerConsumeCooldown = 0;
      double oldTargetXZRadius;
      double oldTargetYOffset;

      PhaseState(FirstbornAvatarEntity firstborn) {
         this.oldTargetXZRadius = firstborn.preferredTargetXZRadius;
         this.oldTargetYOffset = firstborn.preferredTargetYOffset;
      }
   }
}
