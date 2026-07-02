package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ShadowTentacleEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ShadowTentacleModel extends GeoModel<ShadowTentacleEntity> {
   public ResourceLocation getAnimationResource(ShadowTentacleEntity entity) {
      return new ResourceLocation("thedulling", "animations/tentacle.animation.json");
   }

   public ResourceLocation getModelResource(ShadowTentacleEntity entity) {
      return new ResourceLocation("thedulling", "geo/tentacle.geo.json");
   }

   public ResourceLocation getTextureResource(ShadowTentacleEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
