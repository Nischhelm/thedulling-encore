package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public class GeneticCodeWorldData extends SavedData {
   private static final String DATA_NAME = "thedulling_genetic_codes";
   private static final String NBT_LIST = "Codes";
   private final Map<UUID, GeneticCodeWorldData.Entry> entries = new HashMap<>();

   public static GeneticCodeWorldData get(ServerLevel overworld) {
      return (GeneticCodeWorldData)overworld.getDataStorage()
         .computeIfAbsent(GeneticCodeWorldData::load, GeneticCodeWorldData::new, "thedulling_genetic_codes");
   }

   public static GeneticCodeWorldData load(CompoundTag tag) {
      GeneticCodeWorldData data = new GeneticCodeWorldData();
      ListTag list = tag.getList("Codes", 10);

      for (int i = 0; i < list.size(); i++) {
         CompoundTag e = list.getCompound(i);
         if (e.hasUUID("U")) {
            UUID u = e.getUUID("U");
            long exp = e.getLong("E");
            String name = e.getString("N");
            data.entries.put(u, new GeneticCodeWorldData.Entry(exp, name));
         }
      }

      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      ListTag list = new ListTag();

      for (Map.Entry<UUID, GeneticCodeWorldData.Entry> en : this.entries.entrySet()) {
         CompoundTag e = new CompoundTag();
         e.putUUID("U", en.getKey());
         e.putLong("E", en.getValue().expiresAtGameTime);
         e.putString("N", en.getValue().displayName);
         list.add(e);
      }

      tag.put("Codes", list);
      return tag;
   }

   public void addCodeForNineMinutes(ServerLevel overworld, UUID victimUuid, String displayName) {
      if (victimUuid != null) {
         this.cleanupExpired(overworld);
         long now = overworld.getGameTime();
         long expires = now + 10800L;
         this.entries.put(victimUuid, new GeneticCodeWorldData.Entry(expires, displayName));
         this.setDirty();
      }
   }

   public boolean isActive(ServerLevel overworld, UUID victimUuid) {
      if (victimUuid == null) {
         return false;
      } else {
         this.cleanupExpired(overworld);
         GeneticCodeWorldData.Entry e = this.entries.get(victimUuid);
         return e == null ? false : e.expiresAtGameTime > overworld.getGameTime();
      }
   }

   private void cleanupExpired(ServerLevel overworld) {
      long now = overworld.getGameTime();
      boolean changed = false;
      Iterator<Map.Entry<UUID, GeneticCodeWorldData.Entry>> it = this.entries.entrySet().iterator();

      while (it.hasNext()) {
         Map.Entry<UUID, GeneticCodeWorldData.Entry> en = it.next();
         if (en.getValue().expiresAtGameTime <= now) {
            it.remove();
            changed = true;
         }
      }

      if (changed) {
         this.setDirty();
      }
   }

   public static GeneticCodeWorldData getGlobal(ServerLevel anyLevel) {
      ServerLevel overworld = anyLevel.getServer().getLevel(Level.OVERWORLD);
      return overworld == null ? null : get(overworld);
   }

   public static boolean isActiveGlobal(ServerLevel anyLevel, UUID victimUuid) {
      ServerLevel overworld = anyLevel.getServer().getLevel(Level.OVERWORLD);
      return overworld == null ? false : get(overworld).isActive(overworld, victimUuid);
   }

   private static class Entry {
      long expiresAtGameTime;
      String displayName;

      Entry(long expiresAtGameTime, String displayName) {
         this.expiresAtGameTime = expiresAtGameTime;
         this.displayName = displayName == null ? "" : displayName;
      }
   }
}
