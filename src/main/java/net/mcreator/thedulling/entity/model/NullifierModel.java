package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.NullifierEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class NullifierModel extends GeoModel<NullifierEntity> {
   public ResourceLocation getAnimationResource(NullifierEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/nullifier.animation.json");
   }

   public ResourceLocation getModelResource(NullifierEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/nullifier.geo.json");
   }

   public ResourceLocation getTextureResource(NullifierEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
