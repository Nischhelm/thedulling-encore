package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.mcreator.thedulling.entity.BurgeoningEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class BurgeoningSolarRenderEvents {
   private static final Map<Integer, BurgeoningSolarRenderEvents.ClientState> STATES = new HashMap<>();
   private static final int SPHERE_LAT = 10;
   private static final int SPHERE_LON = 20;
   private static final int RADIAL_SEGMENTS = 18;
   private static final int OUTER_LENGTH_SEGMENTS = 28;
   private static final int INNER_LENGTH_SEGMENTS = 12;
   private static final float ROUNDED_CAP_LENGTH = 0.38F;
   private static final float CONE_LENGTH = 0.55F;

   @SubscribeEvent
   public void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END && !STATES.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            STATES.clear();
         } else {
            Iterator<Entry<Integer, BurgeoningSolarRenderEvents.ClientState>> it = STATES.entrySet().iterator();

            while (it.hasNext()) {
               BurgeoningSolarRenderEvents.ClientState state = it.next().getValue();
               Entity entity = mc.level.getEntity(state.entityId);
               if (entity instanceof BurgeoningEntity && !entity.isRemoved()) {
                  state.missingTicks = 0;
               } else {
                  state.missingTicks++;
                  if (state.missingTicks > 10) {
                     it.remove();
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null) {
            PoseStack poseStack = event.getPoseStack();
            Vec3 cameraPos = event.getCamera().getPosition();
            float partialTick = event.getPartialTick();
            float time = (float)level.getGameTime() + partialTick;
            BufferSource bufferSource = mc.renderBuffers().bufferSource();
            VertexConsumer buffer = bufferSource.getBuffer(BurgeoningSolarRenderType.solar());

            for (Entity entity : level.entitiesForRendering()) {
               if (entity instanceof BurgeoningEntity) {
                  BurgeoningEntity burgeoning = (BurgeoningEntity)entity;
                  if (!burgeoning.isInvisible()) {
                     BurgeoningSolarRenderEvents.ClientState state = STATES.computeIfAbsent(burgeoning.getId(), BurgeoningSolarRenderEvents.ClientState::new);
                     updateState(state, burgeoning, partialTick);
                     boolean weakened = burgeoning.isWeakenedSolar();
                     float orbAlpha = computeOrbAlpha(burgeoning, partialTick);
                     if (orbAlpha > 0.01F) {
                        Vec3 orbRender = state.orbWorld.subtract(cameraPos);
                        poseStack.pushPose();
                        poseStack.translate(orbRender.x, orbRender.y, orbRender.z);
                        renderOrb(poseStack, buffer, time, orbAlpha, weakened);
                        poseStack.popPose();
                     }

                     if (state.beamAlpha > 0.01F) {
                        boolean healing = burgeoning.getSolarMode() == 2;
                        Vec3 start = state.orbWorld.subtract(cameraPos);
                        Vec3 end = state.beamEndWorld.subtract(cameraPos);
                        renderBeam(poseStack, buffer, start, end, healing, time, state.beamAlpha, weakened);
                     }
                  }
               }
            }

            bufferSource.endBatch(BurgeoningSolarRenderType.solar());
         }
      }
   }

   private static void updateState(BurgeoningSolarRenderEvents.ClientState state, BurgeoningEntity burgeoning, float partialTick) {
      Vec3 desiredOrbWorld;
      if (burgeoning.deathTime > 0) {
         if (!state.deathFrozen) {
            state.frozenOrbWorld = burgeoning.getSolarOrbWorldPos(partialTick);
            state.deathFrozen = true;
         }

         desiredOrbWorld = state.frozenOrbWorld != null ? state.frozenOrbWorld : burgeoning.getSolarOrbWorldPos(partialTick);
      } else {
         state.deathFrozen = false;
         state.frozenOrbWorld = null;
         desiredOrbWorld = burgeoning.getSolarOrbWorldPos(partialTick);
      }

      Vec3 desiredBeamEndWorld = burgeoning.getSolarBeamEnd();
      if (!state.initialized) {
         state.orbWorld = desiredOrbWorld;
         state.beamEndWorld = desiredBeamEndWorld;
         state.initialized = true;
      } else {
         double orbLerp = burgeoning.deathTime > 0 ? 0.12 : 0.35;
         state.orbWorld = state.orbWorld.lerp(desiredOrbWorld, orbLerp);
         state.beamEndWorld = state.beamEndWorld.lerp(desiredBeamEndWorld, 0.3);
      }

      float targetBeamAlpha = burgeoning.getSolarMode() != 0 && burgeoning.deathTime <= 0 ? 1.0F : 0.0F;
      state.beamAlpha = Mth.lerp(0.22F, state.beamAlpha, targetBeamAlpha);
   }

   private static float computeOrbAlpha(BurgeoningEntity burgeoning, float partialTick) {
      float spawnFade = smooth(Mth.clamp(((float)burgeoning.tickCount + partialTick) / 10.0F, 0.0F, 1.0F));
      if (burgeoning.deathTime > 0) {
         float deathFade = 1.0F - smooth(Mth.clamp(((float)burgeoning.deathTime + partialTick) / 40.0F, 0.0F, 1.0F));
         return spawnFade * deathFade;
      } else {
         return spawnFade;
      }
   }

   private static float smooth(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   private static void renderOrb(PoseStack poseStack, VertexConsumer vc, float time, float alphaMul, boolean weakened) {
      float pulse = 1.0F + Mth.sin(time * 0.24F) * 0.08F;
      float scale = weakened ? 0.5F : 1.0F;
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.0F));
      poseStack.mulPose(Axis.XP.rotationDegrees(18.0F + time * 1.3F));
      poseStack.mulPose(Axis.ZP.rotationDegrees(time * 1.1F));
      if (weakened) {
         renderSphere(poseStack, vc, 0.5F * pulse * scale, 0.66F, 0.82F, 1.0F, 0.22F * alphaMul);
         renderSphere(poseStack, vc, 0.42F * pulse * scale, 0.76F, 0.89F, 1.0F, 0.3F * alphaMul);
         renderSphere(poseStack, vc, 0.34F * pulse * scale, 0.88F, 0.96F, 1.0F, 0.42F * alphaMul);
         renderSphere(poseStack, vc, 0.26F * pulse * scale, 0.96F, 0.99F, 1.0F, 0.68F * alphaMul);
         renderSphere(poseStack, vc, 0.18F * pulse * scale, 1.0F, 1.0F, 1.0F, 0.96F * alphaMul);
      } else {
         renderSphere(poseStack, vc, 0.5F * pulse, 1.0F, 0.78F, 0.28F, 0.26F * alphaMul);
         renderSphere(poseStack, vc, 0.42F * pulse, 1.0F, 0.88F, 0.47F, 0.34F * alphaMul);
         renderSphere(poseStack, vc, 0.34F * pulse, 1.0F, 0.96F, 0.84F, 0.48F * alphaMul);
         renderSphere(poseStack, vc, 0.26F * pulse, 1.0F, 1.0F, 1.0F, 0.75F * alphaMul);
         renderSphere(poseStack, vc, 0.18F * pulse, 1.0F, 1.0F, 1.0F, 1.0F * alphaMul);
      }

      poseStack.popPose();
   }

   private static void renderBeam(PoseStack poseStack, VertexConsumer buffer, Vec3 start, Vec3 end, boolean healing, float time, float fade, boolean weakened) {
      Vec3 delta = end.subtract(start);
      float length = (float)delta.length();
      if (!(length <= 0.01F)) {
         poseStack.pushPose();
         poseStack.translate(start.x, start.y, start.z);
         Quaternionf rotation = new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float)delta.x / length, (float)delta.y / length, (float)delta.z / length);
         poseStack.mulPose(rotation);
         if (healing) {
            renderHealingBeam(poseStack, buffer, length, time, fade, weakened);
         } else {
            renderSolarBeam(poseStack, buffer, length, time, fade, weakened);
         }

         poseStack.popPose();
      }
   }

   private static void renderSolarBeam(PoseStack poseStack, VertexConsumer buffer, float length, float time, float fade, boolean weakened) {
      float scale = weakened ? 0.5F : 1.0F;
      float outer = 0.28F * scale;
      float mid1 = 0.21F * scale;
      float mid2 = 0.14F * scale;
      float core = 0.09F * scale;
      if (weakened) {
         renderPinnedBeamLayer(poseStack, buffer, length, outer, 0.66F, 0.82F, 1.0F, 0.2F * fade, false, time, 28);
         renderPinnedBeamLayer(poseStack, buffer, length, mid1, 0.78F, 0.9F, 1.0F, 0.3F * fade, false, time, 12);
         renderPinnedBeamLayer(poseStack, buffer, length, mid2, 0.9F, 0.97F, 1.0F, 0.44F * fade, false, time, 12);
         renderPinnedBeamLayer(poseStack, buffer, length, core, 0.98F, 1.0F, 1.0F, 0.82F * fade, false, time, 12);
         renderPinnedBeamLayer(poseStack, buffer, length, core * 0.55F, 1.0F, 1.0F, 1.0F, 1.0F * fade, false, time, 12);
      } else {
         renderPinnedBeamLayer(poseStack, buffer, length, outer, 1.0F, 0.76F, 0.26F, 0.22F * fade, false, time, 28);
         renderPinnedBeamLayer(poseStack, buffer, length, mid1, 1.0F, 0.88F, 0.5F, 0.32F * fade, false, time, 12);
         renderPinnedBeamLayer(poseStack, buffer, length, mid2, 1.0F, 0.97F, 0.88F, 0.48F * fade, false, time, 12);
         renderPinnedBeamLayer(poseStack, buffer, length, core, 1.0F, 1.0F, 1.0F, 0.9F * fade, false, time, 12);
         renderPinnedBeamLayer(poseStack, buffer, length, core * 0.55F, 1.0F, 1.0F, 1.0F, 1.0F * fade, false, time, 12);
      }
   }

   private static void renderHealingBeam(PoseStack poseStack, VertexConsumer buffer, float length, float time, float fade, boolean weakened) {
      float scale = weakened ? 0.5F : 1.0F;
      float outer = 0.1F * scale;
      float mid = 0.07F * scale;
      float core = 0.045F * scale;
      if (weakened) {
         renderRoundedBeamLayer(poseStack, buffer, length, outer, 0.66F, 0.82F, 1.0F, 0.18F * fade, true, time, 28);
         renderRoundedBeamLayer(poseStack, buffer, length, mid, 0.84F, 0.93F, 1.0F, 0.28F * fade, true, time, 12);
         renderRoundedBeamLayer(poseStack, buffer, length, core, 1.0F, 1.0F, 1.0F, 0.65F * fade, true, time, 12);
      } else {
         renderRoundedBeamLayer(poseStack, buffer, length, outer, 1.0F, 0.85F, 0.43F, 0.18F * fade, true, time, 28);
         renderRoundedBeamLayer(poseStack, buffer, length, mid, 1.0F, 0.95F, 0.84F, 0.28F * fade, true, time, 12);
         renderRoundedBeamLayer(poseStack, buffer, length, core, 1.0F, 1.0F, 1.0F, 0.65F * fade, true, time, 12);
      }
   }

   private static void renderPinnedBeamLayer(
      PoseStack poseStack,
      VertexConsumer buffer,
      float length,
      float radius,
      float r,
      float g,
      float b,
      float a,
      boolean ripple,
      float time,
      int lengthSegments
   ) {
      if (!(a <= 0.001F) && !(radius <= 0.001F) && !(length <= 0.01F)) {
         float startCap = Math.min(0.38F, length * 0.25F);
         float coneLen = Math.min(0.55F, length * 0.35F);
         float tubeEnd = Math.max(startCap, length - coneLen);
         renderRoundedStartCap(poseStack, buffer, 0.0F, startCap, radius, r, g, b, a);
         if (tubeEnd > startCap) {
            renderTube(poseStack, buffer, startCap, tubeEnd, radius, radius, r, g, b, a, ripple, time, lengthSegments, false);
         }

         renderConeEnd(poseStack, buffer, tubeEnd, length, radius, r, g, b, a, ripple, time);
      }
   }

   private static void renderRoundedBeamLayer(
      PoseStack poseStack,
      VertexConsumer buffer,
      float length,
      float radius,
      float r,
      float g,
      float b,
      float a,
      boolean ripple,
      float time,
      int lengthSegments
   ) {
      if (!(a <= 0.001F) && !(radius <= 0.001F) && !(length <= 0.01F)) {
         float capLen = Math.min(0.38F, length * 0.28F);
         float tubeEnd = Math.max(capLen, length - capLen);
         renderRoundedStartCap(poseStack, buffer, 0.0F, capLen, radius, r, g, b, a);
         if (tubeEnd > capLen) {
            renderTube(poseStack, buffer, capLen, tubeEnd, radius, radius, r, g, b, a, ripple, time, lengthSegments, true);
         }

         renderRoundedEndCap(poseStack, buffer, length - capLen, length, radius, r, g, b, a);
      }
   }

   private static void renderRoundedStartCap(
      PoseStack poseStack, VertexConsumer buffer, float z0, float z1, float baseRadius, float r, float g, float b, float a
   ) {
      int slices = 6;

      for (int i = 0; i < slices; i++) {
         float t0 = (float)i / (float)slices;
         float t1 = (float)(i + 1) / (float)slices;
         float radius0 = baseRadius * Mth.sin(t0 * (float) (Math.PI / 2));
         float radius1 = baseRadius * Mth.sin(t1 * (float) (Math.PI / 2));
         float segZ0 = Mth.lerp(t0, z0, z1);
         float segZ1 = Mth.lerp(t1, z0, z1);
         renderTube(poseStack, buffer, segZ0, segZ1, radius0, radius1, r, g, b, a, false, 0.0F, 1, false);
      }
   }

   private static void renderRoundedEndCap(PoseStack poseStack, VertexConsumer buffer, float z0, float z1, float baseRadius, float r, float g, float b, float a) {
      int slices = 6;

      for (int i = 0; i < slices; i++) {
         float t0 = (float)i / (float)slices;
         float t1 = (float)(i + 1) / (float)slices;
         float radius0 = baseRadius * Mth.sin((1.0F - t0) * (float) (Math.PI / 2));
         float radius1 = baseRadius * Mth.sin((1.0F - t1) * (float) (Math.PI / 2));
         float segZ0 = Mth.lerp(t0, z0, z1);
         float segZ1 = Mth.lerp(t1, z0, z1);
         renderTube(poseStack, buffer, segZ0, segZ1, radius0, radius1, r, g, b, a, false, 0.0F, 1, false);
      }
   }

   private static void renderConeEnd(
      PoseStack poseStack, VertexConsumer buffer, float z0, float z1, float baseRadius, float r, float g, float b, float a, boolean ripple, float time
   ) {
      int slices = 6;

      for (int i = 0; i < slices; i++) {
         float t0 = (float)i / (float)slices;
         float t1 = (float)(i + 1) / (float)slices;
         float radius0 = Mth.lerp(t0, baseRadius, 0.0F);
         float radius1 = Mth.lerp(t1, baseRadius, 0.0F);
         float segZ0 = Mth.lerp(t0, z0, z1);
         float segZ1 = Mth.lerp(t1, z0, z1);
         renderTube(poseStack, buffer, segZ0, segZ1, radius0, radius1, r, g, b, a, ripple, time, 1, false);
      }
   }

   private static void renderTube(
      PoseStack poseStack,
      VertexConsumer buffer,
      float z0,
      float z1,
      float radius0,
      float radius1,
      float r,
      float g,
      float b,
      float a,
      boolean ripple,
      float time,
      int lengthSegments,
      boolean strongRipple
   ) {
      Matrix4f matrix = poseStack.last().pose();

      for (int seg = 0; seg < lengthSegments; seg++) {
         float t0 = (float)seg / (float)lengthSegments;
         float t1 = (float)(seg + 1) / (float)lengthSegments;
         float zz0 = Mth.lerp(t0, z0, z1);
         float zz1 = Mth.lerp(t1, z0, z1);
         float rr0 = Mth.lerp(t0, radius0, radius1);
         float rr1 = Mth.lerp(t1, radius0, radius1);
         if (ripple) {
            float amp = strongRipple ? 0.18F : 0.1F;
            rr0 *= 1.0F + amp * Mth.sin(zz0 * 10.0F - time * 0.85F);
            rr1 *= 1.0F + amp * Mth.sin(zz1 * 10.0F - time * 0.85F);
         }

         for (int i = 0; i < 18; i++) {
            float ang0 = (float)((Math.PI * 2) * (double)i / 18.0);
            float ang1 = (float)((Math.PI * 2) * (double)(i + 1) / 18.0);
            float x00 = Mth.cos(ang0) * rr0;
            float y00 = Mth.sin(ang0) * rr0;
            float x10 = Mth.cos(ang1) * rr0;
            float y10 = Mth.sin(ang1) * rr0;
            float x01 = Mth.cos(ang0) * rr1;
            float y01 = Mth.sin(ang0) * rr1;
            float x11 = Mth.cos(ang1) * rr1;
            float y11 = Mth.sin(ang1) * rr1;
            addQuad(buffer, matrix, x00, y00, zz0, x10, y10, zz0, x11, y11, zz1, x01, y01, zz1, r, g, b, a);
         }
      }
   }

   private static void addQuad(
      VertexConsumer buffer,
      Matrix4f matrix,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      float r,
      float g,
      float b,
      float a
   ) {
      buffer.vertex(matrix, x0, y0, z0).color(r, g, b, a).endVertex();
      buffer.vertex(matrix, x1, y1, z1).color(r, g, b, a).endVertex();
      buffer.vertex(matrix, x2, y2, z2).color(r, g, b, a).endVertex();
      buffer.vertex(matrix, x3, y3, z3).color(r, g, b, a).endVertex();
   }

   private static void renderSphere(PoseStack poseStack, VertexConsumer vc, float radius, float r, float g, float b, float a) {
      Matrix4f mat = poseStack.last().pose();

      for (int lat = 0; lat < 10; lat++) {
         float v0 = (float)lat / 10.0F;
         float v1 = (float)(lat + 1) / 10.0F;
         float phi0 = (float)((-Math.PI / 2) + Math.PI * (double)v0);
         float phi1 = (float)((-Math.PI / 2) + Math.PI * (double)v1);

         for (int lon = 0; lon < 20; lon++) {
            float u0 = (float)lon / 20.0F;
            float u1 = (float)(lon + 1) / 20.0F;
            float theta0 = (float)((Math.PI * 2) * (double)u0);
            float theta1 = (float)((Math.PI * 2) * (double)u1);
            Vector3f p00 = spherePos(theta0, phi0, radius);
            Vector3f p10 = spherePos(theta1, phi0, radius);
            Vector3f p11 = spherePos(theta1, phi1, radius);
            Vector3f p01 = spherePos(theta0, phi1, radius);
            vc.vertex(mat, p00.x, p00.y, p00.z).color(r, g, b, a).endVertex();
            vc.vertex(mat, p10.x, p10.y, p10.z).color(r, g, b, a).endVertex();
            vc.vertex(mat, p11.x, p11.y, p11.z).color(r, g, b, a).endVertex();
            vc.vertex(mat, p01.x, p01.y, p01.z).color(r, g, b, a).endVertex();
         }
      }
   }

   private static Vector3f spherePos(float theta, float phi, float radius) {
      float cosPhi = Mth.cos(phi);
      float x = radius * cosPhi * Mth.cos(theta);
      float y = radius * Mth.sin(phi);
      float z = radius * cosPhi * Mth.sin(theta);
      return new Vector3f(x, y, z);
   }

   private static final class ClientState {
      private final int entityId;
      private Vec3 orbWorld = Vec3.ZERO;
      private Vec3 beamEndWorld = Vec3.ZERO;
      private Vec3 frozenOrbWorld = null;
      private float beamAlpha = 0.0F;
      private boolean initialized = false;
      private boolean deathFrozen = false;
      private int missingTicks = 0;

      private ClientState(int entityId) {
         this.entityId = entityId;
      }
   }
}
