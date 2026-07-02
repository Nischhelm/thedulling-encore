package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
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
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class DefenseWaveClient {
   private static final Map<ResourceLocation, List<DefenseWaveClient.ActiveFx>> ACTIVE_BY_DIMENSION = new HashMap<>();

   private DefenseWaveClient() {
   }

   public static void handleStart(UUID id, ResourceLocation dimensionId, Vec3 origin, long startGameTime) {
      List<DefenseWaveClient.ActiveFx> list = ACTIVE_BY_DIMENSION.computeIfAbsent(dimensionId, k -> new ArrayList<>());
      list.removeIf(fx -> fx.id.equals(id));
      list.add(new DefenseWaveClient.ActiveFx(id, dimensionId, origin, startGameTime));
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            ACTIVE_BY_DIMENSION.clear();
         } else {
            ResourceLocation dim = mc.level.dimension().location();
            List<DefenseWaveClient.ActiveFx> list = ACTIVE_BY_DIMENSION.get(dim);
            if (list != null && !list.isEmpty()) {
               long now = mc.level.getGameTime();
               list.removeIf(fx -> now - fx.startGameTime > 42L);
               if (list.isEmpty()) {
                  ACTIVE_BY_DIMENSION.remove(dim);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && !mc.isPaused()) {
            ResourceLocation dim = mc.level.dimension().location();
            List<DefenseWaveClient.ActiveFx> list = ACTIVE_BY_DIMENSION.get(dim);
            if (list != null && !list.isEmpty()) {
               Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
               PoseStack poseStack = event.getPoseStack();
               BufferSource buffer = mc.renderBuffers().bufferSource();
               VertexConsumer vc = buffer.getBuffer(DefenseWaveClient.DefenseWaveRenderType.wave());

               for (DefenseWaveClient.ActiveFx fx : list) {
                  float age = (float)(mc.level.getGameTime() - fx.startGameTime) + event.getPartialTick();
                  if (!(age < 0.0F) && !(age > 41.0F)) {
                     poseStack.pushPose();
                     poseStack.translate(fx.origin.x - cam.x, fx.origin.y - cam.y, fx.origin.z - cam.z);
                     if (age < 20.0F) {
                        renderTelegraph(poseStack, vc, age);
                     } else {
                        renderBlast(poseStack, vc, age - 20.0F);
                     }

                     poseStack.popPose();
                  }
               }

               buffer.endBatch(DefenseWaveClient.DefenseWaveRenderType.wave());
            }
         }
      }
   }

   private static void renderTelegraph(PoseStack poseStack, VertexConsumer vc, float telegraphAge) {
      float t = Mth.clamp(telegraphAge / 20.0F, 0.0F, 1.0F);
      float implode = easeOutCubic(t);
      float radius = 24.0F * (1.0F - implode);
      float fadeIn = Mth.clamp(t / 0.22F, 0.0F, 1.0F);
      float alphaMul = fadeIn * fadeIn;
      float tubeRadius = 0.5F;
      DefenseWaveClient.Geometry.renderTorus(poseStack, vc, radius, tubeRadius, 72, 18, 170, 10, 10, (int)(120.0F * alphaMul));
      DefenseWaveClient.Geometry.renderTorus(poseStack, vc, radius, tubeRadius * 0.68F, 72, 18, 230, 45, 45, (int)(145.0F * alphaMul));
      DefenseWaveClient.Geometry.renderTorus(poseStack, vc, radius, tubeRadius * 0.34F, 72, 18, 255, 255, 255, (int)(185.0F * alphaMul));
   }

   private static void renderBlast(PoseStack poseStack, VertexConsumer vc, float blastAge) {
      float t = Mth.clamp(blastAge / 20.0F, 0.0F, 1.0F);
      float eased = easeOutCubic(t);
      float radius = 9.0F * eased;
      float fadeCurve = (1.0F - t) * (1.0F - t);
      DefenseWaveClient.Geometry.renderSphere(poseStack, vc, radius, 18, 32, 150, 12, 12, (int)(95.0F * fadeCurve));
      DefenseWaveClient.Geometry.renderSphere(poseStack, vc, radius * 0.82F, 18, 32, 215, 36, 36, (int)(120.0F * fadeCurve));
      DefenseWaveClient.Geometry.renderSphere(poseStack, vc, radius * 0.62F, 16, 28, 255, 88, 88, (int)(145.0F * fadeCurve));
      DefenseWaveClient.Geometry.renderSphere(poseStack, vc, radius * 0.42F, 14, 24, 255, 255, 255, (int)(180.0F * fadeCurve));
   }

   private static float easeOutCubic(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   private static final class ActiveFx {
      private final UUID id;
      private final ResourceLocation dimensionId;
      private final Vec3 origin;
      private final long startGameTime;

      private ActiveFx(UUID id, ResourceLocation dimensionId, Vec3 origin, long startGameTime) {
         this.id = id;
         this.dimensionId = dimensionId;
         this.origin = origin;
         this.startGameTime = startGameTime;
      }
   }

   private static final class DefenseWaveRenderType extends RenderType {
      private static final RenderType WAVE = RenderType.create(
         "thedulling_defense_wave",
         DefaultVertexFormat.POSITION_COLOR,
         Mode.TRIANGLES,
         262144,
         false,
         true,
         CompositeState.builder()
            .setShaderState(POSITION_COLOR_SHADER)
            .setTextureState(NO_TEXTURE)
            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setLightmapState(NO_LIGHTMAP)
            .setDepthTestState(LEQUAL_DEPTH_TEST)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(false)
      );

      private DefenseWaveRenderType(
         String name, VertexFormat format, Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState
      ) {
         super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
      }

      private static RenderType wave() {
         return WAVE;
      }
   }

   private static final class Geometry {
      private static void renderSphere(PoseStack poseStack, VertexConsumer vc, float radius, int stacks, int slices, int r, int g, int b, int a) {
         if (!(radius <= 0.001F) && a > 0) {
            Matrix4f mat = poseStack.last().pose();

            for (int i = 0; i < stacks; i++) {
               float v0 = (float)i / (float)stacks;
               float v1 = (float)(i + 1) / (float)stacks;
               float phi0 = (v0 - 0.5F) * (float) Math.PI;
               float phi1 = (v1 - 0.5F) * (float) Math.PI;
               float y0 = Mth.sin(phi0) * radius;
               float y1 = Mth.sin(phi1) * radius;
               float r0 = Mth.cos(phi0) * radius;
               float r1 = Mth.cos(phi1) * radius;

               for (int j = 0; j < slices; j++) {
                  float u0 = (float)j / (float)slices;
                  float u1 = (float)(j + 1) / (float)slices;
                  float th0 = u0 * (float) (Math.PI * 2);
                  float th1 = u1 * (float) (Math.PI * 2);
                  Vector3f p00 = new Vector3f(Mth.cos(th0) * r0, y0, Mth.sin(th0) * r0);
                  Vector3f p10 = new Vector3f(Mth.cos(th1) * r0, y0, Mth.sin(th1) * r0);
                  Vector3f p11 = new Vector3f(Mth.cos(th1) * r1, y1, Mth.sin(th1) * r1);
                  Vector3f p01 = new Vector3f(Mth.cos(th0) * r1, y1, Mth.sin(th0) * r1);
                  addQuad(mat, vc, p00, p10, p11, p01, r, g, b, a);
               }
            }
         }
      }

      private static void renderTorus(
         PoseStack poseStack, VertexConsumer vc, float majorRadius, float minorRadius, int majorSegments, int minorSegments, int r, int g, int b, int a
      ) {
         if (!(minorRadius <= 0.001F) && a > 0) {
            Matrix4f mat = poseStack.last().pose();

            for (int i = 0; i < majorSegments; i++) {
               float u0 = (float)i / (float)majorSegments * (float) (Math.PI * 2);
               float u1 = (float)(i + 1) / (float)majorSegments * (float) (Math.PI * 2);

               for (int j = 0; j < minorSegments; j++) {
                  float v0 = (float)j / (float)minorSegments * (float) (Math.PI * 2);
                  float v1 = (float)(j + 1) / (float)minorSegments * (float) (Math.PI * 2);
                  Vector3f p00 = torusPoint(majorRadius, minorRadius, u0, v0);
                  Vector3f p10 = torusPoint(majorRadius, minorRadius, u1, v0);
                  Vector3f p11 = torusPoint(majorRadius, minorRadius, u1, v1);
                  Vector3f p01 = torusPoint(majorRadius, minorRadius, u0, v1);
                  addQuad(mat, vc, p00, p10, p11, p01, r, g, b, a);
               }
            }
         }
      }

      private static Vector3f torusPoint(float majorRadius, float minorRadius, float u, float v) {
         float cosU = Mth.cos(u);
         float sinU = Mth.sin(u);
         float cosV = Mth.cos(v);
         float sinV = Mth.sin(v);
         float ring = majorRadius + minorRadius * cosV;
         float x = ring * cosU;
         float y = minorRadius * sinV;
         float z = ring * sinU;
         return new Vector3f(x, y, z);
      }

      private static void addQuad(Matrix4f mat, VertexConsumer vc, Vector3f p00, Vector3f p10, Vector3f p11, Vector3f p01, int r, int g, int b, int a) {
         addTri(mat, vc, p00, p10, p11, r, g, b, a);
         addTri(mat, vc, p00, p11, p01, r, g, b, a);
      }

      private static void addTri(Matrix4f mat, VertexConsumer vc, Vector3f p0, Vector3f p1, Vector3f p2, int r, int g, int b, int a) {
         vc.vertex(mat, p0.x, p0.y, p0.z).color(r, g, b, a).endVertex();
         vc.vertex(mat, p1.x, p1.y, p1.z).color(r, g, b, a).endVertex();
         vc.vertex(mat, p2.x, p2.y, p2.z).color(r, g, b, a).endVertex();
      }
   }
}
