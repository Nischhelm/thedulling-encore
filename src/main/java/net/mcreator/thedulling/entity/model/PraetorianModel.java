package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.PraetorianEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class PraetorianModel extends GeoModel<PraetorianEntity> {
   public ResourceLocation getAnimationResource(PraetorianEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/praetorian1.animation.json");
   }

   public ResourceLocation getModelResource(PraetorianEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/praetorian1.geo.json");
   }

   public ResourceLocation getTextureResource(PraetorianEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
