package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.TheIncredidullEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class TheIncredidullModel extends GeoModel<TheIncredidullEntity> {
   public ResourceLocation getAnimationResource(TheIncredidullEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/theincredidull.animation.json");
   }

   public ResourceLocation getModelResource(TheIncredidullEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/theincredidull.geo.json");
   }

   public ResourceLocation getTextureResource(TheIncredidullEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/incredidullfinal.png");
   }

   public void setCustomAnimations(TheIncredidullEntity animatable, long instanceId, AnimationState animationState) {
      CoreGeoBone head = this.getAnimationProcessor().getBone("bone");
      if (head != null) {
         EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
         head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
         head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
      }
   }
}
