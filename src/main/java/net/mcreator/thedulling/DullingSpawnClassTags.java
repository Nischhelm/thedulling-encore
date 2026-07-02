package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public final class DullingSpawnClassTags {
   public static final String[] ATTACK_CLASSES = new String[]{"artillery", "assassin", "bruiser", "controller", "grunt", "passive", "skirmisher", "tank"};
   public static final String[] UTIL_CLASSES = new String[]{
      "anchor", "commander", "defense", "fodder", "interceptor", "oppressor", "progenitor", "sabotage", "siege", "support"
   };
   private static final Map<String, TagKey<EntityType<?>>> ATTACK_TAGS = new HashMap<>();
   private static final Map<String, TagKey<EntityType<?>>> UTIL_TAGS = new HashMap<>();

   private DullingSpawnClassTags() {
   }

   public static TagKey<EntityType<?>> attackTag(String cls) {
      return ATTACK_TAGS.computeIfAbsent(cls, c -> TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("dullingattack", c)));
   }

   public static TagKey<EntityType<?>> utilTag(String cls) {
      return UTIL_TAGS.computeIfAbsent(cls, c -> TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("dullingutil", c)));
   }

   public static String getAttackClass(EntityType<?> type) {
      for (String c : ATTACK_CLASSES) {
         if (type.is(attackTag(c))) {
            return c;
         }
      }

      return null;
   }

   public static String getUtilClass(EntityType<?> type) {
      for (String c : UTIL_CLASSES) {
         if (type.is(utilTag(c))) {
            return c;
         }
      }

      return null;
   }

   public static boolean hasAttack(EntityType<?> type, String cls) {
      return cls != null && type.is(attackTag(cls));
   }

   public static boolean hasUtil(EntityType<?> type, String cls) {
      return cls != null && type.is(utilTag(cls));
   }
}
