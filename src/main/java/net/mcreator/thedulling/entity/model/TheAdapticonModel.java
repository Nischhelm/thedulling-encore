package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.TheAdapticonEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class TheAdapticonModel extends GeoModel<TheAdapticonEntity> {
   public ResourceLocation getAnimationResource(TheAdapticonEntity entity) {
      return new ResourceLocation("thedulling", "animations/adapticonfinale.animation.json");
   }

   public ResourceLocation getModelResource(TheAdapticonEntity entity) {
      return new ResourceLocation("thedulling", "geo/adapticonfinale.geo.json");
   }

   public ResourceLocation getTextureResource(TheAdapticonEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
