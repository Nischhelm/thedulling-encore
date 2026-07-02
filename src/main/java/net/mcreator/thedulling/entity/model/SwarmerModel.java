package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SwarmerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class SwarmerModel extends GeoModel<SwarmerEntity> {
   public ResourceLocation getAnimationResource(SwarmerEntity entity) {
      return new ResourceLocation("thedulling", "animations/theswarm.animation.json");
   }

   public ResourceLocation getModelResource(SwarmerEntity entity) {
      return new ResourceLocation("thedulling", "geo/theswarm.geo.json");
   }

   public ResourceLocation getTextureResource(SwarmerEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
