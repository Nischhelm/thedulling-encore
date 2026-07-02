package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.EvisceratorEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class EvisceratorModel extends GeoModel<EvisceratorEntity> {
   public ResourceLocation getAnimationResource(EvisceratorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/eviscerator.animation.json");
   }

   public ResourceLocation getModelResource(EvisceratorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/eviscerator.geo.json");
   }

   public ResourceLocation getTextureResource(EvisceratorEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(EvisceratorEntity entity, long instanceId, AnimationState<EvisceratorEntity> animationState) {
      super.setCustomAnimations(entity, instanceId, animationState);
      CoreGeoBone upperTorso = this.getAnimationProcessor().getBone("uppertorso");
      CoreGeoBone rightJoint = this.getAnimationProcessor().getBone("barreljoint");
      CoreGeoBone rightBarrel = this.getAnimationProcessor().getBone("barrel");
      CoreGeoBone leftJoint = this.getAnimationProcessor().getBone("barreljoint2");
      CoreGeoBone leftBarrel = this.getAnimationProcessor().getBone("barrel2");
      if (upperTorso != null) {
         upperTorso.setRotY((float)Math.toRadians((double)(-entity.getUpperTorsoYawDeg())));
         upperTorso.setRotX((float)Math.toRadians((double)(-entity.getUpperTorsoPitchDeg())));
      }

      if (rightJoint != null) {
         rightJoint.setRotY((float)Math.toRadians((double)(-entity.getRightBarrelYawDeg())));
         rightJoint.setRotX((float)Math.toRadians((double)(-entity.getRightBarrelPitchDeg())));
      }

      if (leftJoint != null) {
         leftJoint.setRotY((float)Math.toRadians((double)(-entity.getLeftBarrelYawDeg())));
         leftJoint.setRotX((float)Math.toRadians((double)(-entity.getLeftBarrelPitchDeg())));
      }

      if (rightBarrel != null) {
         rightBarrel.setRotZ((float)Math.toRadians((double)entity.getRightSpinDeg()));
      }

      if (leftBarrel != null) {
         leftBarrel.setRotZ((float)Math.toRadians((double)entity.getLeftSpinDeg()));
      }
   }
}
