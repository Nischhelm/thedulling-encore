package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.EnragementClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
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
public class EnragementRibbonRenderer {
   private static final double TWO_PI = Math.PI * 2;
   private static final double MAX_RENDER_DISTANCE = 96.0;
   private static final int MAX_RENDERED_ENTITIES = 80;

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level != null) {
            Vec3 cameraPos = event.getCamera().getPosition();
            PoseStack poseStack = event.getPoseStack();
            Matrix4f matrix = poseStack.last().pose();
            BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
            VertexConsumer consumer = bufferSource.getBuffer(RenderType.lightning());
            float partialTick = event.getPartialTick();
            long gameTime = level.getGameTime();
            int rendered = 0;

            for (Entity entity : level.entitiesForRendering()) {
               if (entity != null
                  && !entity.isRemoved()
                  && EnragementClient.isEnraged(entity)
                  && !(entity.distanceToSqr(cameraPos.x, cameraPos.y, cameraPos.z) > 9216.0)) {
                  renderEnragementAura(consumer, matrix, cameraPos, entity, partialTick, gameTime);
                  if (++rendered >= 80) {
                     break;
                  }
               }
            }

            bufferSource.endBatch(RenderType.lightning());
         }
      }
   }

   private static void renderEnragementAura(VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, Entity entity, float partialTick, long gameTime) {
      Vec3 base = interpolatedBase(entity, partialTick);
      double entityWidth = Math.max(0.35, (double)entity.getBbWidth());
      double entityHeight = Math.max(0.65, (double)entity.getBbHeight());
      double radius = Math.max(0.32, entityWidth * 0.72);
      double height = entityHeight + 0.65;
      double ribbonWidth = Mth.clamp(entityWidth * 0.18, 0.08, 0.32);
      int ribbonCount = Mth.clamp((int)Math.ceil(entityWidth * 2.25), 3, 7);
      int segments = Mth.clamp((int)Math.ceil(entityHeight * 12.0), 18, 34);
      double time = (double)((float)gameTime + partialTick);
      double entityPhase = positiveUnit((double)entity.getId() * 0.61803398875) * (Math.PI * 2);

      for (int i = 0; i < ribbonCount; i++) {
         double ribbonPhase = entityPhase + (double)i * (Math.PI * 2) / (double)ribbonCount;
         double spin = time * (0.075 + (double)i * 0.006);
         double turns = 1.15 + (double)(i % 3) * 0.18;
         if ((i & 1) == 1) {
            spin = -spin * 0.85;
            turns *= -1.0;
         }

         double widthScale = 0.8 + 0.18 * Math.sin(time * 0.07 + (double)i * 1.7);
         int alpha = 105 + i % 2 * 25;
         drawSpiralRibbon(consumer, matrix, cameraPos, base, radius, height, ribbonWidth * widthScale, segments, ribbonPhase + spin, turns, 255, 35, 25, alpha);
      }
   }

   private static void drawSpiralRibbon(
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      Vec3 base,
      double radius,
      double height,
      double baseWidth,
      int segments,
      double phase,
      double turns,
      int red,
      int green,
      int blue,
      int baseAlpha
   ) {
      Vec3[] left = new Vec3[segments + 1];
      Vec3[] right = new Vec3[segments + 1];
      int[] alpha = new int[segments + 1];

      for (int i = 0; i <= segments; i++) {
         double t = (double)i / (double)segments;
         double tipCurve = Math.sin(t * Math.PI);
         double radiusCurve = 0.62 + 0.38 * tipCurve;
         double angle = phase + t * turns * (Math.PI * 2);
         double wobble = Math.sin(angle * 2.0 + t * 6.0) * 0.035;
         double currentRadius = radius * radiusCurve + wobble;
         double x = base.x + Math.cos(angle) * currentRadius;
         double y = base.y + 0.05 + height * t;
         double z = base.z + Math.sin(angle) * currentRadius;
         Vec3 point = new Vec3(x, y, z);
         Vec3 outward = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
         if (outward.lengthSqr() < 1.0E-5) {
            outward = new Vec3(1.0, 0.0, 0.0);
         } else {
            outward = outward.normalize();
         }

         double width = baseWidth * tipCurve;
         Vec3 offset = outward.scale(width * 0.5);
         left[i] = point.add(offset);
         right[i] = point.subtract(offset);
         double alphaCurve = tipCurve * (1.0 - 0.25 * t);
         alpha[i] = Mth.clamp((int)Math.round((double)baseAlpha * alphaCurve), 0, 255);
      }

      for (int i = 0; i < segments; i++) {
         if (alpha[i] > 0 || alpha[i + 1] > 0) {
            addVertex(consumer, matrix, left[i].subtract(cameraPos), red, green, blue, alpha[i]);
            addVertex(consumer, matrix, left[i + 1].subtract(cameraPos), red, green, blue, alpha[i + 1]);
            addVertex(consumer, matrix, right[i + 1].subtract(cameraPos), red, green, blue, alpha[i + 1]);
            addVertex(consumer, matrix, right[i].subtract(cameraPos), red, green, blue, alpha[i]);
         }
      }
   }

   private static Vec3 interpolatedBase(Entity entity, float partialTick) {
      double x = Mth.lerp((double)partialTick, entity.xOld, entity.getX());
      double y = Mth.lerp((double)partialTick, entity.yOld, entity.getY());
      double z = Mth.lerp((double)partialTick, entity.zOld, entity.getZ());
      return new Vec3(x, y, z);
   }

   private static double positiveUnit(double value) {
      double result = value - Math.floor(value);
      return result < 0.0 ? result + 1.0 : result;
   }

   private static void addVertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, int red, int green, int blue, int alpha) {
      consumer.vertex(matrix, (float)pos.x, (float)pos.y, (float)pos.z).color(red, green, blue, alpha).endVertex();
   }
}
