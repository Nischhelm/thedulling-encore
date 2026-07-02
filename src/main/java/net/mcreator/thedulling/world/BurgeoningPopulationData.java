package net.mcreator.thedulling.world;

import net.mcreator.thedulling.entity.BurgeoningEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public class BurgeoningPopulationData extends SavedData {
   public static final int GLOBAL_MAX_BURGEONING = 50;
   private static final String DATA_NAME = "thedulling_burgeoning_population";
   private static final String COUNTED_NBT_KEY = "thedulling_burgeoning_counted";
   private int activeBurgeoningCount = 0;

   public static BurgeoningPopulationData load(CompoundTag tag) {
      BurgeoningPopulationData data = new BurgeoningPopulationData();
      data.activeBurgeoningCount = Math.max(0, tag.getInt("ActiveBurgeoningCount"));
      return data;
   }

   public static BurgeoningPopulationData get(ServerLevel level) {
      ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
      return overworld == null
         ? new BurgeoningPopulationData()
         : (BurgeoningPopulationData)overworld.getDataStorage()
            .computeIfAbsent(BurgeoningPopulationData::load, BurgeoningPopulationData::new, "thedulling_burgeoning_population");
   }

   public int getActiveBurgeoningCount() {
      return this.activeBurgeoningCount;
   }

   public boolean canSpawnMore() {
      return this.activeBurgeoningCount < 50;
   }

   public void registerBurgeoning(BurgeoningEntity entity) {
      if (entity != null) {
         CompoundTag data = entity.getPersistentData();
         if (!data.getBoolean("thedulling_burgeoning_counted")) {
            data.putBoolean("thedulling_burgeoning_counted", true);
            this.activeBurgeoningCount++;
            this.setDirty();
         }
      }
   }

   public void unregisterBurgeoning(BurgeoningEntity entity) {
      if (entity != null) {
         CompoundTag data = entity.getPersistentData();
         if (data.getBoolean("thedulling_burgeoning_counted")) {
            data.putBoolean("thedulling_burgeoning_counted", false);
            this.activeBurgeoningCount = Math.max(0, this.activeBurgeoningCount - 1);
            this.setDirty();
         }
      }
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putInt("ActiveBurgeoningCount", this.activeBurgeoningCount);
      return tag;
   }
}
