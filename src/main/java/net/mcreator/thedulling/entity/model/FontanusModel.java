package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.FontanusEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class FontanusModel extends GeoModel<FontanusEntity> {
   public ResourceLocation getAnimationResource(FontanusEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/fontanus.animation.json");
   }

   public ResourceLocation getModelResource(FontanusEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/fontanus.geo.json");
   }

   public ResourceLocation getTextureResource(FontanusEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
