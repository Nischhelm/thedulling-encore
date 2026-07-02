package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.MacroliquaryEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MacroliquaryModel extends GeoModel<MacroliquaryEntity> {
   public ResourceLocation getAnimationResource(MacroliquaryEntity entity) {
      return new ResourceLocation("thedulling", "animations/reliquary.animation.json");
   }

   public ResourceLocation getModelResource(MacroliquaryEntity entity) {
      return new ResourceLocation("thedulling", "geo/reliquary.geo.json");
   }

   public ResourceLocation getTextureResource(MacroliquaryEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
