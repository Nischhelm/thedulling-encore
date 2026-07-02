package net.mcreator.thedulling.client.renderer;

import net.mcreator.thedulling.client.model.ModelStratager;
import net.mcreator.thedulling.entity.StratagerEntity;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

public class StratagerRenderer extends MobRenderer<StratagerEntity, ModelStratager<StratagerEntity>> {
   public StratagerRenderer(Context context) {
      super(context, new ModelStratager(context.bakeLayer(ModelStratager.LAYER_LOCATION)), 0.5F);
      this.addLayer(new ItemInHandLayer(this, context.getItemInHandRenderer()));
   }

   public ResourceLocation getTextureLocation(StratagerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/breakager.png");
   }
}
