package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.ArcaneEnergyEntity;
import net.mcreator.thedulling.entity.DimensionalEnergyEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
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
public class ProjectileLightningAuraRenderer {
   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level != null) {
            PoseStack poseStack = event.getPoseStack();
            Matrix4f matrix = poseStack.last().pose();
            Vec3 cameraPos = event.getCamera().getPosition();
            BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
            VertexConsumer consumer = bufferSource.getBuffer(DullingChargeRenderTypes.whiteLightning());
            float partialTick = event.getPartialTick();
            long gameTime = level.getGameTime();
            boolean renderedAny = false;

            for (Entity entity : level.entitiesForRendering()) {
               if ((entity instanceof ArcaneEnergyEntity || entity instanceof DimensionalEnergyEntity) && entity.isAlive()) {
                  renderProjectileAura(entity, consumer, matrix, cameraPos, partialTick, gameTime);
                  renderedAny = true;
               }
            }

            if (renderedAny) {
               bufferSource.endBatch(DullingChargeRenderTypes.whiteLightning());
            }
         }
      }
   }

   private static void renderProjectileAura(Entity entity, VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, float partialTick, long gameTime) {
      Vec3 center = interpolatedCenter(entity, partialTick);
      boolean dimensional = entity instanceof DimensionalEnergyEntity;
      double size = (double)Math.max(entity.getBbWidth(), entity.getBbHeight());
      double bubbleRadius = dimensional ? 0.55 : 0.42;
      bubbleRadius *= Math.max(0.65, size);
      int arcCount = dimensional ? 5 : 4;

      for (int i = 0; i < arcCount; i++) {
         long seed = (long)entity.getId() * 73428767L + (long)i * 91815541L + gameTime / 2L * 31L + (dimensional ? 99173L : 44131L);
         RandomSource random = RandomSource.create(seed);
         Vec3 start = randomPointInBubble(center, bubbleRadius, random);
         Vec3 end = randomPointInBubble(center, bubbleRadius, random);
         int segments = Mth.clamp(3 + random.nextInt(4), 3, 6);
         double jaggedness = dimensional ? 0.16 : 0.12;
         double thickness = dimensional ? 0.028 : 0.022;
         ProceduralLightningRenderer.drawLayeredBolt(
            consumer, matrix, cameraPos, start, end, segments, jaggedness, thickness, 2, seed + 481L, 255, 255, 255, 220
         );
      }
   }

   private static Vec3 interpolatedCenter(Entity entity, float partialTick) {
      double x = Mth.lerp((double)partialTick, entity.xOld, entity.getX());
      double y = Mth.lerp((double)partialTick, entity.yOld, entity.getY()) + (double)entity.getBbHeight() * 0.5;
      double z = Mth.lerp((double)partialTick, entity.zOld, entity.getZ());
      return new Vec3(x, y, z);
   }

   private static Vec3 randomPointInBubble(Vec3 center, double radius, RandomSource random) {
      double x;
      double y;
      double z;
      do {
         x = random.nextDouble() * 2.0 - 1.0;
         y = random.nextDouble() * 2.0 - 1.0;
         z = random.nextDouble() * 2.0 - 1.0;
      } while (x * x + y * y + z * z > 1.0);

      return center.add(x * radius, y * radius, z * radius);
   }
}
