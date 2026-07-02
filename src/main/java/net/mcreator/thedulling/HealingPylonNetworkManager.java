package net.mcreator.thedulling;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.entity.DrillerEntity;
import net.mcreator.thedulling.entity.DullchestEntity;
import net.mcreator.thedulling.entity.HealingPylonEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class HealingPylonNetworkManager {
   private static final int NETWORK_REBUILD_BASE_INTERVAL_TICKS = 60;
   private static final int NETWORK_REBUILD_EXTRA_TICKS_PER_PYLON = 6;
   private static final int NETWORK_REBUILD_MAX_INTERVAL_TICKS = 600;
   private static final int LOCAL_SCAN_BASE_INTERVAL_TICKS = 30;
   private static final int LOCAL_SCAN_EXTRA_TICKS_PER_PYLON = 2;
   private static final int LOCAL_SCAN_MAX_INTERVAL_TICKS = 200;
   private static final int MAX_LOCAL_SCANS_PER_TICK_SMALL_NETWORK = 5;
   private static final int MAX_LOCAL_SCANS_PER_TICK_MEDIUM_NETWORK = 2;
   private static final int MAX_LOCAL_SCANS_PER_TICK_LARGE_NETWORK = 1;
   private static final int STORAGE_EVALUATION_BASE_INTERVAL_TICKS = 80;
   private static final int STORAGE_EVALUATION_EXTRA_TICKS_PER_PYLON = 5;
   private static final int STORAGE_EVALUATION_MAX_INTERVAL_TICKS = 400;
   private static final int BASE_BALANCE_BASE_INTERVAL_TICKS = 120;
   private static final int BASE_BALANCE_EXTRA_TICKS_PER_PYLON = 5;
   private static final int BASE_BALANCE_MAX_INTERVAL_TICKS = 500;
   private static final int CREATED_DULLCHEST_FULL_SCAN_INTERVAL_TICKS = 200;
   private static final int TRANSPORT_GRAB_INTERVAL_TICKS = 10;
   private static final double NETWORK_LINK_RANGE = 48.0;
   private static final double NETWORK_RADIUS_BONUS_PER_EXTRA_PYLON = 0.75;
   private static final double NETWORK_RADIUS_BONUS_CAP = 5.0;
   private static final int NETWORK_RADIUS_EFFECTIVE_SIZE_CAP = 8;
   private static final int DAMAGE_RESISTANCE_EFFECTIVE_SIZE_CAP = 120;
   private static final int TRANSPORT_TASK_TICKS = 200;
   private static final int ALERT_TASK_TICKS = 160;
   private static final int TRANSFORMATION_TASK_TICKS = 60;
   private static final int VACUUM_TASK_TICKS = 160;
   private static final int TRANSPORT_MIN_IDLE_ALLIES_AT_SOURCE = 1;
   private static final int MAX_TRANSPORTING_PER_PYLON = 5;
   private static final int MAX_TRANSPORTING_ITEMS_PER_VACUUM = 8;
   private static final int MAX_VACUUM_CANDIDATES_TO_PROCESS = 16;
   private static final double TRANSPORT_SPEED_BLOCKS_PER_TICK = 0.85;
   private static final double ITEM_TRANSPORT_SPEED_BLOCKS_PER_TICK = 0.95;
   private static final double TRANSPORT_PICKUP_RADIUS = 6.0;
   private static final double ALERT_ENEMY_SCAN_RADIUS = 9.0;
   private static final double ALLY_TARGET_CHECK_RADIUS = 12.0;
   private static final int DRILLER_NETWORK_MIN_SIZE = 13;
   private static final int ENCHANTED_NETWORK_MIN_SIZE = 9;
   private static final int STORM_NETWORK_MIN_SIZE = 21;
   private static final int STORM_TASK_TICKS = 600;
   private static final int STORM_COOLDOWN_TICKS = 30;
   private static final int STORM_STRIKE_DELAY_TICKS = 10;
   private static final double STORM_TARGET_RADIUS = 14.0;
   private static final int MAX_TRANSPORTING_XP_PER_VACUUM = 8;
   private static final double XP_CAPTURE_DISTANCE = 1.15;
   private static final double XP_TRANSPORT_SPEED_BLOCKS_PER_TICK = 0.95;
   private static final int OBSTRUCTION_SCAN_INTERVAL_TICKS = 20;
   private static final int DRILLER_TRANSFORM_TICKS = 60;
   private static final double DRILLER_SEARCH_RADIUS = 48.0;
   private static final String DRILLER_DUTY_MARKER_TAG = "thedulling:pylon_drill_marker";
   private static final int STORAGE_NETWORK_MIN_SIZE = 7;
   private static final double DULLCHEST_SPACING_WEIGHT = 3.0;
   private static final double ITEM_CAPTURE_DISTANCE = 1.15;
   private static final int UNDER_ATTACK_MEMORY_TICKS = 160;
   private static final String CREATED_DULLCHEST_MEMORY_KEY = "DullingNetworkCreatedChest";
   private static final double CRITICAL_HEALING_HEALTH_FRACTION = 0.6;
   private static final HealingPylonNetworkManager.PylonType[] BASE_TYPES = new HealingPylonNetworkManager.PylonType[]{
      HealingPylonNetworkManager.PylonType.HEALING,
      HealingPylonNetworkManager.PylonType.SPEED,
      HealingPylonNetworkManager.PylonType.ARMOR,
      HealingPylonNetworkManager.PylonType.STRENGTH
   };
   private static final TagKey<EntityType<?>> DULL_ENTITY_TYPE_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final TagKey<EntityType<?>> BOSS_ENTITY_TYPE_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "boss"));
   private static final TagKey<EntityType<?>> SPECIAL_ENTITY_TYPE_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "special"));
   private static final Map<ResourceKey<Level>, HealingPylonNetworkManager.LevelState> STATES = new HashMap<>();

   private HealingPylonNetworkManager() {
   }

   private static int adaptiveNetworkRebuildInterval(HealingPylonNetworkManager.LevelState state) {
      int count = Math.max(0, state.cachedActivePylonCount);
      return Math.min(600, 60 + Math.max(0, count - 8) * 6);
   }

   private static int adaptiveLocalScanInterval(HealingPylonNetworkManager.LevelState state) {
      int count = Math.max(0, state.cachedActivePylonCount);
      return Math.min(200, 30 + Math.max(0, count - 8) * 2);
   }

   private static int adaptiveStorageEvaluationInterval(HealingPylonNetworkManager.LevelState state) {
      int count = Math.max(0, state.cachedActivePylonCount);
      return Math.min(400, 80 + Math.max(0, count - 8) * 5);
   }

   private static int adaptiveBaseBalanceInterval(HealingPylonNetworkManager.LevelState state) {
      int count = Math.max(0, state.cachedActivePylonCount);
      return Math.min(500, 120 + Math.max(0, count - 8) * 5);
   }

   private static boolean shouldRunLocalScan(HealingPylonNetworkManager.LevelState state, HealingPylonEntity pylon, long now) {
      int interval = Math.max(1, adaptiveLocalScanInterval(state));
      int salt = Math.floorMod(pylon.getUUID().hashCode(), interval);
      return Math.floorMod((int)now + salt, interval) == 0;
   }

   private static boolean tryConsumeLocalScanBudget(HealingPylonNetworkManager.LevelState state, long now) {
      if (state.localScanBudgetTick != now) {
         state.localScanBudgetTick = now;
         state.localScansThisTick = 0;
      }

      int count = Math.max(0, state.cachedActivePylonCount);
      int budget;
      if (count <= 12) {
         budget = 5;
      } else if (count <= 28) {
         budget = 2;
      } else {
         budget = 1;
      }

      if (state.localScansThisTick >= budget) {
         return false;
      } else {
         state.localScansThisTick++;
         return true;
      }
   }

   private static boolean isKnownToNetworkState(HealingPylonNetworkManager.LevelState state, UUID pylonId) {
      return state.activePylons.contains(pylonId)
         || state.connectedTo.containsKey(pylonId)
         || state.pathAdjacency.containsKey(pylonId)
         || state.networkIdByPylon.containsKey(pylonId)
         || state.underAttackUntil.containsKey(pylonId)
         || state.transportJobsBySourcePylon.containsKey(pylonId)
         || state.transformJobsByPylon.containsKey(pylonId)
         || state.vacuumJobsBySourcePylon.containsKey(pylonId)
         || state.drillerSpawnJobsByPylon.containsKey(pylonId)
         || state.dullchestByDepositPylon.containsKey(pylonId)
         || state.stormJobsByPylon.containsKey(pylonId);
   }

   private static void removePylonFromPathAdjacency(HealingPylonNetworkManager.LevelState state, UUID pylonId) {
      if (state != null && pylonId != null) {
         state.pathAdjacency.remove(pylonId);

         for (Set<UUID> neighbors : state.pathAdjacency.values()) {
            neighbors.remove(pylonId);
         }
      }
   }

   private static HealingPylonNetworkManager.LevelState stateFor(Level level) {
      return STATES.computeIfAbsent(level.dimension(), key -> new HealingPylonNetworkManager.LevelState());
   }

   public static HealingPylonNetworkManager.PylonType randomBaseType(RandomSource random) {
      int roll = random.nextInt(4);

      return switch (roll) {
         case 0 -> HealingPylonNetworkManager.PylonType.HEALING;
         case 1 -> HealingPylonNetworkManager.PylonType.SPEED;
         case 2 -> HealingPylonNetworkManager.PylonType.ARMOR;
         default -> HealingPylonNetworkManager.PylonType.STRENGTH;
      };
   }

   public static void onPylonCarried(HealingPylonEntity pylon) {
      if (pylon != null && pylon.level() instanceof ServerLevel serverLevel) {
         HealingPylonNetworkManager.LevelState var7 = stateFor(serverLevel);
         UUID pylonId = pylon.getUUID();
         var7.activePylons.remove(pylonId);
         var7.connectedTo.remove(pylonId);
         removePylonFromPathAdjacency(var7, pylonId);
         var7.networkIdByPylon.remove(pylonId);
         var7.underAttackUntil.remove(pylonId);
         var7.transportJobsBySourcePylon.remove(pylonId);
         var7.transformJobsByPylon.remove(pylonId);
         var7.vacuumJobsBySourcePylon.remove(pylonId);
         HealingPylonNetworkManager.DrillerSpawnJob drillerSpawnJob = var7.drillerSpawnJobsByPylon.remove(pylonId);
         if (drillerSpawnJob != null) {
            HealingPylonNetworkManager.DrillerBeamJob beamJob = var7.drillerJobsByBeamKey.get(drillerSpawnJob.beamKey);
            if (beamJob != null && beamJob.drillerId == null) {
               var7.drillerJobsByBeamKey.remove(drillerSpawnJob.beamKey);
            }
         }

         unlinkDepositPylon(serverLevel, var7, pylonId, true);

         for (HealingPylonNetworkManager.TransportInstance instance : new ArrayList<>(var7.transportedEntities.values())) {
            if (pylonId.equals(instance.sourcePylonId) || pylonId.equals(instance.destinationPylonId) || instance.path.contains(pylonId)) {
               releaseTransportedEntity(serverLevel, var7, instance, null);
            }
         }

         for (HealingPylonNetworkManager.ItemTransportInstance instancex : new ArrayList<>(var7.transportedItems.values())) {
            if (pylonId.equals(instancex.sourcePylonId) || pylonId.equals(instancex.depositPylonId) || instancex.path.contains(pylonId)) {
               releaseTransportedItem(serverLevel, var7, instancex);
            }
         }

         pylon.setNetworkTargetUUID(null);
         if (pylon.getPylonType().taskType) {
            pylon.setPylonType(randomBaseType(pylon.getRandom()));
            pylon.setTaskTicksRemaining(0);
         }
      }
   }

   public static void serverTickPylon(HealingPylonEntity pylon, ServerLevel level) {
      if (pylon != null && level != null && pylon.isAlive() && !pylon.isRemoved()) {
         HealingPylonNetworkManager.LevelState state = stateFor(level);
         long now = level.getGameTime();
         if (state.lastTransportTick != now) {
            state.lastTransportTick = now;
            tickTransportedEntities(level, state);
            tickTransportedItems(level, state);
            tickTransportedXp(level, state);
            tickStormPylons(level, state);
            evaluateDrillerBeamMaintenance(level, state, now);
         }

         if (pylon.isBeingCarriedByAnyEntity()) {
            UUID id = pylon.getUUID();
            if (isKnownToNetworkState(state, id) || pylon.getNetworkTargetUUID().isPresent() || pylon.getPylonType().taskType) {
               onPylonCarried(pylon);
            }
         } else {
            if (state.lastNetworkRebuildTick == Long.MIN_VALUE || now - state.lastNetworkRebuildTick >= (long)adaptiveNetworkRebuildInterval(state)) {
               rebuildNetworks(level, state);
            }

            if (shouldRunLocalScan(state, pylon, now) && tryConsumeLocalScanBudget(state, now)) {
               updateLocalCounts(level, state, pylon);
               evaluateAlertState(level, state, pylon);
            }

            if (state.lastStorageEvaluationTick == Long.MIN_VALUE || now - state.lastStorageEvaluationTick >= (long)adaptiveStorageEvaluationInterval(state)) {
               state.lastStorageEvaluationTick = now;
               evaluateStorageNetworks(level, state);
            }

            if (state.lastBaseBalanceTick == Long.MIN_VALUE || now - state.lastBaseBalanceTick >= (long)adaptiveBaseBalanceInterval(state)) {
               state.lastBaseBalanceTick = now;
               evaluateBaseTypeBalance(level, state);
            }

            HealingPylonNetworkManager.PylonType type = pylon.getPylonType();
            if (type == HealingPylonNetworkManager.PylonType.DEPOSIT) {
               validateDepositPylon(level, state, pylon);
            } else {
               if (type.taskType) {
                  if (getNetworkSize(level, pylon) <= 1 || !state.activePylons.contains(pylon.getUUID())) {
                     stopTaskAndReturnBase(level, state, pylon);
                     return;
                  }

                  if (type == HealingPylonNetworkManager.PylonType.ALERT) {
                     if (!hasUnhandledEnemyThreat(level, pylon)) {
                        stopTaskAndReturnBase(level, state, pylon);
                        return;
                     }

                     ensureTransportForAlert(level, state, pylon);
                     pylon.setTaskTicksRemaining(Math.max(0, pylon.getTaskTicksRemaining() - 1));
                     if (pylon.getTaskTicksRemaining() <= 0) {
                        stopTaskAndReturnBase(level, state, pylon);
                     }
                  } else if (type == HealingPylonNetworkManager.PylonType.TRANSPORT) {
                     tickTransportSource(level, state, pylon);
                     pylon.setTaskTicksRemaining(Math.max(0, pylon.getTaskTicksRemaining() - 1));
                     if (pylon.getTaskTicksRemaining() <= 0) {
                        stopTaskAndReturnBase(level, state, pylon);
                     }
                  } else if (type == HealingPylonNetworkManager.PylonType.TRANSFORMATION) {
                     tickTransformationPylon(level, state, pylon);
                  } else if (type == HealingPylonNetworkManager.PylonType.VACUUM) {
                     tickVacuumPylon(level, state, pylon);
                     pylon.setTaskTicksRemaining(Math.max(0, pylon.getTaskTicksRemaining() - 1));
                     if (pylon.getTaskTicksRemaining() <= 0) {
                        stopTaskAndReturnBase(level, state, pylon);
                     }
                  } else if (type == HealingPylonNetworkManager.PylonType.STORM) {
                     tickStormPylon(level, state, pylon);
                     pylon.setTaskTicksRemaining(Math.max(0, pylon.getTaskTicksRemaining() - 1));
                     if (pylon.getTaskTicksRemaining() <= 0) {
                        stopTaskAndReturnBase(level, state, pylon);
                     }
                  } else if (type == HealingPylonNetworkManager.PylonType.ENCHANTED) {
                     validateEnchantedPylon(level, state, pylon);
                  }
               }
            }
         }
      }
   }

   private static void rebuildNetworks(ServerLevel level, HealingPylonNetworkManager.LevelState state) {
      state.lastNetworkRebuildTick = level.getGameTime();
      state.activePylons.clear();
      state.connectedTo.clear();
      state.pathAdjacency.clear();
      state.networkIdByPylon.clear();
      state.pylonsByNetworkId.clear();
      state.nextNetworkId = 1;
      List<HealingPylonEntity> pylons = new ArrayList<>();

      for (Entity entity : level.getAllEntities()) {
         if (entity instanceof HealingPylonEntity) {
            HealingPylonEntity pylon = (HealingPylonEntity)entity;
            if (pylon.isAlive() && !pylon.isRemoved() && !pylon.isBeingCarriedByAnyEntity()) {
               pylons.add(pylon);
               UUID id = pylon.getUUID();
               state.activePylons.add(id);
               state.pathAdjacency.put(id, new HashSet<>());
            }
         }
      }

      state.cachedActivePylonCount = pylons.size();
      if (!pylons.isEmpty()) {
         double linkRangeSqr = 2304.0;

         for (int i = 0; i < pylons.size(); i++) {
            HealingPylonEntity a = pylons.get(i);
            UUID aId = a.getUUID();

            for (int j = i + 1; j < pylons.size(); j++) {
               HealingPylonEntity b = pylons.get(j);
               double dist = a.distanceToSqr(b);
               if (!(dist > linkRangeSqr)) {
                  UUID bId = b.getUUID();
                  state.pathAdjacency.computeIfAbsent(aId, key -> new HashSet<>()).add(bId);
                  state.pathAdjacency.computeIfAbsent(bId, key -> new HashSet<>()).add(aId);
               }
            }
         }

         for (HealingPylonEntity pylon : pylons) {
            UUID pylonId = pylon.getUUID();
            Set<UUID> neighbors = state.pathAdjacency.getOrDefault(pylonId, Collections.emptySet());
            UUID nearestId = null;
            double bestDist = Double.MAX_VALUE;

            for (UUID otherId : neighbors) {
               Entity otherEntity = level.getEntity(otherId);
               if (otherEntity instanceof HealingPylonEntity) {
                  HealingPylonEntity other = (HealingPylonEntity)otherEntity;
                  if (other.isAlive() && !other.isRemoved() && !other.isBeingCarriedByAnyEntity()) {
                     double dist = pylon.distanceToSqr(other);
                     if (dist < bestDist) {
                        bestDist = dist;
                        nearestId = otherId;
                     }
                  }
               }
            }

            if (nearestId != null) {
               state.connectedTo.put(pylonId, nearestId);
            }
         }

         assignNetworkIds(level, state, pylons);

         for (HealingPylonEntity pylon : pylons) {
            pylon.setNetworkTargetUUID(state.connectedTo.get(pylon.getUUID()));
         }

         for (HealingPylonEntity pylon : pylons) {
            if (pylon.getPylonType().taskType && getNetworkSize(level, pylon) <= 1) {
               stopTransportJob(level, state, pylon);
               pylon.setPylonType(randomBaseType(pylon.getRandom()));
               pylon.setTaskTicksRemaining(0);
            }
         }
      }
   }

   private static boolean bridgeClosestNearbyNetworks(ServerLevel level, HealingPylonNetworkManager.LevelState state) {
      if (state.pylonsByNetworkId.size() <= 1) {
         return false;
      } else {
         HealingPylonNetworkManager.BridgeCandidate best = null;
         List<Integer> networkIds = new ArrayList<>(state.pylonsByNetworkId.keySet());

         for (int i = 0; i < networkIds.size(); i++) {
            for (int j = i + 1; j < networkIds.size(); j++) {
               int idA = networkIds.get(i);
               int idB = networkIds.get(j);
               Set<UUID> membersA = state.pylonsByNetworkId.get(idA);
               Set<UUID> membersB = state.pylonsByNetworkId.get(idB);
               if (membersA != null && membersB != null && !membersA.isEmpty() && !membersB.isEmpty() && membersA.size() != membersB.size()) {
                  Set<UUID> smaller = membersA.size() < membersB.size() ? membersA : membersB;
                  Set<UUID> larger = smaller == membersA ? membersB : membersA;
                  HealingPylonNetworkManager.BridgeCandidate candidate = findClosestViableBridge(level, state, smaller, larger);
                  if (candidate != null && (best == null || candidate.distanceSqr < best.distanceSqr)) {
                     best = candidate;
                  }
               }
            }
         }

         if (best == null) {
            return false;
         } else {
            state.connectedTo.put(best.fromPylonId, best.toPylonId);
            return true;
         }
      }
   }

   private static HealingPylonNetworkManager.BridgeCandidate findClosestViableBridge(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, Set<UUID> smaller, Set<UUID> larger
   ) {
      HealingPylonNetworkManager.BridgeCandidate best = null;

      for (UUID smallId : smaller) {
         Entity smallEntity = level.getEntity(smallId);
         if (smallEntity instanceof HealingPylonEntity) {
            HealingPylonEntity smallPylon = (HealingPylonEntity)smallEntity;
            if (smallPylon.isAlive()
               && !smallPylon.isRemoved()
               && !smallPylon.isBeingCarriedByAnyEntity()
               && wouldNetworkRemainConnectedAfterReplacingLink(state, smaller, smallId)) {
               for (UUID largeId : larger) {
                  Entity largeEntity = level.getEntity(largeId);
                  if (largeEntity instanceof HealingPylonEntity) {
                     HealingPylonEntity largePylon = (HealingPylonEntity)largeEntity;
                     if (largePylon.isAlive() && !largePylon.isRemoved() && !largePylon.isBeingCarriedByAnyEntity()) {
                        double dist = smallPylon.distanceToSqr(largePylon);
                        if (!(dist > 2304.0) && (best == null || dist < best.distanceSqr)) {
                           best = new HealingPylonNetworkManager.BridgeCandidate(smallId, largeId, dist);
                        }
                     }
                  }
               }
            }
         }
      }

      return best;
   }

   private static boolean wouldNetworkRemainConnectedAfterReplacingLink(HealingPylonNetworkManager.LevelState state, Set<UUID> members, UUID sourceId) {
      if (members.size() <= 1) {
         return true;
      } else {
         Map<UUID, Set<UUID>> adjacency = new HashMap<>();

         for (UUID member : members) {
            adjacency.computeIfAbsent(member, key -> new HashSet<>());
         }

         for (Entry<UUID, UUID> entry : state.connectedTo.entrySet()) {
            UUID a = entry.getKey();
            UUID b = entry.getValue();
            if (members.contains(a) && members.contains(b) && !a.equals(sourceId)) {
               adjacency.computeIfAbsent(a, key -> new HashSet<>()).add(b);
               adjacency.computeIfAbsent(b, key -> new HashSet<>()).add(a);
            }
         }

         UUID start = members.iterator().next();
         Set<UUID> seen = new HashSet<>();
         ArrayDeque<UUID> queue = new ArrayDeque<>();
         seen.add(start);
         queue.add(start);

         while (!queue.isEmpty()) {
            UUID current = queue.removeFirst();

            for (UUID next : adjacency.getOrDefault(current, Collections.emptySet())) {
               if (seen.add(next)) {
                  queue.addLast(next);
               }
            }
         }

         return seen.containsAll(members);
      }
   }

   private static void assignNetworkIds(ServerLevel level, HealingPylonNetworkManager.LevelState state, List<HealingPylonEntity> pylons) {
      Map<UUID, Set<UUID>> adjacency = buildAdjacency(state);
      Set<UUID> seen = new HashSet<>();

      for (HealingPylonEntity pylon : pylons) {
         UUID start = pylon.getUUID();
         if (seen.add(start)) {
            int networkId = state.nextNetworkId++;
            Set<UUID> members = new HashSet<>();
            ArrayDeque<UUID> queue = new ArrayDeque<>();
            queue.add(start);

            while (!queue.isEmpty()) {
               UUID current = queue.removeFirst();
               members.add(current);
               state.networkIdByPylon.put(current, networkId);

               for (UUID next : adjacency.getOrDefault(current, Collections.emptySet())) {
                  if (seen.add(next)) {
                     queue.addLast(next);
                  }
               }
            }

            state.pylonsByNetworkId.put(networkId, members);
         }
      }
   }

   private static Map<UUID, Set<UUID>> buildAdjacency(HealingPylonNetworkManager.LevelState state) {
      if (state == null) {
         return Collections.emptyMap();
      } else if (!state.pathAdjacency.isEmpty()) {
         return state.pathAdjacency;
      } else {
         Map<UUID, Set<UUID>> adjacency = new HashMap<>();

         for (UUID pylonId : state.activePylons) {
            adjacency.computeIfAbsent(pylonId, key -> new HashSet<>());
         }

         for (Entry<UUID, UUID> entry : state.connectedTo.entrySet()) {
            UUID a = entry.getKey();
            UUID b = entry.getValue();
            if (state.activePylons.contains(a) && state.activePylons.contains(b)) {
               adjacency.computeIfAbsent(a, key -> new HashSet<>()).add(b);
               adjacency.computeIfAbsent(b, key -> new HashSet<>()).add(a);
            }
         }

         return adjacency;
      }
   }

   private static void updateLocalCounts(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity pylon) {
      double radius = 9.0;
      double radiusSqr = radius * radius;
      int allies = 0;
      int enemies = 0;
      AABB box = pylon.getBoundingBox().inflate(radius);

      for (LivingEntity entity : level.getEntitiesOfClass(
         LivingEntity.class, box, entityx -> entityx != pylon && entityx.isAlive() && pylon.distanceToSqr(entityx) <= radiusSqr
      )) {
         if (isDullAlly(entity)) {
            allies++;
         } else if (isEnemyOfDulling(level, entity, pylon.getType())) {
            enemies++;
         }
      }

      state.localAllyCounts.put(pylon.getUUID(), allies);
      state.localEnemyCounts.put(pylon.getUUID(), enemies);
      pylon.localDullAllyCount = allies;
      pylon.localDullEnemyCount = enemies;
   }

   public static void onPylonHurt(HealingPylonEntity pylon, LivingEntity attacker) {
      if (pylon != null && attacker != null && pylon.level() instanceof ServerLevel level) {
         if (isEnemyOfDulling(level, attacker, pylon.getType())) {
            if (!(pylon.distanceToSqr(attacker) > 81.0)) {
               if (!isEnemyTargetedByDullAlly(level, attacker)) {
                  HealingPylonNetworkManager.LevelState state = stateFor(level);
                  triggerAlert(level, state, pylon);
               }
            }
         }
      }
   }

   private static HealingPylonEntity chooseTransportSource(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity alertPylon) {
      int networkId = state.networkIdByPylon.getOrDefault(alertPylon.getUUID(), -1);
      if (networkId < 0) {
         return null;
      } else {
         Set<UUID> members = state.pylonsByNetworkId.get(networkId);
         if (members != null && members.size() > 1) {
            HealingPylonEntity best = null;
            int bestIdleAllies = 0;
            double bestDistance = Double.MAX_VALUE;

            for (UUID memberId : members) {
               if (!memberId.equals(alertPylon.getUUID())) {
                  Entity entity = level.getEntity(memberId);
                  if (entity instanceof HealingPylonEntity) {
                     HealingPylonEntity pylon = (HealingPylonEntity)entity;
                     if (pylon.isAlive() && !pylon.isRemoved() && !pylon.isBeingCarriedByAnyEntity() && !pylon.getPylonType().taskType) {
                        int idleAllies = countIdleTransportAllies(level, pylon);
                        if (idleAllies >= 1) {
                           double dist = pylon.distanceToSqr(alertPylon);
                           if (idleAllies > bestIdleAllies || idleAllies == bestIdleAllies && dist < bestDistance) {
                              best = pylon;
                              bestIdleAllies = idleAllies;
                              bestDistance = dist;
                           }
                        }
                     }
                  }
               }
            }

            return best;
         } else {
            return null;
         }
      }
   }

   private static void startTransportTask(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity source, HealingPylonEntity destination
   ) {
      if (source != null && destination != null) {
         source.clearAllBeamTargets(level);
         source.setPylonType(HealingPylonNetworkManager.PylonType.TRANSPORT);
         source.setTaskTicksRemaining(200);
         state.transportJobsBySourcePylon.put(source.getUUID(), new HealingPylonNetworkManager.TransportJob(source.getUUID(), destination.getUUID()));
         tickTransportSource(level, state, source);
      }
   }

   private static void stopTransportJob(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity source) {
      if (source != null) {
         UUID sourceId = source.getUUID();
         state.transportJobsBySourcePylon.remove(sourceId);
         source.clearAllBeamTargets(level);

         for (HealingPylonNetworkManager.TransportInstance instance : new ArrayList<>(state.transportedEntities.values())) {
            if (sourceId.equals(instance.sourcePylonId)) {
               releaseTransportedEntity(level, state, instance, null);
            }
         }
      }
   }

   private static void tickTransportSource(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity source) {
      HealingPylonNetworkManager.TransportJob job = state.transportJobsBySourcePylon.get(source.getUUID());
      if (job != null && source.getPylonType() == HealingPylonNetworkManager.PylonType.TRANSPORT) {
         if (level.getEntity(job.destinationPylonId) instanceof HealingPylonEntity destination
            && destination.isAlive()
            && !destination.isRemoved()
            && !destination.isBeingCarriedByAnyEntity()) {
            job.grabCooldown--;
            if (job.grabCooldown > 0) {
               refreshTransportBeamSlots(level, state, source);
               return;
            }

            job.grabCooldown = 10;
            List<UUID> path = getNetworkPath(level, source.getUUID(), destination.getUUID());
            if (path.isEmpty()) {
               stopTransportJob(level, state, source);
               source.setPylonType(randomBaseType(source.getRandom()));
               source.setTaskTicksRemaining(0);
               return;
            }

            int currentCount = countTransportingFromSource(state, source.getUUID());
            int openSlots = Math.max(0, 5 - currentCount);
            if (openSlots <= 0) {
               refreshTransportBeamSlots(level, state, source);
               return;
            }

            double radius = 6.0;
            double radiusSqr = radius * radius;
            List<LivingEntity> candidates = level.getEntitiesOfClass(
               LivingEntity.class,
               source.getBoundingBox().inflate(radius),
               entity -> entity != source
                     && entity.isAlive()
                     && source.distanceToSqr(entity) <= radiusSqr
                     && isValidTransportAlly(entity)
                     && isIdleTransportAlly(entity)
                     && !state.transportedEntities.containsKey(entity.getUUID())
            );
            candidates.sort(Comparator.comparingDouble(source::distanceToSqr));

            for (LivingEntity candidate : candidates) {
               if (openSlots <= 0) {
                  break;
               }

               beginTransport(level, state, source, destination, candidate, path);
               openSlots--;
            }

            refreshTransportBeamSlots(level, state, source);
            return;
         }

         stopTransportJob(level, state, source);
         source.setPylonType(randomBaseType(source.getRandom()));
         source.setTaskTicksRemaining(0);
      }
   }

   private static void beginTransport(
      ServerLevel level,
      HealingPylonNetworkManager.LevelState state,
      HealingPylonEntity source,
      HealingPylonEntity destination,
      LivingEntity entity,
      List<UUID> path
   ) {
      HealingPylonNetworkManager.TransportInstance instance = new HealingPylonNetworkManager.TransportInstance(
         entity, source.getUUID(), destination.getUUID(), path
      );
      state.transportedEntities.put(entity.getUUID(), instance);
      entity.setNoGravity(true);
      entity.noPhysics = true;
      entity.setInvulnerable(true);
      entity.setDeltaMovement(Vec3.ZERO);
      entity.fallDistance = 0.0F;
      if (entity instanceof Mob mob) {
         mob.setTarget(null);
         mob.getNavigation().stop();
         mob.setNoAi(true);
      }

      Vec3 start = source.getHealingOrbWorldPos(1.0F);
      entity.teleportTo(start.x, start.y, start.z);
   }

   private static void tickTransportedEntities(ServerLevel level, HealingPylonNetworkManager.LevelState state) {
      if (!state.transportedEntities.isEmpty()) {
         for (HealingPylonNetworkManager.TransportInstance instance : new ArrayList<>(state.transportedEntities.values())) {
            if (level.getEntity(instance.entityId) instanceof LivingEntity living && living.isAlive() && !living.isRemoved()) {
               List<Vec3> points = resolveTransportPath(level, instance.path);
               if (points.size() < 2) {
                  releaseTransportedEntity(level, state, instance, living.position());
               } else {
                  instance.progress += 0.85;
                  double totalLength = getPathLength(points);
                  if (instance.progress >= totalLength) {
                     Entity destinationEntity = level.getEntity(instance.destinationPylonId);
                     Vec3 drop = destinationEntity instanceof HealingPylonEntity pylon ? pylon.position().add(0.0, 0.15, 0.0) : living.position();
                     releaseTransportedEntity(level, state, instance, drop);
                     if (destinationEntity instanceof HealingPylonEntity alertPylon) {
                        onTransportArrivedAtAlert(level, state, alertPylon, living);
                     }
                  } else {
                     Vec3 pos = samplePath(points, instance.progress);
                     living.teleportTo(pos.x, pos.y, pos.z);
                     living.setDeltaMovement(Vec3.ZERO);
                     living.fallDistance = 0.0F;
                  }
               }
               continue;
            }

            state.transportedEntities.remove(instance.entityId);
         }
      }
   }

   private static List<Vec3> resolveTransportPath(ServerLevel level, List<UUID> path) {
      List<Vec3> points = new ArrayList<>();

      for (UUID pylonId : path) {
         if (!(level.getEntity(pylonId) instanceof HealingPylonEntity pylon) || !pylon.isAlive() || pylon.isRemoved() || pylon.isBeingCarriedByAnyEntity()) {
            return Collections.emptyList();
         }

         points.add(pylon.getHealingOrbWorldPos(1.0F));
      }

      return points;
   }

   private static double getPathLength(List<Vec3> points) {
      double length = 0.0;

      for (int i = 1; i < points.size(); i++) {
         length += points.get(i - 1).distanceTo(points.get(i));
      }

      return length;
   }

   private static Vec3 samplePath(List<Vec3> points, double progress) {
      double remaining = progress;

      for (int i = 1; i < points.size(); i++) {
         Vec3 a = points.get(i - 1);
         Vec3 b = points.get(i);
         double len = a.distanceTo(b);
         if (!(len <= 1.0E-6)) {
            if (remaining <= len) {
               return a.lerp(b, remaining / len);
            }

            remaining -= len;
         }
      }

      return points.get(points.size() - 1);
   }

   private static void releaseTransportedEntity(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonNetworkManager.TransportInstance instance, Vec3 dropPos
   ) {
      state.transportedEntities.remove(instance.entityId);
      if (level.getEntity(instance.entityId) instanceof LivingEntity living) {
         living.setNoGravity(instance.oldNoGravity);
         living.noPhysics = instance.oldNoPhysics;
         living.setInvulnerable(instance.oldInvulnerable);
         living.setDeltaMovement(Vec3.ZERO);
         living.fallDistance = 0.0F;
         if (living instanceof Mob mob) {
            mob.setNoAi(instance.oldNoAi);
            mob.getNavigation().stop();
         }

         if (dropPos != null) {
            living.teleportTo(dropPos.x, dropPos.y, dropPos.z);
         }
      }
   }

   private static void refreshTransportBeamSlots(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity source) {
      List<UUID> targets = new ArrayList<>();

      for (HealingPylonNetworkManager.TransportInstance instance : state.transportedEntities.values()) {
         if (source.getUUID().equals(instance.sourcePylonId)) {
            Entity entity = level.getEntity(instance.entityId);
            if (entity instanceof LivingEntity) {
               LivingEntity living = (LivingEntity)entity;
               if (living.isAlive()) {
                  targets.add(living.getUUID());
               }
            }
         }
      }

      for (int i = 0; i < 3; i++) {
         source.setRawBeamTargetUUID(i, i < targets.size() ? targets.get(i) : null);
      }
   }

   private static int countTransportingFromSource(HealingPylonNetworkManager.LevelState state, UUID sourceId) {
      int count = 0;

      for (HealingPylonNetworkManager.TransportInstance instance : state.transportedEntities.values()) {
         if (sourceId.equals(instance.sourcePylonId)) {
            count++;
         }
      }

      return count;
   }

   private static void evaluateBaseTypeBalance(ServerLevel level, HealingPylonNetworkManager.LevelState state) {
      if (state.pylonsByNetworkId.isEmpty()) {
         state.baseBalanceNetworkCursor = 0;
      } else {
         List<Integer> networkIds = new ArrayList<>(state.pylonsByNetworkId.keySet());
         Collections.sort(networkIds);
         if (state.baseBalanceNetworkCursor >= networkIds.size()) {
            state.baseBalanceNetworkCursor = 0;
         }

         int networksThisPass = state.cachedActivePylonCount <= 12 ? 2 : 1;

         for (int i = 0; i < networksThisPass && !networkIds.isEmpty(); i++) {
            if (state.baseBalanceNetworkCursor >= networkIds.size()) {
               state.baseBalanceNetworkCursor = 0;
            }

            int networkId = networkIds.get(state.baseBalanceNetworkCursor++);
            Set<UUID> members = state.pylonsByNetworkId.get(networkId);
            if (members != null && !members.isEmpty()) {
               evaluateBaseTypeBalanceForNetwork(level, members);
            }
         }
      }
   }

   private static void evaluateBaseTypeBalanceForNetwork(ServerLevel level, Set<UUID> members) {
      List<HealingPylonEntity> basePylons = getBasePylonsInNetwork(level, members);
      if (!basePylons.isEmpty()) {
         HealingPylonNetworkManager.DamagedAllyFocus damagedFocus = findMostDamagedAllyNearBasePylons(level, basePylons);
         boolean healingNeeded = damagedFocus != null;
         int healingCount = countBaseType(basePylons, HealingPylonNetworkManager.PylonType.HEALING);
         if (healingNeeded && healingCount <= 0) {
            HealingPylonEntity chosen = damagedFocus.closestPylon != null
               ? damagedFocus.closestPylon
               : chooseSwitchableBasePylon(basePylons, HealingPylonNetworkManager.PylonType.HEALING, true);
            if (chosen != null && chosen.getPylonType() != HealingPylonNetworkManager.PylonType.HEALING) {
               chosen.clearAllBeamTargets(level);
               chosen.setPylonType(HealingPylonNetworkManager.PylonType.HEALING);
            }
         } else {
            rebalanceBaseTypeCounts(level, basePylons, healingNeeded);
         }
      }
   }

   private static List<HealingPylonEntity> getBasePylonsInNetwork(ServerLevel level, Set<UUID> members) {
      List<HealingPylonEntity> result = new ArrayList<>();

      for (UUID memberId : members) {
         Entity entity = level.getEntity(memberId);
         if (entity instanceof HealingPylonEntity) {
            HealingPylonEntity pylon = (HealingPylonEntity)entity;
            if (pylon.isAlive() && !pylon.isRemoved() && !pylon.isBeingCarriedByAnyEntity() && pylon.getPylonType().baseType) {
               result.add(pylon);
            }
         }
      }

      return result;
   }

   private static int countBaseType(List<HealingPylonEntity> pylons, HealingPylonNetworkManager.PylonType type) {
      int count = 0;

      for (HealingPylonEntity pylon : pylons) {
         if (pylon.getPylonType() == type) {
            count++;
         }
      }

      return count;
   }

   private static void rebalanceBaseTypeCounts(ServerLevel level, List<HealingPylonEntity> basePylons, boolean healingNeeded) {
      if (basePylons.size() >= BASE_TYPES.length) {
         HealingPylonNetworkManager.PylonType mostCommon = null;
         HealingPylonNetworkManager.PylonType leastCommon = null;
         int mostCount = Integer.MIN_VALUE;
         int leastCount = Integer.MAX_VALUE;

         for (HealingPylonNetworkManager.PylonType type : BASE_TYPES) {
            int count = countBaseType(basePylons, type);
            if (count > mostCount) {
               mostCount = count;
               mostCommon = type;
            }

            if (count < leastCount) {
               leastCount = count;
               leastCommon = type;
            }
         }

         if (mostCommon != null && leastCommon != null) {
            if (mostCount - leastCount > 1) {
               if (!healingNeeded || mostCommon != HealingPylonNetworkManager.PylonType.HEALING || mostCount > 1) {
                  HealingPylonEntity chosen = chooseSwitchableBasePylon(basePylons, mostCommon, healingNeeded);
                  if (chosen != null) {
                     chosen.clearAllBeamTargets(level);
                     chosen.setPylonType(leastCommon);
                  }
               }
            }
         }
      }
   }

   private static HealingPylonEntity chooseSwitchableBasePylon(
      List<HealingPylonEntity> basePylons, HealingPylonNetworkManager.PylonType fromType, boolean healingNeeded
   ) {
      for (HealingPylonEntity pylon : basePylons) {
         if (pylon != null
            && pylon.isAlive()
            && !pylon.isRemoved()
            && pylon.getPylonType() == fromType
            && (
               !healingNeeded
                  || fromType != HealingPylonNetworkManager.PylonType.HEALING
                  || countBaseType(basePylons, HealingPylonNetworkManager.PylonType.HEALING) > 1
            )) {
            return pylon;
         }
      }

      return null;
   }

   private static HealingPylonNetworkManager.DamagedAllyFocus findMostDamagedAllyNearBasePylons(ServerLevel level, List<HealingPylonEntity> basePylons) {
      HealingPylonNetworkManager.DamagedAllyFocus best = null;

      for (HealingPylonEntity pylon : basePylons) {
         double radius = getEffectiveBaseRadius(level, pylon, 7.0);
         double radiusSqr = radius * radius;

         for (LivingEntity ally : level.getEntitiesOfClass(
            LivingEntity.class,
            pylon.getBoundingBox().inflate(radius),
            entity -> entity != pylon
                  && entity.isAlive()
                  && pylon.distanceToSqr(entity) <= radiusSqr
                  && isDullAlly(entity)
                  && !(entity instanceof HealingPylonEntity)
                  && (double)entity.getHealth() < (double)entity.getMaxHealth() * 0.6
         )) {
            double healthFraction = (double)(ally.getHealth() / Math.max(1.0F, ally.getMaxHealth()));
            double dist = pylon.distanceToSqr(ally);
            if (best == null || healthFraction < best.healthFraction || healthFraction == best.healthFraction && dist < best.distanceSqr) {
               best = new HealingPylonNetworkManager.DamagedAllyFocus(ally.getUUID(), pylon, healthFraction, dist);
            }
         }
      }

      return best;
   }

   private static void evaluateAlertState(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity pylon) {
      if (pylon != null && pylon.isAlive() && !pylon.isRemoved()) {
         if (pylon.getPylonType() != HealingPylonNetworkManager.PylonType.TRANSPORT
            && pylon.getPylonType() != HealingPylonNetworkManager.PylonType.STORM
            && pylon.getPylonType() != HealingPylonNetworkManager.PylonType.TRANSFORMATION
            && pylon.getPylonType() != HealingPylonNetworkManager.PylonType.ENCHANTED
            && pylon.getPylonType() != HealingPylonNetworkManager.PylonType.DEPOSIT) {
            if (getNetworkSize(level, pylon) > 1) {
               if (hasUnhandledEnemyThreat(level, pylon)) {
                  triggerAlert(level, state, pylon);
               } else if (pylon.getPylonType() == HealingPylonNetworkManager.PylonType.ALERT) {
                  pylon.setPylonType(randomBaseType(pylon.getRandom()));
                  pylon.setTaskTicksRemaining(0);
               }
            }
         }
      }
   }

   private static void triggerAlert(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity pylon) {
      if (pylon != null && pylon.isAlive() && !pylon.isRemoved() && !pylon.isBeingCarriedByAnyEntity()) {
         if (getNetworkSize(level, pylon) > 1) {
            state.underAttackUntil.put(pylon.getUUID(), level.getGameTime() + 160L);
            if (pylon.getPylonType() != HealingPylonNetworkManager.PylonType.ALERT) {
               pylon.clearAllBeamTargets(level);
               pylon.setPylonType(HealingPylonNetworkManager.PylonType.ALERT);
            }

            pylon.setTaskTicksRemaining(160);
            ensureTransportForAlert(level, state, pylon);
            ensureStormForAlert(level, state, pylon);
         }
      }
   }

   private static void ensureTransportForAlert(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity alertPylon) {
      if (alertPylon != null && alertPylon.getPylonType() == HealingPylonNetworkManager.PylonType.ALERT) {
         if (!hasTransportJobTargeting(state, alertPylon.getUUID())) {
            HealingPylonEntity source = chooseTransportSource(level, state, alertPylon);
            if (source != null) {
               startTransportTask(level, state, source, alertPylon);
            }
         }
      }
   }

   private static boolean hasTransportJobTargeting(HealingPylonNetworkManager.LevelState state, UUID destinationPylonId) {
      for (HealingPylonNetworkManager.TransportJob job : state.transportJobsBySourcePylon.values()) {
         if (destinationPylonId.equals(job.destinationPylonId)) {
            return true;
         }
      }

      return false;
   }

   private static boolean hasUnhandledEnemyThreat(ServerLevel level, HealingPylonEntity pylon) {
      return !getUnhandledEnemyThreats(level, pylon).isEmpty();
   }

   private static List<LivingEntity> getUnhandledEnemyThreats(ServerLevel level, HealingPylonEntity pylon) {
      double radiusSqr = 81.0;
      List<LivingEntity> enemies = level.getEntitiesOfClass(
         LivingEntity.class,
         pylon.getBoundingBox().inflate(9.0),
         entity -> entity != pylon && entity.isAlive() && pylon.distanceToSqr(entity) <= radiusSqr && isEnemyOfDulling(level, entity, pylon.getType())
      );
      List<LivingEntity> unhandled = new ArrayList<>();

      for (LivingEntity enemy : enemies) {
         if (!isEnemyTargetedByDullAlly(level, enemy)) {
            unhandled.add(enemy);
         }
      }

      unhandled.sort(Comparator.comparingDouble(pylon::distanceToSqr));
      return unhandled;
   }

   public static boolean isInsideVacuumPylonCollectionRange(ServerLevel level, LivingEntity entity) {
      if (level != null && entity != null && entity.isAlive()) {
         double maxPossibleRadius = 12.0;

         for (HealingPylonEntity pylon : level.getEntitiesOfClass(
            HealingPylonEntity.class,
            entity.getBoundingBox().inflate(maxPossibleRadius),
            pylonx -> pylonx.isAlive()
                  && !pylonx.isRemoved()
                  && !pylonx.isBeingCarriedByAnyEntity()
                  && pylonx.getPylonType() == HealingPylonNetworkManager.PylonType.VACUUM
         )) {
            double radius = getEffectiveBaseRadius(level, pylon, 7.0);
            if (entity.distanceToSqr(pylon) <= radius * radius) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static HealingPylonEntity findNearestEnchantedPylonWithStoredXp(ServerLevel level, LivingEntity seeker, double searchRadius) {
      if (level != null && seeker != null && seeker.isAlive()) {
         double radius = Math.max(1.0, searchRadius);
         double radiusSqr = radius * radius;
         List<HealingPylonEntity> pylons = level.getEntitiesOfClass(
            HealingPylonEntity.class,
            seeker.getBoundingBox().inflate(radius),
            pylon -> pylon.isAlive()
                  && !pylon.isRemoved()
                  && !pylon.isBeingCarriedByAnyEntity()
                  && pylon.getPylonType() == HealingPylonNetworkManager.PylonType.ENCHANTED
                  && pylon.getStoredExperience() > 0
                  && seeker.distanceToSqr(pylon) <= radiusSqr
         );
         pylons.sort(Comparator.comparingDouble(seeker::distanceToSqr));
         return pylons.isEmpty() ? null : pylons.get(0);
      } else {
         return null;
      }
   }

   private static boolean isEnemyTargetedByDullAlly(ServerLevel level, LivingEntity enemy) {
      if (enemy != null && enemy.isAlive()) {
         List<Mob> allies = level.getEntitiesOfClass(
            Mob.class, enemy.getBoundingBox().inflate(12.0), mob -> mob.isAlive() && isDullAlly(mob) && mob.getTarget() == enemy
         );
         return !allies.isEmpty();
      } else {
         return false;
      }
   }

   private static int countIdleTransportAllies(ServerLevel level, HealingPylonEntity source) {
      double radiusSqr = 36.0;
      List<LivingEntity> allies = level.getEntitiesOfClass(
         LivingEntity.class,
         source.getBoundingBox().inflate(6.0),
         entity -> entity != source
               && entity.isAlive()
               && source.distanceToSqr(entity) <= radiusSqr
               && isValidTransportAlly(entity)
               && isIdleTransportAlly(entity)
      );
      return allies.size();
   }

   private static boolean isIdleTransportAlly(LivingEntity entity) {
      if (entity != null && entity.isAlive()) {
         if (entity instanceof Mob mob) {
            if (mob.getTarget() != null) {
               return false;
            }

            if (mob.isAggressive()) {
               return false;
            }

            if (mob.getLastHurtByMob() != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < 100) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static void onTransportArrivedAtAlert(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity alertPylon, LivingEntity delivered
   ) {
      if (alertPylon != null && alertPylon.isAlive() && !alertPylon.isRemoved()) {
         LivingEntity threat = getNearestThreatForAlert(level, alertPylon);
         if (delivered instanceof Mob mob && threat != null) {
            mob.setNoAi(false);
            mob.setTarget(threat);
            mob.setLastHurtByMob(threat);
            mob.setAggressive(true);
         }

         if (alertPylon.getPylonType() == HealingPylonNetworkManager.PylonType.ALERT) {
            alertPylon.setPylonType(randomBaseType(alertPylon.getRandom()));
            alertPylon.setTaskTicksRemaining(0);
         }

         stopTransportJobsToDestinationPreservingRiders(level, state, alertPylon.getUUID());
      }
   }

   private static LivingEntity getNearestThreatForAlert(ServerLevel level, HealingPylonEntity alertPylon) {
      List<LivingEntity> threats = getUnhandledEnemyThreats(level, alertPylon);
      if (!threats.isEmpty()) {
         return threats.get(0);
      } else {
         double radiusSqr = 81.0;
         List<LivingEntity> enemies = level.getEntitiesOfClass(
            LivingEntity.class,
            alertPylon.getBoundingBox().inflate(9.0),
            entity -> entity != alertPylon
                  && entity.isAlive()
                  && alertPylon.distanceToSqr(entity) <= radiusSqr
                  && isEnemyOfDulling(level, entity, alertPylon.getType())
         );
         enemies.sort(Comparator.comparingDouble(alertPylon::distanceToSqr));
         return enemies.isEmpty() ? null : enemies.get(0);
      }
   }

   private static void stopTransportJobsToDestinationPreservingRiders(ServerLevel level, HealingPylonNetworkManager.LevelState state, UUID destinationPylonId) {
      List<UUID> sourceIds = new ArrayList<>();

      for (HealingPylonNetworkManager.TransportJob job : state.transportJobsBySourcePylon.values()) {
         if (destinationPylonId.equals(job.destinationPylonId)) {
            sourceIds.add(job.sourcePylonId);
         }
      }

      for (UUID sourceId : sourceIds) {
         state.transportJobsBySourcePylon.remove(sourceId);
         Entity entity = level.getEntity(sourceId);
         if (entity instanceof HealingPylonEntity) {
            HealingPylonEntity source = (HealingPylonEntity)entity;
            if (source.getPylonType() == HealingPylonNetworkManager.PylonType.TRANSPORT) {
               source.clearAllBeamTargets(level);
               source.setPylonType(randomBaseType(source.getRandom()));
               source.setTaskTicksRemaining(0);
            }
         }
      }
   }

   private static void evaluateStorageNetworks(ServerLevel level, HealingPylonNetworkManager.LevelState state) {
      refreshKnownCreatedDullchests(level, state);
      cleanupStorageLinks(level, state);
      recoverDepositLinks(level, state);
      if (state.pylonsByNetworkId.isEmpty()) {
         state.storageNetworkCursor = 0;
      } else {
         List<Integer> networkIds = new ArrayList<>(state.pylonsByNetworkId.keySet());
         Collections.sort(networkIds);
         if (state.storageNetworkCursor >= networkIds.size()) {
            state.storageNetworkCursor = 0;
         }

         int networksThisPass = state.cachedActivePylonCount <= 12 ? 2 : 1;

         for (int i = 0; i < networksThisPass && !networkIds.isEmpty(); i++) {
            if (state.storageNetworkCursor >= networkIds.size()) {
               state.storageNetworkCursor = 0;
            }

            int networkId = networkIds.get(state.storageNetworkCursor++);
            Set<UUID> members = state.pylonsByNetworkId.get(networkId);
            if (members != null && !members.isEmpty()) {
               evaluateSingleStorageNetwork(level, state, networkId, members);
            }
         }
      }
   }

   private static void evaluateSingleStorageNetwork(ServerLevel level, HealingPylonNetworkManager.LevelState state, int networkId, Set<UUID> members) {
      repairKnownDullchestLinks(level, state, networkId, members);
      List<HealingPylonEntity> availableDeposits = getAvailableDepositPylons(level, state, networkId);
      if (members.size() >= 9) {
         ensureEnchantedPylon(level, state, networkId, members);
      }

      if (members.size() >= 7 && availableDeposits.isEmpty()) {
         tryStartDullchestTransformation(level, state, networkId, members);
         availableDeposits = getAvailableDepositPylons(level, state, networkId);
      }

      if (!availableDeposits.isEmpty()) {
         tryStartVacuumTask(level, state, networkId, members, availableDeposits);
      }
   }

   private static void refreshKnownCreatedDullchests(ServerLevel level, HealingPylonNetworkManager.LevelState state) {
      long now = level.getGameTime();
      if (state.lastKnownDullchestFullScanTick == Long.MIN_VALUE || now - state.lastKnownDullchestFullScanTick >= 200L) {
         state.lastKnownDullchestFullScanTick = now;

         for (Entity entity : level.getAllEntities()) {
            if (entity instanceof DullchestEntity) {
               DullchestEntity chest = (DullchestEntity)entity;
               if (chest.isAlive()
                  && !chest.isRemoved()
                  && (chest.getPersistentData().getBoolean("DullingNetworkCreatedChest") || state.depositPylonByDullchest.containsKey(chest.getUUID()))) {
                  state.knownCreatedDullchests.add(chest.getUUID());
               }
            }
         }
      }

      for (UUID chestId : new ArrayList<>(state.knownCreatedDullchests)) {
         if (level.getEntity(chestId) instanceof DullchestEntity chest && chest.isAlive() && !chest.isRemoved()) {
            continue;
         }

         state.knownCreatedDullchests.remove(chestId);
         UUID depositId = state.depositPylonByDullchest.remove(chestId);
         if (depositId != null) {
            state.dullchestByDepositPylon.remove(depositId);
         }
      }
   }

   private static void repairKnownDullchestLinks(ServerLevel level, HealingPylonNetworkManager.LevelState state, int networkId, Set<UUID> members) {
      if (members != null && !members.isEmpty()) {
         for (UUID chestId : new ArrayList<>(state.knownCreatedDullchests)) {
            if (!state.depositPylonByDullchest.containsKey(chestId)) {
               Entity chestEntity = level.getEntity(chestId);
               if (chestEntity instanceof DullchestEntity) {
                  DullchestEntity chest = (DullchestEntity)chestEntity;
                  if (chest.isAlive() && !chest.isRemoved()) {
                     HealingPylonEntity deposit = chooseDepositPylonForKnownChest(level, members, chest);
                     if (deposit != null) {
                        deposit.clearAllBeamTargets(level);
                        deposit.setPylonType(HealingPylonNetworkManager.PylonType.DEPOSIT);
                        deposit.setTaskTicksRemaining(0);
                        state.dullchestByDepositPylon.put(deposit.getUUID(), chest.getUUID());
                        state.depositPylonByDullchest.put(chest.getUUID(), deposit.getUUID());
                        syncDepositBeamToChest(level, deposit, chest);
                     }
                     continue;
                  }
               }

               state.knownCreatedDullchests.remove(chestId);
            }
         }
      }
   }

   private static HealingPylonEntity chooseDepositPylonForKnownChest(ServerLevel level, Set<UUID> members, DullchestEntity chest) {
      HealingPylonEntity best = null;
      double bestDist = 2304.0;

      for (UUID memberId : members) {
         Entity entity = level.getEntity(memberId);
         if (entity instanceof HealingPylonEntity) {
            HealingPylonEntity pylon = (HealingPylonEntity)entity;
            if (pylon.isAlive() && !pylon.isRemoved() && !pylon.isBeingCarriedByAnyEntity() && pylon.getPylonType().baseType) {
               double dist = pylon.distanceToSqr(chest);
               if (dist <= bestDist) {
                  best = pylon;
                  bestDist = dist;
               }
            }
         }
      }

      return best;
   }

   private static void recoverDepositLinks(ServerLevel level, HealingPylonNetworkManager.LevelState state) {
      Set<UUID> claimedChests = new HashSet<>(state.depositPylonByDullchest.keySet());

      for (UUID pylonId : new ArrayList<>(state.activePylons)) {
         Entity entity = level.getEntity(pylonId);
         if (entity instanceof HealingPylonEntity) {
            HealingPylonEntity deposit = (HealingPylonEntity)entity;
            if (deposit.isAlive()
               && !deposit.isRemoved()
               && !deposit.isBeingCarriedByAnyEntity()
               && deposit.getPylonType() == HealingPylonNetworkManager.PylonType.DEPOSIT) {
               UUID existingChestId = state.dullchestByDepositPylon.get(pylonId);
               Entity existingChest = existingChestId == null ? null : level.getEntity(existingChestId);
               if (existingChest instanceof DullchestEntity) {
                  DullchestEntity chest = (DullchestEntity)existingChest;
                  if (chest.isAlive() && !chest.isRemoved()) {
                     state.knownCreatedDullchests.add(chest.getUUID());
                     chest.getPersistentData().putBoolean("DullingNetworkCreatedChest", true);
                     claimedChests.add(chest.getUUID());
                     syncDepositBeamToChest(level, deposit, chest);
                     continue;
                  }
               }

               DullchestEntity recovered = findNearestUnclaimedDullchest(level, deposit, claimedChests);
               if (recovered != null) {
                  state.knownCreatedDullchests.add(recovered.getUUID());
                  recovered.getPersistentData().putBoolean("DullingNetworkCreatedChest", true);
                  state.dullchestByDepositPylon.put(deposit.getUUID(), recovered.getUUID());
                  state.depositPylonByDullchest.put(recovered.getUUID(), deposit.getUUID());
                  claimedChests.add(recovered.getUUID());
                  syncDepositBeamToChest(level, deposit, recovered);
               }
            }
         }
      }
   }

   private static DullchestEntity findNearestUnclaimedDullchest(ServerLevel level, HealingPylonEntity deposit, Set<UUID> claimedChests) {
      double radius = 48.0;
      double radiusSqr = radius * radius;
      List<DullchestEntity> chests = level.getEntitiesOfClass(
         DullchestEntity.class,
         deposit.getBoundingBox().inflate(radius),
         chest -> chest.isAlive() && !chest.isRemoved() && !claimedChests.contains(chest.getUUID()) && deposit.distanceToSqr(chest) <= radiusSqr
      );
      chests.sort(Comparator.comparingDouble(deposit::distanceToSqr));
      return chests.isEmpty() ? null : chests.get(0);
   }

   private static void cleanupStorageLinks(ServerLevel level, HealingPylonNetworkManager.LevelState state) {
      for (UUID depositId : new ArrayList<>(state.dullchestByDepositPylon.keySet())) {
         Entity depositEntity = level.getEntity(depositId);
         UUID chestId = state.dullchestByDepositPylon.get(depositId);
         Entity chestEntity = chestId == null ? null : level.getEntity(chestId);
         if (!(depositEntity instanceof HealingPylonEntity deposit)
            || !deposit.isAlive()
            || deposit.isRemoved()
            || deposit.isBeingCarriedByAnyEntity()
            || !(chestEntity instanceof DullchestEntity chest)
            || !chest.isAlive()
            || chest.isRemoved()) {
            unlinkDepositPylon(level, state, depositId, true);
         }
      }
   }

   private static void tryStartDullchestTransformation(ServerLevel level, HealingPylonNetworkManager.LevelState state, int networkId, Set<UUID> members) {
      if (!hasTransformationInNetwork(level, members)) {
         HealingPylonNetworkManager.TransformChoice choice = chooseDullchestTransformChoice(level, state, members);
         if (choice != null) {
            HealingPylonEntity transform = choice.transformPylon;
            HealingPylonEntity deposit = choice.depositPylon;
            transform.clearAllBeamTargets(level);
            transform.setPylonType(HealingPylonNetworkManager.PylonType.TRANSFORMATION);
            transform.setTaskTicksRemaining(60);
            state.transformJobsByPylon.put(transform.getUUID(), new HealingPylonNetworkManager.TransformJob(transform.getUUID(), deposit.getUUID(), 60));
         }
      }
   }

   private static boolean hasTransformationInNetwork(ServerLevel level, Set<UUID> members) {
      for (UUID id : members) {
         if (level.getEntity(id) instanceof HealingPylonEntity pylon && pylon.getPylonType() == HealingPylonNetworkManager.PylonType.TRANSFORMATION) {
            return true;
         }
      }

      return false;
   }

   private static HealingPylonNetworkManager.TransformChoice chooseDullchestTransformChoice(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, Set<UUID> members
   ) {
      List<DullchestEntity> existingChests = getDullchestsForNetwork(level, state, members);
      HealingPylonNetworkManager.TransformChoice best = null;
      double bestScore = -Double.MAX_VALUE;

      for (UUID transformId : members) {
         Entity transformEntity = level.getEntity(transformId);
         if (transformEntity instanceof HealingPylonEntity) {
            HealingPylonEntity transform = (HealingPylonEntity)transformEntity;
            if (transform.isAlive() && !transform.isRemoved() && !transform.isBeingCarriedByAnyEntity() && transform.getPylonType().baseType) {
               HealingPylonEntity deposit = chooseDepositNeighborForTransform(level, state, transform, members);
               if (deposit != null) {
                  double spacingScore = existingChests.isEmpty() ? 9999.0 : nearestChestDistanceSqr(transform, existingChests);
                  double centerPenalty = (double)members.size();
                  double score = spacingScore * 3.0 - centerPenalty;
                  if (best == null || score > bestScore) {
                     best = new HealingPylonNetworkManager.TransformChoice(transform, deposit);
                     bestScore = score;
                  }
               }
            }
         }
      }

      return best;
   }

   private static HealingPylonEntity chooseDepositNeighborForTransform(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity transform, Set<UUID> members
   ) {
      Map<UUID, Set<UUID>> adjacency = buildAdjacency(state);
      Set<UUID> neighbors = adjacency.getOrDefault(transform.getUUID(), Collections.emptySet());
      HealingPylonEntity best = null;
      double bestDist = Double.MAX_VALUE;

      for (UUID neighborId : neighbors) {
         if (members.contains(neighborId)) {
            Entity entity = level.getEntity(neighborId);
            if (entity instanceof HealingPylonEntity) {
               HealingPylonEntity pylon = (HealingPylonEntity)entity;
               if (pylon.isAlive() && !pylon.isRemoved() && !pylon.isBeingCarriedByAnyEntity() && pylon.getPylonType().baseType) {
                  double dist = transform.distanceToSqr(pylon);
                  if (dist < bestDist) {
                     best = pylon;
                     bestDist = dist;
                  }
               }
            }
         }
      }

      if (best != null) {
         return best;
      } else {
         for (UUID id : members) {
            if (!id.equals(transform.getUUID())) {
               Entity entity = level.getEntity(id);
               if (entity instanceof HealingPylonEntity) {
                  HealingPylonEntity pylon = (HealingPylonEntity)entity;
                  if (pylon.isAlive() && !pylon.isRemoved() && !pylon.isBeingCarriedByAnyEntity() && pylon.getPylonType().baseType) {
                     double dist = transform.distanceToSqr(pylon);
                     if (dist < bestDist) {
                        best = pylon;
                        bestDist = dist;
                     }
                  }
               }
            }
         }

         return best;
      }
   }

   private static void tickTransformationPylon(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity pylon) {
      HealingPylonNetworkManager.DrillerSpawnJob drillerSpawn = state.drillerSpawnJobsByPylon.get(pylon.getUUID());
      if (drillerSpawn != null) {
         tickDrillerTransformationPylon(level, state, pylon, drillerSpawn);
      } else {
         HealingPylonNetworkManager.TransformJob job = state.transformJobsByPylon.get(pylon.getUUID());
         if (job == null) {
            stopTaskAndReturnBase(level, state, pylon);
         } else {
            job.ticksRemaining--;
            pylon.setTaskTicksRemaining(Math.max(0, job.ticksRemaining));
            if (!(level.getEntity(job.depositPylonId) instanceof HealingPylonEntity deposit)
               || !deposit.isAlive()
               || deposit.isRemoved()
               || deposit.isBeingCarriedByAnyEntity()
               || !deposit.getPylonType().baseType) {
               state.transformJobsByPylon.remove(pylon.getUUID());
               stopTaskAndReturnBase(level, state, pylon);
               return;
            }

            if (job.ticksRemaining <= 0) {
               DullchestEntity chest = new DullchestEntity((EntityType<DullchestEntity>)ThedullingModEntities.DULLCHEST.get(), level);
               chest.moveTo(pylon.getX(), pylon.getY(), pylon.getZ(), pylon.getYRot(), pylon.getXRot());
               chest.getPersistentData().putBoolean("DullingNetworkCreatedChest", true);
               level.addFreshEntity(chest);
               state.knownCreatedDullchests.add(chest.getUUID());
               deposit.clearAllBeamTargets(level);
               deposit.setPylonType(HealingPylonNetworkManager.PylonType.DEPOSIT);
               deposit.setTaskTicksRemaining(0);
               state.dullchestByDepositPylon.put(deposit.getUUID(), chest.getUUID());
               state.depositPylonByDullchest.put(chest.getUUID(), deposit.getUUID());
               syncDepositBeamToChest(level, deposit, chest);
               state.transformJobsByPylon.remove(pylon.getUUID());
               state.activePylons.remove(pylon.getUUID());
               state.connectedTo.remove(pylon.getUUID());
               state.networkIdByPylon.remove(pylon.getUUID());
               pylon.discard();
               state.lastNetworkRebuildTick = Long.MIN_VALUE;
            }
         }
      }
   }

   private static void tickDrillerTransformationPylon(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity pylon, HealingPylonNetworkManager.DrillerSpawnJob spawnJob
   ) {
      HealingPylonNetworkManager.DrillerBeamJob beamJob = state.drillerJobsByBeamKey.get(spawnJob.beamKey);
      if (beamJob == null) {
         state.drillerSpawnJobsByPylon.remove(pylon.getUUID());
         stopTaskAndReturnBase(level, state, pylon);
      } else {
         Vec3 from = Vec3.atCenterOf(spawnJob.fromPos);
         Vec3 to = Vec3.atCenterOf(spawnJob.toPos);
         if (!isBeamObstructed(level, pylon, from, to)) {
            releaseDrillerBeamJob(level, state, beamJob);
            state.drillerSpawnJobsByPylon.remove(pylon.getUUID());
            stopTaskAndReturnBase(level, state, pylon);
         } else {
            spawnJob.ticksRemaining--;
            pylon.setTaskTicksRemaining(Math.max(0, spawnJob.ticksRemaining));
            if (spawnJob.ticksRemaining <= 0) {
               DrillerEntity driller = new DrillerEntity((EntityType<DrillerEntity>)ThedullingModEntities.DRILLER.get(), level);
               driller.moveTo(pylon.getX(), pylon.getY(), pylon.getZ(), pylon.getYRot(), pylon.getXRot());
               level.addFreshEntity(driller);
               assignDrillerToBeamJob(level, state, beamJob, driller);
               state.drillerSpawnJobsByPylon.remove(pylon.getUUID());
               state.lastNetworkRebuildTick = Long.MIN_VALUE;
            }
         }
      }
   }

   private static void validateDepositPylon(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity deposit) {
      UUID chestId = state.dullchestByDepositPylon.get(deposit.getUUID());
      if ((chestId == null ? null : level.getEntity(chestId)) instanceof DullchestEntity chest && chest.isAlive() && !chest.isRemoved()) {
         syncDepositBeamToChest(level, deposit, chest);
         return;
      }

      unlinkDepositPylon(level, state, deposit.getUUID(), true);
   }

   private static void syncDepositBeamToChest(ServerLevel level, HealingPylonEntity deposit, DullchestEntity chest) {
      if (deposit != null && chest != null && !deposit.isRemoved() && !chest.isRemoved()) {
         chest.setLinkedDepositPylonUUID(deposit.getUUID());
         deposit.clearAllBeamTargets(level);
      }
   }

   private static void unlinkDepositPylon(ServerLevel level, HealingPylonNetworkManager.LevelState state, UUID depositId, boolean returnBase) {
      UUID chestId = state.dullchestByDepositPylon.remove(depositId);
      if (chestId != null) {
         state.depositPylonByDullchest.remove(chestId);
         if (level.getEntity(chestId) instanceof DullchestEntity chest) {
            chest.setLinkedDepositPylonUUID(null);
         }
      }

      if (level.getEntity(depositId) instanceof HealingPylonEntity deposit) {
         deposit.clearAllBeamTargets(level);
         if (returnBase && deposit.getPylonType() == HealingPylonNetworkManager.PylonType.DEPOSIT) {
            deposit.setPylonType(randomBaseType(deposit.getRandom()));
            deposit.setTaskTicksRemaining(0);
         }
      }
   }

   private static List<HealingPylonEntity> getAvailableDepositPylons(ServerLevel level, HealingPylonNetworkManager.LevelState state, int networkId) {
      Set<UUID> members = state.pylonsByNetworkId.get(networkId);
      if (members != null && !members.isEmpty()) {
         List<HealingPylonEntity> result = new ArrayList<>();

         for (UUID memberId : members) {
            Entity entity = level.getEntity(memberId);
            if (entity instanceof HealingPylonEntity) {
               HealingPylonEntity deposit = (HealingPylonEntity)entity;
               if (deposit.getPylonType() == HealingPylonNetworkManager.PylonType.DEPOSIT && !deposit.isBeingCarriedByAnyEntity()) {
                  UUID chestId = state.dullchestByDepositPylon.get(memberId);
                  Entity chestEntity = chestId == null ? null : level.getEntity(chestId);
                  if (chestEntity instanceof DullchestEntity) {
                     DullchestEntity chest = (DullchestEntity)chestEntity;
                     if (chest.isAlive() && !chest.isRemoved() && dullchestHasSpace(chest)) {
                        result.add(deposit);
                     }
                  }
               }
            }
         }

         return result;
      } else {
         return Collections.emptyList();
      }
   }

   private static List<DullchestEntity> getDullchestsForNetwork(ServerLevel level, HealingPylonNetworkManager.LevelState state, Set<UUID> members) {
      List<DullchestEntity> result = new ArrayList<>();

      for (UUID memberId : members) {
         UUID chestId = state.dullchestByDepositPylon.get(memberId);
         Entity chestEntity = chestId == null ? null : level.getEntity(chestId);
         if (chestEntity instanceof DullchestEntity) {
            DullchestEntity chest = (DullchestEntity)chestEntity;
            if (chest.isAlive() && !chest.isRemoved()) {
               result.add(chest);
            }
         }
      }

      return result;
   }

   private static double nearestChestDistanceSqr(HealingPylonEntity pylon, List<DullchestEntity> chests) {
      double best = Double.MAX_VALUE;

      for (DullchestEntity chest : chests) {
         best = Math.min(best, pylon.distanceToSqr(chest));
      }

      return best;
   }

   private static void tryStartVacuumTask(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, int networkId, Set<UUID> members, List<HealingPylonEntity> availableDeposits
   ) {
      if (!hasVacuumInNetwork(level, members)) {
         HealingPylonEntity enchanted = getEnchantedPylon(level, members);
         HealingPylonNetworkManager.VacuumChoice best = null;

         for (UUID memberId : members) {
            Entity entity = level.getEntity(memberId);
            if (entity instanceof HealingPylonEntity) {
               HealingPylonEntity pylon = (HealingPylonEntity)entity;
               if (pylon.isAlive() && !pylon.isRemoved() && !pylon.isBeingCarriedByAnyEntity() && pylon.getPylonType().baseType) {
                  HealingPylonEntity deposit = chooseBestAvailableDepositForVacuum(level, pylon, availableDeposits);
                  int itemCount = deposit == null ? 0 : countDroppedItemsAround(level, pylon);
                  int xpCount = enchanted == null ? 0 : countExperienceOrbsAround(level, pylon);
                  int totalCount = itemCount + xpCount;
                  if (totalCount > 0) {
                     double dist = deposit != null ? pylon.distanceToSqr(deposit) : pylon.distanceToSqr(enchanted);
                     if (best == null || totalCount > best.itemCount || totalCount == best.itemCount && dist < best.distanceToDepositSqr) {
                        best = new HealingPylonNetworkManager.VacuumChoice(pylon, deposit, enchanted, totalCount, dist);
                     }
                  }
               }
            }
         }

         if (best != null) {
            startVacuumTask(level, state, best.sourcePylon, best.depositPylon, best.enchantedPylon);
         }
      }
   }

   private static boolean hasVacuumInNetwork(ServerLevel level, Set<UUID> members) {
      for (UUID id : members) {
         if (level.getEntity(id) instanceof HealingPylonEntity pylon && pylon.getPylonType() == HealingPylonNetworkManager.PylonType.VACUUM) {
            return true;
         }
      }

      return false;
   }

   private static int countDroppedItemsAround(ServerLevel level, HealingPylonEntity pylon) {
      double radius = getEffectiveBaseRadius(level, pylon, 7.0);
      double radiusSqr = radius * radius;
      List<ItemEntity> items = level.getEntitiesOfClass(
         ItemEntity.class,
         pylon.getBoundingBox().inflate(radius),
         itemx -> itemx.isAlive() && !itemx.isRemoved() && !itemx.getItem().isEmpty() && pylon.distanceToSqr(itemx) <= radiusSqr
      );
      int count = 0;

      for (ItemEntity item : items) {
         count += Math.max(1, item.getItem().getCount());
      }

      return count;
   }

   private static HealingPylonEntity chooseBestAvailableDepositForVacuum(ServerLevel level, HealingPylonEntity source, List<HealingPylonEntity> deposits) {
      HealingPylonEntity best = null;
      double bestDist = Double.MAX_VALUE;

      for (HealingPylonEntity deposit : deposits) {
         if (deposit != null && !deposit.isRemoved() && deposit.isAlive()) {
            UUID chestId = stateFor(level).dullchestByDepositPylon.get(deposit.getUUID());
            Entity chestEntity = chestId == null ? null : level.getEntity(chestId);
            if (chestEntity instanceof DullchestEntity) {
               DullchestEntity chest = (DullchestEntity)chestEntity;
               if (dullchestHasSpace(chest)) {
                  double dist = source.distanceToSqr(deposit);
                  if (dist < bestDist) {
                     best = deposit;
                     bestDist = dist;
                  }
               }
            }
         }
      }

      return best;
   }

   private static void startVacuumTask(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity source, HealingPylonEntity deposit, HealingPylonEntity enchanted
   ) {
      if (source != null && (deposit != null || enchanted != null)) {
         source.clearAllBeamTargets(level);
         source.setPylonType(HealingPylonNetworkManager.PylonType.VACUUM);
         source.setTaskTicksRemaining(160);
         state.vacuumJobsBySourcePylon
            .put(
               source.getUUID(),
               new HealingPylonNetworkManager.VacuumJob(
                  source.getUUID(), deposit == null ? null : deposit.getUUID(), enchanted == null ? null : enchanted.getUUID()
               )
            );
         tickVacuumPylon(level, state, source);
      }
   }

   private static void tickVacuumPylon(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity source) {
      HealingPylonNetworkManager.VacuumJob job = state.vacuumJobsBySourcePylon.get(source.getUUID());
      if (job != null && source.getPylonType() == HealingPylonNetworkManager.PylonType.VACUUM) {
         HealingPylonEntity deposit = null;
         DullchestEntity chest = null;
         if (job.depositPylonId != null
            && level.getEntity(job.depositPylonId) instanceof HealingPylonEntity depositPylon
            && depositPylon.getPylonType() == HealingPylonNetworkManager.PylonType.DEPOSIT
            && depositPylon.isAlive()
            && !depositPylon.isRemoved()
            && !depositPylon.isBeingCarriedByAnyEntity()) {
            UUID chestId = state.dullchestByDepositPylon.get(depositPylon.getUUID());
            if ((chestId == null ? null : level.getEntity(chestId)) instanceof DullchestEntity linkedChest
               && linkedChest.isAlive()
               && !linkedChest.isRemoved()
               && dullchestHasSpace(linkedChest)) {
               deposit = depositPylon;
               chest = linkedChest;
            }
         }

         HealingPylonEntity enchanted = null;
         if (job.enchantedPylonId != null
            && level.getEntity(job.enchantedPylonId) instanceof HealingPylonEntity enchantedPylon
            && enchantedPylon.getPylonType() == HealingPylonNetworkManager.PylonType.ENCHANTED
            && enchantedPylon.isAlive()
            && !enchantedPylon.isRemoved()
            && !enchantedPylon.isBeingCarriedByAnyEntity()) {
            enchanted = enchantedPylon;
         }

         if (deposit == null && enchanted == null) {
            stopTaskAndReturnBase(level, state, source);
         } else {
            if (deposit != null && chest != null) {
               tickVacuumItems(level, state, source, deposit, chest);
            }

            if (enchanted != null) {
               tickVacuumExperience(level, state, source, enchanted);
            }

            refreshVacuumBeamSlots(level, state, source);
         }
      } else {
         stopTaskAndReturnBase(level, state, source);
      }
   }

   private static void beginItemTransport(
      ServerLevel level,
      HealingPylonNetworkManager.LevelState state,
      HealingPylonEntity source,
      HealingPylonEntity deposit,
      DullchestEntity chest,
      ItemEntity item,
      List<UUID> path
   ) {
      HealingPylonNetworkManager.ItemTransportInstance instance = new HealingPylonNetworkManager.ItemTransportInstance(
         item, source.getUUID(), deposit.getUUID(), chest.getUUID(), path
      );
      state.transportedItems.put(item.getUUID(), instance);
      item.setNoGravity(true);
      item.noPhysics = true;
      item.setInvulnerable(true);
      item.setDeltaMovement(Vec3.ZERO);
      Vec3 start = source.getHealingOrbWorldPos(1.0F);
      item.teleportTo(start.x, start.y, start.z);
   }

   private static void tickTransportedItems(ServerLevel level, HealingPylonNetworkManager.LevelState state) {
      if (!state.transportedItems.isEmpty()) {
         for (HealingPylonNetworkManager.ItemTransportInstance instance : new ArrayList<>(state.transportedItems.values())) {
            if (level.getEntity(instance.itemEntityId) instanceof ItemEntity item && !item.isRemoved() && !item.getItem().isEmpty()) {
               List<Vec3> points = resolveTransportPath(level, instance.path);
               if (points.size() < 2) {
                  releaseTransportedItem(level, state, instance);
               } else {
                  Entity depositEntity = level.getEntity(instance.depositPylonId);
                  Entity chestEntity = level.getEntity(instance.dullchestId);
                  if (depositEntity instanceof HealingPylonEntity deposit
                     && deposit.getPylonType() == HealingPylonNetworkManager.PylonType.DEPOSIT
                     && chestEntity instanceof DullchestEntity chest
                     && dullchestHasSpace(chest)) {
                     instance.progress += 0.95;
                     double totalLength = getPathLength(points);
                     if (instance.progress >= totalLength) {
                        ItemStack remainder = insertIntoDullchest(chest, item.getItem().copy());
                        if (remainder.isEmpty()) {
                           item.discard();
                        } else {
                           item.setItem(remainder);
                           item.setNoGravity(instance.oldNoGravity);
                           item.noPhysics = instance.oldNoPhysics;
                           item.setInvulnerable(instance.oldInvulnerable);
                           Vec3 drop = deposit.position().add(0.0, 0.5, 0.0);
                           item.teleportTo(drop.x, drop.y, drop.z);
                        }

                        state.transportedItems.remove(instance.itemEntityId);
                     } else {
                        Vec3 desired = samplePath(points, instance.progress);
                        Vec3 move = desired.subtract(item.position());
                        item.setNoGravity(true);
                        item.noPhysics = true;
                        item.setInvulnerable(true);
                        item.setDeltaMovement(move);
                        item.move(MoverType.SELF, move);
                        item.hasImpulse = true;
                        item.hurtMarked = true;
                     }
                     continue;
                  }

                  releaseTransportedItem(level, state, instance);
               }
               continue;
            }

            state.transportedItems.remove(instance.itemEntityId);
         }
      }
   }

   private static void releaseTransportedItem(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonNetworkManager.ItemTransportInstance instance
   ) {
      state.transportedItems.remove(instance.itemEntityId);
      if (level.getEntity(instance.itemEntityId) instanceof ItemEntity item) {
         item.setNoGravity(instance.oldNoGravity);
         item.noPhysics = instance.oldNoPhysics;
         item.setInvulnerable(instance.oldInvulnerable);
         item.setDeltaMovement(Vec3.ZERO);
         item.hasImpulse = true;
         item.hurtMarked = true;
      }
   }

   private static int countItemTransportsFromSource(HealingPylonNetworkManager.LevelState state, UUID sourceId) {
      int count = 0;

      for (HealingPylonNetworkManager.ItemTransportInstance instance : state.transportedItems.values()) {
         if (sourceId.equals(instance.sourcePylonId)) {
            count++;
         }
      }

      return count;
   }

   private static void refreshVacuumBeamSlots(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity source) {
      List<UUID> targets = new ArrayList<>();

      for (HealingPylonNetworkManager.ItemTransportInstance instance : state.transportedItems.values()) {
         if (source.getUUID().equals(instance.sourcePylonId)) {
            Entity entity = level.getEntity(instance.itemEntityId);
            if (entity instanceof ItemEntity) {
               ItemEntity item = (ItemEntity)entity;
               if (item.isAlive() && !item.isRemoved()) {
                  targets.add(item.getUUID());
               }
            }
         }
      }

      for (HealingPylonNetworkManager.XpTransportInstance instancex : state.transportedXp.values()) {
         if (source.getUUID().equals(instancex.sourcePylonId)) {
            Entity entity = level.getEntity(instancex.xpOrbId);
            if (entity instanceof ExperienceOrb) {
               ExperienceOrb orb = (ExperienceOrb)entity;
               if (orb.isAlive() && !orb.isRemoved()) {
                  targets.add(orb.getUUID());
               }
            }
         }
      }

      for (int i = 0; i < 3; i++) {
         source.setRawBeamTargetUUID(i, i < targets.size() ? targets.get(i) : null);
      }
   }

   private static boolean dullchestHasSpace(DullchestEntity chest) {
      if (chest != null && !chest.isRemoved()) {
         for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (stack.isEmpty()) {
               return true;
            }

            if (stack.getCount() < Math.min(stack.getMaxStackSize(), chest.getMaxStackSize())) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static ItemStack insertIntoDullchest(DullchestEntity chest, ItemStack incoming) {
      if (chest != null && !incoming.isEmpty()) {
         ItemStack remaining = incoming.copy();

         for (int i = 0; i < chest.getContainerSize() && !remaining.isEmpty(); i++) {
            ItemStack existing = chest.getItem(i);
            if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, remaining)) {
               int limit = Math.min(existing.getMaxStackSize(), chest.getMaxStackSize());
               int room = limit - existing.getCount();
               if (room > 0) {
                  int moved = Math.min(room, remaining.getCount());
                  existing.grow(moved);
                  remaining.shrink(moved);
                  chest.setItem(i, existing);
               }
            }
         }

         for (int ix = 0; ix < chest.getContainerSize() && !remaining.isEmpty(); ix++) {
            ItemStack existing = chest.getItem(ix);
            if (existing.isEmpty()) {
               int moved = Math.min(remaining.getCount(), Math.min(remaining.getMaxStackSize(), chest.getMaxStackSize()));
               ItemStack placed = remaining.copy();
               placed.setCount(moved);
               remaining.shrink(moved);
               chest.setItem(ix, placed);
            }
         }

         chest.setChanged();
         return remaining;
      } else {
         return incoming;
      }
   }

   private static void stopTaskAndReturnBase(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity pylon) {
      if (pylon != null) {
         UUID id = pylon.getUUID();
         if (pylon.getPylonType() == HealingPylonNetworkManager.PylonType.TRANSPORT) {
            stopTransportJob(level, state, pylon);
         }

         if (pylon.getPylonType() == HealingPylonNetworkManager.PylonType.VACUUM) {
            state.vacuumJobsBySourcePylon.remove(id);
            pylon.clearAllBeamTargets(level);

            for (HealingPylonNetworkManager.ItemTransportInstance instance : new ArrayList<>(state.transportedItems.values())) {
               if (id.equals(instance.sourcePylonId)) {
                  releaseTransportedItem(level, state, instance);
               }
            }

            for (HealingPylonNetworkManager.XpTransportInstance instancex : new ArrayList<>(state.transportedXp.values())) {
               if (id.equals(instancex.sourcePylonId)) {
                  releaseTransportedXp(level, state, instancex);
               }
            }
         }

         if (pylon.getPylonType() == HealingPylonNetworkManager.PylonType.TRANSFORMATION) {
            state.transformJobsByPylon.remove(id);
         }

         HealingPylonNetworkManager.DrillerSpawnJob drillerSpawnJob = state.drillerSpawnJobsByPylon.remove(id);
         if (drillerSpawnJob != null) {
            HealingPylonNetworkManager.DrillerBeamJob beamJob = state.drillerJobsByBeamKey.get(drillerSpawnJob.beamKey);
            if (beamJob != null && beamJob.drillerId == null) {
               state.drillerJobsByBeamKey.remove(drillerSpawnJob.beamKey);
            }
         }

         if (pylon.getPylonType() == HealingPylonNetworkManager.PylonType.DEPOSIT) {
            unlinkDepositPylon(level, state, id, false);
         }

         pylon.clearAllBeamTargets(level);
         pylon.setPylonType(randomBaseType(pylon.getRandom()));
         pylon.setTaskTicksRemaining(0);
      }
   }

   private static void evaluateDrillerBeamMaintenance(ServerLevel level, HealingPylonNetworkManager.LevelState state, long now) {
      if (!state.legacyDrillerMarkersCleaned) {
         cleanupLegacyDrillerMarkers(level);
         state.legacyDrillerMarkersCleaned = true;
      }

      if (state.lastObstructionScanTick == Long.MIN_VALUE || now - state.lastObstructionScanTick >= 20L) {
         state.lastObstructionScanTick = now;
         if (!state.pylonsByNetworkId.isEmpty() && !state.activePylons.isEmpty()) {
            List<HealingPylonNetworkManager.BeamLink> links = buildObstructionBeamLinks(level, state);
            if (!links.isEmpty()) {
               state.obstructionScanCursor = Math.floorMod(state.obstructionScanCursor, links.size());
               HealingPylonNetworkManager.BeamLink link = links.get(state.obstructionScanCursor);
               state.obstructionScanCursor = Math.floorMod(state.obstructionScanCursor + 1, Math.max(1, links.size()));
               scanBeamLinkForObstruction(level, state, link);
            }
         }
      }
   }

   private static void cleanupLegacyDrillerMarkers(ServerLevel level) {
      for (Entity entity : level.getAllEntities()) {
         if (entity.getTags().contains("thedulling:pylon_drill_marker")) {
            entity.discard();
         }
      }
   }

   private static List<HealingPylonNetworkManager.BeamLink> buildObstructionBeamLinks(ServerLevel level, HealingPylonNetworkManager.LevelState state) {
      List<HealingPylonNetworkManager.BeamLink> links = new ArrayList<>();

      for (Entry<UUID, UUID> entry : state.connectedTo.entrySet()) {
         Entity sourceEntity = level.getEntity(entry.getKey());
         Entity targetEntity = level.getEntity(entry.getValue());
         if (sourceEntity instanceof HealingPylonEntity) {
            HealingPylonEntity sourcePylon = (HealingPylonEntity)sourceEntity;
            if (targetEntity instanceof HealingPylonEntity) {
               HealingPylonEntity targetPylon = (HealingPylonEntity)targetEntity;
               if (sourcePylon.isAlive() && targetPylon.isAlive() && !sourcePylon.isRemoved() && !targetPylon.isRemoved()) {
                  int networkId = state.networkIdByPylon.getOrDefault(sourcePylon.getUUID(), -1);
                  Set<UUID> members = state.pylonsByNetworkId.get(networkId);
                  if (members != null && members.size() >= 13) {
                     String key = beamKey("P", sourcePylon.getUUID(), targetPylon.getUUID());
                     links.add(
                        new HealingPylonNetworkManager.BeamLink(
                           key,
                           networkId,
                           sourcePylon,
                           targetPylon,
                           sourcePylon.getHealingOrbWorldPos(1.0F),
                           targetPylon.getHealingOrbWorldPos(1.0F),
                           sourcePylon.blockPosition(),
                           targetPylon.blockPosition()
                        )
                     );
                  }
               }
            }
         }
      }

      for (Entry<UUID, UUID> entryx : state.dullchestByDepositPylon.entrySet()) {
         Entity depositEntity = level.getEntity(entryx.getKey());
         Entity chestEntity = level.getEntity(entryx.getValue());
         if (depositEntity instanceof HealingPylonEntity) {
            HealingPylonEntity deposit = (HealingPylonEntity)depositEntity;
            if (chestEntity instanceof DullchestEntity) {
               DullchestEntity chest = (DullchestEntity)chestEntity;
               if (deposit.isAlive() && chest.isAlive() && !deposit.isRemoved() && !chest.isRemoved()) {
                  int networkId = state.networkIdByPylon.getOrDefault(deposit.getUUID(), -1);
                  Set<UUID> members = state.pylonsByNetworkId.get(networkId);
                  if (members != null && members.size() >= 13) {
                     String key = beamKey("C", deposit.getUUID(), chest.getUUID());
                     links.add(
                        new HealingPylonNetworkManager.BeamLink(
                           key,
                           networkId,
                           deposit,
                           chest,
                           deposit.getHealingOrbWorldPos(1.0F),
                           chest.position().add(0.0, (double)chest.getBbHeight() * 0.55, 0.0),
                           deposit.blockPosition(),
                           chest.blockPosition()
                        )
                     );
                  }
               }
            }
         }
      }

      links.sort(Comparator.comparing(link -> link.key));
      return links;
   }

   private static void scanBeamLinkForObstruction(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonNetworkManager.BeamLink link) {
      boolean obstructed = isBeamObstructed(level, link.sourcePylon, link.start, link.end);
      HealingPylonNetworkManager.DrillerBeamJob existing = state.drillerJobsByBeamKey.get(link.key);
      if (!obstructed) {
         if (existing != null) {
            releaseDrillerBeamJob(level, state, existing);
         }
      } else {
         if (existing != null) {
            if (isDrillerBeamJobStillValid(level, state, existing)) {
               return;
            }

            releaseDrillerBeamJob(level, state, existing);
         }

         requestDrillerForObstructedBeam(level, state, link);
      }
   }

   private static boolean isBeamObstructed(ServerLevel level, Entity context, Vec3 from, Vec3 to) {
      if (level != null && context != null && from != null && to != null) {
         HitResult hit = level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, context));
         return hit.getType() != Type.MISS;
      } else {
         return false;
      }
   }

   private static void requestDrillerForObstructedBeam(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonNetworkManager.BeamLink link) {
      HealingPylonNetworkManager.DrillerBeamJob job = new HealingPylonNetworkManager.DrillerBeamJob(link.key, link.fromPos, link.toPos);
      state.drillerJobsByBeamKey.put(link.key, job);
      DrillerEntity driller = findAvailableDrillerForBeam(level, link);
      if (driller != null) {
         assignDrillerToBeamJob(level, state, job, driller);
      } else {
         HealingPylonEntity transformPylon = chooseDrillerTransformPylon(level, state, link);
         if (transformPylon == null) {
            state.drillerJobsByBeamKey.remove(link.key);
         } else {
            transformPylon.clearAllBeamTargets(level);
            transformPylon.setPylonType(HealingPylonNetworkManager.PylonType.TRANSFORMATION);
            transformPylon.setTaskTicksRemaining(60);
            state.drillerSpawnJobsByPylon.put(transformPylon.getUUID(), new HealingPylonNetworkManager.DrillerSpawnJob(link.key, link.fromPos, link.toPos, 60));
         }
      }
   }

   private static DrillerEntity findAvailableDrillerForBeam(ServerLevel level, HealingPylonNetworkManager.BeamLink link) {
      Vec3 center = link.start.add(link.end).scale(0.5);
      AABB box = new AABB(center.x - 48.0, center.y - 48.0, center.z - 48.0, center.x + 48.0, center.y + 48.0, center.z + 48.0);
      List<DrillerEntity> drillers = level.getEntitiesOfClass(
         DrillerEntity.class,
         box,
         driller -> driller.isAlive() && !driller.isRemoved() && !driller.hasPylonNetworkTunnelDuty() && driller.distanceToSqr(center) <= 2304.0
      );
      drillers.sort(Comparator.comparingDouble(driller -> driller.distanceToSqr(Vec3.atCenterOf(link.fromPos))));
      return drillers.isEmpty() ? null : drillers.get(0);
   }

   private static HealingPylonEntity chooseDrillerTransformPylon(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonNetworkManager.BeamLink link
   ) {
      Set<UUID> members = state.pylonsByNetworkId.get(link.networkId);
      if (members != null && !members.isEmpty()) {
         HealingPylonEntity best = null;
         double bestDist = Double.MAX_VALUE;
         Vec3 preferred = Vec3.atCenterOf(link.fromPos);

         for (UUID memberId : members) {
            Entity entity = level.getEntity(memberId);
            if (entity instanceof HealingPylonEntity) {
               HealingPylonEntity pylon = (HealingPylonEntity)entity;
               if (pylon.isAlive() && !pylon.isRemoved() && !pylon.isBeingCarriedByAnyEntity() && pylon.getPylonType().baseType) {
                  double dist = pylon.distanceToSqr(preferred);
                  if (dist < bestDist) {
                     best = pylon;
                     bestDist = dist;
                  }
               }
            }
         }

         return best;
      } else {
         return null;
      }
   }

   private static void assignDrillerToBeamJob(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonNetworkManager.DrillerBeamJob job, DrillerEntity driller
   ) {
      if (job != null && driller != null && driller.isAlive() && !driller.isRemoved()) {
         job.drillerId = driller.getUUID();
         driller.assignPylonNetworkTunnelDuty(job.fromPos, job.toPos, job.beamKey);
         driller.setTarget(null);
         driller.setLastHurtByMob(null);
         driller.setAggressive(false);
         driller.getNavigation().stop();
      }
   }

   private static ArmorStand createDrillerDutyMarker(ServerLevel level, BlockPos targetPos) {
      Vec3 pos = Vec3.atBottomCenterOf(targetPos).add(0.0, 1.0, 0.0);
      ArmorStand marker = new ArmorStand(level, pos.x, pos.y, pos.z);
      marker.addTag("thedulling:pylon_drill_marker");
      marker.setInvisible(true);
      marker.setInvulnerable(true);
      marker.setNoGravity(true);
      marker.setSilent(true);
      level.addFreshEntity(marker);
      return marker;
   }

   private static boolean isDrillerBeamJobStillValid(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonNetworkManager.DrillerBeamJob job
   ) {
      if (job == null) {
         return false;
      } else if (job.drillerId != null
         && level.getEntity(job.drillerId) instanceof DrillerEntity driller
         && driller.isAlive()
         && !driller.isRemoved()
         && driller.hasPylonNetworkTunnelDuty()
         && job.beamKey.equals(driller.getPylonNetworkTunnelBeamKey())) {
         return true;
      } else {
         for (HealingPylonNetworkManager.DrillerSpawnJob spawnJob : state.drillerSpawnJobsByPylon.values()) {
            if (job.beamKey.equals(spawnJob.beamKey)) {
               return true;
            }
         }

         return false;
      }
   }

   private static void releaseDrillerBeamJob(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonNetworkManager.DrillerBeamJob job) {
      if (job != null) {
         state.drillerJobsByBeamKey.remove(job.beamKey);
         if (job.drillerId != null
            && level.getEntity(job.drillerId) instanceof DrillerEntity driller
            && job.beamKey.equals(driller.getPylonNetworkTunnelBeamKey())) {
            driller.clearPylonNetworkTunnelDuty();
         }

         for (Entry<UUID, HealingPylonNetworkManager.DrillerSpawnJob> entry : new ArrayList<>(state.drillerSpawnJobsByPylon.entrySet())) {
            HealingPylonNetworkManager.DrillerSpawnJob spawnJob = entry.getValue();
            if (job.beamKey.equals(spawnJob.beamKey)) {
               Entity entity = level.getEntity(entry.getKey());
               state.drillerSpawnJobsByPylon.remove(entry.getKey());
               if (entity instanceof HealingPylonEntity) {
                  HealingPylonEntity pylon = (HealingPylonEntity)entity;
                  if (pylon.getPylonType() == HealingPylonNetworkManager.PylonType.TRANSFORMATION) {
                     pylon.setPylonType(randomBaseType(pylon.getRandom()));
                     pylon.setTaskTicksRemaining(0);
                  }
               }
            }
         }
      }
   }

   private static String beamKey(String prefix, UUID a, UUID b) {
      return a.compareTo(b) <= 0 ? prefix + ":" + a + ":" + b : prefix + ":" + b + ":" + a;
   }

   private static int countExperienceOrbsAround(ServerLevel level, HealingPylonEntity pylon) {
      double radius = getEffectiveBaseRadius(level, pylon, 7.0);
      double radiusSqr = radius * radius;
      List<ExperienceOrb> orbs = level.getEntitiesOfClass(
         ExperienceOrb.class, pylon.getBoundingBox().inflate(radius), orbx -> orbx.isAlive() && !orbx.isRemoved() && pylon.distanceToSqr(orbx) <= radiusSqr
      );
      int count = 0;

      for (ExperienceOrb orb : orbs) {
         count += Math.max(1, orb.value);
      }

      return count;
   }

   private static HealingPylonEntity getEnchantedPylon(ServerLevel level, Set<UUID> members) {
      for (UUID memberId : members) {
         if (level.getEntity(memberId) instanceof HealingPylonEntity pylon
            && pylon.isAlive()
            && !pylon.isRemoved()
            && pylon.getPylonType() == HealingPylonNetworkManager.PylonType.ENCHANTED) {
            return pylon;
         }
      }

      return null;
   }

   private static void ensureEnchantedPylon(ServerLevel level, HealingPylonNetworkManager.LevelState state, int networkId, Set<UUID> members) {
      if (getEnchantedPylon(level, members) == null) {
         HealingPylonEntity best = null;
         double bestScore = Double.MAX_VALUE;
         Vec3 center = Vec3.ZERO;
         int count = 0;

         for (UUID id : members) {
            if (level.getEntity(id) instanceof HealingPylonEntity pylon) {
               center = center.add(pylon.position());
               count++;
            }
         }

         if (count > 0) {
            center = center.scale(1.0 / (double)count);

            for (UUID idx : members) {
               Entity entity = level.getEntity(idx);
               if (entity instanceof HealingPylonEntity) {
                  HealingPylonEntity pylon = (HealingPylonEntity)entity;
                  if (pylon.isAlive() && !pylon.isRemoved() && !pylon.isBeingCarriedByAnyEntity() && pylon.getPylonType().baseType) {
                     double score = pylon.position().distanceToSqr(center);
                     if (score < bestScore) {
                        best = pylon;
                        bestScore = score;
                     }
                  }
               }
            }

            if (best != null) {
               best.clearAllBeamTargets(level);
               best.setPylonType(HealingPylonNetworkManager.PylonType.ENCHANTED);
               best.setTaskTicksRemaining(0);
            }
         }
      }
   }

   private static void validateEnchantedPylon(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity pylon) {
      if (pylon == null || !pylon.isAlive() || pylon.isRemoved() || pylon.isBeingCarriedByAnyEntity()) {
         ;
      }
   }

   private static void tickVacuumItems(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity source, HealingPylonEntity deposit, DullchestEntity chest
   ) {
      List<UUID> path = getNetworkPath(level, source.getUUID(), deposit.getUUID());
      if (!path.isEmpty()) {
         double radius = getEffectiveBaseRadius(level, source, 7.0);
         double radiusSqr = radius * radius;
         List<ItemEntity> items = level.getEntitiesOfClass(
            ItemEntity.class,
            source.getBoundingBox().inflate(radius),
            itemx -> itemx.isAlive()
                  && !itemx.isRemoved()
                  && !itemx.getItem().isEmpty()
                  && source.distanceToSqr(itemx) <= radiusSqr
                  && !state.transportedItems.containsKey(itemx.getUUID())
         );
         items.sort(Comparator.comparingDouble(source::distanceToSqr));
         int active = countItemTransportsFromSource(state, source.getUUID());
         int processed = 0;

         for (ItemEntity item : items) {
            if (processed++ >= 16 || active >= 8) {
               break;
            }

            Vec3 orb = source.getHealingOrbWorldPos(1.0F);
            Vec3 delta = orb.subtract(item.position());
            if (delta.lengthSqr() <= 1.3224999999999998) {
               beginItemTransport(level, state, source, deposit, chest, item, path);
               active++;
            } else if (delta.lengthSqr() > 1.0E-6) {
               Vec3 pull = delta.normalize().scale(0.18);
               item.setDeltaMovement(item.getDeltaMovement().scale(0.45).add(pull));
               item.hurtMarked = true;
            }
         }
      }
   }

   private static void tickVacuumExperience(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity source, HealingPylonEntity enchanted
   ) {
      List<UUID> path = getNetworkPath(level, source.getUUID(), enchanted.getUUID());
      if (!path.isEmpty()) {
         double radius = getEffectiveBaseRadius(level, source, 7.0);
         double radiusSqr = radius * radius;
         List<ExperienceOrb> orbs = level.getEntitiesOfClass(
            ExperienceOrb.class,
            source.getBoundingBox().inflate(radius),
            orbx -> orbx.isAlive() && !orbx.isRemoved() && source.distanceToSqr(orbx) <= radiusSqr && !state.transportedXp.containsKey(orbx.getUUID())
         );
         orbs.sort(Comparator.comparingDouble(source::distanceToSqr));
         int active = countXpTransportsFromSource(state, source.getUUID());
         int processed = 0;

         for (ExperienceOrb orb : orbs) {
            if (processed++ >= 16 || active >= 8) {
               break;
            }

            Vec3 pylonOrb = source.getHealingOrbWorldPos(1.0F);
            Vec3 delta = pylonOrb.subtract(orb.position());
            if (delta.lengthSqr() <= 1.3224999999999998) {
               beginXpTransport(level, state, source, enchanted, orb, path);
               active++;
            } else if (delta.lengthSqr() > 1.0E-6) {
               Vec3 pull = delta.normalize().scale(0.2);
               orb.setDeltaMovement(orb.getDeltaMovement().scale(0.35).add(pull));
               orb.hurtMarked = true;
            }
         }
      }
   }

   private static void beginXpTransport(
      ServerLevel level,
      HealingPylonNetworkManager.LevelState state,
      HealingPylonEntity source,
      HealingPylonEntity enchanted,
      ExperienceOrb orb,
      List<UUID> path
   ) {
      HealingPylonNetworkManager.XpTransportInstance instance = new HealingPylonNetworkManager.XpTransportInstance(
         orb, source.getUUID(), enchanted.getUUID(), path
      );
      state.transportedXp.put(orb.getUUID(), instance);
      orb.setNoGravity(true);
      orb.noPhysics = true;
      orb.setInvulnerable(true);
      orb.setDeltaMovement(Vec3.ZERO);
      Vec3 start = source.getHealingOrbWorldPos(1.0F);
      orb.teleportTo(start.x, start.y, start.z);
   }

   private static void tickTransportedXp(ServerLevel level, HealingPylonNetworkManager.LevelState state) {
      if (!state.transportedXp.isEmpty()) {
         for (HealingPylonNetworkManager.XpTransportInstance instance : new ArrayList<>(state.transportedXp.values())) {
            if (level.getEntity(instance.xpOrbId) instanceof ExperienceOrb orb && !orb.isRemoved() && orb.isAlive()) {
               List<Vec3> points = resolveTransportPath(level, instance.path);
               if (points.size() < 2) {
                  releaseTransportedXp(level, state, instance);
               } else {
                  if (level.getEntity(instance.enchantedPylonId) instanceof HealingPylonEntity enchanted
                     && enchanted.getPylonType() == HealingPylonNetworkManager.PylonType.ENCHANTED
                     && enchanted.isAlive()
                     && !enchanted.isRemoved()) {
                     instance.progress += 0.95;
                     double totalLength = getPathLength(points);
                     if (instance.progress >= totalLength) {
                        enchanted.addStoredExperience(instance.xpValue);
                        orb.discard();
                        state.transportedXp.remove(instance.xpOrbId);
                     } else {
                        Vec3 desired = samplePath(points, instance.progress);
                        Vec3 move = desired.subtract(orb.position());
                        orb.setNoGravity(true);
                        orb.noPhysics = true;
                        orb.setInvulnerable(true);
                        orb.setDeltaMovement(move);
                        orb.move(MoverType.SELF, move);
                        orb.hasImpulse = true;
                        orb.hurtMarked = true;
                     }
                     continue;
                  }

                  releaseTransportedXp(level, state, instance);
               }
               continue;
            }

            state.transportedXp.remove(instance.xpOrbId);
         }
      }
   }

   private static void releaseTransportedXp(
      ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonNetworkManager.XpTransportInstance instance
   ) {
      state.transportedXp.remove(instance.xpOrbId);
      if (level.getEntity(instance.xpOrbId) instanceof ExperienceOrb orb) {
         orb.setNoGravity(instance.oldNoGravity);
         orb.noPhysics = instance.oldNoPhysics;
         orb.setInvulnerable(instance.oldInvulnerable);
         orb.setDeltaMovement(Vec3.ZERO);
         orb.hasImpulse = true;
         orb.hurtMarked = true;
      }
   }

   private static int countXpTransportsFromSource(HealingPylonNetworkManager.LevelState state, UUID sourceId) {
      int count = 0;

      for (HealingPylonNetworkManager.XpTransportInstance instance : state.transportedXp.values()) {
         if (sourceId.equals(instance.sourcePylonId)) {
            count++;
         }
      }

      return count;
   }

   private static void ensureStormForAlert(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity alertPylon) {
      int networkId = state.networkIdByPylon.getOrDefault(alertPylon.getUUID(), -1);
      Set<UUID> members = state.pylonsByNetworkId.get(networkId);
      if (members != null && members.size() >= 21) {
         for (UUID id : members) {
            if (level.getEntity(id) instanceof HealingPylonEntity pylon && pylon.getPylonType() == HealingPylonNetworkManager.PylonType.STORM) {
               pylon.setTaskTicksRemaining(Math.max(pylon.getTaskTicksRemaining(), 600));
               return;
            }
         }

         HealingPylonEntity best = null;
         double bestDist = Double.MAX_VALUE;

         for (UUID idx : members) {
            Entity entity = level.getEntity(idx);
            if (entity instanceof HealingPylonEntity) {
               HealingPylonEntity pylon = (HealingPylonEntity)entity;
               if (pylon.isAlive() && !pylon.isRemoved() && !pylon.isBeingCarriedByAnyEntity() && pylon.getPylonType().baseType) {
                  double dist = pylon.distanceToSqr(alertPylon);
                  if (dist < bestDist) {
                     best = pylon;
                     bestDist = dist;
                  }
               }
            }
         }

         if (best != null) {
            best.clearAllBeamTargets(level);
            best.setPylonType(HealingPylonNetworkManager.PylonType.STORM);
            best.setTaskTicksRemaining(600);
            state.stormJobsByPylon.put(best.getUUID(), new HealingPylonNetworkManager.StormJob());
         }
      }
   }

   private static void tickStormPylons(ServerLevel level, HealingPylonNetworkManager.LevelState state) {
      for (UUID id : new ArrayList<>(state.stormJobsByPylon.keySet())) {
         if (level.getEntity(id) instanceof HealingPylonEntity pylon && pylon.getPylonType() == HealingPylonNetworkManager.PylonType.STORM) {
            tickStormPylon(level, state, pylon);
            continue;
         }

         state.stormJobsByPylon.remove(id);
      }
   }

   private static void tickStormPylon(ServerLevel level, HealingPylonNetworkManager.LevelState state, HealingPylonEntity pylon) {
      HealingPylonNetworkManager.StormJob job = state.stormJobsByPylon.computeIfAbsent(pylon.getUUID(), key -> new HealingPylonNetworkManager.StormJob());
      if (job.pendingStrike != null) {
         job.pendingStrike.ticksRemaining--;
         if (job.pendingStrike.ticksRemaining <= 0) {
            strikeStormPosition(level, job.pendingStrike.strikePos);
            job.pendingStrike = null;
            job.cooldown = 30;
         }
      } else if (job.cooldown > 0) {
         job.cooldown--;
      } else {
         LivingEntity target = findStormTarget(level, pylon);
         if (target == null) {
            job.cooldown = 10;
         } else {
            Vec3 strikePos = target.position();
            playStormTelegraph(level, pylon, strikePos);
            job.pendingStrike = new HealingPylonNetworkManager.StormStrike(strikePos, 10);
         }
      }
   }

   private static LivingEntity findStormTarget(ServerLevel level, HealingPylonEntity pylon) {
      double radiusSqr = 196.0;
      List<LivingEntity> targets = level.getEntitiesOfClass(
         LivingEntity.class,
         pylon.getBoundingBox().inflate(14.0),
         entity -> entity != pylon && entity.isAlive() && pylon.distanceToSqr(entity) <= radiusSqr && isEnemyOfDulling(level, entity, pylon.getType())
      );
      targets.sort(Comparator.comparingDouble(pylon::distanceToSqr));
      return targets.isEmpty() ? null : targets.get(0);
   }

   private static void playStormTelegraph(ServerLevel level, HealingPylonEntity pylon, Vec3 pos) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "telegraph"));
      if (sound != null) {
         level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.HOSTILE, 1.5F, 0.9F + pylon.getRandom().nextFloat() * 0.2F);
      }

      level.sendParticles((SimpleParticleType)ThedullingModParticleTypes.EFFECT.get(), pos.x, pos.y + 0.25, pos.z, 18, 0.45, 0.25, 0.45, 0.03);
   }

   private static void strikeStormPosition(ServerLevel level, Vec3 pos) {
      LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level);
      if (bolt != null) {
         bolt.moveTo(pos.x, pos.y, pos.z);
         level.addFreshEntity(bolt);
      }
   }

   public static double getPylonDamageResistance(ServerLevel level, HealingPylonEntity pylon) {
      int size = Math.min(120, getNetworkSize(level, pylon));
      double scaled = 0.1 + 0.8 * (Math.log1p((double)Math.max(0, size - 1)) / Math.log1p(119.0));
      if (scaled < 0.1) {
         return 0.1;
      } else {
         return scaled > 0.9 ? 0.9 : scaled;
      }
   }

   public static double getEffectiveBaseRadius(ServerLevel level, HealingPylonEntity pylon, double baseRadius) {
      int size = Math.min(8, getNetworkSize(level, pylon));
      double bonus = Math.min(5.0, (double)Math.max(0, size - 1) * 0.75);
      return baseRadius + bonus;
   }

   public static int getBaseEffectValidateInterval(ServerLevel level, HealingPylonEntity pylon) {
      int size = getNetworkSize(level, pylon);
      if (size >= 40) {
         return 40;
      } else if (size >= 24) {
         return 30;
      } else {
         return size >= 12 ? 20 : 10;
      }
   }

   public static int getBaseEffectScanInterval(ServerLevel level, HealingPylonEntity pylon) {
      int size = getNetworkSize(level, pylon);
      if (size >= 40) {
         return 60;
      } else if (size >= 24) {
         return 40;
      } else {
         return size >= 12 ? 20 : 10;
      }
   }

   public static int getNetworkSize(ServerLevel level, HealingPylonEntity pylon) {
      if (level != null && pylon != null) {
         HealingPylonNetworkManager.LevelState state = stateFor(level);
         int networkId = state.networkIdByPylon.getOrDefault(pylon.getUUID(), -1);
         if (networkId < 0) {
            return 1;
         } else {
            Set<UUID> members = state.pylonsByNetworkId.get(networkId);
            return members == null ? 1 : Math.max(1, members.size());
         }
      } else {
         return 1;
      }
   }

   public static List<HealingPylonNetworkManager.PylonNodeInfo> getNetworkInfo(ServerLevel level, HealingPylonEntity pylon) {
      if (level != null && pylon != null) {
         HealingPylonNetworkManager.LevelState state = stateFor(level);
         int networkId = state.networkIdByPylon.getOrDefault(pylon.getUUID(), -1);
         if (networkId < 0) {
            return Collections.emptyList();
         } else {
            Set<UUID> members = state.pylonsByNetworkId.get(networkId);
            if (members != null && !members.isEmpty()) {
               List<HealingPylonNetworkManager.PylonNodeInfo> result = new ArrayList<>();
               long now = level.getGameTime();

               for (UUID memberId : members) {
                  if (level.getEntity(memberId) instanceof HealingPylonEntity member) {
                     result.add(
                        new HealingPylonNetworkManager.PylonNodeInfo(
                           memberId,
                           member.position(),
                           state.connectedTo.get(memberId),
                           networkId,
                           members.size(),
                           member.getPylonType(),
                           state.localAllyCounts.getOrDefault(memberId, 0),
                           state.localEnemyCounts.getOrDefault(memberId, 0),
                           state.underAttackUntil.getOrDefault(memberId, 0L) > now,
                           member.isBeingCarriedByAnyEntity()
                        )
                     );
                  }
               }

               return result;
            } else {
               return Collections.emptyList();
            }
         }
      } else {
         return Collections.emptyList();
      }
   }

   public static List<UUID> getNetworkPath(ServerLevel level, UUID from, UUID to) {
      if (level != null && from != null && to != null) {
         HealingPylonNetworkManager.LevelState state = stateFor(level);
         if (from.equals(to)) {
            List<UUID> self = new ArrayList<>();
            self.add(from);
            return self;
         } else {
            Map<UUID, Set<UUID>> adjacency = buildAdjacency(state);
            ArrayDeque<UUID> queue = new ArrayDeque<>();
            Map<UUID, UUID> parent = new HashMap<>();
            Set<UUID> seen = new HashSet<>();
            queue.add(from);
            seen.add(from);

            while (!queue.isEmpty()) {
               UUID current = queue.removeFirst();

               for (UUID next : adjacency.getOrDefault(current, Collections.emptySet())) {
                  if (seen.add(next)) {
                     parent.put(next, current);
                     if (next.equals(to)) {
                        return buildPath(parent, from, to);
                     }

                     queue.addLast(next);
                  }
               }
            }

            return Collections.emptyList();
         }
      } else {
         return Collections.emptyList();
      }
   }

   private static List<UUID> buildPath(Map<UUID, UUID> parent, UUID from, UUID to) {
      List<UUID> path = new ArrayList<>();
      UUID current = to;

      while (current != null) {
         path.add(current);
         if (current.equals(from)) {
            break;
         }

         current = parent.get(current);
      }

      Collections.reverse(path);
      return !path.isEmpty() && path.get(0).equals(from) ? path : Collections.emptyList();
   }

   public static boolean isDullAlly(LivingEntity entity) {
      if (entity != null && entity.isAlive()) {
         if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
            return true;
         }

         if (entity.getType() != null && entity.getType().is(DULL_ENTITY_TYPE_TAG)) {
            return true;
         } else if (entity.getTags().contains("dull")) {
            return true;
         } else {
            return entity.getAttributes() != null
                  && ThedullingModAttributes.DULL != null
                  && ThedullingModAttributes.DULL.get() != null
                  && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
               : false;
         }
      } else {
         return false;
      }
   }

   public static boolean isEnemyOfDulling(Level level, LivingEntity entity, EntityType<?> sameTypeToIgnore) {
      if (entity == null) {
         return false;
      } else if (!entity.isAlive()) {
         return false;
      } else if (sameTypeToIgnore != null && entity.getType() == sameTypeToIgnore) {
         return false;
      } else {
         if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         if (NoTargetNamespaceData.isEntityBlocked(level, entity)) {
            return false;
         } else {
            if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
               return false;
            }

            return entity.getAttributes() != null
                  && ThedullingModAttributes.DULL != null
                  && ThedullingModAttributes.DULL.get() != null
                  && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
               : true;
         }
      }
   }

   public static boolean isValidTransportAlly(LivingEntity entity) {
      if (entity == null || !entity.isAlive()) {
         return false;
      } else if (entity instanceof HealingPylonEntity) {
         return false;
      } else if (!isDullAlly(entity)) {
         return false;
      } else {
         if (entity.getType() != null) {
            if (entity.getType().is(BOSS_ENTITY_TYPE_TAG)) {
               return false;
            }

            if (entity.getType().is(SPECIAL_ENTITY_TYPE_TAG)) {
               return false;
            }
         }

         return entity.getTags().contains("thedulling:boss") ? false : !entity.getTags().contains("thedulling:special");
      }
   }

   public static boolean isTransported(LivingEntity entity) {
      return entity != null && entity.level() instanceof ServerLevel level ? stateFor(level).transportedEntities.containsKey(entity.getUUID()) : false;
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity != null && isTransported(entity)) {
         event.setCanceled(true);
      }
   }

   private static final class BeamLink {
      final String key;
      final int networkId;
      final HealingPylonEntity sourcePylon;
      final Entity targetEntity;
      final Vec3 start;
      final Vec3 end;
      final BlockPos fromPos;
      final BlockPos toPos;

      private BeamLink(String key, int networkId, HealingPylonEntity sourcePylon, Entity targetEntity, Vec3 start, Vec3 end, BlockPos fromPos, BlockPos toPos) {
         this.key = key;
         this.networkId = networkId;
         this.sourcePylon = sourcePylon;
         this.targetEntity = targetEntity;
         this.start = start;
         this.end = end;
         this.fromPos = fromPos;
         this.toPos = toPos;
      }
   }

   private static final class BridgeCandidate {
      final UUID fromPylonId;
      final UUID toPylonId;
      final double distanceSqr;

      private BridgeCandidate(UUID fromPylonId, UUID toPylonId, double distanceSqr) {
         this.fromPylonId = fromPylonId;
         this.toPylonId = toPylonId;
         this.distanceSqr = distanceSqr;
      }
   }

   private static final class DamagedAllyFocus {
      final UUID allyId;
      final HealingPylonEntity closestPylon;
      final double healthFraction;
      final double distanceSqr;

      private DamagedAllyFocus(UUID allyId, HealingPylonEntity closestPylon, double healthFraction, double distanceSqr) {
         this.allyId = allyId;
         this.closestPylon = closestPylon;
         this.healthFraction = healthFraction;
         this.distanceSqr = distanceSqr;
      }
   }

   private static final class DrillerBeamJob {
      final String beamKey;
      final BlockPos fromPos;
      final BlockPos toPos;
      UUID drillerId = null;

      private DrillerBeamJob(String beamKey, BlockPos fromPos, BlockPos toPos) {
         this.beamKey = beamKey;
         this.fromPos = fromPos.immutable();
         this.toPos = toPos.immutable();
      }
   }

   private static final class DrillerSpawnJob {
      final String beamKey;
      final BlockPos fromPos;
      final BlockPos toPos;
      int ticksRemaining;

      private DrillerSpawnJob(String beamKey, BlockPos fromPos, BlockPos toPos, int ticksRemaining) {
         this.beamKey = beamKey;
         this.fromPos = fromPos.immutable();
         this.toPos = toPos.immutable();
         this.ticksRemaining = ticksRemaining;
      }
   }

   private static final class ItemTransportInstance {
      final UUID itemEntityId;
      final UUID sourcePylonId;
      final UUID depositPylonId;
      final UUID dullchestId;
      final List<UUID> path;
      final boolean oldNoGravity;
      final boolean oldNoPhysics;
      final boolean oldInvulnerable;
      double progress = 0.0;

      private ItemTransportInstance(ItemEntity item, UUID sourcePylonId, UUID depositPylonId, UUID dullchestId, List<UUID> path) {
         this.itemEntityId = item.getUUID();
         this.sourcePylonId = sourcePylonId;
         this.depositPylonId = depositPylonId;
         this.dullchestId = dullchestId;
         this.path = new ArrayList<>(path);
         this.oldNoGravity = item.isNoGravity();
         this.oldNoPhysics = item.noPhysics;
         this.oldInvulnerable = item.isInvulnerable();
      }
   }

   private static final class LevelState {
      long lastNetworkRebuildTick = Long.MIN_VALUE;
      long lastTransportTick = Long.MIN_VALUE;
      long lastStorageEvaluationTick = Long.MIN_VALUE;
      long lastObstructionScanTick = Long.MIN_VALUE;
      int obstructionScanCursor = 0;
      long lastBaseBalanceTick = Long.MIN_VALUE;
      long lastKnownDullchestFullScanTick = Long.MIN_VALUE;
      long localScanBudgetTick = Long.MIN_VALUE;
      int localScansThisTick = 0;
      int storageNetworkCursor = 0;
      int baseBalanceNetworkCursor = 0;
      int cachedActivePylonCount = 0;
      boolean legacyDrillerMarkersCleaned = false;
      final Map<UUID, HealingPylonNetworkManager.StormJob> stormJobsByPylon = new HashMap<>();
      final Map<UUID, HealingPylonNetworkManager.XpTransportInstance> transportedXp = new HashMap<>();
      final Map<String, HealingPylonNetworkManager.DrillerBeamJob> drillerJobsByBeamKey = new HashMap<>();
      final Map<UUID, HealingPylonNetworkManager.DrillerSpawnJob> drillerSpawnJobsByPylon = new HashMap<>();
      final Map<UUID, HealingPylonNetworkManager.TransformJob> transformJobsByPylon = new HashMap<>();
      final Map<UUID, HealingPylonNetworkManager.VacuumJob> vacuumJobsBySourcePylon = new HashMap<>();
      final Map<UUID, UUID> dullchestByDepositPylon = new HashMap<>();
      final Map<UUID, UUID> depositPylonByDullchest = new HashMap<>();
      final Set<UUID> knownCreatedDullchests = new HashSet<>();
      final Map<UUID, HealingPylonNetworkManager.ItemTransportInstance> transportedItems = new HashMap<>();
      final Set<UUID> activePylons = new HashSet<>();
      final Map<UUID, UUID> connectedTo = new HashMap<>();
      final Map<UUID, Set<UUID>> pathAdjacency = new HashMap<>();
      final Map<UUID, Integer> networkIdByPylon = new HashMap<>();
      final Map<Integer, Set<UUID>> pylonsByNetworkId = new HashMap<>();
      final Map<UUID, Integer> localAllyCounts = new HashMap<>();
      final Map<UUID, Integer> localEnemyCounts = new HashMap<>();
      final Map<UUID, Long> underAttackUntil = new HashMap<>();
      final Map<UUID, HealingPylonNetworkManager.TransportJob> transportJobsBySourcePylon = new HashMap<>();
      final Map<UUID, HealingPylonNetworkManager.TransportInstance> transportedEntities = new HashMap<>();
      int nextNetworkId = 1;
   }

   public static final class PylonNodeInfo {
      public final UUID pylonId;
      public final Vec3 position;
      public final UUID connectedTo;
      public final int networkId;
      public final int networkSize;
      public final HealingPylonNetworkManager.PylonType type;
      public final int localAllyCount;
      public final int localEnemyCount;
      public final boolean underAttack;
      public final boolean carried;

      private PylonNodeInfo(
         UUID pylonId,
         Vec3 position,
         UUID connectedTo,
         int networkId,
         int networkSize,
         HealingPylonNetworkManager.PylonType type,
         int localAllyCount,
         int localEnemyCount,
         boolean underAttack,
         boolean carried
      ) {
         this.pylonId = pylonId;
         this.position = position;
         this.connectedTo = connectedTo;
         this.networkId = networkId;
         this.networkSize = networkSize;
         this.type = type;
         this.localAllyCount = localAllyCount;
         this.localEnemyCount = localEnemyCount;
         this.underAttack = underAttack;
         this.carried = carried;
      }
   }

   public static enum PylonType {
      HEALING(0, true, false, 1.0F, 0.12F, 0.82F),
      SPEED(1, true, false, 0.35F, 0.85F, 1.0F),
      TRANSPORT(2, false, true, 0.72F, 0.18F, 1.0F),
      ALERT(3, false, true, 1.0F, 0.05F, 0.05F),
      TRANSFORMATION(4, false, true, 1.0F, 0.58F, 0.08F),
      VACUUM(5, false, true, 0.72F, 1.0F, 0.1F),
      DEPOSIT(6, false, true, 0.05F, 0.9F, 0.72F),
      ARMOR(7, true, false, 0.42F, 0.52F, 0.66F),
      STRENGTH(8, true, false, 0.7F, 0.02F, 0.02F),
      STORM(9, false, true, 1.0F, 1.0F, 1.0F),
      ENCHANTED(10, false, true, 0.4F, 1.0F, 0.05F);

      public final int id;
      public final boolean baseType;
      public final boolean taskType;
      public final float r;
      public final float g;
      public final float b;

      private PylonType(int id, boolean baseType, boolean taskType, float r, float g, float b) {
         this.id = id;
         this.baseType = baseType;
         this.taskType = taskType;
         this.r = r;
         this.g = g;
         this.b = b;
      }

      public static HealingPylonNetworkManager.PylonType byId(int id) {
         for (HealingPylonNetworkManager.PylonType type : values()) {
            if (type.id == id) {
               return type;
            }
         }

         return HEALING;
      }
   }

   private static final class StormJob {
      int cooldown = 0;
      HealingPylonNetworkManager.StormStrike pendingStrike = null;
   }

   private static final class StormStrike {
      final Vec3 strikePos;
      int ticksRemaining;

      private StormStrike(Vec3 strikePos, int ticksRemaining) {
         this.strikePos = strikePos;
         this.ticksRemaining = ticksRemaining;
      }
   }

   private static final class TransformChoice {
      final HealingPylonEntity transformPylon;
      final HealingPylonEntity depositPylon;

      private TransformChoice(HealingPylonEntity transformPylon, HealingPylonEntity depositPylon) {
         this.transformPylon = transformPylon;
         this.depositPylon = depositPylon;
      }
   }

   private static final class TransformJob {
      final UUID transformPylonId;
      final UUID depositPylonId;
      int ticksRemaining;

      private TransformJob(UUID transformPylonId, UUID depositPylonId, int ticksRemaining) {
         this.transformPylonId = transformPylonId;
         this.depositPylonId = depositPylonId;
         this.ticksRemaining = ticksRemaining;
      }
   }

   private static final class TransportInstance {
      final UUID entityId;
      final UUID sourcePylonId;
      final UUID destinationPylonId;
      final List<UUID> path;
      final boolean oldNoGravity;
      final boolean oldNoPhysics;
      final boolean oldNoAi;
      final boolean oldInvulnerable;
      double progress;

      private TransportInstance(LivingEntity entity, UUID sourcePylonId, UUID destinationPylonId, List<UUID> path) {
         boolean var10001;
         label12: {
            super();
            this.progress = 0.0;
            this.entityId = entity.getUUID();
            this.sourcePylonId = sourcePylonId;
            this.destinationPylonId = destinationPylonId;
            this.path = new ArrayList<>(path);
            this.oldNoGravity = entity.isNoGravity();
            this.oldNoPhysics = entity.noPhysics;
            if (entity instanceof Mob mob && mob.isNoAi()) {
               var10001 = true;
               break label12;
            }

            var10001 = false;
         }

         this.oldNoAi = var10001;
         this.oldInvulnerable = entity.isInvulnerable();
      }
   }

   private static final class TransportJob {
      final UUID sourcePylonId;
      final UUID destinationPylonId;
      int grabCooldown = 0;

      private TransportJob(UUID sourcePylonId, UUID destinationPylonId) {
         this.sourcePylonId = sourcePylonId;
         this.destinationPylonId = destinationPylonId;
      }
   }

   private static final class VacuumChoice {
      final HealingPylonEntity sourcePylon;
      final HealingPylonEntity depositPylon;
      final HealingPylonEntity enchantedPylon;
      final int itemCount;
      final double distanceToDepositSqr;

      private VacuumChoice(
         HealingPylonEntity sourcePylon, HealingPylonEntity depositPylon, HealingPylonEntity enchantedPylon, int itemCount, double distanceToDepositSqr
      ) {
         this.sourcePylon = sourcePylon;
         this.depositPylon = depositPylon;
         this.enchantedPylon = enchantedPylon;
         this.itemCount = itemCount;
         this.distanceToDepositSqr = distanceToDepositSqr;
      }
   }

   private static final class VacuumJob {
      final UUID sourcePylonId;
      final UUID depositPylonId;
      final UUID enchantedPylonId;

      private VacuumJob(UUID sourcePylonId, UUID depositPylonId, UUID enchantedPylonId) {
         this.sourcePylonId = sourcePylonId;
         this.depositPylonId = depositPylonId;
         this.enchantedPylonId = enchantedPylonId;
      }
   }

   private static final class XpTransportInstance {
      final UUID xpOrbId;
      final UUID sourcePylonId;
      final UUID enchantedPylonId;
      final List<UUID> path;
      final boolean oldNoGravity;
      final boolean oldNoPhysics;
      final boolean oldInvulnerable;
      final int xpValue;
      double progress = 0.0;

      private XpTransportInstance(ExperienceOrb orb, UUID sourcePylonId, UUID enchantedPylonId, List<UUID> path) {
         this.xpOrbId = orb.getUUID();
         this.sourcePylonId = sourcePylonId;
         this.enchantedPylonId = enchantedPylonId;
         this.path = new ArrayList<>(path);
         this.oldNoGravity = orb.isNoGravity();
         this.oldNoPhysics = orb.noPhysics;
         this.oldInvulnerable = orb.isInvulnerable();
         this.xpValue = orb.value;
      }
   }
}
