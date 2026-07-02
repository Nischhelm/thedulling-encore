package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.VillageEaterEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class VillageEaterModel extends GeoModel<VillageEaterEntity> {
   public ResourceLocation getAnimationResource(VillageEaterEntity entity) {
      return new ResourceLocation("thedulling", "animations/village_eater.animation.json");
   }

   public ResourceLocation getModelResource(VillageEaterEntity entity) {
      return new ResourceLocation("thedulling", "geo/village_eater.geo.json");
   }

   public ResourceLocation getTextureResource(VillageEaterEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
