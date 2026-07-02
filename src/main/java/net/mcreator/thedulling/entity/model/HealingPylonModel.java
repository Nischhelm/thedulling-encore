package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.HealingPylonEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class HealingPylonModel extends GeoModel<HealingPylonEntity> {
   public ResourceLocation getAnimationResource(HealingPylonEntity entity) {
      return new ResourceLocation("thedulling", "animations/healingpylon.animation.json");
   }

   public ResourceLocation getModelResource(HealingPylonEntity entity) {
      return new ResourceLocation("thedulling", "geo/healingpylon.geo.json");
   }

   public ResourceLocation getTextureResource(HealingPylonEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
