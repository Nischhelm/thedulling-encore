package net.mcreator.thedulling.world;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.registries.ForgeRegistries;

public class CosmicGoldMemoryData extends SavedData {
   public static final String DATA_NAME = "thedulling_cosmic_gold_memory";
   private final Map<String, Integer> killCounts = new HashMap<>();

   public static CosmicGoldMemoryData load(CompoundTag tag) {
      CosmicGoldMemoryData data = new CosmicGoldMemoryData();
      CompoundTag killsTag = tag.getCompound("Kills");

      for (String key : killsTag.getAllKeys()) {
         data.killCounts.put(key, killsTag.getInt(key));
      }

      return data;
   }

   public static CosmicGoldMemoryData get(ServerLevel level) {
      ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
      if (overworld == null) {
         overworld = level;
      }

      return (CosmicGoldMemoryData)overworld.getDataStorage()
         .computeIfAbsent(CosmicGoldMemoryData::load, CosmicGoldMemoryData::new, "thedulling_cosmic_gold_memory");
   }

   public CompoundTag save(CompoundTag tag) {
      CompoundTag killsTag = new CompoundTag();

      for (Entry<String, Integer> entry : this.killCounts.entrySet()) {
         killsTag.putInt(entry.getKey(), entry.getValue());
      }

      tag.put("Kills", killsTag);
      return tag;
   }

   private static String getEntityKey(EntityType<?> type) {
      ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(type);
      return id != null ? id.toString() : "minecraft:pig";
   }

   public int getKills(EntityType<?> type) {
      return this.killCounts.getOrDefault(getEntityKey(type), 0);
   }

   public int addKill(EntityType<?> type) {
      String key = getEntityKey(type);
      int updated = this.killCounts.getOrDefault(key, 0) + 1;
      this.killCounts.put(key, updated);
      this.setDirty();
      return updated;
   }

   public int getBonusAgainst(EntityType<?> type) {
      return getBonusFromTotalKills(this.getKills(type));
   }

   public int getNextThresholdTotal(EntityType<?> type) {
      return getNextThresholdTotalForKills(this.getKills(type));
   }

   public static int getBonusFromTotalKills(int totalKills) {
      int bonus = 0;
      int spent = 0;

      for (int nextCost = 50; totalKills >= spent + nextCost; bonus++) {
         spent += nextCost;
         nextCost += 50;
      }

      return bonus;
   }

   public static int getTotalKillsRequiredForBonus(int bonusLevel) {
      return 25 * bonusLevel * (bonusLevel + 1);
   }

   public static int getNextThresholdTotalForKills(int totalKills) {
      int currentBonus = getBonusFromTotalKills(totalKills);
      return getTotalKillsRequiredForBonus(currentBonus + 1);
   }

   public static int getCurrentTierProgress(int totalKills) {
      int currentBonus = getBonusFromTotalKills(totalKills);
      int tierStart = getTotalKillsRequiredForBonus(currentBonus);
      return totalKills - tierStart;
   }

   public static int getCurrentTierRequirement(int totalKills) {
      int currentBonus = getBonusFromTotalKills(totalKills);
      return 50 * (currentBonus + 1);
   }
}
