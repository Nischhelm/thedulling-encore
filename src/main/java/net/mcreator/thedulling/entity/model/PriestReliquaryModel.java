package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.PriestReliquaryEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class PriestReliquaryModel extends GeoModel<PriestReliquaryEntity> {
   public ResourceLocation getAnimationResource(PriestReliquaryEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/reliquary.animation.json");
   }

   public ResourceLocation getModelResource(PriestReliquaryEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/reliquary.geo.json");
   }

   public ResourceLocation getTextureResource(PriestReliquaryEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
