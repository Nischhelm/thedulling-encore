package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ReverendEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class ReverendModel extends GeoModel<ReverendEntity> {
   public ResourceLocation getAnimationResource(ReverendEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/reverend.animation.json");
   }

   public ResourceLocation getModelResource(ReverendEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/reverend.geo.json");
   }

   public ResourceLocation getTextureResource(ReverendEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(ReverendEntity animatable, long instanceId, AnimationState animationState) {
      CoreGeoBone head = this.getAnimationProcessor().getBone("head");
      if (head != null) {
         EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
         head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
         head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
      }
   }
}
