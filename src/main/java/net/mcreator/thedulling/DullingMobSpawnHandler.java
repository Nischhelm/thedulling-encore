package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.world.DullingEvolutionManager;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DullingMobSpawnHandler {
   private static final boolean DEBUG_SPAWNS = false;
   private static final int MAX_NATURAL_HIJACK_TIER = 3;
   private static final int MAX_DEATH_CONVERSION_TIER = 1;
   private static final double AQUATIC_HIJACK_SPACING_SQR = 81.0;
   private static final long AQUATIC_HIJACK_MEMORY_TICKS = 1200L;
   private static final Map<ResourceLocation, List<DullingMobSpawnHandler.AquaticHijackRecord>> RECENT_AQUATIC_HIJACKS = new HashMap<>();

   @SubscribeEvent
   public static void onMobFinalizeSpawn(FinalizeSpawn event) {
      if (event.getLevel() instanceof ServerLevel level) {
         Mob original = event.getEntity();
         MobCategory cat = original.getType().getCategory();
         if (cat != MobCategory.AMBIENT) {
            boolean originalWasWaterMob = isWaterCategory(cat);
            boolean fullySubmerged = isFullySubmerged(level, original);
            boolean useAquaticList = originalWasWaterMob || fullySubmerged;
            ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(original.getType());
            if (key == null || !"thedulling".equals(key.getNamespace())) {
               MobSpawnType reason = event.getSpawnType();
               if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION || reason == MobSpawnType.STRUCTURE) {
                  BlockPos pos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
                  DullingWorldData data = DullingWorldData.get(level);
                  int tier = data.getInfectionTier(level);
                  boolean isOverworld = level.dimension().equals(Level.OVERWORLD);
                  boolean eclipseModeActive = isOverworld && data.isEclipseModeActive();
                  RandomSource random = level.getRandom();
                  ChunkPos chunkPos = new ChunkPos(pos);
                  boolean inDullingChunk = data.isChunkDulling(level, chunkPos);
                  if (!inDullingChunk) {
                     if (!eclipseModeActive) {
                        return;
                     }

                     if (random.nextInt(4) != 0) {
                        return;
                     }
                  } else if (random.nextBoolean()) {
                     return;
                  }

                  if (!useAquaticList || !random.nextBoolean()) {
                     if (!useAquaticList || !hasRecentAquaticHijackNearby(level, pos)) {
                        EntityType<? extends Mob> replacementType;
                        if (!useAquaticList && isActiveSpireChunk(level, data, chunkPos)) {
                           replacementType = (EntityType<? extends Mob>)ThedullingModEntities.KER.get();
                        } else {
                           int naturalHijackTier = Math.min(tier, 3);
                           boolean allowRaidBosses = !useAquaticList && tier >= 5;
                           replacementType = useAquaticList
                              ? pickAquaticReplacementForTier(level, naturalHijackTier, random)
                              : pickReplacementForTier(level, naturalHijackTier, random, allowRaidBosses, eclipseModeActive);
                        }

                        if (replacementType != null) {
                           if (!DullingRaidBossSpawnLogic.isRaidBossType(replacementType) || DullingRaidBossSpawnLogic.canAffordRaidBossSpawn(level)) {
                              Mob replacement = (Mob)replacementType.create(level);
                              if (replacement != null) {
                                 replacement.moveTo(original.getX(), original.getY(), original.getZ(), original.getYRot(), original.getXRot());
                                 replacement.finalizeSpawn(
                                    level, level.getCurrentDifficultyAt(pos), event.getSpawnType(), event.getSpawnData(), event.getSpawnTag()
                                 );
                                 if (!DullingRaidBossSpawnLogic.isRaidBossType(replacementType)
                                    || DullingRaidBossSpawnLogic.chargeRaidBossSpawnCost(level, replacementType)) {
                                    level.addFreshEntity(replacement);
                                    original.discard();
                                    if (useAquaticList) {
                                       rememberSuccessfulAquaticHijack(level, pos);
                                    }

                                    DullingRaidBossSpawnLogic.applyRaidBossSpawnRefinements(level, replacementType, replacement);
                                    DullingRaidBossSpawnLogic.maybeBroadcastRaidBossSpawn(level, tier, replacementType, replacement);
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      if (event.getEntity().level() instanceof ServerLevel level) {
         if (event.getEntity() instanceof Mob original) {
            ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(original.getType());
            if (key == null || !"thedulling".equals(key.getNamespace())) {
               double maxHp = original.getAttributeValue(Attributes.MAX_HEALTH);
               if (!(maxHp <= 8.0)) {
                  BlockPos pos = original.blockPosition();
                  ChunkPos chunkPos = new ChunkPos(pos);
                  DullingWorldData data = DullingWorldData.get(level);
                  int tier = data.getInfectionTier(level);
                  boolean isOverworld = level.dimension().equals(Level.OVERWORLD);
                  boolean eclipseModeActive = isOverworld && data.isEclipseModeActive();
                  RandomSource random = level.getRandom();
                  boolean inDullingChunk = data.isChunkDulling(level, chunkPos);
                  if (!inDullingChunk) {
                     if (!eclipseModeActive) {
                        return;
                     }

                     if (random.nextInt(4) != 0) {
                        return;
                     }
                  } else if (random.nextBoolean()) {
                     return;
                  }

                  boolean useAquaticList = isFullySubmerged(level, original);
                  int deathConversionTier = Math.min(tier, 1);
                  EntityType<? extends Mob> replacementType = useAquaticList
                     ? pickAquaticReplacementForTier(level, deathConversionTier, random)
                     : pickReplacementForTier(level, deathConversionTier, random, false, eclipseModeActive);
                  if (replacementType != null) {
                     Mob replacement = (Mob)replacementType.create(level);
                     if (replacement != null) {
                        replacement.moveTo(original.getX(), original.getY(), original.getZ(), original.getYRot(), original.getXRot());
                        replacement.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null, null);
                        level.addFreshEntity(replacement);
                     }
                  }
               }
            }
         }
      }
   }

   private static EntityType<? extends Mob> pickReplacementForTier(
      ServerLevel level, int tier, RandomSource random, boolean allowTier5Bosses, boolean eclipseModeActive
   ) {
      List<EntityType<? extends Mob>> types = new ArrayList<>();
      List<Integer> weights = new ArrayList<>();
      if (tier >= 0) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.SHAMBLING.get(), 30);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.DULLHOVER.get(), 25);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.SHAMBLER.get(), 25);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.APOSTLE.get(), 20);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.RUNNER.get(), 20);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.DRILLER.get(), 20);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.WATCHFUL_SHAMBLER.get(), 25);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.DULLGUNNER.get(), 15);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.ROLLER.get(), 15);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.BUTCHER.get(), 15);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.DECEIVER.get(), 20);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.MOCKERY.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.HOLY_VASSAL.get(), 5);
         if (DullingEvolutionManager.isUnlocked(level.getServer(), "sculk_mastery")) {
            add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.SCULK_DISCIPLE.get(), 7);
         }

         if (level.dimension().equals(Level.NETHER)) {
            add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.GAZE.get(), 16);
         }
      }

      if (tier >= 1) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.RAMPART.get(), 9);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.STALKER.get(), 9);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.GRASPER.get(), 8);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.DULLCOPTER.get(), 9);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.REVEREND.get(), 6);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.INJECTOR.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.HULKING_ABBOT.get(), 6);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.PLAGUER.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.CATALYZER.get(), 5);
      }

      if (tier >= 2) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.BISHOP.get(), 6);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.GOSPELER.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.CHOIR.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.CURSEBRINGER.get(), 4);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.INQUISITOR.get(), 4);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.CONFORMIST.get(), 4);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.ROOT_REAPER.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.VILLAGE_EATER.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.NULLIFIER.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.HEXRINGER.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.CHRONOMANCER.get(), 2);
      }

      if (tier >= 3) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.SUMMONER.get(), 4);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.PROSECUTOR.get(), 2);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.HARUSPEX.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.MYCOFEX.get(), 4);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.LEGATUS.get(), 4);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.KAISER.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.ARCHON.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.BLACKGUARD.get(), 3);
      }

      if (tier >= 4) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.SAVANT.get(), 1);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.CRUSHER.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.PRAETORIAN.get(), 2);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.JUDGEMENT.get(), 2);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.PREACHER.get(), 2);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.NOVACULA.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.DULLWARK.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.EVISCERATOR.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.GOLIATH.get(), 3);
         if (isKeresRevengeUnlocked(level)) {
            add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.KER.get(), 2);
         }
      }

      if (tier >= 5) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.BONE_HOARDER.get(), 1);
      }

      if (tier >= 5 && allowTier5Bosses) {
         DullingRaidBossSpawnLogic.addTier5BossCandidates(level, types, weights, eclipseModeActive);
      }

      if (types.isEmpty()) {
         return null;
      } else {
         int totalWeight = 0;

         for (int w : weights) {
            totalWeight += w;
         }

         int roll = random.nextInt(totalWeight);

         for (int i = 0; i < types.size(); i++) {
            roll -= weights.get(i);
            if (roll < 0) {
               return types.get(i);
            }
         }

         return types.get(types.size() - 1);
      }
   }

   private static EntityType<? extends Mob> pickLandHijackReplacement_Tier0PlusBosses(
      ServerLevel level, int tier, RandomSource random, boolean allowTier5Bosses, boolean eclipseModeActive
   ) {
      List<EntityType<? extends Mob>> types = new ArrayList<>();
      List<Integer> weights = new ArrayList<>();
      fillTier0LandTable(level, types, weights);
      if (tier >= 5 && allowTier5Bosses) {
         DullingRaidBossSpawnLogic.addTier5BossCandidates(level, types, weights, eclipseModeActive);
      }

      if (types.isEmpty()) {
         return null;
      } else {
         int totalWeight = 0;

         for (int w : weights) {
            totalWeight += w;
         }

         int roll = random.nextInt(totalWeight);

         for (int i = 0; i < types.size(); i++) {
            roll -= weights.get(i);
            if (roll < 0) {
               return types.get(i);
            }
         }

         return types.get(types.size() - 1);
      }
   }

   private static void fillTier0LandTable(ServerLevel level, List<EntityType<? extends Mob>> types, List<Integer> weights) {
      add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.SHAMBLER.get(), 25);
      add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.APOSTLE.get(), 20);
      add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.RUNNER.get(), 20);
      add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.DRILLER.get(), 20);
      add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.WATCHFUL_SHAMBLER.get(), 25);
      add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.DULLGUNNER.get(), 15);
      add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.ROLLER.get(), 15);
      add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.BUTCHER.get(), 15);
      add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.DECEIVER.get(), 20);
      add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.MOCKERY.get(), 5);
      add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.HOLY_VASSAL.get(), 5);
      if (DullingEvolutionManager.isUnlocked(level.getServer(), "sculk_mastery")) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.SCULK_DISCIPLE.get(), 7);
      }

      if (level.dimension().equals(Level.NETHER)) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.GAZE.get(), 16);
      }
   }

   public static void fillLandEventPool(
      ServerLevel level, int maxTier, boolean includeTier0Filler, List<EntityType<? extends Mob>> types, List<Integer> weights
   ) {
      int tier = Math.max(0, Math.min(maxTier, 6));
      if (includeTier0Filler) {
         fillTier0LandTable(level, types, weights);
      }

      if (tier >= 1) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.RAMPART.get(), 9);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.STALKER.get(), 9);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.GRASPER.get(), 8);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.DULLCOPTER.get(), 9);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.REVEREND.get(), 6);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.INJECTOR.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.HULKING_ABBOT.get(), 6);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.PLAGUER.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.CATALYZER.get(), 5);
      }

      if (tier >= 2) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.BISHOP.get(), 6);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.GOSPELER.get(), 6);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.CHOIR.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.CURSEBRINGER.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.INQUISITOR.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.CONFORMIST.get(), 4);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.ROOT_REAPER.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.VILLAGE_EATER.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.NULLIFIER.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.HEXRINGER.get(), 5);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.CHRONOMANCER.get(), 2);
      }

      if (tier >= 3) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.SUMMONER.get(), 4);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.PROSECUTOR.get(), 2);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.HARUSPEX.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.MYCOFEX.get(), 4);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.LEGATUS.get(), 4);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.MISSIONARY.get(), 10);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.KAISER.get(), 2);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.ARCHON.get(), 2);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.BLACKGUARD.get(), 3);
      }

      if (tier >= 4) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.SAVANT.get(), 1);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.CRUSHER.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.PRAETORIAN.get(), 2);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.JUDGEMENT.get(), 2);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.PREACHER.get(), 2);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.NOVACULA.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.DULLWARK.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.EVISCERATOR.get(), 3);
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.GOLIATH.get(), 3);
         if (isKeresRevengeUnlocked(level)) {
            add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.KER.get(), 2);
         }
      }

      if (tier >= 5) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.BONE_HOARDER.get(), 1);
      }
   }

   private static boolean isKeresRevengeUnlocked(ServerLevel level) {
      return DullingWorldData.get(level).isKeresRevengeUnlocked(level);
   }

   private static boolean hasRecentAquaticHijackNearby(ServerLevel level, BlockPos pos) {
      ResourceLocation dim = level.dimension().location();
      List<DullingMobSpawnHandler.AquaticHijackRecord> records = RECENT_AQUATIC_HIJACKS.get(dim);
      if (records != null && !records.isEmpty()) {
         long now = level.getGameTime();
         records.removeIf(recordx -> now - recordx.gameTime > 1200L);
         if (records.isEmpty()) {
            RECENT_AQUATIC_HIJACKS.remove(dim);
            return false;
         } else {
            double x = (double)pos.getX() + 0.5;
            double y = (double)pos.getY() + 0.5;
            double z = (double)pos.getZ() + 0.5;

            for (DullingMobSpawnHandler.AquaticHijackRecord record : records) {
               double dx = record.x - x;
               double dy = record.y - y;
               double dz = record.z - z;
               if (dx * dx + dy * dy + dz * dz <= 81.0) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private static void rememberSuccessfulAquaticHijack(ServerLevel level, BlockPos pos) {
      ResourceLocation dim = level.dimension().location();
      long now = level.getGameTime();
      List<DullingMobSpawnHandler.AquaticHijackRecord> records = RECENT_AQUATIC_HIJACKS.computeIfAbsent(dim, key -> new ArrayList<>());
      records.removeIf(record -> now - record.gameTime > 1200L);
      records.add(new DullingMobSpawnHandler.AquaticHijackRecord((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, now));
   }

   private static EntityType<? extends Mob> pickAquaticReplacementForTier(ServerLevel level, int tier, RandomSource random) {
      List<EntityType<? extends Mob>> types = new ArrayList<>();
      List<Integer> weights = new ArrayList<>();
      int effectiveTier = Math.min(tier, 4);
      fillAquaticTable(level, effectiveTier, types, weights);
      if (types.isEmpty()) {
         return null;
      } else {
         int totalWeight = 0;

         for (int w : weights) {
            totalWeight += w;
         }

         int roll = random.nextInt(totalWeight);

         for (int i = 0; i < types.size(); i++) {
            roll -= weights.get(i);
            if (roll < 0) {
               return types.get(i);
            }
         }

         return types.get(types.size() - 1);
      }
   }

   private static void fillAquaticTable(ServerLevel level, int tier, List<EntityType<? extends Mob>> types, List<Integer> weights) {
      if (tier >= 2) {
         add(types, weights, (EntityType<? extends Mob>)ThedullingModEntities.SALACIAN.get(), 5);
      }
   }

   public static boolean isAquaticReplacementType(ServerLevel level, EntityType<?> type) {
      List<EntityType<? extends Mob>> types = new ArrayList<>();
      List<Integer> weights = new ArrayList<>();
      fillAquaticTable(level, 4, types, weights);

      for (EntityType<? extends Mob> t : types) {
         if (t == type) {
            return true;
         }
      }

      return false;
   }

   private static boolean isFullySubmerged(ServerLevel level, LivingEntity e) {
      BlockPos feet = e.blockPosition();
      BlockPos eyes = BlockPos.containing(e.getX(), e.getEyeY(), e.getZ());
      return !level.getFluidState(feet).isEmpty() && !level.getFluidState(eyes).isEmpty();
   }

   private static boolean isActiveSpireChunk(ServerLevel level, DullingWorldData data, ChunkPos pos) {
      return level.dimension().equals(Level.OVERWORLD)
         && data.isSpireChunkSelected()
         && data.isSpireActive()
         && data.isSpireBeaconActive()
         && data.getSpireChunkKey() == pos.toLong();
   }

   private static boolean isWaterCategory(MobCategory cat) {
      return cat == MobCategory.WATER_CREATURE
         || cat == MobCategory.WATER_AMBIENT
         || cat == MobCategory.UNDERGROUND_WATER_CREATURE
         || cat == MobCategory.AXOLOTLS;
   }

   public static EntityType<? extends Mob> pickAquaticReplacementForTier0to4(ServerLevel level, int tier, RandomSource random) {
      int effectiveTier = Math.min(tier, 4);
      return pickAquaticReplacementForTier(level, effectiveTier, random);
   }

   private static void add(List<EntityType<? extends Mob>> types, List<Integer> weights, EntityType<? extends Mob> type, int weight) {
      if (type != null && weight > 0) {
         types.add(type);
         weights.add(weight);
      }
   }

   public static EntityType<? extends Mob> pickReplacementForTier0to4(ServerLevel level, int tier, RandomSource random) {
      int effectiveTier = Math.min(tier, 4);
      return pickReplacementForTier(level, effectiveTier, random, false, false);
   }

   private static class AquaticHijackRecord {
      final double x;
      final double y;
      final double z;
      final long gameTime;

      AquaticHijackRecord(double x, double y, double z, long gameTime) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.gameTime = gameTime;
      }
   }
}
