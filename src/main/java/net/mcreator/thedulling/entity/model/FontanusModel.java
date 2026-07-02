package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.FontanusEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class FontanusModel extends GeoModel<FontanusEntity> {
   public ResourceLocation getAnimationResource(FontanusEntity entity) {
      return new ResourceLocation("thedulling", "animations/fontanus.animation.json");
   }

   public ResourceLocation getModelResource(FontanusEntity entity) {
      return new ResourceLocation("thedulling", "geo/fontanus.geo.json");
   }

   public ResourceLocation getTextureResource(FontanusEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
