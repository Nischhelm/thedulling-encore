package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.BoneHoarderEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BoneHoarderModel extends GeoModel<BoneHoarderEntity> {
   public ResourceLocation getAnimationResource(BoneHoarderEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/revbonehoarder.animation.json");
   }

   public ResourceLocation getModelResource(BoneHoarderEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/revbonehoarder.geo.json");
   }

   public ResourceLocation getTextureResource(BoneHoarderEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
