package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.HealingPylonEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class HealingPylonModel extends GeoModel<HealingPylonEntity> {
   public ResourceLocation getAnimationResource(HealingPylonEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/healingpylon.animation.json");
   }

   public ResourceLocation getModelResource(HealingPylonEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/healingpylon.geo.json");
   }

   public ResourceLocation getTextureResource(HealingPylonEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
