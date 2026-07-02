package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.DullHealerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DullHealerModel extends GeoModel<DullHealerEntity> {
   public ResourceLocation getAnimationResource(DullHealerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/healer.animation.json");
   }

   public ResourceLocation getModelResource(DullHealerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/healer.geo.json");
   }

   public ResourceLocation getTextureResource(DullHealerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
