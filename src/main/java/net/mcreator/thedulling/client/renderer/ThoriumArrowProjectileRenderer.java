package net.mcreator.thedulling.client.renderer;

import net.mcreator.thedulling.entity.ThoriumArrowProjectileEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;

public class ThoriumArrowProjectileRenderer extends ArrowRenderer<ThoriumArrowProjectileEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/thorium_arrow_model.png");

   public ThoriumArrowProjectileRenderer(Context context) {
      super(context);
   }

   public ResourceLocation getTextureLocation(ThoriumArrowProjectileEntity entity) {
      return TEXTURE;
   }
}
