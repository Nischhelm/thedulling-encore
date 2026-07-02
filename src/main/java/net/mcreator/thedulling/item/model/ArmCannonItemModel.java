package net.mcreator.thedulling.item.model;

import net.mcreator.thedulling.item.ArmCannonItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ArmCannonItemModel extends GeoModel<ArmCannonItem> {
   public ResourceLocation getAnimationResource(ArmCannonItem animatable) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/raygun1.animation.json");
   }

   public ResourceLocation getModelResource(ArmCannonItem animatable) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/raygun1.geo.json");
   }

   public ResourceLocation getTextureResource(ArmCannonItem animatable) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/item/raygun.png");
   }
}
