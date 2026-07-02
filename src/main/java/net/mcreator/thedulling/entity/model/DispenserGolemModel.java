package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DispenserGolemEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class DispenserGolemModel extends GeoModel<DispenserGolemEntity> {
   public ResourceLocation getAnimationResource(DispenserGolemEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/dispensergolem.animation.json");
   }

   public ResourceLocation getModelResource(DispenserGolemEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/dispensergolem.geo.json");
   }

   public ResourceLocation getTextureResource(DispenserGolemEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(DispenserGolemEntity animatable, long instanceId, AnimationState animationState) {
      CoreGeoBone head = this.getAnimationProcessor().getBone("main");
      if (head != null) {
         EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
         head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
         head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
      }
   }
}
