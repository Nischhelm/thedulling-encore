package net.mcreator.thedullingmixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.client.EnchantedClientState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({EntityRenderDispatcher.class})
public class EnchantedEntityRenderDispatcherMixin {
   @Redirect(
      method = {"render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
      )
   )
   private void thedulling$renderEnchanted(
           EntityRenderer<Entity> renderer, Entity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight
   ) {
      if (!(entity instanceof LivingEntity)) {
         renderer.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
      } else {
         boolean enchanted = EnchantedClientState.isEnchanted(entity.getId());
         if (!enchanted) {
            renderer.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
         } else {
            poseStack.pushPose();
            poseStack.scale(1.2F, 1.2F, 1.2F);
            MultiBufferSource wrapped = new EnchantedEntityRenderDispatcherMixin.FoilBufferSource(buffer);
            renderer.render(entity, yaw, partialTick, poseStack, wrapped, packedLight);
            poseStack.popPose();
         }
      }
   }

   private static class FoilBufferSource implements MultiBufferSource {
      private final MultiBufferSource parent;

      private FoilBufferSource(MultiBufferSource parent) {
         this.parent = parent;
      }

      public VertexConsumer getBuffer(RenderType type) {
         return ItemRenderer.getFoilBufferDirect(this.parent, type, false, true);
      }
   }
}
