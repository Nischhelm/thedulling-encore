package net.mcreator.thedulling;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.mcreator.thedulling.block.SeamlessPortalBlock;
import net.minecraft.client.Camera;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT}
)
public final class SeamlessPortalClientRenderer {
   private static final int PORTAL_TEXTURE_WIDTH = 512;
   private static final int PORTAL_TEXTURE_HEIGHT = 1024;
   private static final double MAX_RENDER_DISTANCE = 72.0;
   private static final double SURFACE_OFFSET = 0.015;
   private static final double PORTAL_CAMERA_EXIT_OFFSET = 0.22;
   private static final int CLIENT_STARTUP_GRACE_TICKS = 80;
   private static final int MAX_PORTALS_RENDERED_PER_FRAME = 2;
   private static final double MIN_PORTAL_PIXEL_HEIGHT = 18.0;
   private static final double PORTAL_BOUNDING_RADIUS = 1.12;
   private static final int GIZMO_SCAN_RADIUS = 12;
   private static final int GIZMO_SCAN_INTERVAL_FRAMES = 8;
   private static final double GIZMO_ARROW_LENGTH = 0.85;
   private static final double GIZMO_HEAD_LENGTH = 0.2;
   private static final double GIZMO_HEAD_WIDTH = 0.12;
   private static TextureTarget portalTarget = null;
   private static boolean renderingPortalView = false;
   private static int clientFrameCounter = 0;
   private static int lastGizmoScanFrame = -999999;
   private static final List<BlockPos> unlinkedGizmoPortals = new ArrayList<>();
   private static int lastBlackFallbackScanFrame = -999999;
   private static final List<BlockPos> blackFallbackPortals = new ArrayList<>();

