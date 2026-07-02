package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.CollectorEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CollectorModel extends GeoModel<CollectorEntity> {
   public ResourceLocation getAnimationResource(CollectorEntity entity) {
      return new ResourceLocation("thedulling", "animations/archiver.animation.json");
   }

   public ResourceLocation getModelResource(CollectorEntity entity) {
      return new ResourceLocation("thedulling", "geo/archiver.geo.json");
   }

   public ResourceLocation getTextureResource(CollectorEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/collectorfinal.png");
   }
}
