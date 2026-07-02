package net.mcreator.thedulling.util;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class DullingEntityTypeTags {
   public static final TagKey<EntityType<?>> SPECIAL = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "special"));

   private DullingEntityTypeTags() {
   }

   public static boolean isSpecial(Entity entity) {
      return entity != null && entity.getType().is(SPECIAL);
   }

   public static boolean isSpecial(EntityType<?> type) {
      return type != null && type.is(SPECIAL);
   }
}
