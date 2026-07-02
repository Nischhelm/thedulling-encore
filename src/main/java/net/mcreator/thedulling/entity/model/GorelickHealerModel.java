package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.GorelickHealerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class GorelickHealerModel extends GeoModel<GorelickHealerEntity> {
   public ResourceLocation getAnimationResource(GorelickHealerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/gorelick1.animation.json");
   }

   public ResourceLocation getModelResource(GorelickHealerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/gorelick.geo.json");
   }

   public ResourceLocation getTextureResource(GorelickHealerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(GorelickHealerEntity animatable, long instanceId, AnimationState animationState) {
      CoreGeoBone head = this.getAnimationProcessor().getBone("head");
      if (head != null) {
         EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
         head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
         head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
      }
   }
}
