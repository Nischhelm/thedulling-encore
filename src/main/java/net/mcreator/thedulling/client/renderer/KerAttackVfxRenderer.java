package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import net.mcreator.thedulling.client.KerAttackRenderTypes;
import net.mcreator.thedulling.client.ProceduralLightningRenderer;
import net.mcreator.thedulling.network.KerAttackVfxS2CPacket;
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
public final class KerAttackVfxRenderer {
   private static final List<KerAttackVfxRenderer.Effect> EFFECTS = new LinkedList<>();
   private static final int RADIAL = 18;
   private static final int LENGTH_SEGMENTS = 30;
   private static final int SPHERE_LAT = 12;
   private static final int SPHERE_LON = 24;
   private static final int TORUS_MAJOR = 32;
   private static final int TORUS_MINOR = 10;
   private static float LAST_RENDERED_LENGTH = 1.0F;

   private KerAttackVfxRenderer() {
   }

   public static void addEffect(KerAttackVfxS2CPacket packet) {
      EFFECTS.add(new KerAttackVfxRenderer.Effect(packet));
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         if (!EFFECTS.isEmpty()) {
            Iterator<KerAttackVfxRenderer.Effect> iterator = EFFECTS.iterator();

            while (iterator.hasNext()) {
               KerAttackVfxRenderer.Effect effect = iterator.next();
               effect.age++;
               if (effect.age > effect.duration) {
                  iterator.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS && !EFFECTS.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null) {
            PoseStack poseStack = event.getPoseStack();
            Vec3 camera = event.getCamera().getPosition();
            float partial = event.getPartialTick();
            float time = (float)level.getGameTime() + partial;
            BufferSource bufferSource = mc.renderBuffers().bufferSource();
            VertexConsumer vc = bufferSource.getBuffer(KerAttackRenderTypes.kerEnergy());

            for (KerAttackVfxRenderer.Effect effect : EFFECTS) {
               float age = (float)effect.age + partial;
               float fade = fade(age, effect.duration);
               if (!(fade <= 0.001F)) {
                  switch (effect.type) {
                     case 1:
                        renderLanceWorld(poseStack, vc, camera, effect, time, fade);
                        break;
                     case 2:
                        renderOrbWorld(poseStack, vc, camera, effect, time, fade);
                        break;
                     case 3:
                        renderBeamWorld(poseStack, vc, camera, effect, time, fade);
                        break;
                     case 4:
                        renderTorusWorld(poseStack, vc, camera, effect, time, fade);
                        break;
                     case 5:
                        renderSweepWorld(poseStack, vc, camera, effect, time, age, fade);
                        break;
                     case 6:
                        renderAttachedOrbWorld(poseStack, vc, camera, effect, time, fade);
                  }
               }
            }

            bufferSource.endBatch(KerAttackRenderTypes.kerEnergy());
         }
      }
   }

   private static void renderLanceWorld(PoseStack poseStack, VertexConsumer vc, Vec3 camera, KerAttackVfxRenderer.Effect effect, float time, float fade) {
      Vec3 start = effect.a.subtract(camera);
      Vec3 end = effect.b.subtract(camera);
      Vec3 delta = end.subtract(start);
      float length = (float)delta.length();
      if (!(length <= 0.01F)) {
         poseStack.pushPose();
         poseStack.translate(start.x, start.y, start.z);
         Quaternionf rotation = new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float)delta.x / length, (float)delta.y / length, (float)delta.z / length);
         poseStack.mulPose(rotation);
         float scale = effect.scale * fade;
         renderLanceLayer(poseStack, vc, length, 0.18F * scale, 1.0F, 0.62F, 0.13F, 0.3F * fade, time, effect.seed);
         renderLanceLayer(poseStack, vc, length, 0.125F * scale, 1.0F, 0.82F, 0.33F, 0.46F * fade, time + 7.0F, effect.seed + 3L);
         renderLanceLayer(poseStack, vc, length, 0.075F * scale, 1.0F, 0.97F, 0.8F, 0.72F * fade, time + 13.0F, effect.seed + 7L);
         renderLanceLayer(poseStack, vc, length, 0.04F * scale, 1.0F, 1.0F, 1.0F, 1.0F * fade, time + 19.0F, effect.seed + 11L);
         renderLineLightning(poseStack.last().pose(), vc, length, 0.18F * scale, time, effect.seed, fade, true);
         poseStack.popPose();
      }
   }

   private static void renderOrbWorld(PoseStack poseStack, VertexConsumer vc, Vec3 camera, KerAttackVfxRenderer.Effect effect, float time, float fade) {
      renderOrbAtWorld(poseStack, vc, camera, effect, effect.a, time, fade);
   }

   private static void renderAttachedOrbWorld(PoseStack poseStack, VertexConsumer vc, Vec3 camera, KerAttackVfxRenderer.Effect effect, float time, float fade) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Entity entity = mc.level.getEntity((int)effect.b.x);
         if (entity != null) {
            Vec3 center = entity.position().add(effect.a);
            renderOrbAtWorld(poseStack, vc, camera, effect, center, time, fade);
         }
      }
   }

   private static void renderOrbAtWorld(
      PoseStack poseStack, VertexConsumer vc, Vec3 camera, KerAttackVfxRenderer.Effect effect, Vec3 worldCenter, float time, float fade
   ) {
      Vec3 center = worldCenter.subtract(camera);
      float age01 = Mth.clamp((float)effect.age / (float)Math.max(1, effect.duration), 0.0F, 1.0F);
      boolean implode = effect.extra > 0.5F;
      float scale = effect.scale;
      if (implode) {
         scale *= Mth.lerp(age01, 2.0F, 0.18F);
      } else {
         scale *= fade;
      }

      poseStack.pushPose();
      poseStack.translate(center.x, center.y, center.z);
      poseStack.mulPose(Axis.YP.rotationDegrees(time * 4.0F));
      poseStack.mulPose(Axis.XP.rotationDegrees(time * 2.7F));
      renderWarpSphere(poseStack, vc, 0.95F * scale, 1.0F, 0.6F, 0.12F, 0.22F * fade, time, effect.seed);
      renderWarpSphere(poseStack, vc, 0.72F * scale, 1.0F, 0.78F, 0.3F, 0.36F * fade, time + 5.0F, effect.seed + 1L);
      renderWarpSphere(poseStack, vc, 0.5F * scale, 1.0F, 0.93F, 0.7F, 0.58F * fade, time + 9.0F, effect.seed + 2L);
      renderWarpSphere(poseStack, vc, 0.31F * scale, 1.0F, 1.0F, 1.0F, 0.9F * fade, time + 13.0F, effect.seed + 3L);
      renderSphereLightning(poseStack.last().pose(), vc, 1.05F * scale, time, effect.seed, fade);
      poseStack.popPose();
   }

   private static void renderBeamWorld(PoseStack poseStack, VertexConsumer vc, Vec3 camera, KerAttackVfxRenderer.Effect effect, float time, float fade) {
      Vec3 start = effect.a.subtract(camera);
      Vec3 end = effect.b.subtract(camera);
      Vec3 delta = end.subtract(start);
      float length = (float)delta.length();
      if (!(length <= 0.01F)) {
         poseStack.pushPose();
         poseStack.translate(start.x, start.y, start.z);
         Quaternionf rotation = new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float)delta.x / length, (float)delta.y / length, (float)delta.z / length);
         poseStack.mulPose(rotation);
         float radius = effect.scale * fade;
         renderBeamLayer(poseStack, vc, length, radius * 1.0F, 1.0F, 0.58F, 0.1F, 0.22F * fade, time, effect.seed);
         renderBeamLayer(poseStack, vc, length, radius * 0.72F, 1.0F, 0.78F, 0.3F, 0.36F * fade, time + 4.0F, effect.seed + 4L);
         renderBeamLayer(poseStack, vc, length, radius * 0.45F, 1.0F, 0.94F, 0.75F, 0.55F * fade, time + 8.0F, effect.seed + 8L);
         renderBeamLayer(poseStack, vc, length, radius * 0.24F, 1.0F, 1.0F, 1.0F, 0.95F * fade, time + 12.0F, effect.seed + 12L);
         renderLineLightning(poseStack.last().pose(), vc, length, radius, time, effect.seed, fade, false);
         poseStack.popPose();
      }
   }

   private static void renderTorusWorld(PoseStack poseStack, VertexConsumer vc, Vec3 camera, KerAttackVfxRenderer.Effect effect, float time, float fade) {
      Vec3 center = effect.a.subtract(camera);
      Vec3 axis = effect.b.subtract(effect.a);
      if (axis.lengthSqr() < 1.0E-6) {
         axis = new Vec3(0.0, 1.0, 0.0);
      }

      float age01 = Mth.clamp((float)effect.age / (float)Math.max(1, effect.duration), 0.0F, 1.0F);
      float major = effect.scale * Mth.lerp(age01, 0.25F, 2.1F);
      float tube = effect.scale * Mth.lerp(age01, 0.14F, 0.035F);
      poseStack.pushPose();
      poseStack.translate(center.x, center.y, center.z);
      Quaternionf rotation = new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float)axis.normalize().x, (float)axis.normalize().y, (float)axis.normalize().z);
      poseStack.mulPose(rotation);
      renderTorusLayer(poseStack, vc, major, tube * 1.0F, 1.0F, 0.58F, 0.1F, 0.28F * fade, time, effect.seed);
      renderTorusLayer(poseStack, vc, major * 0.92F, tube * 0.7F, 1.0F, 0.86F, 0.45F, 0.43F * fade, time + 5.0F, effect.seed + 6L);
      renderTorusLayer(poseStack, vc, major * 0.82F, tube * 0.42F, 1.0F, 1.0F, 1.0F, 0.8F * fade, time + 11.0F, effect.seed + 12L);
      renderTorusLightning(poseStack.last().pose(), vc, major, tube, time, effect.seed, fade);
      poseStack.popPose();
   }

   private static void renderSweepWorld(
      PoseStack poseStack, VertexConsumer vc, Vec3 camera, KerAttackVfxRenderer.Effect effect, float time, float age, float fade
   ) {
      renderOrbWorld(poseStack, vc, camera, effect, time, fade);
      Vec3 centerWorld = effect.a;
      Vec3 targetWorld = effect.b;
      boolean leader = effect.scale > 1.1F;
      float SMALL_SWEEP_TICKS = leader ? 38.0F : 55.0F;
      float CONVERGE_HOLD_TICKS = leader ? 8.0F : 15.0F;
      float BIG_SWEEP_TICKS = leader ? 25.0F : 35.0F;
      float SMALL_BEAM_RADIUS = leader ? 0.36F : 0.28F;
      float FORMING_BASE_RADIUS = leader ? 0.6F : 0.42F;
      float FORMING_EXTRA_RADIUS = leader ? 0.65F : 0.43F;
      float FINAL_BEAM_RADIUS = leader ? 1.25F : 0.85F;
      double FINAL_BEAM_LENGTH = leader ? 44.0 : 36.0;
      if (age <= SMALL_SWEEP_TICKS) {
         float progress = smooth(Mth.clamp(age / SMALL_SWEEP_TICKS, 0.0F, 1.0F));
         double theta = Math.PI * (double)progress;

         for (int i = 0; i < 8; i++) {
            double yaw = (Math.PI * 2) * ((double)i / 8.0);
            double horizontal = Math.sin(theta);
            double y = -Math.cos(theta);
            Vec3 dir = new Vec3(Math.cos(yaw) * horizontal, y, Math.sin(yaw) * horizontal).normalize();
            KerAttackVfxRenderer.Effect beam = new KerAttackVfxRenderer.Effect(
               KerAttackVfxS2CPacket.beam(centerWorld, centerWorld.add(dir.scale(32.0)), 10, SMALL_BEAM_RADIUS, effect.seed + (long)i)
            );
            beam.age = 5;
            renderBeamWorld(poseStack, vc, camera, beam, time, fade);
         }
      } else {
         float convergeEnd = SMALL_SWEEP_TICKS + CONVERGE_HOLD_TICKS;
         if (age <= convergeEnd) {
            float holdProgress = Mth.clamp((age - SMALL_SWEEP_TICKS) / CONVERGE_HOLD_TICKS, 0.0F, 1.0F);
            float mergePulse = smooth(holdProgress);
            Vec3 vertical = new Vec3(0.0, 1.0, 0.0);
            float smallAlpha = fade * (1.0F - mergePulse);
            float smallRadius = (leader ? 0.3F : 0.22F) * (1.0F - mergePulse);
            if (smallAlpha > 0.01F && smallRadius > 0.01F) {
               for (int i = 0; i < 8; i++) {
                  KerAttackVfxRenderer.Effect small = new KerAttackVfxRenderer.Effect(
                     KerAttackVfxS2CPacket.beam(centerWorld, centerWorld.add(vertical.scale(28.0)), 10, smallRadius, effect.seed + (long)i)
                  );
                  small.age = 5;
                  renderBeamWorld(poseStack, vc, camera, small, time + (float)i * 1.7F, smallAlpha);
               }
            }

            KerAttackVfxRenderer.Effect forming = new KerAttackVfxRenderer.Effect(
               KerAttackVfxS2CPacket.beam(
                  centerWorld, centerWorld.add(0.0, 32.0, 0.0), 10, FORMING_BASE_RADIUS + FORMING_EXTRA_RADIUS * mergePulse, effect.seed + 99L
               )
            );
            forming.age = 5;
            renderBeamWorld(poseStack, vc, camera, forming, time, fade);
         } else {
            float progress = smooth(Mth.clamp((age - convergeEnd) / BIG_SWEEP_TICKS, 0.0F, 1.0F));
            Vec3 flat = targetWorld.subtract(centerWorld);
            flat = new Vec3(flat.x, 0.0, flat.z);
            if (flat.lengthSqr() < 1.0E-6) {
               flat = new Vec3(1.0, 0.0, 0.0);
            }

            flat = flat.normalize();
            double theta = Math.PI * (double)progress;
            double horizontal = Math.sin(theta);
            double y = Math.cos(theta);
            Vec3 dir = new Vec3(flat.x * horizontal, y, flat.z * horizontal).normalize();
            KerAttackVfxRenderer.Effect beam = new KerAttackVfxRenderer.Effect(
               KerAttackVfxS2CPacket.beam(centerWorld, centerWorld.add(dir.scale(FINAL_BEAM_LENGTH)), 10, FINAL_BEAM_RADIUS, effect.seed + 199L)
            );
            beam.age = 5;
            renderBeamWorld(poseStack, vc, camera, beam, time, fade);
         }
      }
   }

   private static float fade(float age, int duration) {
      float intro = smooth(Mth.clamp(age / 5.0F, 0.0F, 1.0F));
      float outro = 1.0F - smooth(Mth.clamp((age - ((float)duration - 5.0F)) / 5.0F, 0.0F, 1.0F));
      return intro * outro;
   }

   private static float smooth(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   private static void renderLineLightning(Matrix4f matrix, VertexConsumer vc, float length, float radius, float time, long seedBase, float fade, boolean lance) {
      if (!(length <= 0.01F) && !(radius <= 0.001F)) {
         int arcs = Mth.clamp((int)Math.ceil((double)(radius * 5.0F)), lance ? 3 : 4, lance ? 8 : 12);
         long timeGroup = (long)time / 2L;

         for (int i = 0; i < arcs; i++) {
            long seed = seedBase ^ (long)i * 91815541L ^ timeGroup * 31L;
            RandomSource random = RandomSource.create(seed);
            double a0 = random.nextDouble() * Math.PI * 2.0;
            double a1 = a0 + (random.nextDouble() - 0.5) * 1.3;
            double r0 = (double)radius * (1.1 + random.nextDouble() * 0.85);
            double r1 = (double)radius * (1.1 + random.nextDouble() * 0.85);
            double t0 = lance ? 0.12 + random.nextDouble() * 0.12 : 0.03 + random.nextDouble() * 0.1;
            double t1 = lance ? 0.76 + random.nextDouble() * 0.12 : 0.86 + random.nextDouble() * 0.1;
            Vec3 start = new Vec3(Math.cos(a0) * r0, Math.sin(a0) * r0, (double)length * t0);
            Vec3 end = new Vec3(Math.cos(a1) * r1, Math.sin(a1) * r1, (double)length * t1);
            ProceduralLightningRenderer.drawLayeredBolt(
               vc,
               matrix,
               Vec3.ZERO,
               start,
               end,
               Mth.clamp((int)(length * 0.4F), 5, 20),
               (double)radius * (lance ? 0.65 : 0.85),
               Math.max(0.025, (double)radius * 0.075),
               2,
               seed,
               255,
               255,
               255,
               Mth.clamp((int)(230.0F * fade), 0, 255)
            );
         }
      }
   }

   private static void renderSphereLightning(Matrix4f matrix, VertexConsumer vc, float radius, float time, long seedBase, float fade) {
      if (!(radius <= 0.001F)) {
         int arcs = Mth.clamp((int)Math.ceil((double)(radius * 5.0F)), 4, 14);
         long timeGroup = (long)time / 2L;

         for (int i = 0; i < arcs; i++) {
            long seed = seedBase ^ (long)i * 73428767L ^ timeGroup * 91815541L;
            RandomSource random = RandomSource.create(seed);
            Vec3 start = randomPointInSphere(random, (double)radius * 1.25);
            Vec3 end = randomPointInSphere(random, (double)radius * 1.25);
            ProceduralLightningRenderer.drawLayeredBolt(
               vc,
               matrix,
               Vec3.ZERO,
               start,
               end,
               3 + random.nextInt(5),
               (double)radius * 0.22,
               Math.max(0.022, (double)radius * 0.045),
               2,
               seed,
               255,
               255,
               255,
               Mth.clamp((int)(220.0F * fade), 0, 255)
            );
         }
      }
   }

   private static void renderTorusLightning(Matrix4f matrix, VertexConsumer vc, float major, float tube, float time, long seedBase, float fade) {
      if (!(major <= 0.001F) && !(tube <= 0.001F)) {
         int arcs = Mth.clamp((int)Math.ceil((double)(major * 3.0F)), 6, 24);
         long timeGroup = (long)time / 2L;

         for (int i = 0; i < arcs; i++) {
            long seed = seedBase ^ (long)i * 44131L ^ timeGroup * 91815541L;
            RandomSource random = RandomSource.create(seed);
            double u0 = (Math.PI * 2) * ((double)i / (double)arcs);
            double u1 = u0 + (Math.PI * 2) / (double)arcs * (0.75 + random.nextDouble() * 0.75);
            double radial0 = (double)major + (double)tube * (1.45 + random.nextDouble() * 0.9);
            double radial1 = (double)major + (double)tube * (1.45 + random.nextDouble() * 0.9);
            double y0 = (random.nextDouble() - 0.5) * (double)tube * 2.4;
            double y1 = (random.nextDouble() - 0.5) * (double)tube * 2.4;
            Vec3 start = new Vec3(Math.cos(u0) * radial0, y0, Math.sin(u0) * radial0);
            Vec3 end = new Vec3(Math.cos(u1) * radial1, y1, Math.sin(u1) * radial1);
            ProceduralLightningRenderer.drawLayeredBolt(
               vc,
               matrix,
               Vec3.ZERO,
               start,
               end,
               4 + random.nextInt(4),
               (double)tube * 1.15,
               Math.max(0.018, (double)tube * 0.16),
               2,
               seed,
               255,
               255,
               255,
               Mth.clamp((int)(220.0F * fade), 0, 255)
            );
         }
      }
   }

   private static Vec3 randomPointInSphere(RandomSource random, double radius) {
      double x;
      double y;
      double z;
      do {
         x = random.nextDouble() * 2.0 - 1.0;
         y = random.nextDouble() * 2.0 - 1.0;
         z = random.nextDouble() * 2.0 - 1.0;
      } while (x * x + y * y + z * z > 1.0);

      return new Vec3(x * radius, y * radius, z * radius);
   }

   private static void renderLanceLayer(
      PoseStack poseStack, VertexConsumer vc, float length, float radius, float r, float g, float b, float a, float time, long seed
   ) {
      renderVariableTube(poseStack, vc, length, radius, r, g, b, a, time, seed, true, 1.0F);
   }

   private static void renderBeamLayer(
      PoseStack poseStack, VertexConsumer vc, float length, float radius, float r, float g, float b, float a, float time, long seed
   ) {
      renderVariableTube(poseStack, vc, length, radius, r, g, b, a, time, seed, false, 0.65F);
   }

   private static void renderVariableTube(
      PoseStack poseStack,
      VertexConsumer vc,
      float length,
      float baseRadius,
      float r,
      float g,
      float b,
      float a,
      float time,
      long seed,
      boolean lance,
      float taperPower
   ) {
      Matrix4f matrix = poseStack.last().pose();
      LAST_RENDERED_LENGTH = Math.max(1.0F, length);

      for (int z = 0; z < 30; z++) {
         float t0 = (float)z / 30.0F;
         float t1 = (float)(z + 1) / 30.0F;
         float z0 = t0 * length;
         float z1 = t1 * length;

         for (int i = 0; i < 18; i++) {
            float a0 = (float)((Math.PI * 2) * (double)i / 18.0);
            float a1 = (float)((Math.PI * 2) * (double)(i + 1) / 18.0);
            float r00 = profileRadius(t0, baseRadius, time, seed, a0, lance, taperPower);
            float r01 = profileRadius(t0, baseRadius, time, seed, a1, lance, taperPower);
            float r10 = profileRadius(t1, baseRadius, time, seed, a0, lance, taperPower);
            float r11 = profileRadius(t1, baseRadius, time, seed, a1, lance, taperPower);
            vertex(matrix, vc, Mth.cos(a0) * r00, Mth.sin(a0) * r00, z0, r, g, b, a);
            vertex(matrix, vc, Mth.cos(a1) * r01, Mth.sin(a1) * r01, z0, r, g, b, a);
            vertex(matrix, vc, Mth.cos(a1) * r11, Mth.sin(a1) * r11, z1, r, g, b, a);
            vertex(matrix, vc, Mth.cos(a0) * r10, Mth.sin(a0) * r10, z1, r, g, b, a);
         }
      }
   }

   private static float profileRadius(float t, float base, float time, long seed, float angle, boolean lance, float taperPower) {
      float taper;
      if (lance) {
         taper = Mth.sin((float) Math.PI * t);
         taper = (float)Math.pow((double)Math.max(0.0F, taper), (double)taperPower);
      } else {
         float edgeDistanceBlocks = Math.min(t * LAST_RENDERED_LENGTH, (1.0F - t) * LAST_RENDERED_LENGTH);
         taper = smooth(Mth.clamp(edgeDistanceBlocks / 1.0F, 0.0F, 1.0F));
      }

      float bulge = 0.0F;
      if (lance) {
         bulge += gauss(t, 0.22F, 0.035F) * 0.6F;
         bulge += gauss(t, 0.5F, 0.075F) * 0.85F;
         bulge += gauss(t, 0.78F, 0.035F) * 0.6F;
      }

      float ripple = 1.0F
         + Mth.sin(time * 0.38F + t * 20.0F + angle * 3.0F + (float)(seed % 37L)) * 0.13F
         + Mth.sin(time * 0.21F - t * 13.0F + angle * 5.0F + (float)(seed % 19L)) * 0.08F;
      return base * taper * (1.0F + bulge) * ripple;
   }

   private static float gauss(float x, float center, float width) {
      float d = (x - center) / width;
      return (float)Math.exp((double)(-d * d));
   }

   private static void renderWarpSphere(PoseStack poseStack, VertexConsumer vc, float radius, float r, float g, float b, float a, float time, long seed) {
      Matrix4f matrix = poseStack.last().pose();

      for (int lat = 0; lat < 12; lat++) {
         float v0 = (float)lat / 12.0F;
         float v1 = (float)(lat + 1) / 12.0F;
         float theta0 = (float) Math.PI * v0;
         float theta1 = (float) Math.PI * v1;

         for (int lon = 0; lon < 24; lon++) {
            float u0 = (float)lon / 24.0F;
            float u1 = (float)(lon + 1) / 24.0F;
            float phi0 = (float)((Math.PI * 2) * (double)u0);
            float phi1 = (float)((Math.PI * 2) * (double)u1);
            Vec3 p00 = spherePoint(theta0, phi0, radius, time, seed);
            Vec3 p01 = spherePoint(theta0, phi1, radius, time, seed);
            Vec3 p11 = spherePoint(theta1, phi1, radius, time, seed);
            Vec3 p10 = spherePoint(theta1, phi0, radius, time, seed);
            vertex(matrix, vc, (float)p00.x, (float)p00.y, (float)p00.z, r, g, b, a);
            vertex(matrix, vc, (float)p01.x, (float)p01.y, (float)p01.z, r, g, b, a);
            vertex(matrix, vc, (float)p11.x, (float)p11.y, (float)p11.z, r, g, b, a);
            vertex(matrix, vc, (float)p10.x, (float)p10.y, (float)p10.z, r, g, b, a);
         }
      }
   }

   private static Vec3 spherePoint(float theta, float phi, float radius, float time, long seed) {
      float warp = 1.0F
         + Mth.sin(time * 0.34F + theta * 5.0F + phi * 3.0F + (float)(seed % 17L)) * 0.1F
         + Mth.sin(time * 0.19F - theta * 7.0F + phi * 4.0F + (float)(seed % 29L)) * 0.08F;
      float r = radius * warp;
      return new Vec3((double)(Mth.sin(theta) * Mth.cos(phi) * r), (double)(Mth.cos(theta) * r), (double)(Mth.sin(theta) * Mth.sin(phi) * r));
   }

   private static void renderTorusLayer(
      PoseStack poseStack, VertexConsumer vc, float major, float minor, float r, float g, float b, float a, float time, long seed
   ) {
      Matrix4f matrix = poseStack.last().pose();

      for (int i = 0; i < 32; i++) {
         float u0 = (float)((Math.PI * 2) * (double)i / 32.0);
         float u1 = (float)((Math.PI * 2) * (double)(i + 1) / 32.0);

         for (int j = 0; j < 10; j++) {
            float v0 = (float)((Math.PI * 2) * (double)j / 10.0);
            float v1 = (float)((Math.PI * 2) * (double)(j + 1) / 10.0);
            Vec3 p00 = torusPoint(u0, v0, major, minor, time, seed);
            Vec3 p01 = torusPoint(u0, v1, major, minor, time, seed);
            Vec3 p11 = torusPoint(u1, v1, major, minor, time, seed);
            Vec3 p10 = torusPoint(u1, v0, major, minor, time, seed);
            vertex(matrix, vc, (float)p00.x, (float)p00.y, (float)p00.z, r, g, b, a);
            vertex(matrix, vc, (float)p01.x, (float)p01.y, (float)p01.z, r, g, b, a);
            vertex(matrix, vc, (float)p11.x, (float)p11.y, (float)p11.z, r, g, b, a);
            vertex(matrix, vc, (float)p10.x, (float)p10.y, (float)p10.z, r, g, b, a);
         }
      }
   }

   private static Vec3 torusPoint(float u, float v, float major, float minor, float time, long seed) {
      float warp = 1.0F + Mth.sin(time * 0.42F + u * 5.0F + v * 2.0F + (float)(seed % 23L)) * 0.18F;
      float tube = minor * warp;
      float x = (major + tube * Mth.cos(v)) * Mth.cos(u);
      float y = tube * Mth.sin(v);
      float z = (major + tube * Mth.cos(v)) * Mth.sin(u);
      return new Vec3((double)x, (double)y, (double)z);
   }

   private static void vertex(Matrix4f matrix, VertexConsumer vc, float x, float y, float z, float r, float g, float b, float a) {
      vc.vertex(matrix, x, y, z).color(r, g, b, a).endVertex();
   }

   private static final class Effect {
      private final int type;
      private final int duration;
      private final Vec3 a;
      private final Vec3 b;
      private final Vec3 c;
      private final float scale;
      private final float extra;
      private final long seed;
      private int age = 0;

      private Effect(KerAttackVfxS2CPacket packet) {
         this.type = packet.type;
         this.duration = Math.max(1, packet.duration);
         this.a = packet.a();
         this.b = packet.b();
         this.c = packet.c();
         this.scale = packet.scale;
         this.extra = packet.extra;
         this.seed = packet.seed;
      }
   }
}
