package net.mcreator.thedulling;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public class BloodRainSavedData extends SavedData {
   public static final String DATA_NAME = "thedulling_blood_rain";
   public boolean active = false;

   public static BloodRainSavedData load(CompoundTag tag) {
      BloodRainSavedData data = new BloodRainSavedData();
      data.active = tag.getBoolean("Active");
      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putBoolean("Active", this.active);
      return tag;
   }

   public static BloodRainSavedData get(MinecraftServer server) {
      ServerLevel overworld = server.getLevel(Level.OVERWORLD);
      if (overworld == null) {
         throw new IllegalStateException("Cannot access Overworld BloodRainSavedData because the Overworld is null.");
      } else {
         return (BloodRainSavedData)overworld.getDataStorage().computeIfAbsent(BloodRainSavedData::load, BloodRainSavedData::new, "thedulling_blood_rain");
      }
   }
}