   private SeamlessPortalClientRenderer() {
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         if (!renderingPortalView) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null && minecraft.player != null && minecraft.screen == null) {
               clientFrameCounter++;
               Camera outerCamera = event.getCamera();
               Vec3 outerCameraPos = outerCamera.getPosition();
               Matrix4f outerModelViewMatrix = new Matrix4f(event.getPoseStack().last().pose());
               boolean transparentPortals = transparentPortalsEnabled(minecraft);
               if (transparentPortals) {
                  if (minecraft.player.tickCount >= 80) {
                     renderLinkedPortals(minecraft, event, outerCamera, outerCameraPos, outerModelViewMatrix);
                  }

                  drawUnlinkedPortalGizmos(minecraft, outerModelViewMatrix, outerCameraPos);
               } else {
                  releasePortalRenderTarget();
                  drawBlackFallbackPortals(minecraft, outerModelViewMatrix, outerCameraPos);
                  drawUnlinkedPortalGizmos(minecraft, outerModelViewMatrix, outerCameraPos);
               }
            }
         }
      }
   }

   private static void renderLinkedPortals(
      Minecraft minecraft, RenderLevelStageEvent event, Camera outerCamera, Vec3 outerCameraPos, Matrix4f outerModelViewMatrix
   ) {
      ResourceLocation dimension = minecraft.level.dimension().location();
      List<SeamlessPortalClientCache.ClientLink> links = SeamlessPortalClientCache.getLinks(dimension);
      if (!links.isEmpty()) {
         Vector3f lookVector = outerCamera.getLookVector();
         Vec3 outerCameraLook = new Vec3((double)lookVector.x(), (double)lookVector.y(), (double)lookVector.z()).normalize();
         List<SeamlessPortalClientRenderer.ChosenPortal> visiblePortals = collectVisiblePortals(minecraft, dimension, links, outerCameraPos, outerCameraLook);
         if (!visiblePortals.isEmpty()) {
            ensureRenderTarget();
            int rendered = 0;

            for (SeamlessPortalClientRenderer.ChosenPortal portal : visiblePortals) {
               if (rendered >= 2) {
                  break;
               }

               renderLinkedViewToTarget(minecraft, event, portal);
               drawPortalSurface(outerModelViewMatrix, outerCameraPos, portal.fromPose());
               rendered++;
            }
         }
      }
   }

   private static List<SeamlessPortalClientRenderer.ChosenPortal> collectVisiblePortals(
      Minecraft minecraft, ResourceLocation dimension, List<SeamlessPortalClientCache.ClientLink> links, Vec3 cameraPos, Vec3 cameraLook
   ) {
      List<SeamlessPortalClientRenderer.ChosenPortal> candidates = new ArrayList<>();
      double maxDistanceSqr = 5184.0;

      for (SeamlessPortalClientCache.ClientLink link : links) {
         BlockPos fromPos = link.from();
         BlockPos toPos = link.to();
         if (isValidPortalBlock(minecraft, fromPos) && isValidPortalBlock(minecraft, toPos)) {
            SeamlessPortalMath.PortalPose fromPose = SeamlessPortalMath.poseFromBlock(minecraft.level, fromPos);
            SeamlessPortalMath.PortalPose toPose = SeamlessPortalMath.poseFromBlock(minecraft.level, toPos);
            double distanceSqr = fromPose.center().distanceToSqr(cameraPos);
            if (!(distanceSqr > maxDistanceSqr)) {
               double distance = Math.sqrt(Math.max(1.0E-4, distanceSqr));
               double pixelHeight = estimatePortalPixelHeight(minecraft, distance);
               if (!(pixelHeight < 18.0) && isRoughlyInView(cameraLook, cameraPos, fromPose, distance) && !isOccluded(minecraft, cameraPos, fromPose, distance)
                  )
                {
                  double priority = pixelHeight / Math.max(1.0, distance);
                  candidates.add(
                     new SeamlessPortalClientRenderer.ChosenPortal(
                        dimension, fromPos.immutable(), toPos.immutable(), fromPose, toPose, distanceSqr, pixelHeight, priority
                     )
                  );
               }
            }
         }
      }

      candidates.sort(Comparator.comparingDouble(SeamlessPortalClientRenderer.ChosenPortal::priority).reversed());
      if (candidates.size() > 2) {
         candidates = new ArrayList<>(candidates.subList(0, 2));
      }

      candidates.sort(Comparator.comparingDouble(SeamlessPortalClientRenderer.ChosenPortal::distanceSqr).reversed());
      return candidates;
   }

   private static boolean isValidPortalBlock(Minecraft minecraft, BlockPos pos) {
      return minecraft.level != null && minecraft.level.isLoaded(pos) && minecraft.level.getBlockState(pos).getBlock() instanceof SeamlessPortalBlock;
   }

   private static void ensureRenderTarget() {
      if (portalTarget == null) {
         portalTarget = new TextureTarget(512, 1024, true, Minecraft.ON_OSX);
         portalTarget.setClearColor(0.0F, 0.0F, 0.0F, 1.0F);
      }
   }

   private static double estimatePortalPixelHeight(Minecraft minecraft, double distance) {
      double verticalFovRadians = Math.toRadians(70.0);
      double angularHeight = 2.0 * Math.atan(1.0 / Math.max(0.01, distance));
      return (double)minecraft.getWindow().getHeight() * angularHeight / verticalFovRadians;
   }

   private static boolean isRoughlyInView(Vec3 cameraLook, Vec3 cameraPos, SeamlessPortalMath.PortalPose pose, double distance) {
      Vec3 toPortal = pose.center().subtract(cameraPos);
      if (toPortal.lengthSqr() < 1.0E-4) {
         return true;
      } else {
         Vec3 toPortalDir = toPortal.normalize();
         double angularRadius = Math.atan(1.12 / Math.max(0.01, distance));
         double generousHalfFov = Math.toRadians(62.0);
         double minimumDot = Math.cos(generousHalfFov + angularRadius);
         return cameraLook.dot(toPortalDir) >= minimumDot;
      }
   }

   private static boolean isOccluded(Minecraft minecraft, Vec3 cameraPos, SeamlessPortalMath.PortalPose pose, double distance) {
      if (minecraft.level != null && minecraft.player != null && !(distance < 2.0)) {
         for (Vec3 sample : portalVisibilitySamples(cameraPos, pose)) {
            if (isLineClearToSample(minecraft, cameraPos, sample)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static Vec3[] portalVisibilitySamples(Vec3 cameraPos, SeamlessPortalMath.PortalPose pose) {
      Vec3 center = pose.center();
      double side = Math.signum(cameraPos.subtract(center).dot(pose.normal()));
      if (side == 0.0) {
         side = 1.0;
      }

      Vec3 offset = pose.normal().scale(side * 0.08);
      Vec3 right = pose.right().scale(pose.width() * 0.38);
      Vec3 up = pose.up().scale(pose.height() * 0.38);
      return new Vec3[]{
         center.add(offset),
         center.subtract(right).subtract(up).add(offset),
         center.add(right).subtract(up).add(offset),
         center.add(right).add(up).add(offset),
         center.subtract(right).add(up).add(offset)
      };
   }

   private static boolean isLineClearToSample(Minecraft minecraft, Vec3 from, Vec3 to) {
      HitResult hit = minecraft.level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, minecraft.player));
      return hit.getType() == Type.MISS || hit.getLocation().distanceToSqr(to) <= 0.04000000000000001;
   }

   private static void renderLinkedViewToTarget(Minecraft minecraft, RenderLevelStageEvent event, SeamlessPortalClientRenderer.ChosenPortal chosen) {
      if (minecraft.level != null && minecraft.player != null && portalTarget != null) {
         SeamlessPortalMath.PortalPose exitPose = chosen.toPose();
         Vec3 virtualCameraPos = exitPose.center().add(exitPose.normal().scale(0.22));
         Vec3 virtualLook = exitPose.normal().normalize();
         float virtualYaw = SeamlessPortalMath.yawFromLookVector(virtualLook);
         float virtualPitch = SeamlessPortalMath.pitchFromLookVector(virtualLook);
         Matrix4f portalProjection = buildStablePortalProjection();
         renderingPortalView = true;
         RenderTarget oldMainTarget = minecraft.getMainRenderTarget();
         HitResult oldHitResult = minecraft.hitResult;
         CloudStatus oldClouds = (CloudStatus)minecraft.options.cloudStatus().get();
         Matrix4f oldProjectionMatrix = new Matrix4f(RenderSystem.getProjectionMatrix());

         try {
            minecraft.options.cloudStatus().set(CloudStatus.OFF);
            minecraft.hitResult = null;
            ((SeamlessPortalMinecraftAccessor)minecraft).thedulling$setMainRenderTarget(portalTarget);
            portalTarget.bindWrite(true);
            RenderSystem.viewport(0, 0, 512, 1024);
            RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
            RenderSystem.clearDepth(1.0);
            RenderSystem.clear(16640, Minecraft.ON_OSX);
            SeamlessPortalCameraOverride.push(virtualCameraPos, virtualYaw, virtualPitch);
            SeamlessPortalProjectionOverride.push(portalProjection);
            minecraft.gameRenderer.renderLevel(event.getPartialTick(), System.nanoTime(), new PoseStack());
            SeamlessPortalProjectionOverride.pop();
            SeamlessPortalCameraOverride.pop();
            portalTarget.unbindWrite();
         } finally {
            SeamlessPortalProjectionOverride.pop();
            SeamlessPortalCameraOverride.pop();
            ((SeamlessPortalMinecraftAccessor)minecraft).thedulling$setMainRenderTarget(oldMainTarget);
            oldMainTarget.bindWrite(true);
            minecraft.hitResult = oldHitResult;
            minecraft.options.cloudStatus().set(oldClouds);
            minecraft.gameRenderer.resetProjectionMatrix(oldProjectionMatrix);
            RenderSystem.viewport(0, 0, minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight());
            renderingPortalView = false;
         }
      }
   }

   private static Matrix4f buildStablePortalProjection() {
      double near = 0.05;
      double far = Math.max(256.0, (double)Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0 * 4.0);
      return new Matrix4f().perspective((float)Math.toRadians(70.0), 0.5F, (float)near, (float)far);
   }

   private static void drawPortalSurface(Matrix4f outerModelViewMatrix, Vec3 cameraPos, SeamlessPortalMath.PortalPose pose) {
      if (portalTarget != null) {
         Vec3 center = pose.center().add(pose.normal().scale(0.015));
         Vec3 right = pose.right().scale(pose.width() * 0.5);
         Vec3 up = pose.up().scale(pose.height() * 0.5);
         Vec3 bottomLeft = center.subtract(right).subtract(up);
         Vec3 bottomRight = center.add(right).subtract(up);
         Vec3 topRight = center.add(right).add(up);
         Vec3 topLeft = center.subtract(right).add(up);
         Matrix4f matrix = new Matrix4f(outerModelViewMatrix);
         matrix.translate((float)(-cameraPos.x), (float)(-cameraPos.y), (float)(-cameraPos.z));
         RenderSystem.disableBlend();
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(true);
         RenderSystem.disableCull();
         RenderSystem.setShader(GameRenderer::getPositionTexShader);
         RenderSystem.setShaderTexture(0, portalTarget.getColorTextureId());
         portalTarget.bindRead();
         Tesselator tesselator = Tesselator.getInstance();
         BufferBuilder buffer = tesselator.getBuilder();
         buffer.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
         buffer.vertex(matrix, (float)bottomLeft.x, (float)bottomLeft.y, (float)bottomLeft.z).uv(0.0F, 0.0F).endVertex();
         buffer.vertex(matrix, (float)bottomRight.x, (float)bottomRight.y, (float)bottomRight.z).uv(1.0F, 0.0F).endVertex();
         buffer.vertex(matrix, (float)topRight.x, (float)topRight.y, (float)topRight.z).uv(1.0F, 1.0F).endVertex();
         buffer.vertex(matrix, (float)topLeft.x, (float)topLeft.y, (float)topLeft.z).uv(0.0F, 1.0F).endVertex();
         tesselator.end();
         RenderSystem.enableCull();
         RenderSystem.depthMask(true);
         RenderSystem.disableBlend();
      }
   }

   private static boolean transparentPortalsEnabled(Minecraft minecraft) {
      return minecraft != null && minecraft.level != null ? TransparentPortalsClientState.enabled() : true;
   }

   private static void releasePortalRenderTarget() {
      if (portalTarget != null) {
         portalTarget.destroyBuffers();
         portalTarget = null;
      }
   }

   private static void drawBlackFallbackPortals(Minecraft minecraft, Matrix4f outerModelViewMatrix, Vec3 cameraPos) {
      if (minecraft.level != null && minecraft.player != null) {
         if (clientFrameCounter - lastBlackFallbackScanFrame >= 8) {
            rescanBlackFallbackPortals(minecraft, cameraPos);
         }

         if (!blackFallbackPortals.isEmpty()) {
            Matrix4f matrix = new Matrix4f(outerModelViewMatrix);
            matrix.translate((float)(-cameraPos.x), (float)(-cameraPos.y), (float)(-cameraPos.z));
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder buffer = tesselator.getBuilder();
            buffer.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

            for (BlockPos pos : blackFallbackPortals) {
               if (minecraft.level.isLoaded(pos)) {
                  BlockState state = minecraft.level.getBlockState(pos);
                  if (state.getBlock() instanceof SeamlessPortalBlock) {
                     SeamlessPortalMath.PortalPose pose = SeamlessPortalMath.poseFromBlock(minecraft.level, pos);
                     drawBlackPortalQuad(buffer, matrix, pose);
                  }
               }
            }

            tesselator.end();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
         }
      }
   }

   private static void rescanBlackFallbackPortals(Minecraft minecraft, Vec3 cameraPos) {
      lastBlackFallbackScanFrame = clientFrameCounter;
      blackFallbackPortals.clear();
      if (minecraft.level != null && minecraft.player != null) {
         double maxDistanceSqr = 5184.0;
         ResourceLocation dimension = minecraft.level.dimension().location();

         for (SeamlessPortalClientCache.ClientLink link : SeamlessPortalClientCache.getLinks(dimension)) {
            addBlackFallbackPortalIfValid(minecraft, link.from(), cameraPos, maxDistanceSqr);
            addBlackFallbackPortalIfValid(minecraft, link.to(), cameraPos, maxDistanceSqr);
         }

         BlockPos center = minecraft.player.blockPosition();
         int r = 12;

         for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            addBlackFallbackPortalIfValid(minecraft, pos.immutable(), cameraPos, maxDistanceSqr);
         }
      }
   }

   private static void addBlackFallbackPortalIfValid(Minecraft minecraft, BlockPos pos, Vec3 cameraPos, double maxDistanceSqr) {
      if (minecraft.level != null && pos != null) {
         BlockPos immutable = pos.immutable();
         if (!blackFallbackPortals.contains(immutable)) {
            if (minecraft.level.isLoaded(immutable)) {
               BlockState state = minecraft.level.getBlockState(immutable);
               if (state.getBlock() instanceof SeamlessPortalBlock) {
                  SeamlessPortalMath.PortalPose pose = SeamlessPortalMath.poseFromBlock(minecraft.level, immutable);
                  if (!(pose.center().distanceToSqr(cameraPos) > maxDistanceSqr)) {
                     blackFallbackPortals.add(immutable);
                  }
               }
            }
         }
      }
   }

   private static void drawBlackPortalQuad(BufferBuilder buffer, Matrix4f matrix, SeamlessPortalMath.PortalPose pose) {
      Vec3 center = pose.center().add(pose.normal().scale(0.015));
      Vec3 right = pose.right().scale(pose.width() * 0.5);
      Vec3 up = pose.up().scale(pose.height() * 0.5);
      Vec3 bottomLeft = center.subtract(right).subtract(up);
      Vec3 bottomRight = center.add(right).subtract(up);
      Vec3 topRight = center.add(right).add(up);
      Vec3 topLeft = center.subtract(right).add(up);
      buffer.vertex(matrix, (float)bottomLeft.x, (float)bottomLeft.y, (float)bottomLeft.z).color(0.0F, 0.0F, 0.0F, 1.0F).endVertex();
      buffer.vertex(matrix, (float)bottomRight.x, (float)bottomRight.y, (float)bottomRight.z).color(0.0F, 0.0F, 0.0F, 1.0F).endVertex();
      buffer.vertex(matrix, (float)topRight.x, (float)topRight.y, (float)topRight.z).color(0.0F, 0.0F, 0.0F, 1.0F).endVertex();
      buffer.vertex(matrix, (float)topLeft.x, (float)topLeft.y, (float)topLeft.z).color(0.0F, 0.0F, 0.0F, 1.0F).endVertex();
   }

   private static void drawUnlinkedPortalGizmos(Minecraft minecraft, Matrix4f outerModelViewMatrix, Vec3 cameraPos) {
      if (minecraft.level != null && minecraft.player != null) {
         if (clientFrameCounter - lastGizmoScanFrame >= 8) {
            rescanUnlinkedPortalGizmos(minecraft);
         }

         if (!unlinkedGizmoPortals.isEmpty()) {
            Matrix4f matrix = new Matrix4f(outerModelViewMatrix);
            matrix.translate((float)(-cameraPos.x), (float)(-cameraPos.y), (float)(-cameraPos.z));
            RenderSystem.disableDepthTest();
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(false);
            RenderSystem.lineWidth(3.0F);
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder buffer = tesselator.getBuilder();
            buffer.begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR);

            for (BlockPos pos : unlinkedGizmoPortals) {
               if (minecraft.level.isLoaded(pos)) {
                  BlockState state = minecraft.level.getBlockState(pos);
                  if (state.getBlock() instanceof SeamlessPortalBlock) {
                     SeamlessPortalMath.PortalPose pose = SeamlessPortalMath.poseFromBlock(minecraft.level, pos);
                     drawPortalOutline(buffer, matrix, pose);
                     drawPortalArrow(buffer, matrix, pose);
                  }
               }
            }

            tesselator.end();
            RenderSystem.lineWidth(1.0F);
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
         }
      }
   }

   private static void rescanUnlinkedPortalGizmos(Minecraft minecraft) {
      lastGizmoScanFrame = clientFrameCounter;
      unlinkedGizmoPortals.clear();
      if (minecraft.level != null && minecraft.player != null) {
         ResourceLocation dimension = minecraft.level.dimension().location();
         BlockPos center = minecraft.player.blockPosition();
         int r = 12;

         for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            BlockPos immutable = pos.immutable();
            if (minecraft.level.isLoaded(immutable)) {
               BlockState state = minecraft.level.getBlockState(immutable);
               if (state.getBlock() instanceof SeamlessPortalBlock && !SeamlessPortalClientCache.isLinked(dimension, immutable)) {
                  unlinkedGizmoPortals.add(immutable);
               }
            }
         }
      }
   }

   private static void drawPortalOutline(BufferBuilder buffer, Matrix4f matrix, SeamlessPortalMath.PortalPose pose) {
      Vec3[] corners = SeamlessPortalMath.portalCorners(pose);
      drawLine(buffer, matrix, corners[0], corners[1], 0.1F, 0.9F, 1.0F, 1.0F);
      drawLine(buffer, matrix, corners[1], corners[2], 0.1F, 0.9F, 1.0F, 1.0F);
      drawLine(buffer, matrix, corners[2], corners[3], 0.1F, 0.9F, 1.0F, 1.0F);
      drawLine(buffer, matrix, corners[3], corners[0], 0.1F, 0.9F, 1.0F, 1.0F);
   }

   private static void drawPortalArrow(BufferBuilder buffer, Matrix4f matrix, SeamlessPortalMath.PortalPose pose) {
      Vec3 start = pose.center();
      Vec3 tip = pose.center().add(pose.normal().scale(0.85));
      Vec3 headBase = tip.subtract(pose.normal().scale(0.2));
      Vec3 headRightA = headBase.add(pose.right().scale(0.12));
      Vec3 headRightB = headBase.subtract(pose.right().scale(0.12));
      Vec3 headUpA = headBase.add(pose.up().scale(0.12));
      Vec3 headUpB = headBase.subtract(pose.up().scale(0.12));
      drawLine(buffer, matrix, start, tip, 1.0F, 0.75F, 0.05F, 1.0F);
      drawLine(buffer, matrix, tip, headRightA, 1.0F, 0.75F, 0.05F, 1.0F);
      drawLine(buffer, matrix, tip, headRightB, 1.0F, 0.75F, 0.05F, 1.0F);
      drawLine(buffer, matrix, tip, headUpA, 1.0F, 0.75F, 0.05F, 1.0F);
      drawLine(buffer, matrix, tip, headUpB, 1.0F, 0.75F, 0.05F, 1.0F);
   }

   private static void drawLine(BufferBuilder buffer, Matrix4f matrix, Vec3 a, Vec3 b, float r, float g, float blue, float alpha) {
      buffer.vertex(matrix, (float)a.x, (float)a.y, (float)a.z).color(r, g, blue, alpha).endVertex();
      buffer.vertex(matrix, (float)b.x, (float)b.y, (float)b.z).color(r, g, blue, alpha).endVertex();
   }

   public static boolean isRenderingPortalView() {
      return renderingPortalView;
   }

   private static record ChosenPortal(
      ResourceLocation dimension,
      BlockPos fromPos,
      BlockPos toPos,
      SeamlessPortalMath.PortalPose fromPose,
      SeamlessPortalMath.PortalPose toPose,
      double distanceSqr,
      double pixelHeight,
      double priority
   ) {
   }
}
