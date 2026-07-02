package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.SepulchreAnchoriteEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class SepulchreAnchoriteModel extends GeoModel<SepulchreAnchoriteEntity> {
   public ResourceLocation getAnimationResource(SepulchreAnchoriteEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/sepulchre_anchorite.animation.json");
   }

   public ResourceLocation getModelResource(SepulchreAnchoriteEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/sepulchre_anchorite.geo.json");
   }

   public ResourceLocation getTextureResource(SepulchreAnchoriteEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(SepulchreAnchoriteEntity animatable, long instanceId, AnimationState animationState) {
      CoreGeoBone head = this.getAnimationProcessor().getBone("uppertorso");
      if (head != null) {
         EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
         head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
         head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
      }
   }
}
