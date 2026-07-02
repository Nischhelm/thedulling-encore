package net.mcreator.thedulling;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class OneTimeStructureData extends SavedData {
   private static final String NAME = "thedulling_one_time_structures";
   public boolean placed_sacreligious_altar = false;

   public static OneTimeStructureData load(CompoundTag tag) {
      OneTimeStructureData data = new OneTimeStructureData();
      data.placed_sacreligious_altar = tag.getBoolean("placed_sacreligious_altar");
      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putBoolean("placed_sacreligious_altar", this.placed_sacreligious_altar);
      return tag;
   }

   public static OneTimeStructureData get(ServerLevel level) {
      return (OneTimeStructureData)level.getDataStorage()
         .computeIfAbsent(OneTimeStructureData::load, OneTimeStructureData::new, "thedulling_one_time_structures");
   }
}
