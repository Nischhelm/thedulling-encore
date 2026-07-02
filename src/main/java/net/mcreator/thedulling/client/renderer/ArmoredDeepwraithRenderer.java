package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mcreator.thedulling.entity.ArmoredDeepwraithEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

public class ArmoredDeepwraithRenderer extends HumanoidMobRenderer<ArmoredDeepwraithEntity, HumanoidModel<ArmoredDeepwraithEntity>> {
   public ArmoredDeepwraithRenderer(Context context) {
      super(context, new HumanoidModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
      this.addLayer(
         new HumanoidArmorLayer(
            this,
            new HumanoidModel(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
            new HumanoidModel(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
            context.getModelManager()
         )
      );
   }

   protected void scale(ArmoredDeepwraithEntity entity, PoseStack poseStack, float f) {
      poseStack.scale(1.1F, 1.1F, 1.1F);
   }

   public ResourceLocation getTextureLocation(ArmoredDeepwraithEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/7e041f80a4107e8d.png");
   }

   protected boolean isBodyVisible(ArmoredDeepwraithEntity entity) {
      return false;
   }
}
