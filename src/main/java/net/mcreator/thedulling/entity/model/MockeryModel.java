package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.MockeryEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MockeryModel extends GeoModel<MockeryEntity> {
   public ResourceLocation getAnimationResource(MockeryEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/mockery.animation.json");
   }

   public ResourceLocation getModelResource(MockeryEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/mockery.geo.json");
   }

   public ResourceLocation getTextureResource(MockeryEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
