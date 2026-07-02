package net.mcreator.thedulling.item.model;

import net.mcreator.thedulling.item.ArmCannonItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ArmCannonItemModel extends GeoModel<ArmCannonItem> {
   public ResourceLocation getAnimationResource(ArmCannonItem animatable) {
      return new ResourceLocation("thedulling", "animations/raygun1.animation.json");
   }

   public ResourceLocation getModelResource(ArmCannonItem animatable) {
      return new ResourceLocation("thedulling", "geo/raygun1.geo.json");
   }

   public ResourceLocation getTextureResource(ArmCannonItem animatable) {
      return new ResourceLocation("thedulling", "textures/item/raygun.png");
   }
}
