package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DivineVoidEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DivineVoidModel extends GeoModel<DivineVoidEntity> {
   public ResourceLocation getAnimationResource(DivineVoidEntity entity) {
      return new ResourceLocation("thedulling", "animations/divinevoid.animation.json");
   }

   public ResourceLocation getModelResource(DivineVoidEntity entity) {
      return new ResourceLocation("thedulling", "geo/divinevoid.geo.json");
   }

   public ResourceLocation getTextureResource(DivineVoidEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
