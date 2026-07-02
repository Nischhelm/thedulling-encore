package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ShatteredTitanEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ShatteredTitanModel extends GeoModel<ShatteredTitanEntity> {
   public ResourceLocation getAnimationResource(ShatteredTitanEntity entity) {
      return new ResourceLocation("thedulling", "animations/shatteredtitan.animation.json");
   }

   public ResourceLocation getModelResource(ShatteredTitanEntity entity) {
      return new ResourceLocation("thedulling", "geo/shatteredtitan.geo.json");
   }

   public ResourceLocation getTextureResource(ShatteredTitanEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
