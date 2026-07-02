package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ArchonEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ArchonModel extends GeoModel<ArchonEntity> {
   public ResourceLocation getAnimationResource(ArchonEntity entity) {
      return new ResourceLocation("thedulling", "animations/trespasser.animation.json");
   }

   public ResourceLocation getModelResource(ArchonEntity entity) {
      return new ResourceLocation("thedulling", "geo/trespasser.geo.json");
   }

   public ResourceLocation getTextureResource(ArchonEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
