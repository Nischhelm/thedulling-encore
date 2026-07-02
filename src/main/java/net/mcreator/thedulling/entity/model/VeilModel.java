package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.VeilEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class VeilModel extends GeoModel<VeilEntity> {
   public ResourceLocation getAnimationResource(VeilEntity entity) {
      return new ResourceLocation("thedulling", "animations/veil.animation.json");
   }

   public ResourceLocation getModelResource(VeilEntity entity) {
      return new ResourceLocation("thedulling", "geo/veil.geo.json");
   }

   public ResourceLocation getTextureResource(VeilEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
