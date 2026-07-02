package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.client.StatueAnimFreezeCache;
import net.mcreator.thedulling.client.StatueClientState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntityRenderer.class})
public abstract class DullingStatueRendererMixin {
   private static final ResourceLocation STATUE_TEX = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/statue_dullstone1.png");

   @Inject(
      method = {"getRenderType(Lnet/minecraft/world/entity/LivingEntity;ZZZ)Lnet/minecraft/client/renderer/RenderType;"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$statueRenderType(
      LivingEntity entity, boolean bodyVisible, boolean translucent, boolean glowing, CallbackInfoReturnable<RenderType> cir
   ) {
      if (StatueClientState.isStatue(entity.getId())) {
         if (!bodyVisible) {
            cir.setReturnValue(null);
         } else {
            cir.setReturnValue(RenderType.entityCutoutNoCull(STATUE_TEX));
         }
      }
   }

   @Redirect(
      method = {"render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"
      )
   )
   private void thedulling$redirectSetupAnim(
      EntityModel model, Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch
   ) {
      if (entity instanceof LivingEntity le) {
         int id = le.getId();
         if (!StatueClientState.isStatue(id)) {
            StatueAnimFreezeCache.remove(id);
            model.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
         } else {
            StatueAnimFreezeCache.FrozenAnim f = StatueAnimFreezeCache.get(id);
            if (f == null) {
               f = new StatueAnimFreezeCache.FrozenAnim(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
               StatueAnimFreezeCache.put(id, f);
            }

            model.setupAnim(entity, f.limbSwing, f.limbSwingAmount, f.ageInTicks, f.netHeadYaw, f.headPitch);
         }
      } else {
         model.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
      }
   }
}
