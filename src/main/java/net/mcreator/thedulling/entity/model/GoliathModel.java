package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.GoliathEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class GoliathModel extends GeoModel<GoliathEntity> {
   public ResourceLocation getAnimationResource(GoliathEntity entity) {
      return new ResourceLocation("thedulling", "animations/goliath.animation.json");
   }

   public ResourceLocation getModelResource(GoliathEntity entity) {
      return new ResourceLocation("thedulling", "geo/goliath.geo.json");
   }

   public ResourceLocation getTextureResource(GoliathEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
