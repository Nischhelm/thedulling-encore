package net.mcreator.thedulling.base;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

public class BaseIndexSavedData extends SavedData {
   public static final String ID = "thedulling_base_index";
   public final Map<UUID, Map<Long, BaseIndexSavedData.ChunkStats>> perPlayer = new HashMap<>();
   public final Map<UUID, BlockPos> bedSpawns = new HashMap<>();
   public final Map<UUID, BlockPos> baseCenters = new HashMap<>();
   public final Map<String, Map<UUID, BlockPos>> baseCentersPerDim = new HashMap<>();

   public CompoundTag save(CompoundTag root) {
      ListTag beds = new ListTag();

      for (Entry<UUID, BlockPos> e : this.bedSpawns.entrySet()) {
         CompoundTag t = new CompoundTag();
         t.putUUID("id", e.getKey());
         t.putInt("bx", e.getValue().getX());
         t.putInt("by", e.getValue().getY());
         t.putInt("bz", e.getValue().getZ());
         beds.add(t);
      }

      root.put("beds", beds);
      beds = new ListTag();

      for (Entry<UUID, BlockPos> e : this.baseCenters.entrySet()) {
         CompoundTag t = new CompoundTag();
         t.putUUID("id", e.getKey());
         t.putInt("cx", e.getValue().getX());
         t.putInt("cy", e.getValue().getY());
         t.putInt("cz", e.getValue().getZ());
         beds.add(t);
      }

      root.put("centers", beds);
      beds = new ListTag();

      for (Entry<String, Map<UUID, BlockPos>> dimEntry : this.baseCentersPerDim.entrySet()) {
         CompoundTag dimTag = new CompoundTag();
         dimTag.putString("dim", dimEntry.getKey());
         ListTag players = new ListTag();

         for (Entry<UUID, BlockPos> e : dimEntry.getValue().entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("id", e.getKey());
            t.putInt("cx", e.getValue().getX());
            t.putInt("cy", e.getValue().getY());
            t.putInt("cz", e.getValue().getZ());
            players.add(t);
         }

         dimTag.put("players", players);
         beds.add(dimTag);
      }

      root.put("centers_per_dim", beds);
      beds = new ListTag();

      for (Entry<UUID, Map<Long, BaseIndexSavedData.ChunkStats>> pe : this.perPlayer.entrySet()) {
         CompoundTag p = new CompoundTag();
         p.putUUID("id", pe.getKey());
         ListTag chunks = new ListTag();

         for (Entry<Long, BaseIndexSavedData.ChunkStats> ce : pe.getValue().entrySet()) {
            CompoundTag c = ce.getValue().save();
            c.putLong("ckey", ce.getKey());
            chunks.add(c);
         }

         p.put("chunks", chunks);
         beds.add(p);
      }

      root.put("players", beds);
      return root;
   }

   public static BaseIndexSavedData load(CompoundTag root) {
      BaseIndexSavedData d = new BaseIndexSavedData();

      for (Tag t0 : root.getList("beds", 10)) {
         CompoundTag t = (CompoundTag)t0;
         d.bedSpawns.put(t.getUUID("id"), new BlockPos(t.getInt("bx"), t.getInt("by"), t.getInt("bz")));
      }

      for (Tag t0 : root.getList("centers", 10)) {
         CompoundTag t = (CompoundTag)t0;
         d.baseCenters.put(t.getUUID("id"), new BlockPos(t.getInt("cx"), t.getInt("cy"), t.getInt("cz")));
      }

      for (Tag dim0 : root.getList("centers_per_dim", 10)) {
         CompoundTag dimTag = (CompoundTag)dim0;
         String dim = dimTag.getString("dim");
         Map<UUID, BlockPos> map = new HashMap<>();

         for (Tag t0 : dimTag.getList("players", 10)) {
            CompoundTag t = (CompoundTag)t0;
            map.put(t.getUUID("id"), new BlockPos(t.getInt("cx"), t.getInt("cy"), t.getInt("cz")));
         }

         d.baseCentersPerDim.put(dim, map);
      }

      for (Tag t0 : root.getList("players", 10)) {
         CompoundTag p = (CompoundTag)t0;
         UUID id = p.getUUID("id");
         Map<Long, BaseIndexSavedData.ChunkStats> cmap = new HashMap<>();

         for (Tag c0 : p.getList("chunks", 10)) {
            CompoundTag c = (CompoundTag)c0;
            long ck = c.getLong("ckey");
            cmap.put(ck, BaseIndexSavedData.ChunkStats.load(c));
         }

         d.perPlayer.put(id, cmap);
      }

      return d;
   }

   public static BaseIndexSavedData get(ServerLevel level) {
      return (BaseIndexSavedData)level.getServer()
         .overworld()
         .getDataStorage()
         .computeIfAbsent(BaseIndexSavedData::load, BaseIndexSavedData::new, "thedulling_base_index");
   }

   public static long chunkKey(BlockPos pos) {
      return new ChunkPos(pos).toLong();
   }

   public static long chunkKey(ChunkPos cp) {
      return cp.toLong();
   }

   public static String dimKey(ServerLevel lvl) {
      ResourceLocation rl = lvl.dimension().location();
      return rl.toString();
   }

   public static class ChunkStats {
      public long placedTotal = 0L;
      public long housePlaced = 0L;
      public long presenceTicks = 0L;
      public long lastTouched = 0L;

      public CompoundTag save() {
         CompoundTag t = new CompoundTag();
         t.putLong("placedTotal", this.placedTotal);
         t.putLong("housePlaced", this.housePlaced);
         t.putLong("presenceTicks", this.presenceTicks);
         t.putLong("lastTouched", this.lastTouched);
         return t;
      }

      public static BaseIndexSavedData.ChunkStats load(CompoundTag t) {
         BaseIndexSavedData.ChunkStats s = new BaseIndexSavedData.ChunkStats();
         s.placedTotal = t.getLong("placedTotal");
         s.housePlaced = t.getLong("housePlaced");
         s.presenceTicks = t.getLong("presenceTicks");
         s.lastTouched = t.getLong("lastTouched");
         return s;
      }
   }
}
