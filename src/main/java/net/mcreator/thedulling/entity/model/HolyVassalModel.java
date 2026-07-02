package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.HolyVassalEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class HolyVassalModel extends GeoModel<HolyVassalEntity> {
   public ResourceLocation getAnimationResource(HolyVassalEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/holyvassal.animation.json");
   }

   public ResourceLocation getModelResource(HolyVassalEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/holyvassal.geo.json");
   }

   public ResourceLocation getTextureResource(HolyVassalEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
