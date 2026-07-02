package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.TerraformerEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class TerraformerModel extends GeoModel<TerraformerEntity> {
   public ResourceLocation getAnimationResource(TerraformerEntity entity) {
      return new ResourceLocation("thedulling", "animations/terraformer1.animation.json");
   }

   public ResourceLocation getModelResource(TerraformerEntity entity) {
      return new ResourceLocation("thedulling", "geo/terraformer1.geo.json");
   }

   public ResourceLocation getTextureResource(TerraformerEntity entity) {
      return new ResourceLocation("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }
}
