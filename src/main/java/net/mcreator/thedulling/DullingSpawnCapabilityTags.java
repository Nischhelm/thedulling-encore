package net.mcreator.thedulling;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public final class DullingSpawnCapabilityTags {
   private DullingSpawnCapabilityTags() {
   }

   private static TagKey<EntityType<?>> cap(String name) {
      return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("dullingcap", name));
   }

   public static boolean has(EntityType<?> type, String name) {
      return type != null && type.is(cap(name));
   }
}
