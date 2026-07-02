package net.mcreator.thedulling.world;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.mcreator.thedulling.AdapticonBossSequenceManager;
import net.mcreator.thedulling.DullingTierAnnouncementHandler;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModGameRules;
import net.mcreator.thedulling.network.SpireBeaconS2CPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;

public class DullingWorldData extends SavedData {
   private static final TagKey<Block> DULLBLOCK_TAG = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("minecraft", "dullblock"));
   private int highestTierAnnounced = 0;
   private static final String DATA_NAME = "thedulling_world_data";
   private static final String TAG_DIM_CHUNKS = "DimChunks";
   private static final String TAG_DIM_TIER_THROTTLE = "DimTierThrottle";
   private static final long TIER_THROTTLE_DELAY_TICKS = 72000L;
   private int overworldCurrentInfectionTier = 0;
   private long overworldNextTierIncreaseGameTime = -1L;
   private final Map<ResourceLocation, Integer> currentInfectionTierByDimension = new HashMap<>();
   private final Map<ResourceLocation, Long> nextTierIncreaseGameTimeByDimension = new HashMap<>();
   public static final int ECLIPSE_MODE_THRESHOLD = 200;
   private static final int DIRTY_RECOUNTS_PER_TICK = 2;
   private static final int PASSIVE_SCRUBS_PER_TICK = 1;
   private static final int PASSIVE_SCRUB_INTERVAL = 20;
   public static final int SPIRE_TRIGGER_DULLING_CHUNKS = 56;
   private static final int POINTS_ON_CHUNK_CLAIMED = 5;
   private static final int POINTS_ON_CHUNK_LOST = 25;
   private static final int SPIRE_DEACTIVATION_POINT_LOSS_DIVISOR = 5;
   private static final int TIER_1_POINT_REQUIREMENT = 250;
   private static final int TIER_2_POINT_REQUIREMENT = 750;
   private static final int TIER_3_POINT_REQUIREMENT = 1500;
   private static final int TIER_4_POINT_REQUIREMENT = 2500;
   private static final int TIER_5_POINT_REQUIREMENT = 4000;
   private static final int TIER_6_POINT_REQUIREMENT = 6000;
   public static final int SPIRE_STAGE_NONE = 0;
   public static final int SPIRE_STAGE_CYLINDER = 1;
   public static final int SPIRE_STAGE_CROWN = 2;
   public static final int SPIRE_STAGE_COMPLETE = 3;
   private final Set<ResourceLocation> keresRevengeUnlockedDimensions = new HashSet<>();
   private boolean spireChunkSelected = false;
   private boolean spireActive = false;
   private long spireChunkKey = 0L;
   private int spireCenterX = 0;
   private int spireCenterZ = 0;
   private long spireSeed = 0L;
   private int spireStage = 0;
   private int spireCurrentY = 0;
   private int spireCylinderCursor = 0;
   private int spireRepairY = 0;
   private int spireRepairCursor = 0;
   private int spireCrownBaseY = 0;
   private int spireCrownY = 0;
   private int spireCrownCursor = 0;
   private long spireLastGrowthGameTime = 0L;
   private boolean spireBeaconActive = false;
   private final Map<ResourceLocation, ArrayDeque<Long>> dirtyChunkQueues = new HashMap<>();
   private final Map<ResourceLocation, HashSet<Long>> dirtyChunkQueueSets = new HashMap<>();
   private final Map<ResourceLocation, ArrayDeque<Long>> scrubChunkQueues = new HashMap<>();
   private final Map<ResourceLocation, HashSet<Long>> scrubChunkQueueSets = new HashMap<>();
   private final Map<Long, DullingWorldData.DullingChunkInfo> chunkInfo = new HashMap<>();
   private int totalDullingChunks = 0;
   private boolean eclipseModeActive = false;
   private long eclipseModeStartDay = -1L;
   private boolean eclipseConsequencesTriggered = false;
   private final Map<ResourceLocation, Map<Long, DullingWorldData.DullingChunkInfo>> chunkInfoByDimension = new HashMap<>();
   private final Map<ResourceLocation, Integer> totalDullingChunksByDimension = new HashMap<>();
   private static final int SKY_SHEET_DURATION_TICKS = 600;
   private static final int SKY_SHEET_BLOCKS = 256;
   private static final int SKY_SHEET_MAX_TASKS_TOUCHED_PER_TICK = 8;
   private static final int SKY_SHEET_MAX_BLOCK_UPDATES_PER_TICK = 4;
   private static final int[][] SKY_SHEET_ORDER = buildSkySheetOrder();
   private final ArrayDeque<Long> skySheetTaskQueue = new ArrayDeque<>();
   private final HashSet<Long> skySheetTaskQueueSet = new HashSet<>();
   private final Map<Long, DullingWorldData.SkySheetTask> skySheetTasks = new HashMap<>();

   private static int[][] buildSkySheetOrder() {
      ArrayList<int[]> cells = new ArrayList<>(256);

      for (int dx = 0; dx < 16; dx++) {
         for (int dz = 0; dz < 16; dz++) {
            cells.add(new int[]{dx, dz});
         }
      }

      cells.sort((a, b) -> {
         double ax = (double)a[0] - 7.5;
         double az = (double)a[1] - 7.5;
         double bx = (double)b[0] - 7.5;
         double bz = (double)b[1] - 7.5;
         double ad = ax * ax + az * az;
         double bd = bx * bx + bz * bz;
         int cmp = Double.compare(ad, bd);
         if (cmp != 0) {
            return cmp;
         } else {
            cmp = Integer.compare(a[0], b[0]);
            return cmp != 0 ? cmp : Integer.compare(a[1], b[1]);
         }
      });
      int[][] order = new int[256][2];

      for (int i = 0; i < 256; i++) {
         order[i][0] = cells.get(i)[0];
         order[i][1] = cells.get(i)[1];
      }

      return order;
   }

   public static DullingWorldData get(ServerLevel level) {
      if (!level.dimension().equals(Level.OVERWORLD)) {
         ServerLevel overworld = level.getServer().overworld();
         return (DullingWorldData)overworld.getDataStorage().computeIfAbsent(DullingWorldData::load, DullingWorldData::new, "thedulling_world_data");
      } else {
         return (DullingWorldData)level.getDataStorage().computeIfAbsent(DullingWorldData::load, DullingWorldData::new, "thedulling_world_data");
      }
   }

   private static DullingWorldData load(CompoundTag tag) {
      DullingWorldData data = new DullingWorldData();
      ListTag list = tag.getList("Chunks", 10);
      int total = 0;

      for (int i = 0; i < list.size(); i++) {
         CompoundTag c = list.getCompound(i);
         long key = c.getLong("Key");
         DullingWorldData.DullingChunkInfo info = new DullingWorldData.DullingChunkInfo();
         info.dullBlockCount = c.getInt("DullCount");
         info.dullNodeCount = c.contains("DullNodeCount") ? c.getInt("DullNodeCount") : (c.getBoolean("HasDullnode") ? 1 : 0);
         info.isDulling = info.dullBlockCount >= 64 || info.dullNodeCount > 0;
         data.chunkInfo.put(key, info);
         if (info.isDulling) {
            total++;
         }
      }

      data.totalDullingChunks = total;
      data.eclipseModeActive = tag.getBoolean("EclipseModeActive");
      if (tag.contains("EclipseModeStartDay")) {
         data.eclipseModeStartDay = tag.getLong("EclipseModeStartDay");
      } else {
         data.eclipseModeStartDay = -1L;
      }

      data.eclipseConsequencesTriggered = tag.getBoolean("EclipseConsequencesTriggered");
      data.highestTierAnnounced = tag.contains("HighestTierAnnounced") ? tag.getInt("HighestTierAnnounced") : 0;
      if (tag.contains("OverworldCurrentInfectionTier")) {
         data.overworldCurrentInfectionTier = tag.getInt("OverworldCurrentInfectionTier");
      } else {
         data.overworldCurrentInfectionTier = computeTierFromChunkCount(data.totalDullingChunks);
      }

      data.overworldNextTierIncreaseGameTime = tag.contains("OverworldNextTierIncreaseGameTime") ? tag.getLong("OverworldNextTierIncreaseGameTime") : -1L;
      data.spireChunkSelected = tag.getBoolean("SpireChunkSelected");
      data.spireActive = tag.getBoolean("SpireActive");
      data.spireChunkKey = tag.getLong("SpireChunkKey");
      data.spireCenterX = tag.getInt("SpireCenterX");
      data.spireCenterZ = tag.getInt("SpireCenterZ");
      data.spireSeed = tag.getLong("SpireSeed");
      data.spireStage = tag.contains("SpireStage") ? tag.getInt("SpireStage") : 0;
      data.spireCurrentY = tag.getInt("SpireCurrentY");
      data.spireCylinderCursor = tag.getInt("SpireCylinderCursor");
      data.spireRepairY = tag.getInt("SpireRepairY");
      data.spireRepairCursor = tag.getInt("SpireRepairCursor");
      data.spireCrownBaseY = tag.getInt("SpireCrownBaseY");
      data.spireCrownY = tag.getInt("SpireCrownY");
      data.spireCrownCursor = tag.getInt("SpireCrownCursor");
      data.spireLastGrowthGameTime = tag.getLong("SpireLastGrowthGameTime");
      data.spireBeaconActive = tag.contains("SpireBeaconActive")
         ? tag.getBoolean("SpireBeaconActive")
         : data.spireActive && data.spireChunkSelected && data.spireStage >= 2;
      if (tag.contains("DimChunks", 10)) {
         CompoundTag dimsTag = tag.getCompound("DimChunks");
         Iterator var23 = dimsTag.getAllKeys().iterator();

         label190:
         while (true) {
            ResourceLocation dimId;
            String dimStr;
            while (true) {
               if (!var23.hasNext()) {
                  break label190;
               }

               dimStr = (String)var23.next();

               try {
                  dimId = ResourceLocation.fromNamespaceAndPath(dimStr);
                  break;
               } catch (Exception var18) {
               }
            }

            if (!dimId.equals(Level.OVERWORLD.location()) && !isAlwaysDulledDimension(dimId)) {
               ListTag dimList = dimsTag.getList(dimStr, 10);
               if (!dimList.isEmpty()) {
                  Map<Long, DullingWorldData.DullingChunkInfo> dimMap = new HashMap<>();
                  int dimTotal = 0;

                  for (int ix = 0; ix < dimList.size(); ix++) {
                     CompoundTag c = dimList.getCompound(ix);
                     long key = c.getLong("Key");
                     DullingWorldData.DullingChunkInfo info = new DullingWorldData.DullingChunkInfo();
                     info.dullBlockCount = c.getInt("DullCount");
                     info.dullNodeCount = c.contains("DullNodeCount") ? c.getInt("DullNodeCount") : (c.getBoolean("HasDullnode") ? 1 : 0);
                     info.isDulling = info.dullBlockCount >= 64 || info.dullNodeCount > 0;
                     dimMap.put(key, info);
                     if (info.isDulling) {
                        dimTotal++;
                     }
                  }

                  if (!dimMap.isEmpty()) {
                     data.chunkInfoByDimension.put(dimId, dimMap);
                     data.totalDullingChunksByDimension.put(dimId, dimTotal);
                  }
               }
            }
         }
      }

      if (tag.contains("DimTierThrottle", 10)) {
         CompoundTag tierDimsTag = tag.getCompound("DimTierThrottle");

         for (String dimStrx : tierDimsTag.getAllKeys()) {
            ResourceLocation dimIdx;
            try {
               dimIdx = ResourceLocation.fromNamespaceAndPath(dimStrx);
            } catch (Exception var17) {
               continue;
            }

            if (!dimIdx.equals(Level.OVERWORLD.location()) && !isAlwaysDulledDimension(dimIdx)) {
               CompoundTag dimTierTag = tierDimsTag.getCompound(dimStrx);
               int currentTier = dimTierTag.getInt("CurrentTier");
               long nextAt = dimTierTag.contains("NextIncreaseGameTime") ? dimTierTag.getLong("NextIncreaseGameTime") : -1L;
               data.currentInfectionTierByDimension.put(dimIdx, currentTier);
               data.nextTierIncreaseGameTimeByDimension.put(dimIdx, nextAt);
            }
         }
      }

      for (Entry<ResourceLocation, Integer> e : data.totalDullingChunksByDimension.entrySet()) {
         ResourceLocation dimIdxx = e.getKey();
         if (!dimIdxx.equals(Level.OVERWORLD.location()) && !isAlwaysDulledDimension(dimIdxx) && !data.currentInfectionTierByDimension.containsKey(dimIdxx)) {
            int rawTier = computeTierFromChunkCount(e.getValue());
            int cappedTier = Math.min(rawTier, getDimensionTierCap(dimIdxx));
            data.currentInfectionTierByDimension.put(dimIdxx, cappedTier);
            data.nextTierIncreaseGameTimeByDimension.put(dimIdxx, -1L);
         }
      }

      if (tag.contains("KeresRevengeUnlockedDimensions", 9)) {
         ListTag revengeList = tag.getList("KeresRevengeUnlockedDimensions", 8);

         for (int ixx = 0; ixx < revengeList.size(); ixx++) {
            try {
               data.keresRevengeUnlockedDimensions.add(ResourceLocation.fromNamespaceAndPath(revengeList.getString(ixx)));
            } catch (Exception var16) {
            }
         }
      }

      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      int total = 0;

      for (DullingWorldData.DullingChunkInfo info : this.chunkInfo.values()) {
         if (info.isDulling) {
            total++;
         }
      }

      this.totalDullingChunks = total;
      tag.putInt("TotalDullingChunks", total);
      tag.putBoolean("EclipseModeActive", this.eclipseModeActive);
      tag.putLong("EclipseModeStartDay", this.eclipseModeStartDay);
      tag.putBoolean("EclipseConsequencesTriggered", this.eclipseConsequencesTriggered);
      tag.putInt("HighestTierAnnounced", this.highestTierAnnounced);
      tag.putInt("OverworldCurrentInfectionTier", this.overworldCurrentInfectionTier);
      tag.putLong("OverworldNextTierIncreaseGameTime", this.overworldNextTierIncreaseGameTime);
      tag.putBoolean("SpireChunkSelected", this.spireChunkSelected);
      tag.putBoolean("SpireActive", this.spireActive);
      tag.putLong("SpireChunkKey", this.spireChunkKey);
      tag.putInt("SpireCenterX", this.spireCenterX);
      tag.putInt("SpireCenterZ", this.spireCenterZ);
      tag.putLong("SpireSeed", this.spireSeed);
      tag.putInt("SpireStage", this.spireStage);
      tag.putInt("SpireCurrentY", this.spireCurrentY);
      tag.putInt("SpireCylinderCursor", this.spireCylinderCursor);
      tag.putInt("SpireRepairY", this.spireRepairY);
      tag.putInt("SpireRepairCursor", this.spireRepairCursor);
      tag.putInt("SpireCrownBaseY", this.spireCrownBaseY);
      tag.putInt("SpireCrownY", this.spireCrownY);
      tag.putInt("SpireCrownCursor", this.spireCrownCursor);
      tag.putLong("SpireLastGrowthGameTime", this.spireLastGrowthGameTime);
      tag.putBoolean("SpireBeaconActive", this.spireBeaconActive);
      ListTag list = new ListTag();

      for (Entry<Long, DullingWorldData.DullingChunkInfo> e : this.chunkInfo.entrySet()) {
         long key = e.getKey();
         DullingWorldData.DullingChunkInfo infox = e.getValue();
         CompoundTag c = new CompoundTag();
         c.putLong("Key", key);
         c.putInt("DullCount", infox.dullBlockCount);
         c.putInt("DullNodeCount", infox.dullNodeCount);
         c.putBoolean("HasDullnode", infox.dullNodeCount > 0);
         c.putBoolean("IsDulling", infox.isDulling);
         list.add(c);
      }

      tag.put("Chunks", list);
      CompoundTag dimsTag = new CompoundTag();
      this.totalDullingChunksByDimension.clear();
      Iterator<Entry<ResourceLocation, Map<Long, DullingWorldData.DullingChunkInfo>>> it = this.chunkInfoByDimension.entrySet().iterator();

      while (it.hasNext()) {
         Entry<ResourceLocation, Map<Long, DullingWorldData.DullingChunkInfo>> e = it.next();
         ResourceLocation dimId = e.getKey();
         if (dimId.equals(Level.OVERWORLD.location())) {
            it.remove();
         } else if (isAlwaysDulledDimension(dimId)) {
            it.remove();
         } else {
            Map<Long, DullingWorldData.DullingChunkInfo> dimMap = e.getValue();
            if (dimMap != null && !dimMap.isEmpty()) {
               ListTag dimList = new ListTag();
               int dimTotal = 0;

               for (Entry<Long, DullingWorldData.DullingChunkInfo> ce : dimMap.entrySet()) {
                  long key = ce.getKey();
                  DullingWorldData.DullingChunkInfo infox = ce.getValue();
                  CompoundTag c = new CompoundTag();
                  c.putLong("Key", key);
                  c.putInt("DullCount", infox.dullBlockCount);
                  c.putInt("DullNodeCount", infox.dullNodeCount);
                  c.putBoolean("HasDullnode", infox.dullNodeCount > 0);
                  c.putBoolean("IsDulling", infox.isDulling);
                  dimList.add(c);
                  if (infox.isDulling) {
                     dimTotal++;
                  }
               }

               if (dimList.isEmpty()) {
                  it.remove();
               } else {
                  dimsTag.put(dimId.toString(), dimList);
                  this.totalDullingChunksByDimension.put(dimId, dimTotal);
               }
            } else {
               it.remove();
            }
         }
      }

      tag.put("DimChunks", dimsTag);
      CompoundTag tierDimsTag = new CompoundTag();
      HashSet<ResourceLocation> tierDims = new HashSet<>();
      tierDims.addAll(this.currentInfectionTierByDimension.keySet());
      tierDims.addAll(this.nextTierIncreaseGameTimeByDimension.keySet());

      for (ResourceLocation dimId : tierDims) {
         if (!dimId.equals(Level.OVERWORLD.location()) && !isAlwaysDulledDimension(dimId)) {
            int currentTier = this.currentInfectionTierByDimension.getOrDefault(dimId, 0);
            long nextAt = this.nextTierIncreaseGameTimeByDimension.getOrDefault(dimId, -1L);
            if (currentTier > 0 || nextAt >= 0L) {
               CompoundTag dimTierTag = new CompoundTag();
               dimTierTag.putInt("CurrentTier", currentTier);
               dimTierTag.putLong("NextIncreaseGameTime", nextAt);
               tierDimsTag.put(dimId.toString(), dimTierTag);
            }
         }
      }

      tag.put("DimTierThrottle", tierDimsTag);
      ListTag revengeList = new ListTag();

      for (ResourceLocation dim : this.keresRevengeUnlockedDimensions) {
         revengeList.add(StringTag.valueOf(dim.toString()));
      }

      tag.put("KeresRevengeUnlockedDimensions", revengeList);
      return tag;
   }

   private static ResourceLocation dimId(ServerLevel level) {
      return level.dimension().location();
   }

   private static boolean isTrackedInfo(DullingWorldData.DullingChunkInfo info) {
      return info != null && (info.dullBlockCount > 0 || info.dullNodeCount > 0 || info.isDulling);
   }

   private void enqueueUnique(Map<ResourceLocation, ArrayDeque<Long>> queues, Map<ResourceLocation, HashSet<Long>> sets, ResourceLocation dim, long key) {
      HashSet<Long> set = sets.computeIfAbsent(dim, d -> new HashSet<>());
      if (set.add(key)) {
         queues.computeIfAbsent(dim, d -> new ArrayDeque<>()).add(key);
      }
   }

   private Long pollUnique(Map<ResourceLocation, ArrayDeque<Long>> queues, Map<ResourceLocation, HashSet<Long>> sets, ResourceLocation dim) {
      ArrayDeque<Long> queue = queues.get(dim);
      if (queue != null && !queue.isEmpty()) {
         Long key = queue.poll();
         HashSet<Long> set = sets.get(dim);
         if (set != null) {
            set.remove(key);
            if (set.isEmpty()) {
               sets.remove(dim);
            }
         }

         if (queue.isEmpty()) {
            queues.remove(dim);
         }

         return key;
      } else {
         return null;
      }
   }

   public void markChunkDirty(ServerLevel level, ChunkPos pos) {
      this.markChunkDirty(level, pos.toLong());
   }

   public void markChunkDirty(ServerLevel level, long key) {
      if (usesChunkSystem(level)) {
         this.enqueueUnique(this.dirtyChunkQueues, this.dirtyChunkQueueSets, dimId(level), key);
      }
   }

   private void markTrackedForScrub(ServerLevel level, long key) {
      if (usesChunkSystem(level)) {
         this.enqueueUnique(this.scrubChunkQueues, this.scrubChunkQueueSets, dimId(level), key);
      }
   }

   public boolean isKeresRevengeUnlocked(ServerLevel level) {
      return level == null ? false : this.keresRevengeUnlockedDimensions.contains(level.dimension().location());
   }

   public void unlockKeresRevenge(ServerLevel level) {
      if (level != null) {
         ResourceLocation dim = level.dimension().location();
         if (this.keresRevengeUnlockedDimensions.add(dim)) {
            this.setDirty();
         }
      }
   }

   private void pruneEmptyDimensionMapIfNeeded(ServerLevel level, Map<Long, DullingWorldData.DullingChunkInfo> map) {
      if (!level.dimension().equals(Level.OVERWORLD)) {
         if (map == null || map.isEmpty()) {
            ResourceLocation id = dimId(level);
            this.chunkInfoByDimension.remove(id);
            this.totalDullingChunksByDimension.remove(id);
         }
      }
   }

   private void applyTrackedInfo(
      ServerLevel level,
      ChunkPos chunkPos,
      Map<Long, DullingWorldData.DullingChunkInfo> map,
      long key,
      DullingWorldData.DullingChunkInfo info,
      boolean wasDulling
   ) {
      info.isDulling = info.dullBlockCount >= 64 || info.dullNodeCount > 0;
      if (this.isProtectedSpireChunk(level, key)) {
         info.isDulling = true;
      }

      if (!isTrackedInfo(info)) {
         map.remove(key);
         this.pruneEmptyDimensionMapIfNeeded(level, map);
      } else {
         map.put(key, info);
         this.markTrackedForScrub(level, key);
      }

      if (info.isDulling != wasDulling) {
         int totalBefore = this.getTotalFor(level);
         int totalAfter = totalBefore + (info.isDulling ? 1 : -1);
         if (totalAfter < 0) {
            totalAfter = 0;
         }

         this.setTotalFor(level, totalAfter);
         DullingPointsData points = DullingPointsData.get(level);
         if (info.isDulling) {
            points.addPoints(level, 5);
         } else {
            points.removePoints(level, 25);
         }

         this.updateAndGetCurrentInfectionTier(level);
         if (level.dimension().equals(Level.OVERWORLD)) {
            this.updateBossSequenceFromTotal(level);
            this.maybeTrySelectSpireChunk(level);
            this.syncChunkSkySheetWithRule(level, chunkPos, info);
            this.broadcastDullingStateChange(level, chunkPos, info.isDulling);
         }
      }

      this.setDirty();
   }

   private static boolean isAlwaysDulledDimension(ResourceLocation dim) {
      String p = dim.getPath();
      return "lost_interfold".equals(p) || "heart_of_the_dulling".equals(p) || "emptiness".equals(p);
   }

   public static boolean isFullyOwnedDimension(ResourceLocation dim) {
      return dim != null && isAlwaysDulledDimension(dim);
   }

   public static boolean usesChunkSystem(ServerLevel level) {
      ResourceLocation id = dimId(level);
      return !isAlwaysDulledDimension(id);
   }

   private Map<Long, DullingWorldData.DullingChunkInfo> getChunkMapFor(ServerLevel level, boolean createIfMissing) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         return this.chunkInfo;
      } else {
         ResourceLocation id = dimId(level);
         if (isAlwaysDulledDimension(id)) {
            return null;
         } else {
            return !createIfMissing ? this.chunkInfoByDimension.get(id) : this.chunkInfoByDimension.computeIfAbsent(id, d -> new HashMap<>());
         }
      }
   }

   private int getTotalFor(ServerLevel level) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         return this.totalDullingChunks;
      } else {
         ResourceLocation id = dimId(level);
         return isAlwaysDulledDimension(id) ? 0 : this.totalDullingChunksByDimension.getOrDefault(id, 0);
      }
   }

   private void setTotalFor(ServerLevel level, int newTotal) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         this.totalDullingChunks = newTotal;
      } else {
         ResourceLocation id = dimId(level);
         if (!isAlwaysDulledDimension(id)) {
            if (newTotal <= 0) {
               this.totalDullingChunksByDimension.remove(id);
            } else {
               this.totalDullingChunksByDimension.put(id, newTotal);
            }
         }
      }
   }

   public void onChunkLoad(ServerLevel level, LevelChunk chunk) {
      if (usesChunkSystem(level)) {
         this.updateBossSequenceFromTotal(level);
         this.maybeTrySelectSpireChunk(level);
         Map<Long, DullingWorldData.DullingChunkInfo> map = this.getChunkMapFor(level, false);
         if (map != null) {
            long key = chunk.getPos().toLong();
            DullingWorldData.DullingChunkInfo info = map.get(key);
            if (info != null) {
               this.markChunkDirty(level, key);
               this.markTrackedForScrub(level, key);
               if (level.dimension().equals(Level.OVERWORLD)) {
                  this.syncChunkSkySheetWithRule(level, chunk.getPos(), info);
               }
            }
         }
      }
   }

   public int getHighestTierAnnounced() {
      return this.highestTierAnnounced;
   }

   public void setHighestTierAnnounced(int tier) {
      if (this.highestTierAnnounced != tier) {
         this.highestTierAnnounced = tier;
         this.setDirty();
      }
   }

   private boolean isSkyDarknessAllowed(ServerLevel level) {
      return level != null
         && level.dimension().equals(Level.OVERWORLD)
         && level.dimensionType().hasSkyLight()
         && level.getGameRules().getBoolean(ThedullingModGameRules.DULLINGDARKNESS);
   }

   private boolean shouldSkySheetBeEnabled(ServerLevel level, DullingWorldData.DullingChunkInfo info) {
      return this.isSkyDarknessAllowed(level) && info != null && info.isDulling;
   }

   private void syncChunkSkySheetWithRule(ServerLevel level, ChunkPos pos, DullingWorldData.DullingChunkInfo info) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         if (level.dimensionType().hasSkyLight()) {
            this.queueSkySheet(pos, this.shouldSkySheetBeEnabled(level, info));
         }
      }
   }

   private void queueSkySheet(ChunkPos pos, boolean enable) {
      long key = pos.toLong();
      DullingWorldData.SkySheetTask task = this.skySheetTasks.get(key);
      if (task == null) {
         task = new DullingWorldData.SkySheetTask(key, enable);
         this.skySheetTasks.put(key, task);
      } else if (task.enable != enable) {
         task.restart(enable);
      }

      if (this.skySheetTaskQueueSet.add(key)) {
         this.skySheetTaskQueue.add(key);
      }
   }

   public void tickQueuedVisuals(ServerLevel level) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         if (level.dimensionType().hasSkyLight()) {
            if (!this.skySheetTaskQueue.isEmpty()) {
               int blockBudget = 4;
               int entriesThisTick = Math.min(8, this.skySheetTaskQueue.size());

               for (int i = 0; i < entriesThisTick && blockBudget > 0; i++) {
                  Long key = this.skySheetTaskQueue.poll();
                  if (key == null) {
                     break;
                  }

                  this.skySheetTaskQueueSet.remove(key);
                  DullingWorldData.SkySheetTask task = this.skySheetTasks.get(key);
                  if (task != null) {
                     ChunkPos pos = new ChunkPos(key);
                     if (level.getChunkSource().getChunkNow(pos.x, pos.z) == null) {
                        this.skySheetTasks.remove(key);
                     } else {
                        DullingWorldData.DullingChunkInfo info = this.chunkInfo.get(key);
                        boolean desiredEnable = this.shouldSkySheetBeEnabled(level, info);
                        if (task.enable != desiredEnable) {
                           task.restart(desiredEnable);
                        }

                        int used = this.tickSkySheetTask(level, pos, task, blockBudget);
                        blockBudget -= used;
                        if (task.cursor >= 256 && task.ticks >= 600) {
                           this.skySheetTasks.remove(key);
                        } else if (this.skySheetTaskQueueSet.add(key)) {
                           this.skySheetTaskQueue.add(key);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private int tickSkySheetTask(ServerLevel level, ChunkPos chunkPos, DullingWorldData.SkySheetTask task, int maxBlocks) {
      if (maxBlocks <= 0) {
         return 0;
      } else {
         task.ticks = Math.min(600, task.ticks + 1);
         int targetCursor = (int)((long)task.ticks * 256L / 600L);
         if (task.ticks >= 600) {
            targetCursor = 256;
         }

         int used;
         for (used = 0; task.cursor < targetCursor && used < maxBlocks; used++) {
            this.applyOneSkySheetBlock(level, chunkPos, task.cursor, task.enable);
            task.cursor++;
         }

         return used;
      }
   }

   private void applyOneSkySheetBlock(ServerLevel level, ChunkPos chunkPos, int orderIndex, boolean enable) {
      if (orderIndex >= 0 && orderIndex < 256) {
         int y = level.getMaxBuildHeight() - 1;
         int baseX = chunkPos.getMinBlockX();
         int baseZ = chunkPos.getMinBlockZ();
         int dx = SKY_SHEET_ORDER[orderIndex][0];
         int dz = SKY_SHEET_ORDER[orderIndex][1];
         BlockPos p = new BlockPos(baseX + dx, y, baseZ + dz);
         BlockState cur = level.getBlockState(p);
         if (enable) {
            if (cur.isAir()) {
               level.setBlock(p, ((Block)ThedullingModBlocks.DARKNESS.get()).defaultBlockState(), 2);
            }
         } else if (cur.is((Block)ThedullingModBlocks.DARKNESS.get())) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
         }
      }
   }

   public void onBlockChanged(ServerLevel level, BlockPos pos, BlockState oldState, BlockState newState) {
      if (usesChunkSystem(level)) {
         boolean oldDull = oldState.is(DULLBLOCK_TAG);
         boolean newDull = newState.is(DULLBLOCK_TAG);
         boolean oldIsNode = oldState.is((Block)ThedullingModBlocks.DULLNODE.get());
         boolean newIsNode = newState.is((Block)ThedullingModBlocks.DULLNODE.get());
         if (oldDull || newDull || oldIsNode || newIsNode) {
            ChunkPos chunkPos = new ChunkPos(pos);
            long key = chunkPos.toLong();
            Map<Long, DullingWorldData.DullingChunkInfo> map = this.getChunkMapFor(level, true);
            if (map != null) {
               DullingWorldData.DullingChunkInfo info = map.computeIfAbsent(key, k -> new DullingWorldData.DullingChunkInfo());
               boolean wasDulling = info.isDulling;
               if (oldDull && !newDull) {
                  info.dullBlockCount = Math.max(0, info.dullBlockCount - 1);
               } else if (!oldDull && newDull) {
                  info.dullBlockCount++;
               }

               if (oldIsNode && !newIsNode) {
                  info.dullNodeCount = Math.max(0, info.dullNodeCount - 1);
               } else if (!oldIsNode && newIsNode) {
                  info.dullNodeCount++;
               }

               this.applyTrackedInfo(level, chunkPos, map, key, info, wasDulling);
            }
         }
      }
   }

   public void onDullnodeHeartbeat(ServerLevel level, BlockPos pos) {
      if (usesChunkSystem(level)) {
         ChunkPos chunkPos = new ChunkPos(pos);
         long key = chunkPos.toLong();
         Map<Long, DullingWorldData.DullingChunkInfo> map = this.getChunkMapFor(level, true);
         if (map != null) {
            DullingWorldData.DullingChunkInfo info = map.computeIfAbsent(key, k -> new DullingWorldData.DullingChunkInfo());
            boolean wasDulling = info.isDulling;
            if (info.dullNodeCount <= 0) {
               info.dullNodeCount = 1;
               this.applyTrackedInfo(level, chunkPos, map, key, info, wasDulling);
            }
         }
      }
   }

   public boolean isSpireChunkSelected() {
      return this.spireChunkSelected;
   }

   public boolean isSpireActive() {
      return this.spireActive;
   }

   public long getSpireChunkKey() {
      return this.spireChunkKey;
   }

   public int getSpireCenterX() {
      return this.spireCenterX;
   }

   public int getSpireCenterZ() {
      return this.spireCenterZ;
   }

   public long getSpireSeed() {
      return this.spireSeed;
   }

   public int getSpireStage() {
      return this.spireStage;
   }

   public int getSpireCurrentY() {
      return this.spireCurrentY;
   }

   public int getSpireCylinderCursor() {
      return this.spireCylinderCursor;
   }

   public int getSpireRepairY() {
      return this.spireRepairY;
   }

   public int getSpireRepairCursor() {
      return this.spireRepairCursor;
   }

   public int getSpireCrownBaseY() {
      return this.spireCrownBaseY;
   }

   public int getSpireCrownY() {
      return this.spireCrownY;
   }

   public int getSpireCrownCursor() {
      return this.spireCrownCursor;
   }

   public long getSpireLastGrowthGameTime() {
      return this.spireLastGrowthGameTime;
   }

   public boolean isSpireBeaconActive() {
      return this.spireBeaconActive;
   }

   public void setSpireLastGrowthGameTime(long gameTime) {
      if (this.spireLastGrowthGameTime != gameTime) {
         this.spireLastGrowthGameTime = gameTime;
         this.setDirty();
      }
   }

   public void setSpireCylinderProgress(int currentY, int cylinderCursor) {
      if (this.spireCurrentY != currentY || this.spireCylinderCursor != cylinderCursor) {
         this.spireCurrentY = currentY;
         this.spireCylinderCursor = cylinderCursor;
         this.setDirty();
      }
   }

   public void setSpireRepairProgress(int repairY, int repairCursor) {
      if (this.spireRepairY != repairY || this.spireRepairCursor != repairCursor) {
         this.spireRepairY = repairY;
         this.spireRepairCursor = repairCursor;
         this.setDirty();
      }
   }

   public void setSpireCrownProgress(int crownY, int crownCursor) {
      if (this.spireCrownY != crownY || this.spireCrownCursor != crownCursor) {
         this.spireCrownY = crownY;
         this.spireCrownCursor = crownCursor;
         this.setDirty();
      }
   }

   public void enterSpireCrownStage(ServerLevel level, int crownBaseY) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         if (this.spireActive) {
            this.spireStage = 2;
            this.spireCrownBaseY = crownBaseY;
            this.spireCrownY = crownBaseY;
            this.spireCrownCursor = 0;
            this.setDirty();
            this.setSpireBeaconActive(level, true);
         }
      }
   }

   public void completeSpireGrowth(ServerLevel level) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         if (this.spireActive) {
            this.spireStage = 3;
            this.setDirty();
         }
      }
   }

   public void deactivateSpire(ServerLevel level) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         boolean wasActive = this.spireActive;
         this.setSpireBeaconActive(level, false);
         if (this.spireActive) {
            DullingSpireManager.releaseSpireChunks(level, this);
         }

         this.spireActive = false;
         this.spireStage = 0;
         this.setDirty();
         if (wasActive) {
            DullingPointsData points = DullingPointsData.get(level);
            int currentPoints = points.getPoints(level);
            if (currentPoints > 0) {
               int loss = Math.max(1, currentPoints / 5);
               points.removePoints(level, loss);
               this.updateAndGetCurrentInfectionTier(level);
            }
         }

         if (this.spireChunkSelected) {
            this.markChunkDirty(level, this.spireChunkKey);
         }
      }
   }

   private void setSpireBeaconActive(ServerLevel level, boolean active) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         if (this.spireBeaconActive != active) {
            this.spireBeaconActive = active;
            this.setDirty();
            if (active) {
               SpireBeaconS2CPacket.sendStartToAll(level, this);
            } else {
               SpireBeaconS2CPacket.sendStopToAll(level);
            }
         }
      }
   }

   public void resetSpireForTesting(ServerLevel level) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         if (this.spireActive) {
            DullingSpireManager.releaseSpireChunks(level, this);
         }

         this.spireChunkSelected = false;
         this.spireActive = false;
         this.spireChunkKey = 0L;
         this.spireCenterX = 0;
         this.spireCenterZ = 0;
         this.spireSeed = 0L;
         this.spireStage = 0;
         this.spireCurrentY = 0;
         this.spireCylinderCursor = 0;
         this.spireRepairY = 0;
         this.spireRepairCursor = 0;
         this.spireCrownBaseY = 0;
         this.spireCrownY = 0;
         this.spireCrownCursor = 0;
         this.spireLastGrowthGameTime = 0L;
         this.spireBeaconActive = false;
         this.setDirty();
      }
   }

   private boolean isProtectedSpireChunk(ServerLevel level, long key) {
      return level.dimension().equals(Level.OVERWORLD) && this.spireActive && this.spireChunkSelected && this.spireChunkKey == key;
   }

   public void maybeTrySelectSpireChunk(ServerLevel level) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         if (!this.spireChunkSelected) {
            if (this.totalDullingChunks >= 56) {
               if (!this.chunkInfo.isEmpty()) {
                  ArrayList<Long> keys = new ArrayList<>(this.chunkInfo.keySet());
                  Collections.sort(keys);

                  for (long key : keys) {
                     DullingWorldData.DullingChunkInfo center = this.chunkInfo.get(key);
                     if (center != null && center.isDulling) {
                        ChunkPos pos = new ChunkPos(key);
                        if (this.isOverworldChunkDullingRaw(pos.x, pos.z - 1)
                           && this.isOverworldChunkDullingRaw(pos.x, pos.z + 1)
                           && this.isOverworldChunkDullingRaw(pos.x + 1, pos.z)
                           && this.isOverworldChunkDullingRaw(pos.x - 1, pos.z)) {
                           this.selectSpireChunk(level, pos, key);
                           return;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isOverworldChunkDullingRaw(int chunkX, int chunkZ) {
      DullingWorldData.DullingChunkInfo info = this.chunkInfo.get(new ChunkPos(chunkX, chunkZ).toLong());
      return info != null && info.isDulling;
   }

   private void selectSpireChunk(ServerLevel level, ChunkPos pos, long key) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         if (!this.spireChunkSelected) {
            this.spireChunkSelected = true;
            this.spireActive = true;
            this.spireChunkKey = key;
            this.spireCenterX = pos.getMinBlockX() + 8;
            this.spireCenterZ = pos.getMinBlockZ() + 8;
            this.spireSeed = level.getSeed() ^ key ^ 6707848982216763998L;
            this.spireStage = 1;
            this.spireBeaconActive = false;
            this.spireCurrentY = level.getMinBuildHeight();
            this.spireCylinderCursor = 0;
            this.spireRepairY = level.getMinBuildHeight();
            this.spireRepairCursor = 0;
            this.spireCrownBaseY = 0;
            this.spireCrownY = 0;
            this.spireCrownCursor = 0;
            this.spireLastGrowthGameTime = level.getGameTime();
            DullingWorldData.DullingChunkInfo info = this.chunkInfo.computeIfAbsent(key, k -> new DullingWorldData.DullingChunkInfo());
            boolean wasDulling = info.isDulling;
            info.isDulling = true;
            if (!wasDulling) {
               this.totalDullingChunks++;
            }

            this.setDirty();
            if (level.getServer() != null) {
               Component msg = Component.literal("The spire is rising.").withStyle(style -> style.withColor(16711680));

               for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                  player.sendSystemMessage(msg);
               }
            }

            DullingSpireManager.forceLoadSpireChunks(level, this);
         }
      }
   }

   public boolean isChunkDulling(ChunkPos pos) {
      DullingWorldData.DullingChunkInfo info = this.chunkInfo.get(pos.toLong());
      return info != null && info.isDulling;
   }

   public int getTotalDullingChunks() {
      return this.totalDullingChunks;
   }

   public int getInfectionTier() {
      return clampTier(this.overworldCurrentInfectionTier, getDimensionTierCap(Level.OVERWORLD.location()));
   }

   private static int computeTierFromChunkCount(int c) {
      if (c >= 190) {
         return 6;
      } else if (c >= 145) {
         return 5;
      } else if (c >= 112) {
         return 4;
      } else if (c >= 88) {
         return 3;
      } else if (c >= 56) {
         return 2;
      } else {
         return c >= 24 ? 1 : 0;
      }
   }

   private static int computeTierFromPointCount(int points) {
      if (points >= 6000) {
         return 6;
      } else if (points >= 4000) {
         return 5;
      } else if (points >= 2500) {
         return 4;
      } else if (points >= 1500) {
         return 3;
      } else if (points >= 750) {
         return 2;
      } else {
         return points >= 250 ? 1 : 0;
      }
   }

   public static int getChunkRequirementForTier(int tier) {
      switch (tier) {
         case 0:
            return 0;
         case 1:
            return 24;
         case 2:
            return 56;
         case 3:
            return 88;
         case 4:
            return 112;
         case 5:
            return 145;
         case 6:
            return 190;
         default:
            return Integer.MAX_VALUE;
      }
   }

   public static int getPointRequirementForTier(int tier) {
      switch (tier) {
         case 0:
            return 0;
         case 1:
            return 250;
         case 2:
            return 750;
         case 3:
            return 1500;
         case 4:
            return 2500;
         case 5:
            return 4000;
         case 6:
            return 6000;
         default:
            return Integer.MAX_VALUE;
      }
   }

   private static int clampTier(int tier, int cap) {
      if (tier < 0) {
         return 0;
      } else {
         return tier > cap ? cap : tier;
      }
   }

   private int getStoredCurrentTierFor(ResourceLocation dimId) {
      return dimId.equals(Level.OVERWORLD.location()) ? this.overworldCurrentInfectionTier : this.currentInfectionTierByDimension.getOrDefault(dimId, 0);
   }

   private void setStoredCurrentTierFor(ResourceLocation dimId, int tier) {
      if (dimId.equals(Level.OVERWORLD.location())) {
         this.overworldCurrentInfectionTier = tier;
      } else {
         if (tier <= 0) {
            this.currentInfectionTierByDimension.remove(dimId);
         } else {
            this.currentInfectionTierByDimension.put(dimId, tier);
         }
      }
   }

   private long getNextTierIncreaseGameTimeFor(ResourceLocation dimId) {
      return dimId.equals(Level.OVERWORLD.location())
         ? this.overworldNextTierIncreaseGameTime
         : this.nextTierIncreaseGameTimeByDimension.getOrDefault(dimId, -1L);
   }

   private void setNextTierIncreaseGameTimeFor(ResourceLocation dimId, long gameTime) {
      if (dimId.equals(Level.OVERWORLD.location())) {
         this.overworldNextTierIncreaseGameTime = gameTime;
      } else {
         if (gameTime < 0L) {
            this.nextTierIncreaseGameTimeByDimension.remove(dimId);
         } else {
            this.nextTierIncreaseGameTimeByDimension.put(dimId, gameTime);
         }
      }
   }

   private int getTargetInfectionTierFor(ServerLevel level) {
      ResourceLocation id = dimId(level);
      if (isAlwaysDulledDimension(id)) {
         return 0;
      } else {
         int chunkTier = computeTierFromChunkCount(this.getTotalFor(level));
         int pointTier = computeTierFromPointCount(DullingPointsData.get(level).getPoints(level));
         int cap = getDimensionTierCap(id);
         return Math.min(Math.min(chunkTier, pointTier), cap);
      }
   }

   public int getChunkCountTargetInfectionTier(ServerLevel level) {
      ResourceLocation id = dimId(level);
      return isAlwaysDulledDimension(id) ? 0 : Math.min(computeTierFromChunkCount(this.getTotalFor(level)), getDimensionTierCap(id));
   }

   public int getPointTargetInfectionTier(ServerLevel level) {
      ResourceLocation id = dimId(level);
      return isAlwaysDulledDimension(id) ? 0 : Math.min(computeTierFromPointCount(DullingPointsData.get(level).getPoints(level)), getDimensionTierCap(id));
   }

   public int getTargetInfectionTier(ServerLevel level) {
      return this.getTargetInfectionTierFor(level);
   }

   private int updateAndGetCurrentInfectionTier(ServerLevel level) {
      ResourceLocation id = dimId(level);
      if (isAlwaysDulledDimension(id)) {
         return 0;
      } else {
         int cap = getDimensionTierCap(id);
         int targetTier = clampTier(this.getTargetInfectionTierFor(level), cap);
         int currentTier = clampTier(this.getStoredCurrentTierFor(id), cap);
         long nextAt = this.getNextTierIncreaseGameTimeFor(id);
         boolean throttleEnabled = level.getGameRules().getBoolean(ThedullingModGameRules.THROTTLED_DULLING_SPEED);
         if (!throttleEnabled) {
            if (currentTier != targetTier || nextAt != -1L) {
               this.setStoredCurrentTierFor(id, targetTier);
               this.setNextTierIncreaseGameTimeFor(id, -1L);
               this.setDirty();
            }

            return targetTier;
         } else {
            boolean changed = false;
            long now = level.getGameTime();
            if (currentTier > targetTier) {
               currentTier = targetTier;
               nextAt = -1L;
               changed = true;
            }

            if (currentTier < targetTier) {
               if (nextAt < 0L) {
                  nextAt = now + 72000L;
                  changed = true;
               }

               while (currentTier < targetTier && now >= nextAt) {
                  currentTier++;
                  changed = true;
                  if (currentTier < targetTier) {
                     nextAt += 72000L;
                  } else {
                     nextAt = -1L;
                  }
               }
            } else if (nextAt != -1L) {
               nextAt = -1L;
               changed = true;
            }

            if (changed) {
               this.setStoredCurrentTierFor(id, currentTier);
               this.setNextTierIncreaseGameTimeFor(id, nextAt);
               this.setDirty();
            }

            return currentTier;
         }
      }
   }

   public long getNextTierIncreaseGameTime(ServerLevel level) {
      this.updateAndGetCurrentInfectionTier(level);
      return this.getNextTierIncreaseGameTimeFor(dimId(level));
   }

   private static int getDimensionTierCap(ResourceLocation dimId) {
      if (dimId.equals(Level.NETHER.location())) {
         return 2;
      } else {
         return dimId.equals(Level.END.location()) ? 3 : 6;
      }
   }

   public int getInfectionTierCap(ServerLevel level) {
      return getDimensionTierCap(dimId(level));
   }

   public boolean isEclipseModeActive() {
      return this.eclipseModeActive;
   }

   public long getEclipseModeStartDay() {
      return this.eclipseModeStartDay;
   }

   public void setEclipseModeStartDay(long day) {
      if (this.eclipseModeStartDay != day) {
         this.eclipseModeStartDay = day;
         this.setDirty();
      }
   }

   public boolean areEclipseConsequencesTriggered() {
      return this.eclipseConsequencesTriggered;
   }

   public void setEclipseConsequencesTriggered(boolean triggered) {
      if (this.eclipseConsequencesTriggered != triggered) {
         this.eclipseConsequencesTriggered = triggered;
         this.setDirty();
      }
   }

   public boolean isChunkDulling(ServerLevel level, ChunkPos pos) {
      ResourceLocation id = dimId(level);
      if (isAlwaysDulledDimension(id)) {
         return false;
      } else if (level.dimension().equals(Level.OVERWORLD)) {
         return this.isChunkDulling(pos);
      } else {
         Map<Long, DullingWorldData.DullingChunkInfo> map = this.getChunkMapFor(level, false);
         if (map == null) {
            return false;
         } else {
            DullingWorldData.DullingChunkInfo info = map.get(pos.toLong());
            return info != null && info.isDulling;
         }
      }
   }

   public int getTotalDullingChunks(ServerLevel level) {
      return this.getTotalFor(level);
   }

   public int getInfectionTier(ServerLevel level) {
      return this.updateAndGetCurrentInfectionTier(level);
   }

   private float getChunkValue(Map<Long, DullingWorldData.DullingChunkInfo> map, long key) {
      if (map == null) {
         return 0.0F;
      } else {
         DullingWorldData.DullingChunkInfo info = map.get(key);
         if (info == null) {
            return 0.0F;
         } else if (info.dullNodeCount > 0) {
            return 1.0F;
         } else {
            float v = (float)info.dullBlockCount / 64.0F;
            if (v > 1.0F) {
               v = 1.0F;
            }

            if (v < 0.0F) {
               v = 0.0F;
            }

            return v;
         }
      }
   }

   public float getOwnershipScore(ChunkPos pos) {
      long selfKey = pos.toLong();
      float score = this.getChunkValue(this.chunkInfo, selfKey);
      ChunkPos north = new ChunkPos(pos.x, pos.z - 1);
      ChunkPos south = new ChunkPos(pos.x, pos.z + 1);
      ChunkPos east = new ChunkPos(pos.x + 1, pos.z);
      ChunkPos west = new ChunkPos(pos.x - 1, pos.z);
      score += 0.5F * this.getChunkValue(this.chunkInfo, north.toLong());
      score += 0.5F * this.getChunkValue(this.chunkInfo, south.toLong());
      score += 0.5F * this.getChunkValue(this.chunkInfo, east.toLong());
      return score + 0.5F * this.getChunkValue(this.chunkInfo, west.toLong());
   }

   public float getOwnershipScore(ServerLevel level, ChunkPos pos) {
      ResourceLocation id = dimId(level);
      if (isAlwaysDulledDimension(id)) {
         return 1.0F;
      } else if (level.dimension().equals(Level.OVERWORLD)) {
         return this.getOwnershipScore(pos);
      } else {
         Map<Long, DullingWorldData.DullingChunkInfo> map = this.getChunkMapFor(level, false);
         if (map == null) {
            return 0.0F;
         } else {
            long selfKey = pos.toLong();
            float score = this.getChunkValue(map, selfKey);
            ChunkPos north = new ChunkPos(pos.x, pos.z - 1);
            ChunkPos south = new ChunkPos(pos.x, pos.z + 1);
            ChunkPos east = new ChunkPos(pos.x + 1, pos.z);
            ChunkPos west = new ChunkPos(pos.x - 1, pos.z);
            score += 0.5F * this.getChunkValue(map, north.toLong());
            score += 0.5F * this.getChunkValue(map, south.toLong());
            score += 0.5F * this.getChunkValue(map, east.toLong());
            return score + 0.5F * this.getChunkValue(map, west.toLong());
         }
      }
   }

   public boolean isChunkOwned(ChunkPos pos) {
      return this.getOwnershipScore(pos) >= 1.0F;
   }

   public boolean isChunkOwned(ServerLevel level, ChunkPos pos) {
      ResourceLocation id = dimId(level);
      return isAlwaysDulledDimension(id) ? true : this.getOwnershipScore(level, pos) >= 1.0F;
   }

   private void scanChunk(ServerLevel level, LevelChunk chunk, DullingWorldData.DullingChunkInfo info) {
      info.dullBlockCount = 0;
      info.dullNodeCount = 0;
      info.isDulling = false;
      int minY = level.getMinBuildHeight();
      int maxY = level.getMaxBuildHeight();
      ChunkPos pos = chunk.getPos();
      int baseX = pos.getMinBlockX();
      int baseZ = pos.getMinBlockZ();
      MutableBlockPos mp = new MutableBlockPos();

      for (int y = minY; y < maxY; y++) {
         for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
               mp.set(baseX + x, y, baseZ + z);
               BlockState state = chunk.getBlockState(mp);
               if (state.is(DULLBLOCK_TAG)) {
                  info.dullBlockCount++;
               }

               if (state.is((Block)ThedullingModBlocks.DULLNODE.get())) {
                  info.dullNodeCount++;
               }
            }
         }
      }

      info.isDulling = info.dullBlockCount >= 64 || info.dullNodeCount > 0;
   }

   public void tickMaintenance(ServerLevel level) {
      if (usesChunkSystem(level)) {
         this.updateAndGetCurrentInfectionTier(level);
         if (level.dimension().equals(Level.OVERWORLD)) {
            this.maybeTrySelectSpireChunk(level);
            DullingSpireManager.tick(level);
         }

         if (level.dimension().equals(Level.OVERWORLD)) {
            this.tickQueuedVisuals(level);
         }

         ResourceLocation dim = dimId(level);

         for (int i = 0; i < 2; i++) {
            Long key = this.pollUnique(this.dirtyChunkQueues, this.dirtyChunkQueueSets, dim);
            if (key == null) {
               break;
            }

            ChunkPos pos = new ChunkPos(key);
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk != null) {
               this.recountDirtyChunk(level, chunk);
            }
         }

         if (level.getGameTime() % 20L == 0L) {
            for (int i = 0; i < 1; i++) {
               Long keyx = this.pollUnique(this.scrubChunkQueues, this.scrubChunkQueueSets, dim);
               if (keyx == null) {
                  break;
               }

               Map<Long, DullingWorldData.DullingChunkInfo> map = this.getChunkMapFor(level, false);
               if (map != null) {
                  DullingWorldData.DullingChunkInfo info = map.get(keyx);
                  if (info != null) {
                     ChunkPos pos = new ChunkPos(keyx);
                     LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
                     if (chunk != null) {
                        this.recountTrackedChunk(level, chunk);
                        map = this.getChunkMapFor(level, false);
                        if (map != null) {
                           DullingWorldData.DullingChunkInfo after = map.get(keyx);
                           if (after != null) {
                              this.markTrackedForScrub(level, keyx);
                              if (level.dimension().equals(Level.OVERWORLD)) {
                                 this.syncChunkSkySheetWithRule(level, pos, after);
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

   public void recountTrackedChunk(ServerLevel level, LevelChunk chunk) {
      if (usesChunkSystem(level)) {
         Map<Long, DullingWorldData.DullingChunkInfo> map = this.getChunkMapFor(level, false);
         if (map != null) {
            ChunkPos chunkPos = chunk.getPos();
            long key = chunkPos.toLong();
            DullingWorldData.DullingChunkInfo oldInfo = map.get(key);
            if (oldInfo != null) {
               int oldCount = oldInfo.dullBlockCount;
               int oldNodeCount = oldInfo.dullNodeCount;
               boolean wasDulling = oldInfo.isDulling;
               DullingWorldData.DullingChunkInfo rescanned = new DullingWorldData.DullingChunkInfo();
               this.scanChunk(level, chunk, rescanned);
               boolean changed = oldCount != rescanned.dullBlockCount || oldNodeCount != rescanned.dullNodeCount || wasDulling != rescanned.isDulling;
               if (!changed) {
                  this.markTrackedForScrub(level, key);
               } else {
                  this.applyTrackedInfo(level, chunkPos, map, key, rescanned, wasDulling);
               }
            }
         }
      }
   }

   public void recountDirtyChunk(ServerLevel level, LevelChunk chunk) {
      if (usesChunkSystem(level)) {
         Map<Long, DullingWorldData.DullingChunkInfo> map = this.getChunkMapFor(level, true);
         if (map != null) {
            ChunkPos chunkPos = chunk.getPos();
            long key = chunkPos.toLong();
            DullingWorldData.DullingChunkInfo oldInfo = map.get(key);
            boolean wasDulling = oldInfo != null && oldInfo.isDulling;
            DullingWorldData.DullingChunkInfo rescanned = new DullingWorldData.DullingChunkInfo();
            this.scanChunk(level, chunk, rescanned);
            boolean changed = oldInfo == null
               ? isTrackedInfo(rescanned)
               : oldInfo.dullBlockCount != rescanned.dullBlockCount
                  || oldInfo.dullNodeCount != rescanned.dullNodeCount
                  || oldInfo.isDulling != rescanned.isDulling;
            if (changed) {
               this.applyTrackedInfo(level, chunkPos, map, key, rescanned, wasDulling);
            } else {
               if (rescanned.isDulling || rescanned.dullBlockCount > 0 || rescanned.dullNodeCount > 0) {
                  this.markTrackedForScrub(level, key);
               }
            }
         }
      }
   }

   private void broadcastDullingStateChange(ServerLevel level, ChunkPos pos, boolean nowDulling) {
   }

   private void updateBossSequenceFromTotal(ServerLevel level) {
      if (level.dimension().equals(Level.OVERWORLD)) {
         if (!this.eclipseModeActive) {
            if (this.totalDullingChunks >= 200) {
               if (level.getServer() != null) {
                  AdapticonBossSequenceManager.setBossAvailable(level.getServer(), true);
               }
            }
         }
      }
   }

   public void activateEclipseMode() {
      if (!this.eclipseModeActive) {
         this.eclipseModeActive = true;
         this.setDirty();
         DullingTierAnnouncementHandler.queueEclipseModeAnnouncement();
      }
   }

   public void clearEclipseMode() {
      if (this.eclipseModeActive || this.eclipseModeStartDay != -1L || this.eclipseConsequencesTriggered) {
         this.eclipseModeActive = false;
         this.eclipseModeStartDay = -1L;
         this.eclipseConsequencesTriggered = false;
         this.setDirty();
         DullingTierAnnouncementHandler.cancelEclipseModeAnnouncement();
      }
   }

   public static class DullingChunkInfo {
      public int dullBlockCount = 0;
      public int dullNodeCount = 0;
      public boolean isDulling = false;
   }

   private static class SkySheetTask {
      final long key;
      boolean enable;
      int ticks;
      int cursor;

      SkySheetTask(long key, boolean enable) {
         this.key = key;
         this.enable = enable;
         this.ticks = 0;
         this.cursor = 0;
      }

      void restart(boolean enable) {
         this.enable = enable;
         this.ticks = 0;
         this.cursor = 0;
      }
   }
}
