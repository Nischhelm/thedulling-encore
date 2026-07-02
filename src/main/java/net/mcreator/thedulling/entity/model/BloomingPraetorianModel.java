package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.BloomingPraetorianEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BloomingPraetorianModel extends GeoModel<BloomingPraetorianEntity> {
   public ResourceLocation getAnimationResource(BloomingPraetorianEntity entity) {
      return new ResourceLocation("thedulling", "animations/praetorian.animation.json");
   }

   public ResourceLocation getModelResource(BloomingPraetorianEntity entity) {
      return new ResourceLocation("thedulling", "geo/praetorian.geo.json");
   }

   public ResourceLocation getTextureResource(BloomingPraetorianEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
