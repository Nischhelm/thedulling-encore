package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.PraetorianEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class PraetorianModel extends GeoModel<PraetorianEntity> {
   public ResourceLocation getAnimationResource(PraetorianEntity entity) {
      return new ResourceLocation("thedulling", "animations/praetorian1.animation.json");
   }

   public ResourceLocation getModelResource(PraetorianEntity entity) {
      return new ResourceLocation("thedulling", "geo/praetorian1.geo.json");
   }

   public ResourceLocation getTextureResource(PraetorianEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
