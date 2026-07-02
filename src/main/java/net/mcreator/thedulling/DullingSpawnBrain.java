package net.mcreator.thedulling;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2FloatOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.world.DullingPointsData;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent.Added;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class DullingSpawnBrain {
   private static final TagKey<EntityType<?>> DULL_ALLY = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final ResourceLocation PERSECUTED_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "persecuted");
   private static final Map<ResourceLocation, Map<UUID, Long>> targetCooldownUntilByDim = new HashMap<>();
   private static final Map<EntityType<?>, DullingSpawnBrain.CapabilityInfo> capabilityCache = new HashMap<>();
   private static final int DESTROYER_WIN_RADIUS = 64;
   private static final int DESTROYER_SUPPRESS_COOLDOWN_TICKS = 300;
   private static EntityType<?> DESTROYER_TYPE = null;
   private static final int FAST_PULSE_TICKS = 50;
   private static final int SLOW_PULSE_TICKS = 150;
   private static final int SEED_SCAN_PERIOD_TICKS = 300;
   private static final int SEED_SCAN_MAX_CHUNKS_ADDED = 16;
   private static final int BASE_MAX_EVENTS_PER_DIM_PER_PULSE = 2;
   private static final int BASE_MAX_ACTIVE_CHUNKS_PER_DIM_PER_PULSE = 18;
   private static final int TRACK_TTL_TICKS = 700;
   private static final int CHUNK_TTL_TICKS = 900;
   private static final double ENEMY_FODDER_THREAT_CUTOFF = 250.0;
   private static final double SPAWN_WAVE_BASE_POINT_COST = 8.0;
   private static final double SPAWN_WAVE_COST_PER_THREAT_POINT = 0.55;
   private static final int MIN_SPAWN_WAVE_POINT_COST = 12;
   private static final int MAX_SPAWN_WAVE_POINT_COST = 560;
   private static final double MAX_PRESSURE_COST_DISCOUNT = 0.25;
   private static final double COMMANDER_COST_DISCOUNT = 0.15;
   private static final double MAX_PERSECUTED_COST_DISCOUNT = 0.1;
   private static final double MAX_TOTAL_WAVE_COST_DISCOUNT = 0.45;
   private static final int MAX_ENEMY_SAMPLE = 40;
   private static final int MAX_DULL_SAMPLE = 16;
   private static final int MAX_CANDIDATES = 10;
   private static final int OBSERVE_MARGIN_XZ = 16;
   private static final int OBSERVE_MARGIN_Y = 16;
   private static final int LAST_OWNED_CHUNK_MEMORY_TICKS = 1200;
   private static final int MAX_RESERVE = 2;
   private static final int BASE_COOLDOWN_TICKS = 1200;
   private static final int MIN_COOLDOWN_TICKS = 600;
   private static final int PENDING_EVENT_MEMORY_TICKS = 80;
   private static final float EVENT_START_DEFICIT_FRACTION = 0.45F;
   private static final int MIN_EVENT_DEFICIT_PLAYERS = 2;
   private static final int MIN_EVENT_DEFICIT_NON_PLAYERS = 3;
   private static final int HARD_DIM_GAP_TICKS = 100;
   private static final int BASE_COMMANDER_CAP = 1;
   private static final float GLOBAL_LOAD_DECAY = 0.85F;
   private static final float DIM_LOAD_DECAY = 0.85F;
   private static final float LOAD_ADD_PER_EVENT = 1.0F;
   private static int pulseAccum = 0;
   private static int slowAccum = 0;
   private static final Map<UUID, DullingSpawnBrain.EntityTrack> track = new HashMap<>();
   private static final Map<ResourceLocation, LongOpenHashSet> activeChunksByDim = new HashMap<>();
   private static final Map<ResourceLocation, Long2ObjectOpenHashMap<DullingSpawnBrain.ChunkState>> chunkStateByDim = new HashMap<>();
   private static final Object2IntOpenHashMap<ResourceLocation> dimHardGap = new Object2IntOpenHashMap();
   private static float globalEventLoad = 0.0F;
   private static final Object2FloatOpenHashMap<ResourceLocation> dimEventLoad = new Object2FloatOpenHashMap();
   private static final Object2IntOpenHashMap<ResourceLocation> eventsScheduledThisPulse = new Object2IntOpenHashMap();
   private static final Map<EntityType<?>, DullingSpawnBrain.ClassInfo> classInfoCache = new HashMap<>();
   private static final double LOW_TARGET_POINT_CUTOFF = 12.0;
   private static final double MIN_WAVE_POINTS_NON_PLAYER = 32.0;
   private static final double MIN_WAVE_POINTS_PLAYER = 60.0;
   private static final double BASE_WAVE_POINT_MUL_NON_PLAYER = 1.35;
   private static final double BASE_WAVE_POINT_MUL_PLAYER = 1.6;
   private static final double BONUS_WAVE_POINT_MUL_NON_PLAYER = 0.9;
   private static final double BONUS_WAVE_POINT_MUL_PLAYER = 0.5;
   private static final double HARD_CAP_SLACK = 1.2;
   private static final double HARD_CAP_RATIO_NON_PLAYER = 2.1;
   private static final double HARD_CAP_RATIO_PLAYER = 2.45;
   private static final double HARD_CAP_FLAT_NON_PLAYER = 14.0;
   private static final double HARD_CAP_FLAT_PLAYER = 26.0;
   private static final double ASSUMED_UNIT_POINTS_NON_PLAYER = 26.0;
   private static final double ASSUMED_UNIT_POINTS_PLAYER = 30.0;
   private static final double PLAYER_WAVE_BASE_POINTS = 20.0;
   private static final double PLAYER_WAVE_POINTS_PER_SUCCESS = 4.5;
   private static final double PLAYER_WAVE_MAX_POINTS = 192.0;
   private static final int PLAYER_WAVE_MAX_SUCCESS_STREAK = 10;
   private static final int PLAYER_WAVE_STREAK_IDLE_RESET_TICKS = 12000;
   private static final int PLAYER_WAVE_MEMORY_TTL_TICKS = 24000;
   private static final Map<UUID, DullingSpawnBrain.PlayerWavePressure> playerWavePressureById = new HashMap<>();
   private static final Map<EntityType<?>, Double> typeThreatPointCache = new HashMap<>();

   private DullingSpawnBrain() {
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      if (event.getEntity().level() instanceof ServerLevel level) {
         LivingEntity victim = event.getEntity();
         if (victim.isAlive()) {
            if (victim instanceof Player vp && !isValidCombatPlayer(vp)) {
               return;
            }

            float amount = event.getAmount();
            if (!(amount <= 0.0F)) {
               DullingWorldData data = DullingWorldData.get(level);
               if (!victim.getType().is(DULL_ALLY)) {
                  boolean inDulled = data.isChunkDulling(level, victim.chunkPosition());
                  DullingSpawnBrain.EntityTrack vt = track.computeIfAbsent(victim.getUUID(), k -> new DullingSpawnBrain.EntityTrack());
                  vt.lastSeenTick = (long)level.getServer().getTickCount();
                  vt.damageTakenRecent += amount;
                  if (inDulled) {
                     rememberOwnedChunk(level.dimension().location(), victim.chunkPosition(), vt, (long)level.getServer().getTickCount());
                  }

                  nudgeThreatChunkActive(level, data, victim, 0.75F, 20);
               }

               if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker.isAlive() && !attacker.getType().is(DULL_ALLY)) {
                  if (attacker instanceof Player ap && !isValidCombatPlayer(ap)) {
                     return;
                  }

                  boolean inDulled = data.isChunkDulling(level, attacker.chunkPosition());
                  DullingSpawnBrain.EntityTrack at = track.computeIfAbsent(attacker.getUUID(), k -> new DullingSpawnBrain.EntityTrack());
                  at.lastSeenTick = (long)level.getServer().getTickCount();
                  at.damageDealtRecent += amount;
                  if (inDulled) {
                     rememberOwnedChunk(level.dimension().location(), attacker.chunkPosition(), at, (long)level.getServer().getTickCount());
                  }

                  nudgeThreatChunkActive(level, data, attacker, 0.45F, 10);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onEffectAdded(Added event) {
      if (event.getEntity().level() instanceof ServerLevel level) {
         LivingEntity e = event.getEntity();
         if (e.isAlive()) {
            if (!e.getType().is(DULL_ALLY)) {
               if (e instanceof Player p && !isValidCombatPlayer(p)) {
                  return;
               }

               ResourceLocation effId = ForgeRegistries.MOB_EFFECTS.getKey(event.getEffectInstance().getEffect());
               if (effId != null && effId.equals(PERSECUTED_ID)) {
                  DullingWorldData data = DullingWorldData.get(level);
                  ChunkPos cp = e.chunkPosition();
                  if (data.isChunkDulling(level, cp)) {
                     ResourceLocation dimId = level.dimension().location();
                     long chunkLong = cp.toLong();
                     DullingSpawnBrain.ChunkState st = getOrCreateChunkState(dimId, chunkLong);
                     st.pressure += 3.0F;
                     st.cooldownTicks = Math.max(0, st.cooldownTicks - 40);
                     st.persecutedHeat = Math.min(6.0F, st.persecutedHeat + 2.0F);
                     st.lastActiveTick = (long)level.getServer().getTickCount();
                     markActive(dimId, chunkLong);
                     BrainObserver.notePersecutedMark(level, e);
                  }
               }
            }
         }
      }
   }

   private static boolean isValidCombatPlayer(Player p) {
      return p != null && p.isAlive() && !p.isSpectator() && !p.isCreative();
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      if (event.getEntity() instanceof Player p) {
         playerWavePressureById.remove(p.getUUID());
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            if (DESTROYER_TYPE == null) {
               try {
                  DESTROYER_TYPE = (EntityType<?>)ThedullingModEntities.DESTROYER.get();
               } catch (Throwable var64) {
                  DESTROYER_TYPE = null;
               }
            }

            long nowTick = (long)server.getTickCount();
            int governorMul = computeGovernorMul(server);
            pulseAccum++;
            int fastPeriod = 50 * governorMul;
            if (pulseAccum >= fastPeriod) {
               pulseAccum = 0;
               slowAccum += fastPeriod;
               boolean slowPulse = false;
               int slowPeriod = 150 * governorMul;
               if (slowAccum >= slowPeriod) {
                  slowAccum = 0;
                  slowPulse = true;
               }

               int maxEventsPerDim = Math.max(1, 2 / governorMul);
               int maxChunksPerDim = Math.max(6, 18 / governorMul);
               globalEventLoad *= 0.85F;

               for (ResourceLocation dimId : (ResourceLocation[])dimEventLoad.keySet().toArray(new ResourceLocation[0])) {
                  float v = dimEventLoad.getFloat(dimId) * 0.85F;
                  if (v < 0.02F) {
                     dimEventLoad.removeFloat(dimId);
                  } else {
                     dimEventLoad.put(dimId, v);
                  }
               }

               for (ResourceLocation dimIdx : (ResourceLocation[])dimHardGap.keySet().toArray(new ResourceLocation[0])) {
                  int v = dimHardGap.getInt(dimIdx);
                  v = Math.max(0, v - fastPeriod);
                  if (v <= 0) {
                     dimHardGap.removeInt(dimIdx);
                  } else {
                     dimHardGap.put(dimIdx, v);
                  }
               }

               eventsScheduledThisPulse.clear();

               for (ServerLevel level : server.getAllLevels()) {
                  DullingWorldData data = DullingWorldData.get(level);
                  ResourceLocation dimIdxx = level.dimension().location();
                  int tier = data.getInfectionTier(level);
                  activeChunksByDim.computeIfAbsent(dimIdxx, k -> new LongOpenHashSet());
                  chunkStateByDim.computeIfAbsent(dimIdxx, k -> new Long2ObjectOpenHashMap());

                  for (Player p : level.players()) {
                     if (isValidCombatPlayer(p)) {
                        ChunkPos cp = p.chunkPosition();
                        if (data.isChunkDulling(level, cp)) {
                           markActive(dimIdxx, cp.toLong());
                        }
                     }
                  }

                  if (nowTick % 300L == 0L) {
                     seedActiveChunksByRareScan(level, data, dimIdxx);
                  }

                  int dimBudgetUsed = eventsScheduledThisPulse.getOrDefault(dimIdxx, 0);
                  boolean dimBudgetFull = dimBudgetUsed >= maxEventsPerDim;
                  LongOpenHashSet active = activeChunksByDim.get(dimIdxx);
                  if (active != null && !active.isEmpty()) {
                     int processed = 0;
                     LongIterator it = active.iterator();

                     while (it.hasNext() && processed < maxChunksPerDim) {
                        long chunkLong = it.nextLong();
                        ChunkPos cp = new ChunkPos(chunkLong);
                        if (!data.isChunkDulling(level, cp)) {
                           BrainObserver.noteChunkLost(level, cp);
                           it.remove();
                           Long2ObjectOpenHashMap<DullingSpawnBrain.ChunkState> stMap = chunkStateByDim.get(dimIdxx);
                           if (stMap != null) {
                              stMap.remove(chunkLong);
                           }
                        } else {
                           DullingSpawnBrain.ChunkState st = getOrCreateChunkState(dimIdxx, chunkLong);
                           st.tickPending(nowTick);
                           st.lastActiveTick = nowTick;
                           DullingSpawnBrain.ChunkSnap snap = buildChunkSnap(level, data, dimIdxx, cp, nowTick, slowPulse);
                           st.decayHeats();
                           st.pressure = Math.max(0.0F, st.pressure * 0.8F);
                           st.pressure = st.pressure + (float)snap.entryEvents * 1.0F;
                           st.pressure = st.pressure + st.persecutedHeat * 0.35F;
                           st.pressure = st.pressure + (float)Mth.clamp(snap.totalNonPlayerThreat / 550.0, 0.0, 4.0);
                           st.cooldownTicks = Math.max(0, st.cooldownTicks - fastPeriod);
                           int effectiveDullCount = snap.dullCount + st.pendingSpawnUnits;
                           double effectiveDullThreatPoints = snap.totalDullThreatPoints + st.pendingSpawnThreatPoints;
                           int oldReserve = st.reserve;
                           if (snap.enemyCount > 0) {
                              int desiredPopulation = computeDesiredDullPopulation(snap, null);
                              int deficit = Math.max(0, desiredPopulation - effectiveDullCount);
                              double desiredThreatPoints = computeDesiredDullForcePoints(snap, null);
                              double forcePointDeficit = Math.max(0.0, desiredThreatPoints - effectiveDullThreatPoints);
                              if ((deficit > 0 || forcePointDeficit > 0.0) && st.reserve < 2) {
                                 int gain = 1;
                                 if (deficit >= 4 || forcePointDeficit >= 55.0) {
                                    gain++;
                                 }

                                 if (deficit >= 8 || forcePointDeficit >= 110.0) {
                                    gain++;
                                 }

                                 if (snap.maxNonPlayerThreat >= 900.0 || snap.maxNonPlayerThreatPoints >= 90.0) {
                                    gain++;
                                 }

                                 st.reserve = Math.min(2, st.reserve + gain);
                              } else if (deficit <= 0 && forcePointDeficit <= 0.0 && st.reserve > 0) {
                                 st.reserve--;
                              }
                           }

                           if (st.reserve != oldReserve) {
                              BrainObserver.noteReserveShift(level, cp, oldReserve, st.reserve);
                           }

                           if (snap.observedEnemyCount <= 0 && st.pressure < 1.0F && st.persecutedHeat < 0.5F) {
                              if (st.cooldownTicks <= 0 && st.reserve <= 0) {
                                 BrainObserver.noteChunkQuiet(level, cp);
                                 it.remove();
                              }

                              processed++;
                           } else {
                              DullingSpawnBrain.Candidate target = snap.pickBestCandidatePreferPlayer();
                              if (target == null) {
                                 processed++;
                              } else {
                                 DullingSpawnBrain.EntityTrack tt = track.get(target.entity.getUUID());
                                 fillTargetSignals(level, snap, target, tt, slowPulse);
                                 BrainObserver.noteTargetAnalysis(
                                    level,
                                    target.entity,
                                    target.threat,
                                    target.combatPoints,
                                    target.swarmLocalScore,
                                    target.displacement5s,
                                    target.escapeScore,
                                    target.entrenchScore,
                                    target.buffRelianceScore,
                                    target.dpsScore,
                                    target.tankScore,
                                    target.coverScore,
                                    target.terrainBlockScore,
                                    target.nearestDullDist,
                                    target.hasLOSNearestDull
                                 );
                                 if (target.entity instanceof Player px) {
                                    DullingTacticsDirector.observePlayerTarget(
                                       level,
                                       px,
                                       nowTick,
                                       target.threat,
                                       target.buffRelianceScore,
                                       target.escapeScore,
                                       target.entrenchScore,
                                       target.coverScore,
                                       target.terrainBlockScore
                                    );
                                 }

                                 if (!target.inObservedChunk) {
                                    processed++;
                                 } else if (dimBudgetFull) {
                                    BrainObserver.noteBudgetGate(level, cp);
                                    processed++;
                                 } else if (dimHardGap.getOrDefault(dimIdxx, 0) > 0) {
                                    BrainObserver.noteHardGap(level, dimIdxx);
                                    processed++;
                                 } else if (st.reserve > 0 && st.cooldownTicks <= 0) {
                                    DullingSpawnBrain.ResponseDemand demand = analyzeResponseDemand(level, tier, snap, st, target);
                                    String targetProfileKey = computeTargetProfileKeyForDirector(tier, snap, target);
                                    applyDirectorAxisBiases(demand, targetProfileKey);
                                    DullingSpawnBrain.Template memoryTemplate = mapDemandToMemoryTemplate(demand);
                                    BrainObserver.noteTemplateChoice(level, target.entity, memoryTemplate.name());
                                    int commanderCap = 1 + (tier >= 4 ? 1 : 0);
                                    boolean commanderAllowed = snap.commanderCount < commanderCap;
                                    if (demand.commander >= 1.0) {
                                       BrainObserver.noteCommanderIntent(level, target.entity);
                                       if (!commanderAllowed) {
                                          BrainObserver.noteCommanderHeldBack(level, target.entity);
                                       }
                                    }

                                    DullingSpawnBrain.WaveBudget waveBudget = computeWaveBudget(target);
                                    BrainObserver.noteWaveBudget(level, target.entity, waveBudget.desiredPoints, waveBudget.hardCapPoints);
                                    List<DullingSpawnBrain.SpawnRequest> reqs = buildRequestsFromDemand(
                                       level, tier, snap, st, target, demand, waveBudget, commanderAllowed
                                    );

                                    for (DullingSpawnBrain.SpawnRequest r : reqs) {
                                       BrainObserver.notePlannedClass(level, target.entity, r.attackClass, r.utilClass, r.count);
                                    }

                                    List<EntityType<? extends Mob>> toSpawn = resolveRequestsToTypes(level, tier, st, reqs, waveBudget);
                                    int wavePointCost = trimWaveToAffordablePointBudget(level, snap, st, toSpawn);
                                    double plannedWavePoints = computeWaveThreatPoints(toSpawn);
                                    if (!toSpawn.isEmpty() && plannedWavePoints > 0.0) {
                                       BrainObserver.noteResolvedWave(level, target.entity, toSpawn, plannedWavePoints);
                                    }

                                    if (!toSpawn.isEmpty() && !(plannedWavePoints <= 0.0) && wavePointCost > 0) {
                                       int desiredPopulation = computeDesiredDullPopulation(snap, target);
                                       int effectiveDullCountAtSchedule = snap.dullCount + st.pendingSpawnUnits;
                                       int dullDeficit = Math.max(0, desiredPopulation - effectiveDullCountAtSchedule);
                                       int eventStartDeficit = computeEventStartDeficit(target, toSpawn.size());
                                       double desiredLocalForcePoints = computeDesiredDullForcePoints(snap, target);
                                       double effectiveDullForcePointsAtSchedule = snap.totalDullThreatPoints + st.pendingSpawnThreatPoints;
                                       double dullForceDeficit = Math.max(0.0, desiredLocalForcePoints - effectiveDullForcePointsAtSchedule);
                                       double eventStartThreatDeficit = computeEventStartThreatDeficit(target, plannedWavePoints);
                                       if (dullDeficit < eventStartDeficit && dullForceDeficit < eventStartThreatDeficit) {
                                          st.cooldownTicks = Math.max(st.cooldownTicks, 40);
                                          processed++;
                                          BrainObserver.noteWaveNotNeeded(level, target.entity);
                                       } else {
                                          Map<String, Integer> usedAxes = buildUsedAxesCount(toSpawn);
                                          DullingTacticsDirector.onBattleScheduled(
                                             level,
                                             level.dimension().location(),
                                             chunkLong,
                                             target.entity.getUUID(),
                                             memoryTemplate.name(),
                                             computeScenarioKeyFromSignals(tier, snap, target),
                                             nowTick,
                                             target.entity.blockPosition(),
                                             target.entity.getHealth(),
                                             target.entity.getAttributeValue(Attributes.MAX_HEALTH),
                                             targetProfileKey,
                                             usedAxes
                                          );
                                          DullingPointsData.get(level).removePoints(level, wavePointCost);
                                          DullingSpawnEventManager.schedule(level, target.entity.blockPosition(), 2, 60, toSpawn);
                                          BrainObserver.noteBattleScheduled(level, target.entity);
                                          if (target.entity instanceof Player px) {
                                             recordPlayerWaveScheduled(px, nowTick);
                                          }

                                          st.onEventScheduled(memoryTemplate, toSpawn);
                                          st.registerPendingSpawn(toSpawn.size(), plannedWavePoints, nowTick);
                                          st.lastTargetUUID = target.entity.getUUID();
                                          st.lastTargetThreat = target.threat;
                                          st.lastTemplate = memoryTemplate;
                                          st.lastTemplateTick = nowTick;
                                          st.reserve--;
                                          int pressureBonus = (int)Mth.clamp(st.pressure * 7.0F, 0.0F, 70.0F);
                                          int base = Math.max(600, 1200 - pressureBonus);
                                          globalEventLoad++;
                                          float dimLoad = dimEventLoad.getFloat(dimIdxx);
                                          dimEventLoad.put(dimIdxx, ++dimLoad);
                                          int extra = (int)(globalEventLoad * 18.0F) + (int)(dimLoad * 22.0F);
                                          int rawCd = base + 60 + extra;
                                          double cdMul;
                                          if (target.entity instanceof Player px) {
                                             int ag = snap.getPlayerAggro(px.getUUID());
                                             cdMul = ag >= 2 ? 1.25 : 1.15;
                                          } else {
                                             cdMul = Mth.clamp(0.95 - target.threat / 2400.0, 0.55, 0.95);
                                             if (snap.playerCount > 0) {
                                                cdMul = Math.max(cdMul, 0.75);
                                             }
                                          }

                                          st.cooldownTicks = (int)Math.round((double)rawCd * cdMul);
                                          BrainObserver.noteCooldownSet(level, target.entity, st.cooldownTicks);
                                          setTargetDimCooldown(dimIdxx, target.entity.getUUID(), nowTick + (long)st.cooldownTicks);
                                          dimHardGap.put(dimIdxx, 100);
                                          eventsScheduledThisPulse.put(dimIdxx, ++dimBudgetUsed);
                                          dimBudgetFull = dimBudgetUsed >= maxEventsPerDim;
                                          processed++;
                                       }
                                    } else {
                                       processed++;
                                       BrainObserver.noteWaveEmpty(level, target.entity);
                                    }
                                 } else {
                                    if (st.cooldownTicks > 0) {
                                       BrainObserver.noteCooldownGate(level, cp);
                                    }

                                    processed++;
                                 }
                              }
                           }
                        }
                     }
                  }
               }

               cleanup(nowTick);
            }
         }
      }
   }

   private static int computeGovernorMul(MinecraftServer server) {
      double mspt = 0.0;

      try {
         mspt = (double)server.getAverageTickTime();
      } catch (Throwable var4) {
         mspt = 0.0;
      }

      if (mspt >= 60.0) {
         return 3;
      } else {
         return mspt >= 48.0 ? 2 : 1;
      }
   }

   private static void seedActiveChunksByRareScan(ServerLevel level, DullingWorldData data, ResourceLocation dimId) {
      int added = 0;

      for (Entity e : level.getEntities().getAll()) {
         if (e instanceof LivingEntity) {
            LivingEntity le = (LivingEntity)e;
            if (le.isAlive() && !le.getType().is(DULL_ALLY) && !(le instanceof Player)) {
               ChunkPos cp = le.chunkPosition();
               if (data.isChunkDulling(level, cp)) {
                  long c = cp.toLong();
                  LongOpenHashSet active = activeChunksByDim.get(dimId);
                  if (active != null && active.add(c)) {
                     BrainObserver.noteRareScan(level, le);
                     if (++added >= 16) {
                        break;
                     }
                  }
               }
            }
         }
      }
   }

   private static void nudgeThreatChunkActive(ServerLevel level, DullingWorldData data, LivingEntity e, float pressureAdd, int cooldownReduction) {
      if (e != null && e.isAlive()) {
         if (!e.getType().is(DULL_ALLY)) {
            if (e instanceof Player p && !isValidCombatPlayer(p)) {
               return;
            }

            ResourceLocation dimId = level.dimension().location();
            long nowTick = (long)level.getServer().getTickCount();
            ChunkPos cp = e.chunkPosition();
            if (data.isChunkDulling(level, cp)) {
               DullingSpawnBrain.EntityTrack t = track.get(e.getUUID());
               if (t != null) {
                  rememberOwnedChunk(dimId, cp, t, nowTick);
               }
            } else {
               DullingSpawnBrain.EntityTrack t = track.get(e.getUUID());
               if (!hasRecentOwnedChunk(dimId, t, nowTick)) {
                  return;
               }

               cp = new ChunkPos(t.lastOwnedChunkLong);
               if (!data.isChunkDulling(level, cp)) {
                  return;
               }
            }

            long chunkLong = cp.toLong();
            DullingSpawnBrain.ChunkState st = getOrCreateChunkState(dimId, chunkLong);
            st.lastActiveTick = nowTick;
            st.pressure = Math.min(12.0F, st.pressure + pressureAdd);
            st.cooldownTicks = Math.max(0, st.cooldownTicks - cooldownReduction);
            markActive(dimId, chunkLong);
         }
      }
   }

   private static int computeDesiredDullPopulation(DullingSpawnBrain.ChunkSnap snap, DullingSpawnBrain.Candidate focus) {
      boolean playerFocus = focus != null && focus.entity instanceof Player;
      int desired = 0;
      desired += (int)Math.ceil((double)snap.enemyCount * 0.6);
      desired += (int)Math.ceil(snap.totalNonPlayerThreat / 180.0);
      if (snap.playerCount > 0) {
         desired += snap.playerCount;
      }

      if (focus != null) {
         if (playerFocus) {
            desired += (int)Math.ceil(getSpawnPlanningCombatPoints(focus) / 60.0);
         } else {
            desired += (int)Math.ceil(focus.threat / 320.0);
            if (focus.threat >= 900.0) {
               desired++;
            }

            if (focus.threat >= 1400.0) {
               desired++;
            }
         }
      }

      int min = playerFocus ? 3 : 2;
      int max = playerFocus ? 10 : 18;
      return Mth.clamp(desired, min, max);
   }

   private static int computeEventStartDeficit(DullingSpawnBrain.Candidate focus, int plannedSpawnCount) {
      boolean playerFocus = focus != null && focus.entity instanceof Player;
      int min = playerFocus ? 2 : 3;
      int scaled = (int)Math.ceil((double)((float)plannedSpawnCount * 0.45F));
      if (!playerFocus && focus != null && focus.threat >= 1200.0) {
         scaled = Math.max(min, scaled - 1);
      }

      return Math.max(min, scaled);
   }

   private static void markActive(ResourceLocation dimId, long chunkLong) {
      LongOpenHashSet set = activeChunksByDim.computeIfAbsent(dimId, k -> new LongOpenHashSet());
      set.add(chunkLong);
   }

   private static DullingSpawnBrain.ChunkState getOrCreateChunkState(ResourceLocation dimId, long chunkLong) {
      Long2ObjectOpenHashMap<DullingSpawnBrain.ChunkState> map = chunkStateByDim.computeIfAbsent(dimId, k -> new Long2ObjectOpenHashMap());
      DullingSpawnBrain.ChunkState st = (DullingSpawnBrain.ChunkState)map.get(chunkLong);
      if (st == null) {
         st = new DullingSpawnBrain.ChunkState();
         map.put(chunkLong, st);
      }

      return st;
   }

   private static boolean isTargetOnDimCooldown(ResourceLocation dimId, UUID targetId, long nowTick) {
      if (targetId == null) {
         return false;
      } else {
         Map<UUID, Long> map = targetCooldownUntilByDim.get(dimId);
         if (map == null) {
            return false;
         } else {
            Long until = map.get(targetId);
            if (until == null) {
               return false;
            } else if (until <= nowTick) {
               map.remove(targetId);
               if (map.isEmpty()) {
                  targetCooldownUntilByDim.remove(dimId);
               }

               return false;
            } else {
               return true;
            }
         }
      }
   }

   private static void setTargetDimCooldown(ResourceLocation dimId, UUID targetId, long untilTick) {
      if (targetId != null) {
         if (untilTick > 0L) {
            Map<UUID, Long> map = targetCooldownUntilByDim.computeIfAbsent(dimId, k -> new HashMap<>());
            Long old = map.get(targetId);
            if (old == null || untilTick > old) {
               map.put(targetId, untilTick);
            }
         }
      }
   }

   private static void rememberOwnedChunk(ResourceLocation dimId, ChunkPos cp, DullingSpawnBrain.EntityTrack t, long nowTick) {
      if (t != null && dimId != null && cp != null) {
         t.lastOwnedDimId = dimId;
         t.lastOwnedChunkLong = cp.toLong();
         t.lastOwnedSeenTick = nowTick;
      }
   }

   private static boolean hasRecentOwnedChunk(ResourceLocation dimId, DullingSpawnBrain.EntityTrack t, long nowTick) {
      if (t == null || dimId == null) {
         return false;
      } else if (t.lastOwnedDimId == null || !dimId.equals(t.lastOwnedDimId)) {
         return false;
      } else {
         return t.lastOwnedChunkLong == Long.MIN_VALUE ? false : nowTick - t.lastOwnedSeenTick <= 1200L;
      }
   }

   private static AABB observeAABB(ServerLevel level, ChunkPos cp) {
      return chunkAABB(level, cp).inflate(16.0, 16.0, 16.0);
   }

   private static DullingSpawnBrain.ChunkSnap buildChunkSnap(
      ServerLevel level, DullingWorldData data, ResourceLocation dimId, ChunkPos cp, long nowTick, boolean slowPulse
   ) {
      DullingSpawnBrain.ChunkSnap snap = new DullingSpawnBrain.ChunkSnap(cp);
      long observedChunkLong = cp.toLong();
      AABB box = observeAABB(level, cp);

      for (LivingEntity le : level.getEntitiesOfClass(LivingEntity.class, box, lex -> lex != null && lex.isAlive())) {
         ChunkPos ecp = le.chunkPosition();
         long entityChunkLong = ecp.toLong();
         boolean inObservedChunk = entityChunkLong == observedChunkLong;
         boolean inAnyDulledChunk = data.isChunkDulling(level, ecp);
         boolean isDull = le.getType().is(DULL_ALLY);
         if (isDull) {
            if (inObservedChunk) {
               snap.dullCount++;
               snap.totalDullThreatPoints = snap.totalDullThreatPoints + computeThreatPoints(le);
               if (snap.dullSample.size() < 16) {
                  snap.dullSample.add(le);
               }

               DullingSpawnBrain.ClassInfo ci = getClassInfo(le.getType());
               if ("commander".equals(ci.utilClass)) {
                  snap.commanderCount++;
               }

               if (DESTROYER_TYPE != null && le.getType() == DESTROYER_TYPE) {
                  snap.hasDestroyer = true;
                  if (snap.destroyerSample.size() < 3) {
                     snap.destroyerSample.add(le);
                  }
               }

               if (ci.attackClass != null) {
                  snap.addDullAttack(ci.attackClass);
               }

               if (ci.utilClass != null) {
                  snap.addDullUtil(ci.utilClass);
               }

               if (le instanceof Mob) {
                  Mob m = (Mob)le;
                  LivingEntity tgt = m.getTarget();
                  if (tgt instanceof Player) {
                     Player tp = (Player)tgt;
                     if (isValidCombatPlayer(tp)) {
                        snap.incPlayerAggro(tp.getUUID());
                     }
                  }
               }

               int harmful = computeHarmfulScore(le);
               if (harmful > 0) {
                  snap.dullDebuffedCount++;
                  snap.dullDebuffPressure += (double)harmful;
               }
            }
         } else {
            if (le instanceof Player) {
               Player p = (Player)le;
               if (!isValidCombatPlayer(p)) {
                  continue;
               }
            }

            snap.observedEnemyCount++;
            UUID id = le.getUUID();
            DullingSpawnBrain.EntityTrack t = track.computeIfAbsent(id, k -> new DullingSpawnBrain.EntityTrack());
            t.lastSeenTick = nowTick;
            if (inAnyDulledChunk) {
               if (inObservedChunk && nowTick - t.lastOwnedSeenTick > 50L) {
                  snap.entryEvents++;
               }

               rememberOwnedChunk(dimId, ecp, t, nowTick);
               t.lastInDull = true;
            } else {
               t.lastInDull = false;
            }

            t.updateMotionAndHealing(le, nowTick);
            double threat = computeThreat(le);
            double combatPoints = computeThreatPoints(le);
            if (inObservedChunk) {
               snap.enemyCount++;
               if (le instanceof Player) {
                  snap.playerCount++;
               }

               snap.addEnemyThreat(le, threat, combatPoints);
               if (combatPoints <= 12.0 || threat < 137.5) {
                  snap.enemyFodderCount++;
               }

               if (isAirborneThreat(le)) {
                  snap.airborneEnemyCount++;
               }

               if (isLikelyHealer(le, t)) {
                  snap.healerLikeEnemyCount++;
               }

               if (t != null) {
                  snap.enemyHealingPressure = snap.enemyHealingPressure + (double)t.healingRecent;
               }
            }

            if (le instanceof Player || threat >= 250.0 || snap.candidates.size() < 3) {
               int buffScore = computeBuffScore(le);
               DullingSpawnBrain.Candidate c = new DullingSpawnBrain.Candidate(le, threat, combatPoints, buffScore);
               c.speedAttrScore = computeSpeedAttrScore(le);
               c.dpsScore = computeDpsScore(t);
               c.tankScore = computeTankScore(le);
               c.airborne = isAirborneThreat(le);
               c.inObservedChunk = inObservedChunk;
               c.inDulledChunk = inAnyDulledChunk;
               snap.addCandidate(c);
            }

            if (snap.enemySample.size() < 40) {
               snap.enemySample.add(le);
            }
         }
      }

      return snap;
   }

   private static AABB chunkAABB(ServerLevel level, ChunkPos cp) {
      int x0 = cp.getMinBlockX();
      int z0 = cp.getMinBlockZ();
      int x1 = x0 + 16;
      int z1 = z0 + 16;
      int y0 = level.getMinBuildHeight();
      int y1 = level.getMaxBuildHeight();
      return new AABB((double)x0, (double)y0, (double)z0, (double)x1, (double)y1, (double)z1);
   }

   private static void cleanup(long nowTick) {
      for (Entry<ResourceLocation, Long2ObjectOpenHashMap<DullingSpawnBrain.ChunkState>> e : chunkStateByDim.entrySet()) {
         Long2ObjectOpenHashMap<DullingSpawnBrain.ChunkState> map = e.getValue();
         if (map != null && !map.isEmpty()) {
            List<Long> rm = new ArrayList<>();
            ObjectIterator<it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry<DullingSpawnBrain.ChunkState>> it = map.long2ObjectEntrySet().fastIterator();

            while (it.hasNext()) {
               it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry<DullingSpawnBrain.ChunkState> en = (it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry<DullingSpawnBrain.ChunkState>)it.next();
               DullingSpawnBrain.ChunkState st = (DullingSpawnBrain.ChunkState)en.getValue();
               if (st.lastActiveTick < nowTick - 900L) {
                  rm.add(en.getLongKey());
               }
            }

            for (Long k : rm) {
               map.remove(k);
            }
         }
      }

      List<ResourceLocation> emptyDims = new ArrayList<>();

      for (Entry<ResourceLocation, Map<UUID, Long>> ex : targetCooldownUntilByDim.entrySet()) {
         Map<UUID, Long> map = ex.getValue();
         if (map != null && !map.isEmpty()) {
            List<UUID> rm = new ArrayList<>();

            for (Entry<UUID, Long> en : map.entrySet()) {
               Long until = en.getValue();
               if (until == null || until <= nowTick) {
                  rm.add(en.getKey());
               }
            }

            for (UUID id : rm) {
               map.remove(id);
            }

            if (map.isEmpty()) {
               emptyDims.add(ex.getKey());
            }
         } else {
            emptyDims.add(ex.getKey());
         }
      }

      for (ResourceLocation dimId : emptyDims) {
         targetCooldownUntilByDim.remove(dimId);
      }

      List<UUID> removePlayerPressure = new ArrayList<>();

      for (Entry<UUID, DullingSpawnBrain.PlayerWavePressure> exx : playerWavePressureById.entrySet()) {
         DullingSpawnBrain.PlayerWavePressure pressure = exx.getValue();
         if (pressure == null || pressure.lastSeenTick < nowTick - 24000L) {
            removePlayerPressure.add(exx.getKey());
         }
      }

      for (UUID id : removePlayerPressure) {
         playerWavePressureById.remove(id);
      }

      List<UUID> removeTracks = new ArrayList<>();

      for (Entry<UUID, DullingSpawnBrain.EntityTrack> exxx : track.entrySet()) {
         if (exxx.getValue().lastSeenTick < nowTick - 700L) {
            removeTracks.add(exxx.getKey());
         }
      }

      for (UUID id : removeTracks) {
         track.remove(id);
      }
   }

   private static void fillTargetSignals(
      ServerLevel level, DullingSpawnBrain.ChunkSnap snap, DullingSpawnBrain.Candidate target, DullingSpawnBrain.EntityTrack t, boolean slowPulse
   ) {
      target.swarmLocalScore = computeLocalSwarmScore(snap, target.entity, 10.0);
      target.terrainBlockScore = computeEnclosureScore(level, target.entity);
      DullingSpawnBrain.NearestDull nd = computeNearestDull(level, snap, target.entity);
      target.nearestDullDist = nd.dist;
      target.hasLOSNearestDull = nd.hasLOS;
      if (t != null) {
         target.displacement5s = t.getDisplacement5s(target.entity, 150);
         target.escapeScore = computeEscapeScore(target, t, nd.dist);
         target.entrenchScore = computeEntrenchScore(target, t);
      } else {
         target.displacement5s = 0.0;
         target.escapeScore = target.speedAttrScore * 0.6;
         target.entrenchScore = 0.0;
      }

      if (slowPulse && t != null) {
         boolean los = nd.hasLOS;
         if (t.hadLOSNearestDull && !los) {
            t.losBreaksRecent++;
         }

         t.hadLOSNearestDull = los;
      }

      if (t != null) {
         target.coverScore = Mth.clamp(t.losBreaksRecent / 6.0F, 0.0F, 1.0F);
      } else {
         target.coverScore = 0.0F;
      }

      target.buffRelianceScore = Mth.clamp((float)target.buffScore / 6.0F, 0.0F, 1.0F);
   }

   private static double computeLocalSwarmScore(DullingSpawnBrain.ChunkSnap snap, LivingEntity center, double radius) {
      double r2 = radius * radius;
      int count = 0;

      for (LivingEntity e : snap.enemySample) {
         if (e != center && e.isAlive() && !e.getType().is(DULL_ALLY) && e.distanceToSqr(center) <= r2) {
            count++;
         }
      }

      return Mth.clamp((double)count / 10.0, 0.0, 1.5);
   }

   private static float computeEnclosureScore(ServerLevel level, LivingEntity e) {
      BlockPos head = BlockPos.containing(e.getX(), e.getEyeY(), e.getZ());
      int solid = 0;
      if (isSolid(level, head.north())) {
         solid++;
      }

      if (isSolid(level, head.south())) {
         solid++;
      }

      if (isSolid(level, head.east())) {
         solid++;
      }

      if (isSolid(level, head.west())) {
         solid++;
      }

      if (isSolid(level, head.above())) {
         solid++;
      }

      if (isSolid(level, head.below())) {
         solid++;
      }

      return Mth.clamp((float)solid / 6.0F, 0.0F, 1.0F);
   }

   private static boolean isSolid(ServerLevel level, BlockPos pos) {
      if (!level.hasChunkAt(pos)) {
         return false;
      } else {
         BlockState st = level.getBlockState(pos);
         if (st.isAir()) {
            return false;
         } else if (!st.getFluidState().isEmpty()) {
            return false;
         } else {
            return !st.is(Blocks.BARRIER) && !st.is(Blocks.BEDROCK) ? !st.getCollisionShape(level, pos).isEmpty() : true;
         }
      }
   }

   private static double getSpawnPlanningCombatPoints(DullingSpawnBrain.Candidate target) {
      if (target == null) {
         return 0.0;
      } else if (target.entity instanceof Player p) {
         long nowTick = getEntityServerTick(p);
         DullingSpawnBrain.PlayerWavePressure pressure = getOrCreatePlayerWavePressure(p, nowTick);
         int streak = getActivePlayerWaveStreak(pressure, nowTick);
         double points = 20.0 + (double)streak * 4.5;
         return Mth.clamp(points, 20.0, 192.0);
      } else {
         return target.combatPoints;
      }
   }

   private static double getSpawnPlanningThreat(DullingSpawnBrain.Candidate target) {
      if (target == null) {
         return 0.0;
      } else {
         return target.entity instanceof Player ? getSpawnPlanningCombatPoints(target) * 9.0 : target.threat;
      }
   }

   private static long getEntityServerTick(LivingEntity e) {
      return e != null && e.level() instanceof ServerLevel level ? (long)level.getServer().getTickCount() : 0L;
   }

   private static DullingSpawnBrain.PlayerWavePressure getOrCreatePlayerWavePressure(Player p, long nowTick) {
      DullingSpawnBrain.PlayerWavePressure pressure = playerWavePressureById.computeIfAbsent(p.getUUID(), id -> new DullingSpawnBrain.PlayerWavePressure());
      pressure.lastSeenTick = nowTick;
      return pressure;
   }

   private static int getActivePlayerWaveStreak(DullingSpawnBrain.PlayerWavePressure pressure, long nowTick) {
      if (pressure == null) {
         return 0;
      } else {
         if (pressure.lastWaveTick > 0L && nowTick > 0L) {
            long idle = nowTick - pressure.lastWaveTick;
            if (idle >= 12000L) {
               pressure.successfulWaveStreak = 0;
            }
         }

         return Mth.clamp(pressure.successfulWaveStreak, 0, 10);
      }
   }

   private static void recordPlayerWaveScheduled(Player p, long nowTick) {
      if (isValidCombatPlayer(p)) {
         DullingSpawnBrain.PlayerWavePressure pressure = getOrCreatePlayerWavePressure(p, nowTick);
         getActivePlayerWaveStreak(pressure, nowTick);
         pressure.successfulWaveStreak = Mth.clamp(pressure.successfulWaveStreak + 1, 0, 10);
         pressure.lastWaveTick = nowTick;
         pressure.lastSeenTick = nowTick;
      }
   }

   private static double computeThreatPoints(LivingEntity e) {
      double hp = e.getAttributeValue(Attributes.MAX_HEALTH);
      double armor = (double)e.getArmorValue();
      double dmg = e.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? e.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0.0;
      double speed = e.getAttributes().hasAttribute(Attributes.MOVEMENT_SPEED) ? e.getAttributeValue(Attributes.MOVEMENT_SPEED) : 0.25;
      double points = hp * 0.55 + armor * 1.5 + dmg * 5.0 + Math.max(0.0, speed - 0.1) * 18.0;
      if (e instanceof Player) {
         points += 12.0;
      }

      points += Math.min(8.0, (double)computeBuffScore(e) * 1.5);
      return Math.max(1.0, points);
   }

   private static double estimateTypeThreatPoints(EntityType<?> t) {
      Double cached = typeThreatPointCache.get(t);
      if (cached != null) {
         return cached;
      } else {
         double points = 24.0;

         try {
            if (DefaultAttributes.hasSupplier(t)) {
               AttributeSupplier sup = DefaultAttributes.getSupplier(t);
               double hp = sup.hasAttribute(Attributes.MAX_HEALTH) ? sup.getValue(Attributes.MAX_HEALTH) : 20.0;
               double armor = sup.hasAttribute(Attributes.ARMOR) ? sup.getValue(Attributes.ARMOR) : 0.0;
               double dmg = sup.hasAttribute(Attributes.ATTACK_DAMAGE) ? sup.getValue(Attributes.ATTACK_DAMAGE) : 0.0;
               double speed = sup.hasAttribute(Attributes.MOVEMENT_SPEED) ? sup.getValue(Attributes.MOVEMENT_SPEED) : 0.25;
               points = hp * 0.55 + armor * 1.5 + dmg * 5.0 + Math.max(0.0, speed - 0.1) * 18.0;
            }
         } catch (Throwable var14) {
         }

         DullingSpawnBrain.ClassInfo ci = getClassInfo(t);
         if ("fodder".equals(ci.utilClass)) {
            points *= 0.85;
         }

         if ("support".equals(ci.utilClass)) {
            points *= 0.9;
         }

         if ("passive".equals(ci.attackClass)) {
            points *= 0.9;
         }

         if ("commander".equals(ci.utilClass)) {
            points *= 1.1;
         }

         if ("siege".equals(ci.utilClass)) {
            points *= 1.1;
         }

         points = Math.max(8.0, points);
         typeThreatPointCache.put(t, points);
         return points;
      }
   }

   private static DullingSpawnBrain.WaveBudget computeWaveBudget(DullingSpawnBrain.Candidate target) {
      boolean playerTarget = target != null && target.entity instanceof Player;
      double targetPoints = getSpawnPlanningCombatPoints(target);
      double mul = playerTarget ? 1.6 : 1.35;
      mul += Mth.clamp(targetPoints / (playerTarget ? 220.0 : 170.0), 0.0, playerTarget ? 0.5 : 0.9);
      double desired = targetPoints * mul;
      desired = Math.max(playerTarget ? 60.0 : 32.0, desired);
      double hardCap = Math.max(desired * 1.2, targetPoints * (playerTarget ? 2.45 : 2.1) + (playerTarget ? 26.0 : 14.0));
      if (!playerTarget && targetPoints <= 12.0) {
         desired = Math.min(desired, 36.0);
         hardCap = Math.min(hardCap, 44.0);
      }

      return new DullingSpawnBrain.WaveBudget(targetPoints, desired, hardCap, playerTarget);
   }

   private static int computeBudgetCountCap(DullingSpawnBrain.WaveBudget budget) {
      double assumed = budget.playerTarget ? 30.0 : 26.0;
      int cap = (int)Math.ceil(budget.desiredPoints / assumed);
      if (!budget.playerTarget && budget.targetPoints <= 12.0) {
         cap = Math.min(cap, 1);
      } else if (!budget.playerTarget && budget.targetPoints < 28.0) {
         cap = Math.min(cap, 2);
      }

      int min = budget.playerTarget ? 2 : 1;
      int max = budget.playerTarget ? 7 : 12;
      return Mth.clamp(cap, min, max);
   }

   private static double computeDesiredDullForcePoints(DullingSpawnBrain.ChunkSnap snap, DullingSpawnBrain.Candidate focus) {
      boolean playerFocus = focus != null && focus.entity instanceof Player;
      double desired = 0.0;
      desired += snap.totalNonPlayerThreatPoints * 1.05;
      if (snap.playerCount > 0) {
         desired += (double)snap.playerCount * 32.0;
      }

      if (focus != null) {
         double focusPoints = getSpawnPlanningCombatPoints(focus);
         desired += focusPoints * (playerFocus ? 0.55 : 0.85);
         if (!playerFocus && focus.combatPoints >= 80.0) {
            desired += 12.0;
         }
      }

      double min = playerFocus ? 60.0 : 32.0;
      double max = playerFocus ? 240.0 : 420.0;
      return Mth.clamp(desired, min, max);
   }

   private static double computeEventStartThreatDeficit(DullingSpawnBrain.Candidate focus, double plannedWavePoints) {
      boolean playerFocus = focus != null && focus.entity instanceof Player;
      double min = playerFocus ? 20.0 : 14.0;
      double scaled = plannedWavePoints * (playerFocus ? 0.45 : 0.5);
      if (!playerFocus && focus != null && focus.combatPoints >= 80.0) {
         scaled *= 0.85;
      }

      return Math.max(min, scaled);
   }

   private static double computeWaveThreatPoints(List<EntityType<? extends Mob>> types) {
      double total = 0.0;

      for (EntityType<? extends Mob> t : types) {
         total += estimateTypeThreatPoints(t);
      }

      return total;
   }

   private static int trimWaveToAffordablePointBudget(
      ServerLevel level, DullingSpawnBrain.ChunkSnap snap, DullingSpawnBrain.ChunkState st, List<EntityType<? extends Mob>> wave
   ) {
      if (level != null && wave != null && !wave.isEmpty()) {
         if (!DullingWorldData.usesChunkSystem(level)) {
            return 0;
         } else {
            while (!wave.isEmpty()) {
               double waveThreatPoints = computeWaveThreatPoints(wave);
               int cost = computeSpawnWavePointCost(snap, st, waveThreatPoints);
               if (canSpendWithoutDroppingCurrentTier(level, cost)) {
                  return cost;
               }

               removeMostExpensiveUnit(wave);
            }

            return 0;
         }
      } else {
         return 0;
      }
   }

   private static int computeSpawnWavePointCost(DullingSpawnBrain.ChunkSnap snap, DullingSpawnBrain.ChunkState st, double plannedWavePoints) {
      if (plannedWavePoints <= 0.0) {
         return 0;
      } else {
         double rawCost = 8.0 + plannedWavePoints * 0.55;
         double discount = 0.0;
         if (st != null) {
            discount += Mth.clamp((double)st.pressure / 12.0, 0.0, 1.0) * 0.25;
            discount += Mth.clamp((double)st.persecutedHeat / 6.0, 0.0, 1.0) * 0.1;
         }

         if (snap != null && snap.commanderCount > 0) {
            discount += 0.15;
         }

         discount = Mth.clamp(discount, 0.0, 0.45);
         int cost = (int)Math.ceil(rawCost * (1.0 - discount));
         return Mth.clamp(cost, 12, 560);
      }
   }

   private static boolean canSpendWithoutDroppingCurrentTier(ServerLevel level, int cost) {
      if (level == null || cost <= 0) {
         return false;
      } else if (!DullingWorldData.usesChunkSystem(level)) {
         return false;
      } else {
         DullingWorldData worldData = DullingWorldData.get(level);
         DullingPointsData pointsData = DullingPointsData.get(level);
         int currentTier = worldData.getInfectionTier(level);
         int currentPoints = pointsData.getPoints(level);
         int requiredForCurrentTier = DullingWorldData.getPointRequirementForTier(currentTier);
         return currentPoints >= cost && currentPoints - cost >= requiredForCurrentTier;
      }
   }

   private static void removeMostExpensiveUnit(List<EntityType<? extends Mob>> wave) {
      if (wave != null && !wave.isEmpty()) {
         int worstIndex = -1;
         double worstPoints = -1.0;

         for (int i = 0; i < wave.size(); i++) {
            EntityType<? extends Mob> type = wave.get(i);
            double points = estimateTypeThreatPoints(type);
            if (points > worstPoints) {
               worstPoints = points;
               worstIndex = i;
            }
         }

         if (worstIndex >= 0) {
            wave.remove(worstIndex);
         }
      }
   }

   private static void trimWaveToBudget(List<EntityType<? extends Mob>> out, double hardCapPoints) {
      while (!out.isEmpty() && computeWaveThreatPoints(out) > hardCapPoints) {
         int worstIndex = -1;
         double worstPoints = -1.0;

         for (int i = 0; i < out.size(); i++) {
            double pts = estimateTypeThreatPoints(out.get(i));
            if (pts > worstPoints) {
               worstPoints = pts;
               worstIndex = i;
            }
         }

         if (worstIndex < 0) {
            break;
         }

         out.remove(worstIndex);
      }
   }

   private static DullingSpawnBrain.NearestDull computeNearestDull(ServerLevel level, DullingSpawnBrain.ChunkSnap snap, LivingEntity target) {
      double best = Double.MAX_VALUE;
      LivingEntity bestEnt = null;

      for (LivingEntity d : snap.dullSample) {
         if (d != null && d.isAlive()) {
            double ds = d.distanceToSqr(target);
            if (ds < best) {
               best = ds;
               bestEnt = d;
            }
         }
      }

      if (bestEnt == null) {
         return new DullingSpawnBrain.NearestDull(9999.0, true);
      } else {
         double dist = Math.sqrt(best);
         boolean los = target.hasLineOfSight(bestEnt);
         return new DullingSpawnBrain.NearestDull(dist, los);
      }
   }

   private static double computeEscapeScore(DullingSpawnBrain.Candidate c, DullingSpawnBrain.EntityTrack t, double nearestDullDistNow) {
      double disp = Mth.clamp(c.displacement5s / 8.0, 0.0, 1.5);
      double trend = 0.0;
      if (t.prevNearestDullDist >= 0.0) {
         double delta = nearestDullDistNow - t.prevNearestDullDist;
         trend = Mth.clamp(delta / 6.0, -1.0, 1.0);
      }

      t.prevNearestDullDist = nearestDullDistNow;
      double losPenalty = c.hasLOSNearestDull ? 0.0 : 0.15;
      return Mth.clamp(disp * 0.55 + trend * 0.35 + c.speedAttrScore * 0.3 + losPenalty, 0.0, 1.8);
   }

   private static double computeEntrenchScore(DullingSpawnBrain.Candidate c, DullingSpawnBrain.EntityTrack t) {
      double lowMove = 1.0 - Mth.clamp(c.displacement5s / 6.0, 0.0, 1.0);
      double cover = (double)c.coverScore;
      double encl = (double)c.terrainBlockScore;
      double losBonus = c.hasLOSNearestDull ? 0.0 : 0.25;
      return Mth.clamp(lowMove * 0.55 + cover * 0.25 + encl * 0.2 + losBonus, 0.0, 1.6);
   }

   private static double computeThreat(LivingEntity e) {
      double hp = e.getAttributeValue(Attributes.MAX_HEALTH);
      double armor = (double)e.getArmorValue();
      double dmg = 0.0;
      if (e.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)) {
         dmg = e.getAttributeValue(Attributes.ATTACK_DAMAGE);
      }

      double tankFactor = 1.0 + armor * 0.12;
      return hp * tankFactor + dmg * 22.0;
   }

   private static int computeBuffScore(LivingEntity e) {
      int score = 0;

      for (MobEffectInstance inst : e.getActiveEffects()) {
         if (inst.getEffect().getCategory() == MobEffectCategory.BENEFICIAL) {
            score++;
            if (inst.getAmplifier() >= 1) {
               score++;
            }
         }
      }

      return score;
   }

   private static double computeSpeedAttrScore(LivingEntity e) {
      double spd = 0.0;
      if (e.getAttributes().hasAttribute(Attributes.MOVEMENT_SPEED)) {
         spd = e.getAttributeValue(Attributes.MOVEMENT_SPEED);
      }

      double n = spd / 0.35;
      return Mth.clamp(n, 0.0, 1.2);
   }

   private static double computeDpsScore(DullingSpawnBrain.EntityTrack t) {
      return t == null ? 0.0 : Mth.clamp((double)t.damageDealtRecent / 10.0, 0.0, 2.0);
   }

   private static double computeTankScore(LivingEntity e) {
      double hp = e.getAttributeValue(Attributes.MAX_HEALTH);
      double armor = (double)e.getArmorValue();
      return Mth.clamp(hp / 40.0 + armor / 20.0, 0.0, 2.0);
   }

   private static boolean isFullySubmerged(ServerLevel level, LivingEntity e) {
      BlockPos feet = e.blockPosition();
      BlockPos eyes = BlockPos.containing(e.getX(), e.getEyeY(), e.getZ());
      return !level.getFluidState(feet).isEmpty() && !level.getFluidState(eyes).isEmpty();
   }

   private static DullingSpawnBrain.TemplateChoice pickTemplate(
      ServerLevel level, int tier, DullingSpawnBrain.ChunkSnap snap, DullingSpawnBrain.ChunkState st, DullingSpawnBrain.Candidate target
   ) {
      double highThreat = Mth.clamp(getSpawnPlanningThreat(target) / 800.0, 0.0, 1.8);
      double swarm = target.swarmLocalScore;
      double entrench = target.entrenchScore;
      double escape = target.escapeScore;
      double buffs = (double)target.buffRelianceScore;
      double dps = target.dpsScore;
      double enclosed = (double)target.terrainBlockScore;
      if (target.entity instanceof Player p) {
         UUID pid = p.getUUID();
         escape = DullingTacticsDirector.blendEscape(pid, escape);
         entrench = DullingTacticsDirector.blendEntrench(pid, entrench);
         buffs = DullingTacticsDirector.blendBuffReliance(pid, buffs);
      }

      int scenarioKey = DullingTacticsDirector.computeScenarioKey(
         target.entity instanceof Player, tier, highThreat, swarm, entrench, escape, buffs, dps, enclosed
      );
      boolean playerPresent = snap.playerCount > 0;
      boolean manyEnemies = snap.enemyCount >= 10;
      boolean multipleNonFodder = snap.countNonFodderCandidates() >= 2;
      boolean haveSiege = snap.dullUtilCount("siege") > 0;
      boolean haveSabotage = snap.dullUtilCount("sabotage") > 0;
      boolean haveInterceptors = snap.dullUtilCount("interceptor") > 0;
      boolean haveArtillery = snap.dullAttackCount("artillery") >= 2;
      EnumMap<DullingSpawnBrain.Template, Double> score = new EnumMap<>(DullingSpawnBrain.Template.class);

      for (DullingSpawnBrain.Template t : DullingSpawnBrain.Template.values()) {
         score.put(t, 0.0);
      }

      score.put(DullingSpawnBrain.Template.SWARM_CONTROL, swarm * 1.25 + (manyEnemies ? 0.35 : 0.0) + (tier >= 1 ? 0.15 : 0.0));
      double bunker = entrench * 1.15 + enclosed * 0.6 + (tier >= 2 ? 0.15 : 0.0);
      if (haveSiege) {
         bunker *= 0.8;
      }

      score.put(DullingSpawnBrain.Template.BUNKER_BREAK, bunker);
      double chase = escape * 1.3 + (playerPresent ? 0.15 : 0.0) + (tier >= 1 ? 0.1 : 0.0);
      if (haveInterceptors) {
         chase *= 0.82;
      }

      score.put(DullingSpawnBrain.Template.CHASE_NET, chase);
      score.put(DullingSpawnBrain.Template.EXECUTE_DUEL, highThreat * 1.05 + dps * 0.7 + (target.threat >= 500.0 ? 0.25 : 0.0));
      double purge = buffs * 1.25 + (tier >= 1 ? 0.1 : 0.0);
      if (haveSabotage) {
         purge *= 0.78;
      }

      score.put(DullingSpawnBrain.Template.BUFF_PURGE, purge);
      score.put(DullingSpawnBrain.Template.HOLD_GROUND, dps * 1.1 + (multipleNonFodder ? 0.35 : 0.0) + (tier >= 2 ? 0.1 : 0.0));
      double farm = swarm * 0.95 + (snap.countNonFodderCandidates() == 0 ? 0.4 : 0.0);
      score.put(DullingSpawnBrain.Template.PROGENITOR_FARM, farm);
      double arty = entrench * 0.5 + (double)target.coverScore * 0.55 + (tier >= 2 ? 0.25 : 0.0);
      if (haveArtillery) {
         arty *= 0.8;
      }

      score.put(DullingSpawnBrain.Template.ARTILLERY_LINE, arty);
      score.put(DullingSpawnBrain.Template.DISRUPT_CHAOS, (manyEnemies ? 0.35 : 0.0) + buffs * 0.35 + entrench * 0.35);
      boolean wantsCommander = tier >= 3 && (multipleNonFodder || target.threat >= 900.0 || st.persecutedHeat >= 3.0F);
      RandomSource rand = level.getRandom();

      for (DullingSpawnBrain.Template t : DullingSpawnBrain.Template.values()) {
         double s = score.get(t);
         if (st.lastTemplate == t && rand.nextBoolean()) {
            s *= 0.55;
         }

         float heat = st.templateHeat.getOrDefault(t, Float.valueOf(0.0F));
         double heatPenalty = 1.0 / (1.0 + (double)heat * 0.75);
         s *= heatPenalty;
         s += DullingTacticsDirector.getUcbBonus(scenarioKey, t.name());
         score.put(t, s);
      }

      DullingSpawnBrain.Template best = DullingSpawnBrain.Template.SWARM_CONTROL;
      DullingSpawnBrain.Template second = DullingSpawnBrain.Template.BUNKER_BREAK;
      double bestS = -1.0;
      double secondS = -1.0;

      for (DullingSpawnBrain.Template t : DullingSpawnBrain.Template.values()) {
         double s = score.get(t);
         if (s > bestS) {
            secondS = bestS;
            second = best;
            bestS = s;
            best = t;
         } else if (s > secondS) {
            secondS = s;
            second = t;
         }
      }

      if (bestS < 0.15) {
         best = tier >= 2 ? DullingSpawnBrain.Template.ARTILLERY_LINE : DullingSpawnBrain.Template.SWARM_CONTROL;
         second = DullingSpawnBrain.Template.CHASE_NET;
         bestS = 0.35;
         secondS = 0.2;
      }

      DullingSpawnBrain.Template chosen = best;
      if (secondS > 0.0) {
         double total = bestS + secondS;
         double r = rand.nextDouble() * total;
         chosen = r < bestS ? best : second;
      }

      DullingSpawnBrain.TemplateChoice out = new DullingSpawnBrain.TemplateChoice();
      out.template = chosen;
      out.wantCommander = wantsCommander;
      out.scenarioKey = scenarioKey;
      return out;
   }

   private static List<DullingSpawnBrain.SpawnRequest> buildRequestsFromTemplate(
      ServerLevel level,
      int tier,
      DullingSpawnBrain.ChunkSnap snap,
      DullingSpawnBrain.ChunkState st,
      DullingSpawnBrain.Candidate target,
      DullingSpawnBrain.TemplateChoice choice,
      DullingSpawnBrain.WaveBudget budget
   ) {
      RandomSource rand = level.getRandom();
      boolean isPlayer = target.entity instanceof Player;
      boolean tinyTarget = !isPlayer && budget.targetPoints <= 12.0;
      int count;
      if (isPlayer) {
         count = 2 + (int)(budget.targetPoints / 32.0) + (int)(target.swarmLocalScore * 1.25);
         if (target.entity instanceof Player p) {
            int ag = snap.getPlayerAggro(p.getUUID());
            if (ag >= 2) {
               count--;
            }
         }

         count = Mth.clamp(count, 2, 7);
      } else {
         count = 1 + (int)(budget.targetPoints / 18.0);
         count += (int)(target.tankScore * 0.75);
         count += (int)(target.dpsScore * 0.35);
         if (budget.targetPoints >= 45.0) {
            count++;
         }

         if (budget.targetPoints >= 85.0) {
            count++;
         }

         count = Mth.clamp(count, 1, 12);
      }

      count = Math.min(count, computeBudgetCountCap(budget));
      int wantAnchors = count >= (isPlayer ? 4 : 5) ? 1 : 0;
      int maxSupports = tier >= 2 ? (isPlayer ? 1 : 2) : 0;
      int maxSiege = 1;
      int maxCommanders = choice.wantCommander ? 1 : 0;
      if (tinyTarget) {
         wantAnchors = 0;
         maxSupports = 0;
         maxSiege = 0;
         maxCommanders = 0;
      }

      if (snap.dullCount >= 10) {
         maxSupports = 0;
         maxSiege = 0;
      }

      if (st.persecutedHeat >= 3.0F) {
         maxSupports = 0;
      }

      boolean alreadyTanky = snap.dullAttackCount("tank") >= 2;
      boolean alreadyArty = snap.dullAttackCount("artillery") >= 2;
      boolean alreadyController = snap.dullAttackCount("controller") >= 2;
      boolean alreadyHasSiege = snap.dullUtilCount("siege") > 0;
      List<DullingSpawnBrain.SpawnRequest> reqs = new ArrayList<>();
      if (wantAnchors > 0 && snap.dullUtilCount("anchor") == 0) {
         reqs.add(new DullingSpawnBrain.SpawnRequest(null, "anchor", 1));
      }

      if (wantAnchors > 0 && !alreadyTanky) {
         reqs.add(new DullingSpawnBrain.SpawnRequest("tank", null, 1));
      }

      if (maxCommanders > 0 && !choice.disallowCommander) {
         reqs.add(new DullingSpawnBrain.SpawnRequest(null, "commander", 1));
      }

      switch (choice.template) {
         case SWARM_CONTROL:
            reqs.add(new DullingSpawnBrain.SpawnRequest(null, "oppressor", 1));
            if (tier >= 1 && snap.dullUtilCount("progenitor") == 0) {
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "progenitor", 1));
            }

            if (tier >= 1 && !alreadyTanky && rand.nextFloat() < 0.35F) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("bruiser", null, 1));
            }
            break;
         case BUNKER_BREAK:
            if (tier >= 1 && maxSiege > 0 && !alreadyHasSiege) {
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "siege", 1));
            }

            if (tier >= 2 && !alreadyArty) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("artillery", null, 1));
            } else if (!alreadyController) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("controller", null, 1));
            }

            if (!alreadyTanky) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("tank", null, 1));
            }
            break;
         case CHASE_NET:
            if (snap.dullUtilCount("interceptor") < 2) {
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "interceptor", 1));
            }

            reqs.add(new DullingSpawnBrain.SpawnRequest(null, "fodder", 1));
            if (target.escapeScore >= 1.0 && tier >= 1 && snap.dullUtilCount("interceptor") < 2) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("controller", null, 1));
            }
            break;
         case EXECUTE_DUEL:
            if (tier >= 1) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("assassin", null, 1));
            } else {
               reqs.add(new DullingSpawnBrain.SpawnRequest("bruiser", null, 1));
            }

            if (tier >= 1 && snap.dullUtilCount("sabotage") == 0) {
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "sabotage", 1));
            }

            reqs.add(new DullingSpawnBrain.SpawnRequest(null, "oppressor", 1));
            break;
         case BUFF_PURGE:
            if (snap.dullUtilCount("sabotage") < 2) {
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "sabotage", 1));
            }

            if (tier >= 1) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("assassin", null, 1));
            } else {
               reqs.add(new DullingSpawnBrain.SpawnRequest("controller", null, 1));
            }
            break;
         case HOLD_GROUND:
            if (!alreadyTanky) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("tank", null, 1));
            }

            if (tier >= 2 && maxSupports > 0 && snap.dullUtilCount("support") == 0) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("passive", "support", 1));
            }

            reqs.add(new DullingSpawnBrain.SpawnRequest(null, "oppressor", 1));
            if (tier >= 2 && !alreadyArty) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("artillery", null, 1));
            } else {
               reqs.add(new DullingSpawnBrain.SpawnRequest("bruiser", null, 1));
            }
            break;
         case PROGENITOR_FARM:
            if (tier >= 1 && snap.dullUtilCount("progenitor") == 0) {
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "progenitor", 1));
            }

            reqs.add(new DullingSpawnBrain.SpawnRequest(null, "oppressor", 1));
            reqs.add(new DullingSpawnBrain.SpawnRequest(null, "fodder", 1));
            break;
         case ARTILLERY_LINE:
            if (!alreadyArty) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("artillery", null, 1));
            }

            if (tier >= 2 && snap.dullUtilCount("anchor") == 0 && !alreadyTanky) {
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "anchor", 1));
            }

            if (!alreadyTanky) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("tank", null, 1));
            }
            break;
         case DISRUPT_CHAOS:
            if (snap.dullUtilCount("sabotage") == 0) {
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "sabotage", 1));
            }

            if (tier >= 1 && maxSiege > 0 && !alreadyHasSiege) {
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "siege", 1));
            }

            reqs.add(new DullingSpawnBrain.SpawnRequest(null, "support", 1));
            reqs.add(new DullingSpawnBrain.SpawnRequest("assassin", null, 1));
      }

      if (tinyTarget) {
         reqs.removeIf(
            rx -> "commander".equals(rx.utilClass) || "support".equals(rx.utilClass) || "anchor".equals(rx.utilClass) || "siege".equals(rx.utilClass)
         );
      }

      while (countRequests(reqs) < count) {
         if (tier >= 1
            && (double)target.buffRelianceScore >= 0.7
            && rand.nextFloat() < 0.25F
            && countUtil(reqs, "sabotage") < 2
            && snap.dullUtilCount("sabotage") < 2) {
            reqs.add(new DullingSpawnBrain.SpawnRequest(null, "sabotage", 1));
         } else if (target.escapeScore >= 1.0 && rand.nextFloat() < 0.25F && countUtil(reqs, "interceptor") < 2 && snap.dullUtilCount("interceptor") < 2) {
            reqs.add(new DullingSpawnBrain.SpawnRequest(null, "interceptor", 1));
         } else if (tier >= 1 && target.entrenchScore >= 0.9 && rand.nextFloat() < 0.2F && !hasUtil(reqs, "siege") && snap.dullUtilCount("siege") == 0) {
            reqs.add(new DullingSpawnBrain.SpawnRequest(null, "siege", 1));
         } else if (target.swarmLocalScore >= 0.9 && tier >= 1 && rand.nextFloat() < 0.35F) {
            if (snap.countNonFodderCandidates() == 0 && rand.nextFloat() < 0.35F) {
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "progenitor", 1));
            } else {
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "fodder", 1));
            }
         } else if (tinyTarget) {
            reqs.add(new DullingSpawnBrain.SpawnRequest(null, "fodder", 1));
         } else {
            float r = rand.nextFloat();
            if (!isPlayer && tier >= 2 && r < 0.3F && snap.dullAttackCount("artillery") < 3) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("artillery", null, 1));
            } else if (tier >= 1 && r < 0.55F) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("bruiser", null, 1));
            } else if (tier >= 1 && r < 0.72F && snap.dullAttackCount("tank") < 3) {
               reqs.add(new DullingSpawnBrain.SpawnRequest("tank", null, 1));
            } else {
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "fodder", 1));
            }
         }
      }

      if (hasUtil(reqs, "support") && !hasAttack(reqs, "tank") && !hasUtil(reqs, "anchor")) {
         reqs.add(0, new DullingSpawnBrain.SpawnRequest(null, "anchor", 1));
         reqs.add(0, new DullingSpawnBrain.SpawnRequest("tank", null, 1));
      }

      if (hasAttack(reqs, "passive") && countRequests(reqs) < 3) {
         reqs.add(new DullingSpawnBrain.SpawnRequest("tank", null, 1));
         reqs.add(new DullingSpawnBrain.SpawnRequest(null, "fodder", 1));
      }

      trimUtil(reqs, "anchor", 1);
      trimUtil(reqs, "commander", 1);
      return reqs;
   }

   private static int countRequests(List<DullingSpawnBrain.SpawnRequest> reqs) {
      int n = 0;

      for (DullingSpawnBrain.SpawnRequest r : reqs) {
         n += r.count;
      }

      return n;
   }

   private static boolean hasUtil(List<DullingSpawnBrain.SpawnRequest> reqs, String util) {
      for (DullingSpawnBrain.SpawnRequest r : reqs) {
         if (util.equals(r.utilClass)) {
            return true;
         }
      }

      return false;
   }

   private static boolean hasAttack(List<DullingSpawnBrain.SpawnRequest> reqs, String atk) {
      for (DullingSpawnBrain.SpawnRequest r : reqs) {
         if (atk.equals(r.attackClass)) {
            return true;
         }
      }

      return false;
   }

   private static int countUtil(List<DullingSpawnBrain.SpawnRequest> reqs, String util) {
      int n = 0;

      for (DullingSpawnBrain.SpawnRequest r : reqs) {
         if (util.equals(r.utilClass)) {
            n += r.count;
         }
      }

      return n;
   }

   private static void trimUtil(List<DullingSpawnBrain.SpawnRequest> reqs, String util, int maxCount) {
      int have = 0;

      for (int i = reqs.size() - 1; i >= 0; i--) {
         DullingSpawnBrain.SpawnRequest r = reqs.get(i);
         if (util.equals(r.utilClass)) {
            for (int k = 0; k < r.count; k++) {
               if (++have > maxCount) {
                  reqs.remove(i);
                  break;
               }
            }
         }
      }
   }

   private static List<EntityType<? extends Mob>> resolveRequestsToTypes(
      ServerLevel level, int maxTier, DullingSpawnBrain.ChunkState st, List<DullingSpawnBrain.SpawnRequest> reqs, DullingSpawnBrain.WaveBudget budget
   ) {
      RandomSource rand = level.getRandom();
      List<EntityType<? extends Mob>> out = new ArrayList<>();
      List<EntityType<? extends Mob>> poolTypes = new ArrayList<>();
      List<Integer> poolWeights = new ArrayList<>();
      DullingMobSpawnHandler.fillLandEventPool(level, maxTier, true, poolTypes, poolWeights);
      double totalPoints = 0.0;
      int minUnits = budget.playerTarget ? 2 : 1;

      for (DullingSpawnBrain.SpawnRequest r : reqs) {
         for (int n = 0; n < r.count; n++) {
            double remainingDesired = Math.max(0.0, budget.desiredPoints - totalPoints);
            double remainingHardCap = budget.hardCapPoints - totalPoints;
            if (remainingHardCap <= 0.001) {
               break;
            }

            EntityType<? extends Mob> pick = pickWeightedByClassesWithHeatBudgeted(
               poolTypes, poolWeights, rand, st, r.attackClass, r.utilClass, remainingDesired, remainingHardCap
            );
            if (pick == null) {
               pick = pickWeightedByClassesWithHeatBudgeted(poolTypes, poolWeights, rand, st, r.attackClass, null, remainingDesired, remainingHardCap);
            }

            if (pick == null) {
               pick = pickWeightedByClassesWithHeatBudgeted(poolTypes, poolWeights, rand, st, null, r.utilClass, remainingDesired, remainingHardCap);
            }

            if (pick == null) {
               pick = pickWeightedByClassesWithHeatBudgeted(poolTypes, poolWeights, rand, st, "grunt", "fodder", remainingDesired, remainingHardCap);
            }

            if (pick != null) {
               double pts = estimateTypeThreatPoints(pick);
               if (!(pts > remainingHardCap + 0.001)) {
                  out.add(pick);
                  totalPoints += pts;
                  if (totalPoints >= budget.desiredPoints && out.size() >= minUnits) {
                     break;
                  }
               }
            }
         }

         if (totalPoints >= budget.desiredPoints && out.size() >= minUnits) {
            break;
         }
      }

      while (out.size() < minUnits) {
         double remainingDesiredx = Math.max(0.0, budget.desiredPoints - totalPoints);
         double remainingHardCapx = budget.hardCapPoints - totalPoints;
         if (remainingHardCapx <= 0.001) {
            break;
         }

         EntityType<? extends Mob> fallback = pickWeightedByClassesWithHeatBudgeted(
            poolTypes, poolWeights, rand, st, "grunt", "fodder", remainingDesiredx, remainingHardCapx
         );
         if (fallback == null) {
            break;
         }

         double pts = estimateTypeThreatPoints(fallback);
         if (pts > remainingHardCapx + 0.001) {
            break;
         }

         out.add(fallback);
         totalPoints += pts;
      }

      trimWaveToBudget(out, budget.hardCapPoints);
      return out;
   }

   private static EntityType<? extends Mob> pickWeightedByClassesWithHeatBudgeted(
      List<EntityType<? extends Mob>> types,
      List<Integer> weights,
      RandomSource rand,
      DullingSpawnBrain.ChunkState st,
      String attackClass,
      String utilClass,
      double remainingDesiredPoints,
      double remainingHardCapPoints
   ) {
      double total = 0.0;
      EntityType<? extends Mob> lightestMatch = null;
      double lightestMatchPoints = Double.MAX_VALUE;

      for (int i = 0; i < types.size(); i++) {
         EntityType<? extends Mob> t = types.get(i);
         if ((attackClass == null || attackClass.equals(getClassInfo(t).attackClass)) && (utilClass == null || utilClass.equals(getClassInfo(t).utilClass))) {
            double pts = estimateTypeThreatPoints(t);
            if (pts < lightestMatchPoints) {
               lightestMatch = t;
               lightestMatchPoints = pts;
            }

            if (!(pts > remainingHardCapPoints + 0.001)) {
               double w = (double)Math.max(0, weights.get(i));
               w *= st.attackHeatPenaltyForType(t);
               w *= st.utilHeatPenaltyForType(t);
               if (remainingDesiredPoints > 0.0) {
                  if (pts > remainingDesiredPoints) {
                     w *= 1.0 / (1.0 + (pts - remainingDesiredPoints) * 0.15);
                  } else {
                     w *= 1.0 + Math.min(0.3, (remainingDesiredPoints - pts) * 0.01);
                  }
               }

               if (w > 0.0) {
                  total += w;
               }
            }
         }
      }

      if (!(total <= 0.0)) {
         double roll = rand.nextDouble() * total;

         for (int ix = 0; ix < types.size(); ix++) {
            EntityType<? extends Mob> t = types.get(ix);
            if ((attackClass == null || attackClass.equals(getClassInfo(t).attackClass)) && (utilClass == null || utilClass.equals(getClassInfo(t).utilClass))) {
               double ptsx = estimateTypeThreatPoints(t);
               if (!(ptsx > remainingHardCapPoints + 0.001)) {
                  double wx = (double)Math.max(0, weights.get(ix));
                  wx *= st.attackHeatPenaltyForType(t);
                  wx *= st.utilHeatPenaltyForType(t);
                  if (remainingDesiredPoints > 0.0) {
                     if (ptsx > remainingDesiredPoints) {
                        wx *= 1.0 / (1.0 + (ptsx - remainingDesiredPoints) * 0.15);
                     } else {
                        wx *= 1.0 + Math.min(0.3, (remainingDesiredPoints - ptsx) * 0.01);
                     }
                  }

                  roll -= wx;
                  if (roll < 0.0) {
                     return t;
                  }
               }
            }
         }

         return null;
      } else {
         return lightestMatch != null && lightestMatchPoints <= remainingHardCapPoints + 0.001 ? lightestMatch : null;
      }
   }

   private static EntityType<? extends Mob> pickWeightedByClassesWithHeat(
      List<EntityType<? extends Mob>> types, List<Integer> weights, RandomSource rand, DullingSpawnBrain.ChunkState st, String attackClass, String utilClass
   ) {
      double total = 0.0;

      for (int i = 0; i < types.size(); i++) {
         EntityType<? extends Mob> t = types.get(i);
         if ((attackClass == null || attackClass.equals(getClassInfo(t).attackClass)) && (utilClass == null || utilClass.equals(getClassInfo(t).utilClass))) {
            double w = (double)Math.max(0, weights.get(i));
            w *= st.attackHeatPenaltyForType(t);
            w *= st.utilHeatPenaltyForType(t);
            if (w > 0.0) {
               total += w;
            }
         }
      }

      if (total <= 0.0) {
         return null;
      } else {
         double roll = rand.nextDouble() * total;

         for (int ix = 0; ix < types.size(); ix++) {
            EntityType<? extends Mob> t = types.get(ix);
            if ((attackClass == null || attackClass.equals(getClassInfo(t).attackClass)) && (utilClass == null || utilClass.equals(getClassInfo(t).utilClass))) {
               double w = (double)Math.max(0, weights.get(ix));
               w *= st.attackHeatPenaltyForType(t);
               w *= st.utilHeatPenaltyForType(t);
               roll -= w;
               if (roll < 0.0) {
                  return t;
               }
            }
         }

         return null;
      }
   }

   private static DullingSpawnBrain.ClassInfo getClassInfo(EntityType<?> t) {
      DullingSpawnBrain.ClassInfo ci = classInfoCache.get(t);
      if (ci != null) {
         return ci;
      } else {
         String a = DullingSpawnClassTags.getAttackClass(t);
         String u = DullingSpawnClassTags.getUtilClass(t);
         ci = new DullingSpawnBrain.ClassInfo(a, u);
         classInfoCache.put(t, ci);
         return ci;
      }
   }

   private static int computeHarmfulScore(LivingEntity e) {
      int score = 0;

      for (MobEffectInstance inst : e.getActiveEffects()) {
         if (inst.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
            score++;
            if (inst.getAmplifier() >= 1) {
               score++;
            }
         }
      }

      return score;
   }

   private static boolean isAirborneThreat(LivingEntity e) {
      if (e == null) {
         return false;
      } else if (e.onGround()) {
         return false;
      } else {
         return e.isInWater() ? false : !e.isPassenger();
      }
   }

   private static boolean isLikelyHealer(LivingEntity e, DullingSpawnBrain.EntityTrack t) {
      if (e == null) {
         return false;
      } else {
         boolean tagHealer = DullingSpawnCapabilityTags.has(e.getType(), "healer");
         boolean recentHealing = t != null && t.healingRecent >= 2.5F;
         boolean buffHeavy = computeBuffScore(e) >= 2;
         return tagHealer || recentHealing || buffHeavy;
      }
   }

   private static DullingSpawnBrain.CapabilityInfo getCapabilityInfo(EntityType<?> t) {
      DullingSpawnBrain.CapabilityInfo ci = capabilityCache.get(t);
      if (ci != null) {
         return ci;
      } else {
         ci = new DullingSpawnBrain.CapabilityInfo();
         DullingSpawnBrain.ClassInfo base = getClassInfo(t);
         if ("grunt".equals(base.attackClass)) {
            ci.swarm += 0.9;
         }

         if ("bruiser".equals(base.attackClass)) {
            ci.tank += 0.9;
         }

         if ("tank".equals(base.attackClass)) {
            ci.tank++;
            ci.anchor += 0.4;
         }

         if ("artillery".equals(base.attackClass)) {
            ci.artillery++;
            ci.antiAir += 0.8;
         }

         if ("controller".equals(base.attackClass)) {
            ci.controller++;
            ci.interceptor += 0.4;
         }

         if ("assassin".equals(base.attackClass)) {
            ci.assassin++;
            ci.sabotage += 0.4;
         }

         if ("passive".equals(base.attackClass)) {
            ci.support += 0.9;
         }

         if ("fodder".equals(base.utilClass)) {
            ci.swarm++;
         }

         if ("support".equals(base.utilClass)) {
            ci.support++;
         }

         if ("sabotage".equals(base.utilClass)) {
            ci.sabotage++;
         }

         if ("interceptor".equals(base.utilClass)) {
            ci.interceptor++;
            ci.antiAir += 0.5;
         }

         if ("siege".equals(base.utilClass)) {
            ci.siege++;
            ci.artillery += 0.3;
         }

         if ("anchor".equals(base.utilClass)) {
            ci.anchor++;
            ci.tank += 0.4;
         }

         if ("progenitor".equals(base.utilClass)) {
            ci.progenitor++;
         }

         if ("commander".equals(base.utilClass)) {
            ci.commander++;
         }

         if (DullingSpawnCapabilityTags.has(t, "anti_air")) {
            ci.antiAir++;
         }

         if (DullingSpawnCapabilityTags.has(t, "healer")) {
            ci.support++;
         }

         if (DullingSpawnCapabilityTags.has(t, "cleanser")) {
            ci.support++;
         }

         if (DullingSpawnCapabilityTags.has(t, "flying")) {
            ci.interceptor += 0.5;
            ci.antiAir += 0.5;
         }

         if (DullingSpawnCapabilityTags.has(t, "stationary")) {
            ci.anchor += 0.8;
            ci.artillery += 0.4;
            ci.mobilityPenalty += 0.8;
         }

         if (DullingSpawnCapabilityTags.has(t, "block_breaking")) {
            ci.siege++;
         }

         if (DullingSpawnCapabilityTags.has(t, "long_range")) {
            ci.artillery++;
         }

         if (DullingSpawnCapabilityTags.has(t, "anti_heal")) {
            ci.sabotage += 0.8;
         }

         capabilityCache.put(t, ci);
         return ci;
      }
   }

   private static DullingSpawnBrain.ResponseDemand analyzeResponseDemand(
      ServerLevel level, int tier, DullingSpawnBrain.ChunkSnap snap, DullingSpawnBrain.ChunkState st, DullingSpawnBrain.Candidate target
   ) {
      DullingSpawnBrain.ResponseDemand d = new DullingSpawnBrain.ResponseDemand();
      boolean playerTarget = target.entity instanceof Player;
      double planningPoints = getSpawnPlanningCombatPoints(target);
      double planningThreat = getSpawnPlanningThreat(target);
      boolean tinyTarget = !playerTarget && target.combatPoints <= 12.0;
      if (snap.enemyFodderCount >= 5 && snap.totalNonPlayerThreatPoints < 120.0) {
         d.progenitor += 2.6;
         d.swarm++;
         d.controller += 0.4;
      }

      if (snap.healerLikeEnemyCount > 0 || snap.enemyHealingPressure >= 4.0 || target.buffRelianceScore >= 0.7F) {
         d.sabotage += 2.2;
         d.assassin += 0.7;
         d.controller += 0.4;
      }

      if (snap.dullDebuffedCount >= 3 || snap.dullDebuffPressure >= 5.0) {
         d.support += 2.0;
         d.anchor += 0.3;
      }

      if (target.airborne || snap.airborneEnemyCount > 0) {
         d.antiAir += 2.4;
         d.artillery += 2.0;
         d.interceptor += 0.8;
         d.tank -= 0.9;
         d.swarm -= 0.8;
      }

      if (target.escapeScore >= 0.95) {
         d.interceptor++;
         d.controller += 0.6;
      }

      if (target.entrenchScore >= 0.9 || target.terrainBlockScore >= 0.66F) {
         d.siege++;
         d.artillery++;
      }

      if (!playerTarget && target.tankScore >= 1.0 || planningPoints >= 70.0) {
         d.artillery += 0.9;
         d.assassin += 0.8;
         d.tank += 0.5;
      }

      if (!playerTarget && target.threat >= 900.0 || playerTarget && planningThreat >= 780.0) {
         d.commander += 0.9;
         d.artillery += 0.6;
         d.support += 0.3;
      }

      if (snap.enemyCount >= 8) {
         d.swarm++;
         d.controller++;
      }

      if (tier >= 3 && (st.persecutedHeat >= 3.0F || snap.countNonFodderCandidates() >= 2)) {
         d.commander++;
      }

      if (tinyTarget) {
         d.progenitor++;
         d.swarm += 0.6;
         d.commander = 0.0;
         d.support *= 0.5;
         d.tank *= 0.35;
         d.artillery *= 0.45;
         d.siege *= 0.4;
      }

      int scenarioKey = computeScenarioKeyFromSignals(tier, snap, target);
      applyLearningBias(d, scenarioKey);
      d.clampNonNegative();
      return d;
   }

   private static int computeScenarioKeyFromSignals(int tier, DullingSpawnBrain.ChunkSnap snap, DullingSpawnBrain.Candidate target) {
      double highThreat = Mth.clamp(getSpawnPlanningThreat(target) / 800.0, 0.0, 1.8);
      double swarm = target.swarmLocalScore;
      double entrench = target.entrenchScore;
      double escape = target.escapeScore;
      double buffs = (double)target.buffRelianceScore;
      double dps = target.dpsScore;
      double enclosed = (double)target.terrainBlockScore;
      return DullingTacticsDirector.computeScenarioKey(target.entity instanceof Player, tier, highThreat, swarm, entrench, escape, buffs, dps, enclosed);
   }

   private static void applyLearningBias(DullingSpawnBrain.ResponseDemand d, int scenarioKey) {
      d.swarm = d.swarm + 0.45 * DullingTacticsDirector.getUcbBonus(scenarioKey, DullingSpawnBrain.Template.SWARM_CONTROL.name());
      d.siege = d.siege + 0.45 * DullingTacticsDirector.getUcbBonus(scenarioKey, DullingSpawnBrain.Template.BUNKER_BREAK.name());
      d.interceptor = d.interceptor + 0.45 * DullingTacticsDirector.getUcbBonus(scenarioKey, DullingSpawnBrain.Template.CHASE_NET.name());
      d.assassin = d.assassin + 0.45 * DullingTacticsDirector.getUcbBonus(scenarioKey, DullingSpawnBrain.Template.EXECUTE_DUEL.name());
      d.sabotage = d.sabotage + 0.45 * DullingTacticsDirector.getUcbBonus(scenarioKey, DullingSpawnBrain.Template.BUFF_PURGE.name());
      d.support = d.support + 0.45 * DullingTacticsDirector.getUcbBonus(scenarioKey, DullingSpawnBrain.Template.HOLD_GROUND.name());
      d.progenitor = d.progenitor + 0.45 * DullingTacticsDirector.getUcbBonus(scenarioKey, DullingSpawnBrain.Template.PROGENITOR_FARM.name());
      d.artillery = d.artillery + 0.45 * DullingTacticsDirector.getUcbBonus(scenarioKey, DullingSpawnBrain.Template.ARTILLERY_LINE.name());
      d.controller = d.controller + 0.45 * DullingTacticsDirector.getUcbBonus(scenarioKey, DullingSpawnBrain.Template.DISRUPT_CHAOS.name());
   }

   private static String computeTargetProfileKeyForDirector(int tier, DullingSpawnBrain.ChunkSnap snap, DullingSpawnBrain.Candidate target) {
      boolean playerTarget = target.entity instanceof Player;
      DullingSpawnBrain.EntityTrack tt = track.get(target.entity.getUUID());
      boolean healerLike = isLikelyHealer(target.entity, tt) || target.buffRelianceScore >= 0.7F;
      boolean entrenched = target.entrenchScore >= 0.9 || target.terrainBlockScore >= 0.66F;
      boolean escapey = target.escapeScore >= 0.95;
      boolean buffed = target.buffRelianceScore >= 0.7F;
      boolean swarmy = target.swarmLocalScore >= 0.9 || !(target.entity instanceof Player) && target.combatPoints <= 12.0;
      return DullingTacticsDirector.computeTargetProfileKey(
         target.entity.getType(), playerTarget, tier, getSpawnPlanningCombatPoints(target), target.airborne, healerLike, entrenched, escapey, buffed, swarmy
      );
   }

   private static void applyDirectorAxisBiases(DullingSpawnBrain.ResponseDemand d, String targetProfileKey) {
      if (d != null && targetProfileKey != null) {
         d.swarm = d.swarm + DullingTacticsDirector.getAxisBias(targetProfileKey, "swarm");
         d.progenitor = d.progenitor + DullingTacticsDirector.getAxisBias(targetProfileKey, "progenitor");
         d.sabotage = d.sabotage + DullingTacticsDirector.getAxisBias(targetProfileKey, "sabotage");
         d.support = d.support + DullingTacticsDirector.getAxisBias(targetProfileKey, "support");
         d.antiAir = d.antiAir + DullingTacticsDirector.getAxisBias(targetProfileKey, "anti_air");
         d.artillery = d.artillery + DullingTacticsDirector.getAxisBias(targetProfileKey, "artillery");
         d.interceptor = d.interceptor + DullingTacticsDirector.getAxisBias(targetProfileKey, "interceptor");
         d.siege = d.siege + DullingTacticsDirector.getAxisBias(targetProfileKey, "siege");
         d.tank = d.tank + DullingTacticsDirector.getAxisBias(targetProfileKey, "tank");
         d.anchor = d.anchor + DullingTacticsDirector.getAxisBias(targetProfileKey, "anchor");
         d.assassin = d.assassin + DullingTacticsDirector.getAxisBias(targetProfileKey, "assassin");
         d.controller = d.controller + DullingTacticsDirector.getAxisBias(targetProfileKey, "controller");
         d.commander = d.commander + DullingTacticsDirector.getAxisBias(targetProfileKey, "commander");
         d.clampNonNegative();
      }
   }

   private static void incUsedAxis(Map<String, Integer> out, String axis) {
      if (out != null && axis != null) {
         out.put(axis, out.getOrDefault(axis, 0) + 1);
      }
   }

   private static Map<String, Integer> buildUsedAxesCount(List<EntityType<? extends Mob>> types) {
      Map<String, Integer> out = new HashMap<>();
      if (types != null && !types.isEmpty()) {
         for (EntityType<? extends Mob> t : types) {
            DullingSpawnBrain.CapabilityInfo ci = getCapabilityInfo(t);
            if (ci.swarm >= 1.0) {
               incUsedAxis(out, "swarm");
            }

            if (ci.progenitor >= 1.2) {
               incUsedAxis(out, "progenitor");
            }

            if (ci.sabotage >= 1.2) {
               incUsedAxis(out, "sabotage");
            }

            if (ci.support >= 1.2) {
               incUsedAxis(out, "support");
            }

            if (ci.antiAir >= 1.2) {
               incUsedAxis(out, "anti_air");
            }

            if (ci.artillery >= 1.2) {
               incUsedAxis(out, "artillery");
            }

            if (ci.interceptor >= 1.2) {
               incUsedAxis(out, "interceptor");
            }

            if (ci.siege >= 1.2) {
               incUsedAxis(out, "siege");
            }

            if (ci.tank >= 1.2) {
               incUsedAxis(out, "tank");
            }

            if (ci.anchor >= 1.2) {
               incUsedAxis(out, "anchor");
            }

            if (ci.assassin >= 1.2) {
               incUsedAxis(out, "assassin");
            }

            if (ci.controller >= 1.2) {
               incUsedAxis(out, "controller");
            }

            if (ci.commander >= 1.2) {
               incUsedAxis(out, "commander");
            }
         }

         for (Entry<String, Integer> e : out.entrySet()) {
            e.setValue(Math.min(3, e.getValue()));
         }

         return out;
      } else {
         return out;
      }
   }

   private static DullingSpawnBrain.Template mapDemandToMemoryTemplate(DullingSpawnBrain.ResponseDemand d) {
      double best = d.swarm;
      DullingSpawnBrain.Template out = DullingSpawnBrain.Template.SWARM_CONTROL;
      if (d.siege > best) {
         best = d.siege;
         out = DullingSpawnBrain.Template.BUNKER_BREAK;
      }

      if (d.interceptor > best) {
         best = d.interceptor;
         out = DullingSpawnBrain.Template.CHASE_NET;
      }

      if (d.assassin > best) {
         best = d.assassin;
         out = DullingSpawnBrain.Template.EXECUTE_DUEL;
      }

      if (d.sabotage > best) {
         best = d.sabotage;
         out = DullingSpawnBrain.Template.BUFF_PURGE;
      }

      if (d.support > best) {
         best = d.support;
         out = DullingSpawnBrain.Template.HOLD_GROUND;
      }

      if (d.progenitor > best) {
         best = d.progenitor;
         out = DullingSpawnBrain.Template.PROGENITOR_FARM;
      }

      if (d.artillery > best || d.antiAir > best) {
         best = Math.max(d.artillery, d.antiAir);
         out = DullingSpawnBrain.Template.ARTILLERY_LINE;
      }

      if (d.controller > best) {
         out = DullingSpawnBrain.Template.DISRUPT_CHAOS;
      }

      return out;
   }

   private static int computeAdaptiveRequestCount(
      DullingSpawnBrain.ChunkSnap snap, DullingSpawnBrain.Candidate target, DullingSpawnBrain.WaveBudget budget, DullingSpawnBrain.ResponseDemand d
   ) {
      int count = computeBudgetCountCap(budget);
      if (!(target.entity instanceof Player) && snap.enemyFodderCount >= 6) {
         count = Math.max(count, 3);
      }

      if (d.antiAir >= 1.5 || d.artillery >= 1.5) {
         count = Math.max(count, 2);
      }

      if (d.sabotage >= 1.5 || d.support >= 1.5) {
         count = Math.max(count, 3);
      }

      return Mth.clamp(count, budget.playerTarget ? 2 : 1, budget.playerTarget ? 7 : 12);
   }

   private static List<DullingSpawnBrain.SpawnRequest> buildRequestsFromDemand(
      ServerLevel level,
      int tier,
      DullingSpawnBrain.ChunkSnap snap,
      DullingSpawnBrain.ChunkState st,
      DullingSpawnBrain.Candidate target,
      DullingSpawnBrain.ResponseDemand demand,
      DullingSpawnBrain.WaveBudget budget,
      boolean commanderAllowed
   ) {
      List<DullingSpawnBrain.SpawnRequest> reqs = new ArrayList<>();
      boolean tinyTarget = !(target.entity instanceof Player) && budget.targetPoints <= 12.0;
      int countCap = computeAdaptiveRequestCount(snap, target, budget, demand);
      if (commanderAllowed && tier >= 3 && demand.commander >= 1.2 && !tinyTarget) {
         reqs.add(new DullingSpawnBrain.SpawnRequest(null, "commander", 1));
      }

      if (demand.anchor >= 1.2 && !tinyTarget && snap.dullUtilCount("anchor") == 0) {
         reqs.add(new DullingSpawnBrain.SpawnRequest(null, "anchor", 1));
      }

      if ((demand.antiAir >= 1.4 || demand.artillery >= 1.4) && !hasAttack(reqs, "artillery")) {
         reqs.add(new DullingSpawnBrain.SpawnRequest("artillery", null, 1));
      }

      if (demand.sabotage >= 1.3 && !hasUtil(reqs, "sabotage")) {
         reqs.add(new DullingSpawnBrain.SpawnRequest(null, "sabotage", 1));
      }

      if (tier >= 2 && demand.support >= 1.2 && !hasUtil(reqs, "support") && !tinyTarget) {
         reqs.add(new DullingSpawnBrain.SpawnRequest("passive", "support", 1));
      }

      if (demand.progenitor >= 1.5 && !hasUtil(reqs, "progenitor")) {
         reqs.add(new DullingSpawnBrain.SpawnRequest(null, "progenitor", 1));
      }

      if (demand.interceptor >= 1.2 && !hasUtil(reqs, "interceptor")) {
         reqs.add(new DullingSpawnBrain.SpawnRequest(null, "interceptor", 1));
      }

      if (demand.siege >= 1.2 && !hasUtil(reqs, "siege") && !tinyTarget) {
         reqs.add(new DullingSpawnBrain.SpawnRequest(null, "siege", 1));
      }

      if (demand.tank >= 0.8 && !hasAttack(reqs, "tank") && !tinyTarget) {
         reqs.add(new DullingSpawnBrain.SpawnRequest("tank", null, 1));
      }

      if (demand.assassin >= 1.0) {
         reqs.add(new DullingSpawnBrain.SpawnRequest("assassin", null, 1));
      }

      if (demand.controller >= 1.0) {
         reqs.add(new DullingSpawnBrain.SpawnRequest("controller", null, 1));
      }

      while (countRequests(reqs) < countCap) {
         double best = -1.0;
         String axis = null;
         double swarmScore = demand.swarm / (1.0 + (double)countUtil(reqs, "fodder") * 0.7);
         if (swarmScore > best) {
            best = swarmScore;
            axis = "swarm";
         }

         double progScore = demand.progenitor / (1.0 + (double)countUtil(reqs, "progenitor") * 1.2);
         if (progScore > best) {
            best = progScore;
            axis = "progenitor";
         }

         double sabotageScore = demand.sabotage / (1.0 + (double)countUtil(reqs, "sabotage") * 1.0);
         if (sabotageScore > best) {
            best = sabotageScore;
            axis = "sabotage";
         }

         double supportScore = demand.support / (1.0 + (double)countUtil(reqs, "support") * 1.0);
         if (supportScore > best) {
            best = supportScore;
            axis = "support";
         }

         double artilleryScore = Math.max(demand.artillery, demand.antiAir) / (1.0 + (double)countAttack(reqs, "artillery") * 1.0);
         if (artilleryScore > best) {
            best = artilleryScore;
            axis = "artillery";
         }

         double interceptorScore = demand.interceptor / (1.0 + (double)countUtil(reqs, "interceptor") * 1.0);
         if (interceptorScore > best) {
            best = interceptorScore;
            axis = "interceptor";
         }

         double siegeScore = demand.siege / (1.0 + (double)countUtil(reqs, "siege") * 1.0);
         if (siegeScore > best) {
            best = siegeScore;
            axis = "siege";
         }

         double tankScore = demand.tank / (1.0 + (double)countAttack(reqs, "tank") * 1.0);
         if (tankScore > best) {
            best = tankScore;
            axis = "tank";
         }

         double assassinScore = demand.assassin / (1.0 + (double)countAttack(reqs, "assassin") * 0.9);
         if (assassinScore > best) {
            best = assassinScore;
            axis = "assassin";
         }

         double controllerScore = demand.controller / (1.0 + (double)countAttack(reqs, "controller") * 0.9);
         if (controllerScore > best) {
            best = controllerScore;
            axis = "controller";
         }

         if (best < 0.18 || axis == null) {
            break;
         }

         switch (axis) {
            case "swarm":
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "fodder", 1));
               break;
            case "progenitor":
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "progenitor", 1));
               break;
            case "sabotage":
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "sabotage", 1));
               break;
            case "support":
               if (tier >= 2 && !tinyTarget) {
                  reqs.add(new DullingSpawnBrain.SpawnRequest("passive", "support", 1));
                  break;
               }

               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "fodder", 1));
               break;
            case "artillery":
               reqs.add(new DullingSpawnBrain.SpawnRequest("artillery", null, 1));
               break;
            case "interceptor":
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "interceptor", 1));
               break;
            case "siege":
               if (!tinyTarget) {
                  reqs.add(new DullingSpawnBrain.SpawnRequest(null, "siege", 1));
               } else {
                  reqs.add(new DullingSpawnBrain.SpawnRequest(null, "fodder", 1));
               }
               break;
            case "tank":
               reqs.add(new DullingSpawnBrain.SpawnRequest("tank", null, 1));
               break;
            case "assassin":
               reqs.add(new DullingSpawnBrain.SpawnRequest("assassin", null, 1));
               break;
            case "controller":
               reqs.add(new DullingSpawnBrain.SpawnRequest("controller", null, 1));
               break;
            default:
               reqs.add(new DullingSpawnBrain.SpawnRequest(null, "fodder", 1));
         }
      }

      if (hasUtil(reqs, "support") && !hasAttack(reqs, "tank") && !hasUtil(reqs, "anchor")) {
         reqs.add(0, new DullingSpawnBrain.SpawnRequest(null, "anchor", 1));
         reqs.add(0, new DullingSpawnBrain.SpawnRequest("tank", null, 1));
      }

      if ((target.airborne || snap.airborneEnemyCount > 0) && !hasAttack(reqs, "artillery")) {
         reqs.add(0, new DullingSpawnBrain.SpawnRequest("artillery", null, 1));
      }

      if (snap.enemyFodderCount >= 6 && snap.totalNonPlayerThreatPoints < 120.0 && !hasUtil(reqs, "progenitor")) {
         reqs.add(0, new DullingSpawnBrain.SpawnRequest(null, "progenitor", 1));
      }

      trimUtil(reqs, "anchor", 1);
      trimUtil(reqs, "commander", 1);
      trimUtil(reqs, "support", 2);
      return reqs;
   }

   private static int countAttack(List<DullingSpawnBrain.SpawnRequest> reqs, String atk) {
      int n = 0;

      for (DullingSpawnBrain.SpawnRequest r : reqs) {
         if (atk.equals(r.attackClass)) {
            n += r.count;
         }
      }

      return n;
   }

   private static class Candidate {
      final LivingEntity entity;
      final double threat;
      final double combatPoints;
      final int buffScore;
      double speedAttrScore = 0.0;
      double dpsScore = 0.0;
      double tankScore = 0.0;
      double swarmLocalScore = 0.0;
      double displacement5s = 0.0;
      double escapeScore = 0.0;
      double entrenchScore = 0.0;
      float terrainBlockScore = 0.0F;
      float coverScore = 0.0F;
      double nearestDullDist = 9999.0;
      boolean hasLOSNearestDull = true;
      boolean airborne = false;
      boolean inObservedChunk = false;
      boolean inDulledChunk = false;
      float buffRelianceScore = 0.0F;

      Candidate(LivingEntity e, double threat, double combatPoints, int buffScore) {
         this.entity = e;
         this.threat = threat;
         this.combatPoints = combatPoints;
         this.buffScore = buffScore;
      }
   }

   private static class CapabilityInfo {
      double swarm = 0.0;
      double progenitor = 0.0;
      double sabotage = 0.0;
      double support = 0.0;
      double antiAir = 0.0;
      double artillery = 0.0;
      double interceptor = 0.0;
      double siege = 0.0;
      double tank = 0.0;
      double anchor = 0.0;
      double assassin = 0.0;
      double controller = 0.0;
      double commander = 0.0;
      double mobilityPenalty = 0.0;
   }

   private static class ChunkSnap {
      final ChunkPos chunkPos;
      int enemyCount = 0;
      int dullCount = 0;
      int commanderCount = 0;
      int entryEvents = 0;
      int playerCount = 0;
      int observedEnemyCount = 0;
      double totalEnemyThreat = 0.0;
      double totalNonPlayerThreat = 0.0;
      double maxNonPlayerThreat = 0.0;
      double totalEnemyThreatPoints = 0.0;
      double totalNonPlayerThreatPoints = 0.0;
      double maxNonPlayerThreatPoints = 0.0;
      double totalDullThreatPoints = 0.0;
      int enemyFodderCount = 0;
      int airborneEnemyCount = 0;
      int healerLikeEnemyCount = 0;
      double enemyHealingPressure = 0.0;
      int dullDebuffedCount = 0;
      double dullDebuffPressure = 0.0;
      final Map<UUID, Integer> playerAggroCounts = new HashMap<>();
      boolean hasDestroyer = false;
      final List<LivingEntity> destroyerSample = new ArrayList<>();
      final List<LivingEntity> enemySample = new ArrayList<>();
      final List<LivingEntity> dullSample = new ArrayList<>();
      final List<DullingSpawnBrain.Candidate> candidates = new ArrayList<>();
      final Map<String, Integer> dullAttackCounts = new HashMap<>();
      final Map<String, Integer> dullUtilCounts = new HashMap<>();

      ChunkSnap(ChunkPos cp) {
         this.chunkPos = cp;
      }

      void addDullAttack(String a) {
         this.dullAttackCounts.put(a, this.dullAttackCounts.getOrDefault(a, 0) + 1);
      }

      void addDullUtil(String u) {
         this.dullUtilCounts.put(u, this.dullUtilCounts.getOrDefault(u, 0) + 1);
      }

      int dullAttackCount(String a) {
         return this.dullAttackCounts.getOrDefault(a, 0);
      }

      int dullUtilCount(String u) {
         return this.dullUtilCounts.getOrDefault(u, 0);
      }

      boolean isDestroyerDominating(LivingEntity target, int radius) {
         if (!this.hasDestroyer) {
            return false;
         } else {
            double r2 = (double)radius * (double)radius;

            for (LivingEntity d : this.destroyerSample) {
               if (d != null && d.isAlive() && d.distanceToSqr(target) <= r2) {
                  return true;
               }
            }

            return false;
         }
      }

      void addEnemyThreat(LivingEntity e, double threat, double threatPoints) {
         this.totalEnemyThreat += threat;
         this.totalEnemyThreatPoints += threatPoints;
         if (!(e instanceof Player)) {
            this.totalNonPlayerThreat += threat;
            this.totalNonPlayerThreatPoints += threatPoints;
            if (threat > this.maxNonPlayerThreat) {
               this.maxNonPlayerThreat = threat;
            }

            if (threatPoints > this.maxNonPlayerThreatPoints) {
               this.maxNonPlayerThreatPoints = threatPoints;
            }
         }
      }

      void incPlayerAggro(UUID playerId) {
         this.playerAggroCounts.put(playerId, this.playerAggroCounts.getOrDefault(playerId, 0) + 1);
      }

      int getPlayerAggro(UUID playerId) {
         return this.playerAggroCounts.getOrDefault(playerId, 0);
      }

      void addCandidate(DullingSpawnBrain.Candidate c) {
         this.candidates.add(c);
         this.candidates.sort(Comparator.<DullingSpawnBrain.Candidate>comparingDouble(x -> x.threat).reversed());
         if (this.candidates.size() > 10) {
            this.candidates.remove(this.candidates.size() - 1);
         }
      }

      int countNonFodderCandidates() {
         int n = 0;

         for (DullingSpawnBrain.Candidate c : this.candidates) {
            if (!(c.entity instanceof Player) && c.threat >= 250.0) {
               n++;
            }
         }

         return n;
      }

      DullingSpawnBrain.Candidate pickBestCandidatePreferPlayer() {
         if (this.candidates.isEmpty()) {
            return null;
         } else {
            DullingSpawnBrain.Candidate best = this.candidates.get(0);
            if (this.playerCount <= 0) {
               return best;
            } else {
               for (DullingSpawnBrain.Candidate c : this.candidates) {
                  LivingEntity cScore = c.entity;
                  if (cScore instanceof Player) {
                     Player p = (Player)cScore;
                     if (DullingSpawnBrain.isValidCombatPlayer(p) && this.getPlayerAggro(p.getUUID()) < 3) {
                        double cScorex = c.threat * 1.2;
                        double bestScore = best.threat;
                        if (cScorex >= bestScore * 1.05) {
                           return c;
                        }
                     }
                  }
               }

               if (best.entity instanceof Player bp && (!DullingSpawnBrain.isValidCombatPlayer(bp) || this.getPlayerAggro(bp.getUUID()) >= 3)) {
                  for (DullingSpawnBrain.Candidate cx : this.candidates) {
                     if (!(cx.entity instanceof Player)) {
                        return cx;
                     }
                  }
               }

               return best;
            }
         }
      }
   }

   private static class ChunkState {
      int reserve = 0;
      int cooldownTicks = 0;
      float pressure = 0.0F;
      float persecutedHeat = 0.0F;
      long lastActiveTick = 0L;
      int pendingSpawnUnits = 0;
      long pendingSpawnExpireTick = 0L;
      final EnumMap<DullingSpawnBrain.Template, Float> templateHeat = new EnumMap<>(DullingSpawnBrain.Template.class);
      final Map<String, Float> attackHeat = new HashMap<>();
      final Map<String, Float> utilHeat = new HashMap<>();
      DullingSpawnBrain.Template lastTemplate = null;
      long lastTemplateTick = 0L;
      UUID lastTargetUUID = null;
      double lastTargetThreat = 0.0;
      double pendingSpawnThreatPoints = 0.0;
      float lastOutcome = 0.0F;

      void decayHeats() {
         this.persecutedHeat *= 0.75F;

         for (DullingSpawnBrain.Template t : DullingSpawnBrain.Template.values()) {
            float h = this.templateHeat.getOrDefault(t, Float.valueOf(0.0F));
            h *= 0.85F;
            if (h < 0.02F) {
               h = 0.0F;
            }

            this.templateHeat.put(t, h);
         }

         this.decayHeatMap(this.attackHeat, 0.86F);
         this.decayHeatMap(this.utilHeat, 0.86F);
      }

      private void decayHeatMap(Map<String, Float> map, float mul) {
         List<String> rm = new ArrayList<>();

         for (Entry<String, Float> e : map.entrySet()) {
            float v = e.getValue() * mul;
            if (v < 0.02F) {
               rm.add(e.getKey());
            } else {
               e.setValue(v);
            }
         }

         for (String k : rm) {
            map.remove(k);
         }
      }

      void onEventScheduled(DullingSpawnBrain.Template t, List<EntityType<? extends Mob>> spawnedTypes) {
         this.templateHeat.put(t, this.templateHeat.getOrDefault(t, Float.valueOf(0.0F)) + 1.0F);

         for (EntityType<? extends Mob> et : spawnedTypes) {
            DullingSpawnBrain.ClassInfo ci = DullingSpawnBrain.getClassInfo(et);
            if (ci.attackClass != null) {
               this.attackHeat.put(ci.attackClass, this.attackHeat.getOrDefault(ci.attackClass, 0.0F) + 1.0F);
            }

            if (ci.utilClass != null) {
               this.utilHeat.put(ci.utilClass, this.utilHeat.getOrDefault(ci.utilClass, 0.0F) + 1.0F);
            }
         }
      }

      double attackHeatPenaltyForType(EntityType<?> t) {
         String a = DullingSpawnBrain.getClassInfo(t).attackClass;
         if (a == null) {
            return 1.0;
         } else {
            float h = this.attackHeat.getOrDefault(a, 0.0F);
            return 1.0 / (1.0 + (double)h * 0.25);
         }
      }

      double utilHeatPenaltyForType(EntityType<?> t) {
         String u = DullingSpawnBrain.getClassInfo(t).utilClass;
         if (u == null) {
            return 1.0;
         } else {
            float h = this.utilHeat.getOrDefault(u, 0.0F);
            return 1.0 / (1.0 + (double)h * 0.25);
         }
      }

      void tickPending(long nowTick) {
         if (this.pendingSpawnUnits > 0 && nowTick >= this.pendingSpawnExpireTick) {
            this.pendingSpawnUnits = 0;
            this.pendingSpawnThreatPoints = 0.0;
            this.pendingSpawnExpireTick = 0L;
         }
      }

      void registerPendingSpawn(int count, double threatPoints, long nowTick) {
         if (count > 0) {
            this.pendingSpawnUnits += count;
            this.pendingSpawnThreatPoints = this.pendingSpawnThreatPoints + Math.max(0.0, threatPoints);
            this.pendingSpawnExpireTick = Math.max(this.pendingSpawnExpireTick, nowTick + 80L);
         }
      }
   }

   private static class ClassInfo {
      final String attackClass;
      final String utilClass;

      ClassInfo(String a, String u) {
         this.attackClass = a;
         this.utilClass = u;
      }
   }

   private static class EntityTrack {
      long lastSeenTick = 0L;
      boolean lastInDull = false;
      ResourceLocation lastOwnedDimId = null;
      long lastOwnedChunkLong = Long.MIN_VALUE;
      long lastOwnedSeenTick = 0L;
      double lastX = Double.NaN;
      double lastY = Double.NaN;
      double lastZ = Double.NaN;
      double pos5sX = Double.NaN;
      double pos5sY = Double.NaN;
      double pos5sZ = Double.NaN;
      long lastAnchorTick = 0L;
      boolean hadLOSNearestDull = true;
      float losBreaksRecent = 0.0F;
      float damageDealtRecent = 0.0F;
      float damageTakenRecent = 0.0F;
      float lastHealth = -1.0F;
      float healingRecent = 0.0F;
      double prevNearestDullDist = -1.0;

      void updateMotionAndHealing(LivingEntity e, long nowTick) {
         if (Double.isNaN(this.lastX)) {
            this.lastX = e.getX();
            this.lastY = e.getY();
            this.lastZ = e.getZ();
         }

         if (this.lastAnchorTick == 0L) {
            this.lastAnchorTick = nowTick;
            this.pos5sX = this.lastX;
            this.pos5sY = this.lastY;
            this.pos5sZ = this.lastZ;
         } else if (nowTick - this.lastAnchorTick >= 150L) {
            this.lastAnchorTick = nowTick;
            this.pos5sX = this.lastX;
            this.pos5sY = this.lastY;
            this.pos5sZ = this.lastZ;
         }

         this.lastX = e.getX();
         this.lastY = e.getY();
         this.lastZ = e.getZ();
         this.losBreaksRecent *= 0.82F;
         this.damageDealtRecent *= 0.7F;
         this.damageTakenRecent *= 0.7F;
         this.healingRecent *= 0.7F;
         float hp = e.getHealth();
         if (this.lastHealth < 0.0F) {
            this.lastHealth = hp;
         } else {
            float delta = hp - this.lastHealth;
            if (delta > 0.05F) {
               this.healingRecent += delta;
            }

            this.lastHealth = hp;
         }
      }

      double getDisplacement5s(LivingEntity e, int anchorPeriodTicks) {
         if (Double.isNaN(this.pos5sX)) {
            return 0.0;
         } else {
            double dx = e.getX() - this.pos5sX;
            double dy = e.getY() - this.pos5sY;
            double dz = e.getZ() - this.pos5sZ;
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
         }
      }
   }

   private static class NearestDull {
      final double dist;
      final boolean hasLOS;

      NearestDull(double d, boolean los) {
         this.dist = d;
         this.hasLOS = los;
      }
   }

   private static class PlayerWavePressure {
      int successfulWaveStreak = 0;
      long lastWaveTick = 0L;
      long lastSeenTick = 0L;
   }

   private static class ResponseDemand {
      double swarm = 0.0;
      double progenitor = 0.0;
      double sabotage = 0.0;
      double support = 0.0;
      double antiAir = 0.0;
      double artillery = 0.0;
      double interceptor = 0.0;
      double siege = 0.0;
      double tank = 0.0;
      double anchor = 0.0;
      double assassin = 0.0;
      double controller = 0.0;
      double commander = 0.0;

      void clampNonNegative() {
         this.swarm = Math.max(0.0, this.swarm);
         this.progenitor = Math.max(0.0, this.progenitor);
         this.sabotage = Math.max(0.0, this.sabotage);
         this.support = Math.max(0.0, this.support);
         this.antiAir = Math.max(0.0, this.antiAir);
         this.artillery = Math.max(0.0, this.artillery);
         this.interceptor = Math.max(0.0, this.interceptor);
         this.siege = Math.max(0.0, this.siege);
         this.tank = Math.max(0.0, this.tank);
         this.anchor = Math.max(0.0, this.anchor);
         this.assassin = Math.max(0.0, this.assassin);
         this.controller = Math.max(0.0, this.controller);
         this.commander = Math.max(0.0, this.commander);
      }
   }

   private static class SpawnRequest {
      final String attackClass;
      final String utilClass;
      final int count;

      SpawnRequest(String a, String u, int c) {
         this.attackClass = a;
         this.utilClass = u;
         this.count = c;
      }
   }

   private static enum Template {
      SWARM_CONTROL,
      BUNKER_BREAK,
      CHASE_NET,
      EXECUTE_DUEL,
      BUFF_PURGE,
      HOLD_GROUND,
      PROGENITOR_FARM,
      ARTILLERY_LINE,
      DISRUPT_CHAOS;
   }

   private static class TemplateChoice {
      DullingSpawnBrain.Template template;
      boolean wantCommander = false;
      boolean disallowCommander = false;
      int scenarioKey = 0;
   }

   private static class WaveBudget {
      final double targetPoints;
      final double desiredPoints;
      final double hardCapPoints;
      final boolean playerTarget;

      WaveBudget(double targetPoints, double desiredPoints, double hardCapPoints, boolean playerTarget) {
         this.targetPoints = targetPoints;
         this.desiredPoints = desiredPoints;
         this.hardCapPoints = hardCapPoints;
         this.playerTarget = playerTarget;
      }
   }
}
