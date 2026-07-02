package net.mcreator.thedulling.patience;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class PatienceSavedData extends SavedData {
   public static final String ID = "thedulling_patience";
   public final Map<UUID, PatienceSavedData.Entry> byPlayer = new HashMap<>();

   public CompoundTag save(CompoundTag root) {
      ListTag list = new ListTag();

      for (Map.Entry<UUID, PatienceSavedData.Entry> e : this.byPlayer.entrySet()) {
         CompoundTag t = new CompoundTag();
         t.putUUID("id", e.getKey());
         PatienceSavedData.Entry v = e.getValue();
         t.putInt("patience", v.patience);
         t.putInt("tier", v.tier);
         t.putLong("lastTick", v.lastTick);
         t.putLong("lastBaseSpawn", v.lastBaseSpawn);
         t.putLong("lastGlobalSpawn", v.lastGlobalSpawn);
         t.putString("stainUuid", v.stainUuid);
         list.add(t);
      }

      root.put("players", list);
      return root;
   }

   public static PatienceSavedData load(CompoundTag root) {
      PatienceSavedData d = new PatienceSavedData();

      for (Tag t0 : root.getList("players", 10)) {
         CompoundTag t = (CompoundTag)t0;
         UUID id = t.getUUID("id");
         PatienceSavedData.Entry v = new PatienceSavedData.Entry();
         v.patience = t.getInt("patience");
         v.tier = t.getInt("tier");
         v.lastTick = t.getLong("lastTick");
         v.lastBaseSpawn = t.getLong("lastBaseSpawn");
         v.lastGlobalSpawn = t.getLong("lastGlobalSpawn");
         v.stainUuid = t.getString("stainUuid");
         d.byPlayer.put(id, v);
      }

      return d;
   }

   public static PatienceSavedData get(ServerLevel level) {
      return (PatienceSavedData)level.getDataStorage().computeIfAbsent(PatienceSavedData::load, PatienceSavedData::new, "thedulling_patience");
   }

   public static class Entry {
      public int patience = 0;
      public int tier = 0;
      public long lastTick = 0L;
      public long lastBaseSpawn = 0L;
      public long lastGlobalSpawn = 0L;
      public String stainUuid = "";
   }
}
