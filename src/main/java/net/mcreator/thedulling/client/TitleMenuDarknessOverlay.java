package net.mcreator.thedulling.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent.Render.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class TitleMenuDarknessOverlay {
   private static final float INNER_RADIUS = 44.0F;
   private static final float OUTER_RADIUS = 128.0F;
   private static final float OVERLAY_ALPHA = 0.86F;

   private TitleMenuDarknessOverlay() {
   }

   @SubscribeEvent
   public static void onScreenRenderPost(Post event) {
      if (event.getScreen() instanceof TitleScreen) {
         ShaderInstance shader = TitleMenuShaders.getMenuDarknessShader();
         if (shader != null) {
            GuiGraphics guiGraphics = event.getGuiGraphics();
            int width = event.getScreen().width;
            int height = event.getScreen().height;
            double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
            float shaderMouseX = (float)((double)event.getMouseX() * guiScale);
            float shaderMouseY = (float)((double)(height - event.getMouseY()) * guiScale);
            float shaderWidth = (float)((double)width * guiScale);
            float shaderHeight = (float)((double)height * guiScale);
            guiGraphics.flush();
            RenderSystem.disableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(() -> shader);
            shader.safeGetUniform("ScreenSize").set(shaderWidth, shaderHeight);
            shader.safeGetUniform("LightPos").set(shaderMouseX, shaderMouseY);
            shader.safeGetUniform("InnerRadius").set(44.0F);
            shader.safeGetUniform("OuterRadius").set(128.0F);
            shader.safeGetUniform("OverlayAlpha").set(0.86F);
            PoseStack poseStack = guiGraphics.pose();
            Matrix4f matrix = poseStack.last().pose();
            BufferBuilder buffer = Tesselator.getInstance().getBuilder();
            buffer.begin(Mode.QUADS, DefaultVertexFormat.POSITION);
            buffer.vertex(matrix, 0.0F, (float)height, 0.0F).endVertex();
            buffer.vertex(matrix, (float)width, (float)height, 0.0F).endVertex();
            buffer.vertex(matrix, (float)width, 0.0F, 0.0F).endVertex();
            buffer.vertex(matrix, 0.0F, 0.0F, 0.0F).endVertex();
            BufferUploader.drawWithShader(buffer.end());
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
         }
      }
   }
}
