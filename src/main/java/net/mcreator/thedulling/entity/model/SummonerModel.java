package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SummonerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class SummonerModel extends GeoModel<SummonerEntity> {
   public ResourceLocation getAnimationResource(SummonerEntity entity) {
      return new ResourceLocation("thedulling", "animations/summoner.animation.json");
   }

   public ResourceLocation getModelResource(SummonerEntity entity) {
      return new ResourceLocation("thedulling", "geo/summoner.geo.json");
   }

   public ResourceLocation getTextureResource(SummonerEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
