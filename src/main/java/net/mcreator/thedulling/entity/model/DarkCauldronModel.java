package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DarkCauldronEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class DarkCauldronModel extends GeoModel<DarkCauldronEntity> {
   public ResourceLocation getAnimationResource(DarkCauldronEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/darkcauldron.animation.json");
   }

   public ResourceLocation getModelResource(DarkCauldronEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/darkcauldron.geo.json");
   }

   public ResourceLocation getTextureResource(DarkCauldronEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(DarkCauldronEntity animatable, long instanceId, AnimationState animationState) {
      CoreGeoBone head = this.getAnimationProcessor().getBone("bone6");
      if (head != null) {
         EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
         head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
         head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
      }
   }
}
