package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.mcreator.thedulling.FirstbornVortexTendrilS2CPacket;
import net.mcreator.thedulling.entity.FirstbornAvatarEntity;
import net.mcreator.thedullingmixin.RenderStateShardAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT}
)
public final class FirstbornVortexTendrilRenderer {
   private static final double TWO_PI = Math.PI * 2;
   private static final int SEGMENTS = 24;
   private static final int RING_SIDES = 8;
   private static final int WIND_STRIPS = 3;
   private static final int BLOOD_STRIPS = 2;
   private static final double MAX_RENDER_DISTANCE = 224.0;
   private static final double MAX_RENDER_DISTANCE_SQ = 50176.0;
   private static final Map<Integer, FirstbornVortexTendrilRenderer.ClientTendril> TENDRILS = new HashMap<>();
   private static final RenderType TENDRIL_RENDER_TYPE = RenderType.create(
      "thedulling_firstborn_vortex_tendril",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      262144,
      false,
      true,
      CompositeState.builder()
         .setShaderState(RenderStateShardAccessor.thedulling$positionColorShader())
         .setTransparencyState(RenderStateShardAccessor.thedulling$translucentTransparency())
         .setCullState(RenderStateShardAccessor.thedulling$noCull())
         .setDepthTestState(RenderStateShardAccessor.thedulling$lequalDepthTest())
         .setWriteMaskState(RenderStateShardAccessor.thedulling$colorWrite())
         .createCompositeState(false)
   );

   private FirstbornVortexTendrilRenderer() {
   }

