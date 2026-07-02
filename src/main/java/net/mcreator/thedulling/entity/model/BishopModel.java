package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.BishopEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BishopModel extends GeoModel<BishopEntity> {
   public ResourceLocation getAnimationResource(BishopEntity entity) {
      return new ResourceLocation("thedulling", "animations/bishop.animation.json");
   }

   public ResourceLocation getModelResource(BishopEntity entity) {
      return new ResourceLocation("thedulling", "geo/bishop.geo.json");
   }

   public ResourceLocation getTextureResource(BishopEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
