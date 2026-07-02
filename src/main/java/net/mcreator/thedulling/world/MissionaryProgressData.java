package net.mcreator.thedulling.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.InfectionStateData;
import net.mcreator.thedulling.entity.MissionaryEntity;
import net.mcreator.thedulling.entity.ProbeEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class MissionaryProgressData extends SavedData {
   private static final String DATA_NAME = "thedulling_missionary_progress";
   private static final int DAY_TICKS = 24000;
   private static final double TARGET_PROBES_PER_DAY = 2.2;
   private static final double TARGET_PROBES_PER_DAY_NETHER = 0.9;
   private static final double TARGET_PROBES_PER_DAY_END = 0.55;
   private static final int WINDOW_TICKS = 2400;
   private static final int MIN_THRESHOLD = 4;
   private static final int MAX_THRESHOLD = 30;
   private static final int NETHER_THRESHOLD_MULT = 5;
   private static final int MIN_THRESHOLD_NETHER = 20;
   private static final int MAX_THRESHOLD_NETHER = 150;
   private static final int END_THRESHOLD_MULT = 7;
   private static final int MIN_THRESHOLD_END = 28;
   private static final int MAX_THRESHOLD_END = 210;
   private static final int MAX_THRESHOLD_STEP_PER_WINDOW = 2;
   private static final int PROBE_POINT_COST = 50;
   private static final int PROPHET_PROMOTION_POINT_COST = 100;
   private static final int PROPHET_PROMOTION_CHECK_INTERVAL_TICKS = 100;
   private static final int CONTRIBUTING_MISSIONARY_MEMORY_TICKS = 1200;
   private int missionaryPoints = 0;
   private int missionaryPointsEnd = 0;
   private int missionaryPointsNether = 0;
   private int dynamicThreshold = 10;
   private int dynamicThresholdEnd = 10;
   private int dynamicThresholdNether = 10;
   private int nextSpawnAt = 10;
   private int nextSpawnAtEnd = 10;
   private int nextSpawnAtNether = 10;
   private long windowStartTick = 0L;
   private int windowPoints = 0;
   private long windowStartTickEnd = 0L;
   private int windowPointsEnd = 0;
   private long windowStartTickNether = 0L;
   private int windowPointsNether = 0;
   private final Map<ResourceLocation, Map<UUID, Long>> recentContributorsByDimension = new HashMap<>();
   private final Map<ResourceLocation, Long> nextProphetCheckByDimension = new HashMap<>();

   public static MissionaryProgressData get(ServerLevel level) {
      if (!level.dimension().equals(Level.OVERWORLD)) {
         ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
         if (overworld == null) {
            throw new IllegalStateException("Overworld not present while accessing MissionaryProgressData");
         } else {
            return (MissionaryProgressData)overworld.getDataStorage()
               .computeIfAbsent(MissionaryProgressData::load, MissionaryProgressData::new, "thedulling_missionary_progress");
         }
      } else {
         return (MissionaryProgressData)level.getDataStorage()
            .computeIfAbsent(MissionaryProgressData::load, MissionaryProgressData::new, "thedulling_missionary_progress");
      }
   }

   private static MissionaryProgressData load(CompoundTag tag) {
      MissionaryProgressData data = new MissionaryProgressData();
      data.missionaryPoints = tag.getInt("MissionaryPoints");
      data.missionaryPointsEnd = tag.getInt("MissionaryPointsEnd");
      data.missionaryPointsNether = tag.getInt("MissionaryPointsNether");
      if (tag.contains("DynamicThreshold")) {
         data.dynamicThreshold = tag.getInt("DynamicThreshold");
      }

      if (tag.contains("DynamicThresholdEnd")) {
         data.dynamicThresholdEnd = tag.getInt("DynamicThresholdEnd");
      }

      if (tag.contains("DynamicThresholdNether")) {
         data.dynamicThresholdNether = tag.getInt("DynamicThresholdNether");
      }

      if (tag.contains("NextSpawnAt")) {
         data.nextSpawnAt = tag.getInt("NextSpawnAt");
      }

      if (tag.contains("NextSpawnAtEnd")) {
         data.nextSpawnAtEnd = tag.getInt("NextSpawnAtEnd");
      }

      if (tag.contains("NextSpawnAtNether")) {
         data.nextSpawnAtNether = tag.getInt("NextSpawnAtNether");
      }

      if (tag.contains("WindowStartTick")) {
         data.windowStartTick = tag.getLong("WindowStartTick");
      }

      if (tag.contains("WindowPoints")) {
         data.windowPoints = tag.getInt("WindowPoints");
      }

      if (tag.contains("WindowStartTickEnd")) {
         data.windowStartTickEnd = tag.getLong("WindowStartTickEnd");
      }

      if (tag.contains("WindowPointsEnd")) {
         data.windowPointsEnd = tag.getInt("WindowPointsEnd");
      }

      if (tag.contains("WindowStartTickNether")) {
         data.windowStartTickNether = tag.getLong("WindowStartTickNether");
      }

      if (tag.contains("WindowPointsNether")) {
         data.windowPointsNether = tag.getInt("WindowPointsNether");
      }

      if (!tag.contains("NextSpawnAt")) {
         data.dynamicThreshold = 10;
         data.nextSpawnAt = (data.missionaryPoints / 10 + 1) * 10;
      }

      if (!tag.contains("NextSpawnAtEnd")) {
         data.dynamicThresholdEnd = 10;
         data.nextSpawnAtEnd = (data.missionaryPointsEnd / data.dynamicThresholdEnd + 1) * data.dynamicThresholdEnd;
      }

      if (!tag.contains("NextSpawnAtNether")) {
         data.dynamicThresholdNether = 10;
         data.nextSpawnAtNether = (data.missionaryPointsNether / data.dynamicThresholdNether + 1) * data.dynamicThresholdNether;
      }

      data.dynamicThreshold = clampInt(data.dynamicThreshold, 4, 30);
      data.dynamicThresholdEnd = clampInt(data.dynamicThresholdEnd, 28, 210);
      data.dynamicThresholdNether = clampInt(data.dynamicThresholdNether, 20, 150);
      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putInt("MissionaryPoints", this.missionaryPoints);
      tag.putInt("MissionaryPointsEnd", this.missionaryPointsEnd);
      tag.putInt("MissionaryPointsNether", this.missionaryPointsNether);
      tag.putInt("DynamicThreshold", this.dynamicThreshold);
      tag.putInt("DynamicThresholdEnd", this.dynamicThresholdEnd);
      tag.putInt("DynamicThresholdNether", this.dynamicThresholdNether);
      tag.putInt("NextSpawnAt", this.nextSpawnAt);
      tag.putInt("NextSpawnAtEnd", this.nextSpawnAtEnd);
      tag.putInt("NextSpawnAtNether", this.nextSpawnAtNether);
      tag.putLong("WindowStartTick", this.windowStartTick);
      tag.putInt("WindowPoints", this.windowPoints);
      tag.putLong("WindowStartTickEnd", this.windowStartTickEnd);
      tag.putInt("WindowPointsEnd", this.windowPointsEnd);
      tag.putLong("WindowStartTickNether", this.windowStartTickNether);
      tag.putInt("WindowPointsNether", this.windowPointsNether);
      return tag;
   }

   public int getMissionaryPoints() {
      return this.missionaryPoints;
   }

   public int getMissionaryPointsEnd() {
      return this.missionaryPointsEnd;
   }

   public int getMissionaryPointsNether() {
      return this.missionaryPointsNether;
   }

   public int getDynamicThreshold() {
      return this.dynamicThreshold;
   }

   public int getDynamicThresholdEnd() {
      return this.dynamicThresholdEnd;
   }

   public int getDynamicThresholdNether() {
      return this.dynamicThresholdNether;
   }

   public void addPointAndMaybeSpawn(ServerLevel level, Entity source) {
      if (level != null && source != null) {
         if (DullingWorldData.usesChunkSystem(level)) {
            if (!level.dimension().equals(Level.OVERWORLD) || InfectionStateData.isInfectionActive(level)) {
               ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
               long now = overworld != null ? overworld.getGameTime() : level.getGameTime();
               this.rememberContributor(level, source, now);
               boolean isNether = level.dimension().equals(Level.NETHER);
               boolean isEnd = level.dimension().equals(Level.END);
               if (isEnd) {
                  this.missionaryPointsEnd++;
                  this.windowPointsEnd++;
                  if (this.windowStartTickEnd == 0L) {
                     this.windowStartTickEnd = now;
                  }

                  this.maybeAdjustThresholdEnd(now);

                  while (
                     this.missionaryPointsEnd >= this.nextSpawnAtEnd
                        && !this.shouldConservePointsForNextTier(level)
                        && this.trySpendAndSpawnProbeAt(level, source)
                  ) {
                     this.nextSpawnAtEnd = this.nextSpawnAtEnd + this.dynamicThresholdEnd;
                  }
               } else if (isNether) {
                  this.missionaryPointsNether++;
                  this.windowPointsNether++;
                  if (this.windowStartTickNether == 0L) {
                     this.windowStartTickNether = now;
                  }

                  this.maybeAdjustThresholdNether(now);

                  while (
                     this.missionaryPointsNether >= this.nextSpawnAtNether
                        && !this.shouldConservePointsForNextTier(level)
                        && this.trySpendAndSpawnProbeAt(level, source)
                  ) {
                     this.nextSpawnAtNether = this.nextSpawnAtNether + this.dynamicThresholdNether;
                  }
               } else {
                  this.missionaryPoints++;
                  this.windowPoints++;
                  if (this.windowStartTick == 0L) {
                     this.windowStartTick = now;
                  }

                  this.maybeAdjustThreshold(now);

                  while (
                     this.missionaryPoints >= this.nextSpawnAt && !this.shouldConservePointsForNextTier(level) && this.trySpendAndSpawnProbeAt(level, source)
                  ) {
                     this.nextSpawnAt = this.nextSpawnAt + this.dynamicThreshold;
                  }
               }

               this.setDirty();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            if (DullingWorldData.usesChunkSystem(level)) {
               if (level.getGameTime() % 100L == 0L) {
                  get(level).tickProphetPromotion(level);
               }
            }
         }
      }
   }

   private void tickProphetPromotion(ServerLevel level) {
      if (level != null) {
         if (!level.dimension().equals(Level.OVERWORLD) || InfectionStateData.isInfectionActive(level)) {
            ResourceLocation dim = level.dimension().location();
            ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
            long now = overworld != null ? overworld.getGameTime() : level.getGameTime();
            long nextCheck = this.nextProphetCheckByDimension.getOrDefault(dim, 0L);
            if (now >= nextCheck) {
               this.nextProphetCheckByDimension.put(dim, now + 100L);
               DullingWorldData worldData = DullingWorldData.get(level);
               int currentTier = worldData.getInfectionTier(level);
               if (currentTier < 1) {
                  this.pruneDeadOrOldContributors(level, now);
               } else if (this.shouldConservePointsForNextTier(level)) {
                  this.pruneDeadOrOldContributors(level, now);
               } else if (!this.canSpendWithoutDroppingCurrentTier(level, 100)) {
                  this.pruneDeadOrOldContributors(level, now);
               } else {
                  ArrayList<MissionaryEntity> candidates = this.getValidContributorMissionaries(level, now);
                  if (!candidates.isEmpty()) {
                     MissionaryEntity chosen = candidates.get(level.random.nextInt(candidates.size()));
                     if (chosen.transformIntoProphet()) {
                        DullingPointsData.get(level).removePoints(level, 100);
                        Map<UUID, Long> contributors = this.recentContributorsByDimension.get(dim);
                        if (contributors != null) {
                           contributors.remove(chosen.getUUID());
                           if (contributors.isEmpty()) {
                              this.recentContributorsByDimension.remove(dim);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void rememberContributor(ServerLevel level, Entity source, long now) {
      if (source instanceof MissionaryEntity missionary) {
         if (missionary.isAlive()) {
            ResourceLocation dim = level.dimension().location();
            this.recentContributorsByDimension.computeIfAbsent(dim, d -> new HashMap<>()).put(missionary.getUUID(), now);
         }
      }
   }

   private ArrayList<MissionaryEntity> getValidContributorMissionaries(ServerLevel level, long now) {
      ArrayList<MissionaryEntity> result = new ArrayList<>();
      ResourceLocation dim = level.dimension().location();
      Map<UUID, Long> contributors = this.recentContributorsByDimension.get(dim);
      if (contributors != null && !contributors.isEmpty()) {
         Iterator<Entry<UUID, Long>> it = contributors.entrySet().iterator();

         while (it.hasNext()) {
            Entry<UUID, Long> entry = it.next();
            if (now - entry.getValue() > 1200L) {
               it.remove();
            } else {
               Entity entity = level.getEntity(entry.getKey());
               if (entity instanceof MissionaryEntity) {
                  MissionaryEntity missionary = (MissionaryEntity)entity;
                  if (missionary.isAlive()) {
                     result.add(missionary);
                     continue;
                  }
               }

               it.remove();
            }
         }

         if (contributors.isEmpty()) {
            this.recentContributorsByDimension.remove(dim);
         }

         return result;
      } else {
         return result;
      }
   }

   private void pruneDeadOrOldContributors(ServerLevel level, long now) {
      this.getValidContributorMissionaries(level, now);
   }

   private boolean trySpendAndSpawnProbeAt(ServerLevel level, Entity source) {
      if (this.shouldConservePointsForNextTier(level)) {
         return false;
      } else if (!this.canSpendWithoutDroppingCurrentTier(level, 50)) {
         return false;
      } else if (!this.spawnProbeAt(level, source)) {
         return false;
      } else {
         DullingPointsData.get(level).removePoints(level, 50);
         DullingWorldData.get(level).getInfectionTier(level);
         return true;
      }
   }

   private boolean spawnProbeAt(ServerLevel level, Entity source) {
      if (level != null && source != null && source.isAlive()) {
         ProbeEntity probe = (ProbeEntity)((EntityType)ThedullingModEntities.PROBE.get()).create(level);
         if (probe == null) {
            return false;
         } else {
            probe.moveTo(source.getX(), source.getY(), source.getZ(), level.random.nextFloat() * 360.0F, 0.0F);
            probe.setDeltaMovement(0.0, 0.0, 0.0);
            level.addFreshEntity(probe);
            return true;
         }
      } else {
         return false;
      }
   }

   private boolean canSpendWithoutDroppingCurrentTier(ServerLevel level, int cost) {
      if (cost <= 0) {
         return true;
      } else {
         DullingWorldData worldData = DullingWorldData.get(level);
         DullingPointsData pointsData = DullingPointsData.get(level);
         int currentTier = worldData.getInfectionTier(level);
         int currentPoints = pointsData.getPoints(level);
         int requiredForCurrentTier = DullingWorldData.getPointRequirementForTier(currentTier);
         return currentPoints >= cost && currentPoints - cost >= requiredForCurrentTier;
      }
   }

   private boolean shouldConservePointsForNextTier(ServerLevel level) {
      if (level == null) {
         return false;
      } else if (!DullingWorldData.usesChunkSystem(level)) {
         return false;
      } else {
         DullingWorldData worldData = DullingWorldData.get(level);
         DullingPointsData pointsData = DullingPointsData.get(level);
         int currentTier = worldData.getInfectionTier(level);
         int tierCap = worldData.getInfectionTierCap(level);
         if (currentTier >= tierCap) {
            return false;
         } else {
            int nextTier = currentTier + 1;
            int currentChunks = worldData.getTotalDullingChunks(level);
            int requiredChunks = DullingWorldData.getChunkRequirementForTier(nextTier);
            if (currentChunks < requiredChunks) {
               return false;
            } else {
               int currentPoints = pointsData.getPoints(level);
               int requiredPoints = DullingWorldData.getPointRequirementForTier(nextTier);
               return currentPoints < requiredPoints ? true : worldData.getTargetInfectionTier(level) > currentTier;
            }
         }
      }
   }

   private void maybeAdjustThreshold(long now) {
      long elapsed = now - this.windowStartTick;
      if (elapsed >= 2400L) {
         double pointsPerTick = (double)this.windowPoints / (double)Math.max(1L, elapsed);
         double desiredProbesPerTick = 9.166666666666667E-5;
         double desired = pointsPerTick / Math.max(1.0E-9, desiredProbesPerTick);
         int desiredInt = (int)Math.round(desired);
         desiredInt = clampInt(desiredInt, 4, 30);
         int delta = desiredInt - this.dynamicThreshold;
         delta = clampInt(delta, -2, 2);
         this.dynamicThreshold = clampInt(this.dynamicThreshold + delta, 4, 30);
         this.windowStartTick = now;
         this.windowPoints = 0;
      }
   }

   private void maybeAdjustThresholdEnd(long now) {
      long elapsed = now - this.windowStartTickEnd;
      if (elapsed >= 2400L) {
         double pointsPerTick = (double)this.windowPointsEnd / (double)Math.max(1L, elapsed);
         double desiredProbesPerTick = 2.2916666666666667E-5;
         double desired = pointsPerTick / Math.max(1.0E-9, desiredProbesPerTick);
         int desiredInt = (int)Math.round(desired);
         desiredInt = clampInt(desiredInt, 28, 210);
         int delta = desiredInt - this.dynamicThresholdEnd;
         delta = clampInt(delta, -2, 2);
         this.dynamicThresholdEnd = clampInt(this.dynamicThresholdEnd + delta, 28, 210);
         this.windowStartTickEnd = now;
         this.windowPointsEnd = 0;
      }
   }

   private void maybeAdjustThresholdNether(long now) {
      long elapsed = now - this.windowStartTickNether;
      if (elapsed >= 2400L) {
         double pointsPerTick = (double)this.windowPointsNether / (double)Math.max(1L, elapsed);
         double desiredProbesPerTick = 3.7500000000000003E-5;
         double desired = pointsPerTick / Math.max(1.0E-9, desiredProbesPerTick);
         int desiredInt = (int)Math.round(desired);
         desiredInt = clampInt(desiredInt, 20, 150);
         int delta = desiredInt - this.dynamicThresholdNether;
         delta = clampInt(delta, -2, 2);
         this.dynamicThresholdNether = clampInt(this.dynamicThresholdNether + delta, 20, 150);
         this.windowStartTickNether = now;
         this.windowPointsNether = 0;
      }
   }

   private static int clampInt(int value, int min, int max) {
      return Math.max(min, Math.min(max, value));
   }
}
