package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ColossusEyeEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class ColossusEyeModel extends GeoModel<ColossusEyeEntity> {
   public ResourceLocation getAnimationResource(ColossusEyeEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/colossuseye.animation.json");
   }

   public ResourceLocation getModelResource(ColossusEyeEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/colossuseye.geo.json");
   }

   public ResourceLocation getTextureResource(ColossusEyeEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(ColossusEyeEntity animatable, long instanceId, AnimationState<ColossusEyeEntity> animationState) {
      super.setCustomAnimations(animatable, instanceId, animationState);
      CoreGeoBone main = this.getAnimationProcessor().getBone("bb_main");
      if (main != null) {
         float yawRad = animatable.getYRot() * (float) (Math.PI / 180.0);
         float pitchRad = animatable.getXRot() * (float) (Math.PI / 180.0);
         main.setRotY(yawRad);
         main.setRotX(pitchRad);
      }
   }
}
