package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.ChaosBeamManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class ChaosBeamRenderer {
   private static final Map<UUID, ChaosBeamRenderer.ClientBeamState> ACTIVE_BEAMS = new HashMap<>();
   private static final float OUTER_RADIUS = 0.3F;
   private static final float MID_RADIUS_1 = 0.24F;
   private static final float MID_RADIUS_2 = 0.17F;
   private static final float CORE_RADIUS = 0.09F;
   private static final int RADIAL_SEGMENTS = 18;
   private static final int OUTER_LENGTH_SEGMENTS = 28;
   private static final int INNER_LENGTH_SEGMENTS = 12;
   private static final float CAP_LENGTH = 0.65F;

   private ChaosBeamRenderer() {
   }

   public static void startBeam(UUID ownerId, boolean mainHand) {
      ChaosBeamRenderer.ClientBeamState state = ACTIVE_BEAMS.get(ownerId);
      if (state == null) {
         state = new ChaosBeamRenderer.ClientBeamState(ownerId, mainHand);
         ACTIVE_BEAMS.put(ownerId, state);
      } else {
         state.mainHand = mainHand;
         state.ageTicks = 0;
         state.releasing = false;
         state.releaseTicks = 0;
         state.missingTicks = 0;
      }
   }

   public static void stopBeam(UUID ownerId) {
      ChaosBeamRenderer.ClientBeamState state = ACTIVE_BEAMS.get(ownerId);
      if (state != null && !state.releasing) {
         state.releasing = true;
         state.releaseTicks = 0;
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END && !ACTIVE_BEAMS.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            ACTIVE_BEAMS.clear();
         } else {
            Iterator<Entry<UUID, ChaosBeamRenderer.ClientBeamState>> it = ACTIVE_BEAMS.entrySet().iterator();

            while (it.hasNext()) {
               ChaosBeamRenderer.ClientBeamState state = it.next().getValue();
               Player owner = mc.level.getPlayerByUUID(state.ownerId);
               if (owner != null && owner.isAlive() && !owner.isRemoved()) {
                  state.missingTicks = 0;
                  state.ageTicks++;
                  if (state.releasing) {
                     state.releaseTicks++;
                     if (state.releaseTicks >= 5) {
                        it.remove();
                     }
                  }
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
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS && !ACTIVE_BEAMS.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null) {
            PoseStack poseStack = event.getPoseStack();
            Vec3 cameraPos = event.getCamera().getPosition();
            float partialTick = event.getPartialTick();
            float time = (float)level.getGameTime() + partialTick;
            BufferSource bufferSource = mc.renderBuffers().bufferSource();
            VertexConsumer buffer = bufferSource.getBuffer(ChaosBeamRenderTypes.chaosBeam());

            for (ChaosBeamRenderer.ClientBeamState state : ACTIVE_BEAMS.values()) {
               AbstractClientPlayer owner = (AbstractClientPlayer)level.getPlayerByUUID(state.ownerId);
               if (owner != null) {
                  ChaosBeamManager.BeamTrace trace = ChaosBeamManager.traceBeam(level, owner, state.mainHand);
                  Vec3 start = trace.start.subtract(cameraPos);
                  Vec3 end = trace.end.subtract(cameraPos);
                  Vec3 delta = end.subtract(start);
                  float length = (float)delta.length();
                  if (!(length <= 0.01F)) {
                     float fade = computeFade(state);
                     float scale = 0.35F + 0.65F * fade;
                     poseStack.pushPose();
                     poseStack.translate(start.x, start.y, start.z);
                     Quaternionf rotation = new Quaternionf()
                        .rotationTo(0.0F, 0.0F, 1.0F, (float)delta.x / length, (float)delta.y / length, (float)delta.z / length);
                     poseStack.mulPose(rotation);
                     renderLayeredBeam(poseStack, buffer, length, time, fade, scale);
                     poseStack.popPose();
                  }
               }
            }

            bufferSource.endBatch(ChaosBeamRenderTypes.chaosBeam());
         }
      }
   }

   private static float computeFade(ChaosBeamRenderer.ClientBeamState state) {
      float intro = smooth(Mth.clamp((float)state.ageTicks / 5.0F, 0.0F, 1.0F));
      if (!state.releasing) {
         return intro;
      } else {
         float outro = 1.0F - smooth(Mth.clamp((float)state.releaseTicks / 5.0F, 0.0F, 1.0F));
         return intro * outro;
      }
   }

   private static float smooth(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   private static void renderLayeredBeam(PoseStack poseStack, VertexConsumer buffer, float length, float time, float fade, float scale) {
      float outer = 0.3F * scale;
      float mid1 = 0.24F * scale;
      float mid2 = 0.17F * scale;
      float core = 0.09F * scale;
      float capLen = Math.min(0.65F, length * 0.33F);
      float midEnd = Math.max(capLen, length - capLen);
      renderFullBeamLayer(poseStack, buffer, length, outer, capLen, 1.0F, 0.05F, 0.85F, 0.18F * fade, true, time);
      renderFullBeamLayer(poseStack, buffer, length, mid1, capLen, 1.0F, 0.22F, 0.9F, 0.3F * fade, false, time);
      renderFullBeamLayer(poseStack, buffer, length, mid2, capLen, 1.0F, 0.52F, 0.95F, 0.48F * fade, false, time);
      renderFullBeamLayer(poseStack, buffer, length, core, capLen, 1.0F, 1.0F, 1.0F, 0.95F * fade, false, time);
      renderFullBeamLayer(poseStack, buffer, length, core * 0.55F, capLen, 1.0F, 1.0F, 1.0F, 1.0F * fade, false, time);
   }

   private static void renderFullBeamLayer(
      PoseStack poseStack, VertexConsumer buffer, float length, float radius, float capLen, float r, float g, float b, float a, boolean ripple, float time
   ) {
      if (!(a <= 0.001F) && !(radius <= 0.001F) && !(length <= 0.01F)) {
         float middleEnd = Math.max(capLen, length - capLen);
         renderRoundedStartCap(poseStack, buffer, 0.0F, capLen, radius, r, g, b, a);
         if (middleEnd > capLen) {
            renderTube(poseStack, buffer, capLen, middleEnd, radius, radius, r, g, b, a, ripple, time, ripple ? 28 : 12);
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
         renderTube(poseStack, buffer, segZ0, segZ1, radius0, radius1, r, g, b, a, false, 0.0F, 1);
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
         renderTube(poseStack, buffer, segZ0, segZ1, radius0, radius1, r, g, b, a, false, 0.0F, 1);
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
      int lengthSegments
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
            rr0 *= 1.0F + 0.1F * Mth.sin(zz0 * 8.0F - time * 0.75F);
            rr1 *= 1.0F + 0.1F * Mth.sin(zz1 * 8.0F - time * 0.75F);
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

   private static final class ClientBeamState {
      private final UUID ownerId;
      private boolean mainHand;
      private int ageTicks;
      private boolean releasing;
      private int releaseTicks;
      private int missingTicks;

      private ClientBeamState(UUID ownerId, boolean mainHand) {
         this.ownerId = ownerId;
         this.mainHand = mainHand;
         this.ageTicks = 0;
         this.releasing = false;
         this.releaseTicks = 0;
         this.missingTicks = 0;
      }
   }
}