   public static void handlePacket(FirstbornVortexTendrilS2CPacket msg) {
      if (msg.action == 1) {
         TENDRILS.remove(msg.tendrilId);
      } else if (msg.action == 2) {
         TENDRILS.values().removeIf(t -> t.ownerEntityId == msg.ownerEntityId);
      } else if (msg.action == 0) {
         Vec3 rootNormal = new Vec3(msg.rootNormalX, msg.rootNormalY, msg.rootNormalZ);
         if (rootNormal.lengthSqr() < 1.0E-7) {
            rootNormal = new Vec3(0.0, 1.0, 0.0);
         } else {
            rootNormal = rootNormal.normalize();
         }

         TENDRILS.put(
            msg.tendrilId,
            new FirstbornVortexTendrilRenderer.ClientTendril(
               msg.tendrilId,
               msg.ownerEntityId,
               msg.targetEntityId,
               new Vec3(msg.targetX, msg.targetY, msg.targetZ),
               rootNormal,
               msg.extendTicks,
               msg.holdTicks,
               msg.retractTicks,
               msg.seed
            )
         );
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            TENDRILS.clear();
         } else {
            Iterator<FirstbornVortexTendrilRenderer.ClientTendril> iterator = TENDRILS.values().iterator();

            while (iterator.hasNext()) {
               FirstbornVortexTendrilRenderer.ClientTendril tendril = iterator.next();
               tendril.age++;
               if (tendril.age > tendril.totalTicks() + 5) {
                  iterator.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null && !TENDRILS.isEmpty()) {
            Vec3 cameraPos = event.getCamera().getPosition();
            PoseStack poseStack = event.getPoseStack();
            Matrix4f matrix = poseStack.last().pose();
            BufferSource bufferSource = mc.renderBuffers().bufferSource();
            VertexConsumer consumer = bufferSource.getBuffer(TENDRIL_RENDER_TYPE);
            float partialTick = event.getPartialTick();
            float time = (float)level.getGameTime() + partialTick;
            boolean renderedAny = false;

            for (FirstbornVortexTendrilRenderer.ClientTendril tendril : TENDRILS.values()) {
               Entity ownerEntity = level.getEntity(tendril.ownerEntityId);
               if (ownerEntity instanceof FirstbornAvatarEntity) {
                  FirstbornAvatarEntity firstborn = (FirstbornAvatarEntity)ownerEntity;
                  if (!firstborn.isRemoved()) {
                     Vec3 ownerCenter = interpolatedFirstbornCenter(firstborn, partialTick);
                     if (!(ownerCenter.distanceToSqr(cameraPos) > 50176.0)) {
                        Vec3 target = resolveTarget(level, tendril, partialTick);
                        renderedAny = true;
                        renderTendril(consumer, matrix, cameraPos, firstborn, ownerCenter, target, tendril, partialTick, time);
                     }
                  }
               }
            }

            if (renderedAny) {
               bufferSource.endBatch(TENDRIL_RENDER_TYPE);
            }
         }
      }
   }

   private static Vec3 interpolatedFirstbornCenter(FirstbornAvatarEntity entity, float partialTick) {
      double x = lerp((double)partialTick, entity.xOld, entity.getX());
      double y = lerp((double)partialTick, entity.yOld, entity.getY()) + (double)entity.getBbHeight() * 0.5;
      double z = lerp((double)partialTick, entity.zOld, entity.getZ());
      return new Vec3(x, y, z);
   }

   private static Vec3 resolveTarget(ClientLevel level, FirstbornVortexTendrilRenderer.ClientTendril tendril, float partialTick) {
      if (tendril.targetEntityId >= 0) {
         Entity target = level.getEntity(tendril.targetEntityId);
         if (target != null && !target.isRemoved()) {
            double x = lerp((double)partialTick, target.xOld, target.getX());
            double y = lerp((double)partialTick, target.yOld, target.getY()) + (double)target.getBbHeight() * 0.5;
            double z = lerp((double)partialTick, target.zOld, target.getZ());
            return new Vec3(x, y, z);
         }
      }

      return tendril.targetPos;
   }

   private static void renderTendril(
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      FirstbornAvatarEntity firstborn,
      Vec3 ownerCenter,
      Vec3 target,
      FirstbornVortexTendrilRenderer.ClientTendril tendril,
      float partialTick,
      float time
   ) {
      float radius = firstborn.getVortexVisualRadius(partialTick);
      double age = (double)((float)tendril.age + partialTick);
      Vec3 root = ownerCenter.add(tendril.rootNormal.scale((double)radius * 0.96));
      Vec3 tip = computeTip(root, target, age, tendril);
      drawSmokyBody(consumer, matrix, cameraPos, root, tip, tendril, time, radius);
      drawWindStrips(consumer, matrix, cameraPos, root, tip, tendril, time, radius);
      drawBloodStrips(consumer, matrix, cameraPos, root, tip, tendril, time, radius);
   }

   private static Vec3 computeTip(Vec3 root, Vec3 target, double age, FirstbornVortexTendrilRenderer.ClientTendril tendril) {
      if (age < (double)tendril.extendTicks) {
         double p = smooth(age / (double)tendril.extendTicks);
         return lerpVec(root, target, p);
      } else {
         double holdEnd = (double)(tendril.extendTicks + tendril.holdTicks);
         if (age < holdEnd) {
            return target;
         } else {
            double retractAge = age - holdEnd;
            double p = smooth(retractAge / (double)tendril.retractTicks);
            return lerpVec(target, root, p);
         }
      }
   }

   private static void drawSmokyBody(
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      Vec3 root,
      Vec3 tip,
      FirstbornVortexTendrilRenderer.ClientTendril tendril,
      float time,
      float radius
   ) {
      Vec3[][] rings = new Vec3[25][8];
      int[][] alphas = new int[25][8];

      for (int s = 0; s <= 24; s++) {
         double t = (double)s / 24.0;
         Vec3 center = sampleCurve(root, tip, tendril.rootNormal, t, time, tendril.seed);
         Vec3 tangent = sampleTangent(root, tip, tendril.rootNormal, t, time, tendril.seed);
         Vec3[] basis = makeBasis(tangent);
         Vec3 right = basis[0];
         Vec3 up = basis[1];
         double baseWidth = (double)radius * (0.075 + 0.02 * Math.sin((double)time * 0.13 + (double)tendril.seed));
         double width = baseWidth * widthAt(t);

         for (int side = 0; side < 8; side++) {
            double a = (Math.PI * 2) * (double)side / 8.0;
            double rough = 1.0 + 0.16 * Math.sin((double)time * 0.31 + t * 11.0 + (double)side * 1.7 + (double)tendril.seed);
            Vec3 offset = right.scale(Math.cos(a) * width * rough).add(up.scale(Math.sin(a) * width * rough));
            rings[s][side] = center.add(offset);
            double tipFade = Math.sin(t * Math.PI);
            double rootMass = 0.7 + 0.3 * (1.0 - t);
            alphas[s][side] = Mth.clamp((int)Math.round(185.0 * tipFade * rootMass), 0, 220);
         }
      }

      for (int s = 0; s < 24; s++) {
         for (int side = 0; side < 8; side++) {
            int next = (side + 1) % 8;
            Vec3 p00 = rings[s][side].subtract(cameraPos);
            Vec3 p01 = rings[s + 1][side].subtract(cameraPos);
            Vec3 p11 = rings[s + 1][next].subtract(cameraPos);
            Vec3 p10 = rings[s][next].subtract(cameraPos);
            int a0 = alphas[s][side];
            int a1 = alphas[s + 1][side];
            addColorVertex(consumer, matrix, p00, 2, 2, 3, a0);
            addColorVertex(consumer, matrix, p01, 18, 18, 22, a1);
            addColorVertex(consumer, matrix, p11, 10, 10, 14, a1);
            addColorVertex(consumer, matrix, p10, 1, 1, 2, a0);
         }
      }
   }

   private static void drawWindStrips(
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      Vec3 root,
      Vec3 tip,
      FirstbornVortexTendrilRenderer.ClientTendril tendril,
      float time,
      float radius
   ) {
      for (int strip = 0; strip < 3; strip++) {
         double phase = (double)tendril.seed * 0.001 + (double)strip * (Math.PI * 2) / 3.0;
         drawSpiralStrip(consumer, matrix, cameraPos, root, tip, tendril, time, (double)radius * 0.02, phase, 3.2 + (double)strip * 0.45, 92, 92, 102, 92);
      }
   }

   private static void drawBloodStrips(
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      Vec3 root,
      Vec3 tip,
      FirstbornVortexTendrilRenderer.ClientTendril tendril,
      float time,
      float radius
   ) {
      for (int strip = 0; strip < 2; strip++) {
         double phase = (double)tendril.seed * 0.002 + (double)strip * Math.PI;
         drawSpiralStrip(consumer, matrix, cameraPos, root, tip, tendril, time, (double)radius * 0.03, phase, 2.1 + (double)strip * 0.35, 70, 2, 7, 128);
      }
   }

   private static void drawSpiralStrip(
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      Vec3 root,
      Vec3 tip,
      FirstbornVortexTendrilRenderer.ClientTendril tendril,
      float time,
      double width,
      double phase,
      double turns,
      int r,
      int g,
      int b,
      int alpha
   ) {
      Vec3[] left = new Vec3[25];
      Vec3[] right = new Vec3[25];
      int[] alphas = new int[25];

      for (int s = 0; s <= 24; s++) {
         double t = (double)s / 24.0;
         Vec3 center = sampleCurve(root, tip, tendril.rootNormal, t, time, tendril.seed);
         Vec3 tangent = sampleTangent(root, tip, tendril.rootNormal, t, time, tendril.seed);
         Vec3[] basis = makeBasis(tangent);
         Vec3 rightBasis = basis[0];
         Vec3 upBasis = basis[1];
         double spin = phase + turns * (Math.PI * 2) * t - (double)time * 0.18;
         Vec3 spiralOffset = rightBasis.scale(Math.cos(spin) * width * 3.2).add(upBasis.scale(Math.sin(spin) * width * 3.2));
         Vec3 path = center.add(spiralOffset);
         Vec3 side = tangent.cross(spiralOffset);
         if (side.lengthSqr() < 1.0E-7) {
            side = rightBasis;
         } else {
            side = side.normalize();
         }

         double tipFade = Math.sin(t * Math.PI);
         double stripWidth = width * tipFade;
         left[s] = path.add(side.scale(stripWidth)).subtract(cameraPos);
         right[s] = path.subtract(side.scale(stripWidth)).subtract(cameraPos);
         alphas[s] = Mth.clamp((int)Math.round((double)alpha * tipFade), 0, 255);
      }

      for (int s = 0; s < 24; s++) {
         if (alphas[s] > 0 || alphas[s + 1] > 0) {
            addColorVertex(consumer, matrix, left[s], r, g, b, alphas[s]);
            addColorVertex(consumer, matrix, left[s + 1], r, g, b, alphas[s + 1]);
            addColorVertex(consumer, matrix, right[s + 1], r, g, b, alphas[s + 1]);
            addColorVertex(consumer, matrix, right[s], r, g, b, alphas[s]);
         }
      }
   }

   private static Vec3 sampleCurve(Vec3 root, Vec3 tip, Vec3 rootNormal, double t, float time, long seed) {
      t = Mth.clamp(t, 0.0, 1.0);
      Vec3 delta = tip.subtract(root);
      if (delta.lengthSqr() < 1.0E-7) {
         delta = rootNormal.scale(0.01);
      }

      Vec3 forward = delta.normalize();
      Vec3[] basis = makeBasis(forward);
      Vec3 right = basis[0];
      Vec3 up = basis[1];
      double length = delta.length();
      Vec3 p1 = root.add(forward.scale(length * 0.28)).add(rootNormal.scale(length * 0.18)).add(right.scale(Math.sin((double)seed * 0.013) * length * 0.1));
      Vec3 p2 = root.add(forward.scale(length * 0.72))
         .add(up.scale(Math.cos((double)seed * 0.017) * length * 0.13))
         .add(right.scale(Math.sin((double)seed * 0.021) * length * 0.12));
      Vec3 base = cubic(root, p1, p2, tip, t);
      double waveA = Math.sin((double)time * 0.28 - t * 11.0 + (double)seed * 0.001);
      double waveB = Math.cos((double)time * 0.21 - t * 8.5 + (double)seed * 0.002);
      double amp = length * 0.02 * Math.sin(t * Math.PI);
      return base.add(right.scale(waveA * amp)).add(up.scale(waveB * amp * 0.7));
   }

   private static Vec3 sampleTangent(Vec3 root, Vec3 tip, Vec3 rootNormal, double t, float time, long seed) {
      double d = 0.015;
      Vec3 a = sampleCurve(root, tip, rootNormal, Math.max(0.0, t - d), time, seed);
      Vec3 b = sampleCurve(root, tip, rootNormal, Math.min(1.0, t + d), time, seed);
      Vec3 tangent = b.subtract(a);
      return tangent.lengthSqr() < 1.0E-7 ? tip.subtract(root).normalize() : tangent.normalize();
   }

   private static double widthAt(double t) {
      double rootBulge = 1.0 - t * 0.62;
      double tipTaper = Math.sin(t * Math.PI);
      return Math.max(0.035, rootBulge * (0.25 + tipTaper * 0.85));
   }

   private static Vec3[] makeBasis(Vec3 forward) {
      Vec3 f;
      if (forward.lengthSqr() < 1.0E-7) {
         f = new Vec3(0.0, 1.0, 0.0);
      } else {
         f = forward.normalize();
      }

      Vec3 helper = Math.abs(f.y) > 0.94 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
      Vec3 right = f.cross(helper);
      if (right.lengthSqr() < 1.0E-7) {
         right = new Vec3(1.0, 0.0, 0.0);
      } else {
         right = right.normalize();
      }

      Vec3 up = right.cross(f);
      if (up.lengthSqr() < 1.0E-7) {
         up = new Vec3(0.0, 1.0, 0.0);
      } else {
         up = up.normalize();
      }

      return new Vec3[]{right, up, f};
   }

   private static Vec3 cubic(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
      double it = 1.0 - t;
      return p0.scale(it * it * it).add(p1.scale(3.0 * it * it * t)).add(p2.scale(3.0 * it * t * t)).add(p3.scale(t * t * t));
   }

   private static Vec3 lerpVec(Vec3 a, Vec3 b, double t) {
      t = Mth.clamp(t, 0.0, 1.0);
      return new Vec3(lerp(t, a.x, b.x), lerp(t, a.y, b.y), lerp(t, a.z, b.z));
   }

   private static double smooth(double t) {
      t = Mth.clamp(t, 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   private static double lerp(double t, double a, double b) {
      return a + (b - a) * t;
   }

   private static void addColorVertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, int red, int green, int blue, int alpha) {
      consumer.vertex(matrix, (float)pos.x, (float)pos.y, (float)pos.z).color(red, green, blue, alpha).endVertex();
   }

   private static final class ClientTendril {
      final int id;
      final int ownerEntityId;
      final int targetEntityId;
      final Vec3 targetPos;
      final Vec3 rootNormal;
      final int extendTicks;
      final int holdTicks;
      final int retractTicks;
      final long seed;
      int age = 0;

      ClientTendril(int id, int ownerEntityId, int targetEntityId, Vec3 targetPos, Vec3 rootNormal, int extendTicks, int holdTicks, int retractTicks, long seed) {
         this.id = id;
         this.ownerEntityId = ownerEntityId;
         this.targetEntityId = targetEntityId;
         this.targetPos = targetPos;
         this.rootNormal = rootNormal;
         this.extendTicks = extendTicks;
         this.holdTicks = holdTicks;
         this.retractTicks = retractTicks;
         this.seed = seed;
      }

      int totalTicks() {
         return this.extendTicks + this.holdTicks + this.retractTicks;
      }
   }
}
