package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SummonerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class SummonerModel extends GeoModel<SummonerEntity> {
   public ResourceLocation getAnimationResource(SummonerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/summoner.animation.json");
   }

   public ResourceLocation getModelResource(SummonerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/summoner.geo.json");
   }

   public ResourceLocation getTextureResource(SummonerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
