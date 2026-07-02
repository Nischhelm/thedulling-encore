package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT}
)
public class GenericLightningVfxRenderer {
   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES) {
         if (ClientLightningVfxManager.hasActive()) {
            Minecraft minecraft = Minecraft.getInstance();
            ClientLevel level = minecraft.level;
            if (level != null) {
               PoseStack poseStack = event.getPoseStack();
               Matrix4f matrix = poseStack.last().pose();
               Vec3 cameraPos = event.getCamera().getPosition();
               BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
               VertexConsumer consumer = bufferSource.getBuffer(DullingChargeRenderTypes.whiteLightning());
               ClientLightningVfxManager.render(consumer, matrix, cameraPos, level.getGameTime());
               bufferSource.endBatch(DullingChargeRenderTypes.whiteLightning());
            }
         }
      }
   }
}
