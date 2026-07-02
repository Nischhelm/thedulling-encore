package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.FirstbornAvatarEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class FirstbornAvatarModel extends GeoModel<FirstbornAvatarEntity> {
   public ResourceLocation getAnimationResource(FirstbornAvatarEntity entity) {
      return new ResourceLocation("thedulling", "animations/firstborn.animation.json");
   }

   public ResourceLocation getModelResource(FirstbornAvatarEntity entity) {
      return new ResourceLocation("thedulling", "geo/firstborn.geo.json");
   }

   public ResourceLocation getTextureResource(FirstbornAvatarEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
