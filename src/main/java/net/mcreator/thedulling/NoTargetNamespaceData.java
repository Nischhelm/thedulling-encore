package net.mcreator.thedulling;

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

public class NoTargetNamespaceData extends SavedData {
   private static final String DATA_NAME = "thedulling_no_target_namespaces";
   private static final String TAG_NAMESPACES = "Namespaces";
   private final Set<String> blockedNamespaces = new HashSet<>();

   public static NoTargetNamespaceData load(CompoundTag tag) {
      NoTargetNamespaceData data = new NoTargetNamespaceData();
      ListTag list = tag.getList("Namespaces", 8);

      for (int i = 0; i < list.size(); i++) {
         String ns = list.getString(i);
         if (ns != null && !ns.isBlank()) {
            data.blockedNamespaces.add(ns.toLowerCase(Locale.ROOT));
         }
      }

      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      ListTag list = new ListTag();

      for (String ns : this.blockedNamespaces) {
         list.add(StringTag.valueOf(ns));
      }

      tag.put("Namespaces", list);
      return tag;
   }

   public static NoTargetNamespaceData get(ServerLevel level) {
      ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
      if (overworld == null) {
         throw new IllegalStateException("Overworld is unavailable");
      } else {
         return (NoTargetNamespaceData)overworld.getDataStorage()
            .computeIfAbsent(NoTargetNamespaceData::load, NoTargetNamespaceData::new, "thedulling_no_target_namespaces");
      }
   }

   public static boolean addNamespace(ServerLevel level, String namespace) {
      String ns = normalize(namespace);
      if (ns == null) {
         return false;
      } else {
         NoTargetNamespaceData data = get(level);
         boolean changed = data.blockedNamespaces.add(ns);
         if (changed) {
            data.setDirty();
         }

         return changed;
      }
   }

   public static boolean removeNamespace(ServerLevel level, String namespace) {
      String ns = normalize(namespace);
      if (ns == null) {
         return false;
      } else {
         NoTargetNamespaceData data = get(level);
         boolean changed = data.blockedNamespaces.remove(ns);
         if (changed) {
            data.setDirty();
         }

         return changed;
      }
   }

   public static boolean contains(ServerLevel level, String namespace) {
      String ns = normalize(namespace);
      return ns == null ? false : get(level).blockedNamespaces.contains(ns);
   }

   public static Set<String> getAll(ServerLevel level) {
      return Collections.unmodifiableSet(get(level).blockedNamespaces);
   }

   public static boolean isEntityBlocked(Level level, Entity entity) {
      if (entity == null) {
         return false;
      } else if (entity.getType() == EntityType.ARMOR_STAND) {
         return true;
      } else if (level instanceof ServerLevel serverLevel) {
         ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
         return key == null ? false : contains(serverLevel, key.getNamespace());
      } else {
         return false;
      }
   }

   public static String normalize(String namespace) {
      if (namespace == null) {
         return null;
      } else {
         String ns = namespace.trim().toLowerCase(Locale.ROOT);
         if (ns.isEmpty()) {
            return null;
         } else {
            return !ns.matches("[a-z0-9_.-]+") ? null : ns;
         }
      }
   }

   public static boolean isKnownNamespace(MinecraftServer server, String namespace) {
      String ns = normalize(namespace);
      if (ns == null) {
         return false;
      } else {
         return "minecraft".equals(ns) ? true : ModList.get().getMods().stream().anyMatch(mod -> ns.equals(mod.getModId()));
      }
   }
}
