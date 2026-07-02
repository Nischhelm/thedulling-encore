package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.RollerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class RollerModel extends GeoModel<RollerEntity> {
   public ResourceLocation getAnimationResource(RollerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/roller.animation.json");
   }

   public ResourceLocation getModelResource(RollerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/roller.geo.json");
   }

   public ResourceLocation getTextureResource(RollerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
