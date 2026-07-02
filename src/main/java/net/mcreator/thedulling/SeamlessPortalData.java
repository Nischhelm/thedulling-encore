package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public class SeamlessPortalData extends SavedData {
   private static final String DATA_NAME = "thedulling_seamless_portals";
   private final Map<SeamlessPortalData.PortalRef, SeamlessPortalData.PortalRef> links = new HashMap<>();
   private final Map<SeamlessPortalData.PortalRef, SeamlessPortalData.TemporaryPortal> temporaryPortals = new HashMap<>();
   private final Map<SeamlessPortalData.PortalRef, SeamlessPortalData.PortalFlags> portalFlags = new HashMap<>();

   public static SeamlessPortalData get(MinecraftServer server) {
      ServerLevel overworld = server.getLevel(Level.OVERWORLD);
      if (overworld == null) {
         throw new IllegalStateException("Overworld missing; cannot load SeamlessPortalData.");
      } else {
         return (SeamlessPortalData)overworld.getDataStorage()
            .computeIfAbsent(SeamlessPortalData::load, SeamlessPortalData::new, "thedulling_seamless_portals");
      }
   }

   public static SeamlessPortalData load(CompoundTag tag) {
      SeamlessPortalData data = new SeamlessPortalData();
      ListTag list = tag.getList("Links", 10);

      for (int i = 0; i < list.size(); i++) {
         CompoundTag entry = list.getCompound(i);
         SeamlessPortalData.PortalRef a = readRef(entry.getCompound("A"));
         SeamlessPortalData.PortalRef b = readRef(entry.getCompound("B"));
         if (a != null && b != null) {
            data.links.put(a, b);
            data.links.put(b, a);
         }
      }

      ListTag temporaryList = tag.getList("TemporaryPortals", 10);

      for (int ix = 0; ix < temporaryList.size(); ix++) {
         CompoundTag entry = temporaryList.getCompound(ix);
         SeamlessPortalData.PortalRef ref = readRef(entry.getCompound("Portal"));
         if (ref != null) {
            long expireAt = entry.getLong("ExpireAtGameTime");
            boolean destroyBlock = !entry.contains("DestroyBlock") || entry.getBoolean("DestroyBlock");
            boolean unlinkOnExpire = !entry.contains("UnlinkOnExpire") || entry.getBoolean("UnlinkOnExpire");
            data.temporaryPortals.put(ref, new SeamlessPortalData.TemporaryPortal(expireAt, destroyBlock, unlinkOnExpire));
         }
      }

      ListTag flagsList = tag.getList("PortalFlags", 10);

      for (int ixx = 0; ixx < flagsList.size(); ixx++) {
         CompoundTag entry = flagsList.getCompound(ixx);
         SeamlessPortalData.PortalRef ref = readRef(entry.getCompound("Portal"));
         if (ref != null) {
            boolean privatePortal = entry.getBoolean("PrivatePortal");
            if (privatePortal) {
               data.portalFlags.put(ref, new SeamlessPortalData.PortalFlags(true));
            }
         }
      }

      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      ListTag list = new ListTag();
      ArrayList<SeamlessPortalData.PortalRef> alreadySaved = new ArrayList<>();

      for (Entry<SeamlessPortalData.PortalRef, SeamlessPortalData.PortalRef> entry : this.links.entrySet()) {
         SeamlessPortalData.PortalRef a = entry.getKey();
         SeamlessPortalData.PortalRef b = entry.getValue();
         if (!alreadySaved.contains(a) && !alreadySaved.contains(b)) {
            CompoundTag linkTag = new CompoundTag();
            linkTag.put("A", writeRef(a));
            linkTag.put("B", writeRef(b));
            list.add(linkTag);
            alreadySaved.add(a);
            alreadySaved.add(b);
         }
      }

      tag.put("Links", list);
      ListTag temporaryList = new ListTag();

      for (Entry<SeamlessPortalData.PortalRef, SeamlessPortalData.TemporaryPortal> entryx : this.temporaryPortals.entrySet()) {
         CompoundTag temporaryTag = new CompoundTag();
         temporaryTag.put("Portal", writeRef(entryx.getKey()));
         temporaryTag.putLong("ExpireAtGameTime", entryx.getValue().expireAtGameTime());
         temporaryTag.putBoolean("DestroyBlock", entryx.getValue().destroyBlock());
         temporaryTag.putBoolean("UnlinkOnExpire", entryx.getValue().unlinkOnExpire());
         temporaryList.add(temporaryTag);
      }

      tag.put("TemporaryPortals", temporaryList);
      ListTag flagsList = new ListTag();

      for (Entry<SeamlessPortalData.PortalRef, SeamlessPortalData.PortalFlags> entryx : this.portalFlags.entrySet()) {
         CompoundTag flagsTag = new CompoundTag();
         flagsTag.put("Portal", writeRef(entryx.getKey()));
         flagsTag.putBoolean("PrivatePortal", entryx.getValue().privatePortal());
         flagsList.add(flagsTag);
      }

      tag.put("PortalFlags", flagsList);
      return tag;
   }

   public void link(ServerLevel level, BlockPos a, BlockPos b) {
      ResourceLocation dim = level.dimension().location();
      SeamlessPortalData.PortalRef refA = new SeamlessPortalData.PortalRef(dim, a.immutable());
      SeamlessPortalData.PortalRef refB = new SeamlessPortalData.PortalRef(dim, b.immutable());
      this.unlinkLinksOnly(refA);
      this.unlinkLinksOnly(refB);
      this.links.put(refA, refB);
      this.links.put(refB, refA);
      this.setDirty();
   }

   public void unlink(ServerLevel level, BlockPos pos) {
      this.unlink(new SeamlessPortalData.PortalRef(level.dimension().location(), pos.immutable()));
   }

   public void unlink(SeamlessPortalData.PortalRef ref) {
      boolean changed = this.unlinkLinksOnly(ref);
      changed |= this.clearPortalMetadata(ref);
      if (changed) {
         this.setDirty();
      }
   }

   private boolean unlinkLinksOnly(SeamlessPortalData.PortalRef ref) {
      boolean changed = false;
      SeamlessPortalData.PortalRef linked = this.links.remove(ref);
      if (linked != null) {
         this.links.remove(linked);
         changed = true;
      }

      Iterator<Entry<SeamlessPortalData.PortalRef, SeamlessPortalData.PortalRef>> iterator = this.links.entrySet().iterator();

      while (iterator.hasNext()) {
         Entry<SeamlessPortalData.PortalRef, SeamlessPortalData.PortalRef> entry = iterator.next();
         if (Objects.equals(entry.getKey(), ref) || Objects.equals(entry.getValue(), ref)) {
            iterator.remove();
            changed = true;
         }
      }

      return changed;
   }

   public boolean clearPortalMetadata(SeamlessPortalData.PortalRef ref) {
      boolean changed = false;
      if (this.temporaryPortals.remove(ref) != null) {
         changed = true;
      }

      if (this.portalFlags.remove(ref) != null) {
         changed = true;
      }

      return changed;
   }

   public SeamlessPortalData.PortalRef getLinked(ServerLevel level, BlockPos pos) {
      return this.links.get(new SeamlessPortalData.PortalRef(level.dimension().location(), pos.immutable()));
   }

   public List<Entry<SeamlessPortalData.PortalRef, SeamlessPortalData.PortalRef>> linksInDimension(ResourceLocation dimension) {
      List<Entry<SeamlessPortalData.PortalRef, SeamlessPortalData.PortalRef>> result = new ArrayList<>();

      for (Entry<SeamlessPortalData.PortalRef, SeamlessPortalData.PortalRef> entry : this.links.entrySet()) {
         if (entry.getKey().dimension().equals(dimension)) {
            result.add(entry);
         }
      }

      return result;
   }

   public void setTemporary(ServerLevel level, BlockPos pos, long expireAtGameTime, boolean destroyBlock, boolean unlinkOnExpire) {
      SeamlessPortalData.PortalRef ref = new SeamlessPortalData.PortalRef(level.dimension().location(), pos.immutable());
      this.temporaryPortals.put(ref, new SeamlessPortalData.TemporaryPortal(expireAtGameTime, destroyBlock, unlinkOnExpire));
      this.setDirty();
   }

   public void clearTemporary(ServerLevel level, BlockPos pos) {
      SeamlessPortalData.PortalRef ref = new SeamlessPortalData.PortalRef(level.dimension().location(), pos.immutable());
      if (this.temporaryPortals.remove(ref) != null) {
         this.setDirty();
      }
   }

   public void removeTemporary(SeamlessPortalData.PortalRef ref) {
      if (this.temporaryPortals.remove(ref) != null) {
         this.setDirty();
      }
   }

   public SeamlessPortalData.TemporaryPortal getTemporary(SeamlessPortalData.PortalRef ref) {
      return this.temporaryPortals.get(ref);
   }

   public List<SeamlessPortalData.PortalRef> getExpiredTemporaryPortals(ResourceLocation dimension, long gameTime) {
      List<SeamlessPortalData.PortalRef> result = new ArrayList<>();

      for (Entry<SeamlessPortalData.PortalRef, SeamlessPortalData.TemporaryPortal> entry : this.temporaryPortals.entrySet()) {
         if (entry.getKey().dimension().equals(dimension) && entry.getValue().expireAtGameTime() <= gameTime) {
            result.add(entry.getKey());
         }
      }

      return result;
   }

   public void setPrivate(ServerLevel level, BlockPos pos, boolean privatePortal) {
      SeamlessPortalData.PortalRef ref = new SeamlessPortalData.PortalRef(level.dimension().location(), pos.immutable());
      if (privatePortal) {
         this.portalFlags.put(ref, new SeamlessPortalData.PortalFlags(true));
      } else {
         this.portalFlags.remove(ref);
      }

      this.setDirty();
   }

   public boolean isPrivate(ServerLevel level, BlockPos pos) {
      return this.isPrivate(new SeamlessPortalData.PortalRef(level.dimension().location(), pos.immutable()));
   }

   public boolean isPrivate(SeamlessPortalData.PortalRef ref) {
      SeamlessPortalData.PortalFlags flags = this.portalFlags.get(ref);
      return flags != null && flags.privatePortal();
   }

   private static CompoundTag writeRef(SeamlessPortalData.PortalRef ref) {
      CompoundTag tag = new CompoundTag();
      tag.putString("Dimension", ref.dimension().toString());
      tag.putInt("X", ref.pos().getX());
      tag.putInt("Y", ref.pos().getY());
      tag.putInt("Z", ref.pos().getZ());
      return tag;
   }

   private static SeamlessPortalData.PortalRef readRef(CompoundTag tag) {
      ResourceLocation dim = ResourceLocation.tryParse(tag.getString("Dimension"));
      if (dim == null) {
         return null;
      } else {
         BlockPos pos = new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"));
         return new SeamlessPortalData.PortalRef(dim, pos);
      }
   }

   public static record PortalFlags(boolean privatePortal) {
   }

   public static record PortalRef(ResourceLocation dimension, BlockPos pos) {
      public PortalRef(ResourceLocation dimension, BlockPos pos) {
         pos = pos.immutable();
         this.dimension = dimension;
         this.pos = pos;
      }
   }

   public static record TemporaryPortal(long expireAtGameTime, boolean destroyBlock, boolean unlinkOnExpire) {
   }
}
