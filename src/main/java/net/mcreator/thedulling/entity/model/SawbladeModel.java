package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SawbladeEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class SawbladeModel extends GeoModel<SawbladeEntity> {
   public ResourceLocation getAnimationResource(SawbladeEntity entity) {
      return new ResourceLocation("thedulling", "animations/sawblade.animation.json");
   }

   public ResourceLocation getModelResource(SawbladeEntity entity) {
      return new ResourceLocation("thedulling", "geo/sawblade.geo.json");
   }

   public ResourceLocation getTextureResource(SawbladeEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
