package net.mcreator.thedulling.item.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashSet;
import java.util.Set;
import net.mcreator.thedulling.item.ArmCannonItem;
import net.mcreator.thedulling.item.model.ArmCannonItemModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class ArmCannonItemRenderer extends GeoItemRenderer<ArmCannonItem> {
   private static final ResourceLocation OVERHEAT_OVERLAY = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/item/arm_cannon_overheat.png");
   private ItemStack currentItemStack = ItemStack.EMPTY;
   private static final float SCALE_RECIPROCAL = 0.0625F;
   protected boolean renderArms = false;
   protected MultiBufferSource currentBuffer;
   protected RenderType renderType;
   public ItemDisplayContext transformType;
   protected ArmCannonItem animatable;
   private final Set<String> hiddenBones = new HashSet<>();
   private final Set<String> suppressedBones = new HashSet<>();

   public ArmCannonItemRenderer() {
      super(new ArmCannonItemModel());
      this.addRenderLayer(new ArmCannonItemRenderer.OverheatGlowLayer(this));
   }

   public RenderType getRenderType(ArmCannonItem animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void renderByItem(
      ItemStack stack, ItemDisplayContext transformType, PoseStack matrixStack, MultiBufferSource bufferIn, int combinedLightIn, int packedOverlayIn
   ) {
      this.transformType = transformType;
      this.currentItemStack = stack;
      super.renderByItem(stack, transformType, matrixStack, bufferIn, combinedLightIn, packedOverlayIn);
      this.currentItemStack = ItemStack.EMPTY;
   }

   public void actuallyRender(
      PoseStack matrixStackIn,
      ArmCannonItem animatable,
      BakedGeoModel model,
      RenderType type,
      MultiBufferSource renderTypeBuffer,
      VertexConsumer vertexBuilder,
      boolean isRenderer,
      float partialTicks,
      int packedLightIn,
      int packedOverlayIn,
      float red,
      float green,
      float blue,
      float alpha
   ) {
      this.currentBuffer = renderTypeBuffer;
      this.renderType = type;
      this.animatable = animatable;
      super.actuallyRender(
         matrixStackIn,
         animatable,
         model,
         type,
         renderTypeBuffer,
         vertexBuilder,
         isRenderer,
         partialTicks,
         packedLightIn,
         packedOverlayIn,
         red,
         green,
         blue,
         alpha
      );
      if (this.renderArms) {
         this.renderArms = false;
      }
   }

   public ResourceLocation getTextureLocation(ArmCannonItem instance) {
      return super.getTextureLocation(instance);
   }

   private static class OverheatGlowLayer extends GeoRenderLayer<ArmCannonItem> {
      public OverheatGlowLayer(ArmCannonItemRenderer renderer) {
         super(renderer);
      }

      public void render(
         PoseStack poseStack,
         ArmCannonItem animatable,
         BakedGeoModel bakedModel,
         RenderType renderType,
         MultiBufferSource bufferSource,
         VertexConsumer buffer,
         float partialTick,
         int packedLight,
         int packedOverlay
      ) {
         ArmCannonItemRenderer renderer = (ArmCannonItemRenderer)this.getRenderer();
         ItemStack stack = renderer.currentItemStack;
         if (stack != null && !stack.isEmpty()) {
            float glow = ArmCannonItem.getHeatGlowIntensity(stack);
            if (!(glow <= 0.001F)) {
               RenderType glowType = RenderType.entityTranslucentEmissive(ArmCannonItemRenderer.OVERHEAT_OVERLAY);
               this.getRenderer()
                  .reRender(
                     bakedModel,
                     poseStack,
                     bufferSource,
                     animatable,
                     glowType,
                     bufferSource.getBuffer(glowType),
                     partialTick,
                     15728880,
                     packedOverlay,
                     1.0F,
                     0.45F,
                     0.08F,
                     glow
                  );
            }
         }
      }
   }
}
