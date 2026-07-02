package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.AbstractUniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.mcreator.thedulling.entity.UmbralBlackHoleEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL30C;

public final class UmbralBlackHoleLensEffect {
   private static final float WORLD_RADIUS = 5.0F;
   private static final double SEARCH_RADIUS = 128.0;
   private static ShaderInstance lensShader;
   private static TextureTarget scratchTarget;

   private UmbralBlackHoleLensEffect() {
   }

   private static void renderLensing(RenderLevelStageEvent event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && lensShader != null) {
         RenderTarget mainTarget = mc.getMainRenderTarget();
         if (mainTarget != null && mainTarget.viewWidth > 0 && mainTarget.viewHeight > 0) {
            List<UmbralBlackHoleLensEffect.ProjectedHole> holes = collectProjectedHoles(event);
            if (!holes.isEmpty()) {
               ensureScratchTarget(mainTarget);

               for (UmbralBlackHoleLensEffect.ProjectedHole hole : holes) {
                  copyMainToScratch(mainTarget, scratchTarget);
                  applyLensPass(mainTarget, scratchTarget, hole);
               }

               mainTarget.bindWrite(true);
            }
         }
      }
   }

   private static List<UmbralBlackHoleLensEffect.ProjectedHole> collectProjectedHoles(RenderLevelStageEvent event) {
      Minecraft mc = Minecraft.getInstance();
      Camera camera = event.getCamera();
      Vec3 camPos = camera.getPosition();
      AABB searchBox = new AABB(camPos.x, camPos.y, camPos.z, camPos.x, camPos.y, camPos.z).inflate(128.0);
      List<UmbralBlackHoleEntity> nearby = mc.level.getEntitiesOfClass(UmbralBlackHoleEntity.class, searchBox, e -> e != null && !e.isRemoved());
      List<UmbralBlackHoleLensEffect.ProjectedHole> projected = new ArrayList<>();

      for (UmbralBlackHoleEntity hole : nearby) {
         UmbralBlackHoleLensEffect.ProjectedHole p = projectHole(hole, event);
         if (p != null) {
            projected.add(p);
         }
      }

      projected.sort(Comparator.comparingDouble(UmbralBlackHoleLensEffect.ProjectedHole::depth).reversed());
      return projected;
   }

   private static UmbralBlackHoleLensEffect.ProjectedHole projectHole(UmbralBlackHoleEntity hole, RenderLevelStageEvent event) {
      Camera camera = event.getCamera();
      Vec3 camPos = camera.getPosition();
      float partialTick = event.getPartialTick();
      double x = Mth.lerp((double)partialTick, hole.xo, hole.getX());
      double y = Mth.lerp((double)partialTick, hole.yo, hole.getY());
      double z = Mth.lerp((double)partialTick, hole.zo, hole.getZ());
      Matrix4f projection = new Matrix4f(event.getProjectionMatrix());
      Quaternionf inverseCamera = new Quaternionf(camera.rotation()).conjugate();
      Quaternionf cameraRotation = new Quaternionf(camera.rotation());
      UmbralBlackHoleLensEffect.ProjectedPoint center = projectWorldPoint((float)x, (float)y, (float)z, camPos, inverseCamera, projection);
      if (center == null) {
         return null;
      } else {
         float ndcX = center.ndcX;
         float ndcY = center.ndcY;
         if (!(Math.abs(ndcX) > 1.35F) && !(Math.abs(ndcY) > 1.35F)) {
            float centerU = 0.5F - ndcX * 0.5F;
            float centerV = 0.5F + ndcY * 0.5F;
            float worldRadius = 5.0F * hole.getVisualScale(partialTick);
            Vector3f camRight = new Vector3f(1.0F, 0.0F, 0.0F);
            cameraRotation.transform(camRight);
            Vector3f camUp = new Vector3f(0.0F, 1.0F, 0.0F);
            cameraRotation.transform(camUp);
            UmbralBlackHoleLensEffect.ProjectedPoint rightEdge = projectWorldPoint(
               (float)(x + (double)(camRight.x * worldRadius)),
               (float)(y + (double)(camRight.y * worldRadius)),
               (float)(z + (double)(camRight.z * worldRadius)),
               camPos,
               inverseCamera,
               projection
            );
            UmbralBlackHoleLensEffect.ProjectedPoint upEdge = projectWorldPoint(
               (float)(x + (double)(camUp.x * worldRadius)),
               (float)(y + (double)(camUp.y * worldRadius)),
               (float)(z + (double)(camUp.z * worldRadius)),
               camPos,
               inverseCamera,
               projection
            );
            if (rightEdge != null && upEdge != null) {
               float radiusRight = (float)Math.sqrt(
                     (double)((rightEdge.ndcX - ndcX) * (rightEdge.ndcX - ndcX) + (rightEdge.ndcY - ndcY) * (rightEdge.ndcY - ndcY))
                  )
                  * 0.5F;
               float radiusUp = (float)Math.sqrt((double)((upEdge.ndcX - ndcX) * (upEdge.ndcX - ndcX) + (upEdge.ndcY - ndcY) * (upEdge.ndcY - ndcY))) * 0.5F;
               float radius = Math.max(radiusRight, radiusUp);
               if (radius <= 5.0E-4F) {
                  return null;
               } else {
                  float edgeWidth = Math.max(radius * 0.34F, 0.014F);
                  float strength = Math.min(radius * 4.5F, 0.22F);
                  return new UmbralBlackHoleLensEffect.ProjectedHole(centerU, centerV, radius, edgeWidth, strength, center.clipW);
               }
            } else {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   private static UmbralBlackHoleLensEffect.ProjectedPoint projectWorldPoint(
      float worldX, float worldY, float worldZ, Vec3 camPos, Quaternionf inverseCamera, Matrix4f projection
   ) {
      Vector3f rel = new Vector3f(worldX - (float)camPos.x, worldY - (float)camPos.y, worldZ - (float)camPos.z);
      inverseCamera.transform(rel);
      float viewX = rel.x;
      float viewY = rel.y;
      float viewZ = -rel.z;
      Vector4f clip = new Vector4f(viewX, viewY, viewZ, 1.0F);
      projection.transform(clip);
      return clip.w <= 1.0E-4F ? null : new UmbralBlackHoleLensEffect.ProjectedPoint(clip.x / clip.w, clip.y / clip.w, clip.w);
   }

   private static void ensureScratchTarget(RenderTarget mainTarget) {
      if (scratchTarget == null) {
         scratchTarget = new TextureTarget(mainTarget.viewWidth, mainTarget.viewHeight, false, Minecraft.ON_OSX);
      } else {
         if (scratchTarget.viewWidth != mainTarget.viewWidth || scratchTarget.viewHeight != mainTarget.viewHeight) {
            scratchTarget.resize(mainTarget.viewWidth, mainTarget.viewHeight, Minecraft.ON_OSX);
         }
      }
   }

   private static void copyMainToScratch(RenderTarget mainTarget, TextureTarget scratch) {
      RenderSystem.assertOnRenderThread();
      GL30C.glBindFramebuffer(36008, mainTarget.frameBufferId);
      GL30C.glBindFramebuffer(36009, scratch.frameBufferId);
      GL30C.glBlitFramebuffer(0, 0, mainTarget.viewWidth, mainTarget.viewHeight, 0, 0, scratch.viewWidth, scratch.viewHeight, 16384, 9729);
      GL30C.glBindFramebuffer(36160, mainTarget.frameBufferId);
      mainTarget.bindWrite(false);
   }

   private static void applyLensPass(RenderTarget mainTarget, TextureTarget scratch, UmbralBlackHoleLensEffect.ProjectedHole hole) {
      RenderSystem.assertOnRenderThread();
      mainTarget.bindWrite(true);
      RenderSystem.viewport(0, 0, mainTarget.viewWidth, mainTarget.viewHeight);
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
      RenderSystem.disableBlend();
      lensShader.setSampler("DiffuseSampler", scratch.getColorTextureId());
      setUniform2("ScreenSize", (float)mainTarget.viewWidth, (float)mainTarget.viewHeight);
      setUniform2("Center", hole.centerU, hole.centerV);
      setUniform1("Radius", hole.radius);
      setUniform1("EdgeWidth", hole.edgeWidth);
      setUniform1("Strength", hole.strength);
      RenderSystem.setShader(() -> lensShader);
      Tesselator tessellator = Tesselator.getInstance();
      BufferBuilder builder = tessellator.getBuilder();
      builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      builder.vertex(-1.0, -1.0, 0.0).uv(0.0F, 0.0F).endVertex();
      builder.vertex(1.0, -1.0, 0.0).uv(1.0F, 0.0F).endVertex();
      builder.vertex(1.0, 1.0, 0.0).uv(1.0F, 1.0F).endVertex();
      builder.vertex(-1.0, 1.0, 0.0).uv(0.0F, 1.0F).endVertex();
      BufferUploader.drawWithShader(builder.end());
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
   }

   private static void setUniform1(String name, float a) {
      AbstractUniform uniform = lensShader.safeGetUniform(name);
      uniform.set(a);
   }

   private static void setUniform2(String name, float a, float b) {
      AbstractUniform uniform = lensShader.safeGetUniform(name);
      uniform.set(a, b);
   }

   @EventBusSubscriber(
      modid = "thedulling",
      value = {Dist.CLIENT},
      bus = Bus.FORGE
   )
   public static final class ForgeEvents {
      @SubscribeEvent
      public static void onRenderLevelStage(RenderLevelStageEvent event) {
         if (event.getStage() == Stage.AFTER_PARTICLES) {
            UmbralBlackHoleLensEffect.renderLensing(event);
         }
      }
   }

   @EventBusSubscriber(
      modid = "thedulling",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class ModEvents {
      @SubscribeEvent
      public static void registerShaders(RegisterShadersEvent event) throws IOException {
         event.registerShader(
            new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath("thedulling", "umbral_lens"), DefaultVertexFormat.POSITION_TEX),
            shader -> UmbralBlackHoleLensEffect.lensShader = shader
         );
      }
   }

   private static record ProjectedHole(float centerU, float centerV, float radius, float edgeWidth, float strength, float depth) {
   }

   private static record ProjectedPoint(float ndcX, float ndcY, float clipW) {
   }
}
