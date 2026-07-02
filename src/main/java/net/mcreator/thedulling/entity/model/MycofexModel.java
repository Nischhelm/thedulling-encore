package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.MycofexEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class MycofexModel extends GeoModel<MycofexEntity> {
   public ResourceLocation getAnimationResource(MycofexEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/mycofex.animation.json");
   }

   public ResourceLocation getModelResource(MycofexEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/mycofex1.geo.json");
   }

   public ResourceLocation getTextureResource(MycofexEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(MycofexEntity animatable, long instanceId, AnimationState animationState) {
      CoreGeoBone head = this.getAnimationProcessor().getBone("spine");
      if (head != null) {
         EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
         head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
         head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
      }
   }
}
