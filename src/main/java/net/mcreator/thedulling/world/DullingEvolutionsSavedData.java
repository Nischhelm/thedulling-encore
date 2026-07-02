package net.mcreator.thedulling.world;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class DullingEvolutionsSavedData extends SavedData {
   private static final String DATA_NAME = "thedulling_evolutions";
   public int evolutionPoints = 0;
   public final Set<String> unlocked = new HashSet<>();

   public static DullingEvolutionsSavedData get(MinecraftServer server) {
      ServerLevel overworld = server.overworld();
      return (DullingEvolutionsSavedData)overworld.getDataStorage()
         .computeIfAbsent(DullingEvolutionsSavedData::load, DullingEvolutionsSavedData::new, "thedulling_evolutions");
   }

   public static DullingEvolutionsSavedData load(CompoundTag tag) {
      DullingEvolutionsSavedData data = new DullingEvolutionsSavedData();
      data.evolutionPoints = tag.getInt("evolutionPoints");
      ListTag list = tag.getList("unlocked", 8);

      for (int i = 0; i < list.size(); i++) {
         data.unlocked.add(list.getString(i));
      }

      if (tag.contains("fireAdapted") && tag.getBoolean("fireAdapted")) {
         data.unlocked.add("fire_adapted");
      }

      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putInt("evolutionPoints", this.evolutionPoints);
      ListTag list = new ListTag();

      for (String id : this.unlocked) {
         list.add(StringTag.valueOf(id));
      }

      tag.put("unlocked", list);
      return tag;
   }
}
