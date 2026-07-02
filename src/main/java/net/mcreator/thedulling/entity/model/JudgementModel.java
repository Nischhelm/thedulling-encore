package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.JudgementEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class JudgementModel extends GeoModel<JudgementEntity> {
   public ResourceLocation getAnimationResource(JudgementEntity entity) {
      return new ResourceLocation("thedulling", "animations/judgement.animation.json");
   }

   public ResourceLocation getModelResource(JudgementEntity entity) {
      return new ResourceLocation("thedulling", "geo/judgement.geo.json");
   }

   public ResourceLocation getTextureResource(JudgementEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
